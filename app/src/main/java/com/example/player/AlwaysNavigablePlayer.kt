package com.example.player

import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import java.util.IdentityHashMap

class AlwaysNavigablePlayer(
    player: Player,
    private val onPlay: (() -> Unit)? = null,
    private val onPause: (() -> Unit)? = null,
    private val onNext: (() -> Unit)? = null,
    private val onPrevious: (() -> Unit)? = null,
    private val onSetShuffleMode: ((Boolean) -> Unit)? = null,
    private val onSetRepeatMode: ((Int) -> Unit)? = null,
    private val getRepeatModeOverride: (() -> Int)? = null,
    private val isSuppressingVolumeEvents: () -> Boolean = { false }
) : ForwardingPlayer(player) {

    private val wrappedListeners = IdentityHashMap<Player.Listener, Player.Listener>()

    private fun injectCommands(commands: Player.Commands): Player.Commands {
        return commands.buildUpon()
            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            .add(Player.COMMAND_SEEK_TO_NEXT)
            .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            .add(Player.COMMAND_SET_SHUFFLE_MODE)
            .add(Player.COMMAND_SET_REPEAT_MODE)
            .build()
    }

    override fun getAvailableCommands(): Player.Commands {
        return injectCommands(super.getAvailableCommands())
    }

    override fun isCommandAvailable(command: Int): Boolean {
        return when (command) {
            Player.COMMAND_SEEK_TO_PREVIOUS,
            Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_NEXT,
            Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SET_SHUFFLE_MODE,
            Player.COMMAND_SET_REPEAT_MODE -> true
            else -> super.isCommandAvailable(command)
        }
    }

    override fun addListener(listener: Player.Listener) {
        val wrapper = synchronized(wrappedListeners) {
            wrappedListeners.getOrPut(listener) {
                CommandInjectingListener(listener)
            }
        }
        super.addListener(wrapper)
    }

    override fun removeListener(listener: Player.Listener) {
        val wrapper = synchronized(wrappedListeners) {
            wrappedListeners.remove(listener)
        }
        super.removeListener(wrapper ?: listener)
    }

    override fun play() {
        if (onPlay != null) {
            onPlay.invoke()
        } else {
            super.play()
        }
    }

    override fun pause() {
        if (onPause != null) {
            onPause.invoke()
        } else {
            super.pause()
        }
    }

    override fun hasNextMediaItem(): Boolean = true

    override fun hasPreviousMediaItem(): Boolean = true

    override fun seekToNext() {
        seekToNextMediaItem()
    }

    override fun seekToNextMediaItem() {
        if (onNext != null) {
            onNext.invoke()
        } else if (super.hasNextMediaItem()) {
            super.seekToNextMediaItem()
        } else if (mediaItemCount > 0) {
            seekToDefaultPosition(0)
            play()
        }
    }

    override fun seekToPrevious() {
        seekToPreviousMediaItem()
    }

    override fun seekToPreviousMediaItem() {
        if (onPrevious != null) {
            onPrevious.invoke()
        } else if (currentPosition > 3000L) {
            seekTo(0L)
        } else if (super.hasPreviousMediaItem()) {
            super.seekToPreviousMediaItem()
        } else if (mediaItemCount > 0) {
            seekToDefaultPosition(mediaItemCount - 1)
            play()
        }
    }

    override fun setShuffleModeEnabled(shuffleModeEnabled: Boolean) {
        if (onSetShuffleMode != null) {
            onSetShuffleMode.invoke(shuffleModeEnabled)
        } else {
            super.setShuffleModeEnabled(shuffleModeEnabled)
        }
    }

    override fun getRepeatMode(): Int {
        return getRepeatModeOverride?.invoke() ?: super.getRepeatMode()
    }

    override fun setRepeatMode(repeatMode: Int) {
        if (onSetRepeatMode != null) {
            onSetRepeatMode.invoke(repeatMode)
        } else {
            super.setRepeatMode(repeatMode)
        }
    }

    private inner class CommandInjectingListener(
        private val delegate: Player.Listener
    ) : Player.Listener by delegate {
        override fun onAvailableCommandsChanged(availableCommands: Player.Commands) {
            delegate.onAvailableCommandsChanged(injectCommands(availableCommands))
        }

        override fun onVolumeChanged(volume: Float) {
            if (isSuppressingVolumeEvents()) return
            delegate.onVolumeChanged(volume)
        }

        override fun onEvents(player: Player, events: Player.Events) {
            if (isSuppressingVolumeEvents() &&
                events.size() == 1 &&
                events.contains(Player.EVENT_VOLUME_CHANGED)
            ) {
                return
            }
            delegate.onEvents(this@AlwaysNavigablePlayer, events)
        }
    }
}
