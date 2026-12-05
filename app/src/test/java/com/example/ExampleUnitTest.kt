package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.datastore.UserPreferencesDataStore
import com.example.domain.model.Track
import com.example.player.AudioPlayer
import com.example.player.FadeController
import com.example.player.QueueManager
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class ExampleUnitTest {

    @Test
    fun testQueueManagerAdvanceAndPeek() {
        val qm = QueueManager()
        val tracks = listOf(
            Track(1, "Song 1", "Artist", "Album", null, 10000, "content://1"),
            Track(2, "Song 2", "Artist", "Album", null, 10000, "content://2")
        )
        qm.setPlaylist(tracks, 0)

        // Peek should not advance index
        val peeked = qm.peekNextTrack(tracks[0])
        assertNotNull(peeked)
        assertEquals(2L, peeked?.id)

        // Advance
        val next = qm.getNextTrack(tracks[0])
        assertNotNull(next)
        assertEquals(2L, next?.id)
    }

    @Test
    fun testFadeControllerCancelAndRestore() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val ds = UserPreferencesDataStore(context)
        val player = AudioPlayer(context, ds)
        val track1 = Track(1, "Song 1", "Artist", "Album", null, 10000, "content://1")
        player.setPlaylist(listOf(track1), 0)

        player.fadeController.startFadeIn(500L)
        assertTrue(player.fadeController.isTransitioning.value)

        player.fadeController.cancelAndRestore()
        assertFalse(player.fadeController.isTransitioning.value)
        assertEquals(1.0f, player.player.volume, 0.01f)

        player.release()
    }

    @Test
    fun testQueueManagerPlayNextAndAddToQueue() {
        val qm = QueueManager()
        val t1 = Track(1, "Song 1", "Artist", "Album", null, 10000, "content://1")
        val t2 = Track(2, "Song 2", "Artist", "Album", null, 10000, "content://2")
        val t3 = Track(3, "Song 3", "Artist", "Album", null, 10000, "content://3")
        val t4 = Track(4, "Song 4", "Artist", "Album", null, 10000, "content://4")

        // Empty queue starts immediately
        assertTrue(qm.playNext(t1))
        assertEquals(listOf(1L), qm.playlist.value.map { it.id })

        // Append to tail when active
        assertFalse(qm.addToQueue(t2))
        assertFalse(qm.addToQueue(t3))
        assertEquals(listOf(1L, 2L, 3L), qm.playlist.value.map { it.id })

        // Play Next inserts right after index 0 (t1)
        assertFalse(qm.playNext(t4))
        assertEquals(listOf(1L, 4L, 2L, 3L), qm.playlist.value.map { it.id })
        assertEquals(0, qm.currentTrackIndex)

        // Play Next on existing track later in queue moves it up cleanly
        assertFalse(qm.playNext(t3))
        assertEquals(listOf(1L, 3L, 4L, 2L), qm.playlist.value.map { it.id })
        assertEquals(0, qm.currentTrackIndex)
    }

    @Test
    fun testToggleFavoriteTrackPersistsInDataStore() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val ds = UserPreferencesDataStore(context)

        val nowLiked = ds.toggleFavoriteTrack(42L)
        assertTrue(nowLiked)
        assertTrue(ds.favoriteTrackIds.first().contains(42L))

        val nowUnliked = ds.toggleFavoriteTrack(42L)
        assertFalse(nowUnliked)
        assertFalse(ds.favoriteTrackIds.first().contains(42L))
    }

    @Test
    fun testAlwaysNavigablePlayerInjectsNotificationCommandsAndRoutesActions() {
        val rawPlayer = mockk<androidx.media3.common.Player>(relaxed = true)
        io.mockk.every { rawPlayer.availableCommands } returns androidx.media3.common.Player.Commands.EMPTY

        var nextCalled = false
        var prevCalled = false
        var shuffleValue: Boolean? = null
        var repeatValue: Int? = null
        val capturedListener = io.mockk.slot<androidx.media3.common.Player.Listener>()
        io.mockk.every { rawPlayer.addListener(capture(capturedListener)) } returns Unit

        val navigable = com.example.player.AlwaysNavigablePlayer(
            player = rawPlayer,
            onNext = { nextCalled = true },
            onPrevious = { prevCalled = true },
            onSetShuffleMode = { shuffleValue = it },
            onSetRepeatMode = { repeatValue = it }
        )

        assertTrue(navigable.hasNextMediaItem())
        assertTrue(navigable.hasPreviousMediaItem())
        assertTrue(navigable.isCommandAvailable(androidx.media3.common.Player.COMMAND_SEEK_TO_NEXT))
        assertTrue(navigable.isCommandAvailable(androidx.media3.common.Player.COMMAND_SEEK_TO_PREVIOUS))
        assertTrue(navigable.isCommandAvailable(androidx.media3.common.Player.COMMAND_SET_SHUFFLE_MODE))
        assertTrue(navigable.isCommandAvailable(androidx.media3.common.Player.COMMAND_SET_REPEAT_MODE))

        var injectedCommands: androidx.media3.common.Player.Commands? = null
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onAvailableCommandsChanged(availableCommands: androidx.media3.common.Player.Commands) {
                injectedCommands = availableCommands
            }
        }
        navigable.addListener(listener)
        capturedListener.captured.onAvailableCommandsChanged(androidx.media3.common.Player.Commands.EMPTY)

        assertNotNull(injectedCommands)
        assertTrue(injectedCommands!!.contains(androidx.media3.common.Player.COMMAND_SEEK_TO_NEXT))
        assertTrue(injectedCommands!!.contains(androidx.media3.common.Player.COMMAND_SEEK_TO_PREVIOUS))
        assertTrue(injectedCommands!!.contains(androidx.media3.common.Player.COMMAND_SET_SHUFFLE_MODE))
        assertTrue(injectedCommands!!.contains(androidx.media3.common.Player.COMMAND_SET_REPEAT_MODE))

        navigable.seekToNext()
        navigable.seekToPrevious()
        navigable.setShuffleModeEnabled(true)
        navigable.setRepeatMode(androidx.media3.common.Player.REPEAT_MODE_ONE)

        assertTrue(nextCalled)
        assertTrue(prevCalled)
        assertEquals(true, shuffleValue)
        assertEquals(androidx.media3.common.Player.REPEAT_MODE_ONE, repeatValue)

        navigable.removeListener(listener)
        verify(exactly = 1) { rawPlayer.removeListener(capturedListener.captured) }
    }

    @Test
    fun testEqualizerManagerPresetAndCustomBandUpdates() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val ds = UserPreferencesDataStore(context)
        val eqManager = com.example.player.EqualizerManager(context, ds, this)

        eqManager.selectPreset(com.example.player.EqualizerPreset.ROCK)
        assertEquals(com.example.player.EqualizerPreset.ROCK, eqManager.currentPreset.value)
        assertEquals(45, eqManager.bassLevel.value)
        assertEquals(30, eqManager.virtualizerLevel.value)
        assertEquals(listOf(70, 30, -35, 55, 80), eqManager.bandGains.value)

        // Adjusting any band switches preset cleanly to CUSTOM and clamps [-120, 120]
        eqManager.setBandGain(0, 150)
        assertEquals(com.example.player.EqualizerPreset.CUSTOM, eqManager.currentPreset.value)
        assertEquals(120, eqManager.bandGains.value[0])

        eqManager.setBandGain(4, -200)
        assertEquals(-120, eqManager.bandGains.value[4])

        // Toggle bypass & re-enable preserves custom gains
        eqManager.setEnabled(false)
        assertFalse(eqManager.isEnabled.value)
        eqManager.setEnabled(true)
        assertTrue(eqManager.isEnabled.value)
        assertEquals(120, eqManager.bandGains.value[0])

        eqManager.release()
    }
}
