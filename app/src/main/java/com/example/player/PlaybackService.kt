package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.media3.common.Player
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.SonnetApplication
import com.example.di.AppContainer
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var observedPlayer: Player? = null
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    private val modeListener = object : Player.Listener {
        override fun onRepeatModeChanged(repeatMode: Int) {
            mediaSession?.let { updateCustomLayout(it) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            mediaSession?.let { updateCustomLayout(it) }
        }
    }

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "sonnet_playback_channel"
        private const val ACTION_SHUFFLE = "ACTION_SHUFFLE"
        private const val ACTION_REPEAT = "ACTION_REPEAT"
    }

    override fun onCreate() {
        super.onCreate()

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

        mediaSession = MediaSession.Builder(this, navigablePlayer)
            .setSessionActivity(pendingIntent)
            .setCallback(CustomCallback())
            .build()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(NOTIFICATION_CHANNEL_ID)
            .setChannelName(com.example.R.string.playback_channel_name)
            .build()
            .apply { setSmallIcon(com.example.R.drawable.ic_notification_small) }
        setMediaNotificationProvider(notificationProvider)

        attachPlayerListener(navigablePlayer)

        appContainer.audioPlayer.onActivePlayerChanged = { newPlayer ->
            runOnMainThread {
                val updatedPlayer = buildNavigablePlayer(newPlayer, appContainer)
                attachPlayerListener(updatedPlayer)
                mediaSession?.let { session ->
                    session.setPlayer(updatedPlayer)
                    updateCustomLayout(session)
                }
            }
        }

        mediaSession?.let { updateCustomLayout(it) }
    }

    private fun buildNavigablePlayer(
        rawPlayer: Player,
        appContainer: AppContainer
    ): AlwaysNavigablePlayer {
        return AlwaysNavigablePlayer(
            player = rawPlayer,
            onNext = { runOnMainThread { appContainer.audioPlayer.skipToNext() } },
            onPrevious = { runOnMainThread { appContainer.audioPlayer.skipToPrevious() } },
            onSetShuffleMode = { enabled ->
                runOnMainThread {
                    appContainer.audioPlayer.setShuffleMode(enabled)
                    mediaSession?.let { updateCustomLayout(it) }
                }
            },
            onSetRepeatMode = { mode ->
                runOnMainThread {
                    appContainer.audioPlayer.setRepeatMode(mode)
                    mediaSession?.let { updateCustomLayout(it) }
                }
            }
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
                getString(com.example.R.string.playback_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(com.example.R.string.playback_channel_description)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildCustomButtons(): List<CommandButton> {
        val audioPlayer = (application as SonnetApplication).container.audioPlayer
        val shuffleEnabled = audioPlayer.shuffleModeEnabled.value
        val repeatMode = audioPlayer.repeatMode.value

        val shuffleIcon = if (shuffleEnabled) {
            com.example.R.drawable.ic_shuffle_on
        } else {
            com.example.R.drawable.ic_shuffle_off
        }
        val shuffleLabel = getString(
            if (shuffleEnabled) com.example.R.string.notification_shuffle_on
            else com.example.R.string.notification_shuffle_off
        )

        val isLoopOne = repeatMode == Player.REPEAT_MODE_ONE
        val repeatIcon = if (isLoopOne) {
            com.example.R.drawable.ic_repeat_one
        } else {
            com.example.R.drawable.ic_repeat
        }
        val repeatLabel = getString(
            if (isLoopOne) com.example.R.string.notification_repeat_one
            else com.example.R.string.notification_repeat_all
        )

        val shuffleButton = CommandButton.Builder()
            .setSessionCommand(SessionCommand(ACTION_SHUFFLE, Bundle.EMPTY))
            .setIconResId(shuffleIcon)
            .setDisplayName(shuffleLabel)
            .setEnabled(true)
            .build()

        val repeatButton = CommandButton.Builder()
            .setSessionCommand(SessionCommand(ACTION_REPEAT, Bundle.EMPTY))
            .setIconResId(repeatIcon)
            .setDisplayName(repeatLabel)
            .setEnabled(true)
            .build()

        return listOf(shuffleButton, repeatButton)
    }

    private fun updateCustomLayout(session: MediaSession) {
        session.setCustomLayout(buildCustomButtons())
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        observedPlayer?.removeListener(modeListener)
        observedPlayer = null
        mediaSession?.run {
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    private inner class CustomCallback : MediaSession.Callback {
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
                        updateCustomLayout(session)
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_REPEAT -> {
                    runOnMainThread {
                        appContainer.audioPlayer.toggleRepeat()
                        updateCustomLayout(session)
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED))
        }
    }
}
