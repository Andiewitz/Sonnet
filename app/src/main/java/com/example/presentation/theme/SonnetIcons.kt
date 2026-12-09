package com.example.presentation.theme

import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Custom SF-Symbols-inspired vector icon set tailored for Sonnet's Apple Music aesthetic.
 * - Filled glyphs: transport controls, active bottom-bar tabs, and liked heart state.
 * - Outlined glyphs: uniform rounded-cap strokes for chrome, lists, and secondary actions.
 */
object SonnetIcons {

    // --- Navigation Tabs ---

    val HomeOutline: ImageVector by lazy {
        buildSonnetIcon("SonnetHomeOutline") {
            strokePath(strokeWidth = 1.9f) {
                moveTo(3.5f, 10.6f)
                lineTo(11.15f, 4.1f)
                curveTo(11.65f, 3.68f, 12.35f, 3.68f, 12.85f, 4.1f)
                lineTo(20.5f, 10.6f)
                moveTo(5.2f, 9.3f)
                lineTo(5.2f, 18.3f)
                curveTo(5.2f, 19.35f, 6.05f, 20.2f, 7.1f, 20.2f)
                lineTo(9.8f, 20.2f)
                lineTo(9.8f, 15.0f)
                curveTo(9.8f, 14.0f, 10.6f, 13.2f, 11.6f, 13.2f)
                lineTo(12.4f, 13.2f)
                curveTo(13.4f, 13.2f, 14.2f, 14.0f, 14.2f, 15.0f)
                lineTo(14.2f, 20.2f)
                lineTo(16.9f, 20.2f)
                curveTo(17.95f, 20.2f, 18.8f, 19.35f, 18.8f, 18.3f)
                lineTo(18.8f, 9.3f)
            }
        }
    }

    val HomeFilled: ImageVector by lazy {
        buildSonnetIcon("SonnetHomeFilled") {
            fillPath(PathFillType.EvenOdd) {
                moveTo(3.5f, 10.4f)
                lineTo(11.05f, 3.95f)
                curveTo(11.6f, 3.48f, 12.4f, 3.48f, 12.95f, 3.95f)
                lineTo(20.5f, 10.4f)
                curveTo(20.9f, 10.75f, 21.1f, 11.25f, 21.1f, 11.78f)
                lineTo(21.1f, 11.8f)
                curveTo(21.1f, 12.45f, 20.45f, 12.9f, 19.8f, 12.8f)
                lineTo(19.2f, 12.7f)
                lineTo(19.2f, 18.4f)
                curveTo(19.2f, 19.55f, 18.25f, 20.5f, 17.1f, 20.5f)
                lineTo(6.9f, 20.5f)
                curveTo(5.75f, 20.5f, 4.8f, 19.55f, 4.8f, 18.4f)
                lineTo(4.8f, 12.7f)
                lineTo(4.2f, 12.8f)
                curveTo(3.55f, 12.9f, 2.9f, 12.45f, 2.9f, 11.8f)
                curveTo(2.9f, 11.25f, 3.1f, 10.75f, 3.5f, 10.4f)
                close()
                // Inner rounded doorway cutout
                roundedRectSubpath(left = 10.2f, top = 13.8f, right = 13.8f, bottom = 20.5f, r = 1.6f)
            }
        }
    }

    val LibraryOutline: ImageVector by lazy {
        buildSonnetIcon("SonnetLibraryOutline") {
            strokePath(strokeWidth = 1.85f) {
                // Stacked top edges
                moveTo(7.2f, 4.0f)
                lineTo(16.8f, 4.0f)
                moveTo(5.4f, 6.7f)
                lineTo(18.6f, 6.7f)
                // Main rounded card
                roundedRectSubpath(left = 3.8f, top = 9.3f, right = 20.2f, bottom = 20.5f, r = 2.4f)
            }
            strokePath(strokeWidth = 1.7f) {
                // Beamed music note inside
                circleSubpath(cx = 9.4f, cy = 17.1f, r = 1.25f)
                circleSubpath(cx = 14.5f, cy = 16.4f, r = 1.25f)
                moveTo(10.65f, 17.1f)
                lineTo(10.65f, 12.5f)
                lineTo(15.75f, 11.8f)
                lineTo(15.75f, 16.4f)
            }
        }
    }

