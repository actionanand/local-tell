package com.actionanand.localtell.app.dropbox

import android.app.Application
import com.actionanand.ar.dropboxsync.BackupPreferencePolicy
import com.actionanand.ar.dropboxsync.DropboxSync
import com.actionanand.ar.dropboxsync.DropboxSyncConfig
import com.actionanand.ar.dropboxsync.LegacyStorageMapping
import com.actionanand.localtell.app.BuildConfig
import com.actionanand.localtell.app.backup.AppBackupData

internal fun initializeLocalTellDropbox(
    application: Application,
    config: DropboxSyncConfig,
    adapter: LocalTellBackupAdapter,
    legacy: LegacyStorageMapping?,
): DropboxSync<AppBackupData> {
    if (!BuildConfig.DEBUG || !BuildConfig.DROPBOX_TEST_ENCRYPTION) {
        return DropboxSync.initialize(application, config, adapter, legacy = legacy)
    }
    return DropboxSync.initializeWithPreferences(
        application,
        config,
        adapter,
        BackupPreferencePolicy(
            allowSizeChanges = true,
            allowRetentionChanges = true,
            hardMaxBackupBytes = config.maxBackupBytes,
        ),
        legacy = legacy,
    )
}
