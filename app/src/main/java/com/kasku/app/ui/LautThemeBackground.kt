package com.kasku.app.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class LautNominalStyle {
    CAHAYA,
    PALUNG,
}

/**
 * Lightweight passive tap queue so a root pointer observer can forward taps
 * to [LautAnimatedBackground] without consuming events or disturbing any UI control.
 */
@Stable
class LautOceanTouchController {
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
fun rememberLautOceanTouchController(): LautOceanTouchController =
    remember { LautOceanTouchController() }

// ─────────────────────────────────────────────────────────────────────────────
// Deep Ocean AGSL Shaders (API 33+) — organic sapphire water, drifting
// sunlit volumetric god-rays & undulating caustics (no rigid polygon stripes).
// ─────────────────────────────────────────────────────────────────────────────

private const val LAUT_OCEAN_SHADER_SRC = """
uniform float2 uSize;
uniform float uTime;

half4 main(float2 fragCoord) {
    float2 safeSize = max(uSize, float2(1.0, 1.0));
    float2 uv = fragCoord / safeSize;
    float aspect = safeSize.x / safeSize.y;
    float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);

    // Rich deep ocean vertical + depth-glow palette
    float3 abyss     = float3(0.008, 0.039, 0.086); // #020A16
    float3 deepNavy  = float3(0.016, 0.086, 0.165); // #04162A
    float3 midOcean  = float3(0.027, 0.153, 0.267); // #072744
    float3 cerulean  = float3(0.047, 0.263, 0.416); // #0C436A
    float3 sunlitTop = float3(0.075, 0.365, 0.525); // #135D86

    float topFactor = smoothstep(0.95, 0.0, uv.y);
    float3 col = mix(abyss, deepNavy, smoothstep(1.05, 0.35, uv.y));
    col = mix(col, midOcean, smoothstep(0.75, 0.05, uv.y));

    // Gently drifting sunlit upper-ocean pools
    float2 poolA = float2(0.14 * sin(uTime * 0.072) + 0.06, -0.36 + 0.05 * cos(uTime * 0.055));
    float2 poolB = float2(-0.18 * cos(uTime * 0.061) - 0.04, -0.10 + 0.06 * sin(uTime * 0.048));
    float gA = smoothstep(0.92, 0.0, length(p - poolA));
    float gB = smoothstep(0.85, 0.0, length(p - poolB));
    col = mix(col, cerulean, gA * 0.52 + gB * 0.22);
    col = mix(col, sunlitTop, gA * topFactor * 0.40);

    // Soft organic volumetric underwater light beams (exponentially blurred, never hard edges)
    float rayCoord = p.x * 2.15 + p.y * 0.58 + 0.16 * sin(uTime * 0.14 + p.y * 2.1);
    float rayA = pow(max(0.5 + 0.5 * sin(rayCoord * 2.4 + uTime * 0.11), 0.0001), 6.0);
    float rayB = pow(max(0.5 + 0.5 * cos(rayCoord * 1.7 - uTime * 0.09 + 1.2), 0.0001), 7.5);
    float rayFade = smoothstep(0.88, 0.02, uv.y) * smoothstep(0.95, 0.15, abs(p.x));
    col += float3(0.32, 0.78, 0.96) * (rayA * 0.072 + rayB * 0.048) * rayFade;

    // Domain-warped organic ocean caustics shimmering gently from above
    float t = uTime * 0.25;
    float2 q = p * 3.15;
    q.x += 0.40 * sin(q.y * 1.28 + t * 0.88) + 0.20 * cos(q.x * 0.82 - t * 0.63);
    q.y += 0.40 * cos(q.x * 1.22 - t * 0.76) + 0.20 * sin(q.y * 0.92 + t * 0.71);

    float2 r = p * 5.20;
    r.x += 0.32 * sin(r.y * 1.40 - t * 1.08 + q.y * 0.50);
    r.y += 0.32 * cos(r.x * 1.28 + t * 0.98 - q.x * 0.50);

    float w1 = abs(sin(q.x * 1.48 + sin(q.y * 1.26 + t * 0.68)) * cos(q.y * 1.38 + cos(q.x * 1.18 - t * 0.57)));
    float w2 = abs(sin(r.x * 1.24 - cos(r.y * 1.14 - t * 0.81)) * cos(r.y * 1.30 + sin(r.x * 1.05 + t * 0.51)));
    float c1 = pow(max(clamp(1.0 - w1, 0.0, 1.0), 0.0001), 4.2);
    float c2 = pow(max(clamp(1.0 - w2, 0.0, 1.0), 0.0001), 5.0);

    float cMask = smoothstep(0.95, 0.05, uv.y) * 0.75 + 0.25 * (1.0 - smoothstep(0.25, 1.1, length(p)));
    float shimmer = 0.76 + 0.24 * sin(uTime * 0.34 + p.x * 2.1 - p.y * 1.8);
    col += float3(0.30, 0.82, 0.98) * c1 * 0.115 * cMask * shimmer;
    col += float3(0.56, 0.91, 1.00) * c2 * 0.068 * cMask;

    // Gentle deep-water vignette framing edges cleanly
    float radial = length(p * float2(1.10, 0.90));
    col *= (1.0 - smoothstep(0.45, 1.12, radial) * 0.26);

    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

private const val LAUT_CARD_SHADER_SRC = """
uniform float2 uSize;
uniform float uTime;
uniform float uIsPalung;

half4 main(float2 fragCoord) {
    float2 safeSize = max(uSize, float2(1.0, 1.0));
    float2 uv = fragCoord / safeSize;
    float aspect = safeSize.x / safeSize.y;
    float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);

    float3 deepC   = float3(0.016, 0.063, 0.122); // #04101F
    float3 midC    = float3(0.027, 0.106, 0.192); // #071B31
    float3 lightC  = float3(0.055, 0.196, 0.329); // #0E3254

    float3 deepP   = float3(0.008, 0.027, 0.063); // #020710
    float3 midP    = float3(0.020, 0.067, 0.137); // #051123
    float3 lightP  = float3(0.043, 0.141, 0.251); // #0B2440

    float3 deep  = mix(deepC, deepP, uIsPalung);
    float3 mid   = mix(midC, midP, uIsPalung);
    float3 light = mix(lightC, lightP, uIsPalung);

    float grad = clamp(uv.x * 0.45 + (1.0 - uv.y) * 0.55, 0.0, 1.0);
    float3 col = mix(deep, mid, grad);

    float2 glowCenter = float2(0.32 * sin(uTime * 0.17) + 0.12, -0.18 + 0.08 * cos(uTime * 0.14));
    float glow = smoothstep(1.18, 0.0, length(p - glowCenter));
    col = mix(col, light, glow * 0.58);

