package com.kasku.app.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Lightweight event holder that lets a root passive pointer observer forward tap coordinates
 * to [KoiAnimatedBackground] without consuming events or disturbing any UI control.
 */
@Stable
class KoiPondTouchController {
    private val pendingTaps = ArrayDeque<Offset>(12)

    fun notifyTap(position: Offset) {
        if (pendingTaps.size >= 12) {
            pendingTaps.removeFirst()
        }
        pendingTaps.addLast(position)
    }

    internal fun drain(onEach: (Offset) -> Unit) {
        while (pendingTaps.isNotEmpty()) {
            onEach(pendingTaps.removeFirst())
        }
    }
}

@Composable
fun rememberKoiPondTouchController(): KoiPondTouchController =
    remember { KoiPondTouchController() }

// ─────────────────────────────────────────────────────────────────────────────
// Pond AGSL Shader (API 33+) — organic deep-emerald water & shimmering caustics
// No straight stripes, no repeating grids, zero-allocation GPU rendering.
// ─────────────────────────────────────────────────────────────────────────────

private const val KOI_POND_SHADER_SRC = """
uniform float2 uSize;
uniform float uTime;

half4 main(float2 fragCoord) {
    float2 safeSize = max(uSize, float2(1.0, 1.0));
    float2 uv = fragCoord / safeSize;
    float aspect = safeSize.x / safeSize.y;
    float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);

    // Natural drifting sunlight centers
    float2 sunA = float2(0.14 * sin(uTime * 0.071) + 0.08, -0.25 + 0.06 * cos(uTime * 0.053));
    float2 sunB = float2(-0.18 * cos(uTime * 0.061) - 0.05, 0.16 + 0.07 * sin(uTime * 0.047));

    float radial = length(p * float2(1.12, 0.92));
    float upperLight = smoothstep(0.95, 0.0, length(p - sunA));
    float midGlow = smoothstep(0.88, 0.0, length(p - sunB));

    float3 deepAbyss   = float3(0.008, 0.055, 0.043); // #020E0B
    float3 forestGreen = float3(0.016, 0.125, 0.094); // #042018
    float3 darkTeal    = float3(0.028, 0.205, 0.168); // #07342B
    float3 emerald     = float3(0.052, 0.310, 0.248); // #0D4F3F

    float3 col = mix(darkTeal, forestGreen, smoothstep(0.14, 0.94, radial));
    col = mix(col, emerald, upperLight * 0.56 + midGlow * 0.24);
    col = mix(col, deepAbyss, smoothstep(0.42, 1.15, radial) * 0.86);

    // Gentle domain-warped water surface coordinates
    float t = uTime * 0.24;
    float2 q = p * 3.05;
    q.x += 0.42 * sin(q.y * 1.27 + t * 0.91) + 0.21 * cos(q.x * 0.83 - t * 0.67);
    q.y += 0.42 * cos(q.x * 1.19 - t * 0.79) + 0.21 * sin(q.y * 0.94 + t * 0.73);

    float2 r = p * 5.05;
    r.x += 0.34 * sin(r.y * 1.43 - t * 1.13 + q.y * 0.55);
    r.y += 0.34 * cos(r.x * 1.31 + t * 1.01 - q.x * 0.55);

    // Intersecting soft caustic web (non-linear peaks mimic refracted water light nets)
    float w1 = abs(sin(q.x * 1.52 + sin(q.y * 1.31 + t * 0.71)) * cos(q.y * 1.41 + cos(q.x * 1.23 - t * 0.59)));
    float w2 = abs(sin(r.x * 1.21 - cos(r.y * 1.17 - t * 0.83)) * cos(r.y * 1.33 + sin(r.x * 1.07 + t * 0.53)));
    float c1 = pow(max(clamp(1.0 - w1, 0.0, 1.0), 0.0001), 4.0);
    float c2 = pow(max(clamp(1.0 - w2, 0.0, 1.0), 0.0001), 4.8);

    float causticMask = smoothstep(1.06, 0.08, radial) * (0.42 + 0.58 * upperLight);
    float shimmer = 0.76 + 0.24 * sin(uTime * 0.37 + p.x * 2.3 - p.y * 1.9);

    float3 aquaCaustic = float3(0.28, 0.86, 0.75);
    float3 warmMint    = float3(0.45, 0.92, 0.78);
    col += aquaCaustic * c1 * 0.115 * causticMask * shimmer;
    col += warmMint * c2 * 0.070 * causticMask;

    // Fine velvety water texture / soft surface glint
    float sheen = smoothstep(
        0.52,
        1.0,
        sin(q.x * 0.88 - r.y * 0.37 + t * 0.43) * cos(q.y * 0.74 + r.x * 0.29 - t * 0.31)
    );
    col += float3(0.15, 0.56, 0.48) * sheen * 0.052 * (0.35 + 0.65 * upperLight);

    // Subtle deep-water edge framing for crisp text contrast
    float vEdge = smoothstep(0.36, 1.05, abs(uv.y - 0.5) * 1.92);
    col *= (1.0 - vEdge * 0.18);

    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

private const val KOI_CARD_SHADER_SRC = """
uniform float2 uSize;
uniform float uTime;

half4 main(float2 fragCoord) {
    float2 safeSize = max(uSize, float2(1.0, 1.0));
    float2 uv = fragCoord / safeSize;
    float aspect = safeSize.x / safeSize.y;
    float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);

    float3 deep  = float3(0.016, 0.125, 0.098); // #042019
    float3 mid   = float3(0.031, 0.208, 0.165); // #08352A
    float3 light = float3(0.055, 0.306, 0.243); // #0E4E3E

    float grad = clamp(uv.x * 0.55 + (1.0 - uv.y) * 0.45, 0.0, 1.0);
    float3 col = mix(deep, mid, grad);
    float glow = smoothstep(1.15, 0.0, length(p - float2(0.35 * sin(uTime * 0.19), -0.18 + 0.1 * cos(uTime * 0.15))));
    col = mix(col, light, glow * 0.52);

    float t = uTime * 0.30;
    float2 q = p * 2.9;
    q.x += 0.35 * sin(q.y * 1.4 + t * 0.8);
    q.y += 0.35 * cos(q.x * 1.2 - t * 0.7);
    float w = abs(sin(q.x * 1.6 + sin(q.y * 1.2 + t * 0.6)) * cos(q.y * 1.4 + cos(q.x * 1.1 - t * 0.5)));
    float c = pow(max(clamp(1.0 - w, 0.0, 1.0), 0.0001), 4.0);
    col += float3(0.32, 0.88, 0.76) * c * 0.085 * (0.4 + 0.6 * glow);

    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class PondShaderHolder(source: String) {
    val shader = RuntimeShader(source)
    val brush = ShaderBrush(shader)
}