    val LibraryFilled: ImageVector by lazy {
        buildSonnetIcon("SonnetLibraryFilled") {
            strokePath(strokeWidth = 1.9f) {
                moveTo(7.0f, 3.9f)
                lineTo(17.0f, 3.9f)
                moveTo(5.3f, 6.6f)
                lineTo(18.7f, 6.6f)
            }
            fillPath(PathFillType.EvenOdd) {
                roundedRectSubpath(left = 3.8f, top = 9.2f, right = 20.2f, bottom = 20.6f, r = 2.5f)
                // Cut out music note inside solid card
                circleSubpath(cx = 9.2f, cy = 17.2f, r = 1.55f)
                circleSubpath(cx = 14.7f, cy = 16.4f, r = 1.55f)
                moveTo(9.9f, 17.0f)
                lineTo(9.9f, 12.0f)
                lineTo(16.2f, 11.2f)
                lineTo(16.2f, 16.2f)
                lineTo(14.8f, 16.2f)
                lineTo(14.8f, 12.75f)
                lineTo(11.3f, 13.2f)
                lineTo(11.3f, 17.0f)
                close()
            }
        }
    }

    val SettingsOutline: ImageVector by lazy {
        buildSonnetIcon("SonnetSettingsOutline") {
            strokePath(strokeWidth = 1.85f) {
                gearPerimeterSubpath(teeth = 8, outerR = 9.3f, innerR = 7.0f)
                circleSubpath(cx = 12f, cy = 12f, r = 3.0f)
            }
        }
    }

    val SettingsFilled: ImageVector by lazy {
        buildSonnetIcon("SonnetSettingsFilled") {
            fillPath(PathFillType.EvenOdd) {
                gearPerimeterSubpath(teeth = 8, outerR = 9.8f, innerR = 7.3f)
                circleSubpath(cx = 12f, cy = 12f, r = 3.3f)
            }
        }
    }

    val SearchOutline: ImageVector by lazy {
        buildSonnetIcon("SonnetSearchOutline") {
            strokePath(strokeWidth = 1.95f) {
                circleSubpath(cx = 10.6f, cy = 10.6f, r = 6.2f)
                moveTo(15.2f, 15.2f)
                lineTo(20.1f, 20.1f)
            }
        }
    }

    val SearchFilled: ImageVector by lazy {
        buildSonnetIcon("SonnetSearchFilled") {
            strokePath(strokeWidth = 2.65f) {
                circleSubpath(cx = 10.6f, cy = 10.6f, r = 6.1f)
                moveTo(15.2f, 15.2f)
                lineTo(20.1f, 20.1f)
            }
        }
    }

    // --- Transport Controls (Filled Apple Music Silhouettes) ---

    val PlayFilled: ImageVector by lazy {
        buildSonnetIcon("SonnetPlayFilled") {
            fillPath {
                moveTo(7.3f, 6.2f)
                curveTo(7.3f, 4.9f, 8.75f, 4.1f, 9.85f, 4.8f)
                lineTo(18.6f, 10.6f)
                curveTo(19.65f, 11.3f, 19.65f, 12.7f, 18.6f, 13.4f)
                lineTo(9.85f, 19.2f)
                curveTo(8.75f, 19.9f, 7.3f, 19.1f, 7.3f, 17.8f)
                close()
            }
        }
    }

    val PauseFilled: ImageVector by lazy {
        buildSonnetIcon("SonnetPauseFilled") {
            fillPath {
                roundedRectSubpath(left = 6.4f, top = 4.8f, right = 10.3f, bottom = 19.2f, r = 1.6f)
                roundedRectSubpath(left = 13.7f, top = 4.8f, right = 17.6f, bottom = 19.2f, r = 1.6f)
            }
        }
    }

