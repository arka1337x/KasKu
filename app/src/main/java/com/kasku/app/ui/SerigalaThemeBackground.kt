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
import androidx.compose.ui.geometry.CornerRadius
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
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class SerigalaNominalStyle {
    BULAN,
    SUNYI,
}

/**
 * Lightweight passive tap queue so a root pointer observer can forward taps
 * to [SerigalaAnimatedBackground] without consuming events or disturbing any UI control.
 */
@Stable
class SerigalaNightTouchController {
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
fun rememberSerigalaNightTouchController(): SerigalaNightTouchController =
    remember { SerigalaNightTouchController() }

// ─────────────────────────────────────────────────────────────────────────────
// Moonlit Night Sky AGSL Shaders (API 33+) — velvet indigo gradient,
// subtle drifting silver-blue aurora wisps & serene moon-glow atmosphere.
// ─────────────────────────────────────────────────────────────────────────────

private const val SERIGALA_SKY_SHADER_SRC = """
uniform float2 uSize;
uniform float uTime;

half4 main(float2 fragCoord) {
    float2 safeSize = max(uSize, float2(1.0, 1.0));
    float2 uv = fragCoord / safeSize;
    float aspect = safeSize.x / safeSize.y;
    float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);

    // Velvet midnight palette (deep indigo, midnight blue, soft slate-violet mist)
    float3 zenith   = float3(0.024, 0.043, 0.090); // #060B17
    float3 midSky   = float3(0.055, 0.094, 0.176); // #0E182D
    float3 slate    = float3(0.094, 0.149, 0.259); // #182642
    float3 horizon  = float3(0.145, 0.212, 0.345); // #253658

    float3 col = mix(zenith, midSky, smoothstep(0.0, 0.48, uv.y));
    col = mix(col, slate, smoothstep(0.36, 0.78, uv.y));
    col = mix(col, horizon, smoothstep(0.68, 1.05, uv.y) * 0.78);

    // Distinct arctic northern-lights aurora curtains rising vertically across upper sky
    float t = uTime * 0.14;
    float curtainWave = sin(p.x * 2.1 + t * 1.05 + sin(p.y * 1.6 - t * 0.65) * 0.70);
    float ribbon = smoothstep(0.46, 0.0, abs(uv.y - (0.22 + curtainWave * 0.065)));
    float verticalRays = 0.52 + 0.48 * sin(p.x * 16.0 + curtainWave * 3.5 + t * 1.3);
    float raySoft = pow(max(verticalRays, 0.0001), 2.2);
    float upperMask = smoothstep(0.68, 0.05, uv.y) * smoothstep(0.0, 0.08, uv.y);

    float3 auroraSilver = float3(0.48, 0.66, 0.92);
    float3 auroraViolet = float3(0.56, 0.54, 0.88);
    col += mix(auroraSilver, auroraViolet, 0.35 + 0.35 * sin(p.x * 1.8 - t)) * ribbon * raySoft * 0.115 * upperMask;

    // Diffuse moonlight glow from upper right sky
    float2 moonPos = float2(0.32 * aspect, -0.42);
    float moonDist = length(p - moonPos);
    float moonGlow = pow(max(smoothstep(1.05, 0.0, moonDist), 0.0001), 1.6);
    col += float3(0.60, 0.72, 0.92) * moonGlow * 0.17;

    // Soft valley mist wash near lower third
    float mist = smoothstep(0.52, 0.92, uv.y) * (0.65 + 0.35 * sin(p.x * 1.9 - t * 0.9));
    col += float3(0.24, 0.34, 0.52) * mist * 0.10;

    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

private const val SERIGALA_CARD_SHADER_SRC = """
uniform float2 uSize;
uniform float uTime;
uniform float uIsSunyi;

half4 main(float2 fragCoord) {
    float2 safeSize = max(uSize, float2(1.0, 1.0));
    float2 uv = fragCoord / safeSize;
    float aspect = safeSize.x / safeSize.y;
    float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);

    float3 topB  = float3(0.039, 0.075, 0.141); // #0A1324
    float3 midB  = float3(0.086, 0.145, 0.259); // #162542
    float3 botB  = float3(0.137, 0.212, 0.345); // #233658

    float3 topS  = float3(0.024, 0.043, 0.086); // #060B16
    float3 midS  = float3(0.059, 0.094, 0.180); // #0F182E
    float3 botS  = float3(0.098, 0.153, 0.267); // #192744

    float3 topCol = mix(topB, topS, uIsSunyi);
    float3 midCol = mix(midB, midS, uIsSunyi);
    float3 botCol = mix(botB, botS, uIsSunyi);

    float3 col = mix(topCol, midCol, smoothstep(0.0, 0.58, uv.y));
    col = mix(col, botCol, smoothstep(0.48, 1.0, uv.y));

    // Subtle arctic aurora curtain rays inside the card sky (distinct from water caustics)
    float t = uTime * 0.16;
    float curtain = sin(p.x * 2.2 + t * 1.1 + sin(p.y * 1.7 - t * 0.6) * 0.65);
    float ribbon = smoothstep(0.48, 0.0, abs(uv.y - (0.28 + curtain * 0.06)));
    float rays = pow(max(0.50 + 0.50 * sin(p.x * 14.0 + curtain * 3.0 + t * 1.2), 0.0001), 2.1);
    float upperMask = smoothstep(0.66, 0.06, uv.y);
    float3 auroraA = float3(0.48, 0.66, 0.92);
    float3 auroraB = float3(0.58, 0.54, 0.88);
    col += mix(auroraA, auroraB, 0.35 + 0.35 * sin(p.x * 2.0 - t)) * ribbon * rays * mix(0.105, 0.070, uIsSunyi) * upperMask;

