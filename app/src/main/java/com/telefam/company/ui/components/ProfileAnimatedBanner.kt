package com.telefam.company.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.telefam.company.core.TelefamCore
import com.telefam.company.ui.theme.TelefamCrimsonBright
import com.telefam.company.ui.theme.TelefamCrimsonDeep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class DustParticle(
    val normX: Float,
    val normY: Float,
    val vx: Float,
    val vy: Float,
    val delay: Float,
    val sizeFactor: Float,
    val color: Color
)

/**
 * Pure math helper exposed for unit testing of the 5-second dust transition curve.
 * Returns normalized dust progress in 0f..1f.
 */
fun computeDustProgress(elapsedMs: Long, slideDurationMs: Long = TelefamCore.BANNER_SLIDE_DURATION_MS, dustDurationMs: Long = TelefamCore.BANNER_DUST_DURATION_MS): Float {
    val startMs = (slideDurationMs - dustDurationMs).coerceAtLeast(0L)
    if (elapsedMs <= startMs) return 0f
    return ((elapsedMs - startMs).toFloat() / dustDurationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
}

@Composable
fun ProfileAnimatedBanner(
    photoPaths: List<String>,
    isDark: Boolean,
    surfaceColor: Color,
    modifier: Modifier = Modifier
) {
    val validPaths = remember(photoPaths) {
        photoPaths.filter { it.isNotBlank() && File(it).exists() }.take(TelefamCore.MAX_BACKGROUND_PHOTOS)
    }

    Box(modifier = modifier) {
        if (validPaths.isEmpty()) {
            AnimatedLandscapeCanvas(isDark = isDark, modifier = Modifier.fillMaxSize())
        } else {
            DustSlideshowBanner(
                validPaths = validPaths,
                isDark = isDark,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top crimson wave ribbon and bottom concave arc matching the Owner Profile reference
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val topRibbon = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.14f)
                cubicTo(w * 0.72f, h * 0.25f, w * 0.48f, h * 0.02f, w * 0.18f, h * 0.16f)
                cubicTo(w * 0.08f, h * 0.21f, w * 0.03f, h * 0.18f, 0f, h * 0.12f)
                close()
            }
            drawPath(
                path = topRibbon,
                brush = Brush.horizontalGradient(listOf(TelefamCrimsonDeep, TelefamCrimsonBright, TelefamCrimsonDeep))
            )

            val bottomCutout = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.80f)
                cubicTo(w * 0.28f, h * 0.99f, w * 0.68f, h * 0.98f, w, h * 0.76f)
                lineTo(w, h)
                close()
            }
            drawPath(path = bottomCutout, color = surfaceColor)
        }
    }
}

