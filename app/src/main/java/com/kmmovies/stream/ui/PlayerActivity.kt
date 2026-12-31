package com.kmmovies.stream.ui

import android.app.PictureInPictureParams
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import com.kmmovies.stream.data.Prefs
import com.kmmovies.stream.data.Progress
import com.kmmovies.stream.data.Source
import com.kmmovies.stream.data.StreamResolver
import com.kmmovies.stream.util.Net
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

data class AudioTrack(val group: Int, val index: Int, val label: String)

class PlayerActivity : ComponentActivity() {

    private var player: ExoPlayer? = null
    private var trackSelector: DefaultTrackSelector? = null
    private var title = ""
    private var slug = ""
    private var poster = ""
    private var sources: List<Source> = emptyList()
    private var quality = ""
    private var resumeMs = 0L
    private var localPath: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = intent.getStringExtra("title").orEmpty()
        slug = intent.getStringExtra("slug").orEmpty()
        poster = intent.getStringExtra("poster").orEmpty()
        quality = intent.getStringExtra("quality").orEmpty()
        localPath = intent.getStringExtra("localPath")
        sources = runCatching {
            Json.decodeFromString<List<Source>>(intent.getStringExtra("sources").orEmpty())
        }.getOrDefault(emptyList())

        setContent {
            MaterialTheme {
                PlayerScreen(
                    quality = quality,
                    qualities = sources.map { it.label },
                    onPickQuality = { switchQuality(it) },
                    onAttach = { v -> player?.let { v.player = it } },
                    onAudio = { audioTracks() },
                    onPickAudio = { g, i -> selectAudio(g, i) },
                    onBack = { finish() },
                    onPip = { enterPip() },
                )
            }
        }
        start(quality.ifBlank { sources.firstOrNull()?.label.orEmpty() })
    }

    private fun buildPlayer(): ExoPlayer {
        val http = OkHttpDataSource.Factory(Net.client)
            .setUserAgent(Net.UA)
            .setDefaultRequestProperties(mapOf("Referer" to Net.CLOUD + "/"))
        val ts = DefaultTrackSelector(this).apply {
            setParameters(buildUponParameters().setPreferredTextLanguage("en"))
        }
        trackSelector = ts
        return ExoPlayer.Builder(this)
            .setTrackSelector(ts)
            .setMediaSourceFactory(DefaultMediaSourceFactory(http))
            .build()
            .also { p ->
                p.setHandleAudioBecomingNoisy(true)
                p.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) {
                        if (state == Player.STATE_READY && resumeMs > 0) {
                            p.seekTo(resumeMs); resumeMs = 0
                        }
                    }
                })
            }
    }

    private fun start(label: String) {
        val local = localPath
        lifecycleScope.launch {
            val uri = when {
                local != null -> Uri.fromFile(java.io.File(local))
                else -> {
                    val src = sources.firstOrNull { it.label == label } ?: return@launch
                    val url = StreamResolver.resolve(src.cloudId).getOrNull() ?: return@launch
                    Uri.parse(url)
                }
            }
            if (local == null) {
                resumeMs = Prefs(this@PlayerActivity).progress()
                    .firstOrNull { it.slug == slug }?.positionMs ?: 0L
            }
            if (player == null) player = buildPlayer()
            player?.apply {
                setMediaItem(MediaItem.fromUri(uri))
                prepare()
                playWhenReady = true
            }
        }
    }

    private fun switchQuality(label: String) {
        resumeMs = player?.currentPosition ?: 0L
        player?.stop(); player?.clearMediaItems()
        quality = label
        start(label)
    }

    private fun audioTracks(): List<AudioTrack> {
        val p = player ?: return emptyList()
        val out = mutableListOf<AudioTrack>()
        p.currentTracks.groups.forEachIndexed { gi, g ->
            if (g.type == C.TRACK_TYPE_AUDIO) for (i in 0 until g.length) {
                val f = g.getTrackFormat(i)
                out += AudioTrack(gi, i, f.label ?: f.language ?: "Track ${i + 1}")
            }
        }
        return out
    }

    private fun selectAudio(group: Int, index: Int) {
        val p = player ?: return
        val ts = trackSelector ?: return
        val g = p.currentTracks.groups.getOrNull(group) ?: return
        ts.setParameters(ts.buildUponParameters()
            .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, index)))
    }

    private fun enterPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enterPictureInPictureMode(
                PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
        }
    }

    override fun onUserLeaveHint() { super.onUserLeaveHint(); enterPip() }

    override fun onPause() { super.onPause(); player?.pause(); save() }

    override fun onDestroy() { save(); player?.release(); player = null; super.onDestroy() }

    private fun save() {
        val p = player ?: return
        val dur = p.duration
        if (dur <= 0 || slug.isBlank() || localPath != null) return
        val ctx = applicationContext
        val pos = p.currentPosition
        lifecycleScope.launch { Prefs(ctx).saveProgress(Progress(slug, title, poster, pos, dur)) }
    }
}

@Composable
private fun PlayerScreen(
    quality: String,
    qualities: List<String>,
    onPickQuality: (String) -> Unit,
    onAttach: (PlayerView) -> Unit,
    onAudio: () -> List<AudioTrack>,
    onPickAudio: (Int, Int) -> Unit,
    onBack: () -> Unit,
    onPip: () -> Unit,
) {
    var panel by remember { mutableStateOf<String?>(null) }
    var tracks by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx -> PlayerView(ctx).apply {
                useController = true
                setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)
                setBackgroundColor(android.graphics.Color.BLACK)
            } },
            update = { v -> onAttach(v) },
            modifier = Modifier.fillMaxSize()
        )
        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("X", color = Color.White, fontSize = 20.sp) }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { panel = if (panel == "audio") null else "audio"; tracks = onAudio() }) {
                    Text("Audio", color = Color.White)
                }
                TextButton(onClick = { panel = if (panel == "q") null else "q" }) {
                    Text(quality.ifBlank { "Quality" }, color = Color.White)
                }
                TextButton(onClick = onPip) { Text("PiP", color = Color.White) }
            }
        }
        panel?.let { which ->
            Column(Modifier.align(Alignment.CenterEnd).width(190.dp)
                .background(Color(0xE6101010)).padding(10.dp)
                .verticalScroll(rememberScrollState())) {
                Text(if (which == "q") "Quality" else "Audio track", color = Color.White, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                if (which == "q") {
                    qualities.forEach { q ->
                        Text(if (q == quality) "-> $q" else "   $q", color = Color.White,
                            modifier = Modifier.fillMaxWidth()
                                .clickable { panel = null; onPickQuality(q) }
                                .padding(vertical = 7.dp))
                    }
                } else {
                    if (tracks.isEmpty()) Text("No alternate tracks", color = Color.Gray, fontSize = 12.sp)
                    tracks.forEach { t ->
                        Text(t.label, color = Color.White,
                            modifier = Modifier.fillMaxWidth()
                                .clickable { panel = null; onPickAudio(t.group, t.index) }
                                .padding(vertical = 7.dp))
                    }
                }
            }
        }
    }
}