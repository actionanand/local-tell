package com.actionanand.localtell.app.dropbox

import android.app.Application
import com.actionanand.ar.dropboxsync.DropboxSync
import com.actionanand.ar.dropboxsync.DropboxSyncConfig
import com.actionanand.ar.dropboxsync.LegacyStorageMapping
import com.actionanand.ar.dropboxsync.PasswordPolicy
import com.actionanand.localtell.app.backup.AppBackupData

internal const val LOCAL_TELL_V1_OVERHEAD = DropboxSync.ARDS_V1_OVERHEAD_BYTES
internal fun localTellDropboxProtection(debug: Boolean, encryptedDebug: Boolean) = !debug || encryptedDebug

internal val localTellDropboxPasswordPolicy = PasswordPolicy(
    minimumLength = 8,
    maximumLength = 18,
    requireUppercase = true,
    requireLowercase = true,
    requireNumber = true,
    requireSpecialCharacter = true,
    rejectWeakPasswords = true,
)

internal fun initializeLocalTellDropbox(
    application: Application,
    config: DropboxSyncConfig,
    adapter: LocalTellBackupAdapter,
    legacy: LegacyStorageMapping?,
): DropboxSync<AppBackupData> = DropboxSync.initializeWithPasswordPolicy(
    application,
    config,
    adapter,
    localTellDropboxPasswordPolicy,
    weakPasswordTerms = setOf(config.appName),
    legacy = legacy,
)
