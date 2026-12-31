package com.kmmovies.stream.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class Repository(private val prefs: Prefs) {

    private fun <T> io(block: () -> T) = withContext(Dispatchers.IO) { block() }

    suspend fun home(): List<Pair<String, List<Movie>>> = io {
        val latest = KmScraper.latest()
        prefs.cacheLatest(latest)
        listOf(
            "New Releases" to latest,
            "Trending Now" to KmScraper.trending(),
            "Bollywood" to KmScraper.category("bollywood"),
            "Hollywood" to KmScraper.category("hollywood"),
            "South Indian" to KmScraper.category("south"),
            "4K Ultra HD" to KmScraper.category("4k"),
            "Series" to KmScraper.category("tv-series"),
        ).filter { it.second.isNotEmpty() }
    }

    suspend fun cachedHome(): List<Movie> = prefs.cachedLatest()
    suspend fun detail(slug: String): MovieDetail = io { KmScraper.detail(slug) }
    suspend fun search(q: String): List<Movie> = io { KmScraper.search(q) }

    suspend fun bySlugs(slugs: Set<String>): List<Movie> = io {
        slugs.mapNotNull { s -> runCatching { KmScraper.detail(s) }.getOrNull() }
            .map { Movie(it.slug, it.title, it.year, it.poster) }
    }
}