@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.cortinazone.app.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.cortinazone.app.domain.model.StreamRequest
import com.cortinazone.app.ui.components.tvFocusBorder
import com.cortinazone.app.ui.i18n.t
import com.cortinazone.app.ui.i18n.tf
import com.cortinazone.app.ui.theme.AccentOrange
import com.cortinazone.app.ui.theme.TextSoft

@Composable
fun PlayerScreen(
    onBack: () -> Unit,
    vm: PlayerViewModel = viewModel(factory = PlayerViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    ImmersiveMode()

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when (val s = state) {
            PlayerUiState.Loading ->
                CircularProgressIndicator(Modifier.align(Alignment.Center), color = AccentOrange)

            is PlayerUiState.Ready ->
                VideoSurface(
                    request = s.request,
                    title = vm.nowPlaying?.title,
                    onError = vm::onPlaybackError,
                )

            is PlayerUiState.Error ->
                Column(
                    Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(s.message, color = Color.White, fontSize = 18.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = vm::load, modifier = Modifier.tvFocusBorder()) { Text(t("Réessayer")) }
                        OutlinedButton(onClick = onBack, modifier = Modifier.tvFocusBorder()) { Text(t("Retour"), color = TextSoft) }
                    }
                }
        }
    }
}

@Composable
private fun VideoSurface(
    request: StreamRequest,
    title: String?,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var controllerVisible by remember { mutableStateOf(true) }

    val player = remember(request) {
        val ua = request.headers["User-Agent"]
        val dataSource = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
            .setDefaultRequestProperties(request.headers - "User-Agent")
            .apply { if (ua != null) setUserAgent(ua) }

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context).setDataSourceFactory(dataSource))
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(request.url))
                playWhenReady = true
                prepare()
            }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val http = error.cause as? HttpDataSource.InvalidResponseCodeException
                onError(
                    http?.let { tf("Le serveur a répondu HTTP %s", it.responseCode) }
                        ?: tf("Lecture impossible (%s)", error.errorCodeName)
                )
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_START -> player.play()
                else -> Unit
            }
        }
        player.addListener(listener)
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.removeListener(listener)
            player.release()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
                    controllerShowTimeoutMs = 4000
                    keepScreenOn = true
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    isFocusable = true
                    isFocusableInTouchMode = true
                    setControllerVisibilityListener(
                        PlayerView.ControllerVisibilityListener { v -> controllerVisible = (v == View.VISIBLE) }
                    )
                    post { requestFocus() }   // la télécommande (D-pad) pilote les commandes
                }
            },
            update = { it.player = player },
        )
        if (controllerVisible && title != null) {
            Text(
                title,
                color = Color.White,
                fontSize = 16.sp,
                modifier = Modifier.align(Alignment.TopStart).padding(24.dp),
            )
        }
    }
}

/** Plein écran immersif pendant la lecture ; les barres système reviennent en quittant l'écran. */
@Composable
private fun ImmersiveMode() {
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
