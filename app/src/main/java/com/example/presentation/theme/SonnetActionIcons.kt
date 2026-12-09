package com.example.presentation.theme

import androidx.compose.ui.graphics.vector.ImageVector

internal object SonnetActionIcons {

    val ChevronLeft: ImageVector by lazy {
        buildSonnetIcon("SonnetChevronLeft", autoMirror = true) {
            strokePath(strokeWidth = 2.1f) {
                moveTo(14.8f, 5.6f)
                lineTo(8.5f, 12.0f)
                lineTo(14.8f, 18.4f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        buildSonnetIcon("SonnetChevronRight", autoMirror = true) {
            strokePath(strokeWidth = 2.0f) {
                moveTo(9.4f, 6.2f)
                lineTo(15.2f, 12.0f)
                lineTo(9.4f, 17.8f)
            }
        }
    }

    val Ellipsis: ImageVector by lazy {
        buildSonnetIcon("SonnetEllipsis") {
            fillPath {
                circleSubpath(cx = 5.8f, cy = 12f, r = 1.65f)
                circleSubpath(cx = 12.0f, cy = 12f, r = 1.65f)
                circleSubpath(cx = 18.2f, cy = 12f, r = 1.65f)
            }
        }
    }

    val MoreVertical: ImageVector by lazy {
        buildSonnetIcon("SonnetMoreVertical") {
            fillPath {
                circleSubpath(cx = 12f, cy = 5.8f, r = 1.55f)
                circleSubpath(cx = 12f, cy = 12.0f, r = 1.55f)
                circleSubpath(cx = 12f, cy = 18.2f, r = 1.55f)
            }
        }
    }

    val Share: ImageVector by lazy {
        buildSonnetIcon("SonnetShare") {
            strokePath(strokeWidth = 1.85f) {
                // Upward stem & chevron (SF square.and.arrow.up)
                moveTo(12.0f, 14.5f)
                lineTo(12.0f, 3.8f)
                moveTo(8.4f, 7.2f)
                lineTo(12.0f, 3.6f)
                lineTo(15.6f, 7.2f)
                // Open-top rounded box
                moveTo(8.5f, 10.2f)
                lineTo(6.8f, 10.2f)
                curveTo(5.7f, 10.2f, 4.8f, 11.1f, 4.8f, 12.2f)
                lineTo(4.8f, 18.4f)
                curveTo(4.8f, 19.5f, 5.7f, 20.4f, 6.8f, 20.4f)
                lineTo(17.2f, 20.4f)
                curveTo(18.3f, 20.4f, 19.2f, 19.5f, 19.2f, 18.4f)
                lineTo(19.2f, 12.2f)
                curveTo(19.2f, 11.1f, 18.3f, 10.2f, 17.2f, 10.2f)
                lineTo(15.5f, 10.2f)
            }
        }
    }

    val PlaylistAdd: ImageVector by lazy {
        buildSonnetIcon("SonnetPlaylistAdd", autoMirror = true) {
            strokePath(strokeWidth = 1.9f) {
                moveTo(4.0f, 7.0f)
                lineTo(16.0f, 7.0f)
                moveTo(4.0f, 12.0f)
                lineTo(16.0f, 12.0f)
                moveTo(4.0f, 17.0f)
                lineTo(11.5f, 17.0f)
                // Plus glyph bottom-right
                moveTo(16.8f, 13.8f)
                lineTo(16.8f, 19.8f)
                moveTo(13.8f, 16.8f)
                lineTo(19.8f, 16.8f)
            }
        }
    }

    val Person: ImageVector by lazy {
        buildSonnetIcon("SonnetPerson") {
            strokePath(strokeWidth = 1.85f) {
                circleSubpath(cx = 12f, cy = 7.6f, r = 3.6f)
                moveTo(4.8f, 19.6f)
                curveTo(5.3f, 15.8f, 8.2f, 13.8f, 12.0f, 13.8f)
                curveTo(15.8f, 13.8f, 18.7f, 15.8f, 19.2f, 19.6f)
            }
        }
    }

    val Album: ImageVector by lazy {
        buildSonnetIcon("SonnetAlbum") {
            strokePath(strokeWidth = 1.85f) {
                circleSubpath(cx = 12f, cy = 12f, r = 8.6f)
                circleSubpath(cx = 12f, cy = 12f, r = 2.6f)
            }
        }
    }

    val MusicNote: ImageVector by lazy {
        buildSonnetIcon("SonnetMusicNote") {
            strokePath(strokeWidth = 1.85f) {
                circleSubpath(cx = 8.2f, cy = 17.2f, r = 2.5f)
                circleSubpath(cx = 16.4f, cy = 15.8f, r = 2.5f)
                moveTo(10.7f, 17.2f)
                lineTo(10.7f, 6.4f)
                lineTo(18.9f, 4.9f)
                lineTo(18.9f, 15.8f)
                moveTo(10.7f, 9.6f)
                lineTo(18.9f, 8.1f)
            }
        }
    }

    val MusicLibrary: ImageVector by lazy {
        buildSonnetIcon("SonnetMusicLibrary") {
            strokePath(strokeWidth = 1.85f) {
                moveTo(6.8f, 4.4f)
                lineTo(17.2f, 4.4f)
                roundedRectSubpath(left = 4.2f, top = 7.4f, right = 19.8f, bottom = 20.2f, r = 2.5f)
                circleSubpath(cx = 9.5f, cy = 16.2f, r = 1.6f)
                circleSubpath(cx = 14.5f, cy = 15.4f, r = 1.6f)
                moveTo(11.1f, 16.2f)
                lineTo(11.1f, 11.4f)
                lineTo(16.1f, 10.6f)
                lineTo(16.1f, 15.4f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        buildSonnetIcon("SonnetPlus") {
            strokePath(strokeWidth = 2.0f) {
                moveTo(12f, 5.2f)
                lineTo(12f, 18.8f)
                moveTo(5.2f, 12f)
                lineTo(18.8f, 12f)
            }
        }
    }

    val Check: ImageVector by lazy {
        buildSonnetIcon("SonnetCheck") {
            strokePath(strokeWidth = 2.1f) {
                moveTo(5.2f, 12.6f)
                lineTo(9.8f, 17.2f)
                lineTo(18.8f, 7.2f)
            }
        }
    }

    val Close: ImageVector by lazy {
        buildSonnetIcon("SonnetClose") {
            strokePath(strokeWidth = 2.0f) {
                moveTo(6.2f, 6.2f)
                lineTo(17.8f, 17.8f)
                moveTo(17.8f, 6.2f)
                lineTo(6.2f, 17.8f)
            }
        }
    }

    val Grid: ImageVector by lazy {
        buildSonnetIcon("SonnetGrid") {
            strokePath(strokeWidth = 1.8f) {
                roundedRectSubpath(left = 4.2f, top = 4.2f, right = 10.6f, bottom = 10.6f, r = 1.8f)
                roundedRectSubpath(left = 13.4f, top = 4.2f, right = 19.8f, bottom = 10.6f, r = 1.8f)
                roundedRectSubpath(left = 4.2f, top = 13.4f, right = 10.6f, bottom = 19.8f, r = 1.8f)
                roundedRectSubpath(left = 13.4f, top = 13.4f, right = 19.8f, bottom = 19.8f, r = 1.8f)
            }
        }
    }

    val List: ImageVector by lazy {
        buildSonnetIcon("SonnetList", autoMirror = true) {
            fillPath {
                circleSubpath(cx = 5.0f, cy = 7.0f, r = 1.25f)
                circleSubpath(cx = 5.0f, cy = 12.0f, r = 1.25f)
                circleSubpath(cx = 5.0f, cy = 17.0f, r = 1.25f)
            }
            strokePath(strokeWidth = 1.95f) {
                moveTo(9.0f, 7.0f)
                lineTo(19.5f, 7.0f)
                moveTo(9.0f, 12.0f)
                lineTo(19.5f, 12.0f)
                moveTo(9.0f, 17.0f)
                lineTo(19.5f, 17.0f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        buildSonnetIcon("SonnetRefresh") {
            strokePath(strokeWidth = 1.9f) {
                // Clockwise circular arc (~290 deg)
                moveTo(19.0f, 9.2f)
                arcTo(
                    horizontalEllipseRadius = 7.4f,
                    verticalEllipseRadius = 7.4f,
                    theta = 0f,
                    isMoreThanHalf = true,
                    isPositiveArc = false,
                    x1 = 19.2f,
                    y1 = 14.2f
                )
                // Arrowhead at top-right
                moveTo(15.6f, 9.2f)
                lineTo(19.4f, 9.2f)
                lineTo(19.4f, 5.4f)
            }
        }
    }

    val Reset: ImageVector by lazy {
        buildSonnetIcon("SonnetReset") {
            strokePath(strokeWidth = 1.9f) {
                // Counter-clockwise circular arc (~290 deg)
                moveTo(5.0f, 9.2f)
                arcTo(
                    horizontalEllipseRadius = 7.4f,
                    verticalEllipseRadius = 7.4f,
                    theta = 0f,
                    isMoreThanHalf = true,
                    isPositiveArc = true,
                    x1 = 4.8f,
                    y1 = 14.2f
                )
                // Arrowhead at top-left
                moveTo(8.4f, 9.2f)
                lineTo(4.6f, 9.2f)
                lineTo(4.6f, 5.4f)
            }
        }
    }

    val VolumeUp: ImageVector by lazy {
        buildSonnetIcon("SonnetVolumeUp", autoMirror = true) {
            strokePath(strokeWidth = 1.85f) {
                // Speaker cone
                moveTo(4.2f, 9.8f)
                lineTo(7.4f, 9.8f)
                lineTo(11.6f, 6.2f)
                curveTo(12.2f, 5.7f, 13.0f, 6.1f, 13.0f, 6.9f)
                lineTo(13.0f, 17.1f)
                curveTo(13.0f, 17.9f, 12.2f, 18.3f, 11.6f, 17.8f)
                lineTo(7.4f, 14.2f)
                lineTo(4.2f, 14.2f)
                curveTo(3.6f, 14.2f, 3.2f, 13.8f, 3.2f, 13.2f)
                lineTo(3.2f, 10.8f)
                curveTo(3.2f, 10.2f, 3.6f, 9.8f, 4.2f, 9.8f)
                close()
                // Two wave arcs
                moveTo(15.8f, 9.3f)
                curveTo(16.9f, 10.6f, 16.9f, 13.4f, 15.8f, 14.7f)
                moveTo(18.5f, 7.2f)
                curveTo(20.6f, 9.7f, 20.6f, 14.3f, 18.5f, 16.8f)
            }
        }
    }

    val Crossfade: ImageVector by lazy {
        buildSonnetIcon("SonnetCrossfade") {
            strokePath(strokeWidth = 1.85f) {
                circleSubpath(cx = 9.2f, cy = 12f, r = 5.4f)
                circleSubpath(cx = 14.8f, cy = 12f, r = 5.4f)
            }
        }
    }

    val Info: ImageVector by lazy {
        buildSonnetIcon("SonnetInfo") {
            strokePath(strokeWidth = 1.85f) {
                circleSubpath(cx = 12f, cy = 12f, r = 8.6f)
                moveTo(12f, 11.4f)
                lineTo(12f, 16.2f)
            }
            fillPath {
                circleSubpath(cx = 12f, cy = 8.1f, r = 1.05f)
            }
        }
    }

    val SearchOff: ImageVector by lazy {
        buildSonnetIcon("SonnetSearchOff") {
            strokePath(strokeWidth = 1.85f) {
                circleSubpath(cx = 10.6f, cy = 10.6f, r = 6.0f)
                moveTo(15.1f, 15.1f)
                lineTo(19.8f, 19.8f)
                moveTo(4.5f, 19.5f)
                lineTo(19.5f, 4.5f)
            }
        }
    }

    val Sort: ImageVector by lazy {
        buildSonnetIcon("SonnetSort") {
            strokePath(strokeWidth = 1.95f) {
                // SF line.3.horizontal.decrease aesthetic
                moveTo(4.0f, 7.2f)
                lineTo(20.0f, 7.2f)
                moveTo(6.8f, 12.0f)
                lineTo(17.2f, 12.0f)
                moveTo(9.8f, 16.8f)
                lineTo(14.2f, 16.8f)
            }
        }
    }

    val PlayNext: ImageVector by lazy {
        buildSonnetIcon("SonnetPlayNext", autoMirror = true) {
            strokePath(strokeWidth = 1.9f) {
                // Top queue insertion bar
                moveTo(12.2f, 7.0f)
                lineTo(20.0f, 7.0f)
                // Curved arrow pointing into top slot
                moveTo(4.4f, 11.4f)
                curveTo(4.4f, 8.5f, 6.1f, 7.0f, 9.6f, 7.0f)
                moveTo(7.4f, 4.7f)
                lineTo(9.8f, 7.0f)
                lineTo(7.4f, 9.3f)
                // Remaining queue lines
                moveTo(4.4f, 13.0f)
                lineTo(20.0f, 13.0f)
                moveTo(4.4f, 17.8f)
                lineTo(20.0f, 17.8f)
            }
        }
    }

    val AddToQueue: ImageVector by lazy {
        buildSonnetIcon("SonnetAddToQueue", autoMirror = true) {
            strokePath(strokeWidth = 1.9f) {
                // Existing queue lines
                moveTo(4.4f, 6.8f)
                lineTo(20.0f, 6.8f)
                moveTo(4.4f, 11.6f)
                lineTo(20.0f, 11.6f)
                // Curved arrow pointing into bottom slot
                moveTo(4.4f, 13.2f)
                curveTo(4.4f, 16.1f, 6.1f, 17.6f, 9.6f, 17.6f)
                moveTo(7.4f, 15.3f)
                lineTo(9.8f, 17.6f)
                lineTo(7.4f, 19.9f)
                // Bottom queue append bar
                moveTo(12.2f, 17.6f)
                lineTo(20.0f, 17.6f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        buildSonnetIcon("SonnetTrash") {
            strokePath(strokeWidth = 1.85f) {
                // Top handle & lid bar
                moveTo(9.2f, 6.4f)
                lineTo(9.2f, 4.8f)
                curveTo(9.2f, 4.15f, 9.75f, 3.6f, 10.4f, 3.6f)
                lineTo(13.6f, 3.6f)
                curveTo(14.25f, 3.6f, 14.8f, 4.15f, 14.8f, 4.8f)
                lineTo(14.8f, 6.4f)
                moveTo(4.6f, 6.4f)
                lineTo(19.4f, 6.4f)
                // Tapered rounded bin
                moveTo(6.3f, 6.4f)
                lineTo(7.2f, 18.6f)
                curveTo(7.3f, 19.7f, 8.2f, 20.4f, 9.3f, 20.4f)
                lineTo(14.7f, 20.4f)
                curveTo(15.8f, 20.4f, 16.7f, 19.7f, 16.8f, 18.6f)
                lineTo(17.7f, 6.4f)
                // Inner vertical ribs
                moveTo(10.2f, 10.2f)
                lineTo(10.5f, 16.6f)
                moveTo(13.8f, 10.2f)
                lineTo(13.5f, 16.6f)
            }
        }
    }

    val Sparkles: ImageVector by lazy {
        buildSonnetIcon("SonnetSparkles") {
            strokePath(strokeWidth = 1.75f) {
                // Primary 4-point star
                moveTo(10.2f, 3.8f)
                curveTo(10.6f, 7.6f, 11.4f, 8.4f, 15.2f, 8.8f)
                curveTo(11.4f, 9.2f, 10.6f, 10.0f, 10.2f, 13.8f)
                curveTo(9.8f, 10.0f, 9.0f, 9.2f, 5.2f, 8.8f)
                curveTo(9.0f, 8.4f, 9.8f, 7.6f, 10.2f, 3.8f)
                close()
                // Secondary 4-point star bottom-right
                moveTo(17.2f, 13.2f)
                curveTo(17.45f, 15.3f, 17.9f, 15.75f, 20.0f, 16.0f)
                curveTo(17.9f, 16.25f, 17.45f, 16.7f, 17.2f, 18.8f)
                curveTo(16.95f, 16.7f, 16.5f, 16.25f, 14.4f, 16.0f)
                curveTo(16.5f, 15.75f, 16.95f, 15.3f, 17.2f, 13.2f)
                close()
            }
            fillPath {
                circleSubpath(cx = 6.2f, cy = 16.8f, r = 1.1f)
            }
        }
    }

    val ChartBar: ImageVector by lazy {
        buildSonnetIcon("SonnetChartBar") {
            strokePath(strokeWidth = 2.0f) {
                moveTo(5.6f, 19.2f)
                lineTo(5.6f, 12.8f)
                moveTo(10.0f, 19.2f)
                lineTo(10.0f, 8.4f)
                moveTo(14.4f, 19.2f)
                lineTo(14.4f, 11.2f)
                moveTo(18.8f, 19.2f)
                lineTo(18.8f, 5.2f)
            }
        }
    }

    val Waveform: ImageVector by lazy {
        buildSonnetIcon("SonnetWaveform") {
            strokePath(strokeWidth = 1.95f) {
                moveTo(3.8f, 10.4f)
                lineTo(3.8f, 13.6f)
                moveTo(7.9f, 7.4f)
                lineTo(7.9f, 16.6f)
                moveTo(12.0f, 4.4f)
                lineTo(12.0f, 19.6f)
                moveTo(16.1f, 7.8f)
                lineTo(16.1f, 16.2f)
                moveTo(20.2f, 10.2f)
                lineTo(20.2f, 13.8f)
            }
        }
    }

    val NoteEdit: ImageVector by lazy {
        buildSonnetIcon("SonnetNoteEdit") {
            strokePath(strokeWidth = 1.85f) {
                roundedRectSubpath(left = 4.6f, top = 3.8f, right = 19.4f, bottom = 20.2f, r = 2.4f)
                moveTo(8.2f, 8.6f)
                lineTo(15.8f, 8.6f)
                moveTo(8.2f, 12.4f)
                lineTo(15.8f, 12.4f)
                moveTo(8.2f, 16.2f)
                lineTo(12.8f, 16.2f)
            }
        }
    }

    val Camera: ImageVector by lazy {
        buildSonnetIcon("SonnetCamera") {
            strokePath(strokeWidth = 1.85f) {
                moveTo(3.4f, 9.2f)
                curveTo(3.4f, 7.98f, 4.38f, 7.0f, 5.6f, 7.0f)
                lineTo(7.4f, 7.0f)
                lineTo(8.9f, 4.9f)
                curveTo(9.28f, 4.38f, 9.88f, 4.1f, 10.52f, 4.1f)
                lineTo(13.48f, 4.1f)
                curveTo(14.12f, 4.1f, 14.72f, 4.38f, 15.1f, 4.9f)
                lineTo(16.6f, 7.0f)
                lineTo(18.4f, 7.0f)
                curveTo(19.62f, 7.0f, 20.6f, 7.98f, 20.6f, 9.2f)
                lineTo(20.6f, 17.4f)
                curveTo(20.6f, 18.62f, 19.62f, 19.6f, 18.4f, 19.6f)
                lineTo(5.6f, 19.6f)
                curveTo(4.38f, 19.6f, 3.4f, 18.62f, 3.4f, 17.4f)
                close()
                circleSubpath(cx = 12.0f, cy = 13.1f, r = 3.25f)
            }
        }
    }

    val Gemini: ImageVector by lazy {
        buildSonnetIcon("SonnetGemini") {
            fillPath {
                // Classic symmetric 4-point concave Gemini star silhouette
                moveTo(12.0f, 2.0f)
                curveTo(12.25f, 7.65f, 16.35f, 11.75f, 22.0f, 12.0f)
                curveTo(16.35f, 12.25f, 12.25f, 16.35f, 12.0f, 22.0f)
                curveTo(11.75f, 16.35f, 7.65f, 12.25f, 2.0f, 12.0f)
                curveTo(7.65f, 11.75f, 11.75f, 7.65f, 12.0f, 2.0f)
                close()
            }
        }
    }

    val SleepTimer: ImageVector by lazy {
        buildSonnetIcon("SonnetSleepTimer") {
            strokePath(strokeWidth = 1.85f) {
                // Clean Apple-style crescent moon for sleep timer
                moveTo(19.6f, 14.3f)
                arcTo(
                    horizontalEllipseRadius = 8.1f,
                    verticalEllipseRadius = 8.1f,
                    theta = 0f,
                    isMoreThanHalf = true,
                    isPositiveArc = true,
                    x1 = 9.7f,
                    y1 = 4.4f
                )
                arcTo(
                    horizontalEllipseRadius = 6.3f,
                    verticalEllipseRadius = 6.3f,
                    theta = 0f,
                    isMoreThanHalf = false,
                    isPositiveArc = false,
                    x1 = 19.6f,
                    y1 = 14.3f
                )
                close()
            }
        }
    }
}
