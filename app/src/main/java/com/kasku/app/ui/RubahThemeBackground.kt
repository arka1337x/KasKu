package com.kasku.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class FallingLeaf(
    val xStart: Float,
    val phase: Float,
    val speed: Float,
    val size: Float,
    val swayAmp: Float,
    val color: Color
)

private data class Sparkle(
    val x: Float,
    val y: Float,
    val phase: Float,
    val radius: Float
)

private val LeafColors = listOf(
    Color(0xFFD96B27),
    Color(0xFFF09A3E),
    Color(0xFFE8B84B),
    Color(0xFFC95A3A)
)

@Composable
fun RubahAnimatedBackground(
    modifier: Modifier = Modifier,
    showTreeAndFox: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "rubah_bg")

    val windPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wind"
    )

    val cloudProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloud"
    )

    val leafProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "leaves"
    )

    val foxCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fox_cycle"
    )

    val sunPulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sun_pulse"
    )

    val leaves = remember {
        listOf(
            FallingLeaf(0.10f, 0.05f, 1.0f, 8f, 22f, LeafColors[0]),
            FallingLeaf(0.24f, 0.42f, 1.0f, 7f, 18f, LeafColors[1]),
            FallingLeaf(0.38f, 0.78f, 1.0f, 9f, 26f, LeafColors[2]),
            FallingLeaf(0.54f, 0.21f, 1.0f, 7.5f, 20f, LeafColors[3]),
            FallingLeaf(0.68f, 0.63f, 1.0f, 8.5f, 24f, LeafColors[0]),
            FallingLeaf(0.82f, 0.33f, 1.0f, 7f, 19f, LeafColors[1]),
            FallingLeaf(0.91f, 0.88f, 1.0f, 8f, 21f, LeafColors[2]),
            FallingLeaf(0.16f, 0.57f, 1.0f, 6.5f, 16f, LeafColors[3])
        )
    }

    val sparkles = remember {
        listOf(
            Sparkle(0.18f, 0.28f, 0.0f, 3.2f),
            Sparkle(0.76f, 0.20f, 1.4f, 2.8f),
            Sparkle(0.45f, 0.36f, 2.6f, 2.5f),
            Sparkle(0.84f, 0.48f, 3.8f, 3.0f),
            Sparkle(0.30f, 0.64f, 5.0f, 2.6f),
            Sparkle(0.62f, 0.72f, 0.9f, 3.1f)
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Warm sunset sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFF7EE),
                    Color(0xFFFDE4C8),
                    Color(0xFFF7CFA0)
                )
            )
        )

        // 2. Soft glowing sun orb
        val sunCenter = Offset(w * 0.82f, h * 0.14f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFE7A3).copy(alpha = 0.70f),
                    Color(0xFFF9B86B).copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = sunCenter,
                radius = w * 0.34f * sunPulse
            ),
            radius = w * 0.34f * sunPulse,
            center = sunCenter
        )
        drawCircle(
            color = Color(0xFFFFF1C6).copy(alpha = 0.85f),
            radius = w * 0.075f,
            center = sunCenter
        )

        // 3. Drifting soft clouds
        drawCloud(
            x = ((cloudProgress + 0.12f) % 1.35f - 0.18f) * w,
            y = h * 0.10f,
            scale = w * 0.0022f,
            alpha = 0.58f
        )
        drawCloud(
            x = ((cloudProgress * 0.5f + 0.62f) % 1.35f - 0.18f) * w,
            y = h * 0.22f,
            scale = w * 0.0017f,
            alpha = 0.45f
        )
        drawCloud(
            x = ((cloudProgress * 0.5f + 0.05f) % 1.35f - 0.18f) * w,
            y = h * 0.35f,
            scale = w * 0.0014f,
            alpha = 0.35f
        )

        // 4. Layered rolling hills at the bottom (positioned above floating nav bar)
        val backHillY = h * 0.73f
        val backHill = Path().apply {
            moveTo(0f, h)
            lineTo(0f, backHillY + h * 0.03f)
            quadraticTo(w * 0.28f, backHillY - h * 0.05f, w * 0.58f, backHillY + h * 0.01f)
            quadraticTo(w * 0.82f, backHillY + h * 0.05f, w, backHillY - h * 0.02f)
            lineTo(w, h)
            close()
        }
        drawPath(backHill, color = Color(0xFFD5DFB8).copy(alpha = 0.85f))

        val frontHillY = h * 0.77f
        val frontHill = Path().apply {
            moveTo(0f, h)
            lineTo(0f, frontHillY + h * 0.015f)
            quadraticTo(w * 0.35f, frontHillY - h * 0.035f, w * 0.70f, frontHillY + h * 0.02f)
            quadraticTo(w * 0.88f, frontHillY + h * 0.04f, w, frontHillY + h * 0.005f)
            lineTo(w, h)
            close()
        }
        drawPath(
            path = frontHill,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF9EB57C), Color(0xFF7B945B)),
                startY = frontHillY - h * 0.04f,
                endY = h
            )
        )

        // 5. Swaying autumn tree + animated fox sitting completely above floating nav bar
        if (showTreeAndFox) {
            val groundY = h * 0.805f
            val sceneScale = w / 360f
            drawTreeAndFoxScene(
                anchorX = w * 0.26f,
                groundY = groundY,
                scale = sceneScale,
                windPhase = windPhase,
                foxCycle = foxCycle
            )
        }

        // 6. Soft drifting warm sparkles
        val dpScale = w / 400f
        sparkles.forEach { sp ->
            val twinkle = ((sin(windPhase + sp.phase) + 1f) * 0.5f)
            val offsetY = cos(windPhase * 0.5f + sp.phase) * 8f * dpScale
            drawCircle(
                color = Color(0xFFFFF4C2).copy(alpha = 0.20f + twinkle * 0.45f),
                radius = sp.radius * dpScale * (0.75f + twinkle * 0.5f),
                center = Offset(sp.x * w, sp.y * h + offsetY)
            )
        }

        // 7. Falling autumn leaves drifting downward
        leaves.forEach { leaf ->
            val t = (leafProgress + leaf.phase) % 1f
            val x = leaf.xStart * w + sin(t * 2f * PI.toFloat() * 2f + leaf.phase * 6f) * leaf.swayAmp * dpScale
            val y = -20f * dpScale + t * (h + 40f * dpScale)
            val angle = sin(t * 2f * PI.toFloat() * 2.5f + leaf.phase * 4f) * 42f + t * 90f
            drawFallingLeaf(
                center = Offset(x, y),
                size = leaf.size * dpScale,
                rotationDeg = angle,
                color = leaf.color.copy(alpha = 0.78f)
            )
        }
    }
}

