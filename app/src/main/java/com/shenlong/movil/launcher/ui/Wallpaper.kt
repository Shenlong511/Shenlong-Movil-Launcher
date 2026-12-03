package com.shenlong.movil.launcher.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.LayoutInflater
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.shenlong.movil.launcher.R
import com.shenlong.movil.launcher.data.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Fondos incluidos en el APK (carpeta assets). */
object Wallpapers {
    val imageNames = listOf(
        "Nebulosa Magenta", "Atardecer Synthwave", "Aurora Boreal", "Plasma Neón", "Anillos de Energía",
        "Láser Cruzado", "Lava Fuego", "Ondas Arcoíris", "Hiperespacio", "Lluvia Digital"
    )
    val videoNames = listOf(
        "Plasma Neón", "Aurora Viva", "Synthwave Infinito", "Pulso de Anillos", "Lluvia Digital",
        "Salto al Hiperespacio", "Lava Líquida", "Ondas Arcoíris", "Rejilla Láser", "Nebulosa Viva"
    )

    fun imageAsset(i: Int) = "backgrounds/i%02d.jpg".format(i + 1)
    fun videoAsset(i: Int) = "videos/v%02d.mp4".format(i + 1)
    fun imageThumb(i: Int) = "thumbs/i%02d.jpg".format(i + 1)
    fun videoThumb(i: Int) = "thumbs/v%02d.jpg".format(i + 1)
}

/** Lee una miniatura/imagen de assets. */
suspend fun loadAssetBitmap(ctx: Context, path: String, reqW: Int = 0, reqH: Int = 0): Bitmap? =
    withContext(Dispatchers.IO) {
        try {
            decodeSampled({ ctx.assets.open(path) }, reqW, reqH)
        } catch (e: Exception) {
            null
        }
    }

suspend fun loadUriBitmap(ctx: Context, uri: Uri, reqW: Int, reqH: Int): Bitmap? =
    withContext(Dispatchers.IO) {
        try {
            decodeSampled({ ctx.contentResolver.openInputStream(uri)!! }, reqW, reqH)
        } catch (e: Throwable) {
            null
        }
    }

private fun decodeSampled(open: () -> java.io.InputStream, reqW: Int, reqH: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open().use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    if (reqW > 0 && reqH > 0) {
        while (bounds.outWidth / (sample * 2) >= reqW && bounds.outHeight / (sample * 2) >= reqH) sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return open().use { BitmapFactory.decodeStream(it, null, opts) }
}

@Composable
fun WallpaperLayer(settings: LauncherSettings, videoActive: Boolean, modifier: Modifier = Modifier) {
    val type = settings.wallpaperType
    val idx = settings.wallpaperIndex
    val uriStr = settings.wallpaperUri
    val dim = settings.dimLevel.coerceIn(0f, 0.9f)

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        when (type) {
            "image" -> AssetImage(Wallpapers.imageAsset(idx.coerceIn(0, 9)))
            "localImage" -> if (uriStr.isNotBlank()) LocalImage(uriStr) else AssetImage(Wallpapers.imageAsset(0))
            "video" -> VideoBackground("asset:///" + Wallpapers.videoAsset(idx.coerceIn(0, 9)), videoActive, settings.videoBatterySaver)
            "localVideo" -> if (uriStr.isNotBlank()) VideoBackground(uriStr, videoActive, settings.videoBatterySaver)
            else AssetImage(Wallpapers.imageAsset(0))
            else -> Unit
        }
        if (dim > 0f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
        }
    }
}

@Composable
private fun AssetImage(path: String) {
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, path) { value = loadAssetBitmap(ctx, path, 1080, 1920) }
    bmp?.let {
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
private fun LocalImage(uri: String) {
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, uri) { value = loadUriBitmap(ctx, Uri.parse(uri), 1440, 2560) }
    bmp?.let {
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}

/**
 * Video en bucle, sin sonido y recortado para llenar la pantalla.
 * Con "ahorro de batería" se pausa cuando el launcher no está visible.
 */
@Composable
private fun VideoBackground(uri: String, active: Boolean, batterySaver: Boolean) {
    val ctx = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val player = remember(uri) {
        ExoPlayer.Builder(ctx).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
        }
    }
    val resumed = remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    val shouldPlay = rememberUpdatedState(active && (resumed.value || !batterySaver))

    DisposableEffect(lifecycle, player) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_START) resumed.value = true
            if (e == Lifecycle.Event.ON_STOP) resumed.value = false
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    DisposableEffect(player) { onDispose { player.release() } }

    // Cada recomposición sincroniza reproducir/pausar.
    player.playWhenReady = shouldPlay.value

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { c ->
            (LayoutInflater.from(c).inflate(R.layout.wallpaper_player, null) as PlayerView).apply {
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                useController = false
                this.player = player
            }
        },
        update = { it.player = player }
    )
}
