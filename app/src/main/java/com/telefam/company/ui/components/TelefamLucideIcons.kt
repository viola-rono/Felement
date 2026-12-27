package com.telefam.company.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.telefam.company.ui.theme.TelefamCrimson
import com.telefam.company.ui.theme.TelefamCrimsonBright
import com.telefam.company.ui.theme.TelefamCrimsonDeep

/**
 * Crisp 24dp Lucide-style icons (2dp uniform stroke, round caps/joins) so Telefam maintains
 * one consistent icon system across Android matching the iOS SwiftUI SF/Lucide equivalents.
 */
object LucideIcons {
    private fun strokeIcon(name: String, block: androidx.compose.ui.graphics.vector.ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(block).build()

    val Phone: ImageVector by lazy {
        strokeIcon("lucide_phone") {
            path(
                fill = SolidColor(Color.White),
                stroke = null
            ) {
                moveTo(22f, 16.92f)
                verticalLineToRelative(3f)
                arcToRelative(2f, 2f, 0f, false, true, -2.18f, 2f)
                arcToRelative(19.79f, 19.79f, 0f, false, true, -8.63f, -3.07f)
                arcToRelative(19.5f, 19.5f, 0f, false, true, -6f, -6f)
                arcToRelative(19.79f, 19.79f, 0f, false, true, -3.07f, -8.67f)
                arcTo(2f, 2f, 0f, false, true, 4.11f, 2f)
                horizontalLineToRelative(3f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 1.72f)
                curveToRelative(0.13f, 0.96f, 0.36f, 1.9f, 0.7f, 2.81f)
                arcToRelative(2f, 2f, 0f, false, true, -0.45f, 2.11f)
                lineTo(8.09f, 9.91f)
                arcToRelative(16f, 16f, 0f, false, false, 6f, 6f)
                lineToRelative(1.27f, -1.27f)
                arcToRelative(2f, 2f, 0f, false, true, 2.11f, -0.45f)
                curveToRelative(0.91f, 0.34f, 1.85f, 0.57f, 2.81f, 0.7f)
                arcTo(2f, 2f, 0f, false, true, 22f, 16.92f)
                close()
            }
        }
    }

    val User: ImageVector by lazy {
        strokeIcon("lucide_user") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 12f)
                arcToRelative(4f, 4f, 0f, true, false, 0f, -8f)
                arcToRelative(4f, 4f, 0f, false, false, 0f, 8f)
                close()
                moveTo(4f, 20f)
                curveToRelative(0f, -3.3f, 3.6f, -5.5f, 8f, -5.5f)
                reflectiveCurveToRelative(8f, 2.2f, 8f, 5.5f)
                verticalLineToRelative(1f)
                horizontalLineTo(4f)
                close()
            }
        }
    }

    val AtSign: ImageVector by lazy {
        strokeIcon("lucide_at") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 12f)
                arcToRelative(4f, 4f, 0f, true, true, -8f, 0f)
                arcToRelative(4f, 4f, 0f, false, true, 8f, 0f)
                close()
                moveTo(16f, 8f)
                verticalLineToRelative(5f)
                arcToRelative(3f, 3f, 0f, false, false, 6f, 0f)
                verticalLineToRelative(-1f)
                arcToRelative(10f, 10f, 0f, true, false, -3.92f, 7.94f)
            }
        }
    }

    val Gender: ImageVector by lazy {
        strokeIcon("lucide_gender") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 3f); horizontalLineToRelative(5f); verticalLineToRelative(5f)
                moveTo(21f, 3f); lineToRelative(-6.75f, 6.75f)
                moveTo(10f, 19f)
                arcToRelative(5f, 5f, 0f, true, true, 0f, -10f)
                arcToRelative(5f, 5f, 0f, false, true, 0f, 10f)
                close()
            }
        }
    }

    val Calendar: ImageVector by lazy {
        strokeIcon("lucide_calendar") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 2f); verticalLineToRelative(4f)
                moveTo(16f, 2f); verticalLineToRelative(4f)
                moveTo(5f, 4f); horizontalLineToRelative(14f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineToRelative(14f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(6f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                close()
                moveTo(3f, 10f); horizontalLineToRelative(18f)
            }
        }
    }

    val MapPin: ImageVector by lazy {
        strokeIcon("lucide_map_pin") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                curveToRelative(-3.87f, 0f, -7f, 3.13f, -7f, 7f)
                curveToRelative(0f, 5.25f, 7f, 13f, 7f, 13f)
                reflectiveCurveToRelative(7f, -7.75f, 7f, -13f)
                curveToRelative(0f, -3.87f, -3.13f, -7f, -7f, -7f)
                close()
                moveTo(12f, 11.5f)
                arcToRelative(2.5f, 2.5f, 0f, true, true, 0f, -5f)
                arcToRelative(2.5f, 2.5f, 0f, false, true, 0f, 5f)
                close()
            }
        }
    }

    val MessageSquare: ImageVector by lazy {
        strokeIcon("lucide_message") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21f, 15f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(7f)
                lineToRelative(-4f, 4f)
                verticalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineToRelative(14f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                close()
            }
        }
    }

    val Sparkle: ImageVector by lazy {
        strokeIcon("lucide_sparkle") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                quadTo(12.5f, 11.5f, 22f, 12f)
                quadTo(12.5f, 12.5f, 12f, 22f)
                quadTo(11.5f, 12.5f, 2f, 12f)
                quadTo(11.5f, 11.5f, 12f, 2f)
                close()
            }
        }
    }

    val Camera: ImageVector by lazy {
        strokeIcon("lucide_camera") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(9f, 4f); lineToRelative(-1.8f, 2f); horizontalLineTo(4f)
                arcToRelative(2f, 2f, 0f, false, false, -2f, 2f)
                verticalLineToRelative(10f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
                horizontalLineToRelative(16f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, -2f)
                verticalLineTo(8f)
                arcToRelative(2f, 2f, 0f, false, false, -2f, -2f)
                horizontalLineToRelative(-3.2f); lineTo(15f, 4f); close()
                moveTo(12f, 9f)
                arcToRelative(4f, 4f, 0f, true, true, 0f, 8f)
                arcToRelative(4f, 4f, 0f, false, true, 0f, -8f)
                close()
            }
        }
    }

    val SendPlane: ImageVector by lazy {
        strokeIcon("lucide_send") {
            path(fill = SolidColor(Color.White)) {
                moveTo(22f, 2f)
                lineTo(2f, 10.5f)
                lineTo(9.5f, 13.5f)
                lineTo(19f, 5.5f)
                lineTo(11.5f, 14.8f)
                lineTo(14.5f, 22f)
                close()
            }
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("lucide_check") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 12.5f); lineTo(9.5f, 18f); lineTo(20f, 6.5f)
            }
        }
    }

    val RefreshCw: ImageVector by lazy {
        strokeIcon("lucide_refresh") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 12f)
                arcToRelative(9f, 9f, 0f, false, false, -9f, -9f)
                arcToRelative(9.75f, 9.75f, 0f, false, false, -6.74f, 2.74f)
                lineTo(3f, 8f)
                moveTo(3f, 3f); verticalLineToRelative(5f); horizontalLineToRelative(5f)
                moveTo(3f, 12f)
                arcToRelative(9f, 9f, 0f, false, false, 9f, 9f)
                arcToRelative(9.75f, 9.75f, 0f, false, false, 6.74f, -2.74f)
                lineTo(21f, 16f)
                moveTo(16f, 16f); horizontalLineToRelative(5f); verticalLineToRelative(5f)
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        strokeIcon("lucide_shield_check") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(4f, 5.5f)
                verticalLineToRelative(6f)
                curveToRelative(0f, 5.2f, 3.4f, 9.9f, 8f, 11f)
                curveToRelative(4.6f, -1.1f, 8f, -5.8f, 8f, -11f)
                verticalLineToRelative(-6f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.5f, 12.2f); lineTo(11f, 14.8f); lineTo(15.8f, 9.5f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("lucide_chevron_down") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        strokeIcon("lucide_chevron_left") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) { moveTo(15f, 18f); lineTo(9f, 12f); lineTo(15f, 6f) }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("lucide_chevron_right") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) { moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f) }
        }
    }

    val Plus: ImageVector by lazy {
        strokeIcon("lucide_plus") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.6f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 5f); verticalLineToRelative(14f)
                moveTo(5f, 12f); horizontalLineToRelative(14f)
            }
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("lucide_search") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(11f, 19f)
                arcToRelative(8f, 8f, 0f, true, true, 0f, -16f)
                arcToRelative(8f, 8f, 0f, false, true, 0f, 16f)
                close()
                moveTo(21f, 21f); lineTo(16.65f, 16.65f)
            }
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("lucide_close") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(18f, 6f); lineTo(6f, 18f)
                moveTo(6f, 6f); lineTo(18f, 18f)
            }
        }
    }

    val WifiOff: ImageVector by lazy {
        strokeIcon("lucide_wifi_off") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 2f); lineTo(22f, 22f)
                moveTo(8.5f, 16.5f); arcToRelative(5f, 5f, 0f, false, true, 7f, 0f)
                moveTo(2f, 8.82f); arcToRelative(15f, 15f, 0f, false, true, 4.17f, -2.65f)
                moveTo(10.66f, 5f); curveToRelative(4.01f, -0.36f, 8.14f, 0.9f, 11.34f, 3.76f)
                moveTo(16.85f, 11.25f); arcToRelative(10f, 10f, 0f, false, true, 2.22f, 1.68f)
                moveTo(5f, 13f); arcToRelative(10f, 10f, 0f, false, true, 5.24f, -2.76f)
                moveTo(12f, 20f); lineTo(12.01f, 20f)
            }
        }
    }

    val Sun: ImageVector by lazy {
        strokeIcon("lucide_sun") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 16f); arcToRelative(4f, 4f, 0f, true, true, 0f, -8f); arcToRelative(4f, 4f, 0f, false, true, 0f, 8f); close()
                moveTo(12f, 2f); verticalLineToRelative(2f); moveTo(12f, 20f); verticalLineToRelative(2f)
                moveTo(4.93f, 4.93f); lineToRelative(1.41f, 1.41f); moveTo(17.66f, 17.66f); lineToRelative(1.41f, 1.41f)
                moveTo(2f, 12f); horizontalLineToRelative(2f); moveTo(20f, 12f); horizontalLineToRelative(2f)
                moveTo(6.34f, 17.66f); lineToRelative(-1.41f, 1.41f); moveTo(19.07f, 4.93f); lineToRelative(-1.41f, 1.41f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        strokeIcon("lucide_moon") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); arcToRelative(6f, 6f, 0f, false, false, 9f, 9f); arcToRelative(9f, 9f, 0f, true, true, -9f, -9f); close()
            }
        }
    }

    val LogOut: ImageVector by lazy {
        strokeIcon("lucide_logout") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 21f); horizontalLineTo(5f); arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(5f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f); horizontalLineToRelative(4f)
                moveTo(16f, 17f); lineTo(21f, 12f); lineTo(16f, 7f)
                moveTo(21f, 12f); horizontalLineTo(9f)
            }
        }
    }

    val Home: ImageVector by lazy {
        strokeIcon("lucide_home") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 10f); lineTo(12f, 3f); lineTo(21f, 10f)
                verticalLineTo(20f); arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(5f); arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); close()
                moveTo(9f, 22f); verticalLineTo(12f); horizontalLineTo(15f); verticalLineTo(22f)
            }
        }
    }

    val HomeFilled: ImageVector by lazy {
        strokeIcon("lucide_home_filled") {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 2.5f)
                lineTo(2.5f, 10f)
                verticalLineTo(20.5f)
                arcToRelative(1.5f, 1.5f, 0f, false, false, 1.5f, 1.5f)
                horizontalLineTo(9.5f)
                verticalLineTo(15f)
                arcToRelative(1f, 1f, 0f, false, true, 1f, -1f)
                horizontalLineTo(13.5f)
                arcToRelative(1f, 1f, 0f, false, true, 1f, 1f)
                verticalLineTo(22f)
                horizontalLineTo(20f)
                arcToRelative(1.5f, 1.5f, 0f, false, false, 1.5f, -1.5f)
                verticalLineTo(10f)
                close()
            }
        }
    }

    val Reels: ImageVector by lazy {
        strokeIcon("lucide_reels") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 4f); horizontalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(18f); arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(4f); arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(6f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f); close()
                moveTo(2f, 10f); horizontalLineTo(22f)
                moveTo(7f, 4f); lineTo(10f, 10f)
                moveTo(14f, 4f); lineTo(17f, 10f)
            }
        }
    }

    val MessageCircle: ImageVector by lazy {
        strokeIcon("lucide_message_circle") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 11.5f)
                arcToRelative(8.38f, 8.38f, 0f, false, true, -0.9f, 3.8f)
                arcToRelative(8.5f, 8.5f, 0f, false, true, -7.6f, 4.7f)
                arcToRelative(8.38f, 8.38f, 0f, false, true, -3.8f, -0.9f)
                lineTo(3f, 21f)
                lineTo(4.9f, 15.3f)
                arcToRelative(8.38f, 8.38f, 0f, false, true, -0.9f, -3.8f)
                arcToRelative(8.5f, 8.5f, 0f, false, true, 4.7f, -7.6f)
                arcToRelative(8.38f, 8.38f, 0f, false, true, 3.8f, -0.9f)
                horizontalLineTo(12.5f)
                arcToRelative(8.48f, 8.48f, 0f, false, true, 8f, 8f)
                close()
            }
        }
    }

    val Bell: ImageVector by lazy {
        strokeIcon("lucide_bell") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 8f); arcToRelative(6f, 6f, 0f, false, true, 12f, 0f)
                curveToRelative(0f, 7f, 3f, 9f, 3f, 9f)
                horizontalLineTo(3f)
                reflectiveCurveToRelative(3f, -2f, 3f, -9f)
                moveTo(10.3f, 21f); arcToRelative(1.94f, 1.94f, 0f, false, false, 3.4f, 0f)
            }
        }
    }

    val Users: ImageVector by lazy {
        strokeIcon("lucide_users") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 21f); verticalLineToRelative(-2f)
                arcToRelative(4f, 4f, 0f, false, false, -4f, -4f)
                horizontalLineTo(6f); arcToRelative(4f, 4f, 0f, false, false, -4f, 4f)
                verticalLineToRelative(2f)
                moveTo(9f, 11f); arcToRelative(4f, 4f, 0f, true, false, 0f, -8f)
                arcToRelative(4f, 4f, 0f, false, false, 0f, 8f); close()
                moveTo(22f, 21f); verticalLineToRelative(-2f)
                arcToRelative(4f, 4f, 0f, false, false, -3f, -3.87f)
                moveTo(16f, 3.13f); arcToRelative(4f, 4f, 0f, false, true, 0f, 7.75f)
            }
        }
    }

    val Star: ImageVector by lazy {
        strokeIcon("lucide_star") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                lineTo(15.09f, 8.26f)
                lineTo(22f, 9.27f)
                lineTo(17f, 14.14f)
                lineTo(18.18f, 21.02f)
                lineTo(12f, 17.77f)
                lineTo(5.82f, 21.02f)
                lineTo(7f, 14.14f)
                lineTo(2f, 9.27f)
                lineTo(8.91f, 8.26f)
                close()
            }
        }
    }

    val UserPlus: ImageVector by lazy {
        strokeIcon("lucide_user_plus") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 21f); verticalLineToRelative(-2f)
                arcToRelative(4f, 4f, 0f, false, false, -4f, -4f)
                horizontalLineTo(5f); arcToRelative(4f, 4f, 0f, false, false, -4f, 4f)
                verticalLineToRelative(2f)
                moveTo(8.5f, 11f); arcToRelative(4f, 4f, 0f, true, false, 0f, -8f)
                arcToRelative(4f, 4f, 0f, false, false, 0f, 8f); close()
                moveTo(20f, 8f); verticalLineToRelative(6f)
                moveTo(23f, 11f); horizontalLineToRelative(-6f)
            }
        }
    }

    val UserCheck: ImageVector by lazy {
        strokeIcon("lucide_user_check") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 21f); verticalLineToRelative(-2f)
                arcToRelative(4f, 4f, 0f, false, false, -4f, -4f)
                horizontalLineTo(5f); arcToRelative(4f, 4f, 0f, false, false, -4f, 4f)
                verticalLineToRelative(2f)
                moveTo(8.5f, 11f); arcToRelative(4f, 4f, 0f, true, false, 0f, -8f)
                arcToRelative(4f, 4f, 0f, false, false, 0f, 8f); close()
                moveTo(17f, 11f); lineTo(19f, 13f); lineTo(23f, 9f)
            }
        }
    }

    val SlidersHorizontal: ImageVector by lazy {
        strokeIcon("lucide_sliders_horizontal") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 4f); horizontalLineTo(14f)
                moveTo(10f, 4f); horizontalLineTo(3f)
                moveTo(21f, 12f); horizontalLineTo(12f)
                moveTo(8f, 12f); horizontalLineTo(3f)
                moveTo(21f, 20f); horizontalLineTo(16f)
                moveTo(12f, 20f); horizontalLineTo(3f)
                moveTo(14f, 2f); verticalLineTo(6f)
                moveTo(8f, 10f); verticalLineTo(14f)
                moveTo(16f, 18f); verticalLineTo(22f)
            }
        }
    }

    val EditPencil: ImageVector by lazy {
        strokeIcon("lucide_edit_pencil") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 20f); horizontalLineTo(21f)
                moveTo(16.5f, 3.5f)
                arcToRelative(2.12f, 2.12f, 0f, false, true, 3f, 3f)
                lineTo(7f, 19f)
                lineTo(3f, 20f)
                lineTo(4f, 16f)
                close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        strokeIcon("lucide_settings") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 15f); arcToRelative(3f, 3f, 0f, true, false, 0f, -6f)
                arcToRelative(3f, 3f, 0f, false, false, 0f, 6f); close()
                moveTo(19.4f, 15f); arcToRelative(1.65f, 1.65f, 0f, false, false, 0.33f, 1.82f)
                lineToRelative(0.06f, 0.06f); arcToRelative(2f, 2f, 0f, false, true, -2.83f, 2.83f)
                lineToRelative(-0.06f, -0.06f); arcToRelative(1.65f, 1.65f, 0f, false, false, -1.82f, -0.33f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1f, 1.51f); verticalLineTo(21f)
                arcToRelative(2f, 2f, 0f, false, true, -4f, 0f); verticalLineToRelative(-0.09f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1f, -1.51f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1.82f, 0.33f)
                lineToRelative(-0.06f, 0.06f); arcToRelative(2f, 2f, 0f, false, true, -2.83f, -2.83f)
                lineToRelative(0.06f, -0.06f); arcToRelative(1.65f, 1.65f, 0f, false, false, 0.33f, -1.82f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1.51f, -1f); horizontalLineTo(3f)
                arcToRelative(2f, 2f, 0f, false, true, 0f, -4f); horizontalLineToRelative(0.09f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1.51f, -1f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -0.33f, -1.82f)
                lineToRelative(-0.06f, -0.06f); arcToRelative(2f, 2f, 0f, false, true, 2.83f, -2.83f)
                lineToRelative(0.06f, 0.06f); arcToRelative(1.65f, 1.65f, 0f, false, false, 1.82f, 0.33f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1f, -1.51f); verticalLineTo(3f)
                arcToRelative(2f, 2f, 0f, false, true, 4f, 0f); verticalLineToRelative(0.09f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1f, 1.51f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1.82f, -0.33f)
                lineToRelative(0.06f, -0.06f); arcToRelative(2f, 2f, 0f, false, true, 2.83f, 2.83f)
                lineToRelative(-0.06f, 0.06f); arcToRelative(1.65f, 1.65f, 0f, false, false, -0.33f, 1.82f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1.51f, 1f); horizontalLineTo(21f)
                arcToRelative(2f, 2f, 0f, false, true, 0f, 4f); horizontalLineToRelative(-0.09f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1.51f, 1f); close()
            }
        }
    }

    val Share2: ImageVector by lazy {
        strokeIcon("lucide_share2") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 8f); arcToRelative(3f, 3f, 0f, true, false, 0f, -6f)
                arcToRelative(3f, 3f, 0f, false, false, 0f, 6f); close()
                moveTo(6f, 15f); arcToRelative(3f, 3f, 0f, true, false, 0f, -6f)
                arcToRelative(3f, 3f, 0f, false, false, 0f, 6f); close()
                moveTo(18f, 22f); arcToRelative(3f, 3f, 0f, true, false, 0f, -6f)
                arcToRelative(3f, 3f, 0f, false, false, 0f, 6f); close()
                moveTo(8.59f, 13.51f); lineTo(15.42f, 17.49f)
                moveTo(15.41f, 6.51f); lineTo(8.59f, 10.49f)
            }
        }
    }

    val LayoutGrid: ImageVector by lazy {
        strokeIcon("lucide_layout_grid") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 3f); horizontalLineToRelative(7f); verticalLineToRelative(7f); horizontalLineTo(3f); close()
                moveTo(14f, 3f); horizontalLineToRelative(7f); verticalLineToRelative(7f); horizontalLineTo(14f); close()
                moveTo(14f, 14f); horizontalLineToRelative(7f); verticalLineToRelative(7f); horizontalLineTo(14f); close()
                moveTo(3f, 14f); horizontalLineToRelative(7f); verticalLineToRelative(7f); horizontalLineTo(3f); close()
            }
        }
    }

    val Repeat2: ImageVector by lazy {
        strokeIcon("lucide_repeat2") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 2f); lineTo(21f, 6f); lineTo(17f, 10f)
                moveTo(3f, 11f); verticalLineTo(9f); arcToRelative(3f, 3f, 0f, false, true, 3f, -3f); horizontalLineTo(21f)
                moveTo(7f, 22f); lineTo(3f, 18f); lineTo(7f, 14f)
                moveTo(21f, 13f); verticalLineTo(15f); arcToRelative(3f, 3f, 0f, false, true, -3f, 3f); horizontalLineTo(3f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        strokeIcon("lucide_lock") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 11f); horizontalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(20f); arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(5f); arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(13f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f); close()
                moveTo(7f, 11f); verticalLineTo(7f)
                arcToRelative(5f, 5f, 0f, false, true, 10f, 0f); verticalLineTo(11f)
            }
        }
    }

    val Bookmark: ImageVector by lazy {
        strokeIcon("lucide_bookmark") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 21f); lineTo(12f, 16f); lineTo(5f, 21f)
                verticalLineTo(5f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineTo(17f); arcToRelative(2f, 2f, 0f, false, true, 2f, 2f); close()
            }
        }
    }

    val Trash2: ImageVector by lazy {
        strokeIcon("lucide_trash2") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 6f); horizontalLineTo(21f)
                moveTo(19f, 6f); verticalLineTo(20f); arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(7f); arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); verticalLineTo(6f)
                moveTo(8f, 6f); verticalLineTo(4f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineTo(14f); arcToRelative(2f, 2f, 0f, false, true, 2f, 2f); verticalLineTo(6f)
            }
        }
    }

    val ImageFrame: ImageVector by lazy {
        strokeIcon("lucide_image") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 3f); horizontalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f); verticalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f); horizontalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); verticalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f); close()
                moveTo(8.5f, 10f); arcToRelative(1.5f, 1.5f, 0f, true, false, 0f, -3f)
                arcToRelative(1.5f, 1.5f, 0f, false, false, 0f, 3f); close()
                moveTo(21f, 15f); lineTo(16f, 10f); lineTo(5f, 21f)
            }
        }
    }

    val MoreVertical: ImageVector by lazy {
        strokeIcon("lucide_more_vertical") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 6f); arcToRelative(1.4f, 1.4f, 0f, true, true, 0f, -2.8f); arcToRelative(1.4f, 1.4f, 0f, false, true, 0f, 2.8f); close()
                moveTo(12f, 13.4f); arcToRelative(1.4f, 1.4f, 0f, true, true, 0f, -2.8f); arcToRelative(1.4f, 1.4f, 0f, false, true, 0f, 2.8f); close()
                moveTo(12f, 20.8f); arcToRelative(1.4f, 1.4f, 0f, true, true, 0f, -2.8f); arcToRelative(1.4f, 1.4f, 0f, false, true, 0f, 2.8f); close()
            }
        }
    }

    val Copy: ImageVector by lazy {
        strokeIcon("lucide_copy") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 9f); horizontalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f); verticalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f); horizontalLineTo(9f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); verticalLineTo(11f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f); close()
                moveTo(5f, 15f); horizontalLineTo(4f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); verticalLineTo(4f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f); horizontalLineTo(13f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f); verticalLineTo(5f)
            }
        }
    }

    val Ban: ImageVector by lazy {
        strokeIcon("lucide_ban") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f); arcToRelative(10f, 10f, 0f, true, true, 0f, -20f)
                arcToRelative(10f, 10f, 0f, false, true, 0f, 20f); close()
                moveTo(4.93f, 4.93f); lineTo(19.07f, 19.07f)
            }
        }
    }

    val Flag: ImageVector by lazy {
        strokeIcon("lucide_flag") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 15f); curveToRelative(1f, -1f, 3f, -1f, 5f, 0f)
                curveToRelative(2f, 1f, 4f, 1f, 6f, 0f)
                curveToRelative(2f, -1f, 4f, -1f, 5f, 0f)
                verticalLineTo(4f)
                curveToRelative(-1f, -1f, -3f, -1f, -5f, 0f)
                curveToRelative(-2f, 1f, -4f, 1f, -6f, 0f)
                curveToRelative(-2f, -1f, -4f, -1f, -5f, 0f)
                verticalLineTo(22f)
            }
        }
    }

    val Crown: ImageVector by lazy {
        strokeIcon("lucide_crown") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 18f); lineTo(4f, 7f); lineTo(9f, 12f)
                lineTo(12f, 5f); lineTo(15f, 12f); lineTo(20f, 7f)
                lineTo(22f, 18f); close()
                moveTo(4f, 21f); horizontalLineTo(20f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        strokeIcon("lucide_shield") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f)
                curveToRelative(0f, 0f, 8f, -4f, 8f, -10f)
                verticalLineTo(5f)
                lineTo(12f, 2f)
                lineTo(4f, 5f)
                verticalLineTo(12f)
                curveToRelative(0f, 6f, 8f, 10f, 8f, 10f)
                close()
            }
        }
    }

    val Inbox: ImageVector by lazy {
        strokeIcon("lucide_inbox") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 12f); horizontalLineTo(16f)
                lineTo(14f, 15f); horizontalLineTo(10f)
                lineTo(8f, 12f); horizontalLineTo(2f)
                moveTo(5.45f, 5.11f); lineTo(2f, 12f); verticalLineTo(18f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, 2f); horizontalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, -2f); verticalLineTo(12f)
                lineTo(18.55f, 5.11f)
                arcToRelative(2f, 2f, 0f, false, false, -1.79f, -1.11f); horizontalLineTo(7.24f)
                arcToRelative(2f, 2f, 0f, false, false, -1.79f, 1.11f); close()
            }
        }
    }

    val Palette: ImageVector by lazy {
        strokeIcon("lucide_palette") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                arcToRelative(10f, 10f, 0f, false, false, 0f, 20f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                curveToRelative(0f, -0.55f, -0.22f, -1.05f, -0.58f, -1.41f)
                curveToRelative(-0.36f, -0.37f, -0.59f, -0.87f, -0.59f, -1.42f)
                curveToRelative(0f, -1.1f, 0.9f, -2f, 2f, -2f)
                horizontalLineTo(17f)
                curveToRelative(2.76f, 0f, 5f, -2.24f, 5f, -5f)
                curveToRelative(0f, -4.42f, -4.48f, -8.17f, -10f, -8.17f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(7.5f, 11.5f); arcToRelative(1.2f, 1.2f, 0f, true, true, 0f, -2.4f); arcToRelative(1.2f, 1.2f, 0f, false, true, 0f, 2.4f); close()
                moveTo(10.5f, 7.5f); arcToRelative(1.2f, 1.2f, 0f, true, true, 0f, -2.4f); arcToRelative(1.2f, 1.2f, 0f, false, true, 0f, 2.4f); close()
                moveTo(15.5f, 8.5f); arcToRelative(1.2f, 1.2f, 0f, true, true, 0f, -2.4f); arcToRelative(1.2f, 1.2f, 0f, false, true, 0f, 2.4f); close()
            }
        }
    }

    val Eye: ImageVector by lazy {
        strokeIcon("lucide_eye") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                curveToRelative(1.8f, -4f, 5.5f, -6.5f, 10f, -6.5f)
                reflectiveCurveToRelative(8.2f, 2.5f, 10f, 6.5f)
                curveToRelative(-1.8f, 4f, -5.5f, 6.5f, -10f, 6.5f)
                reflectiveCurveToRelative(-8.2f, -2.5f, -10f, -6.5f)
                close()
                moveTo(12f, 15f); arcToRelative(3f, 3f, 0f, true, true, 0f, -6f); arcToRelative(3f, 3f, 0f, false, true, 0f, 6f); close()
            }
        }
    }

    val CheckCheck: ImageVector by lazy {
        strokeIcon("lucide_check_check") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 6f); lineTo(7f, 17f); lineTo(2f, 12f)
                moveTo(22f, 10f); lineTo(14.5f, 17.5f); lineTo(13f, 16f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        strokeIcon("lucide_clock") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f); arcToRelative(10f, 10f, 0f, true, true, 0f, -20f); arcToRelative(10f, 10f, 0f, false, true, 0f, 20f); close()
                moveTo(12f, 6f); verticalLineTo(12f); lineTo(16f, 14f)
            }
        }
    }

    val Keyboard: ImageVector by lazy {
        strokeIcon("lucide_keyboard") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f); horizontalLineTo(20f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f); verticalLineTo(16f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f); horizontalLineTo(4f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); verticalLineTo(8f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f); close()
                moveTo(6f, 10f); horizontalLineTo(6.01f)
                moveTo(10f, 10f); horizontalLineTo(10.01f)
                moveTo(14f, 10f); horizontalLineTo(14.01f)
                moveTo(18f, 10f); horizontalLineTo(18.01f)
                moveTo(8f, 14f); horizontalLineTo(16f)
            }
        }
    }
}