    float t = uTime * 0.28;
    float2 q = p * 2.85;
    q.x += 0.35 * sin(q.y * 1.4 + t * 0.8);
    q.y += 0.35 * cos(q.x * 1.2 - t * 0.7);
    float w = abs(sin(q.x * 1.55 + sin(q.y * 1.22 + t * 0.6)) * cos(q.y * 1.38 + cos(q.x * 1.12 - t * 0.5)));
    float c = pow(max(clamp(1.0 - w, 0.0, 1.0), 0.0001), 4.0);
    float cStrength = mix(0.095, 0.065, uIsPalung);
    col += float3(0.34, 0.84, 1.00) * c * cStrength * (0.4 + 0.6 * glow);

    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class OceanShaderHolder(source: String) {
    val shader = RuntimeShader(source)
    val brush = ShaderBrush(shader)
}

@Composable
private fun rememberOceanShaderHolder(source: String): Any? = remember(source) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { OceanShaderHolder(source) }.getOrNull()
    } else {
        null
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Ocean Simulation Models
// ─────────────────────────────────────────────────────────────────────────────

@Immutable
private data class OceanFishConfig(
    val startXFrac: Float,
    val startYFrac: Float,
    val homeXFrac: Float,
    val homeYFrac: Float,
    val homeRadiusXFrac: Float,
    val homeRadiusYFrac: Float,
    val startHeading: Float,
    val lengthDp: Float,
    val widthRatio: Float,
    val depth: Float,
    val baseSpeedDp: Float,
    val swimFreqMul: Float,
    val phaseOffset: Float,
    val bodyTint: Color,
    val glowTint: Color,
    val seed: Int,
)

private class OceanFishAgent(val config: OceanFishConfig) {
    companion object {
        const val SPINE_COUNT = 10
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
    var finPhase = config.phaseOffset * 1.31f
    var glideTimer = (config.seed * 0.83f) % 3.5f
    var wanderTimer = (config.seed * 1.17f) % 4.5f
    var wanderX = 0f
    var wanderY = 0f
    var startleTimer = 0f
    var fleeTimer = 0f
    var initialized = false

    val spineX = FloatArray(SPINE_COUNT)
    val spineY = FloatArray(SPINE_COUNT)
    val segLenFactor = 1f / (SPINE_COUNT - 1)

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
        val segLen = config.lengthDp * density * segLenFactor
        for (i in 0 until SPINE_COUNT) {
            spineX[i] = x - cos(heading) * segLen * i
            spineY[i] = y - sin(heading) * segLen * i
        }
        wanderX = width * config.homeXFrac
        wanderY = height * config.homeYFrac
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

private class JellyfishAgent(
    val startXFrac: Float,
    val startYFrac: Float,
    val homeXFrac: Float,
    val scaleDp: Float,
    val depth: Float,
    val tint: Color,
    val phaseOffset: Float,
    val driftSpeedDp: Float,
) {
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var pulsePhase = phaseOffset
    var startleTimer = 0f
    var initialized = false

    fun reset(width: Float, height: Float) {
        x = width * startXFrac
        y = height * startYFrac
        vx = 0f
        vy = 0f
        initialized = true
    }
}

private class ShrimpAgent(
    val startXFrac: Float,
    val startYFrac: Float,
    val startFacingRight: Boolean,
    val scaleDp: Float,
    val depth: Float,
    val speedDp: Float,
    val phaseOffset: Float,
) {
    var x = 0f
    var y = 0f
    var facingRight = startFacingRight
    var phase = phaseOffset
    var dartTimer = 0f
    var startleTimer = 0f
    var initialized = false

    fun reset(width: Float, height: Float) {
        x = width * startXFrac
        y = height * startYFrac
        facingRight = startFacingRight
        initialized = true
    }
}

private class OceanRipple {
    var active = false
    var x = 0f
    var y = 0f
    var age = 0f
    var duration = 2.6f
    var maxRadius = 150f
    var isAmbient = false
    var isCreatureTap = false
}

private class OceanBubble {
    var active = false
    var x = 0f
    var y = 0f
    var baseX = 0f
    var radius = 2f
    var age = 0f
    var duration = 2f
    var riseSpeed = 24f
    var wobbleAmp = 6f
    var wobbleFreq = 2f
    var phase = 0f
    var isTouch = false
}

@Immutable
private data class OceanPlankton(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val driftAmpX: Float,
    val driftAmpY: Float,
    val freqX: Float,
    val freqY: Float,
    val phase: Float,
    val alpha: Float,
    val tint: Color,
)

@Immutable
private data class DeepRidgeShadow(
    val xFrac: Float,
    val yFrac: Float,
    val rxFrac: Float,
    val ryFrac: Float,
    val rotationDeg: Float,
    val color: Color,
    val alpha: Float,
)

private class OceanRenderScratch {
    val bodyPath = Path()
    val shadowPath = Path()
    val finPath = Path()
    val tailPath = Path()
    val bellPath = Path()
    val tentaclePath = Path()
}

private class OceanEngine {
    val rng = Random(20261299)

    val fishList = listOf(
        OceanFishAgent(
            OceanFishConfig(
                startXFrac = 0.66f, startYFrac = 0.11f,
                homeXFrac = 0.56f, homeYFrac = 0.12f,
                homeRadiusXFrac = 0.34f, homeRadiusYFrac = 0.10f,
                startHeading = 2.95f, lengthDp = 56f, widthRatio = 0.30f,
                depth = 0.96f, baseSpeedDp = 31f, swimFreqMul = 1.0f,
                phaseOffset = 0.2f,
                bodyTint = Color(0xFFBDF7FF), glowTint = Color(0xFF38BDF8),
                seed = 1,
            ),
        ),
        OceanFishAgent(
            OceanFishConfig(
                startXFrac = 0.22f, startYFrac = 0.36f,
                homeXFrac = 0.26f, homeYFrac = 0.36f,
                homeRadiusXFrac = 0.26f, homeRadiusYFrac = 0.15f,
                startHeading = 0.35f, lengthDp = 50f, widthRatio = 0.31f,
                depth = 0.88f, baseSpeedDp = 28f, swimFreqMul = 1.06f,
                phaseOffset = 1.9f,
                bodyTint = Color(0xFF93E5FF), glowTint = Color(0xFF22D3EE),
                seed = 2,
            ),
        ),
        OceanFishAgent(
            OceanFishConfig(
                startXFrac = 0.82f, startYFrac = 0.44f,
                homeXFrac = 0.74f, homeYFrac = 0.43f,
                homeRadiusXFrac = 0.24f, homeRadiusYFrac = 0.15f,
                startHeading = 2.58f, lengthDp = 44f, widthRatio = 0.29f,
                depth = 0.80f, baseSpeedDp = 26f, swimFreqMul = 1.12f,
                phaseOffset = 3.4f,
                bodyTint = Color(0xFFA5D8FF), glowTint = Color(0xFF60A5FA),
                seed = 3,
            ),
        ),
        OceanFishAgent(
            OceanFishConfig(
                startXFrac = 0.26f, startYFrac = 0.68f,
                homeXFrac = 0.30f, homeYFrac = 0.66f,
                homeRadiusXFrac = 0.28f, homeRadiusYFrac = 0.14f,
                startHeading = -0.28f, lengthDp = 48f, widthRatio = 0.30f,
                depth = 0.72f, baseSpeedDp = 24f, swimFreqMul = 0.94f,
                phaseOffset = 4.7f,
                bodyTint = Color(0xFF99F6E4), glowTint = Color(0xFF2DD4BF),
                seed = 4,
            ),
        ),
        OceanFishAgent(
            OceanFishConfig(
                startXFrac = 0.74f, startYFrac = 0.78f,
                homeXFrac = 0.68f, homeYFrac = 0.78f,
                homeRadiusXFrac = 0.26f, homeRadiusYFrac = 0.12f,
                startHeading = -2.42f, lengthDp = 40f, widthRatio = 0.28f,
                depth = 0.62f, baseSpeedDp = 22f, swimFreqMul = 0.90f,
                phaseOffset = 5.5f,
                bodyTint = Color(0xFFBFDBFE), glowTint = Color(0xFF38BDF8),
                seed = 5,
            ),
        ),
    ).sortedBy { it.config.depth }

    val jellyfishList = listOf(
        JellyfishAgent(
            startXFrac = 0.88f, startYFrac = 0.22f, homeXFrac = 0.86f,
            scaleDp = 24f, depth = 0.92f, tint = Color(0xFF8EEAFF),
            phaseOffset = 0.6f, driftSpeedDp = 12f,
        ),
        JellyfishAgent(
            startXFrac = 0.12f, startYFrac = 0.54f, homeXFrac = 0.14f,
            scaleDp = 18f, depth = 0.74f, tint = Color(0xFFA5D8FF),
            phaseOffset = 3.1f, driftSpeedDp = 9.5f,
        ),
    )

    val shrimpList = listOf(
        ShrimpAgent(
            startXFrac = 0.78f, startYFrac = 0.84f, startFacingRight = false,
            scaleDp = 1.05f, depth = 0.85f, speedDp = 19f, phaseOffset = 0.8f,
        ),
        ShrimpAgent(
            startXFrac = 0.24f, startYFrac = 0.90f, startFacingRight = true,
            scaleDp = 0.82f, depth = 0.68f, speedDp = 16f, phaseOffset = 2.7f,
        ),
    )

    val ripples = Array(16) { OceanRipple() }
    val bubbles = Array(48) { OceanBubble() }
    private var rippleCursor = 0
    private var bubbleCursor = 0

    var simTime = 0f
    var width = 0f
    var height = 0f
    var density = 1f

    private var ambientRippleTimer = 2.1f
    private var ambientBubbleTimer = 0.48f

    val deepShadows = listOf(
        DeepRidgeShadow(0.14f, 0.92f, 0.28f, 0.12f, -12f, Color(0xFF010711), 0.42f),
        DeepRidgeShadow(0.84f, 0.94f, 0.30f, 0.13f, 14f, Color(0xFF010812), 0.44f),
        DeepRidgeShadow(0.50f, 0.96f, 0.34f, 0.11f, -4f, Color(0xFF020B18), 0.36f),
        DeepRidgeShadow(0.06f, 0.64f, 0.16f, 0.14f, 18f, Color(0xFF020D1B), 0.24f),
        DeepRidgeShadow(0.94f, 0.58f, 0.18f, 0.14f, -16f, Color(0xFF020D1B), 0.24f),
    )

    val plankton = List(34) { idx ->
        val r = Random(9100 + idx * 79)
        OceanPlankton(
            xFrac = r.nextFloat(),
            yFrac = r.nextFloat(),
            radiusDp = 0.85f + r.nextFloat() * 1.65f,
            driftAmpX = 10f + r.nextFloat() * 18f,
            driftAmpY = 12f + r.nextFloat() * 24f,
            freqX = 0.15f + r.nextFloat() * 0.22f,
            freqY = 0.12f + r.nextFloat() * 0.20f,
            phase = r.nextFloat() * (2f * PI).toFloat(),
            alpha = 0.16f + r.nextFloat() * 0.30f,
            tint = when (idx % 3) {
                0 -> Color(0xFFB5F2FF)
                1 -> Color(0xFF93C5FD)
                else -> Color(0xFF99F6E4)
            },
        )
    }

    fun ensureSize(w: Float, h: Float, d: Float) {
        if (w <= 0f || h <= 0f) return
        val changed = abs(w - width) > 2f || abs(h - height) > 2f
        width = w
        height = h
        density = d
        for (fish in fishList) {
            if (!fish.initialized || changed) fish.reset(w, h, d)
        }
        for (jelly in jellyfishList) {
            if (!jelly.initialized || changed) jelly.reset(w, h)
        }
        for (shrimp in shrimpList) {
            if (!shrimp.initialized || changed) shrimp.reset(w, h)
        }
    }

    fun spawnRipple(
        x: Float,
        y: Float,
        maxRadiusDp: Float = 116f,
        duration: Float = 2.6f,
        isAmbient: Boolean = false,
        isCreatureTap: Boolean = false,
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
        r.isCreatureTap = isCreatureTap
    }

    fun spawnBubble(x: Float, y: Float, isTouch: Boolean) {
        val b = bubbles[bubbleCursor]
        bubbleCursor = (bubbleCursor + 1) % bubbles.size
        b.active = true
        b.x = x
        b.baseX = x
        b.y = y
        b.age = 0f
        b.isTouch = isTouch
        if (isTouch) {
            b.radius = (1.3f + rng.nextFloat() * 2.3f) * density
            b.duration = 0.9f + rng.nextFloat() * 1.25f
            b.riseSpeed = (30f + rng.nextFloat() * 44f) * density
            b.wobbleAmp = (4f + rng.nextFloat() * 8f) * density
            b.wobbleFreq = 3.2f + rng.nextFloat() * 2.8f
        } else {
            b.radius = (1.0f + rng.nextFloat() * 1.9f) * density
            b.duration = 2.8f + rng.nextFloat() * 3.8f
            b.riseSpeed = (18f + rng.nextFloat() * 24f) * density
            b.wobbleAmp = (5f + rng.nextFloat() * 11f) * density
            b.wobbleFreq = 1.2f + rng.nextFloat() * 1.3f
        }
        b.phase = rng.nextFloat() * (2f * PI).toFloat()
    }

    fun handleTap(pos: Offset) {
        if (width <= 0f || height <= 0f) return

        // 1. Direct tap on jellyfish
        var tappedAny = false
        for (jelly in jellyfishList) {
            val hitR = jelly.scaleDp * density * 1.45f + 16f * density
            val d = hypot(pos.x - jelly.x, pos.y - jelly.y)
            if (d <= hitR) {
                tappedAny = true
                jelly.startleTimer = 1.0f
                val pushX = if (d > 1f) (jelly.x - pos.x) / d else (if (rng.nextBoolean()) 1f else -1f)
                jelly.vx = pushX * 36f * density
                jelly.vy = -48f * density
                spawnRipple(jelly.x, jelly.y, maxRadiusDp = 64f, duration = 1.85f, isCreatureTap = true)
                repeat(5) {
                    spawnBubble(
                        jelly.x + (rng.nextFloat() - 0.5f) * 20f * density,
                        jelly.y + rng.nextFloat() * 14f * density,
                        isTouch = true,
                    )
                }
                break
            }
        }

        // 2. Direct tap on shrimp
        if (!tappedAny) {
            for (shrimp in shrimpList) {
                val hitR = 26f * density * shrimp.scaleDp + 14f * density
                if (hypot(pos.x - shrimp.x, pos.y - shrimp.y) <= hitR) {
                    tappedAny = true
                    shrimp.facingRight = !shrimp.facingRight
                    shrimp.dartTimer = 1.6f
                    shrimp.startleTimer = 1.0f
                    spawnRipple(shrimp.x, shrimp.y, maxRadiusDp = 58f, duration = 1.65f, isCreatureTap = true)
                    repeat(5) {
                        spawnBubble(
                            shrimp.x + (rng.nextFloat() - 0.5f) * 18f * density,
                            shrimp.y + (rng.nextFloat() - 0.5f) * 10f * density,
                            isTouch = true,
                        )
                    }
                    break
                }
            }
        }

        // 3. Direct tap on fish
        var tappedFish: OceanFishAgent? = null
        if (!tappedAny) {
            for (i in fishList.indices.reversed()) {
                val fish = fishList[i]
                val hitR = fish.halfWidthPx(density) * 2.4f + 16f * density
                if (fish.distanceToPoint(pos.x, pos.y) <= hitR) {
                    tappedFish = fish
                    tappedAny = true
                    spawnRipple(fish.x, fish.y, maxRadiusDp = 62f, duration = 1.7f, isCreatureTap = true)
                    repeat(6) {
                        val a = rng.nextFloat() * (2f * PI).toFloat()
                        val dist = rng.nextFloat() * 16f * density
                        spawnBubble(fish.spineX[2] + cos(a) * dist, fish.spineY[2] + sin(a) * dist, isTouch = true)
                    }
                    val turnSign = if (rng.nextBoolean()) 1f else -1f
                    fish.targetHeading = normalizeAngle(fish.heading + (1.7f + rng.nextFloat() * 0.9f) * turnSign)
                    fish.fleeTimer = 2.0f
                    fish.startleTimer = 1.0f
                    fish.targetSpeed = fish.config.baseSpeedDp * density * 2.55f
                    fish.wanderTimer = 2.4f + rng.nextFloat() * 2.0f
                    fish.wanderX = (fish.x + cos(fish.targetHeading) * 240f * density).coerceIn(width * 0.1f, width * 0.9f)
                    fish.wanderY = (fish.y + sin(fish.targetHeading) * 240f * density).coerceIn(height * 0.08f, height * 0.92f)
                    break
                }
            }
        }

        // 4. Water tap ripple + bubbles
        if (!tappedAny) {
            spawnRipple(pos.x, pos.y, maxRadiusDp = 118f, duration = 2.65f)
            val count = 5 + rng.nextInt(4)
            repeat(count) {
                val a = rng.nextFloat() * (2f * PI).toFloat()
                val dist = (4f + rng.nextFloat() * 22f) * density
                spawnBubble(pos.x + cos(a) * dist, pos.y + sin(a) * dist, isTouch = true)
            }
        } else if (tappedFish != null && hypot(pos.x - tappedFish.x, pos.y - tappedFish.y) > 14f * density) {
            spawnRipple(pos.x, pos.y, maxRadiusDp = 82f, duration = 2.0f)
        }

        // 5. Gently scatter nearby fish away from touch pressure wave
        val scareRadius = 210f * density
        for (fish in fishList) {
            if (fish === tappedFish) continue
            val dx = fish.x - pos.x
            val dy = fish.y - pos.y
            val dist = hypot(dx, dy)
            if (dist < scareRadius && dist > 1f) {
                val strength = (1f - dist / scareRadius).coerceIn(0f, 1f)
                val away = atan2(dy, dx) + (rng.nextFloat() - 0.5f) * 0.5f
                fish.targetHeading = normalizeAngle(away)
                fish.fleeTimer = max(fish.fleeTimer, 1.0f + strength * 1.25f)
                fish.startleTimer = max(fish.startleTimer, 0.35f + strength * 0.45f)
                fish.targetSpeed = max(fish.targetSpeed, fish.config.baseSpeedDp * density * (1.35f + strength * 1.2f))
                fish.wanderTimer = 2.2f + rng.nextFloat() * 1.8f
                fish.wanderX = (fish.x + cos(fish.targetHeading) * 220f * density).coerceIn(width * 0.1f, width * 0.9f)
                fish.wanderY = (fish.y + sin(fish.targetHeading) * 220f * density).coerceIn(height * 0.08f, height * 0.92f)
            }
        }
    }

    fun step(dtRaw: Float) {
        if (width <= 0f || height <= 0f) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        simTime += dt
        if (simTime > 10000f) simTime -= 10000f

        // Ripples
        for (r in ripples) {
            if (!r.active) continue
            r.age += dt
            if (r.age >= r.duration) r.active = false
        }
        ambientRippleTimer -= dt
        if (ambientRippleTimer <= 0f) {
            ambientRippleTimer = 3.5f + rng.nextFloat() * 4.0f
            spawnRipple(
                x = width * (0.12f + rng.nextFloat() * 0.76f),
                y = height * (0.08f + rng.nextFloat() * 0.82f),
                maxRadiusDp = 58f + rng.nextFloat() * 34f,
                duration = 3.3f,
                isAmbient = true,
            )
        }

        // Bubbles
        for (b in bubbles) {
            if (!b.active) continue
            b.age += dt
            if (b.age >= b.duration) {
                b.active = false
                continue
            }
            b.y -= b.riseSpeed * dt
            b.x = b.baseX + sin(b.age * b.wobbleFreq + b.phase) * b.wobbleAmp
        }
        ambientBubbleTimer -= dt
        if (ambientBubbleTimer <= 0f) {
            ambientBubbleTimer = 0.55f + rng.nextFloat() * 0.95f
            spawnBubble(
                x = width * (0.06f + rng.nextFloat() * 0.88f),
                y = height * (0.30f + rng.nextFloat() * 0.68f),
                isTouch = false,
            )
        }

        // Fish steering & articulated spine update
        val marginX = 44f * density
        val marginY = 56f * density
        val sepRadius = 104f * density

        for (i in fishList.indices) {
            val fish = fishList[i]
            if (fish.startleTimer > 0f) fish.startleTimer = (fish.startleTimer - dt * 1.4f).coerceAtLeast(0f)
            if (fish.fleeTimer > 0f) fish.fleeTimer = (fish.fleeTimer - dt).coerceAtLeast(0f)

            fish.glideTimer -= dt
            if (fish.glideTimer <= 0f) {
                fish.glideTimer = 2.0f + rng.nextFloat() * 3.2f
                fish.cruiseMultiplier = 0.65f + rng.nextFloat() * 0.68f
            }

            fish.wanderTimer -= dt
            if (fish.wanderTimer <= 0f || hypot(fish.wanderX - fish.x, fish.wanderY - fish.y) < 52f * density) {
                fish.wanderTimer = 3.0f + rng.nextFloat() * 4.0f
                val cfg = fish.config
                val tx = cfg.homeXFrac + (rng.nextFloat() * 2f - 1f) * cfg.homeRadiusXFrac
                val ty = cfg.homeYFrac + (rng.nextFloat() * 2f - 1f) * cfg.homeRadiusYFrac
                fish.wanderX = (width * tx).coerceIn(width * 0.08f, width * 0.92f)
                fish.wanderY = (height * ty).coerceIn(height * 0.06f, height * 0.92f)
            }

            var steerX = 0f
            var steerY = 0f
            if (fish.fleeTimer <= 0.2f) {
                val wx = fish.wanderX - fish.x
                val wy = fish.wanderY - fish.y
                val wLen = max(hypot(wx, wy), 1f)
                steerX += wx / wLen
                steerY += wy / wLen
            } else {
                steerX += cos(fish.targetHeading) * 1.45f
                steerY += sin(fish.targetHeading) * 1.45f
            }

            if (fish.x < marginX) steerX += ((marginX - fish.x) / marginX) * 2.6f
            if (fish.x > width - marginX) steerX -= ((fish.x - (width - marginX)) / marginX) * 2.6f
            if (fish.y < marginY) steerY += ((marginY - fish.y) / marginY) * 2.6f
            if (fish.y > height - marginY) steerY -= ((fish.y - (height - marginY)) / marginY) * 2.6f

            for (j in fishList.indices) {
                if (i == j) continue
                val other = fishList[j]
                val dx = fish.x - other.x
                val dy = fish.y - other.y
                val d = hypot(dx, dy)
                if (d < sepRadius && d > 1f) {
                    val push = (1f - d / sepRadius) * 1.6f
                    steerX += (dx / d) * push
                    steerY += (dy / d) * push
                }
            }

            val meander = sin(simTime * 0.56f + fish.config.phaseOffset * 1.8f) * 0.24f
            val desired = normalizeAngle(atan2(steerY, steerX) + meander)
            val diff = normalizeAngle(desired - fish.heading)

            val maxTurn = if (fish.fleeTimer > 0f) 4.6f else 1.75f
            val turnTarget = (diff * (if (fish.fleeTimer > 0f) 5.0f else 2.2f)).coerceIn(-maxTurn, maxTurn)
            fish.angularVel += (turnTarget - fish.angularVel) * (dt * (if (fish.fleeTimer > 0f) 6.5f else 3.4f)).coerceIn(0f, 1f)
            fish.heading = normalizeAngle(fish.heading + fish.angularVel * dt)

            val turnSlowdown = 1f - (abs(diff) / PI.toFloat()).coerceIn(0f, 0.5f) * 0.4f
            if (fish.fleeTimer <= 0f) {
                fish.targetSpeed = fish.config.baseSpeedDp * density * fish.cruiseMultiplier * turnSlowdown
            }
            fish.speed += (fish.targetSpeed - fish.speed) * (dt * (if (fish.fleeTimer > 0f) 4.8f else 2.0f)).coerceIn(0f, 1f)

            fish.x = (fish.x + cos(fish.heading) * fish.speed * dt).coerceIn(-16f * density, width + 16f * density)
            fish.y = (fish.y + sin(fish.heading) * fish.speed * dt).coerceIn(-16f * density, height + 16f * density)

            val speedRatio = (fish.speed / max(fish.config.baseSpeedDp * density, 1f)).coerceIn(0.45f, 3.0f)
            fish.swimPhase += dt * (4.8f + speedRatio * 3.4f) * fish.config.swimFreqMul
            fish.finPhase += dt * (3.0f + speedRatio * 1.5f)

            val segLen = fish.bodyLengthPx(density) * fish.segLenFactor
            fish.spineX[0] = fish.x
            fish.spineY[0] = fish.y
            for (s in 1 until OceanFishAgent.SPINE_COUNT) {
                val dx = fish.spineX[s] - fish.spineX[s - 1]
                val dy = fish.spineY[s] - fish.spineY[s - 1]
                val dist = max(sqrt(dx * dx + dy * dy), 0.0001f)
                fish.spineX[s] = fish.spineX[s - 1] + (dx / dist) * segLen
                fish.spineY[s] = fish.spineY[s - 1] + (dy / dist) * segLen
            }
        }

        // Jellyfish pulsing ascent & gentle sideways drift
        for (jelly in jellyfishList) {
            if (jelly.startleTimer > 0f) jelly.startleTimer = (jelly.startleTimer - dt * 1.25f).coerceAtLeast(0f)
            val pulseFreq = if (jelly.startleTimer > 0f) 4.2f else 1.55f
            jelly.pulsePhase += dt * pulseFreq
            val thrust = max(0f, sin(jelly.pulsePhase))
            val targetVy = -(jelly.driftSpeedDp * (0.45f + thrust * 1.15f)) * density
            val targetVx = sin(simTime * 0.34f + jelly.phaseOffset) * 14f * density +
                ((width * jelly.homeXFrac - jelly.x) * 0.14f)

            jelly.vx += (targetVx - jelly.vx) * (dt * 2.2f).coerceIn(0f, 1f)
            jelly.vy += (targetVy - jelly.vy) * (dt * 2.6f).coerceIn(0f, 1f)

            jelly.x += jelly.vx * dt
            jelly.y += jelly.vy * dt
            if (jelly.y < -jelly.scaleDp * 3.2f * density) {
                jelly.y = height + jelly.scaleDp * 2.5f * density
                jelly.x = width * (jelly.homeXFrac + (rng.nextFloat() - 0.5f) * 0.14f).coerceIn(0.08f, 0.92f)
            }
            jelly.x = jelly.x.coerceIn(width * 0.06f, width * 0.94f)
        }

        // Shrimp calm gliding & dart response
        for (shrimp in shrimpList) {
            if (shrimp.startleTimer > 0f) shrimp.startleTimer = (shrimp.startleTimer - dt * 1.4f).coerceAtLeast(0f)
            if (shrimp.dartTimer > 0f) shrimp.dartTimer = (shrimp.dartTimer - dt).coerceAtLeast(0f)
            val mult = if (shrimp.dartTimer > 0f) 2.8f else 1.0f
            shrimp.phase += dt * 3.2f * mult
            val dir = if (shrimp.facingRight) 1f else -1f
            shrimp.x += dir * shrimp.speedDp * mult * density * dt
            shrimp.y += sin(simTime * 1.1f + shrimp.phaseOffset) * 5.5f * density * dt

            if (shrimp.facingRight && shrimp.x > width + 36f * density) shrimp.x = -36f * density
            if (!shrimp.facingRight && shrimp.x < -36f * density) shrimp.x = width + 36f * density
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
// Main Composable: Calm Living Deep Ocean Background
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Full-screen calm deep-ocean living aquarium background for the "Laut" theme.
 * - GPU AGSL ocean depth, soft volumetric god-rays & undulating caustics (API 33+)
 *   with smooth Canvas fallback (API 26–32).
 * - Articulated curving glowing fish, pulsing jellyfish, and gliding shrimp with
 *   natural depth layering & interactive flee/turn/pulse reactions.
 * - Multi-layer concentric touch ripples, delicate micro-bubbles & twinkling plankton.
 * - Lifecycle-aware `withFrameNanos` loop that stops cleanly in background.
 */
@Composable
fun LautAnimatedBackground(
    modifier: Modifier = Modifier,
    showCreatures: Boolean = true,
    touchController: LautOceanTouchController? = null,
) {
    val engine = remember { OceanEngine() }
    val scratch = remember { OceanRenderScratch() }
    val oceanShader = rememberOceanShaderHolder(LAUT_OCEAN_SHADER_SRC)
    val lifecycleOwner = LocalLifecycleOwner.current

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
            @Suppress("UNUSED_EXPRESSION")
            frameTick

            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            engine.ensureSize(w, h, density)
            val t = engine.simTime

            // 1. Deep ocean base + soft volumetric god-rays + undulating caustics
            drawOceanWaterBase(w, h, t, oceanShader)

            // 2. Soft distant deep-sea ridge shadows
            drawDeepRidgeShadows(engine, w, h)

            // 3. Drifting twinkling bioluminescent plankton
            drawOceanPlankton(engine, w, h, t, density)

            // 4. Living ocean creatures (fish, shrimp, jellyfish)
            if (showCreatures) {
                for (fish in engine.fishList) {
                    drawLivingOceanFish(fish, density, scratch)
                }
                for (shrimp in engine.shrimpList) {
                    drawLivingShrimp(shrimp, density, scratch)
                }
                for (jelly in engine.jellyfishList) {
                    drawLivingJellyfish(jelly, density, scratch)
                }
            }

            // 5. Delicate rising micro-bubbles
            drawOceanBubbles(engine, density)

            // 6. Interactive & ambient multi-layer ripples
            drawOceanRipples(engine, density)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Water Base & Ambient Layers
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawOceanWaterBase(
    w: Float,
    h: Float,
    timeSec: Float,
    shaderHolder: Any?,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shaderHolder is OceanShaderHolder) {
        shaderHolder.shader.setFloatUniform("uSize", w, h)
        shaderHolder.shader.setFloatUniform("uTime", timeSec)
        drawRect(brush = shaderHolder.brush, size = size)
        return
    }

    // Fallback for API 26–32: deep ocean layered radial glows & soft caustics (no rigid stripes)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0B355B),
                Color(0xFF061E38),
                Color(0xFF041427),
                Color(0xFF020B17),
            ),
        ),
        size = size,
    )

    val g1x = w * (0.56f + sin(timeSec * 0.08f) * 0.16f)
    val g1y = h * (0.18f + cos(timeSec * 0.06f) * 0.06f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF1D6E9E).copy(alpha = 0.28f),
                Color(0xFF0B3F66).copy(alpha = 0.10f),
                Color.Transparent,
            ),
            center = Offset(g1x, g1y),
            radius = max(w, h) * 0.56f,
        ),
        center = Offset(g1x, g1y),
        radius = max(w, h) * 0.56f,
    )

    for (i in 0 until 6) {
        val phase = i * 1.24f
        val cx = w * (0.16f + (i % 3) * 0.34f + sin(timeSec * (0.10f + i * 0.014f) + phase) * 0.11f)
        val cy = h * (0.12f + (i / 3) * 0.32f + cos(timeSec * (0.08f + i * 0.011f) + phase * 1.3f) * 0.08f)
        val rad = min(w, h) * (0.22f + (i % 2) * 0.07f)
        val pulse = 0.65f + 0.35f * sin(timeSec * 0.40f + phase * 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF7DD3FC).copy(alpha = 0.055f * pulse),
                    Color(0xFF38BDF8).copy(alpha = 0.020f * pulse),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = rad,
            ),
            center = Offset(cx, cy),
            radius = rad,
        )
    }
}