    float2 glowCenter = float2(mix(0.21, 0.34, uIsSunyi) * aspect, -0.22);
    float glow = smoothstep(0.95, 0.0, length(p - glowCenter));
    col += float3(0.62, 0.75, 0.95) * glow * 0.14;

    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class NightShaderHolder(source: String) {
    val shader = RuntimeShader(source)
    val brush = ShaderBrush(shader)
}

@Composable
private fun rememberNightShaderHolder(source: String): Any? = remember(source) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { NightShaderHolder(source) }.getOrNull()
    } else {
        null
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Models & Living Night Engine
// ─────────────────────────────────────────────────────────────────────────────

@Immutable
private data class StarSpec(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val phase: Float,
    val freq: Float,
    val hasCrossGlint: Boolean,
    val isWarm: Boolean,
)

@Immutable
private data class SnowFlakeSpec(
    val xFrac: Float,
    val phase: Float,
    val radiusDp: Float,
    val swayAmpDp: Float,
    val speedMul: Float,
    val alpha: Float,
    val isNearLayer: Boolean,
)

@Immutable
private data class CloudSpec(
    val startOffset: Float,
    val yFrac: Float,
    val scale: Float,
    val speedMul: Float,
    val alpha: Float,
)

private class NightStarFlare {
    var active = false
    var x = 0f
    var y = 0f
    var age = 0f
    var duration = 1.25f
    var maxArm = 26f
    var rotDeg = 0f
}

private class InteractiveShootingStar {
    var active = false
    var startX = 0f
    var startY = 0f
    var dirX = 1f
    var dirY = 0.42f
    var travel = 220f
    var age = 0f
    var duration = 1.05f
    var tailLen = 64f
}

private class NightSparkParticle {
    var active = false
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var age = 0f
    var duration = 1.0f
    var radius = 2f
    var isSnowFlurry = false
    var isWarmStar = false
}

private class SerigalaRenderScratch {
    val pathA = Path()
    val pathB = Path()
    val pathC = Path()
}

private class SerigalaNightEngine {
    val rng = Random(20261277)

    var simTime = 0f
    var width = 0f
    var height = 0f
    var density = 1f

    // Wolf reaction state when tapped
    var wolfExciteTimer = 0f
    var wolfBreathPuffTimer = 2.8f
    var wolfBreathPuffAge = 10f
    var wolfLastX = 0f
    var wolfLastGroundY = 0f
    var wolfLastScale = 1f

    private var ambientShootTimer = 7.5f

    val stars = List(46) { idx ->
        val r = Random(4400 + idx * 83)
        StarSpec(
            xFrac = r.nextFloat(),
            yFrac = r.nextFloat() * 0.62f,
            radiusDp = if (idx < 6) 1.65f + r.nextFloat() * 0.8f else 0.7f + r.nextFloat() * 1.1f,
            phase = r.nextFloat() * (2f * PI).toFloat(),
            freq = 0.6f + r.nextFloat() * 1.1f,
            hasCrossGlint = idx < 5,
            isWarm = idx % 7 == 0,
        )
    }

    val clouds = listOf(
        CloudSpec(0.08f, 0.12f, 1.25f, 0.018f, 0.16f),
        CloudSpec(0.56f, 0.21f, 0.95f, 0.012f, 0.12f),
        CloudSpec(0.28f, 0.34f, 1.15f, 0.015f, 0.09f),
        CloudSpec(0.76f, 0.64f, 1.35f, 0.010f, 0.11f),
    )

    val snow = List(34) { idx ->
        val r = Random(5800 + idx * 61)
        val isNear = idx % 3 == 0
        SnowFlakeSpec(
            xFrac = r.nextFloat(),
            phase = r.nextFloat(),
            radiusDp = if (isNear) 1.6f + r.nextFloat() * 1.2f else 0.8f + r.nextFloat() * 0.9f,
            swayAmpDp = if (isNear) 14f + r.nextFloat() * 14f else 7f + r.nextFloat() * 9f,
            speedMul = if (isNear) 0.042f + r.nextFloat() * 0.022f else 0.024f + r.nextFloat() * 0.014f,
            alpha = if (isNear) 0.48f + r.nextFloat() * 0.28f else 0.20f + r.nextFloat() * 0.24f,
            isNearLayer = isNear,
        )
    }

    val flares = Array(10) { NightStarFlare() }
    val shootingStars = Array(5) { InteractiveShootingStar() }
    val sparks = Array(52) { NightSparkParticle() }
    private var flareCursor = 0
    private var shootCursor = 0
    private var sparkCursor = 0

    fun ensureSize(w: Float, h: Float, d: Float) {
        if (w <= 0f || h <= 0f) return
        width = w
        height = h
        density = d
    }

    fun spawnStarFlare(x: Float, y: Float, maxArmDp: Float = 26f, duration: Float = 1.15f) {
        val f = flares[flareCursor]
        flareCursor = (flareCursor + 1) % flares.size
        f.active = true
        f.x = x
        f.y = y
        f.age = 0f
        f.duration = duration
        f.maxArm = maxArmDp * density
        f.rotDeg = (rng.nextFloat() - 0.5f) * 32f
    }

    fun spawnShootingStar(sx: Float, sy: Float, lenDp: Float = 210f, tailDp: Float = 62f) {
        val s = shootingStars[shootCursor]
        shootCursor = (shootCursor + 1) % shootingStars.size
        s.active = true
        s.startX = sx
        s.startY = sy
        val angle = 0.34f + rng.nextFloat() * 0.22f
        s.dirX = cos(angle)
        s.dirY = sin(angle)
        s.travel = lenDp * density
        s.tailLen = tailDp * density
        s.age = 0f
        s.duration = 0.85f + rng.nextFloat() * 0.45f
    }

    fun spawnSpark(x: Float, y: Float, isSnowFlurry: Boolean = false) {
        val sp = sparks[sparkCursor]
        sparkCursor = (sparkCursor + 1) % sparks.size
        sp.active = true
        sp.x = x
        sp.y = y
        sp.isSnowFlurry = isSnowFlurry
        sp.isWarmStar = !isSnowFlurry && rng.nextInt(4) == 0
        if (isSnowFlurry) {
            // Powdery snow puff drifting upward & sideways in night breeze
            sp.vx = (18f + rng.nextFloat() * 48f) * density * (if (rng.nextBoolean()) 1f else -0.6f)
            sp.vy = -(22f + rng.nextFloat() * 42f) * density
            sp.duration = 0.85f + rng.nextFloat() * 0.75f
            sp.radius = (1.3f + rng.nextFloat() * 2.0f) * density
        } else {
            val a = rng.nextFloat() * (2f * PI).toFloat()
            val spd = (20f + rng.nextFloat() * 46f) * density
            sp.vx = cos(a) * spd
            sp.vy = sin(a) * spd - 14f * density
            sp.duration = 0.65f + rng.nextFloat() * 0.60f
            sp.radius = (1.1f + rng.nextFloat() * 1.9f) * density
        }
        sp.age = 0f
    }

    fun handleTap(pos: Offset, wolfVisible: Boolean) {
        if (width <= 0f || height <= 0f) return

        // 1. Tap near the white wolf -> wolf perks up, wags tail, breathes frost + silver starlight
        if (wolfVisible && wolfLastGroundY > 0f) {
            val wolfCx = wolfLastX
            val wolfCy = wolfLastGroundY - 26f * wolfLastScale
            if (hypot(pos.x - wolfCx, pos.y - wolfCy) <= 48f * wolfLastScale + 18f * density) {
                wolfExciteTimer = 1.0f
                wolfBreathPuffAge = 0f
                spawnStarFlare(wolfCx + 8f * density, wolfCy - 18f * density, maxArmDp = 22f, duration = 1.25f)
                repeat(10) {
                    spawnSpark(
                        wolfCx + (rng.nextFloat() - 0.5f) * 34f * density,
                        wolfCy + (rng.nextFloat() - 0.5f) * 20f * density,
                        isSnowFlurry = it % 2 == 0,
                    )
                }
                return
            }
        }

        // 2. Tap lower snowy landscape -> gentle powdery snow flurry puff drifting in wind
        if (pos.y > height * 0.66f) {
            repeat(12) {
                spawnSpark(
                    pos.x + (rng.nextFloat() - 0.5f) * 28f * density,
                    pos.y + (rng.nextFloat() - 0.5f) * 14f * density,
                    isSnowFlurry = true,
                )
            }
            return
        }

        // 3. Tap night sky -> twinkling 4-point starflare bloom + stardust + shooting star (NO water ripples!)
        spawnStarFlare(pos.x, pos.y, maxArmDp = 30f, duration = 1.15f)
        repeat(9) {
            spawnSpark(pos.x, pos.y, isSnowFlurry = false)
        }
        val sx = (pos.x - 42f * density).coerceIn(10f * density, width * 0.78f)
        val sy = (pos.y - 16f * density).coerceIn(12f * density, height * 0.54f)
        spawnShootingStar(sx, sy, lenDp = 175f, tailDp = 56f)
    }

    fun step(dtRaw: Float) {
        if (width <= 0f || height <= 0f) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        simTime += dt
        if (simTime > 10000f) simTime -= 10000f

        if (wolfExciteTimer > 0f) {
            wolfExciteTimer = (wolfExciteTimer - dt * 0.65f).coerceAtLeast(0f)
        }

        wolfBreathPuffAge += dt
        wolfBreathPuffTimer -= dt
        if (wolfBreathPuffTimer <= 0f) {
            wolfBreathPuffTimer = 4.8f + rng.nextFloat() * 3.0f
            wolfBreathPuffAge = 0f
        }

        ambientShootTimer -= dt
        if (ambientShootTimer <= 0f) {
            ambientShootTimer = 9.0f + rng.nextFloat() * 11.0f
            spawnShootingStar(
                sx = width * (0.08f + rng.nextFloat() * 0.46f),
                sy = height * (0.05f + rng.nextFloat() * 0.24f),
                lenDp = 190f + rng.nextFloat() * 80f,
                tailDp = 56f + rng.nextFloat() * 24f,
            )
        }

        for (f in flares) {
            if (!f.active) continue
            f.age += dt
            if (f.age >= f.duration) f.active = false
        }
        for (s in shootingStars) {
            if (!s.active) continue
            s.age += dt
            if (s.age >= s.duration) s.active = false
        }
        for (sp in sparks) {
            if (!sp.active) continue
            sp.age += dt
            if (sp.age >= sp.duration) {
                sp.active = false
                continue
            }
            sp.x += sp.vx * dt
            sp.y += sp.vy * dt
            if (sp.isSnowFlurry) {
                sp.vx += 12f * density * dt
                sp.vy += 26f * density * dt // gently settles like real powdery snow
            } else {
                sp.vx *= (1f - dt * 1.8f).coerceAtLeast(0f)
                sp.vy -= 10f * density * dt
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Main Composable: Serigala Malam Full-Screen Living Night Sky
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun SerigalaAnimatedBackground(
    modifier: Modifier = Modifier,
    showWolfAndHills: Boolean = true,
    touchController: SerigalaNightTouchController? = null,
) {
    val engine = remember { SerigalaNightEngine() }
    val scratch = remember { SerigalaRenderScratch() }
    val skyShader = rememberNightShaderHolder(SERIGALA_SKY_SHADER_SRC)
    val lifecycleOwner = LocalLifecycleOwner.current

    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lifecycleOwner, engine, showWolfAndHills) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { nowNanos ->
                    if (lastNanos != 0L) {
                        val dt = (nowNanos - lastNanos) / 1_000_000_000f
                        touchController?.drain { offset -> engine.handleTap(offset, showWolfAndHills) }
                        engine.step(dt)
                        frameTick = nowNanos
                    }
                    lastNanos = nowNanos
                }
            }
        }
    }

    val tapModifier = if (touchController == null) {
        Modifier.pointerInput(engine, showWolfAndHills) {
            detectTapGestures { offset -> engine.handleTap(offset, showWolfAndHills) }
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

            // 1. Deep velvet midnight sky + subtle silver aurora wisps
            drawNightSkyBase(w, h, t, skyShader)

            // 2. Multi-scale twinkling stars with delicate cross glints
            drawStarfield(engine, w, h, t, density)

            // 3. Ambient & interactive shooting stars
            drawActiveShootingStars(engine, density)

            // 4. Full glowing moon positioned cleanly in open upper-right header sky
            if (showWolfAndHills) {
                val moonPulse = 1f + sin(t * 0.52f) * 0.045f
                drawCozyMoon(Offset(w * 0.82f, h * 0.082f), radius = 22f * density, pulse = moonPulse)
            }

            // 5. Soft layered drifting clouds
            drawNightClouds(engine, w, h, t, density)

            // 6. Distant snowy mountain ridges, pine forest, valley mist & living white wolf
            if (showWolfAndHills) {
                drawNightLandscapeAndWolf(engine, w, h, t, density, scratch)
            }

            // 7. Two-layer drifting snowfall & soft silver dust motes
            drawGentleSnowfall(engine, w, h, t, density)

            // 8. Interactive moonlight halos & starlight spark bursts
            drawNightInteractions(engine, density)
        }
    }
}

private fun DrawScope.drawNightSkyBase(
    w: Float,
    h: Float,
    timeSec: Float,
    shaderHolder: Any?,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shaderHolder is NightShaderHolder) {
        shaderHolder.shader.setFloatUniform("uSize", w, h)
        shaderHolder.shader.setFloatUniform("uTime", timeSec)
        drawRect(brush = shaderHolder.brush, size = size)
        return
    }

    // Fallback for API 26–32
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF060B17),
                Color(0xFF0E182D),
                Color(0xFF182642),
                Color(0xFF233454),
            ),
        ),
        size = size,
    )
    // Soft drifting aurora glow pools
    val ax = w * (0.42f + sin(timeSec * 0.11f) * 0.18f)
    val ay = h * 0.24f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF7CA4E8).copy(alpha = 0.10f), Color.Transparent),
            center = Offset(ax, ay),
            radius = w * 0.55f,
        ),
        topLeft = Offset(ax - w * 0.55f, ay - h * 0.12f),
        size = Size(w * 1.1f, h * 0.24f),
    )
}