    val FastForwardFilled: ImageVector by lazy {
        buildSonnetIcon("SonnetFastForwardFilled") {
            fillPath {
                // First rounded triangle
                moveTo(2.9f, 7.5f)
                curveTo(2.9f, 6.45f, 4.05f, 5.8f, 4.95f, 6.38f)
                lineTo(11.35f, 10.85f)
                curveTo(12.1f, 11.38f, 12.1f, 12.62f, 11.35f, 13.15f)
                lineTo(4.95f, 17.62f)
                curveTo(4.05f, 18.2f, 2.9f, 17.55f, 2.9f, 16.5f)
                close()
                // Second rounded triangle
                moveTo(11.9f, 7.5f)
                curveTo(11.9f, 6.45f, 13.05f, 5.8f, 13.95f, 6.38f)
                lineTo(20.35f, 10.85f)
                curveTo(21.1f, 11.38f, 21.1f, 12.62f, 20.35f, 13.15f)
                lineTo(13.95f, 17.62f)
                curveTo(13.05f, 18.2f, 11.9f, 17.55f, 11.9f, 16.5f)
                close()
            }
        }
    }

    val RewindFilled: ImageVector by lazy {
        buildSonnetIcon("SonnetRewindFilled") {
            fillPath {
                // Left rounded triangle
                moveTo(12.1f, 7.5f)
                curveTo(12.1f, 6.45f, 10.95f, 5.8f, 10.05f, 6.38f)
                lineTo(3.65f, 10.85f)
                curveTo(2.9f, 11.38f, 2.9f, 12.62f, 3.65f, 13.15f)
                lineTo(10.05f, 17.62f)
                curveTo(10.95f, 18.2f, 12.1f, 17.55f, 12.1f, 16.5f)
                close()
                // Right rounded triangle
                moveTo(21.1f, 7.5f)
                curveTo(21.1f, 6.45f, 19.95f, 5.8f, 19.05f, 6.38f)
                lineTo(12.65f, 10.85f)
                curveTo(11.9f, 11.38f, 11.9f, 12.62f, 12.65f, 13.15f)
                lineTo(19.05f, 17.62f)
                curveTo(19.95f, 18.2f, 21.1f, 17.55f, 21.1f, 16.5f)
                close()
            }
        }
    }

    val SkipNextFilled: ImageVector by lazy {
        buildSonnetIcon("SonnetSkipNextFilled") {
            fillPath {
                moveTo(5.2f, 6.9f)
                curveTo(5.2f, 5.75f, 6.45f, 5.05f, 7.42f, 5.68f)
                lineTo(14.8f, 10.78f)
                curveTo(15.65f, 11.36f, 15.65f, 12.64f, 14.8f, 13.22f)
                lineTo(7.42f, 18.32f)
                curveTo(6.45f, 18.95f, 5.2f, 18.25f, 5.2f, 17.1f)
                close()
                roundedRectSubpath(left = 16.6f, top = 5.6f, right = 18.9f, bottom = 18.4f, r = 1.15f)
            }
        }
    }

    // --- Heart (Replaces Star) ---

    val HeartOutline: ImageVector by lazy {
        buildSonnetIcon("SonnetHeartOutline") {
            strokePath(strokeWidth = 1.95f) {
                moveTo(12.0f, 19.8f)
                curveTo(11.7f, 19.8f, 11.4f, 19.65f, 11.1f, 19.4f)
                curveTo(6.35f, 15.55f, 3.5f, 12.75f, 3.5f, 9.0f)
                curveTo(3.5f, 6.2f, 5.65f, 4.2f, 8.2f, 4.2f)
                curveTo(9.85f, 4.2f, 11.2f, 5.05f, 12.0f, 6.3f)
                curveTo(12.8f, 5.05f, 14.15f, 4.2f, 15.8f, 4.2f)
                curveTo(18.35f, 4.2f, 20.5f, 6.2f, 20.5f, 9.0f)
                curveTo(20.5f, 12.75f, 17.65f, 15.55f, 12.9f, 19.4f)
                curveTo(12.6f, 19.65f, 12.3f, 19.8f, 12.0f, 19.8f)
                close()
            }
        }
    }