private fun DrawScope.drawDeepRidgeShadows(engine: OceanEngine, w: Float, h: Float) {
    for ((xFrac, yFrac, rxFrac, ryFrac, rotationDeg, color, alpha) in engine.deepShadows) {
        val cx = w * xFrac
        val cy = h * yFrac
        val rx = w * rxFrac
        val ry = h * ryFrac
        rotate(rotationDeg, pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = max(rx, ry),
                ),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
            )
        }
    }
}

private fun DrawScope.drawOceanPlankton(
    engine: OceanEngine,
    w: Float,
    h: Float,
    timeSec: Float,
    density: Float,
) {
    for (p in engine.plankton) {
        val dx = sin(timeSec * p.freqX + p.phase) * p.driftAmpX * density
        val dy = cos(timeSec * p.freqY + p.phase * 1.25f) * p.driftAmpY * density
        val px = ((p.xFrac * w + dx) % w + w) % w
        val py = ((p.yFrac * h + dy) % h + h) % h
        val twinkle = 0.45f + 0.55f * (0.5f + 0.5f * sin(timeSec * 1.05f + p.phase * 2.2f))
        drawCircle(
            color = p.tint.copy(alpha = p.alpha * twinkle),
            radius = p.radiusDp * density * (0.8f + twinkle * 0.35f),
            center = Offset(px, py),
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Articulated Living Ocean Creatures
// ─────────────────────────────────────────────────────────────────────────────

private fun oceanFishProfileWidth(t: Float): Float = when {
    t < 0.12f -> sin((t / 0.12f) * (PI.toFloat() * 0.5f)) * 0.65f + 0.08f
    t < 0.32f -> 0.73f + sin(((t - 0.12f) / 0.20f) * (PI.toFloat() * 0.5f)) * 0.27f
    t < 0.68f -> 1.0f - ((t - 0.32f) / 0.36f).pow(1.35f) * 0.48f
    else -> (0.52f - ((t - 0.68f) / 0.32f) * 0.38f).coerceAtLeast(0.14f)
}

private fun DrawScope.drawLivingOceanFish(
    fish: OceanFishAgent,
    density: Float,
    scratch: OceanRenderScratch,
) {
    val n = OceanFishAgent.SPINE_COUNT
    val bodyLen = fish.bodyLengthPx(density)
    val maxHalfW = fish.halfWidthPx(density)
    val depth = fish.config.depth
    val alpha = (0.62f + depth * 0.36f).coerceIn(0f, 1f)

    val cx = fish.bodyCx
    val cy = fish.bodyCy
    val tx = fish.tanX
    val ty = fish.tanY
    val lx = fish.leftX
    val ly = fish.leftY
    val rx = fish.rightX
    val ry = fish.rightY

    val speedBoost = (fish.speed / max(fish.config.baseSpeedDp * density, 1f)).coerceIn(0.6f, 2.5f)
    val waveAmp = maxHalfW * (0.30f + speedBoost * 0.18f)

    for (i in 0 until n) {
        val t = i.toFloat() / (n - 1)
        val dx: Float
        val dy: Float
        when (i) {
            0 -> {
                dx = fish.spineX[0] - fish.spineX[1]
                dy = fish.spineY[0] - fish.spineY[1]
            }
            n - 1 -> {
                dx = fish.spineX[n - 2] - fish.spineX[n - 1]
                dy = fish.spineY[n - 2] - fish.spineY[n - 1]
            }
            else -> {
                dx = fish.spineX[i - 1] - fish.spineX[i + 1]
                dy = fish.spineY[i - 1] - fish.spineY[i + 1]
            }
        }
        val d = max(sqrt(dx * dx + dy * dy), 0.0001f)
        val dirX = dx / d
        val dirY = dy / d
        tx[i] = dirX
        ty[i] = dirY
        val nx = -dirY

        val lateral = sin(fish.swimPhase - t * 4.1f) * waveAmp * (0.06f + t * t * 0.94f)
        cx[i] = fish.spineX[i] + nx * lateral
        cy[i] = fish.spineY[i] + dirX * lateral

        val hw = maxHalfW * oceanFishProfileWidth(t)
        lx[i] = cx[i] + nx * hw
        ly[i] = cy[i] + dirX * hw
        rx[i] = cx[i] - nx * hw
        ry[i] = cy[i] - dirX * hw
    }

    val bodyPath = scratch.bodyPath
    bodyPath.reset()
    bodyPath.moveTo(cx[0] + tx[0] * bodyLen * 0.06f, cy[0] + ty[0] * bodyLen * 0.06f)
    for (i in 0 until n - 1) {
        bodyPath.quadraticTo(lx[i], ly[i], (lx[i] + lx[i + 1]) * 0.5f, (ly[i] + ly[i + 1]) * 0.5f)
    }
    bodyPath.lineTo(cx[n - 1], cy[n - 1])
    for (i in n - 1 downTo 1) {
        bodyPath.quadraticTo(rx[i], ry[i], (rx[i] + rx[i - 1]) * 0.5f, (ry[i] + ry[i - 1]) * 0.5f)
    }
    bodyPath.close()

    // Soft bioluminescent aura halo (flares slightly when startled)
    val startle = fish.startleTimer
    val haloRadius = bodyLen * (0.62f + startle * 0.28f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                fish.config.glowTint.copy(alpha = (0.28f + startle * 0.22f) * alpha),
                fish.config.glowTint.copy(alpha = (0.09f + startle * 0.08f) * alpha),
                Color.Transparent,
            ),
            center = Offset(cx[3], cy[3]),
            radius = haloRadius,
        ),
        center = Offset(cx[3], cy[3]),
        radius = haloRadius,
    )

    // Soft depth shadow slightly beneath fish
    val shadowPath = scratch.shadowPath
    shadowPath.reset()
    shadowPath.addPath(bodyPath, Offset((4f + depth * 6f) * density, (6f + depth * 8f) * density))
    drawPath(shadowPath, Color(0xFF010711).copy(alpha = 0.20f * alpha))

    // Delicate pectoral fins fluttering along curved shoulders
    val finWave = sin(fish.finPhase) * 0.24f
    drawOceanPectoralFin(scratch.finPath, lx[2], ly[2], tx[2], ty[2], 1f, bodyLen * 0.30f, maxHalfW * 1.1f, finWave, fish.config.bodyTint, 0.48f * alpha)
    drawOceanPectoralFin(scratch.finPath, rx[2], ry[2], tx[2], ty[2], -1f, bodyLen * 0.30f, maxHalfW * 1.1f, -finWave, fish.config.bodyTint, 0.48f * alpha)

    // Flowing translucent forked tail fin
    drawOceanForkedTail(
        path = scratch.tailPath,
        baseX = cx[n - 1], baseY = cy[n - 1],
        dirX = tx[n - 1], dirY = ty[n - 1],
        tailLen = bodyLen * 0.38f,
        tailSpread = maxHalfW * 1.35f,
        sway = sin(fish.swimPhase - 4.4f) * maxHalfW * (0.45f + speedBoost * 0.22f),
        color = fish.config.bodyTint,
        alpha = 0.62f * alpha,
    )

    // Luminous fish body gradient from glowing aqua tail to pearl-white head
    drawPath(
        path = bodyPath,
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.94f * alpha), fish.config.bodyTint.copy(alpha = 0.78f * alpha), fish.config.glowTint.copy(alpha = 0.60f * alpha)),
            start = Offset(cx[0], cy[0]),
            end = Offset(cx[n - 1], cy[n - 1]),
        ),
    )

    // Tiny glossy eyes
    val eyeR = (maxHalfW * 0.16f).coerceAtLeast(1.1f * density)
    val eyeNx = -ty[1]
    val eyeNy = tx[1]
    drawCircle(Color(0xFF061A30).copy(alpha = 0.92f * alpha), eyeR, Offset(cx[1] + eyeNx * maxHalfW * 0.50f, cy[1] + eyeNy * maxHalfW * 0.50f))
    drawCircle(Color(0xFF061A30).copy(alpha = 0.92f * alpha), eyeR, Offset(cx[1] - eyeNx * maxHalfW * 0.50f, cy[1] - eyeNy * maxHalfW * 0.50f))
}