@Composable
private fun rememberPondShaderHolder(source: String): Any? = remember(source) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { PondShaderHolder(source) }.getOrNull()
    } else {
        null
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Data Models & Living Koi Simulation
// ─────────────────────────────────────────────────────────────────────────────

private enum class KoiVariety {
    KOHAKU_ORANGE,  // Putih – Oranye
    TANCHO_RED,     // Putih – Merah
    SHIRO_UTSURI,   // Putih – Hitam elegan
    SANKE_CLASSIC,  // Putih – Merah – Hitam
    KOHAKU_DEEP,    // Putih – Oranye hangat (lapisan dalam)
    BEKKO_BLACK     // Putih – Hitam tinta (lapisan tengah-dalam)
}

@Immutable
private data class KoiConfig(
    val variety: KoiVariety,
    val startXFrac: Float,
    val startYFrac: Float,
    val homeXFrac: Float,
    val homeYFrac: Float,
    val homeRadiusXFrac: Float,
    val homeRadiusYFrac: Float,
    val startHeading: Float,
    val lengthDp: Float,
    val widthRatio: Float,
    val depth: Float,            // 0.55 (deep) .. 1.0 (near surface)
    val baseSpeedDp: Float,
    val swimFreqMul: Float,
    val phaseOffset: Float,
    val seed: Int
)

private class KoiAgent(val config: KoiConfig) {
    companion object {
        const val SPINE_COUNT = 12
    }

    var x = 0f
    var y = 0f
    var heading = config.startHeading
    var targetHeading = config.startHeading
    var angularVel = 0f
    var speed = 0f
    var targetSpeed = 0f
    var cruiseMultiplier = 1f
    var swimPhase = config.phaseOffset
    var finPhase = config.phaseOffset * 1.37f
    var glideTimer = (config.seed * 0.73f) % 4f
    var wanderTimer = (config.seed * 1.13f) % 5f
    var wanderX = 0f
    var wanderY = 0f
    var startleTimer = 0f
    var fleeTimer = 0f
    var initialized = false

    val spineX = FloatArray(SPINE_COUNT)
    val spineY = FloatArray(SPINE_COUNT)
    val segLenFactor = 1f / (SPINE_COUNT - 1)

    // Precomputed per-draw contour arrays to avoid per-frame allocations
    val bodyCx = FloatArray(SPINE_COUNT)
    val bodyCy = FloatArray(SPINE_COUNT)
    val tanX = FloatArray(SPINE_COUNT)
    val tanY = FloatArray(SPINE_COUNT)
    val leftX = FloatArray(SPINE_COUNT)
    val leftY = FloatArray(SPINE_COUNT)
    val rightX = FloatArray(SPINE_COUNT)
    val rightY = FloatArray(SPINE_COUNT)

    fun reset(width: Float, height: Float, density: Float) {
        x = width * config.startXFrac
        y = height * config.startYFrac
        heading = config.startHeading
        targetHeading = heading
        speed = config.baseSpeedDp * density
        targetSpeed = speed
        val bodyLen = config.lengthDp * density
        val segLen = bodyLen * segLenFactor
        for (i in 0 until SPINE_COUNT) {
            spineX[i] = x - cos(heading) * segLen * i
            spineY[i] = y - sin(heading) * segLen * i
        }
        wanderX = width * (0.18f + ((config.seed * 0.37f) % 0.64f))
        wanderY = height * (0.14f + ((config.seed * 0.53f) % 0.72f))
        initialized = true
    }

    fun bodyLengthPx(density: Float): Float = config.lengthDp * density
    fun halfWidthPx(density: Float): Float = config.lengthDp * density * config.widthRatio * 0.5f

    fun distanceToPoint(px: Float, py: Float): Float {
        var best = Float.MAX_VALUE
        for (i in 0 until SPINE_COUNT step 2) {
            val d = hypot(px - spineX[i], py - spineY[i])
            if (d < best) best = d
        }
        return best
    }
}

private class PondRipple {
    var active = false
    var x = 0f
    var y = 0f
    var age = 0f
    var duration = 2.6f
    var maxRadius = 150f
    var isAmbient = false
    var isFishTap = false
}

private class PondBubble {
    var active = false
    var x = 0f
    var y = 0f
    var baseX = 0f
    var radius = 3f
    var age = 0f
    var duration = 2f
    var riseSpeed = 24f
    var wobbleAmp = 6f
    var wobbleFreq = 2f
    var phase = 0f
    var isTouch = false
}

@Immutable
private data class UnderwaterStone(
    val xFrac: Float,
    val yFrac: Float,
    val rxFrac: Float,
    val ryFrac: Float,
    val rotationDeg: Float,
    val color: Color,
    val alpha: Float
)

@Immutable
private data class WaterMote(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val driftAmpX: Float,
    val driftAmpY: Float,
    val freqX: Float,
    val freqY: Float,
    val phase: Float,
    val alpha: Float,
    val isWarm: Boolean
)

@Immutable
private data class LilyPadSpec(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val rotationDeg: Float,
    val notchAngleDeg: Float,
    val hasFlower: Boolean,
    val flowerIsBlush: Boolean,
    val swayPhase: Float
)

@Immutable
private data class FloatingPetalSpec(
    val xFrac: Float,
    val yFrac: Float,
    val sizeDp: Float,
    val rotationDeg: Float,
    val driftPhase: Float,
    val isBlush: Boolean
)

private class KoiRenderScratch {
    val bodyPath = Path()
    val shadowPath = Path()
    val finPath = Path()
    val dorsalPath = Path()
    val lilyPath = Path()
}

private class KoiPondEngine {
    val rng = Random(20261231)

    val koiList = listOf(
        // Distributed across calm home territories so koi stay gracefully spread across the pond
        KoiAgent(
            KoiConfig(
                variety = KoiVariety.KOHAKU_ORANGE,
                startXFrac = 0.62f,
                startYFrac = 0.11f,
                homeXFrac = 0.56f,
                homeYFrac = 0.12f,
                homeRadiusXFrac = 0.34f,
                homeRadiusYFrac = 0.11f,
                startHeading = 0.18f,
                lengthDp = 96f,
                widthRatio = 0.30f,
                depth = 0.96f,
                baseSpeedDp = 33f,
                swimFreqMul = 1.0f,
                phaseOffset = 0.0f,
                seed = 1
            )
        ),
        KoiAgent(
            KoiConfig(
                variety = KoiVariety.TANCHO_RED,
                startXFrac = 0.80f,
                startYFrac = 0.42f,
                homeXFrac = 0.72f,
                homeYFrac = 0.41f,
                homeRadiusXFrac = 0.28f,
                homeRadiusYFrac = 0.15f,
                startHeading = 2.68f,
                lengthDp = 90f,
                widthRatio = 0.31f,
                depth = 0.90f,
                baseSpeedDp = 30f,
                swimFreqMul = 0.94f,
                phaseOffset = 1.7f,
                seed = 2
            )
        ),
        KoiAgent(
            KoiConfig(
                variety = KoiVariety.SHIRO_UTSURI,
                startXFrac = 0.22f,
                startYFrac = 0.60f,
                homeXFrac = 0.26f,
                homeYFrac = 0.60f,
                homeRadiusXFrac = 0.28f,
                homeRadiusYFrac = 0.16f,
                startHeading = -0.35f,
                lengthDp = 88f,
                widthRatio = 0.29f,
                depth = 0.84f,
                baseSpeedDp = 29f,
                swimFreqMul = 1.05f,
                phaseOffset = 3.1f,
                seed = 3
            )
        ),
        KoiAgent(
            KoiConfig(
                variety = KoiVariety.SANKE_CLASSIC,
                startXFrac = 0.74f,
                startYFrac = 0.81f,
                homeXFrac = 0.68f,
                homeYFrac = 0.80f,
                homeRadiusXFrac = 0.30f,
                homeRadiusYFrac = 0.14f,
                startHeading = -2.35f,
                lengthDp = 84f,
                widthRatio = 0.30f,
                depth = 0.78f,
                baseSpeedDp = 31f,
                swimFreqMul = 1.08f,
                phaseOffset = 4.6f,
                seed = 4
            )
        ),
        KoiAgent(
            KoiConfig(
                variety = KoiVariety.BEKKO_BLACK,
                startXFrac = 0.20f,
                startYFrac = 0.35f,
                homeXFrac = 0.26f,
                homeYFrac = 0.36f,
                homeRadiusXFrac = 0.26f,
                homeRadiusYFrac = 0.15f,
                startHeading = 1.05f,
                lengthDp = 76f,
                widthRatio = 0.28f,
                depth = 0.66f,
                baseSpeedDp = 24f,
                swimFreqMul = 0.88f,
                phaseOffset = 2.4f,
                seed = 5
            )
        ),
        KoiAgent(
            KoiConfig(
                variety = KoiVariety.KOHAKU_DEEP,
                startXFrac = 0.32f,
                startYFrac = 0.84f,
                homeXFrac = 0.32f,
                homeYFrac = 0.82f,
                homeRadiusXFrac = 0.28f,
                homeRadiusYFrac = 0.14f,
                startHeading = -0.58f,
                lengthDp = 74f,
                widthRatio = 0.28f,
                depth = 0.62f,
                baseSpeedDp = 23f,
                swimFreqMul = 0.84f,
                phaseOffset = 5.2f,
                seed = 6
            )
        )
    ).sortedBy { it.config.depth } // Draw deeper fish first

    // Fixed object pools for ripples & bubbles (zero GC churn on rapid taps)
    val ripples = Array(16) { PondRipple() }
    val bubbles = Array(48) { PondBubble() }
    private var rippleCursor = 0
    private var bubbleCursor = 0

    var simTime = 0f
    var width = 0f
    var height = 0f
    var density = 1f

    private var ambientRippleTimer = 1.8f
    private var ambientBubbleTimer = 0.55f

    // Organic deep-basin stones/shadows (subtle, blurred feel via radial gradient)
    val stones = listOf(
        UnderwaterStone(0.10f, 0.16f, 0.20f, 0.11f, -18f, Color(0xFF010D0A), 0.42f),
        UnderwaterStone(0.88f, 0.20f, 0.18f, 0.10f, 24f, Color(0xFF021611), 0.38f),
        UnderwaterStone(0.06f, 0.54f, 0.17f, 0.12f, 12f, Color(0xFF02140F), 0.36f),
        UnderwaterStone(0.92f, 0.62f, 0.22f, 0.13f, -22f, Color(0xFF010E0B), 0.40f),
        UnderwaterStone(0.22f, 0.88f, 0.24f, 0.12f, 16f, Color(0xFF010D0A), 0.44f),
        UnderwaterStone(0.76f, 0.90f, 0.20f, 0.11f, -12f, Color(0xFF021510), 0.40f),
        UnderwaterStone(0.50f, 0.72f, 0.16f, 0.08f, 8f, Color(0xFF062720), 0.24f),
        UnderwaterStone(0.46f, 0.32f, 0.14f, 0.07f, -14f, Color(0xFF072B23), 0.20f)
    )

    // Suspended organic water particles
    val motes = List(30) { idx ->
        val r = Random(7100 + idx * 97)
        WaterMote(
            xFrac = r.nextFloat(),
            yFrac = r.nextFloat(),
            radiusDp = 0.9f + r.nextFloat() * 1.9f,
            driftAmpX = 10f + r.nextFloat() * 18f,
            driftAmpY = 12f + r.nextFloat() * 24f,
            freqX = 0.16f + r.nextFloat() * 0.24f,
            freqY = 0.12f + r.nextFloat() * 0.22f,
            phase = r.nextFloat() * (2f * PI).toFloat(),
            alpha = 0.09f + r.nextFloat() * 0.19f,
            isWarm = idx % 5 == 0
        )
    }

    // Tasteful lily pads framing the extreme edges without obscuring greeting text or cards
    val lilyPads = listOf(
        LilyPadSpec(0.01f, 0.025f, 30f, 18f, 35f, hasFlower = false, flowerIsBlush = false, swayPhase = 0.4f),
        LilyPadSpec(0.95f, 0.095f, 29f, -38f, 195f, hasFlower = true, flowerIsBlush = true, swayPhase = 1.9f),
        LilyPadSpec(0.98f, 0.50f, 26f, 12f, 160f, hasFlower = true, flowerIsBlush = false, swayPhase = 3.2f),
        LilyPadSpec(0.00f, 0.46f, 27f, -20f, 10f, hasFlower = false, flowerIsBlush = false, swayPhase = 4.6f),
        LilyPadSpec(0.92f, 0.91f, 36f, 64f, 220f, hasFlower = true, flowerIsBlush = true, swayPhase = 2.5f),
        LilyPadSpec(0.07f, 0.93f, 30f, 118f, 40f, hasFlower = false, flowerIsBlush = false, swayPhase = 5.1f)
    )

    val petals = listOf(
        FloatingPetalSpec(0.56f, 0.06f, 5.2f, 24f, 0.2f, isBlush = true),
        FloatingPetalSpec(0.84f, 0.22f, 5.0f, -42f, 1.5f, isBlush = false),
        FloatingPetalSpec(0.11f, 0.72f, 5.5f, 68f, 2.8f, isBlush = false),
        FloatingPetalSpec(0.82f, 0.76f, 6.0f, -15f, 4.1f, isBlush = true),
        FloatingPetalSpec(0.68f, 0.11f, 4.6f, 110f, 5.3f, isBlush = true),
        FloatingPetalSpec(0.36f, 0.89f, 5.0f, -72f, 3.6f, isBlush = false)
    )

    fun ensureSize(w: Float, h: Float, d: Float) {
        if (w <= 0f || h <= 0f) return
        val sizeChanged = kotlin.math.abs(w - width) > 2f || kotlin.math.abs(h - height) > 2f
        width = w
        height = h
        density = d
        for (koi in koiList) {
            if (!koi.initialized || sizeChanged) {
                koi.reset(w, h, d)
            }
        }
    }

    fun spawnRipple(
        x: Float,
        y: Float,
        maxRadiusDp: Float = 112f,
        duration: Float = 2.6f,
        isAmbient: Boolean = false,
        isFishTap: Boolean = false
    ) {
        val r = ripples[rippleCursor]
        rippleCursor = (rippleCursor + 1) % ripples.size
        r.active = true
        r.x = x
        r.y = y
        r.age = 0f
        r.duration = duration
        r.maxRadius = maxRadiusDp * density
        r.isAmbient = isAmbient
        r.isFishTap = isFishTap
    }

    fun spawnBubble(
        x: Float,
        y: Float,
        isTouch: Boolean
    ) {
        val b = bubbles[bubbleCursor]
        bubbleCursor = (bubbleCursor + 1) % bubbles.size
        b.active = true
        b.x = x
        b.baseX = x
        b.y = y
        b.age = 0f
        b.isTouch = isTouch
        if (isTouch) {
            b.radius = (1.3f + rng.nextFloat() * 2.2f) * density
            b.duration = 0.85f + rng.nextFloat() * 1.10f
            b.riseSpeed = (28f + rng.nextFloat() * 44f) * density
            b.wobbleAmp = (4f + rng.nextFloat() * 7f) * density
            b.wobbleFreq = 3.5f + rng.nextFloat() * 3.0f
        } else {
            b.radius = (1.0f + rng.nextFloat() * 1.7f) * density
            b.duration = 2.6f + rng.nextFloat() * 3.2f
            b.riseSpeed = (16f + rng.nextFloat() * 22f) * density
            b.wobbleAmp = (5f + rng.nextFloat() * 10f) * density
            b.wobbleFreq = 1.3f + rng.nextFloat() * 1.4f
        }
        b.phase = rng.nextFloat() * (2f * PI).toFloat()
    }

    fun handleTap(pos: Offset) {
        if (width <= 0f || height <= 0f) return

        // Check if user tapped directly on any koi (check shallowest first)
        var tappedKoi: KoiAgent? = null
        for (i in koiList.indices.reversed()) {
            val koi = koiList[i]
            val hitRadius = koi.halfWidthPx(density) * 2.1f + 16f * density
            if (koi.distanceToPoint(pos.x, pos.y) <= hitRadius) {
                tappedKoi = koi
                break
            }
        }

        if (tappedKoi != null) {
            // Direct koi tap: crisp small ripple at fish, turn direction gracefully, burst & visual glint
            spawnRipple(
                x = tappedKoi.x,
                y = tappedKoi.y,
                maxRadiusDp = 64f,
                duration = 1.75f,
                isAmbient = false,
                isFishTap = true
            )
            // Soft secondary pond ripple at touch point if offset
            if (hypot(pos.x - tappedKoi.x, pos.y - tappedKoi.y) > 12f * density) {
                spawnRipple(pos.x, pos.y, maxRadiusDp = 82f, duration = 2.0f)
            }
            repeat(6) {
                val angle = rng.nextFloat() * (2f * PI).toFloat()
                val dist = rng.nextFloat() * 18f * density
                spawnBubble(
                    x = tappedKoi.spineX[3] + cos(angle) * dist,
                    y = tappedKoi.spineY[3] + sin(angle) * dist,
                    isTouch = true
                )
            }

            // Pick a graceful escape heading turning away sharply (left or right randomly)
            val turnSign = if (rng.nextBoolean()) 1f else -1f
            val turnAngle = (1.75f + rng.nextFloat() * 0.85f) * turnSign
            tappedKoi.targetHeading = normalizeAngle(tappedKoi.heading + turnAngle)
            tappedKoi.fleeTimer = 2.2f
            tappedKoi.startleTimer = 1.0f
            tappedKoi.targetSpeed = tappedKoi.config.baseSpeedDp * density * 2.45f
            tappedKoi.wanderTimer = 2.6f + rng.nextFloat() * 2.2f
            tappedKoi.wanderX = (tappedKoi.x + cos(tappedKoi.targetHeading) * 260f * density)
                .coerceIn(width * 0.1f, width * 0.9f)
            tappedKoi.wanderY = (tappedKoi.y + sin(tappedKoi.targetHeading) * 260f * density)
                .coerceIn(height * 0.1f, height * 0.9f)
        } else {
            // Water tap: multi-layer expanding ripple + touch bubble cluster
            spawnRipple(pos.x, pos.y, maxRadiusDp = 122f, duration = 2.65f)
            val bubbleCount = 5 + rng.nextInt(3)
            repeat(bubbleCount) {
                val angle = rng.nextFloat() * (2f * PI).toFloat()
                val dist = (4f + rng.nextFloat() * 22f) * density
                spawnBubble(
                    x = pos.x + cos(angle) * dist,
                    y = pos.y + sin(angle) * dist,
                    isTouch = true
                )
            }
        }

        // Gently scatter any nearby koi away from the touch ripple
        val scareRadius = 215f * density
        for (koi in koiList) {
            if (koi === tappedKoi) continue
            val dx = koi.x - pos.x
            val dy = koi.y - pos.y
            val dist = hypot(dx, dy)
            if (dist < scareRadius && dist > 1f) {
                val strength = (1f - dist / scareRadius).coerceIn(0f, 1f)
                val awayAngle = atan2(dy, dx)
                // Add slight natural variation so fish don't flee symmetrically
                val jitter = (rng.nextFloat() - 0.5f) * 0.55f
                koi.targetHeading = normalizeAngle(awayAngle + jitter)
                koi.fleeTimer = max(koi.fleeTimer, 1.1f + strength * 1.3f)
                koi.startleTimer = max(koi.startleTimer, 0.35f + strength * 0.45f)
                val boost = 1.35f + strength * 1.15f
                koi.targetSpeed = max(koi.targetSpeed, koi.config.baseSpeedDp * density * boost)
                koi.wanderTimer = 2.4f + rng.nextFloat() * 1.8f
                koi.wanderX = (koi.x + cos(koi.targetHeading) * 240f * density)
                    .coerceIn(width * 0.12f, width * 0.88f)
                koi.wanderY = (koi.y + sin(koi.targetHeading) * 240f * density)
                    .coerceIn(height * 0.10f, height * 0.90f)
            }
        }
    }

    fun step(dtRaw: Float) {
        if (width <= 0f || height <= 0f) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        simTime += dt

        // Keep shader time bounded smoothly without visible jump
        if (simTime > 10000f) {
            simTime -= 10000f
        }

        // Update ripples
        for (r in ripples) {
            if (!r.active) continue
            r.age += dt
            if (r.age >= r.duration) {
                r.active = false
            }
        }

        // Occasional calm ambient surface ripple
        ambientRippleTimer -= dt
        if (ambientRippleTimer <= 0f) {
            ambientRippleTimer = 3.2f + rng.nextFloat() * 3.8f
            val rx = width * (0.12f + rng.nextFloat() * 0.76f)
            val ry = height * (0.10f + rng.nextFloat() * 0.80f)
            spawnRipple(rx, ry, maxRadiusDp = 62f + rng.nextFloat() * 34f, duration = 3.2f, isAmbient = true)
        }

        // Update bubbles
        for (b in bubbles) {
            if (!b.active) continue
            b.age += dt
            if (b.age >= b.duration) {
                b.active = false
                continue
            }
            b.y -= b.riseSpeed * dt
            val wobble = sin(b.age * b.wobbleFreq + b.phase) * b.wobbleAmp
            b.x = b.baseX + wobble
        }

        // Occasional ambient rising bubbles from pond depth
        ambientBubbleTimer -= dt
        if (ambientBubbleTimer <= 0f) {
            ambientBubbleTimer = 0.65f + rng.nextFloat() * 1.1f
            val bx = width * (0.08f + rng.nextFloat() * 0.84f)
            val by = height * (0.28f + rng.nextFloat() * 0.68f)
            spawnBubble(bx, by, isTouch = false)
        }

        // Update each living koi
        val marginX = 48f * density
        val marginY = 58f * density
        val sepRadius = 118f * density

        for (i in koiList.indices) {
            val koi = koiList[i]

            if (koi.startleTimer > 0f) {
                koi.startleTimer = (koi.startleTimer - dt * 1.35f).coerceAtLeast(0f)
            }
            if (koi.fleeTimer > 0f) {
                koi.fleeTimer = (koi.fleeTimer - dt).coerceAtLeast(0f)
            }

            // Natural cruise / glide speed rhythm when not startled
            koi.glideTimer -= dt
            if (koi.glideTimer <= 0f) {
                koi.glideTimer = 2.1f + rng.nextFloat() * 3.4f
                koi.cruiseMultiplier = 0.68f + rng.nextFloat() * 0.64f // calm glide <-> active cruise
            }

            // Occasional organic wander target choice within fish's gentle home territory
            koi.wanderTimer -= dt
            val distToWander = hypot(koi.wanderX - koi.x, koi.wanderY - koi.y)
            if (koi.wanderTimer <= 0f || distToWander < 58f * density) {
                koi.wanderTimer = 3.2f + rng.nextFloat() * 4.2f
                val cfg = koi.config
                val tx = cfg.homeXFrac + (rng.nextFloat() * 2f - 1f) * cfg.homeRadiusXFrac
                val ty = cfg.homeYFrac + (rng.nextFloat() * 2f - 1f) * cfg.homeRadiusYFrac
                koi.wanderX = (width * tx).coerceIn(width * 0.08f, width * 0.92f)
                koi.wanderY = (height * ty).coerceIn(height * 0.06f, height * 0.92f)
            }

            // Base desired heading toward wander target
            var steerX = 0f
            var steerY = 0f
            if (koi.fleeTimer <= 0.25f) {
                val wx = koi.wanderX - koi.x
                val wy = koi.wanderY - koi.y
                val wLen = max(hypot(wx, wy), 1f)
                steerX += (wx / wLen) * 1.0f
                steerY += (wy / wLen) * 1.0f
            } else {
                steerX += cos(koi.targetHeading) * 1.4f
                steerY += sin(koi.targetHeading) * 1.4f
            }

            // Soft pond boundary steering so fish curve gracefully away from walls
            if (koi.x < marginX) steerX += ((marginX - koi.x) / marginX) * 2.6f
            if (koi.x > width - marginX) steerX -= ((koi.x - (width - marginX)) / marginX) * 2.6f
            if (koi.y < marginY) steerY += ((marginY - koi.y) / marginY) * 2.6f
            if (koi.y > height - marginY) steerY -= ((koi.y - (height - marginY)) / marginY) * 2.6f

            // Stronger graceful separation so koi stay visually spread out and never stack
            for (j in koiList.indices) {
                if (i == j) continue
                val other = koiList[j]
                val dx = koi.x - other.x
                val dy = koi.y - other.y
                val d = hypot(dx, dy)
                if (d < sepRadius && d > 1f) {
                    val pushWeight = if (kotlin.math.abs(koi.config.depth - other.config.depth) <= 0.22f) 1.85f else 1.15f
                    val push = (1f - d / sepRadius) * pushWeight
                    steerX += (dx / d) * push
                    steerY += (dy / d) * push
                }
            }

            // Add subtle slow natural meandering drift
            val meander = sin(simTime * 0.52f + koi.config.phaseOffset * 1.9f) * 0.22f
            val desiredHeading = normalizeAngle(atan2(steerY, steerX) + meander)
            val headingDiff = normalizeAngle(desiredHeading - koi.heading)

            // Turn rate: gentle serene curves when cruising, quicker graceful dart when startled
            val maxTurnRate = if (koi.fleeTimer > 0f) 4.4f else 1.55f
            val turnTarget = (headingDiff * (if (koi.fleeTimer > 0f) 4.8f else 2.0f))
                .coerceIn(-maxTurnRate, maxTurnRate)
            val turnBlend = (dt * (if (koi.fleeTimer > 0f) 6.5f else 3.2f)).coerceIn(0f, 1f)
            koi.angularVel += (turnTarget - koi.angularVel) * turnBlend
            koi.heading = normalizeAngle(koi.heading + koi.angularVel * dt)

            // Speed slows subtly on tight turns and accelerates gracefully on straight glides
            val turnSlowdown = (1f - (kotlin.math.abs(headingDiff) / PI.toFloat()).coerceIn(0f, 0.5f) * 0.45f)
            if (koi.fleeTimer <= 0f) {
                koi.targetSpeed = koi.config.baseSpeedDp * density * koi.cruiseMultiplier * turnSlowdown
            }
            val speedBlend = (dt * (if (koi.fleeTimer > 0f) 4.5f else 1.8f)).coerceIn(0f, 1f)
            koi.speed += (koi.targetSpeed - koi.speed) * speedBlend

            // Advance head position along smooth curved heading
            koi.x += cos(koi.heading) * koi.speed * dt
            koi.y += sin(koi.heading) * koi.speed * dt

            // Hard safety clamp well outside screen edge just in case
            koi.x = koi.x.coerceIn(-20f * density, width + 20f * density)
            koi.y = koi.y.coerceIn(-20f * density, height + 20f * density)

            // Advance swimming wave phase proportional to actual speed (faster wag during burst!)
            val speedRatio = (koi.speed / max(koi.config.baseSpeedDp * density, 1f)).coerceIn(0.45f, 3.0f)
            koi.swimPhase += dt * (4.1f + speedRatio * 3.1f) * koi.config.swimFreqMul
            koi.finPhase += dt * (2.6f + speedRatio * 1.4f)

            // Follow-the-leader articulated spine chain -> smooth natural curved body bending!
            val segLen = koi.bodyLengthPx(density) * koi.segLenFactor
            koi.spineX[0] = koi.x
            koi.spineY[0] = koi.y
            for (s in 1 until KoiAgent.SPINE_COUNT) {
                val dx = koi.spineX[s] - koi.spineX[s - 1]
                val dy = koi.spineY[s] - koi.spineY[s - 1]
                val dist = max(sqrt(dx * dx + dy * dy), 0.0001f)
                val nx = dx / dist
                val ny = dy / dist
                koi.spineX[s] = koi.spineX[s - 1] + nx * segLen
                koi.spineY[s] = koi.spineY[s - 1] + ny * segLen
            }
        }
    }

    private fun normalizeAngle(a: Float): Float {
        var r = a
        val twoPi = (2.0 * PI).toFloat()
        val pi = PI.toFloat()
        while (r > pi) r -= twoPi
        while (r < -pi) r += twoPi
        return r
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Main Composable: Living Japanese Koi Pond Background
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Full-screen Japanese Koi Pond – Living Aquarium animated background.
 * - Deep emerald, dark teal & forest green organic pond with AGSL caustics (API 33+)
 *   and smooth Canvas fallback (API 26–32).
 * - Articulated multi-segment swimming koi with curved spine bending, swaying fins/tail,
 *   natural varying speeds, depth shadows, and authentic Kohaku / Tancho / Shiro Utsuri / Sanke colors.
 * - Multi-layer interactive touch ripples, rising bubbles, koi flee/turn reaction & visual glint.
 * - Lifecycle-aware `withFrameNanos` loop that stops cleanly when app goes to background.
 */
@Composable
fun KoiAnimatedBackground(
    modifier: Modifier = Modifier,
    showCreatures: Boolean = true,
    touchController: KoiPondTouchController? = null
) {
    val engine = remember { KoiPondEngine() }
    val scratch = remember { KoiRenderScratch() }
    val pondShader = rememberPondShaderHolder(KOI_POND_SHADER_SRC)
    val lifecycleOwner = LocalLifecycleOwner.current

    // Read ONLY inside Canvas draw lambda to skip Compose recomposition on every frame!
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lifecycleOwner, engine) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { nowNanos ->
                    if (lastNanos != 0L) {
                        val dt = (nowNanos - lastNanos) / 1_000_000_000f
                        touchController?.drain { offset -> engine.handleTap(offset) }
                        engine.step(dt)
                        frameTick = nowNanos
                    }
                    lastNanos = nowNanos
                }
            }
        }
    }

    val tapModifier = if (touchController == null) {
        Modifier.pointerInput(engine) {
            detectTapGestures { offset -> engine.handleTap(offset) }
        }
    } else {
        Modifier
    }

    Box(modifier = modifier.then(tapModifier)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Establish draw-phase dependency on frameTick
            @Suppress("UNUSED_EXPRESSION")
            frameTick

            val width = size.width
            val height = size.height
            if (width <= 1f || height <= 1f) return@Canvas

            engine.ensureSize(width, height, density)
            val t = engine.simTime

            // 1. Deep emerald / dark teal / forest green organic pond water + caustics
            drawPondWaterBase(width, height, t, pondShader)

            // 2. Subtle deep-water river stone shadows (soft radial falloff, no sharp outlines)
            drawUnderwaterStones(engine, width, height)

            // 3. Soft ambient submerged water particles (motes)
            drawWaterMotes(engine, width, height, t, density)

            // 4. Living articulated koi fish (sorted deep -> shallow with underwater shadows)
            if (showCreatures) {
                for (koi in engine.koiList) {
                    drawLivingKoi(koi, density, t, scratch)
                }
            }

            // 5. Gentle floating lotus petals & edge-framing lily pads with subtle shadows
            drawFloatingPetals(engine, width, height, t, density)
            drawLilyPads(engine, width, height, t, density, scratch)

            // 6. Rising ambient & touch-spawned water bubbles
            drawPondBubbles(engine, density)

            // 7. Interactive & ambient multi-layer concentric ripples
            drawPondRipples(engine, density)

            // 8. Very subtle top/bottom serene water vignette for readability & depth
            drawPondVignette(width, height)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Water Base & Caustics (AGSL Shader + Smooth Canvas Fallback)
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawPondWaterBase(
    width: Float,
    height: Float,
    timeSec: Float,
    shaderHolder: Any?
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shaderHolder is PondShaderHolder) {
        shaderHolder.shader.setFloatUniform("uSize", width, height)
        shaderHolder.shader.setFloatUniform("uTime", timeSec)
        drawRect(brush = shaderHolder.brush, size = size)
        return
    }

    // Fallback for API 26–32 (or devices where AGSL shader is unavailable):
    // Deep emerald, dark teal & forest green multi-layer gradients + organic drifting caustic sheen.
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF062C24),
                Color(0xFF08392F),
                Color(0xFF052720),
                Color(0xFF021612)
            )
        ),
        size = size
    )

    // Drifting sunlit water glow pools (organic, zero stripes)
    val sun1X = width * (0.58f + sin(timeSec * 0.08f) * 0.16f)
    val sun1Y = height * (0.24f + cos(timeSec * 0.06f) * 0.08f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF14725C).copy(alpha = 0.28f),
                Color(0xFF0A4739).copy(alpha = 0.12f),
                Color.Transparent
            ),
            center = Offset(sun1X, sun1Y),
            radius = max(width, height) * 0.56f
        ),
        center = Offset(sun1X, sun1Y),
        radius = max(width, height) * 0.56f
    )

    val sun2X = width * (0.32f + cos(timeSec * 0.07f) * 0.18f)
    val sun2Y = height * (0.64f + sin(timeSec * 0.055f) * 0.10f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF0E6454).copy(alpha = 0.22f),
                Color(0xFF073B30).copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = Offset(sun2X, sun2Y),
            radius = max(width, height) * 0.48f
        ),
        center = Offset(sun2X, sun2Y),
        radius = max(width, height) * 0.48f
    )

    // Soft organic caustic light cells (blurred-feel radial pools drifting slowly)
    for (i in 0 until 7) {
        val phase = i * 1.17f
        val cx = width * (0.14f + (i % 3) * 0.36f + sin(timeSec * (0.11f + i * 0.015f) + phase) * 0.12f)
        val cy = height * (0.12f + (i / 3) * 0.36f + cos(timeSec * (0.09f + i * 0.012f) + phase * 1.3f) * 0.10f)
        val rad = min(width, height) * (0.20f + (i % 3) * 0.06f)
        val pulse = 0.65f + 0.35f * sin(timeSec * 0.42f + phase * 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF5EEAD4).copy(alpha = 0.055f * pulse),
                    Color(0xFF2DD4BF).copy(alpha = 0.022f * pulse),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = rad
            ),
            center = Offset(cx, cy),
            radius = rad
        )
    }

    // Soft wavy surface shimmer ribbons (delicate horizontal-curved caustics, NOT vertical stripes)
    for (i in 0 until 5) {
        val baseY = height * (0.14f + i * 0.18f) + sin(timeSec * 0.21f + i * 1.4f) * 28f
        val cx = width * (0.5f + cos(timeSec * 0.14f + i * 1.9f) * 0.28f)
        val rx = width * (0.28f + (i % 2) * 0.10f)
        val ry = height * 0.045f
        val alpha = 0.032f + 0.018f * sin(timeSec * 0.36f + i)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF99F6E4).copy(alpha = alpha),
                    Color.Transparent
                ),
                center = Offset(cx, baseY),
                radius = rx
            ),
            topLeft = Offset(cx - rx, baseY - ry),
            size = Size(rx * 2f, ry * 2f)
        )
    }
}

