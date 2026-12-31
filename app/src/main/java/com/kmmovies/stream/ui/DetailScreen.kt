package com.kmmovies.stream.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kmmovies.stream.data.*
import com.kmmovies.stream.ui.theme.Ink
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(
    slug: String,
    repo: Repository,
    prefs: Prefs,
    onBack: () -> Unit,
    onPlay: (MovieDetail, String, List<Source>) -> Unit,
) {
    val ctx = LocalContext.current
    var d by remember { mutableStateOf<MovieDetail?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }
    var epIndex by remember { mutableStateOf<Int?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(slug) {
        runCatching { repo.detail(slug) }.onSuccess { d = it }.onFailure { error = it.message }
        saved = prefs.watchlist().contains(slug)
    }

    val detail = d
    if (detail == null) {
        Box(Modifier.fillMaxSize().background(Ink), contentAlignment = Alignment.Center) {
            if (error != null) Text("Failed: $error", color = Color.White) else CircularProgressIndicator()
        }
        return
    }

    val active: List<Source> =
        if (epIndex != null) detail.episodes.getOrNull(epIndex!!)?.sources ?: emptyList()
        else detail.sources

    Column(Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(240.dp)) {
            AsyncImage(detail.poster, null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, Ink))))
            TextButton(onClick = onBack, modifier = Modifier.padding(4.dp)) {
                Text("Back", color = Color.White)
            }
        }

        Column(Modifier.padding(16.dp)) {
            Text(detail.title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
            Text(listOf(detail.year, detail.runtime,
                    detail.rating.takeIf { it.isNotBlank() }?.let { "star $it" })
                    .filterNotNull().filter { it.isNotBlank() }.joinToString(" - "),
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val src = active.firstOrNull { it.label == "1080p" } ?: active.firstOrNull()
                        if (src != null) onPlay(detail, src.label, active)
                    },
                    enabled = active.isNotEmpty(), shape = RoundedCornerShape(6.dp)
                ) { Text("Play", fontWeight = FontWeight.Bold) }

                OutlinedButton(
                    onClick = { scope.launch { saved = prefs.toggleWatch(slug) } },
                    shape = RoundedCornerShape(6.dp)
                ) { Text(if (saved) "Saved" else "+ My List", color = Color.White) }
            }

            if (detail.overview.isNotBlank()) {
                Text(detail.overview, color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.padding(top = 14.dp))
            }
            if (detail.genres.isNotEmpty()) {
                Text(detail.genres.joinToString(" - "), color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
            }
            if (detail.cast.isNotEmpty()) {
                Text("Cast", color = Color.White, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 16.dp))
                Text(detail.cast.joinToString(", "), color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp)
            }

            if (detail.episodes.isNotEmpty()) {
                Text("Episodes", color = Color.White, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(detail.episodes) { i, e ->
                        FilterChip(
                            selected = epIndex == i,
                            onClick = { epIndex = i },
                            label = { Text(e.title.take(18), fontSize = 11.sp) }
                        )
                    }
                }
            }

            Text(if (epIndex != null) "Quality - episode" else "Quality",
                color = Color.White, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))

            if (active.isEmpty()) {
                Text("No 720p/1080p links here yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            } else {
                active.forEach { s ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                        .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(s.label, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(s.size, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val ok = Downloads.enqueue(ctx, slug, detail.title, s.label, s.cloudId)
                                    toast = if (ok) "Downloading ${s.label}" else "Download failed"
                                }
                            }, shape = RoundedCornerShape(6.dp)) { Text("DL") }
                            Button(onClick = {
                                scope.launch { prefs.setQuality(s.label) }
                                onPlay(detail, s.label, active)
                            }, shape = RoundedCornerShape(6.dp)) { Text("Play") }
                        }
                    }
                }
            }

            toast?.let {
                Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 10.dp))
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}