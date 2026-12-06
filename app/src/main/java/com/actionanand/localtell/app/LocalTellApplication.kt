package com.actionanand.localtell.app

import android.app.Application
import android.content.Context
import androidx.work.*
import com.actionanand.localtell.app.update.PackUpdateWorker
import com.actionanand.localtell.app.dropbox.DropboxBackupScheduler
import com.actionanand.localtell.app.dropbox.LibraryDropboxIntegration
import java.util.concurrent.TimeUnit

class LocalTellApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLanguageManager.localizedContext(base))
    }

    override fun onCreate() {
        super.onCreate()
        val request = PeriodicWorkRequestBuilder<PackUpdateWorker>(7, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "offline-pack-update-check",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
        if (LibraryDropboxIntegration.enabled) {
            DropboxBackupScheduler.cancel(this)
            LibraryDropboxIntegration.initialize(this)
        } else {
            DropboxBackupScheduler.scheduleConfigured(this)
        }
    }
}
