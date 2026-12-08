package com.example.player

import androidx.media3.common.Player
import com.example.R
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPlayPauseStateTest {

    @Test
    fun `shows pause icon when playWhenReady is true and player is ready or buffering`() {
        assertTrue(shouldShowPauseNotificationButton(playWhenReady = true, playbackState = Player.STATE_READY))
        assertTrue(shouldShowPauseNotificationButton(playWhenReady = true, playbackState = Player.STATE_BUFFERING))
    }

    @Test
    fun `shows play icon when paused, ended, or idle`() {
        assertFalse(shouldShowPauseNotificationButton(playWhenReady = false, playbackState = Player.STATE_READY))
        assertFalse(shouldShowPauseNotificationButton(playWhenReady = false, playbackState = Player.STATE_BUFFERING))
        assertFalse(shouldShowPauseNotificationButton(playWhenReady = true, playbackState = Player.STATE_ENDED))
        assertFalse(shouldShowPauseNotificationButton(playWhenReady = true, playbackState = Player.STATE_IDLE))
    }

    @Test
    fun `maps pause and play states to distinct notification drawable resources`() {
        assertEquals(R.drawable.media3_notification_pause, resolvePlayPauseNotificationIconRes(showPause = true))
        assertEquals(R.drawable.media3_notification_play, resolvePlayPauseNotificationIconRes(showPause = false))
    }

    @Test
    fun `AlwaysNavigablePlayer exposes queue repeat mode override while delegate stays OFF`() {
        val delegate = mockk<Player>(relaxed = true)
        every { delegate.repeatMode } returns Player.REPEAT_MODE_OFF

        var currentQueueMode = Player.REPEAT_MODE_ALL
        val wrapper = AlwaysNavigablePlayer(
            player = delegate,
            getRepeatModeOverride = { currentQueueMode }
        )

        assertEquals(Player.REPEAT_MODE_ALL, wrapper.repeatMode)
        currentQueueMode = Player.REPEAT_MODE_ONE
        assertEquals(Player.REPEAT_MODE_ONE, wrapper.repeatMode)
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    @Test
    fun `Media3 CommandButton accepts ICON_PAUSE and ICON_PLAY with custom icon resources`() {
        val pauseBtn = androidx.media3.session.CommandButton.Builder(androidx.media3.session.CommandButton.ICON_PAUSE)
            .setPlayerCommand(Player.COMMAND_PLAY_PAUSE)
            .setCustomIconResId(resolvePlayPauseNotificationIconRes(showPause = true))
            .setDisplayName("Pause")
            .setEnabled(true)
            .build()

        val playBtn = androidx.media3.session.CommandButton.Builder(androidx.media3.session.CommandButton.ICON_PLAY)
            .setPlayerCommand(Player.COMMAND_PLAY_PAUSE)
            .setCustomIconResId(resolvePlayPauseNotificationIconRes(showPause = false))
            .setDisplayName("Play")
            .setEnabled(true)
            .build()

        assertEquals(R.drawable.media3_notification_pause, pauseBtn.iconResId)
        assertEquals(R.drawable.media3_notification_play, playBtn.iconResId)
        assertEquals(androidx.media3.session.CommandButton.ICON_PAUSE, pauseBtn.icon)
        assertEquals(androidx.media3.session.CommandButton.ICON_PLAY, playBtn.icon)
    }

    @Test
    fun `notification refresh deduplicates identical snapshots and dispatches on any control change`() {
        val base = NotificationControlSnapshot(
            mediaId = "42",
            showPause = true,
            shuffleEnabled = false,
            repeatMode = Player.REPEAT_MODE_ALL
        )
        assertTrue(shouldDispatchNotificationRefresh(previous = null, current = base))
        assertFalse(shouldDispatchNotificationRefresh(previous = base, current = base.copy()))
        assertTrue(shouldDispatchNotificationRefresh(previous = base, current = base.copy(showPause = false)))
        assertTrue(shouldDispatchNotificationRefresh(previous = base, current = base.copy(shuffleEnabled = true)))
        assertTrue(shouldDispatchNotificationRefresh(previous = base, current = base.copy(repeatMode = Player.REPEAT_MODE_ONE)))
        assertTrue(shouldDispatchNotificationRefresh(previous = base, current = base.copy(mediaId = "43")))
    }
}