private fun DrawScope.drawStarfield(
    engine: SerigalaNightEngine,
    w: Float,
    h: Float,
    timeSec: Float,
    density: Float,
) {
    for ((xFrac, yFrac, radiusDp, phase, freq, hasCrossGlint, isWarm) in engine.stars) {
        val tw = 0.30f + 0.70f * (0.5f + 0.5f * sin(timeSec * freq + phase))
        val cx = xFrac * w
        val cy = yFrac * h
        val r = radiusDp * density * (0.82f + tw * 0.28f)
        val starColor = if (isWarm) Color(0xFFFFF4DC) else Color(0xFFEAF2FF)

        if (hasCrossGlint) {
            // Subtle halo + delicate 4-point star sparkle
            drawCircle(starColor.copy(alpha = tw * 0.22f), r * 3.0f, Offset(cx, cy))
            val arm = r * 3.6f * tw
            drawLine(starColor.copy(alpha = tw * 0.55f), Offset(cx - arm, cy), Offset(cx + arm, cy), 0.9f * density, StrokeCap.Round)
            drawLine(starColor.copy(alpha = tw * 0.55f), Offset(cx, cy - arm), Offset(cx, cy + arm), 0.9f * density, StrokeCap.Round)
        }
        drawCircle(starColor.copy(alpha = (0.28f + tw * 0.68f).coerceIn(0f, 1f)), r, Offset(cx, cy))
    }
}

private fun DrawScope.drawActiveShootingStars(engine: SerigalaNightEngine, density: Float) {
    for (s in engine.shootingStars) {
        if (!s.active) continue
        val p = (s.age / s.duration).coerceIn(0f, 1f)
        val eased = 1f - (1f - p).pow(1.8f)
        val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.88f
        val hx = s.startX + s.dirX * s.travel * eased
        val hy = s.startY + s.dirY * s.travel * eased
        val tx = hx - s.dirX * s.tailLen
        val ty = hy - s.dirY * s.tailLen

        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color(0xFFCDE0FA).copy(alpha = alpha * 0.55f), Color.White.copy(alpha = alpha)),
                start = Offset(tx, ty),
                end = Offset(hx, hy),
            ),
            start = Offset(tx, ty),
            end = Offset(hx, hy),
            strokeWidth = 2.0f * density,
            cap = StrokeCap.Round,
        )
        drawCircle(Color(0xFFDCE8FC).copy(alpha = alpha * 0.35f), 5.5f * density, Offset(hx, hy))
        drawCircle(Color.White.copy(alpha = alpha), 2.0f * density, Offset(hx, hy))
    }
}

private fun DrawScope.drawNightClouds(
    engine: SerigalaNightEngine,
    w: Float,
    h: Float,
    timeSec: Float,
    density: Float,
) {
    for (c in engine.clouds) {
        val x = (((timeSec * c.speedMul + c.startOffset) % 1.48f) - 0.24f) * w
        val y = h * c.yFrac + sin(timeSec * 0.12f + c.startOffset * 6f) * 6f * density
        drawSoftCloud(x, y, c.scale * density, c.alpha)
    }
}

