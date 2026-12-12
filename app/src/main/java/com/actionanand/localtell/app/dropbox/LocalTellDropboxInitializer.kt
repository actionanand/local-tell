package com.actionanand.localtell.app.dropbox

import android.app.Application
import com.actionanand.ar.dropboxsync.DropboxSync
import com.actionanand.ar.dropboxsync.DropboxSyncConfig
import com.actionanand.ar.dropboxsync.LegacyStorageMapping
import com.actionanand.ar.dropboxsync.PasswordPolicy
import com.actionanand.localtell.app.backup.AppBackupData

internal fun localTellDropboxProtection(debug: Boolean, encryptedDebug: Boolean) = !debug || encryptedDebug

/** Shared creation policy for Dropbox and future password-protected manual exports. */
internal val localTellDropboxPasswordPolicy = PasswordPolicy(
    minimumLength = 8,
    maximumLength = 18,
    requireUppercase = true,
    requireLowercase = true,
    requireNumber = true,
    requireSpecialCharacter = true,
    rejectWeakPasswords = true,
)

internal val localTellWeakPasswordTerms = setOf("LocalTell")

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
    weakPasswordTerms = localTellWeakPasswordTerms,
    legacy = legacy,
)
