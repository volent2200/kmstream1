package com.kmmovies.stream.data

import kotlinx.serialization.Serializable

@Serializable
data class Movie(
    val slug: String,
    val title: String,
    val year: String = "",
    val poster: String = "",
    val badge: String = "",
    val rating: String = "",
    val languages: String = "",
    val isSeries: Boolean = false,
)

@Serializable
data class Source(val label: String, val size: String, val cloudId: String)

@Serializable
data class Episode(val title: String, val sources: List<Source> = emptyList())

@Serializable
data class MovieDetail(
    val slug: String,
    val title: String,
    val year: String = "",
    val poster: String = "",
    val overview: String = "",
    val rating: String = "",
    val runtime: String = "",
    val genres: List<String> = emptyList(),
    val cast: List<String> = emptyList(),
    val sources: List<Source> = emptyList(),
    val episodes: List<Episode> = emptyList(),
)

@Serializable
data class Progress(
    val slug: String,
    val title: String,
    val poster: String,
    val positionMs: Long,
    val durationMs: Long,
) {
    val fraction: Float get() = if (durationMs <= 0) 0f else positionMs.toFloat() / durationMs
}