private fun DrawScope.drawSoftCloud(x: Float, y: Float, scale: Float, alpha: Float) {
    val col = Color(0xFFCDE0FA)
    // Soft radial cloud puffs (no hard oval silhouettes!)
    val r1 = 58f * scale
    val r2 = 44f * scale
    val r3 = 48f * scale
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(col.copy(alpha = alpha), col.copy(alpha = alpha * 0.35f), Color.Transparent),
            center = Offset(x, y),
            radius = r1,
        ),
        topLeft = Offset(x - r1, y - r1 * 0.36f),
        size = Size(r1 * 2f, r1 * 0.72f),
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(col.copy(alpha = alpha * 0.85f), Color.Transparent),
            center = Offset(x - 28f * scale, y + 6f * scale),
            radius = r2,
        ),
        topLeft = Offset(x - 28f * scale - r2, y + 6f * scale - r2 * 0.34f),
        size = Size(r2 * 2f, r2 * 0.68f),
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(col.copy(alpha = alpha * 0.85f), Color.Transparent),
            center = Offset(x + 30f * scale, y + 5f * scale),
            radius = r3,
        ),
        topLeft = Offset(x + 30f * scale - r3, y + 5f * scale - r3 * 0.34f),
        size = Size(r3 * 2f, r3 * 0.68f),
    )
}

private fun DrawScope.drawNightLandscapeAndWolf(
    engine: SerigalaNightEngine,
    w: Float,
    h: Float,
    timeSec: Float,
    density: Float,
    scratch: SerigalaRenderScratch,
) {
    // 1. Far misty mountain silhouette
    val farMountain = scratch.pathA
    farMountain.reset()
    farMountain.moveTo(0f, h)
    farMountain.lineTo(0f, h * 0.72f)
    farMountain.quadraticTo(w * 0.18f, h * 0.63f, w * 0.38f, h * 0.70f)
    farMountain.quadraticTo(w * 0.60f, h * 0.61f, w * 0.80f, h * 0.68f)
    farMountain.quadraticTo(w * 0.92f, h * 0.63f, w, h * 0.69f)
    farMountain.lineTo(w, h)
    farMountain.close()
    drawPath(
        farMountain,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1F2F4F).copy(alpha = 0.82f), Color(0xFF0E172B)),
            startY = h * 0.61f,
            endY = h,
        ),
    )

    // Soft valley mist separating far mountains & midground hill
    val mistShift = sin(timeSec * 0.14f) * w * 0.05f
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0xFF9FBCEB).copy(alpha = 0.09f), Color.Transparent),
            startY = h * 0.66f,
            endY = h * 0.82f,
        ),
        topLeft = Offset(mistShift - w * 0.1f, h * 0.66f),
        size = Size(w * 1.2f, h * 0.16f),
    )

    // 2. Mid snowy hill
    val backHill = scratch.pathB
    backHill.reset()
    backHill.moveTo(0f, h)
    backHill.lineTo(0f, h * 0.76f)
    backHill.quadraticTo(w * 0.28f, h * 0.71f, w * 0.62f, h * 0.77f)
    backHill.quadraticTo(w * 0.85f, h * 0.79f, w, h * 0.73f)
    backHill.lineTo(w, h)
    backHill.close()
    drawPath(backHill, color = Color(0xFF172540))

    // Layered pine forest silhouettes framing edges
    val pineScale = density * 0.42f
    drawMoonPine(w * 0.09f, h * 0.765f, pineScale * 1.15f, Color(0xFF0F192E))
    drawMoonPine(w * 0.15f, h * 0.768f, pineScale * 0.85f, Color(0xFF121E36))
    drawMoonPine(w * 0.86f, h * 0.765f, pineScale * 1.22f, Color(0xFF0F192E))
    drawMoonPine(w * 0.93f, h * 0.762f, pineScale * 0.92f, Color(0xFF121E36))

    // 3. Foreground snowy ridge
    val frontHill = scratch.pathC
    frontHill.reset()
    frontHill.moveTo(0f, h)
    frontHill.lineTo(0f, h * 0.80f)
    frontHill.quadraticTo(w * 0.36f, h * 0.74f, w * 0.72f, h * 0.805f)
    frontHill.quadraticTo(w * 0.88f, h * 0.825f, w, h * 0.785f)
    frontHill.lineTo(w, h)
    frontHill.close()
    drawPath(
        frontHill,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF2B3F63), Color(0xFF131F36), Color(0xFF0A1120)),
            startY = h * 0.74f,
            endY = h,
        ),
    )

    // Delicate silver moonlight rim along foreground snow crest
    val rim = scratch.pathA
    rim.reset()
    rim.moveTo(0f, h * 0.80f)
    rim.quadraticTo(w * 0.36f, h * 0.74f, w * 0.72f, h * 0.805f)
    rim.quadraticTo(w * 0.88f, h * 0.825f, w, h * 0.785f)
    drawPath(rim, color = Color(0xFFDCE8FC).copy(alpha = 0.28f), style = Stroke(width = 1.6f * density, cap = StrokeCap.Round))

    // 4. Living white wolf gazing up at the moon with subtle breath puff & tap reaction
    val wolfX = w * 0.36f
    val wolfGroundY = h * 0.772f
    val wolfScale = density * 0.58f
    engine.wolfLastX = wolfX
    engine.wolfLastGroundY = wolfGroundY
    engine.wolfLastScale = wolfScale

    drawLittleWhiteWolf(
        x = wolfX,
        groundY = wolfGroundY,
        scale = wolfScale,
        breathPhase = timeSec * 0.82f,
        facingRight = true,
        excite = engine.wolfExciteTimer,
        breathPuffAge = engine.wolfBreathPuffAge,
    )
}

private fun DrawScope.drawGentleSnowfall(
    engine: SerigalaNightEngine,
    w: Float,
    h: Float,
    timeSec: Float,
    density: Float,
) {
    for (s in engine.snow) {
        val p = (timeSec * s.speedMul + s.phase) % 1f
        val breeze = if (s.isNearLayer) p * w * 0.08f else p * w * 0.03f
        val sx = ((s.xFrac * w + breeze + sin(p * 2f * PI.toFloat() * 1.8f + s.phase * 6f) * s.swayAmpDp * density) % w + w) % w
        val sy = -12f * density + p * (h + 24f * density)
        val fade = sin(p * PI.toFloat()).coerceIn(0f, 1f)
        val r = s.radiusDp * density
        if (s.isNearLayer) {
            // Crisp tiny 6-point crystal snowflake cross so it never looks like water bubbles
            val a = s.alpha * fade * 0.82f
            val arm = r * 1.65f
            val diag = arm * 0.72f
            drawLine(Color(0xFFEFF5FF).copy(alpha = a), Offset(sx - arm, sy), Offset(sx + arm, sy), 0.9f * density, StrokeCap.Round)
            drawLine(Color(0xFFEFF5FF).copy(alpha = a), Offset(sx, sy - arm), Offset(sx, sy + arm), 0.9f * density, StrokeCap.Round)
            drawLine(Color(0xFFDCE8FC).copy(alpha = a * 0.75f), Offset(sx - diag, sy - diag), Offset(sx + diag, sy + diag), 0.75f * density, StrokeCap.Round)
            drawLine(Color(0xFFDCE8FC).copy(alpha = a * 0.75f), Offset(sx - diag, sy + diag), Offset(sx + diag, sy - diag), 0.75f * density, StrokeCap.Round)
        } else {
            drawCircle(Color(0xFFEFF5FF).copy(alpha = s.alpha * fade), r, Offset(sx, sy))
        }
    }
}