private fun DrawScope.drawOceanPectoralFin(
    path: Path,
    ax: Float,
    ay: Float,
    dirX: Float,
    dirY: Float,
    sideSign: Float,
    length: Float,
    width: Float,
    wave: Float,
    color: Color,
    alpha: Float,
) {
    val nx = -dirY * sideSign
    val ny = dirX * sideSign
    val tipX = ax + (nx * (0.94f + wave * 0.12f) - dirX * (0.34f - wave * 0.16f)) * length
    val tipY = ay + (ny * (0.94f + wave * 0.12f) - dirY * (0.34f - wave * 0.16f)) * length

    path.reset()
    path.moveTo(ax + dirX * width * 0.15f, ay + dirY * width * 0.15f)
    path.quadraticTo(ax + nx * length * 0.72f + dirX * width * 0.25f, ay + ny * length * 0.72f + dirY * width * 0.25f, tipX, tipY)
    path.quadraticTo(ax + nx * length * 0.52f - dirX * width * 0.75f, ay + ny * length * 0.52f - dirY * width * 0.75f, ax - dirX * width * 0.72f, ay - dirY * width * 0.72f)
    path.close()
    drawPath(path, color.copy(alpha = alpha))
}

private fun DrawScope.drawOceanForkedTail(
    path: Path,
    baseX: Float,
    baseY: Float,
    dirX: Float,
    dirY: Float,
    tailLen: Float,
    tailSpread: Float,
    sway: Float,
    color: Color,
    alpha: Float,
) {
    val bx = -dirX
    val by = -dirY
    val nx = -dirY

    val forkX = baseX + bx * tailLen * 0.45f + nx * sway * 0.55f
    val forkY = baseY + by * tailLen * 0.45f + dirX * sway * 0.55f
    val lTipX = baseX + bx * tailLen + nx * (tailSpread + sway)
    val lTipY = baseY + by * tailLen + dirX * (tailSpread + sway)
    val rTipX = baseX + bx * tailLen + nx * (-tailSpread + sway)
    val rTipY = baseY + by * tailLen + dirX * (-tailSpread + sway)

    path.reset()
    path.moveTo(baseX, baseY)
    path.quadraticTo(baseX + bx * tailLen * 0.45f + nx * (tailSpread * 0.75f + sway * 0.4f), baseY + by * tailLen * 0.45f + dirX * (tailSpread * 0.75f + sway * 0.4f), lTipX, lTipY)
    path.quadraticTo(forkX + nx * tailSpread * 0.22f, forkY + dirX * tailSpread * 0.22f, forkX, forkY)
    path.quadraticTo(forkX - nx * tailSpread * 0.22f, forkY - dirX * tailSpread * 0.22f, rTipX, rTipY)
    path.quadraticTo(baseX + bx * tailLen * 0.45f + nx * (-tailSpread * 0.75f + sway * 0.4f), baseY + by * tailLen * 0.45f + dirX * (-tailSpread * 0.75f + sway * 0.4f), baseX, baseY)
    path.close()
    drawPath(path, color.copy(alpha = alpha))
}

