package com.kmmovies.stream.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import com.kmmovies.stream.util.Net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object Downloads {
    private const val DIR = "offline"

    fun dir(ctx: Context): File = File(ctx.getExternalFilesDir(null), DIR).apply { mkdirs() }

    fun files(ctx: Context): List<File> =
        dir(ctx).listFiles()?.filter { it.isFile && it.length() > 0 }
            ?.sortedByDescending { it.name } ?: emptyList()

    suspend fun enqueue(ctx: Context, slug: String, title: String, label: String, cloudId: String): Boolean =
        withContext(Dispatchers.IO) {
            val url = StreamResolver.resolve(cloudId).getOrNull() ?: return@withContext false
            val ext = url.substringAfterLast('/', "").substringAfterLast('.', "mkv")
                .takeIf { it.length in 2..4 } ?: "mkv"
            val name = "${slug.replace('/', '_')}_$label.$ext"
            val req = DownloadManager.Request(Uri.parse(url))
                .setTitle(title)
                .setDescription("$label - KM Stream")
                .addRequestHeader("Referer", Net.CLOUD + "/")
                .addRequestHeader("User-Agent", Net.UA)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(ctx, null, "$DIR/$name")
            (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
            true
        }
}