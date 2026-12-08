package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.OptIn
import androidx.core.graphics.ColorUtils
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaConstants
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.palette.graphics.Palette
import com.google.common.util.concurrent.MoreExecutors
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import com.example.MainActivity
import com.example.R
import com.example.SonnetApplication
import com.example.di.AppContainer
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var observedPlayer: Player? = null
    private var notificationProvider: ProminentArtworkNotificationProvider? = null
    private var bitmapExecutor: ExecutorService? = null
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    private var lastDispatchedSnapshot: NotificationControlSnapshot? = null

    @OptIn(UnstableApi::class)
    private fun dispatchNotificationRefreshIfChanged() {
        val session = mediaSession ?: return
        val player = session.player
        if (player.mediaItemCount == 0) {
            lastDispatchedSnapshot = null
            return
        }
        val snapshot = NotificationControlSnapshot(
            mediaId = player.currentMediaItem?.mediaId.orEmpty(),
            showPause = shouldShowPauseNotificationButton(
                playWhenReady = player.playWhenReady,
                playbackState = player.playbackState
            ),
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode
        )
        if (!shouldDispatchNotificationRefresh(lastDispatchedSnapshot, snapshot)) {
            return
        }
        lastDispatchedSnapshot = snapshot
        // Single coalesced rebuild via setCustomLayout (forces Media3 to repaint Play/Pause reliably)
        // plus foreground-state sync without redundant direct NotificationManager.notify() spam.
        updateCustomLayout(session)
        onUpdateNotification(session, snapshot.showPause)
    }

    private val pendingNotificationRefresh = Runnable {
        dispatchNotificationRefreshIfChanged()
    }

    private val modeListener = object : Player.Listener {
        override fun onRepeatModeChanged(repeatMode: Int) {
            scheduleNotificationRefresh()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            scheduleNotificationRefresh()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            scheduleNotificationRefresh()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            scheduleNotificationRefresh()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            scheduleNotificationRefresh()
        }
    }

    private fun scheduleNotificationRefresh(immediate: Boolean = false) {
        mainHandler.removeCallbacks(pendingNotificationRefresh)
        if (immediate && Looper.myLooper() == Looper.getMainLooper()) {
            dispatchNotificationRefreshIfChanged()
        } else {
            mainHandler.post(pendingNotificationRefresh)
        }
    }

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "sonnet_playback_channel"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_SHUFFLE = "ACTION_SHUFFLE"
        private const val ACTION_REPEAT = "ACTION_REPEAT"

        @Volatile
        var isRunning: Boolean = false
            internal set
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        isRunning = true

        createNotificationChannel()

        val appContainer = (application as SonnetApplication).container
        val navigablePlayer = buildNavigablePlayer(appContainer.audioPlayer.player, appContainer)

        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val provider = ProminentArtworkNotificationProvider(
            serviceContext = this,
            delegate = SonnetMediaNotificationProvider(this)
        )
        notificationProvider = provider
        setMediaNotificationProvider(provider)

        val sessionExtras = Bundle().apply {
            putBoolean(MediaConstants.EXTRAS_KEY_SLOT_RESERVATION_SEEK_TO_PREV, true)
            putBoolean(MediaConstants.EXTRAS_KEY_SLOT_RESERVATION_SEEK_TO_NEXT, true)
        }

        val executor = Executors.newSingleThreadExecutor()
        bitmapExecutor = executor
        val listeningExecutor = MoreExecutors.listeningDecorator(executor)
        val rawLoader = DataSourceBitmapLoader(
            listeningExecutor,
            DefaultDataSource.Factory(this),
            /* options = */ null,
            /* maximumOutputDimension = */ 512
        )
        val bitmapLoader = CacheBitmapLoader(SquareCropBitmapLoader(rawLoader, listeningExecutor))

        val session = MediaSession.Builder(this, navigablePlayer)
            .setSessionActivity(pendingIntent)
            .setCallback(CustomCallback())
            .setBitmapLoader(bitmapLoader)
            .setExtras(sessionExtras)
            .build()
        mediaSession = session
        addSession(session)

        attachPlayerListener(navigablePlayer)

        appContainer.audioPlayer.onActivePlayerChanged = { newPlayer ->
            runOnMainThread {
                val updatedPlayer = buildNavigablePlayer(newPlayer, appContainer)
                attachPlayerListener(updatedPlayer)
                mediaSession?.let { activeSession ->
                    activeSession.setPlayer(updatedPlayer)
                    updateCustomLayout(activeSession)
                }
            }
        }

        appContainer.audioPlayer.onRepeatModeChanged = {
            runOnMainThread { scheduleNotificationRefresh() }
        }
        appContainer.audioPlayer.onPlayPauseStateChanged = {
            runOnMainThread { scheduleNotificationRefresh() }
        }

        updateCustomLayout(session)

        // Single cold-start notification bootstrap when playback began before service creation.
        // Never invoke this inside onStartCommand(): Media3 promotes foreground via startSelfIntent,
        // which re-enters onStartCommand() and would otherwise create an infinite Binder IPC loop.
        if (session.player.mediaItemCount > 0) {
            onUpdateNotification(session, session.player.playWhenReady)
        }
    }

    private fun buildNavigablePlayer(
        rawPlayer: Player,
        appContainer: AppContainer
    ): AlwaysNavigablePlayer {
        return AlwaysNavigablePlayer(
            player = rawPlayer,
            onPlay = {
                runOnMainThread {
                    appContainer.audioPlayer.play()
                    scheduleNotificationRefresh(immediate = true)
                }
            },
            onPause = {
                runOnMainThread {
                    appContainer.audioPlayer.pause()
                    scheduleNotificationRefresh(immediate = true)
                }
            },
            onNext = {
                runOnMainThread {
                    appContainer.audioPlayer.skipToNext(useTransition = false)
                }
            },
            onPrevious = {
                runOnMainThread {
                    appContainer.audioPlayer.skipToPrevious(useTransition = false)
                }
            },
            onSetShuffleMode = { enabled ->
                runOnMainThread {
                    appContainer.audioPlayer.setShuffleMode(enabled)
                    scheduleNotificationRefresh(immediate = true)
                }
            },
            onSetRepeatMode = { mode ->
                runOnMainThread {
                    appContainer.audioPlayer.setRepeatMode(mode)
                    scheduleNotificationRefresh(immediate = true)
                }
            },
            getRepeatModeOverride = { appContainer.audioPlayer.repeatMode.value },
            isSuppressingVolumeEvents = { appContainer.audioPlayer.fadeController.isTransitioning.value }
        )
    }

    private fun attachPlayerListener(player: Player) {
        observedPlayer?.removeListener(modeListener)
        observedPlayer = player
        player.addListener(modeListener)
    }

    private fun runOnMainThread(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(R.string.playback_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.playback_channel_description)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    @OptIn(UnstableApi::class)
    private fun buildCustomButtons(): List<CommandButton> {
        val audioPlayer = (application as SonnetApplication).container.audioPlayer
        val shuffleEnabled = audioPlayer.shuffleModeEnabled.value
        val repeatMode = audioPlayer.repeatMode.value

        val shuffleIcon = if (shuffleEnabled) R.drawable.ic_shuffle_on else R.drawable.ic_shuffle_off
        val shuffleLabel = getString(
            if (shuffleEnabled) R.string.notification_shuffle_on
            else R.string.notification_shuffle_off
        )

        val isLoopOne = repeatMode == Player.REPEAT_MODE_ONE
        val repeatIcon = if (isLoopOne) R.drawable.ic_repeat_one else R.drawable.ic_repeat
        val repeatLabel = getString(
            if (isLoopOne) R.string.notification_repeat_one
            else R.string.notification_repeat_all
        )

        val shuffleButton = CommandButton.Builder(CommandButton.ICON_UNDEFINED)
            .setSessionCommand(SessionCommand(ACTION_SHUFFLE, Bundle.EMPTY))
            .setCustomIconResId(shuffleIcon)
            .setDisplayName(shuffleLabel)
            .setEnabled(true)
            .build()

        val repeatButton = CommandButton.Builder(CommandButton.ICON_UNDEFINED)
            .setSessionCommand(SessionCommand(ACTION_REPEAT, Bundle.EMPTY))
            .setCustomIconResId(repeatIcon)
            .setDisplayName(repeatLabel)
            .setEnabled(true)
            .build()

        return listOf(shuffleButton, repeatButton)
    }

    private fun updateCustomLayout(session: MediaSession) {
        session.setCustomLayout(buildCustomButtons())
    }

    // Intentionally do NOT override onStartCommand() to call onUpdateNotification():
    // Media3 promotes foreground via a self-directed startForegroundService intent,
    // which re-enters onStartCommand() and causes an infinite main-thread Binder IPC loop.
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        isRunning = false
        mainHandler.removeCallbacks(pendingNotificationRefresh)
        lastDispatchedSnapshot = null
        (application as? SonnetApplication)?.container?.audioPlayer?.let { player ->
            player.onActivePlayerChanged = null
            player.onRepeatModeChanged = null
            player.onPlayPauseStateChanged = null
        }
        observedPlayer?.removeListener(modeListener)
        observedPlayer = null
        mediaSession?.let { session ->
            removeSession(session)
            session.release()
            mediaSession = null
        }
        notificationProvider = null
        bitmapExecutor?.shutdownNow()
        bitmapExecutor = null
        super.onDestroy()
    }

    /**
     * Custom Media3 notification provider that binds Sonnet's bespoke rounded iconography,
     * places controls symmetrically ([Shuffle | Prev | Play/Pause | Next | Repeat]) with
     * compact view centered on [Prev | Play/Pause | Next], and formats subtitle text as
     * "Artist · Album" when album metadata is available.
     */
    @OptIn(UnstableApi::class)
    private class ProminentArtworkNotificationProvider(
        private val serviceContext: Context,
        private val delegate: SonnetMediaNotificationProvider
    ) : MediaNotification.Provider {

        private val iconBitmapCache = mutableMapOf<Int, Bitmap>()
        private var cachedArtworkKey: String? = null
        private var cachedRoundedArt: Bitmap? = null
        private var cachedDarkBgColor: Int = Color.parseColor("#18181B")

        override fun createNotification(
            mediaSession: MediaSession,
            customLayout: ImmutableList<CommandButton>,
            actionFactory: MediaNotification.ActionFactory,
            onNotificationChangedCallback: MediaNotification.Provider.Callback
        ): MediaNotification {
            val wrappedCallback = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                MediaNotification.Provider.Callback { updated ->
                    onNotificationChangedCallback.onNotificationChanged(
                        applyProminentArtworkLayout(mediaSession, updated)
                    )
                }
            } else {
                onNotificationChangedCallback
            }

            val base = delegate.createNotification(
                mediaSession,
                customLayout,
                actionFactory,
                wrappedCallback
            )

            return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                applyProminentArtworkLayout(mediaSession, base)
            } else {
                base
            }
        }

        override fun handleCustomCommand(
            session: MediaSession,
            action: String,
            extras: Bundle
        ): Boolean = delegate.handleCustomCommand(session, action, extras)

        private fun applyProminentArtworkLayout(
            mediaSession: MediaSession,
            base: MediaNotification
        ): MediaNotification {
            return try {
                val srcNotification = base.notification
                val livePlayer = mediaSession.player
                val metadata = livePlayer.mediaMetadata
                val title = metadata.title?.toString()?.takeIf { it.isNotBlank() }
                    ?: serviceContext.getString(R.string.app_name)
                val subtitle = delegate.resolveSubtitle(metadata)?.toString().orEmpty()

                val rawBitmap = extractLargeIconBitmap(srcNotification)
                val mediaId = livePlayer.currentMediaItem?.mediaId.orEmpty()
                val artKey = buildString {
                    append(mediaId)
                    append(':')
                    if (rawBitmap != null && !rawBitmap.isRecycled) {
                        append(rawBitmap.generationId)
                        append(':')
                        append(rawBitmap.width)
                        append('x')
                        append(rawBitmap.height)
                    } else {
                        append("none")
                    }
                }
                val roundedArt: Bitmap?
                val darkBgColor: Int
                if (artKey == cachedArtworkKey && (cachedRoundedArt == null || cachedRoundedArt?.isRecycled == false)) {
                    roundedArt = cachedRoundedArt
                    darkBgColor = cachedDarkBgColor
                } else {
                    roundedArt = rawBitmap?.let {
                        createRoundedSquareBitmap(it, targetSizePx = 288, cornerFraction = 0.14f)
                    }
                    darkBgColor = extractDarkNotificationTint(rawBitmap)
                    cachedArtworkKey = artKey
                    cachedRoundedArt = roundedArt
                    cachedDarkBgColor = darkBgColor
                }

                val compactViews = RemoteViews(serviceContext.packageName, R.layout.notification_playback_compact)
                val expandedViews = RemoteViews(serviceContext.packageName, R.layout.notification_playback_expanded)

                bindArtworkAndText(compactViews, roundedArt, title, subtitle)
                bindArtworkAndText(expandedViews, roundedArt, title, subtitle)

                val actions = srcNotification.actions ?: emptyArray()
                val shuffleLabel = setOf(
                    serviceContext.getString(R.string.notification_shuffle_on),
                    serviceContext.getString(R.string.notification_shuffle_off)
                )
                val repeatLabel = setOf(
                    serviceContext.getString(R.string.notification_repeat_all),
                    serviceContext.getString(R.string.notification_repeat_one)
                )
                val prevLabel = serviceContext.getString(R.string.notification_previous)
                val nextLabel = serviceContext.getString(R.string.notification_next)
                val playPauseLabels = setOf(
                    serviceContext.getString(R.string.notification_play),
                    serviceContext.getString(R.string.notification_pause)
                )

                val shuffleAction = actions.firstOrNull { it.title?.toString() in shuffleLabel }
                val prevAction = actions.firstOrNull { it.title?.toString() == prevLabel }
                val playPauseAction = actions.firstOrNull { it.title?.toString() in playPauseLabels }
                val nextAction = actions.firstOrNull { it.title?.toString() == nextLabel }
                val repeatAction = actions.firstOrNull { it.title?.toString() in repeatLabel }

                val showPause = shouldShowPauseNotificationButton(
                    playWhenReady = livePlayer.playWhenReady,
                    playbackState = livePlayer.playbackState
                )
                val playPauseIconRes = resolvePlayPauseNotificationIconRes(showPause)
                val playPauseDesc = serviceContext.getString(
                    if (showPause) R.string.notification_pause else R.string.notification_play
                )
                val shuffleIconRes = if (livePlayer.shuffleModeEnabled) {
                    R.drawable.ic_shuffle_on
                } else {
                    R.drawable.ic_shuffle_off
                }
                val repeatIconRes = if (livePlayer.repeatMode == Player.REPEAT_MODE_ONE) {
                    R.drawable.ic_repeat_one
                } else {
                    R.drawable.ic_repeat
                }

                bindActionButton(
                    views = compactViews,
                    buttonId = R.id.notification_btn_prev,
                    action = prevAction,
                    explicitIconRes = R.drawable.media3_notification_seek_to_previous
                )
                bindActionButton(
                    views = compactViews,
                    buttonId = R.id.notification_btn_play_pause,
                    action = playPauseAction,
                    explicitIconRes = playPauseIconRes,
                    explicitDescription = playPauseDesc
                )
                bindActionButton(
                    views = compactViews,
                    buttonId = R.id.notification_btn_next,
                    action = nextAction,
                    explicitIconRes = R.drawable.media3_notification_seek_to_next
                )

                bindActionButton(
                    views = expandedViews,
                    buttonId = R.id.notification_btn_shuffle,
                    action = shuffleAction,
                    explicitIconRes = shuffleIconRes
                )
                bindActionButton(
                    views = expandedViews,
                    buttonId = R.id.notification_btn_prev,
                    action = prevAction,
                    explicitIconRes = R.drawable.media3_notification_seek_to_previous
                )
                bindActionButton(
                    views = expandedViews,
                    buttonId = R.id.notification_btn_play_pause,
                    action = playPauseAction,
                    explicitIconRes = playPauseIconRes,
                    explicitDescription = playPauseDesc
                )
                bindActionButton(
                    views = expandedViews,
                    buttonId = R.id.notification_btn_next,
                    action = nextAction,
                    explicitIconRes = R.drawable.media3_notification_seek_to_next
                )
                bindActionButton(
                    views = expandedViews,
                    buttonId = R.id.notification_btn_repeat,
                    action = repeatAction,
                    explicitIconRes = repeatIconRes
                )

                val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val channelId = srcNotification.channelId?.takeIf { it.isNotBlank() }
                        ?: NOTIFICATION_CHANNEL_ID
                    Notification.Builder(serviceContext, channelId).setColorized(true)
                } else {
                    @Suppress("DEPRECATION")
                    Notification.Builder(serviceContext)
                }

                // Use a fresh builder + DecoratedCustomViewStyle (no MediaSession token or
                // Notification.Actions) so Android 12 / FuntouchOS SystemUI never injects a
                // duplicate bottom transport bar beneath our custom RemoteViews row.
                // Bluetooth/headset/lockscreen controls remain active via MediaSessionService.
                builder
                    .setSmallIcon(R.drawable.ic_notification_small)
                    .setContentTitle(title)
                    .setContentText(subtitle)
                    .setContentIntent(srcNotification.contentIntent)
                    .setDeleteIntent(srcNotification.deleteIntent)
                    .setOngoing(showPause)
                    .setOnlyAlertOnce(true)
                    .setShowWhen(false)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setCategory(Notification.CATEGORY_TRANSPORT)
                    .setCustomContentView(compactViews)
                    .setCustomBigContentView(expandedViews)
                    .setColor(darkBgColor)
                    .setStyle(Notification.DecoratedCustomViewStyle())

                MediaNotification(base.notificationId, builder.build())
            } catch (_: Throwable) {
                base
            }
        }

        private fun extractLargeIconBitmap(notification: Notification): Bitmap? {
            val icon = notification.getLargeIcon() ?: return null
            val drawable = icon.loadDrawable(serviceContext) ?: return null
            return (drawable as? BitmapDrawable)?.bitmap
        }

        private fun bindArtworkAndText(
            views: RemoteViews,
            roundedArt: Bitmap?,
            title: String,
            subtitle: String
        ) {
            if (roundedArt != null) {
                views.setImageViewBitmap(R.id.notification_artwork, roundedArt)
            } else {
                views.setImageViewResource(R.id.notification_artwork, R.drawable.ic_notification_small)
            }
            views.setTextViewText(R.id.notification_title, title)
            views.setTextViewText(R.id.notification_subtitle, subtitle)
            views.setViewVisibility(
                R.id.notification_subtitle,
                if (subtitle.isNotBlank()) View.VISIBLE else View.GONE
            )
        }

        private fun bindActionButton(
            views: RemoteViews,
            buttonId: Int,
            action: Notification.Action?,
            explicitIconRes: Int? = null,
            explicitDescription: CharSequence? = null
        ) {
            if (action == null) {
                views.setViewVisibility(buttonId, View.GONE)
                return
            }
            views.setViewVisibility(buttonId, View.VISIBLE)
            if (explicitIconRes != null) {
                val bitmap = loadCachedVectorBitmap(explicitIconRes)
                if (bitmap != null) {
                    views.setImageViewBitmap(buttonId, bitmap)
                } else {
                    views.setImageViewResource(buttonId, explicitIconRes)
                }
            } else {
                val icon = action.getIcon()
                if (icon != null) {
                    views.setImageViewIcon(buttonId, icon)
                }
            }
            views.setOnClickPendingIntent(buttonId, action.actionIntent)
            val label = explicitDescription ?: action.title
            if (!label.isNullOrBlank()) {
                views.setContentDescription(buttonId, label)
            }
        }

        private fun loadCachedVectorBitmap(resId: Int): Bitmap? {
            synchronized(iconBitmapCache) {
                iconBitmapCache[resId]?.takeIf { !it.isRecycled }?.let { return it }
            }
            return try {
                val drawable = androidx.core.content.ContextCompat.getDrawable(serviceContext, resId)
                    ?: return null
                val sizePx = 96
                val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, sizePx, sizePx)
                drawable.draw(canvas)
                synchronized(iconBitmapCache) {
                    iconBitmapCache[resId] = bitmap
                }
                bitmap
            } catch (_: Throwable) {
                null
            }
        }

        private fun extractDarkNotificationTint(bitmap: Bitmap?): Int {
            val fallback = Color.parseColor("#18181B")
            if (bitmap == null || bitmap.isRecycled) return fallback
            return try {
                val palette = Palette.from(bitmap).maximumColorCount(8).generate()
                val swatchColor = palette.getDarkMutedColor(
                    palette.getDarkVibrantColor(
                        palette.getDominantColor(fallback)
                    )
                )
                ColorUtils.blendARGB(fallback, swatchColor, 0.38f)
            } catch (_: Throwable) {
                fallback
            }
        }
    }

    @OptIn(UnstableApi::class)
    private class SonnetMediaNotificationProvider(
        private val serviceContext: Context
    ) : DefaultMediaNotificationProvider(
        serviceContext,
        { NOTIFICATION_ID },
        NOTIFICATION_CHANNEL_ID,
        R.string.playback_channel_name
    ) {
        init {
            setSmallIcon(R.drawable.ic_notification_small)
        }

        fun resolveSubtitle(metadata: MediaMetadata): CharSequence? =
            getNotificationContentText(metadata)

        override fun getNotificationContentText(metadata: MediaMetadata): CharSequence? {
            val artist = metadata.artist?.toString()?.trim().orEmpty()
            val album = metadata.albumTitle?.toString()?.trim().orEmpty()
            val hasMeaningfulAlbum = album.isNotEmpty() &&
                !album.equals("Unknown Album", ignoreCase = true) &&
                !album.equals(artist, ignoreCase = true)

            return when {
                artist.isNotEmpty() && hasMeaningfulAlbum -> "$artist · $album"
                artist.isNotEmpty() -> artist
                hasMeaningfulAlbum -> album
                else -> super.getNotificationContentText(metadata)
            }
        }

        override fun getMediaButtons(
            session: MediaSession,
            playerCommands: Player.Commands,
            customLayout: ImmutableList<CommandButton>,
            showPauseButton: Boolean
        ): ImmutableList<CommandButton> {
            val builder = ImmutableList.builder<CommandButton>()

            val shuffleBtn = customLayout.firstOrNull {
                it.sessionCommand?.customAction == ACTION_SHUFFLE
            }
            val repeatBtn = customLayout.firstOrNull {
                it.sessionCommand?.customAction == ACTION_REPEAT
            }

            // Expanded slot 0: Shuffle
            if (shuffleBtn != null) {
                builder.add(shuffleBtn)
            }

            // Expanded slot 1 / Compact slot 0: Previous (Sonnet RewindFilled)
            if (playerCommands.containsAny(
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
                )
            ) {
                val prevExtras = Bundle().apply {
                    putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, 0)
                }
                builder.add(
                    CommandButton.Builder(CommandButton.ICON_UNDEFINED)
                        .setPlayerCommand(Player.COMMAND_SEEK_TO_PREVIOUS)
                        .setCustomIconResId(R.drawable.media3_notification_seek_to_previous)
                        .setDisplayName(serviceContext.getString(R.string.notification_previous))
                        .setExtras(prevExtras)
                        .setEnabled(true)
                        .build()
                )
            }

            // Expanded slot 2 / Compact slot 1: Play / Pause (Sonnet PlayFilled / PauseFilled)
            if (playerCommands.contains(Player.COMMAND_PLAY_PAUSE)) {
                val liveShowPause = shouldShowPauseNotificationButton(
                    playWhenReady = session.player.playWhenReady,
                    playbackState = session.player.playbackState
                )
                val playPauseExtras = Bundle().apply {
                    putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, 1)
                }
                builder.add(
                    CommandButton.Builder(
                        if (liveShowPause) CommandButton.ICON_PAUSE else CommandButton.ICON_PLAY
                    )
                        .setPlayerCommand(Player.COMMAND_PLAY_PAUSE)
                        .setCustomIconResId(resolvePlayPauseNotificationIconRes(liveShowPause))
                        .setDisplayName(
                            serviceContext.getString(
                                if (liveShowPause) R.string.notification_pause
                                else R.string.notification_play
                            )
                        )
                        .setExtras(playPauseExtras)
                        .setEnabled(true)
                        .build()
                )
            }

            // Expanded slot 3 / Compact slot 2: Next (Sonnet FastForwardFilled)
            if (playerCommands.containsAny(
                    Player.COMMAND_SEEK_TO_NEXT,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM
                )
            ) {
                val nextExtras = Bundle().apply {
                    putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, 2)
                }
                builder.add(
                    CommandButton.Builder(CommandButton.ICON_UNDEFINED)
                        .setPlayerCommand(Player.COMMAND_SEEK_TO_NEXT)
                        .setCustomIconResId(R.drawable.media3_notification_seek_to_next)
                        .setDisplayName(serviceContext.getString(R.string.notification_next))
                        .setExtras(nextExtras)
                        .setEnabled(true)
                        .build()
                )
            }

            // Expanded slot 4: Repeat
            if (repeatBtn != null) {
                builder.add(repeatBtn)
            }

            return builder.build()
        }
    }

    private inner class CustomCallback : MediaSession.Callback {
        @OptIn(UnstableApi::class)
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val connectionResult = super.onConnect(session, controller)
            val sessionCommands = connectionResult.availableSessionCommands.buildUpon()
                .add(SessionCommand(ACTION_SHUFFLE, Bundle.EMPTY))
                .add(SessionCommand(ACTION_REPEAT, Bundle.EMPTY))
                .build()
            val playerCommands = connectionResult.availablePlayerCommands.buildUpon()
                .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                .add(Player.COMMAND_SEEK_TO_NEXT)
                .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                .add(Player.COMMAND_SET_SHUFFLE_MODE)
                .add(Player.COMMAND_SET_REPEAT_MODE)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .setAvailablePlayerCommands(playerCommands)
                .setCustomLayout(buildCustomButtons())
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            val appContainer = (application as SonnetApplication).container
            when (customCommand.customAction) {
                ACTION_SHUFFLE -> {
                    runOnMainThread {
                        appContainer.audioPlayer.toggleShuffle()
                        scheduleNotificationRefresh(immediate = true)
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_REPEAT -> {
                    runOnMainThread {
                        appContainer.audioPlayer.toggleRepeat()
                        scheduleNotificationRefresh(immediate = true)
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED))
        }
    }
}

@OptIn(UnstableApi::class)
private class SquareCropBitmapLoader(
    private val delegate: BitmapLoader,
    private val executor: ExecutorService
) : BitmapLoader {
    override fun supportsMimeType(mimeType: String): Boolean = delegate.supportsMimeType(mimeType)

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
        Futures.transform(delegate.decodeBitmap(data), { it?.let(::centerCropSquareBitmap) }, executor)

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        Futures.transform(delegate.loadBitmap(uri), { it?.let(::centerCropSquareBitmap) }, executor)
}

internal fun centerCropSquareBitmap(source: Bitmap): Bitmap {
    if (source.isRecycled) return source
    val w = source.width
    val h = source.height
    if (w <= 0 || h <= 0 || w == h) return source
    val size = minOf(w, h)
    val left = (w - size) / 2
    val top = (h - size) / 2
    return Bitmap.createBitmap(source, left, top, size, size)
}

private fun createRoundedSquareBitmap(
    source: Bitmap,
    targetSizePx: Int,
    cornerFraction: Float
): Bitmap {
    val square = centerCropSquareBitmap(source)
    val outSize = targetSizePx.coerceAtLeast(64)
    val output = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val radius = outSize * cornerFraction
    val rectF = RectF(0f, 0f, outSize.toFloat(), outSize.toFloat())
    canvas.drawRoundRect(rectF, radius, radius, paint)
    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    canvas.drawBitmap(square, Rect(0, 0, square.width, square.height), rectF, paint)
    return output
}

/**
 * Determines whether the playback notification should display the Pause icon (true)
 * or Play icon (false) based on live player state.
 */
internal fun shouldShowPauseNotificationButton(
    playWhenReady: Boolean,
    playbackState: Int
): Boolean = playWhenReady &&
    playbackState != Player.STATE_ENDED &&
    playbackState != Player.STATE_IDLE

internal fun resolvePlayPauseNotificationIconRes(showPause: Boolean): Int =
    if (showPause) R.drawable.media3_notification_pause
    else R.drawable.media3_notification_play

internal data class NotificationControlSnapshot(
    val mediaId: String,
    val showPause: Boolean,
    val shuffleEnabled: Boolean,
    val repeatMode: Int
)

internal fun shouldDispatchNotificationRefresh(
    previous: NotificationControlSnapshot?,
    current: NotificationControlSnapshot
): Boolean = previous != current
