package com.actionanand.localtell.app.dropbox

import com.actionanand.localtell.app.BuildConfig

/** Build-time cloud switch; local backup is always available. */
internal object CloudBackupFeature {
    val enabled: Boolean get() = BuildConfig.ENABLE_CLOUD_BACKUP
}

internal enum class BackupScreenSection { LOCAL_BACKUP, CLOUD_BACKUP }

internal fun backupScreenSections(cloudBackupEnabled: Boolean = CloudBackupFeature.enabled): List<BackupScreenSection> =
    buildList {
        add(BackupScreenSection.LOCAL_BACKUP)
        if (cloudBackupEnabled) add(BackupScreenSection.CLOUD_BACKUP)
    }