private fun DrawScope.drawLivingJellyfish(
    jelly: JellyfishAgent,
    density: Float,
    scratch: OceanRenderScratch,
) {
    val s = jelly.scaleDp * density
    val pulse = 1f + sin(jelly.pulsePhase) * 0.11f
    val bellW = s * 1.45f * pulse
    val bellH = s * 1.02f / pulse
    val alpha = (0.58f + jelly.depth * 0.36f).coerceIn(0f, 1f)
    val startle = jelly.startleTimer
    val cx = jelly.x
    val cy = jelly.y

    // Glowing halo (intensifies gently on tap)
    val haloR = s * (2.2f + startle * 0.9f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                jelly.tint.copy(alpha = (0.30f + startle * 0.24f) * alpha),
                Color(0xFF38BDF8).copy(alpha = 0.08f * alpha),
                Color.Transparent,
            ),
            center = Offset(cx, cy),
            radius = haloR,
        ),
        center = Offset(cx, cy),
        radius = haloR,
    )

    // Flowing trailing tentacles reacting to drift velocity
    val dragX = (-jelly.vx * 0.16f).coerceIn(-s * 0.8f, s * 0.8f)
    val tPath = scratch.tentaclePath
    for (i in 0 until 5) {
        val frac = (i - 2) / 2f
        val ox = frac * bellW * 0.34f
        val len = s * (if (i == 1 || i == 3) 1.95f else if (i == 2) 2.25f else 1.50f)
        val sway1 = sin(jelly.pulsePhase * 0.9f + i * 0.85f) * s * 0.28f + dragX * 0.45f
        val sway2 = cos(jelly.pulsePhase * 0.75f + i * 1.15f) * s * 0.36f + dragX
        tPath.reset()
        tPath.moveTo(cx + ox, cy + bellH * 0.14f)
        tPath.cubicTo(
            cx + ox + sway1, cy + len * 0.36f,
            cx + ox - sway1 * 0.6f + dragX * 0.5f, cy + len * 0.70f,
            cx + ox + sway2, cy + len,
        )
        drawPath(
            tPath,
            color = jelly.tint.copy(alpha = (if (i == 2) 0.52f else 0.38f) * alpha),
            style = Stroke(width = (if (i == 2) 1.25f else 0.9f) * density, cap = StrokeCap.Round),
        )
    }

    // Translucent layered dome bell
    val bell = scratch.bellPath
    bell.reset()
    bell.moveTo(cx - bellW * 0.5f, cy + bellH * 0.18f)
    bell.cubicTo(cx - bellW * 0.54f, cy - bellH * 0.98f, cx + bellW * 0.54f, cy - bellH * 0.98f, cx + bellW * 0.5f, cy + bellH * 0.18f)
    bell.quadraticTo(cx, cy - bellH * 0.08f, cx - bellW * 0.5f, cy + bellH * 0.18f)
    bell.close()

    drawPath(
        bell,
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.82f * alpha), jelly.tint.copy(alpha = 0.42f * alpha)),
            startY = cy - bellH,
            endY = cy + bellH * 0.25f,
        ),
    )
    drawPath(
        bell,
        color = Color.White.copy(alpha = 0.32f * alpha),
        style = Stroke(width = 0.9f * density),
    )
    // Specular bell highlight
    drawOval(
        color = Color.White.copy(alpha = 0.52f * alpha),
        topLeft = Offset(cx - bellW * 0.26f, cy - bellH * 0.54f),
        size = Size(bellW * 0.32f, bellH * 0.20f),
    )
}

