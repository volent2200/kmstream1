package com.kmmovies.stream.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kmmovies.stream.data.Movie
import com.kmmovies.stream.data.Prefs
import com.kmmovies.stream.data.Repository

@Composable
fun LibraryScreen(repo: Repository, prefs: Prefs, onOpen: (String) -> Unit) {
    var items by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val slugs = prefs.watchlist()
        items = if (slugs.isEmpty()) emptyList() else repo.bySlugs(slugs)
        loading = false
    }

    if (loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Your list is empty. Tap + My List on a title.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(110.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) { items(items, key = { it.slug }) { m -> PosterCard(m, 110) { onOpen(m.slug) } } }
}