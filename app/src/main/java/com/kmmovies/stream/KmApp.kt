package com.kmmovies.stream

import android.app.Application
import androidx.work.*

class KmApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val req = PeriodicWorkRequestBuilder<com.kmmovies.stream.data.NewReleasesWorker>(
            3, java.util.concurrent.TimeUnit.HOURS
        ).setConstraints(Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "new_releases", ExistingPeriodicWorkPolicy.KEEP, req)
    }
}