private fun DrawScope.drawLivingShrimp(
    shrimp: ShrimpAgent,
    density: Float,
    scratch: OceanRenderScratch,
) {
    val scale = shrimp.scaleDp * density
    val sway = sin(shrimp.phase) * 2.4f * scale
    val alpha = (0.58f + shrimp.depth * 0.34f).coerceIn(0f, 1f)
    val startle = shrimp.startleTimer
    val center = Offset(shrimp.x, shrimp.y)
    val glowColor = Color(0xFF7DD3FC)
    val bodyColor = Color(0xFFE0F7FF)

    withTransform({
        if (!shrimp.facingRight) {
            scale(scaleX = -1f, scaleY = 1f, pivot = center)
        }
    }) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = (0.28f + startle * 0.22f) * alpha), Color.Transparent),
                center = center,
                radius = 22f * scale,
            ),
            radius = 22f * scale,
            center = center,
        )

        val ant = scratch.tentaclePath
        ant.reset()
        ant.moveTo(center.x + 9f * scale, center.y - 1.5f * scale)
        ant.quadraticTo(center.x + 17f * scale, center.y - 9f * scale + sway, center.x + 25f * scale, center.y - 6f * scale + sway * 1.3f)
        ant.moveTo(center.x + 9f * scale, center.y + 0.5f * scale)
        ant.quadraticTo(center.x + 16f * scale, center.y - 3f * scale + sway * 0.8f, center.x + 22f * scale, center.y + 1f * scale + sway)
        drawPath(ant, bodyColor.copy(alpha = 0.52f * alpha), style = Stroke(width = 0.9f * scale, cap = StrokeCap.Round))

        val tail = scratch.tailPath
        tail.reset()
        tail.moveTo(center.x - 10f * scale, center.y + 1.5f * scale)
        tail.lineTo(center.x - 17f * scale, center.y - 2.5f * scale + sway * 0.6f)
        tail.lineTo(center.x - 16f * scale, center.y + 4.5f * scale + sway * 0.6f)
        tail.close()
        drawPath(tail, bodyColor.copy(alpha = 0.60f * alpha))

        drawCircle(bodyColor.copy(alpha = 0.68f * alpha), 2.9f * scale, Offset(center.x - 8f * scale, center.y + 1.5f * scale))
        drawCircle(bodyColor.copy(alpha = 0.74f * alpha), 3.5f * scale, Offset(center.x - 3.5f * scale, center.y - 1.0f * scale))
        drawCircle(bodyColor.copy(alpha = 0.80f * alpha), 3.9f * scale, Offset(center.x + 1.5f * scale, center.y - 1.8f * scale))
        drawCircle(bodyColor.copy(alpha = 0.86f * alpha), 3.4f * scale, Offset(center.x + 6.5f * scale, center.y - 0.5f * scale))

        for (i in 0 until 4) {
            val lx = -4f + i * 3.3f
            val legSway = sin(shrimp.phase * 1.4f + i * 0.7f) * 1.4f * scale
            drawLine(
                color = bodyColor.copy(alpha = 0.44f * alpha),
                start = Offset(center.x + lx * scale, center.y + 2f * scale),
                end = Offset(center.x + (lx - 1.2f) * scale + legSway, center.y + 6.8f * scale),
                strokeWidth = 0.85f * scale,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(Color(0xFF061629).copy(alpha = alpha), 1.05f * scale, Offset(center.x + 8.0f * scale, center.y - 1.4f * scale))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Delicate Ocean Bubbles & Multi-Layer Ripples
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawOceanBubbles(engine: OceanEngine, density: Float) {
    for (b in engine.bubbles) {
        if (!b.active) continue
        val p = (b.age / b.duration).coerceIn(0f, 1f)
        val fadeIn = (p / 0.14f).coerceIn(0f, 1f)
        val fadeOut = ((1f - p) / 0.25f).coerceIn(0f, 1f)
        val alpha = fadeIn * fadeOut * (if (b.isTouch) 0.78f else 0.46f)
        val r = b.radius * (0.72f + p * 0.48f)

        drawCircle(Color(0xFFB5F2FF).copy(alpha = alpha * 0.10f), r, Offset(b.x, b.y))
        drawCircle(
            color = Color(0xFFD6F7FF).copy(alpha = alpha * 0.50f),
            radius = r,
            center = Offset(b.x, b.y),
            style = Stroke(width = (if (b.isTouch) 0.85f else 0.62f) * density),
        )
        drawCircle(Color.White.copy(alpha = alpha * 0.74f), r * 0.25f, Offset(b.x - r * 0.30f, b.y - r * 0.30f))
    }
}

private fun DrawScope.drawOceanRipples(engine: OceanEngine, density: Float) {
    for (r in engine.ripples) {
        if (!r.active) continue
        val raw = (r.age / r.duration).coerceIn(0f, 1f)
        val eased = 1f - (1f - raw).pow(2.35f)
        val fade = (1f - raw).pow(1.45f)
        val baseAlpha = (if (r.isAmbient) 0.22f else if (r.isCreatureTap) 0.72f else 0.66f) * fade
        val outerR = r.maxRadius * eased
        val center = Offset(r.x, r.y)

        if (outerR > 2f) {
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = baseAlpha * 0.34f),
                radius = outerR,
                center = center,
                style = Stroke(width = (if (r.isAmbient) 2.2f else 4.0f) * density * (1f - raw * 0.4f)),
            )
            drawCircle(
                color = Color(0xFFCCF2FF).copy(alpha = baseAlpha * 0.86f),
                radius = outerR,
                center = center,
                style = Stroke(width = (if (r.isAmbient) 1.0f else 1.6f) * density * (1f - raw * 0.35f)),
            )
        }
        if (raw > 0.11f) {
            val p2 = ((raw - 0.11f) / 0.89f).coerceIn(0f, 1f)
            val r2 = r.maxRadius * 0.74f * (1f - (1f - p2).pow(2.2f))
            drawCircle(
                color = Color(0xFF7DD3FC).copy(alpha = baseAlpha * 0.66f * (1f - p2 * 0.3f)),
                radius = r2,
                center = center,
                style = Stroke(width = (if (r.isAmbient) 0.8f else 1.3f) * density),
            )
        }
        if (!r.isAmbient && raw > 0.24f) {
            val p3 = ((raw - 0.24f) / 0.76f).coerceIn(0f, 1f)
            val r3 = r.maxRadius * 0.48f * (1f - (1f - p3).pow(2.0f))
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = baseAlpha * 0.46f * (1f - p3 * 0.35f)),
                radius = r3,
                center = center,
                style = Stroke(width = 1.0f * density),
            )
        }
        if (!r.isAmbient && raw < 0.22f) {
            val p0 = 1f - (raw / 0.22f)
            val flashR = 22f * density * (0.4f + raw * 2.5f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE0F7FF).copy(alpha = 0.42f * p0), Color(0xFF38BDF8).copy(alpha = 0.14f * p0), Color.Transparent),
                    center = center,
                    radius = flashR,
                ),
                center = center,
                radius = flashR,
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Matching Deep-Ocean Card Backgrounds (Saldo & Nominal) — Lifecycle-Aware
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun LautSaldoCardBackground(modifier: Modifier = Modifier) {
    val cardShader = rememberOceanShaderHolder(LAUT_CARD_SHADER_SRC)
    val lifecycleOwner = LocalLifecycleOwner.current
    val scratch = remember { OceanRenderScratch() }
    var elapsedMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        val dtMs = ((now - last) / 1_000_000L).coerceIn(0L, 50L)
                        elapsedMs = (elapsedMs + dtMs) % 600_000L
                    }
                    last = now
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = elapsedMs / 1000f
        val dpScale = (h / 220f).coerceIn(0.6f, 3.0f)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && cardShader is OceanShaderHolder) {
            cardShader.shader.setFloatUniform("uSize", w, h)
            cardShader.shader.setFloatUniform("uTime", t)
            cardShader.shader.setFloatUniform("uIsPalung", 0f)
            drawRect(brush = cardShader.brush, size = size)
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E2C4D), Color(0xFF071B31), Color(0xFF04101F)),
                ),
                size = size,
            )
            val gx = w * (0.65f + sin(t * 0.22f) * 0.16f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2274A5).copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(gx, h * 0.35f),
                    radius = w * 0.55f,
                ),
                center = Offset(gx, h * 0.35f),
                radius = w * 0.55f,
            )
        }

        // Delicate twinkling dust specks
        for (i in 0 until 7) {
            val sx = ((0.14f + i * 0.13f) + sin(t * 0.28f + i) * 0.03f) * w
            val sy = (0.20f + ((i * 0.37f) % 0.62f) + cos(t * 0.24f + i * 1.4f) * 0.04f) * h
            val tw = 0.25f + 0.55f * (0.5f + 0.5f * sin(t * 1.1f + i * 1.9f))
            drawCircle(Color(0xFFB5F2FF).copy(alpha = tw), (1.1f + (i % 2) * 0.5f) * dpScale, Offset(sx, sy))
        }

        // Calm rising micro-bubbles inside card
        for (i in 0 until 6) {
            val p = ((t * (0.075f + (i % 3) * 0.015f) + i * 0.19f) % 1f)
            val bx = (0.16f + i * 0.14f) * w + sin(p * 12f + i) * 7f * dpScale
            val by = h + 8f * dpScale - p * (h + 18f * dpScale)
            val a = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.44f
            val r = (1.6f + (i % 3) * 0.8f) * dpScale
            drawCircle(Color(0xFFD6F7FF).copy(alpha = a), r, Offset(bx, by), style = Stroke(width = 0.7f * dpScale))
            drawCircle(Color.White.copy(alpha = a * 1.2f), r * 0.24f, Offset(bx - r * 0.3f, by - r * 0.3f))
        }

        // Graceful glowing companion fish gliding smoothly across card
        val p1 = (t * 0.045f + 0.16f) % 1f
        drawCardOceanFish(Offset((1.14f - p1 * 1.28f) * w, h * 0.40f + sin(p1 * 2f * PI.toFloat() * 1.5f) * h * 0.06f), 0.92f * dpScale, false, t * 4.5f, Color(0xFFA6F3FF), scratch)
        val p2 = (t * 0.045f + 0.09f) % 1f
        drawCardOceanFish(Offset((1.14f - p2 * 1.28f) * w, h * 0.48f + sin(p2 * 2f * PI.toFloat() * 1.5f + 0.9f) * h * 0.05f), 0.68f * dpScale, false, t * 5.0f + 1.1f, Color(0xFF7CE8FF), scratch)
        val p3 = (t * 0.036f + 0.54f) % 1f
        drawCardOceanFish(Offset((-0.14f + p3 * 1.28f) * w, h * 0.28f + cos(p3 * 2f * PI.toFloat() * 1.3f) * h * 0.05f), 0.60f * dpScale, true, t * 4.1f + 2.2f, Color(0xFF93C5FD), scratch)

        // Tiny glowing jellyfish drifting calmly upward inside the card
        val jp = (t * 0.030f + 0.38f) % 1f
        val jx = w * 0.80f + sin(jp * 2f * PI.toFloat() * 1.5f) * w * 0.08f
        val jy = h * 1.10f - jp * (h * 1.28f)
        drawCardTinyJelly(Offset(jx, jy), 0.58f * dpScale, t * 2.2f, scratch)
    }
}