/**
 * Animated autumn tree & moving fox scene designed to live directly inside
 * the "Sisa uang bulan ini" balance card on HomeScreen.
 * The tree anchors on the right and the fox sits underneath facing left toward the balance.
 */
@Composable
fun RubahSaldoCardBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "rubah_saldo_card")

    val windPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "saldo_wind"
    )

    val foxCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "saldo_fox"
    )

    val leafProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "saldo_leaf"
    )

    val cloudProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "saldo_cloud"
    )

    val cardLeaves = remember {
        listOf(
            FallingLeaf(0.14f, 0.15f, 1f, 5.5f, 12f, LeafColors[0]),
            FallingLeaf(0.42f, 0.52f, 1f, 5f, 14f, LeafColors[1]),
            FallingLeaf(0.66f, 0.84f, 1f, 5.2f, 12f, LeafColors[2]),
            FallingLeaf(0.84f, 0.34f, 1f, 4.8f, 10f, LeafColors[3])
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. Warm cream-sunset sky gradient (high contrast for deep espresso balance text)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFF5E8),
                    Color(0xFFFCDAB4),
                    Color(0xFFF4BE86)
                )
            )
        )

        // 2. Soft glowing sun orb near upper center
        val sunCenter = Offset(w * 0.56f, h * 0.24f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFF1C7).copy(alpha = 0.80f), Color.Transparent),
                center = sunCenter,
                radius = h * 0.36f
            ),
            radius = h * 0.36f,
            center = sunCenter
        )
        drawCircle(
            color = Color(0xFFFFF8E2).copy(alpha = 0.90f),
            radius = h * 0.085f,
            center = sunCenter
        )

        // 3. Soft drifting clouds
        drawCloud(
            x = ((cloudProgress + 0.15f) % 1.3f - 0.15f) * w,
            y = h * 0.16f,
            scale = w * 0.00115f,
            alpha = 0.62f
        )
        drawCloud(
            x = ((cloudProgress * 0.6f + 0.60f) % 1.3f - 0.15f) * w,
            y = h * 0.30f,
            scale = w * 0.0009f,
            alpha = 0.45f
        )

        // 4. Rolling hills filling the lower strip behind the progress bar & Masuk/Keluar pills
        val hillBack = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.54f)
            quadraticTo(w * 0.32f, h * 0.48f, w * 0.68f, h * 0.55f)
            quadraticTo(w * 0.86f, h * 0.58f, w, h * 0.51f)
            lineTo(w, h)
            close()
        }
        drawPath(hillBack, color = Color(0xFFC5D5A5))

        val hillFront = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.59f)
            quadraticTo(w * 0.35f, h * 0.54f, w * 0.72f, h * 0.595f)
            quadraticTo(w * 0.88f, h * 0.615f, w, h * 0.57f)
            lineTo(w, h)
            close()
        }
        drawPath(
            path = hillFront,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF83A15C), Color(0xFF5D793E)),
                startY = h * 0.54f,
                endY = h
            )
        )

        // 5. Swaying autumn tree on the right with moving fox underneath facing left
        val groundY = h * 0.59f
        val sceneScale = (h / 315f).coerceAtMost(w / 460f)
        drawTreeAndFoxScene(
            anchorX = w * 0.90f,
            groundY = groundY,
            scale = sceneScale,
            windPhase = windPhase,
            foxCycle = foxCycle,
            flipHorizontal = true
        )

        // 6. Falling autumn leaves drifting across the card
        val leafScale = h / 210f
        cardLeaves.forEach { leaf ->
            val t = (leafProgress + leaf.phase) % 1f
            val lx = leaf.xStart * w + sin(t * 2f * PI.toFloat() * 1.5f + leaf.phase * 5f) * leaf.swayAmp * leafScale
            val ly = -12f * leafScale + t * (h + 24f * leafScale)
            val angle = sin(t * 2f * PI.toFloat() * 2f + leaf.phase * 4f) * 35f + t * 65f
            drawFallingLeaf(Offset(lx, ly), leaf.size * leafScale, angle, leaf.color.copy(alpha = 0.78f))
        }
    }
}

/**
 * Crisp unobstructed hero banner showing the swaying autumn tree and moving fox.
 */