    val HeartFilled: ImageVector by lazy {
        buildSonnetIcon("SonnetHeartFilled") {
            fillPath {
                moveTo(12.0f, 20.3f)
                curveTo(11.68f, 20.3f, 11.35f, 20.15f, 11.05f, 19.9f)
                curveTo(6.1f, 15.85f, 3.1f, 12.9f, 3.1f, 8.95f)
                curveTo(3.1f, 6.0f, 5.35f, 3.85f, 8.05f, 3.85f)
                curveTo(9.78f, 3.85f, 11.18f, 4.72f, 12.0f, 6.05f)
                curveTo(12.82f, 4.72f, 14.22f, 3.85f, 15.95f, 3.85f)
                curveTo(18.65f, 3.85f, 20.9f, 6.0f, 20.9f, 8.95f)
                curveTo(20.9f, 12.9f, 17.9f, 15.85f, 12.95f, 19.9f)
                curveTo(12.65f, 20.15f, 12.32f, 20.3f, 12.0f, 20.3f)
                close()
            }
        }
    }

    // --- Shuffle, Repeat, Queue ---

    val Shuffle: ImageVector by lazy {
        buildSonnetIcon("SonnetShuffle") {
            strokePath(strokeWidth = 1.9f) {
                moveTo(3.5f, 16.8f)
                lineTo(6.6f, 16.8f)
                curveTo(8.1f, 16.8f, 9.2f, 15.8f, 10.1f, 14.3f)
                lineTo(13.9f, 9.7f)
                curveTo(14.8f, 8.2f, 15.9f, 7.2f, 17.4f, 7.2f)
                lineTo(20.3f, 7.2f)

                moveTo(3.5f, 7.2f)
                lineTo(6.6f, 7.2f)
                curveTo(8.1f, 7.2f, 9.2f, 8.2f, 10.1f, 9.7f)
                lineTo(13.9f, 14.3f)
                curveTo(14.8f, 15.8f, 15.9f, 16.8f, 17.4f, 16.8f)
                lineTo(20.3f, 16.8f)

                // Arrowheads
                moveTo(17.9f, 4.8f)
                lineTo(20.5f, 7.2f)
                lineTo(17.9f, 9.6f)
                moveTo(17.9f, 14.4f)
                lineTo(20.5f, 16.8f)
                lineTo(17.9f, 19.2f)
            }
        }
    }

    val Repeat: ImageVector by lazy {
        buildSonnetIcon("SonnetRepeat") {
            strokePath(strokeWidth = 1.9f) {
                moveTo(17.2f, 4.4f)
                lineTo(19.8f, 6.8f)
                lineTo(17.2f, 9.2f)
                moveTo(4.0f, 11.4f)
                lineTo(4.0f, 10.0f)
                curveTo(4.0f, 8.2f, 5.45f, 6.8f, 7.2f, 6.8f)
                lineTo(19.5f, 6.8f)

                moveTo(6.8f, 19.6f)
                lineTo(4.2f, 17.2f)
                lineTo(6.8f, 14.8f)
                moveTo(20.0f, 12.6f)
                lineTo(20.0f, 14.0f)
                curveTo(20.0f, 15.8f, 18.55f, 17.2f, 16.8f, 17.2f)
                lineTo(4.5f, 17.2f)
            }
        }
    }

    val RepeatOne: ImageVector by lazy {
        buildSonnetIcon("SonnetRepeatOne") {
            strokePath(strokeWidth = 1.9f) {
                moveTo(17.2f, 4.4f)
                lineTo(19.8f, 6.8f)
                lineTo(17.2f, 9.2f)
                moveTo(4.0f, 11.4f)
                lineTo(4.0f, 10.0f)
                curveTo(4.0f, 8.2f, 5.45f, 6.8f, 7.2f, 6.8f)
                lineTo(19.5f, 6.8f)

                moveTo(6.8f, 19.6f)
                lineTo(4.2f, 17.2f)
                lineTo(6.8f, 14.8f)
                moveTo(20.0f, 12.6f)
                lineTo(20.0f, 14.0f)
                curveTo(20.0f, 15.8f, 18.55f, 17.2f, 16.8f, 17.2f)
                lineTo(4.5f, 17.2f)

                // Crisp centered "1"
                moveTo(11.1f, 10.5f)
                lineTo(12.2f, 9.6f)
                lineTo(12.2f, 14.5f)
            }
        }
    }