@Composable
fun LautNominalCardBackground(
    style: LautNominalStyle,
    modifier: Modifier = Modifier,
) {
    val cardShader = rememberOceanShaderHolder(LAUT_CARD_SHADER_SRC)
    val lifecycleOwner = LocalLifecycleOwner.current
    val scratch = remember { OceanRenderScratch() }
    var elapsedMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        val dtMs = ((now - last) / 1_000_000L).coerceIn(0L, 50L)
                        elapsedMs = (elapsedMs + dtMs) % 600_000L
                    }
                    last = now
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = elapsedMs / 1000f
        val dpScale = (h / 126f).coerceIn(0.6f, 2.8f)
        val isPalung = style == LautNominalStyle.PALUNG

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && cardShader is OceanShaderHolder) {
            cardShader.shader.setFloatUniform("uSize", w, h)
            cardShader.shader.setFloatUniform("uTime", t)
            cardShader.shader.setFloatUniform("uIsPalung", if (isPalung) 1f else 0f)
            drawRect(brush = cardShader.brush, size = size)
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (isPalung) {
                        listOf(Color(0xFF0A2240), Color(0xFF040E1D), Color(0xFF020710))
                    } else {
                        listOf(Color(0xFF0E3254), Color(0xFF071E36), Color(0xFF04101F))
                    },
                ),
                size = size,
            )
        }

        // Calm rising micro-bubbles
        for (i in 0 until 4) {
            val p = ((t * (0.08f + (i % 2) * 0.02f) + i * 0.27f) % 1f)
            val bx = (0.20f + i * 0.22f) * w + sin(p * 10f + i) * 5f * dpScale
            val by = h + 6f * dpScale - p * (h + 14f * dpScale)
            val a = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.42f
            val r = (1.4f + (i % 2) * 0.7f) * dpScale
            drawCircle(Color(0xFFD6F7FF).copy(alpha = a), r, Offset(bx, by), style = Stroke(width = 0.65f * dpScale))
        }

        if (isPalung) {
            val jp = (t * 0.042f + 0.25f) % 1f
            drawCardTinyJelly(Offset(w * 0.80f + sin(jp * 8f) * 14f * dpScale, h * 1.15f - jp * (h * 1.35f)), 0.50f * dpScale, t * 2.1f, scratch)
            val fT = (t * 0.038f + 0.62f) % 1f
            drawCardOceanFish(Offset((1.14f - fT * 1.28f) * w, h * 0.30f + cos(fT * 6f) * 5f * dpScale), 0.50f * dpScale, false, t * 4.2f, Color(0xFF8CD5FF), scratch)
        } else {
            val p1 = (t * 0.052f + 0.20f) % 1f
            drawCardOceanFish(Offset((1.14f - p1 * 1.28f) * w, h * 0.32f + sin(p1 * 8f) * 6f * dpScale), 0.72f * dpScale, false, t * 4.6f, Color(0xFFA8F3FF), scratch)
            val p2 = (t * 0.052f + 0.11f) % 1f
            drawCardOceanFish(Offset((1.14f - p2 * 1.28f) * w, h * 0.46f + sin(p2 * 8f + 0.9f) * 5f * dpScale), 0.54f * dpScale, false, t * 5.0f + 0.9f, Color(0xFF7CE8FF), scratch)
        }
    }
}

