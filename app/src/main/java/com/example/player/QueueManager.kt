package com.example.player

import androidx.media3.common.Player
import com.example.domain.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

/**
 * Manages playlist state, current index, shuffle, repeat, and track navigation.
 * Completely decoupled from audio playback hardware and UI.
 *
 * Shuffle uses a Fisher-Yates cycle with an inverse index map so [peekNextTrack],
 * [getNextTrack], [getPreviousTrack], and [setCurrentTrack] run in O(1) time with zero repeats
 * per cycle and deterministic crossfade previews.
 */
class QueueManager(
    private val random: Random = Random.Default
) {

    private val _playlist = MutableStateFlow<List<Track>>(emptyList())
    val playlist: StateFlow<List<Track>> = _playlist.asStateFlow()

    private val _shuffleModeEnabled = MutableStateFlow(false)
    val shuffleModeEnabled: StateFlow<Boolean> = _shuffleModeEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_ALL)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    var currentTrackIndex: Int = 0
        private set

    private var trackIndexById: HashMap<Long, Int> = HashMap()
    private var shuffleOrder: IntArray = IntArray(0)
    private var shufflePosByTrackIndex: IntArray = IntArray(0)
    private var shuffleCursor: Int = 0
    private var pendingNextShuffleOrder: IntArray? = null

    fun setPlaylist(tracks: List<Track>, startIndex: Int = 0): Track? {
        _playlist.value = tracks
        currentTrackIndex = if (tracks.isNotEmpty()) startIndex.coerceIn(0, tracks.lastIndex) else 0
        rebuildTrackIndexMap(tracks)
        pendingNextShuffleOrder = null
        if (_shuffleModeEnabled.value) {
            rebuildShuffleOrder(tracks.size, currentTrackIndex)
        } else {
            clearShuffleOrder()
        }
        return tracks.getOrNull(currentTrackIndex)
    }

    fun setShuffleMode(enabled: Boolean) {
        if (_shuffleModeEnabled.value == enabled) return
        _shuffleModeEnabled.value = enabled
        pendingNextShuffleOrder = null
        val size = _playlist.value.size
        if (enabled) {
            rebuildShuffleOrder(size, currentTrackIndex)
        } else {
            clearShuffleOrder()
        }
    }

    fun toggleShuffle(): Boolean {
        val next = !_shuffleModeEnabled.value
        setShuffleMode(next)
        return next
    }

    fun setRepeatMode(mode: Int) {
        _repeatMode.value = if (mode == Player.REPEAT_MODE_ONE) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_ALL
        }
    }

    fun toggleRepeat(): Int {
        val next = if (_repeatMode.value == Player.REPEAT_MODE_ALL) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_ALL
        }
        _repeatMode.value = next
        return next
    }

    fun setCurrentTrack(track: Track) {
        val idx = trackIndexById[track.id] ?: return
        currentTrackIndex = idx
        if (_shuffleModeEnabled.value && idx in shufflePosByTrackIndex.indices) {
            shuffleCursor = shufflePosByTrackIndex[idx]
            pendingNextShuffleOrder = null
        }
    }

    fun playNext(track: Track): Boolean {
        val current = _playlist.value
        if (current.isEmpty()) {
            setPlaylist(listOf(track), 0)
            return true
        }
        val mutable = current.toMutableList()
        val activeIdx = currentTrackIndex.coerceIn(0, mutable.lastIndex)
        val existingIdx = trackIndexById[track.id] ?: -1
        var adjustedActiveIdx = activeIdx
        val removedExisting = existingIdx != -1 && existingIdx != activeIdx
        if (removedExisting) {
            mutable.removeAt(existingIdx)
            if (existingIdx < adjustedActiveIdx) {
                adjustedActiveIdx--
            }
        }
        val insertIdx = (adjustedActiveIdx + 1).coerceIn(0, mutable.size)
        mutable.add(insertIdx, track)
        currentTrackIndex = adjustedActiveIdx
        _playlist.value = mutable
        rebuildTrackIndexMap(mutable)
        pendingNextShuffleOrder = null

        if (_shuffleModeEnabled.value) {
            if (shuffleOrder.size == current.size) {
                // Preserve existing shuffle order, remap shifted indices, and place inserted track right after cursor.
                val updated = ArrayList<Int>(mutable.size)
                for (oldIdx in shuffleOrder) {
                    if (removedExisting && oldIdx == existingIdx) continue
                    var mapped = oldIdx
                    if (removedExisting && mapped > existingIdx) mapped--
                    if (mapped >= insertIdx) mapped++
                    updated.add(mapped)
                }
                val newCursor = updated.indexOf(adjustedActiveIdx).coerceAtLeast(0)
                val targetPos = (newCursor + 1).coerceIn(0, updated.size)
                updated.add(targetPos, insertIdx)
                applyShuffleOrder(updated.toIntArray(), newCursor)
            } else {
                rebuildShuffleOrder(mutable.size, adjustedActiveIdx)
            }
        }
        return false
    }

    fun addToQueue(track: Track): Boolean {
        val current = _playlist.value
        if (current.isEmpty()) {
            setPlaylist(listOf(track), 0)
            return true
        }
        val updated = current + track
        val newIdx = updated.lastIndex
        _playlist.value = updated
        trackIndexById[track.id] = newIdx
        pendingNextShuffleOrder = null

        if (_shuffleModeEnabled.value) {
            if (shuffleOrder.size == current.size) {
                val nextOrder = IntArray(updated.size)
                shuffleOrder.copyInto(nextOrder)
                nextOrder[newIdx] = newIdx
                applyShuffleOrder(nextOrder, shuffleCursor)
            } else {
                rebuildShuffleOrder(updated.size, currentTrackIndex)
            }
        }
        return false
    }

    data class QueueRemovalResult(
        val removed: Track?,
        val removedCurrent: Boolean,
        val nextCurrentTrack: Track?
    )

    fun removeAt(index: Int): QueueRemovalResult {
        val current = _playlist.value
        if (index !in current.indices) {
            return QueueRemovalResult(
                removed = null,
                removedCurrent = false,
                nextCurrentTrack = current.getOrNull(currentTrackIndex)
            )
        }

        val mutable = current.toMutableList()
        val removed = mutable.removeAt(index)
        val wasCurrent = index == currentTrackIndex
        pendingNextShuffleOrder = null

        if (mutable.isEmpty()) {
            _playlist.value = emptyList()
            currentTrackIndex = 0
            trackIndexById = HashMap()
            clearShuffleOrder()
            return QueueRemovalResult(
                removed = removed,
                removedCurrent = wasCurrent,
                nextCurrentTrack = null
            )
        }

        if (_shuffleModeEnabled.value) {
            if (shuffleOrder.size == current.size) {
                val updated = ArrayList<Int>(mutable.size)
                for (oldIdx in shuffleOrder) {
                    if (oldIdx == index) continue
                    updated.add(if (oldIdx > index) oldIdx - 1 else oldIdx)
                }
                val newCursor = if (wasCurrent) {
                    shuffleCursor.coerceIn(0, updated.lastIndex)
                } else {
                    val shiftedCurrent = if (index < currentTrackIndex) currentTrackIndex - 1 else currentTrackIndex
                    updated.indexOf(shiftedCurrent).coerceAtLeast(0)
                }
                currentTrackIndex = updated[newCursor]
                _playlist.value = mutable
                rebuildTrackIndexMap(mutable)
                applyShuffleOrder(updated.toIntArray(), newCursor)
            } else {
                currentTrackIndex = if (index < currentTrackIndex) {
                    currentTrackIndex - 1
                } else {
                    currentTrackIndex.coerceIn(0, mutable.lastIndex)
                }
                _playlist.value = mutable
                rebuildTrackIndexMap(mutable)
                rebuildShuffleOrder(mutable.size, currentTrackIndex)
            }
        } else {
            currentTrackIndex = if (index < currentTrackIndex) {
                currentTrackIndex - 1
            } else {
                currentTrackIndex.coerceIn(0, mutable.lastIndex)
            }
            _playlist.value = mutable
            rebuildTrackIndexMap(mutable)
        }

        return QueueRemovalResult(
            removed = removed,
            removedCurrent = wasCurrent,
            nextCurrentTrack = mutable.getOrNull(currentTrackIndex)
        )
    }

    fun clearUpcoming(): Int {
        val current = _playlist.value
        if (current.size <= 1) return 0
        val active = current.getOrNull(currentTrackIndex) ?: current.first()
        val removedCount = current.size - 1
        _playlist.value = listOf(active)
        currentTrackIndex = 0
        rebuildTrackIndexMap(listOf(active))
        pendingNextShuffleOrder = null
        if (_shuffleModeEnabled.value) {
            applyShuffleOrder(intArrayOf(0), 0)
        } else {
            clearShuffleOrder()
        }
        return removedCount
    }

    fun peekNextTrack(currentTrack: Track?): Track? {
        val list = _playlist.value
        if (_repeatMode.value == Player.REPEAT_MODE_ONE) {
            return currentTrack ?: list.getOrNull(currentTrackIndex)
        }
        if (list.isEmpty()) return null

        val currentIdx = resolveCurrentIndex(list, currentTrack)
        if (currentIdx == -1) return list.firstOrNull()

        if (_shuffleModeEnabled.value) {
            if (list.size == 1) return list[currentIdx]
            ensureShuffleOrderReady(list.size, currentIdx)
            val nextCursor = shuffleCursor + 1
            if (nextCursor < shuffleOrder.size) {
                return list[shuffleOrder[nextCursor]]
            }
            if (_repeatMode.value == Player.REPEAT_MODE_ALL) {
                val nextOrder = getOrBuildPendingNextCycle(list.size, currentIdx)
                return list[nextOrder[0]]
            }
            return null
        }

        val nextIdx = currentIdx + 1
        return when {
            nextIdx < list.size -> list[nextIdx]
            _repeatMode.value == Player.REPEAT_MODE_ALL -> list.firstOrNull()
            else -> null
        }
    }

    fun getNextTrack(currentTrack: Track?): Track? {
        val list = _playlist.value
        if (_repeatMode.value == Player.REPEAT_MODE_ONE) {
            return currentTrack ?: list.getOrNull(currentTrackIndex)
        }
        if (list.isEmpty()) return null

        val currentIdx = resolveCurrentIndex(list, currentTrack)
        if (currentIdx == -1) return list.firstOrNull()

        if (_shuffleModeEnabled.value) {
            if (list.size == 1) return list[currentIdx]
            ensureShuffleOrderReady(list.size, currentIdx)
            val nextCursor = shuffleCursor + 1
            if (nextCursor < shuffleOrder.size) {
                shuffleCursor = nextCursor
                val nextIdx = shuffleOrder[nextCursor]
                currentTrackIndex = nextIdx
                return list[nextIdx]
            }
            if (_repeatMode.value == Player.REPEAT_MODE_ALL) {
                val nextOrder = getOrBuildPendingNextCycle(list.size, currentIdx)
                pendingNextShuffleOrder = null
                applyShuffleOrder(nextOrder, 0)
                val nextIdx = shuffleOrder[0]
                currentTrackIndex = nextIdx
                return list[nextIdx]
            }
            return null
        }

        val nextIdx = currentIdx + 1
        if (nextIdx < list.size) {
            currentTrackIndex = nextIdx
            return list[nextIdx]
        } else if (_repeatMode.value == Player.REPEAT_MODE_ALL) {
            currentTrackIndex = 0
            return list[0]
        }
        return null
    }

    fun getPreviousTrack(currentTrack: Track?): Track? {
        val list = _playlist.value
        if (list.isEmpty()) return null

        val currentIdx = resolveCurrentIndex(list, currentTrack)
        if (currentIdx == -1) return list.firstOrNull()

        if (_shuffleModeEnabled.value) {
            if (list.size == 1) return list[currentIdx]
            ensureShuffleOrderReady(list.size, currentIdx)
            val prevCursor = shuffleCursor - 1
            if (prevCursor >= 0) {
                shuffleCursor = prevCursor
                val prevIdx = shuffleOrder[prevCursor]
                currentTrackIndex = prevIdx
                return list[prevIdx]
            } else if (_repeatMode.value == Player.REPEAT_MODE_ALL) {
                shuffleCursor = shuffleOrder.lastIndex
                val lastIdx = shuffleOrder[shuffleCursor]
                currentTrackIndex = lastIdx
                return list[lastIdx]
            }
            return list[shuffleOrder[0]]
        }

        val prevIdx = currentIdx - 1
        if (prevIdx >= 0) {
            currentTrackIndex = prevIdx
            return list[prevIdx]
        } else if (_repeatMode.value == Player.REPEAT_MODE_ALL) {
            val lastIdx = list.lastIndex
            currentTrackIndex = lastIdx
            return list[lastIdx]
        }
        return list.firstOrNull()
    }

    private fun resolveCurrentIndex(list: List<Track>, currentTrack: Track?): Int {
        if (currentTrackIndex in list.indices) return currentTrackIndex
        val id = currentTrack?.id ?: return -1
        return trackIndexById[id] ?: -1
    }

    private fun rebuildTrackIndexMap(tracks: List<Track>) {
        val map = HashMap<Long, Int>((tracks.size * 4 / 3) + 1)
        for (i in tracks.indices) {
            // Preserve first-occurrence semantics matching previous indexOfFirst
            map.putIfAbsent(tracks[i].id, i)
        }
        trackIndexById = map
    }

    private fun ensureShuffleOrderReady(size: Int, currentIdx: Int) {
        if (shuffleOrder.size != size || shuffleCursor !in shuffleOrder.indices) {
            rebuildShuffleOrder(size, currentIdx)
        }
    }

    private fun rebuildShuffleOrder(size: Int, anchorIndex: Int) {
        if (size <= 0) {
            clearShuffleOrder()
            return
        }
        val order = IntArray(size) { it }
        if (anchorIndex in 0 until size) {
            val tmp = order[0]
            order[0] = order[anchorIndex]
            order[anchorIndex] = tmp
            // Fisher-Yates shuffle indices [1..size-1] keeping active track at position 0
            for (i in size - 1 downTo 2) {
                val j = random.nextInt(1, i + 1)
                val swap = order[i]
                order[i] = order[j]
                order[j] = swap
            }
        } else {
            fisherYates(order)
        }
        applyShuffleOrder(order, 0)
    }

    private fun getOrBuildPendingNextCycle(size: Int, avoidFirstIndex: Int): IntArray {
        val existing = pendingNextShuffleOrder
        if (existing != null && existing.size == size) {
            return existing
        }
        val order = IntArray(size) { it }
        fisherYates(order)
        if (size > 1 && order[0] == avoidFirstIndex) {
            val swapIdx = random.nextInt(1, size)
            val tmp = order[0]
            order[0] = order[swapIdx]
            order[swapIdx] = tmp
        }
        pendingNextShuffleOrder = order
        return order
    }

    private fun fisherYates(array: IntArray) {
        for (i in array.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = array[i]
            array[i] = array[j]
            array[j] = tmp
        }
    }

    private fun applyShuffleOrder(order: IntArray, cursor: Int) {
        shuffleOrder = order
        val inverse = IntArray(order.size)
        for (pos in order.indices) {
            inverse[order[pos]] = pos
        }
        shufflePosByTrackIndex = inverse
        shuffleCursor = if (order.isNotEmpty()) cursor.coerceIn(0, order.lastIndex) else 0
    }

    private fun clearShuffleOrder() {
        shuffleOrder = IntArray(0)
        shufflePosByTrackIndex = IntArray(0)
        shuffleCursor = 0
        pendingNextShuffleOrder = null
    }
}
