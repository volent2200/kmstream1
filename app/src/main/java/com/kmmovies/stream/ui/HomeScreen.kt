package com.kmmovies.stream.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kmmovies.stream.data.Movie
import com.kmmovies.stream.data.Prefs
import com.kmmovies.stream.data.Progress
import com.kmmovies.stream.data.Repository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(repo: Repository, prefs: Prefs, onOpen: (String) -> Unit) {
    var rows by remember { mutableStateOf<List<Pair<String, List<Movie>>>>(emptyList()) }
    var hero by remember { mutableStateOf<Movie?>(null) }
    var cont by remember { mutableStateOf<List<Progress>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun load() {
        error = null
        repo.cachedHome().takeIf { it.isNotEmpty() }?.let { hero = it.first() }
        cont = prefs.progress()
        runCatching { repo.home() }
            .onSuccess { list -> rows = list; hero = list.firstOrNull()?.second?.firstOrNull() ?: hero }
            .onFailure { error = it.message }
        loading = false
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("KM STREAM", color = MaterialTheme.colorScheme.primary) },
                actions = {
                    TextButton(onClick = { scope.launch { loading = true; load() } }) { Text("Refresh") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { pad ->
        if (loading && rows.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        LazyColumn(Modifier.fillMaxSize().padding(pad)) {
            hero?.let { m -> item { HeroBanner(m, { onOpen(m.slug) }, { onOpen(m.slug) }) } }
            if (cont.isNotEmpty()) {
                item { RowHeader("Continue Watching") }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(cont) { p -> ContinueCard(p) { onOpen(p.slug) } }
                    }
                }
            }
            rows.forEach { (t, list) ->
                item { RowHeader(t) }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(list, key = { it.slug }) { m -> PosterCard(m) { onOpen(m.slug) } }
                    }
                }
            }
            error?.let {
                item {
                    Text("Could not refresh: $it", color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp))
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}