@Composable
private fun AnimatedLandscapeCanvas(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "profile_landscape")
    val sunRise by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 18_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "sun_rise"
    )
    val cloudDrift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 28_000, easing = LinearEasing), RepeatMode.Restart),
        label = "cloud_drift"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 6_500, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase"
    )
    val treeSway by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 5_200, easing = LinearEasing), RepeatMode.Reverse),
        label = "tree_sway"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val horizonY = h * 0.56f

        // 1. Sunset sky gradient
        val skyColors = if (isDark) {
            listOf(Color(0xFF1A0F2E), Color(0xFF6B1E5C), Color(0xFFE0521E), Color(0xFFFFB733))
        } else {
            listOf(Color(0xFF3E359B), Color(0xFFB52B7A), Color(0xFFFF7A18), Color(0xFFFFDC5E))
        }
        drawRect(
            brush = Brush.verticalGradient(colors = skyColors, startY = 0f, endY = horizonY + h * 0.08f),
            size = Size(w, horizonY + h * 0.08f)
        )

        // 2. Rising sun + warm radial glow + subtle rays
        val sunX = w * 0.43f
        val sunY = horizonY - h * (0.01f + 0.08f * sunRise)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFFCC), Color(0xFFFFCC33).copy(alpha = 0.72f), Color(0xFFFF6600).copy(alpha = 0f)),
                center = Offset(sunX, sunY),
                radius = w * 0.34f
            ),
            radius = w * 0.34f,
            center = Offset(sunX, sunY)
        )
        drawCircle(color = Color(0xFFFFF7B8), radius = h * 0.075f, center = Offset(sunX, sunY))

        // 3. Drifting clouds
        drawCloudBand(w, h, yRatio = 0.25f, progress = cloudDrift, widthFactor = 0.28f, tint = Color(0xFFFFD1DC).copy(alpha = 0.42f))
        drawCloudBand(w, h, yRatio = 0.36f, progress = (cloudDrift + 0.46f) % 1f, widthFactor = 0.34f, tint = Color(0xFFFFE5B4).copy(alpha = 0.36f))
        drawCloudBand(w, h, yRatio = 0.20f, progress = (cloudDrift + 0.78f) % 1f, widthFactor = 0.22f, tint = Color(0xFFE0BBE4).copy(alpha = 0.32f))

        // 4. Distant mountain ridge
        val farRidge = Path().apply {
            moveTo(0f, horizonY)
            lineTo(w * 0.16f, horizonY - h * 0.12f)
            lineTo(w * 0.34f, horizonY - h * 0.03f)
            lineTo(w * 0.56f, horizonY - h * 0.14f)
            lineTo(w * 0.76f, horizonY - h * 0.29f)
            lineTo(w * 0.92f, horizonY - h * 0.17f)
            lineTo(w, horizonY - h * 0.22f)
            lineTo(w, horizonY + 4f)
            lineTo(0f, horizonY + 4f)
            close()
        }
        drawPath(
            path = farRidge,
            brush = Brush.verticalGradient(
                colors = if (isDark) listOf(Color(0xFF312A5C), Color(0xFF1D1838)) else listOf(Color(0xFF6B5BA8), Color(0xFF352C68)),
                startY = horizonY - h * 0.30f,
                endY = horizonY
            )
        )

        // Foreground shaded mountain slope matching uploaded peak
        val nearRidge = Path().apply {
            moveTo(w * 0.48f, horizonY)
            lineTo(w * 0.68f, horizonY - h * 0.16f)
            lineTo(w * 0.77f, horizonY - h * 0.27f)
            lineTo(w * 0.87f, horizonY - h * 0.13f)
            lineTo(w, horizonY - h * 0.09f)
            lineTo(w, horizonY + 4f)
            close()
        }
        drawPath(path = nearRidge, color = if (isDark) Color(0xFF161329) else Color(0xFF28204F))

        // 5. Ocean / Lake water base + animated shimmering waves
        drawRect(
            brush = Brush.verticalGradient(
                colors = if (isDark) listOf(Color(0xFF7B2854), Color(0xFF2E1A47), Color(0xFF121024))
                else listOf(Color(0xFFFF9E3D), Color(0xFF8E3B7B), Color(0xFF24245E)),
                startY = horizonY,
                endY = h
            ),
            topLeft = Offset(0f, horizonY),
            size = Size(w, h - horizonY)
        )
        for (row in 0..8) {
            val ry = horizonY + h * (0.03f + row * 0.042f)
            val shimmerWidth = w * (0.14f + row * 0.045f)
            val drift = sin(wavePhase + row * 0.9f) * w * 0.035f
            drawRect(
                color = Color(0xFFFFD86B).copy(alpha = (0.48f - row * 0.04f).coerceAtLeast(0.08f)),
                topLeft = Offset(sunX - shimmerWidth / 2f + drift, ry),
                size = Size(shimmerWidth, h * 0.011f)
            )
            // Soft ocean ripple arcs
            val ripple = Path().apply {
                moveTo(0f, ry + h * 0.015f)
                var x = 0f
                while (x <= w) {
                    val yOff = sin((x / w) * 6f * PI + wavePhase + row).toFloat() * 3.2f
                    lineTo(x, ry + h * 0.015f + yOff)
                    x += w / 16f
                }
            }
            drawPath(
                path = ripple,
                color = Color.White.copy(alpha = 0.08f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f)
            )
        }

        // 6. Swaying pine tree silhouettes on both flanks
        val swayPx = treeSway * 5f
        val treeColor = if (isDark) Color(0xFF0A0D0C) else Color(0xFF141E12)
        drawPineTree(w * 0.04f, horizonY + h * 0.24f, w * 0.07f, h * 0.36f, swayPx * 0.7f, treeColor)
        drawPineTree(w * 0.11f, horizonY + h * 0.22f, w * 0.06f, h * 0.28f, swayPx, treeColor)
        drawPineTree(w * 0.18f, horizonY + h * 0.18f, w * 0.045f, h * 0.21f, swayPx * 0.6f, treeColor)
        drawPineTree(w * 0.90f, horizonY + h * 0.22f, w * 0.065f, h * 0.30f, -swayPx * 0.8f, treeColor)
        drawPineTree(w * 0.96f, horizonY + h * 0.25f, w * 0.08f, h * 0.42f, -swayPx, treeColor)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCloudBand(
    w: Float,
    h: Float,
    yRatio: Float,
    progress: Float,
    widthFactor: Float,
    tint: Color
) {
    val cloudW = w * widthFactor
    val x = -cloudW + progress * (w + cloudW * 2f)
    val y = h * yRatio
    drawOval(tint, topLeft = Offset(x, y), size = Size(cloudW, h * 0.065f))
    drawOval(tint, topLeft = Offset(x + cloudW * 0.22f, y - h * 0.025f), size = Size(cloudW * 0.56f, h * 0.06f))
    drawOval(tint, topLeft = Offset(x + cloudW * 0.48f, y + h * 0.008f), size = Size(cloudW * 0.46f, h * 0.05f))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPineTree(
    centerX: Float,
    baseY: Float,
    halfW: Float,
    treeH: Float,
    sway: Float,
    color: Color
) {
    for (tier in 0..2) {
        val tierBottom = baseY - treeH * (tier * 0.24f)
        val tierTop = tierBottom - treeH * (0.48f - tier * 0.05f)
        val tierHalfW = halfW * (1f - tier * 0.20f)
        val tierSway = sway * (0.4f + tier * 0.3f)
        val path = Path().apply {
            moveTo(centerX + tierSway, tierTop)
            lineTo(centerX - tierHalfW, tierBottom)
            lineTo(centerX + tierHalfW, tierBottom)
            close()
        }
        drawPath(path = path, color = color)
    }
    drawRect(
        color = color,
        topLeft = Offset(centerX - halfW * 0.14f, baseY - treeH * 0.04f),
        size = Size(halfW * 0.28f, treeH * 0.16f)
    )
}

@Composable
private fun DustSlideshowBanner(
    validPaths: List<String>,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    var currentIndex by remember(validPaths) { mutableIntStateOf(0) }
    var dustProgress by remember(validPaths) { mutableFloatStateOf(0f) }
    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var nextBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var particles by remember { mutableStateOf<List<DustParticle>>(emptyList()) }

    val safeIndex = currentIndex % validPaths.size
    val nextIndex = (safeIndex + 1) % validPaths.size

    LaunchedEffect(validPaths, safeIndex) {
        val curPath = validPaths[safeIndex]
        val nxtPath = validPaths[nextIndex]
        val loaded = withContext(Dispatchers.IO) {
            val cur = decodeBannerThumb(curPath)
            val nxt = if (validPaths.size > 1) decodeBannerThumb(nxtPath) else cur
            val dust = cur?.let { buildDustParticles(it, cols = 42, rows = 24) }.orEmpty()
            Triple(cur, nxt, dust)
        }
        currentBitmap = loaded.first
        nextBitmap = loaded.second
        particles = loaded.third
        dustProgress = 0f

        if (validPaths.size > 1) {
            val holdMs = (TelefamCore.BANNER_SLIDE_DURATION_MS - TelefamCore.BANNER_DUST_DURATION_MS).coerceAtLeast(1000L)
            delay(holdMs)
            val startNanos = withFrameNanos { it }
            val dustNanos = TelefamCore.BANNER_DUST_DURATION_MS * 1_000_000L
            while (true) {
                val elapsedNanos = withFrameNanos { it } - startNanos
                val p = (elapsedNanos.toFloat() / dustNanos.toFloat()).coerceIn(0f, 1f)
                dustProgress = p
                if (p >= 1f) break
            }
            currentIndex = (currentIndex + 1) % validPaths.size
        }
    }

    Box(modifier = modifier) {
        val baseBmp = if (dustProgress > 0.01f) nextBitmap ?: currentBitmap else currentBitmap
        if (baseBmp != null) {
            Image(
                bitmap = baseBmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AnimatedLandscapeCanvas(isDark = isDark, modifier = Modifier.fillMaxSize())
        }

        // CPU Canvas dust-disintegration particle layer breaking the outgoing image into drifting dust
        if (dustProgress > 0.005f && particles.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val baseCellW = w / 42f
                val baseCellH = h / 24f

                particles.forEach { pt ->
                    val localT = ((dustProgress - pt.delay) / (1f - pt.delay).coerceAtLeast(0.15f)).coerceIn(0f, 1f)
                    if (localT >= 1f) return@forEach
                    val eased = localT * localT
                    val drawX = pt.normX * w + pt.vx * eased * w * 0.24f
                    val drawY = pt.normY * h + pt.vy * eased * h * 0.42f
                    val alpha = (1f - localT).coerceIn(0f, 1f)
                    val radius = (minOf(baseCellW, baseCellH) * 0.72f * pt.sizeFactor * (1f - localT * 0.35f)).coerceAtLeast(1.5f)
                    if (localT <= 0.01f) {
                        drawRect(
                            color = pt.color,
                            topLeft = Offset(drawX - baseCellW * 0.55f, drawY - baseCellH * 0.55f),
                            size = Size(baseCellW * 1.15f, baseCellH * 1.15f)
                        )
                    } else {
                        drawCircle(
                            color = pt.color.copy(alpha = alpha),
                            radius = radius,
                            center = Offset(drawX, drawY)
                        )
                    }
                }
            }
        }
    }
}

private fun decodeBannerThumb(path: String): Bitmap? = runCatching {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, opts)
    var sample = 1
    while (opts.outWidth / sample > 960 || opts.outHeight / sample > 540) sample *= 2
    BitmapFactory.decodeFile(
        path,
        BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
    )
}.getOrNull()

