package com.actionanand.localtell.app.dropbox

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Upgrade-only compatibility for WorkManager's persisted class names.
 * These retired workers never read credentials, data, or contact Dropbox.
 */
internal class DropboxBackupWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = Result.success()
}

internal class DropboxScheduleWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = Result.success()
}
