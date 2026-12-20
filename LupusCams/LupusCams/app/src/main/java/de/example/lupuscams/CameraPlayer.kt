package de.example.lupuscams

import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

/**
 * Zeigt einen RTSP-Livestream. RTP läuft über TCP, das ist durch VPN-Tunnel am stabilsten.
 * muted = true schaltet die Tonspur ganz ab (Kacheln); false spielt den Ton ab (Vollbild).
 * reloadKey: wird er erhöht, verbindet sich der Player neu.
 * onError: wird mit einer kurzen Fehlerbeschreibung aufgerufen.
 *
 * Meldet der Hardware-Decoder des Handys einen Fehler (z. B. "Decoder failed: c2.exynos.hevc.decoder"),
 * startet der Player einmal automatisch neu und nutzt dann einen Software-Decoder.
 */
@OptIn(UnstableApi::class)
@Composable
fun ExoCameraPlayer(
    uri: Uri,
    modifier: Modifier = Modifier,
    muted: Boolean = true,
    reloadKey: Int = 0,
    useUdp: Boolean = false,
    onError: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    var buffering by remember(uri, reloadKey) { mutableStateOf(true) }
    var error by remember(uri, reloadKey) { mutableStateOf<String?>(null) }
    var softwareOnly by remember(uri, reloadKey) { mutableStateOf(false) }

    val player = remember(uri, reloadKey, softwareOnly, useUdp) {
        val renderers = DefaultRenderersFactory(context).apply {
            setEnableDecoderFallback(true)
            if (softwareOnly) {
                setMediaCodecSelector { mimeType, secure, tunneling ->
                    val all = MediaCodecSelector.DEFAULT.getDecoderInfos(mimeType, secure, tunneling)
                    val soft = all.filter { it.softwareOnly }
                    if (soft.isNotEmpty()) soft else all
                }
            }
        }
        ExoPlayer.Builder(context, renderers)
            .setMediaSourceFactory(
                RtspMediaSource.Factory()
                    .setForceUseRtpTcp(!useUdp)
                    .setTimeoutMs(10_000)
            )
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(uri))
                playWhenReady = true
                prepare()
            }
    }

    LaunchedEffect(player, muted) {
        try {
            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, muted)
                .build()
        } catch (e: Exception) {
            // Player wurde in der Zwischenzeit schon freigegeben
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING || state == Player.STATE_IDLE
                if (state == Player.STATE_READY) error = null
            }

            override fun onPlayerError(e: PlaybackException) {
                val decoderProblem =
                    e.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
                        e.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                        e.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ||
                        e.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES
                if (decoderProblem && !softwareOnly) {
                    // Einmal mit Software-Decoder neu versuchen
                    softwareOnly = true
                    buffering = true
                    return
                }
                val cause = e.cause?.message?.take(80)
                val text = if (cause.isNullOrBlank()) e.errorCodeName else "${e.errorCodeName}: $cause"
                error = "Keine Verbindung ($text)"
                buffering = false
                onError?.invoke(text)
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                (android.view.LayoutInflater.from(ctx)
                    .inflate(R.layout.player_view_texture, null, false) as PlayerView).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    this.player = player
                }
            },
            update = { it.player = player },
        )
        when {
            error != null -> Text(error!!, color = Color.White, modifier = Modifier.padding(8.dp))
            buffering -> CircularProgressIndicator(color = Color.White)
        }
    }
}
