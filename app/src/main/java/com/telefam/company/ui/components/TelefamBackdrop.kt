package com.telefam.company.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.telefam.company.ui.theme.LocalTelefamColors
import com.telefam.company.ui.theme.TelefamCrimson
import com.telefam.company.ui.theme.TelefamCrimsonBright
import com.telefam.company.ui.theme.TelefamCrimsonDeep

/**
 * Glossy sweeping crimson top/bottom wave artwork with subtle blush circles, tilted translucent
 * paper planes, and dashed flight path matching Reference Image 1 across light and dark modes.
 */
@Composable
fun TelefamWaveBackdrop(
    showFlightPath: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val ext = LocalTelefamColors.current
    val baseColor = MaterialTheme.colorScheme.background
    val planeAlpha = if (ext.isDark) 0.24f else 0.52f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (ext.isDark) {
                        listOf(Color(0xFF14070A), baseColor, Color(0xFF16070B))
                    } else {
                        listOf(Color.White, ext.blushWash, Color.White)
                    }
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft blush side orbs
            drawCircle(
                color = ext.pinkPlane.copy(alpha = if (ext.isDark) 0.10f else 0.28f),
                radius = w * 0.16f,
                center = Offset(w * 0.04f, h * 0.25f)
            )
            drawCircle(
                color = ext.pinkPlane.copy(alpha = if (ext.isDark) 0.12f else 0.30f),
                radius = w * 0.15f,
                center = Offset(w * 0.96f, h * 0.21f)
            )
            drawCircle(
                color = ext.pinkPlane.copy(alpha = if (ext.isDark) 0.09f else 0.24f),
                radius = w * 0.14f,
                center = Offset(w * 0.94f, h * 0.78f)
            )

            // Top sweeping crimson wave ribbon
            val topBack = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.62f, 0f)
                cubicTo(w * 0.42f, h * 0.055f, w * 0.22f, h * 0.125f, 0f, h * 0.145f)
                close()
            }
            val topFront = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.48f, 0f)
                cubicTo(w * 0.31f, h * 0.05f, w * 0.16f, h * 0.095f, 0f, h * 0.115f)
                close()
            }
            drawPath(
                topBack,
                Brush.linearGradient(
                    listOf(TelefamCrimsonBright, TelefamCrimson),
                    Offset(0f, 0f),
                    Offset(w * 0.6f, h * 0.14f)
                )
            )
            drawPath(
                topFront,
                Brush.linearGradient(
                    listOf(TelefamCrimsonDeep, TelefamCrimsonBright.copy(alpha = 0.85f)),
                    Offset(0f, 0f),
                    Offset(w * 0.4f, h * 0.11f)
                )
            )

            // Decorative tilted translucent paper planes
            drawPaperPlane(Offset(w * 0.10f, h * 0.14f), w * 0.11f, -14f, ext.pinkPlane.copy(alpha = planeAlpha))
            drawPaperPlane(Offset(w * 0.83f, h * 0.09f), w * 0.16f, -18f, ext.pinkPlane.copy(alpha = planeAlpha))
            drawPaperPlane(Offset(w * 0.92f, h * 0.31f), w * 0.055f, -24f, TelefamCrimsonBright.copy(alpha = 0.50f))
            drawPaperPlane(Offset(w * 0.09f, h * 0.74f), w * 0.12f, 22f, ext.pinkPlane.copy(alpha = planeAlpha))

            // Optional dashed flight arc above bottom wave (Image 1 Left)
            if (showFlightPath) {
                val arcPath = Path().apply {
                    moveTo(w * 0.34f, h * 0.855f)
                    quadraticTo(w * 0.42f, h * 0.895f, w * 0.49f, h * 0.845f)
                }
                drawPath(
                    path = arcPath,
                    color = TelefamCrimsonBright.copy(alpha = 0.72f),
                    style = Stroke(
                        width = 3.2f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    )
                )
                drawPaperPlane(Offset(w * 0.51f, h * 0.825f), w * 0.095f, -16f, TelefamCrimsonBright.copy(alpha = 0.82f))
                drawPaperPlane(Offset(w * 0.73f, h * 0.835f), w * 0.09f, -12f, ext.pinkPlane.copy(alpha = planeAlpha * 0.9f))
            }

            // Bottom glossy layered crimson waves
            val bottomSoft = Path().apply {
                moveTo(0f, h * 0.89f)
                cubicTo(w * 0.25f, h * 0.84f, w * 0.55f, h * 0.94f, w, h * 0.86f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            val bottomMain = Path().apply {
                moveTo(0f, h * 0.92f)
                cubicTo(w * 0.28f, h * 0.86f, w * 0.60f, h * 0.96f, w, h * 0.885f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            val bottomDeep = Path().apply {
                moveTo(0f, h * 0.955f)
                cubicTo(w * 0.32f, h * 0.90f, w * 0.68f, h * 0.98f, w, h * 0.92f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(bottomSoft, TelefamCrimsonBright.copy(alpha = if (ext.isDark) 0.40f else 0.70f))
            drawPath(
                bottomMain,
                Brush.horizontalGradient(listOf(TelefamCrimsonDeep, TelefamCrimsonBright, TelefamCrimson))
            )
            drawPath(
                bottomDeep,
                Brush.horizontalGradient(listOf(TelefamCrimson, TelefamCrimsonDeep, TelefamCrimson))
            )
        }
        content()
    }
}

private fun DrawScope.drawPaperPlane(center: Offset, sizePx: Float, angleDeg: Float, color: Color) {
    translate(center.x - sizePx / 2f, center.y - sizePx / 2f) {
        rotate(angleDeg, pivot = Offset(sizePx / 2f, sizePx / 2f)) {
            val path = Path().apply {
                moveTo(sizePx, sizePx * 0.08f)
                lineTo(0f, sizePx * 0.48f)
                lineTo(sizePx * 0.40f, sizePx * 0.62f)
                lineTo(sizePx * 0.78f, sizePx * 0.26f)
                lineTo(sizePx * 0.48f, sizePx * 0.69f)
                lineTo(sizePx * 0.64f, sizePx * 0.94f)
                close()
            }
            drawPath(path, color = color)
        }
    }
}