private fun DrawScope.drawUnderwaterStones(
    engine: KoiPondEngine,
    width: Float,
    height: Float
) {
    for ((xFrac, yFrac, rxFrac, ryFrac, rotationDeg, color, alpha) in engine.stones) {
        val cx = width * xFrac
        val cy = height * yFrac
        val rx = width * rxFrac
        val ry = height * ryFrac
        rotate(rotationDeg, pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = alpha),
                        color.copy(alpha = alpha * 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = max(rx, ry)
                ),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f)
            )
        }
    }
}

private fun DrawScope.drawWaterMotes(
    engine: KoiPondEngine,
    width: Float,
    height: Float,
    timeSec: Float,
    density: Float
) {
    for (m in engine.motes) {
        val dx = sin(timeSec * m.freqX + m.phase) * m.driftAmpX * density
        val dy = cos(timeSec * m.freqY + m.phase * 1.3f) * m.driftAmpY * density
        val px = ((m.xFrac * width + dx) % width + width) % width
        val py = ((m.yFrac * height + dy) % height + height) % height
        val twinkle = 0.65f + 0.35f * sin(timeSec * 0.9f + m.phase * 2.1f)
        val color = if (m.isWarm) Color(0xFFD9F99D) else Color(0xFF99F6E4)
        drawCircle(
            color = color.copy(alpha = m.alpha * twinkle),
            radius = m.radiusDp * density,
            center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawPondVignette(width: Float, height: Float) {
    // Subtle dark emerald framing along extreme edges so the pond looks deep and serene
    val maxDim = max(width, height)
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFF010D0A).copy(alpha = 0.24f),
                Color(0xFF010907).copy(alpha = 0.48f)
            ),
            center = Offset(width * 0.5f, height * 0.45f),
            radius = maxDim * 0.72f
        ),
        size = size
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Articulated Living Koi Fish Renderer
// ─────────────────────────────────────────────────────────────────────────────

/** Smooth anatomical top-down koi width multiplier along normalized spine [t] (0=snout, 1=tail base). */
private fun koiProfileWidth(t: Float): Float = when {
    t < 0.08f -> sin((t / 0.08f) * (PI.toFloat() * 0.5f)) * 0.58f + 0.08f
    t < 0.24f -> 0.66f + sin(((t - 0.08f) / 0.16f) * (PI.toFloat() * 0.5f)) * 0.34f
    t < 0.62f -> 1.0f - ((t - 0.24f) / 0.38f).pow(1.4f) * 0.42f
    else -> (0.58f - ((t - 0.62f) / 0.38f) * 0.42f).coerceAtLeast(0.14f)
}

private fun DrawScope.drawLivingKoi(
    koi: KoiAgent,
    density: Float,
    timeSec: Float,
    scratch: KoiRenderScratch
) {
    val n = KoiAgent.SPINE_COUNT
    val bodyLen = koi.bodyLengthPx(density)
    val maxHalfW = koi.halfWidthPx(density)
    val depth = koi.config.depth
    val bodyAlpha = (0.72f + depth * 0.28f).coerceIn(0f, 1f)

    val cx = koi.bodyCx
    val cy = koi.bodyCy
    val tx = koi.tanX
    val ty = koi.tanY
    val lx = koi.leftX
    val ly = koi.leftY
    val rx = koi.rightX
    val ry = koi.rightY

    // 1. Apply progressive sinusoidal swimming wave perpendicular to the spine chain
    val speedBoost = (koi.speed / max(koi.config.baseSpeedDp * density, 1f)).coerceIn(0.6f, 2.4f)
    val waveAmp = maxHalfW * (0.28f + speedBoost * 0.16f)

    for (i in 0 until n) {
        val t = i.toFloat() / (n - 1)
        val dx: Float
        val dy: Float
        when (i) {
            0 -> {
                dx = koi.spineX[0] - koi.spineX[1]
                dy = koi.spineY[0] - koi.spineY[1]
            }
            n - 1 -> {
                dx = koi.spineX[n - 2] - koi.spineX[n - 1]
                dy = koi.spineY[n - 2] - koi.spineY[n - 1]
            }
            else -> {
                dx = koi.spineX[i - 1] - koi.spineX[i + 1]
                dy = koi.spineY[i - 1] - koi.spineY[i + 1]
            }
        }
        val d = max(sqrt(dx * dx + dy * dy), 0.0001f)
        val dirX = dx / d
        val dirY = dy / d
        tx[i] = dirX
        ty[i] = dirY

        // Normal vector pointing left of forward direction (-dirY, dirX)
        val nx = -dirY
        val waveEnvelope = 0.05f + t * t * 0.95f
        val lateral = sin(koi.swimPhase - t * 4.3f) * waveAmp * waveEnvelope
        cx[i] = koi.spineX[i] + nx * lateral
        cy[i] = koi.spineY[i] + dirX * lateral

        val hw = maxHalfW * koiProfileWidth(t)
        lx[i] = cx[i] + nx * hw
        ly[i] = cy[i] + dirX * hw
        rx[i] = cx[i] - nx * hw
        ry[i] = cy[i] - dirX * hw
    }

    // 2. Build smooth closed body silhouette Path
    val bodyPath = scratch.bodyPath
    bodyPath.reset()
    val snoutExtend = bodyLen * 0.045f
    bodyPath.moveTo(cx[0] + tx[0] * snoutExtend, cy[0] + ty[0] * snoutExtend)

    for (i in 0 until n - 1) {
        val mx = (lx[i] + lx[i + 1]) * 0.5f
        val my = (ly[i] + ly[i + 1]) * 0.5f
        bodyPath.quadraticTo(lx[i], ly[i], mx, my)
    }
    bodyPath.lineTo(cx[n - 1], cy[n - 1])
    for (i in n - 1 downTo 1) {
        val mx = (rx[i] + rx[i - 1]) * 0.5f
        val my = (ry[i] + ry[i - 1]) * 0.5f
        bodyPath.quadraticTo(rx[i], ry[i], mx, my)
    }
    bodyPath.close()

    // 3. Soft dual-layer underwater drop shadow (offset proportional to depth -> floating above basin)
    val shadowOffX = (5f + depth * 14f) * density
    val shadowOffY = (8f + depth * 18f) * density
    val shadowAlpha = (0.14f + depth * 0.16f)

    drawKoiShadow(scratch.shadowPath, bodyPath, shadowOffX * 0.85f, shadowOffY * 0.85f, shadowAlpha * 0.55f)
    drawKoiShadow(scratch.shadowPath, bodyPath, shadowOffX, shadowOffY, shadowAlpha * 0.72f)

    // 4. Touch interaction glint halo (brief serene turquoise shimmer when startled)
    if (koi.startleTimer > 0.01f) {
        val s = koi.startleTimer
        val haloRad = maxHalfW * (2.6f + (1f - s) * 2.2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF99F6E4).copy(alpha = 0.24f * s),
                    Color(0xFF5EEAD4).copy(alpha = 0.09f * s),
                    Color.Transparent
                ),
                center = Offset(cx[3], cy[3]),
                radius = haloRad
            ),
            center = Offset(cx[3], cy[3]),
            radius = haloRad
        )
    }

    // Determine koi palette (Putih–Oranye, Putih–Merah, Putih–Hitam, Putih–Merah–Hitam)
    val baseColor: Color
    val primaryPatch: Color
    val secondaryPatch: Color?
    val finBaseColor: Color
    when (koi.config.variety) {
        KoiVariety.KOHAKU_ORANGE -> {
            baseColor = Color(0xFFF8F9FA)
            primaryPatch = Color(0xFFEA580C)
            secondaryPatch = Color(0xFFFB923C)
            finBaseColor = Color(0xFFFFF7ED)
        }
        KoiVariety.TANCHO_RED -> {
            baseColor = Color(0xFFFFFBF7)
            primaryPatch = Color(0xFFDC2626)
            secondaryPatch = Color(0xFFB91C1C)
            finBaseColor = Color(0xFFFFF1F2)
        }
        KoiVariety.SHIRO_UTSURI -> {
            baseColor = Color(0xFFF1F5F9)
            primaryPatch = Color(0xFF141B24)
            secondaryPatch = Color(0xFF28323F)
            finBaseColor = Color(0xFFE2E8F0)
        }
        KoiVariety.SANKE_CLASSIC -> {
            baseColor = Color(0xFFF8FAFC)
            primaryPatch = Color(0xFFD93829)
            secondaryPatch = Color(0xFF111827)
            finBaseColor = Color(0xFFF8FAFC)
        }
        KoiVariety.KOHAKU_DEEP -> {
            baseColor = Color(0xFFE6ECEB)
            primaryPatch = Color(0xFFD96B27)
            secondaryPatch = Color(0xFFC2410C)
            finBaseColor = Color(0xFFDDE7E4)
        }
        KoiVariety.BEKKO_BLACK -> {
            baseColor = Color(0xFFE2EAE8)
            primaryPatch = Color(0xFF161E29)
            secondaryPatch = Color(0xFF334155)
            finBaseColor = Color(0xFFD6E2DF)
        }
    }

    // 5. Delicate fluttering translucent fins (underneath the main body)
    val finWaveL = sin(koi.finPhase) * 0.22f
    val finWaveR = sin(koi.finPhase + 0.55f) * 0.22f

    // Pectoral fins (large graceful fan wings at shoulders, index ~2)
    drawPectoralFin(
        path = scratch.finPath,
        attachX = lx[2], attachY = ly[2],
        dirX = tx[2], dirY = ty[2],
        sideSign = 1f,
        length = bodyLen * 0.28f,
        width = maxHalfW * 1.15f,
        wave = finWaveL,
        color = finBaseColor,
        alpha = 0.52f * bodyAlpha
    )
    drawPectoralFin(
        path = scratch.finPath,
        attachX = rx[2], attachY = ry[2],
        dirX = tx[2], dirY = ty[2],
        sideSign = -1f,
        length = bodyLen * 0.28f,
        width = maxHalfW * 1.15f,
        wave = -finWaveR,
        color = finBaseColor,
        alpha = 0.52f * bodyAlpha
    )

    // Smaller pelvic/ventral fins around mid-body (index ~5)
    drawPectoralFin(
        path = scratch.finPath,
        attachX = lx[5], attachY = ly[5],
        dirX = tx[5], dirY = ty[5],
        sideSign = 1f,
        length = bodyLen * 0.16f,
        width = maxHalfW * 0.58f,
        wave = finWaveR * 0.7f,
        color = finBaseColor,
        alpha = 0.40f * bodyAlpha
    )
    drawPectoralFin(
        path = scratch.finPath,
        attachX = rx[5], attachY = ry[5],
        dirX = tx[5], dirY = ty[5],
        sideSign = -1f,
        length = bodyLen * 0.16f,
        width = maxHalfW * 0.58f,
        wave = -finWaveL * 0.7f,
        color = finBaseColor,
        alpha = 0.40f * bodyAlpha
    )

    // Flowing caudal (tail) fin sweeping smoothly off the final spine segment
    drawCaudalTailFin(
        path = scratch.finPath,
        baseX = cx[n - 1],
        baseY = cy[n - 1],
        forwardX = tx[n - 1],
        forwardY = ty[n - 1],
        tailLen = bodyLen * 0.34f,
        tailSpread = maxHalfW * 1.28f,
        sway = sin(koi.swimPhase - 4.7f) * maxHalfW * (0.48f + speedBoost * 0.22f),
        color = finBaseColor,
        accentColor = primaryPatch,
        alpha = 0.62f * bodyAlpha
    )

    // 6. Main Koi Body (pearl-white base + organic clipped patterns + subtle 3D shading)
    drawPath(path = bodyPath, color = baseColor.copy(alpha = bodyAlpha))

    clipPath(bodyPath) {
        drawKoiMarkings(
            koi = koi,
            maxHalfW = maxHalfW,
            primary = primaryPatch,
            secondary = secondaryPatch,
            alpha = bodyAlpha
        )

        // Soft 3D ridge light down the center back
        val ridgePath = scratch.dorsalPath
        ridgePath.reset()
        ridgePath.moveTo(cx[0], cy[0])
        for (i in 1 until n - 1) {
            ridgePath.lineTo(cx[i], cy[i])
        }
        drawPath(
            path = ridgePath,
            color = Color.White.copy(alpha = 0.16f * bodyAlpha),
            style = Stroke(width = maxHalfW * 0.72f, cap = StrokeCap.Round)
        )

        // Water depth veil so deeper fish naturally blend into emerald pond water
        if (depth < 0.94f) {
            val depthVeilAlpha = ((0.94f - depth) * 0.85f).coerceIn(0f, 0.46f)
            drawPath(
                path = bodyPath,
                color = Color(0xFF04261E).copy(alpha = depthVeilAlpha)
            )
        }
    }

    // Ultra-delicate translucent dorsal fin gliding along upper spine (index 3..8)
    drawDorsalFin(
        path = scratch.dorsalPath,
        cx = cx,
        cy = cy,
        tx = tx,
        ty = ty,
        maxHalfW = maxHalfW,
        swimPhase = koi.swimPhase,
        color = finBaseColor,
        alpha = 0.34f * bodyAlpha
    )

    // 7. Delicate eyes & graceful twin barbels (kumis) near snout
    val headX = cx[1]
    val headY = cy[1]
    val headNx = -ty[1]
    val headNy = tx[1]
    val eyeOffset = maxHalfW * 0.50f
    val eyeRadius = (maxHalfW * 0.145f).coerceAtLeast(1.4f * density)

    val eyeLX = headX + headNx * eyeOffset
    val eyeLY = headY + headNy * eyeOffset
    val eyeRX = headX - headNx * eyeOffset
    val eyeRY = headY - headNy * eyeOffset

    drawCircle(Color(0xFF090F17).copy(alpha = 0.92f * bodyAlpha), radius = eyeRadius, center = Offset(eyeLX, eyeLY))
    drawCircle(Color(0xFF090F17).copy(alpha = 0.92f * bodyAlpha), radius = eyeRadius, center = Offset(eyeRX, eyeRY))
    drawCircle(Color.White.copy(alpha = 0.75f * bodyAlpha), radius = eyeRadius * 0.35f, center = Offset(eyeLX + tx[0] * eyeRadius * 0.25f, eyeLY + ty[0] * eyeRadius * 0.25f))
    drawCircle(Color.White.copy(alpha = 0.75f * bodyAlpha), radius = eyeRadius * 0.35f, center = Offset(eyeRX + tx[0] * eyeRadius * 0.25f, eyeRY + ty[0] * eyeRadius * 0.25f))

    // Twin delicate barbels curving gently forward from snout sides
    val bWave = sin(timeSec * 3.1f + koi.config.phaseOffset) * 1.6f * density
    val snoutX = cx[0] + tx[0] * bodyLen * 0.03f
    val snoutY = cy[0] + ty[0] * bodyLen * 0.03f
    val snoutNx = -ty[0]
    val snoutNy = tx[0]
    val bLen = maxHalfW * 0.58f
    val bAlpha = 0.42f * bodyAlpha

    val barbelPath = scratch.finPath
    barbelPath.reset()
    barbelPath.moveTo(snoutX + snoutNx * maxHalfW * 0.24f, snoutY + snoutNy * maxHalfW * 0.24f)
    barbelPath.quadraticTo(
        snoutX + tx[0] * bLen * 0.55f + snoutNx * (bLen * 0.55f + bWave),
        snoutY + ty[0] * bLen * 0.55f + snoutNy * (bLen * 0.55f + bWave),
        snoutX + tx[0] * bLen * 0.35f + snoutNx * (bLen * 1.02f + bWave),
        snoutY + ty[0] * bLen * 0.35f + snoutNy * (bLen * 1.02f + bWave)
    )
    barbelPath.moveTo(snoutX - snoutNx * maxHalfW * 0.24f, snoutY - snoutNy * maxHalfW * 0.24f)
    barbelPath.quadraticTo(
        snoutX + tx[0] * bLen * 0.55f - snoutNx * (bLen * 0.55f - bWave),
        snoutY + ty[0] * bLen * 0.55f - snoutNy * (bLen * 0.55f - bWave),
        snoutX + tx[0] * bLen * 0.35f - snoutNx * (bLen * 1.02f - bWave),
        snoutY + ty[0] * bLen * 0.35f - snoutNy * (bLen * 1.02f - bWave)
    )
    drawPath(barbelPath, color = finBaseColor.copy(alpha = bAlpha), style = Stroke(width = 1.2f * density, cap = StrokeCap.Round))
}