private fun DrawScope.drawNightInteractions(engine: SerigalaNightEngine, density: Float) {
    // 4-point twinkling starflare diamond blooms (NO concentric water ripples!)
    for (f in engine.flares) {
        if (!f.active) continue
        val p = (f.age / f.duration).coerceIn(0f, 1f)
        val grow = sin(p * PI.toFloat()).coerceIn(0f, 1f)
        val arm = f.maxArm * (0.35f + (1f - (1f - p).pow(2.0f)) * 0.65f) * grow
        val diag = arm * 0.42f
        val rot = f.rotDeg + p * 22f
        val c = Offset(f.x, f.y)

        rotate(rot, pivot = c) {
            // Soft central starlight glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF).copy(alpha = grow * 0.55f), Color(0xFFBBD4F8).copy(alpha = grow * 0.16f), Color.Transparent),
                    center = c,
                    radius = (f.maxArm * 0.85f).coerceAtLeast(1f),
                ),
                center = c,
                radius = (f.maxArm * 0.85f).coerceAtLeast(1f),
            )
            // Long vertical & horizontal starlight flare rays
            drawLine(Color.White.copy(alpha = grow * 0.90f), Offset(c.x - arm, c.y), Offset(c.x + arm, c.y), 1.6f * density * grow.coerceAtLeast(0.2f), StrokeCap.Round)
            drawLine(Color.White.copy(alpha = grow * 0.90f), Offset(c.x, c.y - arm), Offset(c.x, c.y + arm), 1.6f * density * grow.coerceAtLeast(0.2f), StrokeCap.Round)
            // Shorter diagonal twinkle rays
            drawLine(Color(0xFFDCE8FC).copy(alpha = grow * 0.65f), Offset(c.x - diag, c.y - diag), Offset(c.x + diag, c.y + diag), 1.1f * density * grow.coerceAtLeast(0.2f), StrokeCap.Round)
            drawLine(Color(0xFFDCE8FC).copy(alpha = grow * 0.65f), Offset(c.x - diag, c.y + diag), Offset(c.x + diag, c.y - diag), 1.1f * density * grow.coerceAtLeast(0.2f), StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = grow), 2.4f * density, c)
        }
    }

    // Drifting stardust & powdery snow flurry particles
    for (sp in engine.sparks) {
        if (!sp.active) continue
        val p = (sp.age / sp.duration).coerceIn(0f, 1f)
        val a = (1f - p).pow(1.3f)
        val r = sp.radius * (1f - p * 0.35f)
        if (sp.isSnowFlurry) {
            drawCircle(Color(0xFFEFF5FF).copy(alpha = a * 0.85f), r, Offset(sp.x, sp.y))
        } else {
            val col = if (sp.isWarmStar) Color(0xFFFFF3CC) else Color(0xFFDCE8FC)
            drawLine(col.copy(alpha = a * 0.82f), Offset(sp.x - r * 1.8f, sp.y), Offset(sp.x + r * 1.8f, sp.y), 0.9f * density, StrokeCap.Round)
            drawLine(col.copy(alpha = a * 0.82f), Offset(sp.x, sp.y - r * 1.8f), Offset(sp.x, sp.y + r * 1.8f), 0.9f * density, StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = a * 0.95f), r * 0.75f, Offset(sp.x, sp.y))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Matching Moonlit Card Backgrounds (Saldo & Nominal) — Lifecycle-Aware
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun SerigalaSaldoCardBackground(modifier: Modifier = Modifier) {
    val cardShader = rememberNightShaderHolder(SERIGALA_CARD_SHADER_SRC)
    val lifecycleOwner = LocalLifecycleOwner.current
    val scratch = remember { SerigalaRenderScratch() }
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && cardShader is NightShaderHolder) {
            cardShader.shader.setFloatUniform("uSize", w, h)
            cardShader.shader.setFloatUniform("uTime", t)
            cardShader.shader.setFloatUniform("uIsSunyi", 0f)
            drawRect(brush = cardShader.brush, size = size)
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1324), Color(0xFF162542), Color(0xFF233658)),
                ),
                size = size,
            )
        }

        // Twinkling stars
        for (i in 0 until 10) {
            val sx = (0.30f + ((i * 0.17f) % 0.66f)) * w
            val sy = (0.08f + ((i * 0.23f) % 0.36f)) * h
            val tw = 0.28f + 0.68f * (0.5f + 0.5f * sin(t * (0.8f + (i % 3) * 0.25f) + i * 1.3f))
            drawCircle(Color(0xFFEAF2FF).copy(alpha = tw), (0.9f + (i % 3) * 0.35f) * dpScale, Offset(sx, sy))
        }

        // Rare gentle shooting star across card
        val shootLocal = (t % 24f)
        if (shootLocal in 1.2f..2.6f) {
            val p = (shootLocal - 1.2f) / 1.4f
            val a = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.72f
            val hx = w * (0.28f + p * 0.34f)
            val hy = h * (0.09f + p * 0.12f)
            drawLine(
                brush = Brush.linearGradient(listOf(Color.Transparent, Color(0xFFEAF2FF).copy(alpha = a)), Offset(hx - 40f * dpScale, hy - 15f * dpScale), Offset(hx, hy)),
                start = Offset(hx - 40f * dpScale, hy - 15f * dpScale),
                end = Offset(hx, hy),
                strokeWidth = 1.6f * dpScale,
                cap = StrokeCap.Round,
            )
        }

        // Serene full moon
        val moonPulse = 1f + sin(t * 0.6f) * 0.05f
        drawCozyMoon(Offset(w * 0.71f, h * 0.30f), radius = 20f * dpScale, pulse = moonPulse)

        // Soft wispy clouds
        drawSoftCloud(((t * 0.022f + 0.12f) % 1.38f - 0.19f) * w, h * 0.25f, w * 0.0010f, 0.14f)
        drawSoftCloud(((t * 0.015f + 0.65f) % 1.38f - 0.19f) * w, h * 0.36f, w * 0.0008f, 0.10f)

        // Back hill & pines
        val backHill = scratch.pathA
        backHill.reset()
        backHill.moveTo(0f, h)
        backHill.lineTo(0f, h * 0.57f)
        backHill.quadraticTo(w * 0.34f, h * 0.51f, w * 0.70f, h * 0.57f)
        backHill.quadraticTo(w * 0.88f, h * 0.60f, w, h * 0.54f)
        backHill.lineTo(w, h)
        backHill.close()
        drawPath(backHill, color = Color(0xFF1A2945))

        drawMoonPine(w * 0.90f, h * 0.59f, 0.76f * dpScale, Color(0xFF121D33))
        drawMoonPine(w * 0.96f, h * 0.59f, 0.56f * dpScale, Color(0xFF15223B))

        val frontHill = scratch.pathB
        frontHill.reset()
        frontHill.moveTo(0f, h)
        frontHill.lineTo(0f, h * 0.61f)
        frontHill.quadraticTo(w * 0.38f, h * 0.56f, w * 0.74f, h * 0.61f)
        frontHill.quadraticTo(w * 0.88f, h * 0.63f, w, h * 0.58f)
        frontHill.lineTo(w, h)
        frontHill.close()
        drawPath(
            frontHill,
            brush = Brush.verticalGradient(colors = listOf(Color(0xFF283A5A), Color(0xFF121D33)), startY = h * 0.56f, endY = h),
        )

        val rim = scratch.pathC
        rim.reset()
        rim.moveTo(0f, h * 0.61f)
        rim.quadraticTo(w * 0.38f, h * 0.56f, w * 0.74f, h * 0.61f)
        rim.quadraticTo(w * 0.88f, h * 0.63f, w, h * 0.58f)
        drawPath(rim, color = Color(0xFFCDE0FA).copy(alpha = 0.28f), style = Stroke(width = 1.5f * dpScale, cap = StrokeCap.Round))

        // White wolf gazing toward the moon with calm breathing puff
        drawLittleWhiteWolf(
            x = w * 0.76f,
            groundY = h * 0.605f,
            scale = 0.68f * dpScale,
            breathPhase = t * 0.82f,
            facingRight = false,
            excite = 0f,
            breathPuffAge = (t % 5.6f),
        )

        // Gentle falling snowflakes (with tiny crystal crosses on larger flakes)
        for (i in 0 until 7) {
            val p = (t * (0.045f + (i % 3) * 0.012f) + i * 0.17f) % 1f
            val sx = (0.14f + i * 0.13f) * w + sin(p * 11f + i) * 8f * dpScale
            val sy = -8f * dpScale + p * (h + 16f * dpScale)
            val a = (0.18f + sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.44f)
            val r = (1.3f + (i % 2) * 0.65f) * dpScale
            if (i % 2 == 1) {
                val arm = r * 1.45f
                drawLine(Color(0xFFEFF5FF).copy(alpha = a), Offset(sx - arm, sy), Offset(sx + arm, sy), 0.7f * dpScale, StrokeCap.Round)
                drawLine(Color(0xFFEFF5FF).copy(alpha = a), Offset(sx, sy - arm), Offset(sx, sy + arm), 0.7f * dpScale, StrokeCap.Round)
            } else {
                drawCircle(Color(0xFFEAF2FF).copy(alpha = a), r, Offset(sx, sy))
            }
        }
    }
}