private fun buildDustParticles(bitmap: Bitmap, cols: Int, rows: Int): List<DustParticle> {
    val rng = Random(bitmap.width * 31 + bitmap.height)
    val result = ArrayList<DustParticle>(cols * rows)
    val bw = bitmap.width.coerceAtLeast(1)
    val bh = bitmap.height.coerceAtLeast(1)
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val nx = (c + 0.5f) / cols
            val ny = (r + 0.5f) / rows
            val px = (nx * (bw - 1)).toInt().coerceIn(0, bw - 1)
            val py = (ny * (bh - 1)).toInt().coerceIn(0, bh - 1)
            val argb = bitmap.getPixel(px, py)
            val angle = rng.nextFloat() * 0.9f - 0.35f
            val vx = cos(angle.toDouble()).toFloat() * (0.35f + rng.nextFloat() * 0.95f)
            val vy = -0.35f - rng.nextFloat() * 0.9f
            // Sweep disintegration smoothly from right-to-left / center outward with jitter
            val delay = ((1f - nx) * 0.36f + rng.nextFloat() * 0.22f).coerceIn(0f, 0.58f)
            result.add(
                DustParticle(
                    normX = nx,
                    normY = ny,
                    vx = vx,
                    vy = vy,
                    delay = delay,
                    sizeFactor = 0.75f + rng.nextFloat() * 0.65f,
                    color = Color(argb)
                )
            )
        }
    }
    return result
}