private fun DrawScope.drawKoiShadow(
    shadowPath: Path,
    sourcePath: Path,
    offX: Float,
    offY: Float,
    alpha: Float
) {
    shadowPath.reset()
    shadowPath.addPath(sourcePath, Offset(offX, offY))
    drawPath(path = shadowPath, color = Color(0xFF010B08).copy(alpha = alpha))
}

private fun DrawScope.drawPectoralFin(
    path: Path,
    attachX: Float,
    attachY: Float,
    dirX: Float,
    dirY: Float,
    sideSign: Float,
    length: Float,
    width: Float,
    wave: Float,
    color: Color,
    alpha: Float
) {
    val nx = -dirY * sideSign
    val ny = dirX * sideSign

    val outX = nx * (0.94f + wave * 0.14f) - dirX * (0.28f - wave * 0.18f)
    val outY = ny * (0.94f + wave * 0.14f) - dirY * (0.28f - wave * 0.18f)

    val tipX = attachX + outX * length
    val tipY = attachY + outY * length

    val backX = attachX - dirX * width * 0.85f
    val backY = attachY - dirY * width * 0.85f

    val leadCtrlX = attachX + dirX * width * 0.35f + nx * length * 0.72f
    val leadCtrlY = attachY + dirY * width * 0.35f + ny * length * 0.72f

    val trailCtrlX = attachX - dirX * width * 0.92f + nx * length * 0.58f
    val trailCtrlY = attachY - dirY * width * 0.92f + ny * length * 0.58f

    path.reset()
    path.moveTo(attachX + dirX * width * 0.18f, attachY + dirY * width * 0.18f)
    path.quadraticTo(leadCtrlX, leadCtrlY, tipX, tipY)
    path.quadraticTo(trailCtrlX, trailCtrlY, backX, backY)
    path.close()

    drawPath(path = path, color = color.copy(alpha = alpha))
    // Delicate leading-edge bone highlight
    drawLine(
        color = Color.White.copy(alpha = alpha * 0.72f),
        start = Offset(attachX + dirX * width * 0.14f, attachY + dirY * width * 0.14f),
        end = Offset(tipX * 0.82f + leadCtrlX * 0.18f, tipY * 0.82f + leadCtrlY * 0.18f),
        strokeWidth = 1.1f
    )
}

