package com.kmmovies.stream.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.store by preferencesDataStore("km_prefs")
private val json = Json { ignoreUnknownKeys = true }

class Prefs(private val ctx: Context) {
    private val WATCH = stringPreferencesKey("watchlist")
    private val PROG = stringPreferencesKey("progress")
    private val LATEST = stringPreferencesKey("latest")
    private val KNOWN = stringPreferencesKey("known")
    private val QUALITY = stringPreferencesKey("quality")

    suspend fun watchlist(): Set<String> =
        ctx.store.data.map { it[WATCH] ?: "" }.first().split('\n').filter { it.isNotBlank() }.toSet()

    suspend fun toggleWatch(slug: String): Boolean {
        val cur = watchlist().toMutableSet()
        val added = if (cur.contains(slug)) false.also { cur.remove(slug) } else true.also { cur.add(slug) }
        ctx.store.edit { it[WATCH] = cur.joinToString("\n") }
        return added
    }

    suspend fun progress(): List<Progress> =
        ctx.store.data.map { it[PROG] ?: "" }.first().split('\n').filter { it.isNotBlank() }
            .mapNotNull { runCatching { json.decodeFromString<Progress>(it) }.getOrNull() }
            .filter { it.fraction < 0.95f }.sortedByDescending { it.positionMs }

    suspend fun saveProgress(p: Progress) {
        val all = progress().filterNot { it.slug == p.slug } + p
        ctx.store.edit { it[PROG] = all.joinToString("\n") { x -> json.encodeToString(x) } }
    }

    suspend fun cacheLatest(list: List<Movie>) {
        ctx.store.edit { it[LATEST] = json.encodeToString(list) }
    }

    suspend fun cachedLatest(): List<Movie> {
        val raw = ctx.store.data.map { it[LATEST] ?: "" }.first()
        return if (raw.isBlank()) emptyList()
        else runCatching { json.decodeFromString<List<Movie>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun diffNew(list: List<Movie>): List<Movie> {
        val known = ctx.store.data.map { it[KNOWN] ?: "" }.first()
            .split('\n').filter { it.isNotBlank() }.toSet()
        val fresh = if (known.isEmpty()) emptyList() else list.filter { it.slug !in known }
        ctx.store.edit { it[KNOWN] = list.take(400).joinToString("\n") { m -> m.slug } }
        return fresh
    }

    suspend fun quality(): String = ctx.store.data.map { it[QUALITY] ?: "1080p" }.first()
    suspend fun setQuality(q: String) { ctx.store.edit { it[QUALITY] = q } }
}