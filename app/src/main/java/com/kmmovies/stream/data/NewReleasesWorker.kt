package com.kmmovies.stream.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class NewReleasesWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {

    override suspend fun doWork(): Result = runCatching {
        val prefs = Prefs(applicationContext)
        val latest = KmScraper.latest()
        val fresh = prefs.diffNew(latest)
        prefs.cacheLatest(latest)
        if (fresh.isNotEmpty()) notify(fresh.size, fresh.first().title)
        Result.success()
    }.getOrElse { Result.retry() }

    private fun notify(count: Int, sample: String) {
        val mgr = applicationContext.getSystemService(NotificationManager::class.java)
        mgr.createNotificationChannel(
            NotificationChannel(CHANNEL, "New releases", NotificationManager.IMPORTANCE_DEFAULT)
        )
        mgr.notify(
            1001,
            NotificationCompat.Builder(applicationContext, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("$count new title${if (count > 1) "s" else ""} added")
                .setContentText(sample)
                .setAutoCancel(true)
                .build()
        )
    }

    companion object { const val CHANNEL = "new_releases" }
}