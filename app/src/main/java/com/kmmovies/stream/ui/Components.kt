package com.kmmovies.stream.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kmmovies.stream.data.Movie
import com.kmmovies.stream.data.Progress
import com.kmmovies.stream.ui.theme.Accent
import com.kmmovies.stream.ui.theme.Ink

@Composable
fun PosterCard(movie: Movie, width: Int = 124, onClick: () -> Unit) {
    Column(Modifier.width(width.dp).clickable(onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            AsyncImage(movie.poster, movie.title, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize())
            if (movie.badge.isNotBlank()) {
                Text(movie.badge.take(12), fontSize = 8.sp, color = Color.White,
                    modifier = Modifier.padding(6.dp)
                        .background(Accent.copy(alpha = .9f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp))
            }
        }
        Text(movie.title, fontSize = 12.sp, maxLines = 2, color = Color.White,
            modifier = Modifier.padding(top = 6.dp))
        Text(
            listOf(movie.year, movie.rating.takeIf { it.isNotBlank() }?.let { "star $it" })
                .filterNotNull().filter { it.isNotBlank() }.joinToString(" - "),
            fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun RowHeader(title: String) {
    Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp,
        modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 8.dp))
}

@Composable
fun ContinueCard(p: Progress, onClick: () -> Unit) {
    Column(Modifier.width(150.dp).clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)) {
            AsyncImage(p.poster, null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize())
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp)
                .background(Color(0xFF444444))) {
                Box(Modifier.fillMaxWidth(p.fraction.coerceIn(0f, 1f)).fillMaxHeight()
                    .background(Accent))
            }
        }
        Text(p.title, fontSize = 11.sp, color = Color.White, maxLines = 1,
            modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun HeroBanner(movie: Movie, onPlay: () -> Unit, onInfo: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(420.dp)) {
        AsyncImage(movie.poster, null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color.Transparent, Ink.copy(alpha = .4f), Ink))))
        Column(Modifier.align(Alignment.BottomCenter).padding(16.dp).fillMaxWidth()) {
            Text(movie.title, color = Color.White, fontSize = 26.sp,
                fontWeight = FontWeight.Black, lineHeight = 30.sp)
            Text(listOf(movie.year, movie.languages).filter { it.isNotBlank() }.joinToString(" - "),
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp,
                modifier = Modifier.padding(vertical = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.Button(onClick = onPlay,
                    shape = RoundedCornerShape(6.dp)) { Text("Play", fontWeight = FontWeight.Bold) }
                androidx.compose.material3.OutlinedButton(onClick = onInfo,
                    shape = RoundedCornerShape(6.dp)) { Text("More Info", color = Color.White) }
            }
        }
    }
}