/** Authentic 4-color Google "G" vector logo matching Android sign-in brand guidelines. */
@Composable
fun GoogleLogoIcon(modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = w * 0.20f
        val inset = strokeWidth * 0.58f
        val arcSize = Size(w - inset * 2f, h - inset * 2f)
        val topLeft = Offset(inset, inset)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        drawArc(Color(0xFF4285F4), -10f, 55f, false, topLeft, arcSize, style = stroke)
        drawArc(Color(0xFF34A853), 45f, 100f, false, topLeft, arcSize, style = stroke)
        drawArc(Color(0xFFFBBC05), 145f, 75f, false, topLeft, arcSize, style = stroke)
        drawArc(Color(0xFFEA4335), 220f, 95f, false, topLeft, arcSize, style = stroke)

        drawRect(
            color = Color(0xFF4285F4),
            topLeft = Offset(w * 0.50f, h * 0.41f),
            size = Size(w * 0.44f, h * 0.19f)
        )
    }
}

/** Rounded crimson Telefam brand icon with bold white medium paper plane. */
@Composable
fun TelefamLogoBadge(size: Dp = 84.dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(size * 0.26f)
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 16.dp, shape = shape, ambientColor = TelefamCrimson, spotColor = TelefamCrimson)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(TelefamCrimsonBright, TelefamCrimson, TelefamCrimsonDeep)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.62f)) {
            val w = this.size.width
            val h = this.size.height
            val wing = Path().apply {
                moveTo(w * 0.94f, h * 0.10f)
                lineTo(w * 0.04f, h * 0.48f)
                lineTo(w * 0.38f, h * 0.62f)
                lineTo(w * 0.78f, h * 0.26f)
                lineTo(w * 0.48f, h * 0.68f)
                lineTo(w * 0.64f, h * 0.92f)
                close()
            }
            val tail = Path().apply {
                moveTo(w * 0.39f, h * 0.66f)
                lineTo(w * 0.39f, h * 0.89f)
                lineTo(w * 0.52f, h * 0.73f)
                close()
            }
            drawPath(tail, color = Color(0xFFFFD6DC))
            drawPath(wing, color = Color.White)
        }
    }
}