@Composable
fun SerigalaNominalCardBackground(
    style: SerigalaNominalStyle,
    modifier: Modifier = Modifier,
) {
    val cardShader = rememberNightShaderHolder(SERIGALA_CARD_SHADER_SRC)
    val lifecycleOwner = LocalLifecycleOwner.current
    val scratch = remember { SerigalaRenderScratch() }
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
        val dpScale = (h / 180f).coerceIn(0.6f, 2.5f)
        val isSunyi = style == SerigalaNominalStyle.SUNYI

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && cardShader is NightShaderHolder) {
            cardShader.shader.setFloatUniform("uSize", w, h)
            cardShader.shader.setFloatUniform("uTime", t)
            cardShader.shader.setFloatUniform("uIsSunyi", if (isSunyi) 1f else 0f)
            drawRect(brush = cardShader.brush, size = size)
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (isSunyi) {
                        listOf(Color(0xFF060B16), Color(0xFF0F182E), Color(0xFF192744))
                    } else {
                        listOf(Color(0xFF0A1324), Color(0xFF162542), Color(0xFF233658))
                    },
                ),
                size = size,
            )
        }

        // Stars
        for (i in 0 until 6) {
            val sx = (0.18f + i * 0.14f) * w
            val sy = (0.12f + ((i * 0.27f) % 0.30f)) * h
            val tw = 0.28f + 0.65f * (0.5f + 0.5f * sin(t * 0.9f + i * 1.4f))
            drawCircle(Color(0xFFEAF2FF).copy(alpha = tw), 1.3f * dpScale, Offset(sx, sy))
        }

        val moonPos = Offset(w * (if (isSunyi) 0.86f else 0.78f), h * 0.24f)
        drawCozyMoon(moonPos, radius = 16f * dpScale, pulse = 1f + sin(t * 0.6f) * 0.04f)
        drawSoftCloud(((t * 0.025f + 0.2f) % 1.38f - 0.19f) * w, h * 0.22f, w * 0.0008f, 0.12f)

        val ridge = scratch.pathA
        ridge.reset()
        ridge.moveTo(0f, h)
        ridge.lineTo(0f, h * 0.62f)
        ridge.quadraticTo(w * 0.38f, h * 0.54f, w * 0.74f, h * 0.61f)
        ridge.quadraticTo(w * 0.88f, h * 0.63f, w, h * 0.57f)
        ridge.lineTo(w, h)
        ridge.close()
        drawPath(
            ridge,
            brush = Brush.verticalGradient(colors = listOf(Color(0xFF253756), Color(0xFF10192D)), startY = h * 0.54f, endY = h),
        )
        drawMoonPine(w * 0.10f, h * 0.62f, 0.66f * dpScale, Color(0xFF101A30))
        drawMoonPine(w * 0.93f, h * 0.60f, 0.60f * dpScale, Color(0xFF101A30))

        if (isSunyi) {
            drawSleepingWhiteWolf(
                x = w * 0.77f,
                groundY = h * 0.605f,
                scale = (h / 185f).coerceAtMost(w / 360f),
                breathPhase = t * 0.75f,
                zProgress = (t * 0.09f) % 1f,
            )
        } else {
            val walkP = (t * 0.036f) % 1f
            val wx = (-0.14f + walkP * 1.28f) * w
            val wy = h * 0.595f + sin(walkP * 2f * PI.toFloat() * 1.6f) * 2.5f * dpScale
            drawWalkingWhiteWolf(
                x = wx,
                groundY = wy,
                scale = (h / 205f).coerceAtMost(w / 420f),
                stepPhase = t * 2.2f,
            )
        }

        for (i in 0 until 5) {
            val p = (t * (0.048f + (i % 2) * 0.015f) + i * 0.22f) % 1f
            val sx = (0.16f + i * 0.18f) * w + sin(p * 10f + i) * 7f * dpScale
            val sy = -6f * dpScale + p * (h + 14f * dpScale)
            val a = 0.18f + sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.38f
            val r = 1.4f * dpScale
            if (i % 2 == 0) {
                val arm = r * 1.4f
                drawLine(Color(0xFFEFF5FF).copy(alpha = a), Offset(sx - arm, sy), Offset(sx + arm, sy), 0.7f * dpScale, StrokeCap.Round)
                drawLine(Color(0xFFEFF5FF).copy(alpha = a), Offset(sx, sy - arm), Offset(sx, sy + arm), 0.7f * dpScale, StrokeCap.Round)
            } else {
                drawCircle(Color(0xFFEAF2FF).copy(alpha = a), r, Offset(sx, sy))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Shared Night Elements & Little White Wolf Renderers
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawCozyMoon(center: Offset, radius: Float, pulse: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFE8F1FF).copy(alpha = 0.34f), Color(0xFF9FBCEB).copy(alpha = 0.12f), Color.Transparent),
            center = center,
            radius = radius * 3.5f * pulse,
        ),
        radius = radius * 3.5f * pulse,
        center = center,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFE2ECFC)),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.35f,
        ),
        radius = radius,
        center = center,
    )
    drawCircle(Color(0xFFC3D2EA).copy(alpha = 0.42f), radius * 0.22f, Offset(center.x - radius * 0.28f, center.y - radius * 0.18f))
    drawCircle(Color(0xFFC3D2EA).copy(alpha = 0.32f), radius * 0.14f, Offset(center.x + radius * 0.26f, center.y + radius * 0.22f))
    drawCircle(Color(0xFFC3D2EA).copy(alpha = 0.28f), radius * 0.10f, Offset(center.x + radius * 0.18f, center.y - radius * 0.32f))
}