private fun DrawScope.drawCardOceanFish(
    center: Offset,
    scale: Float,
    facingRight: Boolean,
    swimPhase: Float,
    tint: Color,
    scratch: OceanRenderScratch,
) {
    val tailWag = sin(swimPhase) * 3.2f * scale
    withTransform({
        if (!facingRight) scale(scaleX = -1f, scaleY = 1f, pivot = center)
    }) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tint.copy(alpha = 0.36f), Color.Transparent),
                center = center,
                radius = 20f * scale,
            ),
            radius = 20f * scale,
            center = center,
        )
        val tail = scratch.tailPath
        tail.reset()
        tail.moveTo(center.x - 8f * scale, center.y)
        tail.quadraticTo(center.x - 15f * scale, center.y - 6f * scale + tailWag, center.x - 20f * scale, center.y - 7f * scale + tailWag)
        tail.quadraticTo(center.x - 14f * scale, center.y + tailWag * 0.4f, center.x - 20f * scale, center.y + 7f * scale + tailWag)
        tail.quadraticTo(center.x - 15f * scale, center.y + 6f * scale + tailWag, center.x - 8f * scale, center.y)
        tail.close()
        drawPath(tail, tint.copy(alpha = 0.62f))

        val body = scratch.bodyPath
        body.reset()
        body.moveTo(center.x + 11f * scale, center.y)
        body.quadraticTo(center.x + 3f * scale, center.y - 7.0f * scale, center.x - 10f * scale, center.y)
        body.quadraticTo(center.x + 3f * scale, center.y + 7.0f * scale, center.x + 11f * scale, center.y)
        body.close()
        drawPath(
            body,
            brush = Brush.horizontalGradient(
                colors = listOf(tint.copy(alpha = 0.72f), Color.White.copy(alpha = 0.94f)),
                startX = center.x - 10f * scale,
                endX = center.x + 11f * scale,
            ),
        )
        drawCircle(Color(0xFF0A223D), 1.2f * scale, Offset(center.x + 6.2f * scale, center.y - 1.2f * scale))
    }
}

private fun DrawScope.drawCardTinyJelly(
    center: Offset,
    scale: Float,
    phase: Float,
    scratch: OceanRenderScratch,
) {
    val pulse = 1f + sin(phase) * 0.10f
    val bellW = 18f * scale * pulse
    val bellH = 12f * scale / pulse
    val sway = sin(phase + 0.6f) * 3.5f * scale
    val glow = Color(0xFF8EEAFF)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glow.copy(alpha = 0.30f), Color.Transparent),
            center = center,
            radius = 22f * scale,
        ),
        radius = 22f * scale,
        center = center,
    )
    val tPath = scratch.tentaclePath
    for (i in 0 until 4) {
        val ox = (-5.5f + i * 3.66f) * scale
        val len = (if (i == 1 || i == 2) 19f else 14f) * scale
        tPath.reset()
        tPath.moveTo(center.x + ox, center.y + bellH * 0.2f)
        tPath.quadraticTo(center.x + ox + sway * (if (i % 2 == 0) 1f else -0.7f), center.y + len * 0.5f, center.x + ox - sway * 0.5f, center.y + len)
        drawPath(tPath, glow.copy(alpha = 0.48f), style = Stroke(width = 1.1f * scale, cap = StrokeCap.Round))
    }
    val bell = scratch.bellPath
    bell.reset()
    bell.moveTo(center.x - bellW * 0.5f, center.y + bellH * 0.2f)
    bell.cubicTo(center.x - bellW * 0.52f, center.y - bellH * 0.95f, center.x + bellW * 0.52f, center.y - bellH * 0.95f, center.x + bellW * 0.5f, center.y + bellH * 0.2f)
    bell.quadraticTo(center.x, center.y - bellH * 0.05f, center.x - bellW * 0.5f, center.y + bellH * 0.2f)
    bell.close()
    drawPath(
        bell,
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.85f), glow.copy(alpha = 0.45f)),
            startY = center.y - bellH,
            endY = center.y + bellH * 0.3f,
        ),
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun LautBackgroundPreview() {
    LautAnimatedBackground(showCreatures = true)
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun LautSaldoCardPreview() {
    Box(
        Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(28.dp)),
    ) {
        LautSaldoCardBackground()
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun LautNominalPalungPreview() {
    Box(
        Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .height(126.dp)
            .clip(RoundedCornerShape(24.dp)),
    ) {
        LautNominalCardBackground(style = LautNominalStyle.PALUNG)
    }
}
