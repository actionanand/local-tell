# LocalTell uses Android framework SQLite and telephony APIs directly.
# Keep BuildConfig so runtime data manifest configuration remains available.
-keep class com.actionanand.localtell.app.BuildConfig { *; }

# Upgrade-only WorkManager class names may already be persisted on disk.
-keep class com.actionanand.localtell.app.dropbox.DropboxBackupWorker { public <init>(android.content.Context, androidx.work.WorkerParameters); }
-keep class com.actionanand.localtell.app.dropbox.DropboxScheduleWorker { public <init>(android.content.Context, androidx.work.WorkerParameters); }
