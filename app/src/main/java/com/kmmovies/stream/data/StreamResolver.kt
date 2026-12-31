package com.kmmovies.stream.data

import com.kmmovies.stream.util.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

object StreamResolver {

    private val TYPES = listOf("video/", "application/octet-stream", "binary/octet-stream")

    private fun probe(url: String): String? = runCatching {
        val req = Request.Builder().url(url)
            .header("User-Agent", Net.UA)
            .header("Referer", Net.CLOUD + "/")
            .header("Range", "bytes=0-2047")
            .build()
        Net.client.newCall(req).execute().use { r ->
            val type = r.header("Content-Type").orEmpty().lowercase()
            if (r.isSuccessful && TYPES.any { type.startsWith(it) }) r.request.url.toString() else null
        }
    }.getOrNull()

    suspend fun resolve(cloudId: String): Result<String> = withContext(Dispatchers.IO) {
        listOf(
            "${Net.CLOUD}/media-start/download/$cloudId",
            "${Net.CLOUD}/d/$cloudId/mydirect",
        ).forEach { c -> probe(c)?.let { return@withContext Result.success(it) } }
        Result.success("${Net.CLOUD}/media/watch/$cloudId")
    }
}