private fun DrawScope.drawCaudalTailFin(
    path: Path,
    baseX: Float,
    baseY: Float,
    forwardX: Float,
    forwardY: Float,
    tailLen: Float,
    tailSpread: Float,
    sway: Float,
    color: Color,
    accentColor: Color,
    alpha: Float
) {
    val bx = -forwardX
    val by = -forwardY
    val nx = -forwardY
    val ny = forwardX

    val midTipX = baseX + bx * tailLen * 0.62f + nx * sway * 0.82f
    val midTipY = baseY + by * tailLen * 0.62f + ny * sway * 0.82f

    val leftTipX = baseX + bx * tailLen + nx * (tailSpread * 0.95f + sway)
    val leftTipY = baseY + by * tailLen + ny * (tailSpread * 0.95f + sway)

    val rightTipX = baseX + bx * tailLen + nx * (-tailSpread * 0.95f + sway)
    val rightTipY = baseY + by * tailLen + ny * (-tailSpread * 0.95f + sway)

    path.reset()
    path.moveTo(baseX, baseY)
    path.quadraticTo(
        baseX + bx * tailLen * 0.48f + nx * (tailSpread * 0.70f + sway * 0.45f),
        baseY + by * tailLen * 0.48f + ny * (tailSpread * 0.70f + sway * 0.45f),
        leftTipX,
        leftTipY
    )
    path.quadraticTo(
        baseX + bx * tailLen * 0.86f + nx * (tailSpread * 0.25f + sway * 0.92f),
        baseY + by * tailLen * 0.86f + ny * (tailSpread * 0.25f + sway * 0.92f),
        midTipX,
        midTipY
    )
    path.quadraticTo(
        baseX + bx * tailLen * 0.86f + nx * (-tailSpread * 0.25f + sway * 0.92f),
        baseY + by * tailLen * 0.86f + ny * (-tailSpread * 0.25f + sway * 0.92f),
        rightTipX,
        rightTipY
    )
    path.quadraticTo(
        baseX + bx * tailLen * 0.48f + nx * (-tailSpread * 0.70f + sway * 0.45f),
        baseY + by * tailLen * 0.48f + ny * (-tailSpread * 0.70f + sway * 0.45f),
        baseX,
        baseY
    )
    path.close()

    drawPath(path = path, color = color.copy(alpha = alpha))

    // Soft translucent base tint blending tail into koi body
    drawLine(
        color = accentColor.copy(alpha = alpha * 0.28f),
        start = Offset(baseX, baseY),
        end = Offset(midTipX, midTipY),
        strokeWidth = tailSpread * 0.22f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawDorsalFin(
    path: Path,
    cx: FloatArray,
    cy: FloatArray,
    tx: FloatArray,
    ty: FloatArray,
    maxHalfW: Float,
    swimPhase: Float,
    color: Color,
    alpha: Float
) {
    path.reset()
    val startIdx = 3
    val endIdx = 8
    path.moveTo(cx[startIdx], cy[startIdx])
    for (i in startIdx..endIdx) {
        val t = (i - startIdx).toFloat() / (endIdx - startIdx)
        val nx = -ty[i]
        val ny = tx[i]
        val sway = sin(swimPhase - i * 0.5f) * maxHalfW * 0.22f * sin(t * PI.toFloat())
        path.lineTo(cx[i] + nx * sway, cy[i] + ny * sway)
    }
    drawPath(
        path = path,
        color = color.copy(alpha = alpha),
        style = Stroke(width = maxHalfW * 0.16f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawKoiMarkings(
    koi: KoiAgent,
    maxHalfW: Float,
    primary: Color,
    secondary: Color?,
    alpha: Float
) {
    val cx = koi.bodyCx
    val cy = koi.bodyCy
    val tx = koi.tanX
    val ty = koi.tanY

    fun spot(idx: Int, lateralFrac: Float, radiusX: Float, radiusY: Float, color: Color, spotAlpha: Float = alpha) {
        val nx = -ty[idx]
        val ny = tx[idx]
        val px = cx[idx] + nx * (maxHalfW * lateralFrac)
        val py = cy[idx] + ny * (maxHalfW * lateralFrac)
        val angleDeg = atan2(ty[idx], tx[idx]) * (180f / PI.toFloat())
        rotate(angleDeg, pivot = Offset(px, py)) {
            drawOval(
                color = color.copy(alpha = spotAlpha),
                topLeft = Offset(px - radiusX, py - radiusY),
                size = Size(radiusX * 2f, radiusY * 2f)
            )
        }
    }

    when (koi.config.variety) {
        KoiVariety.KOHAKU_ORANGE -> {
            // Classic flowing Kohaku orange saddles along curved spine
            spot(1, 0.05f, maxHalfW * 1.15f, maxHalfW * 0.72f, primary)
            spot(3, -0.18f, maxHalfW * 1.45f, maxHalfW * 0.88f, primary)
            spot(4, 0.12f, maxHalfW * 1.05f, maxHalfW * 0.70f, secondary ?: primary, alpha * 0.75f)
            spot(6, -0.06f, maxHalfW * 1.25f, maxHalfW * 0.76f, primary)
            spot(8, 0.08f, maxHalfW * 0.85f, maxHalfW * 0.52f, primary)
        }
        KoiVariety.TANCHO_RED -> {
            // Iconic Tancho ruby crown patch + subtle saddle
            spot(1, 0.0f, maxHalfW * 0.66f, maxHalfW * 0.56f, primary)
            spot(4, 0.10f, maxHalfW * 1.15f, maxHalfW * 0.72f, primary)
            spot(5, -0.15f, maxHalfW * 0.85f, maxHalfW * 0.56f, secondary ?: primary, alpha * 0.8f)
            spot(7, 0.05f, maxHalfW * 0.75f, maxHalfW * 0.45f, primary)
        }
        KoiVariety.SHIRO_UTSURI -> {
            // High-contrast sumi ink bands wrapping gracefully across white body
            spot(1, -0.16f, maxHalfW * 0.88f, maxHalfW * 0.68f, primary)
            spot(3, 0.24f, maxHalfW * 1.35f, maxHalfW * 0.82f, primary)
            spot(5, -0.22f, maxHalfW * 1.25f, maxHalfW * 0.76f, primary)
            spot(6, 0.18f, maxHalfW * 0.92f, maxHalfW * 0.60f, secondary ?: primary, alpha * 0.88f)
            spot(8, -0.08f, maxHalfW * 0.85f, maxHalfW * 0.48f, primary)
        }
        KoiVariety.SANKE_CLASSIC -> {
            // Scarlet hi saddles + crisp small jet-black sumi accents
            spot(1, 0.08f, maxHalfW * 0.95f, maxHalfW * 0.62f, primary)
            spot(3, -0.12f, maxHalfW * 1.35f, maxHalfW * 0.82f, primary)
            spot(6, 0.06f, maxHalfW * 1.15f, maxHalfW * 0.68f, primary)
            if (secondary != null) {
                spot(2, -0.28f, maxHalfW * 0.54f, maxHalfW * 0.42f, secondary)
                spot(4, 0.30f, maxHalfW * 0.62f, maxHalfW * 0.46f, secondary)
                spot(7, -0.16f, maxHalfW * 0.52f, maxHalfW * 0.38f, secondary)
                spot(8, 0.14f, maxHalfW * 0.42f, maxHalfW * 0.32f, secondary)
            }
        }
        KoiVariety.KOHAKU_DEEP -> {
            spot(2, 0.04f, maxHalfW * 1.25f, maxHalfW * 0.74f, primary)
            spot(5, -0.10f, maxHalfW * 1.35f, maxHalfW * 0.76f, primary)
            spot(8, 0.0f, maxHalfW * 0.78f, maxHalfW * 0.48f, secondary ?: primary)
        }
        KoiVariety.BEKKO_BLACK -> {
            spot(2, 0.16f, maxHalfW * 0.62f, maxHalfW * 0.50f, primary)
            spot(4, -0.24f, maxHalfW * 0.78f, maxHalfW * 0.54f, primary)
            spot(6, 0.18f, maxHalfW * 0.68f, maxHalfW * 0.46f, secondary ?: primary)
            spot(8, -0.06f, maxHalfW * 0.55f, maxHalfW * 0.38f, primary)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Surface Foliage: Lily Pads, Lotus Flowers & Drifting Petals
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawFloatingPetals(
    engine: KoiPondEngine,
    width: Float,
    height: Float,
    timeSec: Float,
    density: Float
) {
    for (p in engine.petals) {
        val px = width * p.xFrac + sin(timeSec * 0.18f + p.driftPhase) * 14f * density
        val py = height * p.yFrac + cos(timeSec * 0.15f + p.driftPhase * 1.2f) * 11f * density
        val rot = p.rotationDeg + sin(timeSec * 0.22f + p.driftPhase) * 14f
        val r = p.sizeDp * density

        val baseColor = if (p.isBlush) Color(0xFFFCE7F3) else Color(0xFFF8FAFC)
        // Tiny cast shadow
        rotate(rot, pivot = Offset(px + 2f * density, py + 3f * density)) {
            drawOval(
                color = Color(0xFF010B08).copy(alpha = 0.24f),
                topLeft = Offset(px + 2f * density - r, py + 3f * density - r * 0.52f),
                size = Size(r * 2f, r * 1.04f)
            )
        }
        rotate(rot, pivot = Offset(px, py)) {
            drawOval(
                color = baseColor.copy(alpha = 0.72f),
                topLeft = Offset(px - r, py - r * 0.52f),
                size = Size(r * 2f, r * 1.04f)
            )
        }
    }
}

private fun DrawScope.drawLilyPads(
    engine: KoiPondEngine,
    width: Float,
    height: Float,
    timeSec: Float,
    density: Float,
    scratch: KoiRenderScratch
) {
    for (pad in engine.lilyPads) {
        val swayX = sin(timeSec * 0.28f + pad.swayPhase) * 3.5f * density
        val swayY = cos(timeSec * 0.23f + pad.swayPhase * 1.3f) * 3.0f * density
        val px = width * pad.xFrac + swayX
        val py = height * pad.yFrac + swayY
        val radius = pad.radiusDp * density
        val rot = pad.rotationDeg + sin(timeSec * 0.19f + pad.swayPhase) * 4.5f

        // Soft underwater shadow beneath lily pad
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF010A08).copy(alpha = 0.42f),
                    Color(0xFF010A08).copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(px + 6f * density, py + 9f * density),
                radius = radius * 1.24f
            ),
            center = Offset(px + 6f * density, py + 9f * density),
            radius = radius * 1.24f
        )

        rotate(rot, pivot = Offset(px, py)) {
            // Organic notched lily pad
            val padPath = scratch.lilyPath
            padPath.reset()
            padPath.moveTo(px, py)
            padPath.arcTo(
                rect = androidx.compose.ui.geometry.Rect(
                    left = px - radius,
                    top = py - radius,
                    right = px + radius,
                    bottom = py + radius
                ),
                startAngleDegrees = pad.notchAngleDeg + 18f,
                sweepAngleDegrees = 324f,
                forceMoveTo = false
            )
            padPath.close()

            drawPath(
                path = padPath,
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1E5E40).copy(alpha = 0.88f),
                        Color(0xFF144730).copy(alpha = 0.90f),
                        Color(0xFF0E3424).copy(alpha = 0.92f)
                    ),
                    center = Offset(px - radius * 0.18f, py - radius * 0.18f),
                    radius = radius * 1.25f
                )
            )

            // Delicate radial veins
            val veinColor = Color(0xFF347D58).copy(alpha = 0.34f)
            for (v in 0 until 7) {
                val ang = (pad.notchAngleDeg + 48f + v * 44f) * (PI.toFloat() / 180f)
                drawLine(
                    color = veinColor,
                    start = Offset(px, py),
                    end = Offset(px + cos(ang) * radius * 0.84f, py + sin(ang) * radius * 0.84f),
                    strokeWidth = 1.0f * density
                )
            }
        }

        // Graceful layered lotus blossom
        if (pad.hasFlower) {
            val fx = px + cos(rot * PI.toFloat() / 180f) * radius * 0.18f
            val fy = py + sin(rot * PI.toFloat() / 180f) * radius * 0.18f
            val outerColor = if (pad.flowerIsBlush) Color(0xFFF9C5D1) else Color(0xFFF1F5F9)
            val innerColor = if (pad.flowerIsBlush) Color(0xFFFFF1F5) else Color(0xFFFFFFFF)
            val petalLen = radius * 0.42f
            val petalW = radius * 0.21f

            // Outer ring of 6 petals
            for (p in 0 until 6) {
                val angle = p * 60f + rot * 0.5f
                rotate(angle, pivot = Offset(fx, fy)) {
                    drawOval(
                        color = outerColor.copy(alpha = 0.90f),
                        topLeft = Offset(fx - petalW * 0.5f, fy - petalLen),
                        size = Size(petalW, petalLen)
                    )
                }
            }
            // Inner ring of 6 petals offset by 30°
            for (p in 0 until 6) {
                val angle = p * 60f + 30f + rot * 0.5f
                rotate(angle, pivot = Offset(fx, fy)) {
                    drawOval(
                        color = innerColor.copy(alpha = 0.94f),
                        topLeft = Offset(fx - petalW * 0.40f, fy - petalLen * 0.72f),
                        size = Size(petalW * 0.80f, petalLen * 0.72f)
                    )
                }
            }
            // Warm golden center
            drawCircle(
                color = Color(0xFFFBBF24).copy(alpha = 0.92f),
                radius = radius * 0.11f,
                center = Offset(fx, fy)
            )
            drawCircle(
                color = Color(0xFFFEF08A).copy(alpha = 0.85f),
                radius = radius * 0.055f,
                center = Offset(fx, fy)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Bubbles & Multi-Layer Ripples
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawPondBubbles(
    engine: KoiPondEngine,
    density: Float
) {
    for (b in engine.bubbles) {
        if (!b.active) continue
        val p = (b.age / b.duration).coerceIn(0f, 1f)
        val fadeIn = (p / 0.14f).coerceIn(0f, 1f)
        val fadeOut = ((1f - p) / 0.25f).coerceIn(0f, 1f)
        val alpha = fadeIn * fadeOut * (if (b.isTouch) 0.78f else 0.42f)
        val r = b.radius * (0.72f + p * 0.48f)

        drawCircle(
            color = Color(0xFF99F6E4).copy(alpha = alpha * 0.10f),
            radius = r,
            center = Offset(b.x, b.y)
        )
        drawCircle(
            color = Color(0xFFCCFBF1).copy(alpha = alpha * 0.44f),
            radius = r,
            center = Offset(b.x, b.y),
            style = Stroke(width = (if (b.isTouch) 0.85f else 0.60f) * density)
        )
        // Tiny top-left specular gleam
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.68f),
            radius = r * 0.24f,
            center = Offset(b.x - r * 0.30f, b.y - r * 0.30f)
        )
    }
}

private fun DrawScope.drawPondRipples(
    engine: KoiPondEngine,
    density: Float
) {
    for (r in engine.ripples) {
        if (!r.active) continue
        val raw = (r.age / r.duration).coerceIn(0f, 1f)
        // Smooth ease-out expansion (fast initial ring, serene gradual deceleration)
        val eased = 1f - (1f - raw).pow(2.35f)
        val fade = (1f - raw).pow(1.45f)

        val baseAlpha = when {
            r.isAmbient -> 0.24f
            r.isFishTap -> 0.72f
            else -> 0.66f
        } * fade

        val outerR = r.maxRadius * eased
        val center = Offset(r.x, r.y)

        // Outer soft crest halo
        if (outerR > 2f) {
            drawCircle(
                color = Color(0xFF5EEAD4).copy(alpha = baseAlpha * 0.36f),
                radius = outerR,
                center = center,
                style = Stroke(width = (if (r.isAmbient) 2.2f else 4.2f) * density * (1f - raw * 0.4f))
            )
            // Primary crisp leading water ring
            drawCircle(
                color = Color(0xFFCCFBF1).copy(alpha = baseAlpha * 0.88f),
                radius = outerR,
                center = center,
                style = Stroke(width = (if (r.isAmbient) 1.0f else 1.7f) * density * (1f - raw * 0.35f))
            )
        }

        // Second concentric ripple wave
        if (raw > 0.10f) {
            val p2 = ((raw - 0.10f) / 0.90f).coerceIn(0f, 1f)
            val r2 = r.maxRadius * 0.76f * (1f - (1f - p2).pow(2.2f))
            val a2 = baseAlpha * 0.68f * (1f - p2 * 0.3f)
            drawCircle(
                color = Color(0xFF99F6E4).copy(alpha = a2),
                radius = r2,
                center = center,
                style = Stroke(width = (if (r.isAmbient) 0.8f else 1.35f) * density)
            )
        }

        // Third soft trailing echo wave (for touch ripples)
        if (!r.isAmbient && raw > 0.24f) {
            val p3 = ((raw - 0.24f) / 0.76f).coerceIn(0f, 1f)
            val r3 = r.maxRadius * 0.50f * (1f - (1f - p3).pow(2.0f))
            val a3 = baseAlpha * 0.48f * (1f - p3 * 0.35f)
            drawCircle(
                color = Color(0xFF5EEAD4).copy(alpha = a3),
                radius = r3,
                center = center,
                style = Stroke(width = 1.0f * density)
            )
        }

        // Brief bright splash shimmer dot right at tap onset
        if (!r.isAmbient && raw < 0.22f) {
            val p0 = 1f - (raw / 0.22f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFCCFBF1).copy(alpha = 0.42f * p0),
                        Color(0xFF5EEAD4).copy(alpha = 0.15f * p0),
                        Color.Transparent
                    ),
                    center = center,
                    radius = 22f * density * (0.4f + raw * 2.5f)
                ),
                center = center,
                radius = 22f * density * (0.4f + raw * 2.5f)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Matching Deep-Emerald Card Backgrounds (Saldo & Nominal)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun KoiSaldoCardBackground(modifier: Modifier = Modifier) {
    val cardShader = rememberPondShaderHolder(KOI_CARD_SHADER_SRC)
    val lifecycleOwner = LocalLifecycleOwner.current
    var timeSec by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = 0L
            var elapsedMs = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        val dtMs = ((now - last) / 1_000_000L).coerceIn(0L, 50L)
                        elapsedMs = (elapsedMs + dtMs) % 600_000L
                        timeSec = elapsedMs
                    }
                    last = now
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = timeSec / 1000f

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && cardShader is PondShaderHolder) {
            cardShader.shader.setFloatUniform("uSize", w, h)
            cardShader.shader.setFloatUniform("uTime", t)
            drawRect(brush = cardShader.brush, size = size)
        } else {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF06342A),
                        Color(0xFF0B4639),
                        Color(0xFF04221B)
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h)
                ),
                size = size
            )
            // Soft drifting emerald sheen
            val gx = w * (0.62f + sin(t * 0.25f) * 0.18f)
            val gy = h * (0.28f + cos(t * 0.20f) * 0.16f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF2DD4BF).copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(gx, gy),
                    radius = max(w, h) * 0.65f
                ),
                center = Offset(gx, gy),
                radius = max(w, h) * 0.65f
            )
        }

        // Ultra-subtle serene water rim highlight along upper-left edge
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF5EEAD4).copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(w * 0.88f, h * 0.14f),
                radius = h * 0.95f
            ),
            center = Offset(w * 0.88f, h * 0.14f),
            radius = h * 0.95f
        )
    }
}

@Composable
fun KoiNominalCardBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF063228),
                    Color(0xFF094235),
                    Color(0xFF04211A)
                ),
                start = Offset.Zero,
                end = Offset(w, h)
            ),
            size = size
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF5EEAD4).copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(w * 0.82f, h * 0.20f),
                radius = max(w, h) * 0.60f
            ),
            center = Offset(w * 0.82f, h * 0.20f),
            radius = max(w, h) * 0.60f
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun KoiPondPreview() {
    KoiAnimatedBackground(modifier = Modifier.fillMaxSize())
}
