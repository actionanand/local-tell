package com.actionanand.localtell.app.dropbox

import android.app.Application
import com.actionanand.ar.dropboxsync.DropboxSync
import com.actionanand.ar.dropboxsync.DropboxSyncConfig
import com.actionanand.ar.dropboxsync.LegacyStorageMapping
import com.actionanand.localtell.app.backup.AppBackupData

internal fun initializeLocalTellDropbox(
    application: Application,
    config: DropboxSyncConfig,
    adapter: LocalTellBackupAdapter,
    legacy: LegacyStorageMapping?,
): DropboxSync<AppBackupData> = DropboxSync.initialize(application, config, adapter, legacy = legacy)