@Composable
fun RubahHeroBanner(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "rubah_hero")

    val windPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_wind"
    )

    val foxCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_fox"
    )

    val leafProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_leaf"
    )

    val cloudProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_cloud"
    )

    val bannerLeaves = remember {
        listOf(
            FallingLeaf(0.18f, 0.12f, 1f, 6.5f, 14f, LeafColors[0]),
            FallingLeaf(0.36f, 0.48f, 1f, 6f, 16f, LeafColors[1]),
            FallingLeaf(0.55f, 0.80f, 1f, 5.5f, 12f, LeafColors[2]),
            FallingLeaf(0.76f, 0.30f, 1f, 6f, 14f, LeafColors[3])
        )
    }

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.65f), shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Sky gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFF3E4), Color(0xFFFCD8B2), Color(0xFFF5BE86))
                )
            )

            // Warm sun
            val sunCenter = Offset(w * 0.83f, h * 0.28f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF0C2).copy(alpha = 0.85f), Color.Transparent),
                    center = sunCenter,
                    radius = h * 0.48f
                ),
                radius = h * 0.48f,
                center = sunCenter
            )
            drawCircle(
                color = Color(0xFFFFF6DC),
                radius = h * 0.115f,
                center = sunCenter
            )

            // Soft drifting clouds
            drawCloud(
                x = ((cloudProgress + 0.18f) % 1.3f - 0.15f) * w,
                y = h * 0.22f,
                scale = w * 0.0014f,
                alpha = 0.65f
            )
            drawCloud(
                x = ((cloudProgress * 0.6f + 0.65f) % 1.3f - 0.15f) * w,
                y = h * 0.34f,
                scale = w * 0.0011f,
                alpha = 0.50f
            )

            // Rolling meadow hills
            val hillBack = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.72f)
                quadraticTo(w * 0.35f, h * 0.56f, w * 0.72f, h * 0.74f)
                quadraticTo(w * 0.88f, h * 0.80f, w, h * 0.68f)
                lineTo(w, h)
                close()
            }
            drawPath(hillBack, color = Color(0xFFC5D5A5))

            val hillFront = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.79f)
                quadraticTo(w * 0.32f, h * 0.69f, w * 0.68f, h * 0.82f)
                quadraticTo(w * 0.88f, h * 0.87f, w, h * 0.76f)
                lineTo(w, h)
                close()
            }
            drawPath(
                path = hillFront,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF8EAA68), Color(0xFF6B854D)),
                    startY = h * 0.70f,
                    endY = h
                )
            )

            // Autumn tree & moving fox nestled right underneath (density-independent)
            val sceneScale = h / 216f
            drawTreeAndFoxScene(
                anchorX = w * 0.24f,
                groundY = h * 0.86f,
                scale = sceneScale,
                windPhase = windPhase,
                foxCycle = foxCycle
            )

            // Falling leaves inside banner
            val leafScale = h / 160f
            bannerLeaves.forEach { leaf ->
                val t = (leafProgress + leaf.phase) % 1f
                val lx = leaf.xStart * w + sin(t * 2f * PI.toFloat() * 1.5f + leaf.phase * 5f) * leaf.swayAmp * leafScale
                val ly = -12f * leafScale + t * (h + 24f * leafScale)
                val angle = sin(t * 2f * PI.toFloat() * 2f + leaf.phase * 4f) * 35f + t * 65f
                drawFallingLeaf(Offset(lx, ly), leaf.size * leafScale, angle, leaf.color.copy(alpha = 0.85f))
            }
        }

        // Subtle cozy label in the top-right corner
        Text(
            text = "Rubah Senja",
            color = Color(0xFF5C3A28).copy(alpha = 0.80f),
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

private fun DrawScope.drawCloud(x: Float, y: Float, scale: Float, alpha: Float) {
    val c = Color.White.copy(alpha = alpha)
    drawCircle(c, radius = 22f * scale, center = Offset(x, y))
    drawCircle(c, radius = 28f * scale, center = Offset(x + 22f * scale, y - 8f * scale))
    drawCircle(c, radius = 22f * scale, center = Offset(x + 48f * scale, y - 2f * scale))
    drawRoundRect(
        color = c,
        topLeft = Offset(x - 16f * scale, y - 2f * scale),
        size = Size(80f * scale, 24f * scale),
        cornerRadius = CornerRadius(12f * scale, 12f * scale)
    )
}

private fun DrawScope.drawFallingLeaf(
    center: Offset,
    size: Float,
    rotationDeg: Float,
    color: Color
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y - size)
            quadraticTo(center.x + size * 0.85f, center.y, center.x, center.y + size)
            quadraticTo(center.x - size * 0.85f, center.y, center.x, center.y - size)
            close()
        }
        drawPath(path, color = color)
        drawLine(
            color = Color(0xFF5C3A28).copy(alpha = 0.35f),
            start = Offset(center.x, center.y - size * 0.7f),
            end = Offset(center.x, center.y + size * 0.85f),
            strokeWidth = (size * 0.08f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawTreeAndFoxScene(
    anchorX: Float,
    groundY: Float,
    scale: Float,
    windPhase: Float,
    foxCycle: Float,
    flipHorizontal: Boolean = false
) {
    withTransform(
        transformBlock = {
            if (flipHorizontal) {
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset(anchorX, groundY))
            }
        }
    ) {
        // Ground shadow under tree and fox
        drawOval(
            color = Color(0xFF42542F).copy(alpha = 0.28f),
            topLeft = Offset(anchorX - 48f * scale, groundY - 5f * scale),
            size = Size(188f * scale, 18f * scale)
        )

    // --- 1. Autumn Tree ---
    val trunkTopY = groundY - 96f * scale
    val trunkPath = Path().apply {
        moveTo(anchorX - 24f * scale, groundY + 4f * scale)
        quadraticTo(anchorX - 10f * scale, groundY - 12f * scale, anchorX - 11f * scale, groundY - 46f * scale)
        quadraticTo(anchorX - 12f * scale, groundY - 76f * scale, anchorX - 6f * scale, trunkTopY)
        lineTo(anchorX + 9f * scale, trunkTopY)
        quadraticTo(anchorX + 6f * scale, groundY - 70f * scale, anchorX + 12f * scale, groundY - 40f * scale)
        quadraticTo(anchorX + 16f * scale, groundY - 12f * scale, anchorX + 28f * scale, groundY + 4f * scale)
        close()
    }
    drawPath(trunkPath, color = Color(0xFF5C3A28))

    // Bark highlight
    val barkHighlight = Path().apply {
        moveTo(anchorX - 5f * scale, groundY - 8f * scale)
        quadraticTo(anchorX - 6f * scale, groundY - 50f * scale, anchorX - 2f * scale, trunkTopY + 12f * scale)
    }
    drawPath(
        barkHighlight,
        color = Color(0xFF83553A).copy(alpha = 0.55f),
        style = Stroke(width = 4.5f * scale, cap = StrokeCap.Round)
    )

    // Arching branches extending right over the fox
    val branchRight = Path().apply {
        moveTo(anchorX + 6f * scale, groundY - 70f * scale)
        quadraticTo(anchorX + 42f * scale, groundY - 96f * scale, anchorX + 80f * scale, groundY - 86f * scale)
    }
    drawPath(
        branchRight,
        color = Color(0xFF5C3A28),
        style = Stroke(width = 8f * scale, cap = StrokeCap.Round)
    )

    val branchLeft = Path().apply {
        moveTo(anchorX - 6f * scale, groundY - 74f * scale)
        quadraticTo(anchorX - 26f * scale, groundY - 92f * scale, anchorX - 42f * scale, groundY - 90f * scale)
    }
    drawPath(
        branchLeft,
        color = Color(0xFF5C3A28),
        style = Stroke(width = 6f * scale, cap = StrokeCap.Round)
    )

    // Gently swaying foliage canopy
    val canopySwayDeg = sin(windPhase) * 2.1f
    val swayShiftX = sin(windPhase) * 3.5f * scale
    withTransform({
        rotate(degrees = canopySwayDeg, pivot = Offset(anchorX, groundY - 78f * scale))
        translate(left = swayShiftX, top = 0f)
    }) {
        // Shadow layer
        drawCircle(Color(0xFF5E7849), 40f * scale, Offset(anchorX - 28f * scale, trunkTopY + 4f * scale))
        drawCircle(Color(0xFF9E4A24), 46f * scale, Offset(anchorX + 54f * scale, trunkTopY - 2f * scale))
        drawCircle(Color(0xFF5A744B), 44f * scale, Offset(anchorX + 18f * scale, trunkTopY - 22f * scale))

        // Mid autumn layer
        drawCircle(Color(0xFFC85B26), 44f * scale, Offset(anchorX - 18f * scale, trunkTopY - 12f * scale))
        drawCircle(Color(0xFFDC722A), 48f * scale, Offset(anchorX + 26f * scale, trunkTopY - 10f * scale))
        drawCircle(Color(0xFF7D9554), 34f * scale, Offset(anchorX + 82f * scale, trunkTopY + 8f * scale))

        // Bright sunlit highlights
        drawCircle(Color(0xFFF09636), 34f * scale, Offset(anchorX + 4f * scale, trunkTopY - 26f * scale))
        drawCircle(Color(0xFFF5BA52), 26f * scale, Offset(anchorX + 44f * scale, trunkTopY - 18f * scale))
        drawCircle(Color(0xFFEE8A30), 22f * scale, Offset(anchorX + 74f * scale, trunkTopY + 2f * scale))
    }

    // --- 2. Moving Cute Fox under the tree ---
    val foxX = anchorX + 68f * scale
    val foxGroundY = groundY + 2f * scale
    drawAnimatedFox(
        x = foxX,
        groundY = foxGroundY,
        scale = scale,
        foxCycle = foxCycle
    )

    // Fallen leaves resting on the grass beside the tree & fox
    drawFallingLeaf(Offset(anchorX + 22f * scale, groundY + 4f * scale), 5.5f * scale, 58f, Color(0xFFD96B27))
    drawFallingLeaf(Offset(anchorX + 114f * scale, groundY + 5f * scale), 5f * scale, -40f, Color(0xFFF09A3E))
    drawFallingLeaf(Offset(anchorX - 24f * scale, groundY + 6f * scale), 5f * scale, 72f, Color(0xFFE8B84B))

    // Small swaying grass tufts
    drawGrassTuft(anchorX + 34f * scale, groundY + 5f * scale, scale, windPhase)
    drawGrassTuft(anchorX + 106f * scale, groundY + 4f * scale, scale * 0.9f, windPhase + 1.2f)
    }
}

private fun DrawScope.drawGrassTuft(x: Float, y: Float, scale: Float, phase: Float) {
    val sway = sin(phase) * 2.5f * scale
    val color = Color(0xFF5D7840)
    drawLine(color, Offset(x, y), Offset(x - 4f * scale + sway, y - 10f * scale), 2f * scale, StrokeCap.Round)
    drawLine(color, Offset(x + 2f * scale, y), Offset(x + 3f * scale + sway * 1.2f, y - 13f * scale), 2f * scale, StrokeCap.Round)
    drawLine(color, Offset(x + 5f * scale, y), Offset(x + 9f * scale + sway, y - 9f * scale), 2f * scale, StrokeCap.Round)
}

private fun DrawScope.drawAnimatedFox(
    x: Float,
    groundY: Float,
    scale: Float,
    foxCycle: Float
) {
    val foxOrange = Color(0xFFE8702A)
    val foxShade = Color(0xFFC9581D)
    val foxCream = Color(0xFFFFF8EE)
    val foxDark = Color(0xFF3E251B)
    val innerEar = Color(0xFFFFDFC2)

    // Smooth coordinated motion
    val tailWagDeg = sin(foxCycle * 2f) * 11f
    val breathLift = (sin(foxCycle) * 0.5f + 0.5f) * 2.6f * scale
    val headTiltDeg = sin(foxCycle + 0.6f) * 3.8f
    // Occasional playful ear twitch near the peak of the cycle
    val twitchWave = sin(foxCycle * 3f).coerceAtLeast(0f)
    val earTwitchDeg = if (twitchWave > 0.78f) (twitchWave - 0.78f) * 55f else 0f
    // Blink briefly once per cycle
    val isBlinking = sin(foxCycle + 1.8f) > 0.91f

    // Fluffy Wagging Tail (anchored behind lower body)
    val tailPivot = Offset(x - 12f * scale, groundY - 12f * scale)
    rotate(degrees = tailWagDeg, pivot = tailPivot) {
        val tailPath = Path().apply {
            moveTo(tailPivot.x, tailPivot.y + 4f * scale)
            cubicTo(
                tailPivot.x - 28f * scale, tailPivot.y + 12f * scale,
                tailPivot.x - 42f * scale, tailPivot.y - 12f * scale,
                tailPivot.x - 32f * scale, tailPivot.y - 30f * scale
            )
            cubicTo(
                tailPivot.x - 18f * scale, tailPivot.y - 26f * scale,
                tailPivot.x - 6f * scale, tailPivot.y - 10f * scale,
                tailPivot.x + 2f * scale, tailPivot.y - 2f * scale
            )
            close()
        }
        drawPath(tailPath, color = foxOrange)

        // Tail underside shadow
        val tailShade = Path().apply {
            moveTo(tailPivot.x, tailPivot.y + 4f * scale)
            cubicTo(
                tailPivot.x - 24f * scale, tailPivot.y + 11f * scale,
                tailPivot.x - 36f * scale, tailPivot.y - 6f * scale,
                tailPivot.x - 31f * scale, tailPivot.y - 20f * scale
            )
            quadraticTo(
                tailPivot.x - 20f * scale, tailPivot.y + 1f * scale,
                tailPivot.x, tailPivot.y + 1f * scale
            )
            close()
        }
        drawPath(tailShade, color = foxShade.copy(alpha = 0.45f))

        // White fluffy tail tip
        val tipPath = Path().apply {
            moveTo(tailPivot.x - 32f * scale, tailPivot.y - 30f * scale)
            quadraticTo(tailPivot.x - 39f * scale, tailPivot.y - 20f * scale, tailPivot.x - 33f * scale, tailPivot.y - 12f * scale)
            quadraticTo(tailPivot.x - 24f * scale, tailPivot.y - 16f * scale, tailPivot.x - 21f * scale, tailPivot.y - 22f * scale)
            close()
        }
        drawPath(tipPath, color = foxCream)
    }

    // Back sitting haunch
    drawOval(
        color = foxShade,
        topLeft = Offset(x - 18f * scale, groundY - 26f * scale - breathLift * 0.4f),
        size = Size(28f * scale, 26f * scale)
    )

    // Sitting Torso (breathing gently)
    val bodyPath = Path().apply {
        moveTo(x - 12f * scale, groundY - 2f * scale)
        cubicTo(
            x - 14f * scale, groundY - 28f * scale - breathLift,
            x - 4f * scale, groundY - 40f * scale - breathLift,
            x + 12f * scale, groundY - 36f * scale - breathLift
        )
        cubicTo(
            x + 22f * scale, groundY - 30f * scale - breathLift,
            x + 20f * scale, groundY - 12f * scale,
            x + 16f * scale, groundY - 2f * scale
        )
        close()
    }
    drawPath(bodyPath, color = foxOrange)

    // Fluffy cream chest fur
    val chestPath = Path().apply {
        moveTo(x + 4f * scale, groundY - 34f * scale - breathLift)
        quadraticTo(x + 20f * scale, groundY - 28f * scale - breathLift, x + 15f * scale, groundY - 11f * scale)
        quadraticTo(x + 7f * scale, groundY - 15f * scale, x + 4f * scale, groundY - 34f * scale - breathLift)
        close()
    }
    drawPath(chestPath, color = foxCream)

    // Cute front legs & dark paws
    drawRoundRect(
        color = foxOrange,
        topLeft = Offset(x + 4f * scale, groundY - 16f * scale),
        size = Size(6.5f * scale, 15f * scale),
        cornerRadius = CornerRadius(3.5f * scale, 3.5f * scale)
    )
    drawRoundRect(
        color = foxOrange,
        topLeft = Offset(x + 12f * scale, groundY - 16f * scale),
        size = Size(6.5f * scale, 15f * scale),
        cornerRadius = CornerRadius(3.5f * scale, 3.5f * scale)
    )
    drawOval(foxDark, Offset(x + 3.5f * scale, groundY - 5.5f * scale), Size(8.5f * scale, 5.5f * scale))
    drawOval(foxDark, Offset(x + 11.5f * scale, groundY - 5.5f * scale), Size(8.5f * scale, 5.5f * scale))

    // Head (with gentle tilt & blinking eyes)
    val neckPivot = Offset(x + 9f * scale, groundY - 34f * scale - breathLift)
    rotate(degrees = headTiltDeg, pivot = neckPivot) {
        val hx = x + 10f * scale
        val hy = groundY - 46f * scale - breathLift

        // Back ear (with playful twitch)
        val backEarPivot = Offset(hx + 4f * scale, hy - 8f * scale)
        rotate(degrees = earTwitchDeg, pivot = backEarPivot) {
            val backEar = Path().apply {
                moveTo(hx - 1f * scale, hy - 6f * scale)
                lineTo(hx + 7f * scale, hy - 25f * scale)
                lineTo(hx + 12f * scale, hy - 5f * scale)
                close()
            }
            drawPath(backEar, color = foxShade)
            val backEarTip = Path().apply {
                moveTo(hx + 4f * scale, hy - 18f * scale)
                lineTo(hx + 7f * scale, hy - 25f * scale)
                lineTo(hx + 9.2f * scale, hy - 16.5f * scale)
                close()
            }
            drawPath(backEarTip, color = foxDark)
        }

        // Front ear
        val frontEar = Path().apply {
            moveTo(hx - 11f * scale, hy - 3f * scale)
            lineTo(hx - 10f * scale, hy - 26f * scale)
            lineTo(hx + 2f * scale, hy - 10f * scale)
            close()
        }
        drawPath(frontEar, color = foxOrange)
        val frontEarInner = Path().apply {
            moveTo(hx - 8.5f * scale, hy - 6f * scale)
            lineTo(hx - 8.5f * scale, hy - 20f * scale)
            lineTo(hx - 1.5f * scale, hy - 11f * scale)
            close()
        }
        drawPath(frontEarInner, color = innerEar)
        val frontEarTip = Path().apply {
            moveTo(hx - 10.6f * scale, hy - 18.5f * scale)
            lineTo(hx - 10f * scale, hy - 26f * scale)
            lineTo(hx - 6.2f * scale, hy - 19.8f * scale)
            close()
        }
        drawPath(frontEarTip, color = foxDark)

        // Head base & cute tapered snout
        drawOval(
            color = foxOrange,
            topLeft = Offset(hx - 15f * scale, hy - 12f * scale),
            size = Size(28f * scale, 22f * scale)
        )
        val snout = Path().apply {
            moveTo(hx + 6f * scale, hy - 6f * scale)
            quadraticTo(hx + 22f * scale, hy - 2f * scale, hx + 25f * scale, hy + 2f * scale)
            quadraticTo(hx + 20f * scale, hy + 9f * scale, hx + 6f * scale, hy + 9f * scale)
            close()
        }
        drawPath(snout, color = foxOrange)

        // Cream cheek & lower snout patch
        val cheekPatch = Path().apply {
            moveTo(hx - 14f * scale, hy + 2f * scale)
            quadraticTo(hx - 18f * scale, hy + 7f * scale, hx - 9f * scale, hy + 10f * scale)
            quadraticTo(hx + 8f * scale, hy + 12f * scale, hx + 24f * scale, hy + 3.5f * scale)
            quadraticTo(hx + 16f * scale, hy + 0.5f * scale, hx + 4f * scale, hy + 3f * scale)
            quadraticTo(hx - 6f * scale, hy + 1f * scale, hx - 14f * scale, hy + 2f * scale)
            close()
        }
        drawPath(cheekPatch, color = foxCream)

        // Shiny button nose
        drawOval(
            color = Color(0xFF2B1810),
            topLeft = Offset(hx + 22.5f * scale, hy - 0.5f * scale),
            size = Size(5.5f * scale, 4.2f * scale)
        )

        // Tiny cozy smile
        val smile = Path().apply {
            moveTo(hx + 15f * scale, hy + 6.5f * scale)
            quadraticTo(hx + 19.5f * scale, hy + 8.5f * scale, hx + 22.5f * scale, hy + 5.5f * scale)
        }
        drawPath(
            smile,
            color = foxDark.copy(alpha = 0.7f),
            style = Stroke(width = 1.3f * scale, cap = StrokeCap.Round)
        )

        // Expressive blinking eye
        val eyeCenter = Offset(hx + 5.5f * scale, hy - 1.5f * scale)
        if (isBlinking) {
            val blink = Path().apply {
                moveTo(eyeCenter.x - 3f * scale, eyeCenter.y + 0.5f * scale)
                quadraticTo(eyeCenter.x, eyeCenter.y + 3f * scale, eyeCenter.x + 3f * scale, eyeCenter.y + 0.5f * scale)
            }
            drawPath(
                blink,
                color = Color(0xFF2B1810),
                style = Stroke(width = 1.8f * scale, cap = StrokeCap.Round)
            )
        } else {
            drawCircle(Color(0xFF2B1810), radius = 2.8f * scale, center = eyeCenter)
            drawCircle(Color.White, radius = 0.95f * scale, center = Offset(eyeCenter.x + 0.9f * scale, eyeCenter.y - 1f * scale))
        }
    }
}

enum class RubahNominalStyle {
    FAJAR,
    MALAM
}

/**
 * Distinct animated fox card backgrounds for nominal input cards on Isi Saldo,
 * Catat Pengeluaran, and Transfer Saldo — visually different from HomeScreen's sunset card.
 *
 * - MALAM (Catat Pengeluaran): Starry night sky, crescent moon, fireflies, curled-up sleeping fox with floating z's.
 * - FAJAR (Isi Saldo / Transfer): Emerald dusk to golden sunrise, rising sun glow, morning sparkles, perky awake fox.
 */
@Composable
fun RubahNominalCardBackground(
    style: RubahNominalStyle,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "rubah_nominal_${style.name}")

    val windPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "nom_wind"
    )

    val foxCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (style == RubahNominalStyle.MALAM) 4600 else 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "nom_fox"
    )

    val floatProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "nom_float"
    )

    val sunPulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nom_pulse"
    )

    val stars = remember {
        listOf(
            Sparkle(0.32f, 0.16f, 0.2f, 1.8f),
            Sparkle(0.46f, 0.28f, 1.6f, 1.5f),
            Sparkle(0.56f, 0.13f, 2.8f, 2.2f),
            Sparkle(0.65f, 0.32f, 0.9f, 1.6f),
            Sparkle(0.74f, 0.18f, 3.7f, 1.9f),
            Sparkle(0.92f, 0.36f, 4.9f, 1.6f),
            Sparkle(0.42f, 0.44f, 2.1f, 1.4f),
            Sparkle(0.62f, 0.47f, 5.2f, 1.7f)
        )
    }

    val fireflies = remember {
        listOf(
            Sparkle(0.54f, 0.48f, 0.3f, 2.6f),
            Sparkle(0.66f, 0.36f, 1.9f, 2.3f),
            Sparkle(0.78f, 0.42f, 3.4f, 2.8f),
            Sparkle(0.90f, 0.50f, 4.6f, 2.2f),
            Sparkle(0.44f, 0.52f, 2.5f, 2.0f)
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val dpScale = h / 145f

        if (style == RubahNominalStyle.MALAM) {
            // 1. Cozy starry night indigo-plum gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF191C33),
                        Color(0xFF282242),
                        Color(0xFF3A2842)
                    )
                )
            )

            // 2. Twinkling stars
            stars.forEach { (sx, sy, phase, r) ->
                val twinkle = (sin(windPhase + phase) + 1f) * 0.5f
                drawCircle(
                    color = Color(0xFFFFF6D6).copy(alpha = 0.25f + twinkle * 0.65f),
                    radius = r * dpScale * (0.75f + twinkle * 0.4f),
                    center = Offset(sx * w, sy * h)
                )
            }

            // 3. Glowing crescent moon (top right)
            val moonCenter = Offset(w * 0.87f, h * 0.23f)
            val moonR = 13.5f * dpScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFEBA8).copy(alpha = 0.40f * sunPulse),
                        Color.Transparent
                    ),
                    center = moonCenter,
                    radius = moonR * 2.8f * sunPulse
                ),
                radius = moonR * 2.8f * sunPulse,
                center = moonCenter
            )
            drawCircle(Color(0xFFFFF2C2), moonR, moonCenter)
            drawCircle(
                color = Color(0xFF1E1F3A),
                radius = moonR * 0.86f,
                center = Offset(moonCenter.x - moonR * 0.34f, moonCenter.y - moonR * 0.14f)
            )

            // 4. Rolling dark forest hills behind quick-amount chips
            val backHill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.59f)
                quadraticTo(w * 0.34f, h * 0.51f, w * 0.70f, h * 0.59f)
                quadraticTo(w * 0.88f, h * 0.63f, w, h * 0.55f)
                lineTo(w, h)
                close()
            }
            drawPath(backHill, color = Color(0xFF282840))

            // Subtle distant pine silhouettes on left-center horizon
            drawPineSilhouette(w * 0.60f, h * 0.56f, 0.72f * dpScale, Color(0xFF1E2236))
            drawPineSilhouette(w * 0.94f, h * 0.56f, 0.85f * dpScale, Color(0xFF1B1E30))

            val frontHill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.63f)
                quadraticTo(w * 0.38f, h * 0.56f, w * 0.76f, h * 0.61f)
                quadraticTo(w * 0.90f, h * 0.63f, w, h * 0.58f)
                lineTo(w, h)
                close()
            }
            drawPath(
                frontHill,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF23303A), Color(0xFF171E28)),
                    startY = h * 0.56f,
                    endY = h
                )
            )

            // 5. Cozy curled-up sleeping fox right above quick-amount chips
            drawSleepingFox(
                x = w * 0.77f,
                groundY = h * 0.605f,
                scale = (h / 185f).coerceAtMost(w / 360f),
                foxCycle = foxCycle,
                sleepProgress = floatProgress
            )

            // 6. Floating golden fireflies
            fireflies.forEach { (fx, fy, phase, r) ->
                val glow = (sin(windPhase * 1.3f + phase) + 1f) * 0.5f
                val driftX = sin(windPhase * 0.7f + phase) * 8f * dpScale
                val driftY = cos(windPhase * 0.9f + phase) * 6f * dpScale
                val pos = Offset(fx * w + driftX, fy * h + driftY)
                drawCircle(
                    color = Color(0xFFFFD86B).copy(alpha = 0.14f + glow * 0.25f),
                    radius = r * 2.4f * dpScale,
                    center = pos
                )
                drawCircle(
                    color = Color(0xFFFFF0AE).copy(alpha = 0.35f + glow * 0.60f),
                    radius = r * 0.9f * dpScale,
                    center = pos
                )
            }
        } else {
            // FAJAR: Rich emerald forest dusk rising to warm golden sunrise
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1B302F),
                        Color(0xFF2E4D40),
                        Color(0xFF8C5D38)
                    )
                )
            )

            // Rising golden sun peeking over the horizon
            val sunCenter = Offset(w * 0.74f, h * 0.55f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFE59E).copy(alpha = 0.72f),
                        Color(0xFFF5A756).copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = sunCenter,
                    radius = h * 0.56f * sunPulse
                ),
                radius = h * 0.56f * sunPulse,
                center = sunCenter
            )
            drawCircle(
                color = Color(0xFFFFF3C8).copy(alpha = 0.90f),
                radius = h * 0.12f,
                center = sunCenter
            )

            // Soft warm dawn clouds drifting gently
            drawCloud(
                x = ((floatProgress * 0.5f + 0.35f) % 1.3f - 0.15f) * w,
                y = h * 0.19f,
                scale = w * 0.00095f,
                alpha = 0.26f
            )
            drawCloud(
                x = ((floatProgress * 0.35f + 0.78f) % 1.3f - 0.15f) * w,
                y = h * 0.30f,
                scale = w * 0.00075f,
                alpha = 0.20f
            )

            // Rolling morning hills
            val backHill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.58f)
                quadraticTo(w * 0.36f, h * 0.51f, w * 0.72f, h * 0.58f)
                quadraticTo(w * 0.88f, h * 0.61f, w, h * 0.54f)
                lineTo(w, h)
                close()
            }
            drawPath(backHill, color = Color(0xFF335241))

            val frontHill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.62f)
                quadraticTo(w * 0.40f, h * 0.55f, w * 0.78f, h * 0.60f)
                quadraticTo(w * 0.91f, h * 0.62f, w, h * 0.57f)
                lineTo(w, h)
                close()
            }
            drawPath(
                frontHill,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF284434), Color(0xFF192D23)),
                    startY = h * 0.55f,
                    endY = h
                )
            )

            // Small swaying pine beside happy awake fox
            val sceneScale = (h / 265f).coerceAtMost(w / 460f)
            drawPineSilhouette(w * 0.92f, h * 0.59f, 1.05f * dpScale, Color(0xFF1F3B2E))
            withTransform(
                transformBlock = {
                    scale(scaleX = -1f, scaleY = 1f, pivot = Offset(w * 0.81f, h * 0.60f))
                }
            ) {
                drawAnimatedFox(
                    x = w * 0.81f,
                    groundY = h * 0.60f,
                    scale = sceneScale,
                    foxCycle = foxCycle
                )
            }

            // Rising golden morning sparkles
            fireflies.forEach { (sx, _, phase, r) ->
                val t = (floatProgress + phase / (2f * PI.toFloat())) % 1f
                val mx = sx * w + sin(t * 2f * PI.toFloat() + phase) * 8f * dpScale
                val my = h * 0.60f - t * (h * 0.52f)
                val alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.75f
                drawCircle(
                    color = Color(0xFFFFEBA8).copy(alpha = alpha),
                    radius = r * 0.9f * dpScale,
                    center = Offset(mx, my)
                )
            }
        }
    }
}