    val Queue: ImageVector by lazy {
        buildSonnetIcon("SonnetQueue") {
            // Small rounded play triangle at top-left
            fillPath {
                moveTo(4.0f, 5.1f)
                curveTo(4.0f, 4.5f, 4.65f, 4.15f, 5.15f, 4.48f)
                lineTo(8.3f, 6.38f)
                curveTo(8.75f, 6.65f, 8.75f, 7.35f, 8.3f, 7.62f)
                lineTo(5.15f, 9.52f)
                curveTo(4.65f, 9.85f, 4.0f, 9.5f, 4.0f, 8.9f)
                close()
            }
            strokePath(strokeWidth = 2.0f) {
                moveTo(10.8f, 7.0f)
                lineTo(20.0f, 7.0f)
                moveTo(4.2f, 12.2f)
                lineTo(20.0f, 12.2f)
                moveTo(4.2f, 17.4f)
                lineTo(20.0f, 17.4f)
            }
        }
    }

    // --- Delegates to SonnetActionIcons for Browse, Actions & Settings ---

    val ChevronLeft: ImageVector get() = SonnetActionIcons.ChevronLeft
    val ChevronRight: ImageVector get() = SonnetActionIcons.ChevronRight
    val Ellipsis: ImageVector get() = SonnetActionIcons.Ellipsis
    val MoreVertical: ImageVector get() = SonnetActionIcons.MoreVertical
    val Share: ImageVector get() = SonnetActionIcons.Share
    val PlaylistAdd: ImageVector get() = SonnetActionIcons.PlaylistAdd
    val Person: ImageVector get() = SonnetActionIcons.Person
    val Album: ImageVector get() = SonnetActionIcons.Album
    val MusicNote: ImageVector get() = SonnetActionIcons.MusicNote
    val MusicLibrary: ImageVector get() = SonnetActionIcons.MusicLibrary
    val Plus: ImageVector get() = SonnetActionIcons.Plus
    val Check: ImageVector get() = SonnetActionIcons.Check
    val Close: ImageVector get() = SonnetActionIcons.Close
    val Grid: ImageVector get() = SonnetActionIcons.Grid
    val List: ImageVector get() = SonnetActionIcons.List
    val Refresh: ImageVector get() = SonnetActionIcons.Refresh
    val Reset: ImageVector get() = SonnetActionIcons.Reset
    val VolumeUp: ImageVector get() = SonnetActionIcons.VolumeUp
    val Crossfade: ImageVector get() = SonnetActionIcons.Crossfade
    val Info: ImageVector get() = SonnetActionIcons.Info
    val SearchOff: ImageVector get() = SonnetActionIcons.SearchOff
    val Sort: ImageVector get() = SonnetActionIcons.Sort
    val PlayNext: ImageVector get() = SonnetActionIcons.PlayNext
    val AddToQueue: ImageVector get() = SonnetActionIcons.AddToQueue
    val Trash: ImageVector get() = SonnetActionIcons.Trash
    val Sparkles: ImageVector get() = SonnetActionIcons.Sparkles
    val ChartBar: ImageVector get() = SonnetActionIcons.ChartBar
    val Waveform: ImageVector get() = SonnetActionIcons.Waveform
    val NoteEdit: ImageVector get() = SonnetActionIcons.NoteEdit
    val Camera: ImageVector get() = SonnetActionIcons.Camera
    val Gemini: ImageVector get() = SonnetActionIcons.Gemini
    val SleepTimer: ImageVector get() = SonnetActionIcons.SleepTimer
}
