package de.example.lupuscams

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

/**
 * Zeigt einen Kamerastream. Wählt je nach Kameraeinstellung den Standard-Abspieler (Media3/ExoPlayer)
 * oder den VLC-Abspieler (libVLC), der bei manchen Kameras (z. B. Tapo C200) ruhiger läuft.
 */
@Composable
fun CameraPlayer(
    uri: Uri,
    modifier: Modifier = Modifier,
    muted: Boolean = true,
    reloadKey: Int = 0,
    useUdp: Boolean = false,
    useVlc: Boolean = false,
    onError: ((String) -> Unit)? = null,
) {
    if (useVlc) {
        VlcCameraPlayer(
            uri = uri,
            modifier = modifier,
            muted = muted,
            reloadKey = reloadKey,
            useUdp = useUdp,
            onError = onError,
        )
    } else {
        ExoCameraPlayer(
            uri = uri,
            modifier = modifier,
            muted = muted,
            reloadKey = reloadKey,
            useUdp = useUdp,
            onError = onError,
        )
    }
}

@Composable
private fun VlcCameraPlayer(
    uri: Uri,
    modifier: Modifier,
    muted: Boolean,
    reloadKey: Int,
    useUdp: Boolean,
    onError: ((String) -> Unit)?,
) {
    val context = LocalContext.current
    var buffering by remember(uri, reloadKey, useUdp) { mutableStateOf(true) }
    var error by remember(uri, reloadKey, useUdp) { mutableStateOf<String?>(null) }

    val libVlc = remember(uri, reloadKey, useUdp) {
        val args = arrayListOf("--network-caching=500", "--no-stats")
        if (!useUdp) args.add("--rtsp-tcp")
        LibVLC(context.applicationContext, args)
    }

    val mediaPlayer = remember(libVlc) {
        MediaPlayer(libVlc).also { p ->
            val media = Media(libVlc, uri)
            // Kacheln (stumm gestartet) brauchen keine Tonspur
            if (muted) media.addOption(":no-audio")
            p.media = media
            media.release()
        }
    }

    LaunchedEffect(mediaPlayer, muted) {
        try {
            mediaPlayer.volume = if (muted) 0 else 100
        } catch (e: Exception) {
            // Player schon freigegeben
        }
    }

    DisposableEffect(mediaPlayer) {
        mediaPlayer.setEventListener(object : MediaPlayer.EventListener {
            override fun onEvent(event: MediaPlayer.Event) {
                when (event.type) {
                    MediaPlayer.Event.Playing -> {
                        buffering = false
                        error = null
                    }

                    MediaPlayer.Event.Buffering -> buffering = event.buffering < 100f

                    MediaPlayer.Event.EncounteredError -> {
                        error = "Keine Verbindung (VLC)"
                        buffering = false
                        onError?.invoke("VLC")
                    }
                }
            }
        })
        onDispose {
            try {
                mediaPlayer.setEventListener(null)
                mediaPlayer.stop()
                mediaPlayer.detachViews()
                mediaPlayer.release()
                libVlc.release()
            } catch (e: Exception) {
                // beim Beenden ignorieren
            }
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        key(mediaPlayer) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    VLCVideoLayout(ctx).also { layout ->
                        // true = TextureView, damit sich das Bild per Zoom vergrößern lässt
                        mediaPlayer.attachViews(layout, null, false, true)
                        mediaPlayer.videoScale = MediaPlayer.ScaleType.SURFACE_BEST_FIT
                        mediaPlayer.play()
                    }
                },
            )
        }
        when {
            error != null -> Text(error!!, color = Color.White, modifier = Modifier.padding(8.dp))
            buffering -> CircularProgressIndicator(color = Color.White)
        }
    }
}
