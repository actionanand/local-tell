package com.actionanand.localtell.app.dropbox

import android.app.Application
import com.actionanand.ar.dropboxsync.DropboxSync
import com.actionanand.ar.dropboxsync.DropboxSyncConfig
import com.actionanand.ar.dropboxsync.LegacyStorageMapping
import com.actionanand.localtell.app.backup.AppBackupData

// ARDS v1 overhead for the public 1.1.0 compatibility build.
internal const val LOCAL_TELL_V1_OVERHEAD = 57
internal fun localTellDropboxProtection(debug: Boolean, encryptedDebug: Boolean) = debug && encryptedDebug

internal fun initializeLocalTellDropbox(
    application: Application,
    config: DropboxSyncConfig,
    adapter: LocalTellBackupAdapter,
    legacy: LegacyStorageMapping?,
): DropboxSync<AppBackupData> = DropboxSync.initialize(application, config, adapter, legacy = legacy)
