package com.kasku.app.ui

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import com.kasku.app.R
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun SplashScreen(
    isReady: Boolean = true,
    onSplashFinished: () -> Unit,
) {
    var isFadingOut by remember { mutableStateOf(value = false) }
    var isFinished by remember { mutableStateOf(value = false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(value = null) }

    val alphaAnim by animateFloatAsState(
        targetValue = if (isFadingOut) 0f else 1f,
        animationSpec = tween(durationMillis = 400),
        label = "splash_fade",
        finishedListener = {
            if (isFadingOut && !isFinished) {
                isFinished = true
                onSplashFinished()
            }
        },
    )

    fun startFadeOut() {
        if (!isFadingOut) {
            isFadingOut = true
        }
    }

    // Safety fallback timeout (max 7 seconds)
    LaunchedEffect(Unit) {
        delay(7000.milliseconds)
        startFadeOut()
    }

    // Monitor position in coroutine (ringan & tidak membebankan thread UI)
    LaunchedEffect(mediaPlayer, isReady) {
        val player = mediaPlayer ?: return@LaunchedEffect
        while (!isFadingOut) {
            try {
                if (player.isPlaying && player.currentPosition >= 5200) {
                    player.pause()
                    startFadeOut()
                    break
                }
            } catch (_: Exception) {
            }
            delay(50.milliseconds)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            } catch (_: Exception) {
            }
            mediaPlayer = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(alphaAnim)
            .background(Ink)
            .clickable { startFadeOut() },
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                            try {
                                val s = Surface(st)
                                val mp = MediaPlayer().apply {
                                    setDataSource(ctx, ("android.resource://" + ctx.packageName + "/" + R.raw.kasku_loading).toUri())
                                    setSurface(s)
                                    isLooping = false
                                    setOnCompletionListener {
                                        startFadeOut()
                                    }
                                    setOnErrorListener { _, _, _ ->
                                        startFadeOut()
                                        true
                                    }
                                    prepareAsync()
                                    setOnPreparedListener {
                                        start()
                                    }
                                }
                                mediaPlayer = mp
                            } catch (_: Exception) {
                                startFadeOut()
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {}
                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            try {
                                mediaPlayer?.stop()
                                mediaPlayer?.release()
                            } catch (_: Exception) {
                            }
                            mediaPlayer = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