private fun DrawScope.drawPineSilhouette(x: Float, groundY: Float, scale: Float, color: Color) {
    val trunk = Path().apply {
        moveTo(x - 2.5f * scale, groundY + 4f * scale)
        lineTo(x + 2.5f * scale, groundY + 4f * scale)
        lineTo(x + 2f * scale, groundY - 12f * scale)
        lineTo(x - 2f * scale, groundY - 12f * scale)
        close()
    }
    drawPath(trunk, color = color)
    val layer1 = Path().apply {
        moveTo(x, groundY - 38f * scale)
        lineTo(x - 14f * scale, groundY - 10f * scale)
        lineTo(x + 14f * scale, groundY - 10f * scale)
        close()
    }
    val layer2 = Path().apply {
        moveTo(x, groundY - 52f * scale)
        lineTo(x - 11f * scale, groundY - 24f * scale)
        lineTo(x + 11f * scale, groundY - 24f * scale)
        close()
    }
    drawPath(layer1, color = color)
    drawPath(layer2, color = color)
}

private fun DrawScope.drawSleepingFox(
    x: Float,
    groundY: Float,
    scale: Float,
    foxCycle: Float,
    sleepProgress: Float
) {
    val foxOrange = Color(0xFFE8702A)
    val foxShade = Color(0xFFC6551B)
    val foxCream = Color(0xFFFFF6EA)
    val foxDark = Color(0xFF3E251B)
    val innerEar = Color(0xFFFFDFC2)

    val breathLift = (sin(foxCycle) * 0.5f + 0.5f) * 2.2f * scale
    val earTwitchDeg = sin(foxCycle * 2f).coerceAtLeast(0f).let { if (it > 0.85f) (it - 0.85f) * 42f else 0f }

    // Soft ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(x - 36f * scale, groundY - 4f * scale),
        size = Size(72f * scale, 10f * scale)
    )

    // Curled sleeping body
    drawOval(
        color = foxOrange,
        topLeft = Offset(x - 28f * scale, groundY - 24f * scale - breathLift),
        size = Size(52f * scale, 26f * scale + breathLift * 0.6f)
    )
    // Warm shaded back arch
    drawOval(
        color = foxShade.copy(alpha = 0.45f),
        topLeft = Offset(x - 24f * scale, groundY - 23f * scale - breathLift),
        size = Size(32f * scale, 14f * scale)
    )

    // Fluffy curled tail wrapped gently across the front
    val tailWagY = sin(foxCycle) * 1.4f * scale
    val tailPath = Path().apply {
        moveTo(x - 22f * scale, groundY - 12f * scale)
        cubicTo(
            x - 32f * scale, groundY - 2f * scale + tailWagY,
            x - 8f * scale, groundY + 4f * scale + tailWagY,
            x + 12f * scale, groundY - 2f * scale + tailWagY
        )
        quadraticTo(
            x - 2f * scale, groundY - 12f * scale + tailWagY * 0.5f,
            x - 22f * scale, groundY - 12f * scale
        )
        close()
    }
    drawPath(tailPath, color = foxOrange)

    // Fluffy white tail tip resting near chin
    val tipPath = Path().apply {
        moveTo(x + 2f * scale, groundY - 6f * scale + tailWagY)
        quadraticTo(x + 14f * scale, groundY - 5f * scale + tailWagY, x + 16f * scale, groundY - 1f * scale + tailWagY)
        quadraticTo(x + 8f * scale, groundY + 3f * scale + tailWagY, x + 0f * scale, groundY + 0f * scale + tailWagY)
        close()
    }
    drawPath(tipPath, color = foxCream)

    // Sleeping head tucked toward tail
    val hx = x + 14f * scale
    val hy = groundY - 15f * scale - breathLift * 0.5f

    // Back ear with soft occasional twitch
    val earPivot = Offset(hx + 4f * scale, hy - 5f * scale)
    rotate(degrees = earTwitchDeg, pivot = earPivot) {
        val backEar = Path().apply {
            moveTo(hx - 1f * scale, hy - 5f * scale)
            lineTo(hx + 7f * scale, hy - 19f * scale)
            lineTo(hx + 10f * scale, hy - 3f * scale)
            close()
        }
        drawPath(backEar, color = foxShade)
        val backTip = Path().apply {
            moveTo(hx + 4.5f * scale, hy - 14f * scale)
            lineTo(hx + 7f * scale, hy - 19f * scale)
            lineTo(hx + 8.3f * scale, hy - 13f * scale)
            close()
        }
        drawPath(backTip, color = foxDark)
    }

    // Front ear
    val frontEar = Path().apply {
        moveTo(hx - 9f * scale, hy - 3f * scale)
        lineTo(hx - 7f * scale, hy - 20f * scale)
        lineTo(hx + 2f * scale, hy - 7f * scale)
        close()
    }
    drawPath(frontEar, color = foxOrange)
    val frontInner = Path().apply {
        moveTo(hx - 6.8f * scale, hy - 5.5f * scale)
        lineTo(hx - 6.0f * scale, hy - 15.5f * scale)
        lineTo(hx - 0.5f * scale, hy - 7.5f * scale)
        close()
    }
    drawPath(frontInner, color = innerEar)
    val frontTip = Path().apply {
        moveTo(hx - 7.6f * scale, hy - 14.5f * scale)
        lineTo(hx - 7f * scale, hy - 20f * scale)
        lineTo(hx - 4f * scale, hy - 15.2f * scale)
        close()
    }
    drawPath(frontTip, color = foxDark)

    // Head oval + snout pointing gently down-left over tail
    drawOval(
        color = foxOrange,
        topLeft = Offset(hx - 13f * scale, hy - 8f * scale),
        size = Size(24f * scale, 16f * scale)
    )
    val cheek = Path().apply {
        moveTo(hx - 12f * scale, hy + 2f * scale)
        quadraticTo(hx - 2f * scale, hy + 10f * scale, x + 23f * scale, hy + 5f * scale)
        quadraticTo(hx + 12f * scale, hy - 1f * scale, hx - 12f * scale, hy + 2f * scale)
        close()
    }
    drawPath(cheek, color = foxCream)

    // Button nose
    drawOval(
        color = Color(0xFF2B1810),
        topLeft = Offset(x + 21f * scale, hy + 2.5f * scale),
        size = Size(4.2f * scale, 3.2f * scale)
    )

    // Peaceful closed sleeping eye arc
    val eyeArc = Path().apply {
        moveTo(hx + 1f * scale, hy - 0.5f * scale)
        quadraticTo(hx + 4f * scale, hy + 2.4f * scale, hx + 7f * scale, hy - 0.5f * scale)
    }
    drawPath(
        eyeArc,
        color = Color(0xFF2B1810),
        style = Stroke(width = 1.6f * scale, cap = StrokeCap.Round)
    )

    // Floating cozy "z" "Z" rising above sleeping fox
    listOf(0f, 0.5f).forEach { phaseOffset ->
        val t = (sleepProgress + phaseOffset) % 1f
        val alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.85f
        val zSize = (4.5f + t * 3.5f) * scale
        val zx = hx + 9f * scale + t * 14f * scale + sin(t * 2f * PI.toFloat()) * 2.5f * scale
        val zy = hy - 18f * scale - t * 22f * scale
        val zPath = Path().apply {
            moveTo(zx - zSize * 0.5f, zy - zSize * 0.5f)
            lineTo(zx + zSize * 0.5f, zy - zSize * 0.5f)
            lineTo(zx - zSize * 0.5f, zy + zSize * 0.5f)
            lineTo(zx + zSize * 0.5f, zy + zSize * 0.5f)
        }
        drawPath(
            zPath,
            color = Color(0xFFFFF0C2).copy(alpha = alpha),
            style = Stroke(width = 1.4f * scale, cap = StrokeCap.Round)
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 800)
@Composable
private fun RubahBackgroundPreview() {
    RubahAnimatedBackground(showTreeAndFox = true)
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun RubahHeroBannerPreview() {
    Box(Modifier.padding(16.dp)) {
        RubahHeroBanner()
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun RubahSaldoCardPreview() {
    Box(
        Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .height(226.dp)
            .clip(RoundedCornerShape(28.dp))
    ) {
        RubahSaldoCardBackground()
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun RubahNominalMalamPreview() {
    Box(
        Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(26.dp))
    ) {
        RubahNominalCardBackground(style = RubahNominalStyle.MALAM)
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun RubahNominalFajarPreview() {
    Box(
        Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(26.dp))
    ) {
        RubahNominalCardBackground(style = RubahNominalStyle.FAJAR)
    }
}