private fun DrawScope.drawMoonPine(x: Float, groundY: Float, scale: Float, color: Color) {
    drawRect(color = color, topLeft = Offset(x - 2.5f * scale, groundY - 12f * scale), size = Size(5f * scale, 14f * scale))
    val l1 = Path().apply {
        moveTo(x, groundY - 40f * scale)
        lineTo(x - 15f * scale, groundY - 10f * scale)
        lineTo(x + 15f * scale, groundY - 10f * scale)
        close()
    }
    val l2 = Path().apply {
        moveTo(x, groundY - 56f * scale)
        lineTo(x - 11f * scale, groundY - 26f * scale)
        lineTo(x + 11f * scale, groundY - 26f * scale)
        close()
    }
    drawPath(l1, color = color)
    drawPath(l2, color = color)
}

private fun DrawScope.drawLittleWhiteWolf(
    x: Float,
    groundY: Float,
    scale: Float,
    breathPhase: Float,
    facingRight: Boolean,
    excite: Float,
    breathPuffAge: Float,
) {
    val furLight = Color(0xFFF5F8FE)
    val furShade = Color(0xFFC6D5EC)
    val furDeep = Color(0xFF9EB3D2)
    val earInner = Color(0xFFD6E2F3)
    val darkAcc = Color(0xFF1A263D)

    val breathLift = (sin(breathPhase) * 0.5f + 0.5f) * (2.4f + excite * 1.4f) * scale
    val tailSwayDeg = sin(breathPhase * (0.7f + excite * 3.8f)) * (7.5f + excite * 11f)
    val headGazeDeg = -10f - excite * 6f + sin(breathPhase * 0.6f + 0.8f) * 3.0f
    val earTwitch = sin(breathPhase * 1.9f + 0.4f).let { if (it > 0.94f) (it - 0.94f) * 90f else 0f } + excite * 6f
    val isBlinking = excite <= 0.1f && sin(breathPhase * 0.9f + 1.4f) > 0.93f

    withTransform({
        if (!facingRight) scale(scaleX = -1f, scaleY = 1f, pivot = Offset(x, groundY))
    }) {
        // Soft shadow on snowy ridge
        drawOval(Color(0xFF0A1324).copy(alpha = 0.35f), Offset(x - 28f * scale, groundY - 3f * scale), Size(54f * scale, 10f * scale))

        // Fluffy tail swaying gently behind
        val tailPivot = Offset(x - 12f * scale, groundY - 10f * scale)
        rotate(degrees = tailSwayDeg, pivot = tailPivot) {
            val tail = Path().apply {
                moveTo(tailPivot.x, tailPivot.y + 4f * scale)
                cubicTo(tailPivot.x - 28f * scale, tailPivot.y + 10f * scale, tailPivot.x - 36f * scale, tailPivot.y - 12f * scale, tailPivot.x - 26f * scale, tailPivot.y - 24f * scale)
                cubicTo(tailPivot.x - 14f * scale, tailPivot.y - 20f * scale, tailPivot.x - 5f * scale, tailPivot.y - 8f * scale, tailPivot.x + 2f * scale, tailPivot.y - 2f * scale)
                close()
            }
            drawPath(tail, color = furShade)
            val tailTip = Path().apply {
                moveTo(tailPivot.x - 26f * scale, tailPivot.y - 24f * scale)
                quadraticTo(tailPivot.x - 31f * scale, tailPivot.y - 16f * scale, tailPivot.x - 25f * scale, tailPivot.y - 10f * scale)
                quadraticTo(tailPivot.x - 18f * scale, tailPivot.y - 14f * scale, tailPivot.x - 16f * scale, tailPivot.y - 19f * scale)
                close()
            }
            drawPath(tailTip, color = furLight)
        }

        drawOval(furShade, Offset(x - 18f * scale, groundY - 25f * scale - breathLift * 0.4f), Size(28f * scale, 25f * scale))

        val body = Path().apply {
            moveTo(x - 12f * scale, groundY - 2f * scale)
            cubicTo(x - 14f * scale, groundY - 28f * scale - breathLift, x - 4f * scale, groundY - 40f * scale - breathLift, x + 12f * scale, groundY - 36f * scale - breathLift)
            cubicTo(x + 21f * scale, groundY - 30f * scale - breathLift, x + 19f * scale, groundY - 12f * scale, x + 15f * scale, groundY - 2f * scale)
            close()
        }
        drawPath(body, color = furLight)

        val chest = Path().apply {
            moveTo(x + 6f * scale, groundY - 35f * scale - breathLift)
            quadraticTo(x + 22f * scale, groundY - 26f * scale - breathLift, x + 15f * scale, groundY - 12f * scale)
            quadraticTo(x + 6f * scale, groundY - 18f * scale, x + 6f * scale, groundY - 35f * scale - breathLift)
            close()
        }
        drawPath(chest, color = Color.White)

        drawRoundRect(furLight, Offset(x + 4f * scale, groundY - 16f * scale), Size(6f * scale, 15f * scale), CornerRadius(3f * scale, 3f * scale))
        drawRoundRect(furShade, Offset(x + 11f * scale, groundY - 16f * scale), Size(6f * scale, 15f * scale), CornerRadius(3f * scale, 3f * scale))
        drawOval(furDeep, Offset(x + 3.5f * scale, groundY - 4.5f * scale), Size(8f * scale, 4.8f * scale))
        drawOval(furDeep, Offset(x + 10.5f * scale, groundY - 4.5f * scale), Size(8f * scale, 4.8f * scale))

        val neckPivot = Offset(x + 9f * scale, groundY - 34f * scale - breathLift)
        rotate(degrees = headGazeDeg, pivot = neckPivot) {
            val hx = x + 9f * scale
            val hy = groundY - 45f * scale - breathLift

            val backEar = Path().apply {
                moveTo(hx + 0f * scale, hy - 6f * scale)
                lineTo(hx + 7f * scale, hy - 24f * scale)
                lineTo(hx + 12f * scale, hy - 5f * scale)
                close()
            }
            drawPath(backEar, color = furShade)

            rotate(degrees = earTwitch, pivot = Offset(hx - 4f * scale, hy - 5f * scale)) {
                val frontEar = Path().apply {
                    moveTo(hx - 10f * scale, hy - 3f * scale)
                    lineTo(hx - 9f * scale, hy - 25f * scale)
                    lineTo(hx + 2f * scale, hy - 7f * scale)
                    close()
                }
                drawPath(frontEar, color = furLight)
                val innerEar = Path().apply {
                    moveTo(hx - 7.5f * scale, hy - 6f * scale)
                    lineTo(hx - 7.2f * scale, hy - 20f * scale)
                    lineTo(hx - 1.5f * scale, hy - 8.5f * scale)
                    close()
                }
                drawPath(innerEar, color = earInner)
            }

            drawOval(furLight, Offset(hx - 13f * scale, hy - 11f * scale), Size(25f * scale, 20f * scale))
            val snout = Path().apply {
                moveTo(hx + 7f * scale, hy - 4f * scale)
                lineTo(hx + 19f * scale, hy + 1f * scale)
                quadraticTo(hx + 14f * scale, hy + 7f * scale, hx + 5f * scale, hy + 6f * scale)
                close()
            }
            drawPath(snout, color = Color.White)
            drawOval(darkAcc, Offset(hx + 16.5f * scale, hy - 1.2f * scale), Size(4.2f * scale, 3.2f * scale))

            if (isBlinking) {
                drawLine(darkAcc, Offset(hx + 1.5f * scale, hy - 1.5f * scale), Offset(hx + 6.5f * scale, hy - 1.2f * scale), 1.5f * scale, StrokeCap.Round)
            } else {
                drawCircle(darkAcc, 2.1f * scale, Offset(hx + 4.2f * scale, hy - 1.8f * scale))
                drawCircle(Color.White, 0.75f * scale, Offset(hx + 4.8f * scale, hy - 2.4f * scale))
            }

            // Delicate frosted breath puff drifting up into the cold night air
            if (breathPuffAge in 0f..1.65f) {
                val p = breathPuffAge / 1.65f
                val puffAlpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.42f
                val px = hx + (20f + p * 18f) * scale
                val py = hy + (0f - p * 16f) * scale
                val pr = (2.8f + p * 5.2f) * scale
                drawCircle(Color(0xFFEAF2FF).copy(alpha = puffAlpha), pr, Offset(px, py))
                drawCircle(Color.White.copy(alpha = puffAlpha * 0.65f), pr * 0.62f, Offset(px - pr * 0.4f, py + pr * 0.35f))
            }
        }
    }
}

private fun DrawScope.drawSleepingWhiteWolf(
    x: Float,
    groundY: Float,
    scale: Float,
    breathPhase: Float,
    zProgress: Float,
) {
    val furLight = Color(0xFFF5F8FE)
    val furShade = Color(0xFFC6D5EC)
    val earInner = Color(0xFFD6E2F3)
    val darkAcc = Color(0xFF1A263D)
    val breathRise = (sin(breathPhase) * 0.5f + 0.5f) * 2.2f * scale

    drawOval(Color(0xFF0A1324).copy(alpha = 0.35f), Offset(x - 32f * scale, groundY - 4f * scale), Size(64f * scale, 10f * scale))
    drawOval(furShade, Offset(x - 28f * scale, groundY - 22f * scale - breathRise), Size(46f * scale, 22f * scale))
    val curledTail = Path().apply {
        moveTo(x - 22f * scale, groundY - 12f * scale)
        cubicTo(x - 28f * scale, groundY + 2f * scale, x + 2f * scale, groundY + 4f * scale, x + 16f * scale, groundY - 4f * scale)
        cubicTo(x + 12f * scale, groundY - 11f * scale, x - 6f * scale, groundY - 14f * scale, x - 22f * scale, groundY - 12f * scale)
        close()
    }
    drawPath(curledTail, color = furLight)

    val hx = x + 12f * scale
    val hy = groundY - 12f * scale - breathRise * 0.4f
    val frontEar = Path().apply {
        moveTo(hx - 9f * scale, hy - 3f * scale)
        lineTo(hx - 7f * scale, hy - 20f * scale)
        lineTo(hx + 2f * scale, hy - 7f * scale)
        close()
    }
    drawPath(frontEar, color = furLight)
    val frontInner = Path().apply {
        moveTo(hx - 6.8f * scale, hy - 5.5f * scale)
        lineTo(hx - 6.0f * scale, hy - 15.5f * scale)
        lineTo(hx - 0.5f * scale, hy - 7.5f * scale)
        close()
    }
    drawPath(frontInner, color = earInner)

    drawOval(furLight, Offset(hx - 13f * scale, hy - 8f * scale), Size(24f * scale, 16f * scale))
    drawOval(darkAcc, Offset(x + 20f * scale, hy + 2f * scale), Size(4.2f * scale, 3.2f * scale))
    val eyeArc = Path().apply {
        moveTo(hx + 1f * scale, hy - 0.5f * scale)
        quadraticTo(hx + 4f * scale, hy + 2.4f * scale, hx + 7f * scale, hy - 0.5f * scale)
    }
    drawPath(eyeArc, darkAcc, style = Stroke(1.5f * scale, cap = StrokeCap.Round))

    listOf(0f, 0.35f, 0.70f).forEach { off ->
        val t = (zProgress * 2.5f + off) % 1f
        val alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.78f
        val zSize = (4f + t * 3.5f) * scale
        val zx = hx + 10f * scale + t * 14f * scale
        val zy = hy - 18f * scale - t * 22f * scale
        val zPath = Path().apply {
            moveTo(zx - zSize * 0.5f, zy - zSize * 0.5f)
            lineTo(zx + zSize * 0.5f, zy - zSize * 0.5f)
            lineTo(zx - zSize * 0.5f, zy + zSize * 0.5f)
            lineTo(zx + zSize * 0.5f, zy + zSize * 0.5f)
        }
        drawPath(zPath, Color(0xFFDCE8FC).copy(alpha = alpha), style = Stroke(1.3f * scale, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawWalkingWhiteWolf(
    x: Float,
    groundY: Float,
    scale: Float,
    stepPhase: Float,
) {
    val furLight = Color(0xFFF5F8FE)
    val furShade = Color(0xFFC6D5EC)
    val darkAcc = Color(0xFF1A263D)
    val stride = sin(stepPhase) * 6f * scale
    val bob = abs(cos(stepPhase)) * 1.8f * scale

    drawOval(Color(0xFF0A1324).copy(alpha = 0.32f), Offset(x - 24f * scale, groundY - 3f * scale), Size(48f * scale, 8f * scale))
    drawLine(furShade, Offset(x - 12f * scale, groundY - 12f * scale - bob), Offset(x - 12f * scale - stride, groundY), 4.5f * scale, StrokeCap.Round)
    drawLine(furShade, Offset(x + 8f * scale, groundY - 12f * scale - bob), Offset(x + 8f * scale + stride, groundY), 4.5f * scale, StrokeCap.Round)

    val tail = Path().apply {
        moveTo(x - 16f * scale, groundY - 18f * scale - bob)
        quadraticTo(x - 30f * scale, groundY - 22f * scale + stride * 0.4f, x - 34f * scale, groundY - 12f * scale + stride * 0.5f)
    }
    drawPath(tail, furShade, style = Stroke(7f * scale, cap = StrokeCap.Round))
    drawOval(furLight, Offset(x - 20f * scale, groundY - 26f * scale - bob), Size(38f * scale, 16f * scale))
    drawLine(furLight, Offset(x - 8f * scale, groundY - 12f * scale - bob), Offset(x - 8f * scale + stride, groundY), 4.5f * scale, StrokeCap.Round)
    drawLine(furLight, Offset(x + 12f * scale, groundY - 12f * scale - bob), Offset(x + 12f * scale - stride, groundY), 4.5f * scale, StrokeCap.Round)

    val hx = x + 18f * scale
    val hy = groundY - 27f * scale - bob
    val ear1 = Path().apply {
        moveTo(hx - 6f * scale, hy - 5f * scale)
        lineTo(hx - 3f * scale, hy - 18f * scale)
        lineTo(hx + 3f * scale, hy - 7f * scale)
        close()
    }
    drawPath(ear1, furLight)
    drawOval(furLight, Offset(hx - 8f * scale, hy - 9f * scale), Size(18f * scale, 14f * scale))
    val snout = Path().apply {
        moveTo(hx + 6f * scale, hy - 4f * scale)
        lineTo(hx + 16f * scale, hy - 1f * scale)
        lineTo(hx + 6f * scale, hy + 4f * scale)
        close()
    }
    drawPath(snout, furLight)
    drawCircle(darkAcc, 1.8f * scale, Offset(hx + 15f * scale, hy - 1f * scale))
    drawCircle(darkAcc, 1.6f * scale, Offset(hx + 3.5f * scale, hy - 3f * scale))
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SerigalaBackgroundPreview() {
    SerigalaAnimatedBackground(showWolfAndHills = true)
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun SerigalaSaldoCardPreview() {
    Box(
        Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(28.dp)),
    ) {
        SerigalaSaldoCardBackground()
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun SerigalaNominalSunyiPreview() {
    Box(
        Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .height(126.dp)
            .clip(RoundedCornerShape(24.dp)),
    ) {
        SerigalaNominalCardBackground(style = SerigalaNominalStyle.SUNYI)
    }
}
