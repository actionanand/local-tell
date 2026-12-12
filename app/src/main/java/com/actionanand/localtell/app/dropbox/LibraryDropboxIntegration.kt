package com.actionanand.localtell.app.dropbox

import android.app.Application
import android.content.Context
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.work.WorkManager
import com.actionanand.ar.dropboxsync.BackupDataAdapter
import com.actionanand.ar.dropboxsync.BackupFrequency
import com.actionanand.ar.dropboxsync.BackupSchedule
import com.actionanand.ar.dropboxsync.DropboxSync
import com.actionanand.ar.dropboxsync.DropboxLanguage
import com.actionanand.ar.dropboxsync.DropboxUiLocale
import com.actionanand.ar.dropboxsync.DropboxSyncConfig
import com.actionanand.ar.dropboxsync.LegacyCredentialMapping
import com.actionanand.ar.dropboxsync.LegacyStorageMapping
import com.actionanand.ar.dropboxsync.RetentionScope
import com.actionanand.ar.dropboxsync.RestoreGuard
import com.actionanand.ar.dropboxsync.RestoreMode
import com.actionanand.ar.dropboxsync.RestorePreview
import com.actionanand.ar.dropboxsync.RestoreReport
import com.actionanand.ar.dropboxsync.SyncError
import com.actionanand.ar.dropboxsync.SyncException
import com.actionanand.ar.dropboxsync.crypto.PasswordEnvelope
import com.actionanand.ar.dropboxsync.compose.DropboxSyncPanel
import com.actionanand.ar.dropboxsync.compose.R as SyncR
import com.actionanand.localtell.app.AppLimits
import com.actionanand.localtell.app.AppLanguageManager
import com.actionanand.localtell.app.BuildConfig
import com.actionanand.localtell.app.DataLimits
import com.actionanand.localtell.app.R
import com.actionanand.localtell.app.backup.AppBackupCodec
import com.actionanand.localtell.app.backup.AppBackupData
import com.actionanand.localtell.app.backup.AppBackupRepository
import com.actionanand.localtell.app.backup.SavedPlacesChanges
import com.actionanand.localtell.app.backup.planAppRestore
import com.actionanand.localtell.app.journey.JourneyHistoryChanges
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalTime

/** Host-owned schema and transactional SQLite adapter. No Dropbox transport is implemented here. */
internal class LocalTellBackupAdapter(context: Context) : BackupDataAdapter<AppBackupData> {
    private val context = context.applicationContext
    private val repository = AppBackupRepository(this.context)
    override val changes: Flow<Unit> = combine(
        SavedPlacesChanges.version, JourneyHistoryChanges.version,
    ) { _, _ -> Unit }

    private fun localizedString(id: Int, vararg args: Any): String =
        DropboxUiLocale.localizedContext(AppLanguageManager.localizedContext(context),
            LibraryDropboxIntegration.config()).getString(id, *args)

    override suspend fun snapshot(): AppBackupData = repository.snapshot()
    override fun encode(data: AppBackupData): ByteArray {
        // Keep the original overflow safety rule for uploads. Incoming backups can still be reviewed.
        if (data.savedPlaces.size > AppLimits.current.maxSavedPlaces) {
            throw SyncException(SyncError.CAPACITY_OR_ADAPTER)
        }
        return AppBackupCodec.encode(data).toByteArray(Charsets.UTF_8)
    }
    override fun decode(bytes: ByteArray): AppBackupData {
        require(bytes.size <= AppBackupCodec.MAX_BYTES)
        return AppBackupCodec.decode(bytes.decodeToString(throwOnInvalidSequence = true))
    }
    override fun validate(data: AppBackupData) = AppBackupCodec.validate(data)
    override fun fingerprint(data: AppBackupData): String = AppBackupCodec.fingerprint(data)
    override fun isEmpty(data: AppBackupData): Boolean = data.isEmpty

    override suspend fun previewRestore(current: AppBackupData, incoming: AppBackupData): RestorePreview {
        val plan = planAppRestore(current, incoming)
        return RestorePreview(
            summary = "",
            details = listOf(
                localizedString(R.string.backup_preview_saved, incoming.savedPlaces.size,
                    plan.saved.duplicates, plan.saved.added, plan.saved.total, AppLimits.current.maxSavedPlaces),
                localizedString(R.string.backup_preview_journey, incoming.journeys.size,
                    plan.journey.duplicates, plan.journey.additions.size, plan.journey.removed, plan.journey.total, AppLimits.current.maxJourneyPoints),
                localizedString(R.string.ar_localtell_restore_safety),
            ),
            canMerge = plan.saved.total <= DataLimits.MAX_SAVED_BOUND,
            canReplace = current.isEmpty && plan.saved.total <= DataLimits.MAX_SAVED_BOUND,
        )
    }

    override suspend fun applyRestore(incoming: AppBackupData, mode: RestoreMode, guard: RestoreGuard): RestoreReport {
        val plan = repository.applyLibraryRestore(incoming, mode, guard)
        return RestoreReport(
            changed = plan.saved.added > 0 || plan.journey.insertions.isNotEmpty() || plan.journey.removed > 0,
            summary = localizedString(R.string.backup_preview_saved, incoming.savedPlaces.size,
                plan.saved.duplicates, plan.saved.added, plan.saved.total, AppLimits.current.maxSavedPlaces) +
                "\n" + localizedString(R.string.backup_preview_journey, incoming.journeys.size,
                plan.journey.duplicates, plan.journey.additions.size, plan.journey.removed, plan.journey.total, AppLimits.current.maxJourneyPoints),
        )
    }
}

internal object LibraryDropboxIntegration {
    const val MANAGED_DIRECTORY = "/localtell-managed-backups"
    const val DEBUG_DIRECTORY = "/localtell-debug-backups"
    const val ENCRYPTED_TEST_DIRECTORY = "/localtell-library-test-backups"
    private val oldWorks = setOf(
        "dropbox-manual-sync", "dropbox-calendar-alarm", "dropbox-scheduled-sync",
        "dropbox-schedule-recovery", "dropbox-automatic-backup", "dropbox-scheduled-backup",
    )
    lateinit var sync: DropboxSync<AppBackupData>
        private set

    internal fun config(debug: Boolean = BuildConfig.DEBUG, encryption: Boolean = BuildConfig.DROPBOX_TEST_ENCRYPTION) =
        DropboxSyncConfig(
            appName = "LocalTell",
            appFolderName = "LocalTell",
            defaultLanguage = DropboxLanguage.ENGLISH,
            appKey = BuildConfig.DROPBOX_APP_KEY,
            enabled = CloudBackupFeature.enabled,
            managedDirectory = when {
                debug && encryption -> ENCRYPTED_TEST_DIRECTORY
                debug -> DEBUG_DIRECTORY
                else -> MANAGED_DIRECTORY
            },
            // The managed folder is reserved for automatic backups across installs.
            retentionEnabled = true,
            retentionScope = RetentionScope.MANAGED_DIRECTORY,
            backupFilePrefix = "LocalTell",
            backupFileExtension = "bklt",
            retentionCount = 3,
            // Apply the stored-file limit, including ARDS v1 overhead when password protection is enabled.
            maxBackupBytes = AppBackupCodec.MAX_BYTES.toLong() + if (localTellDropboxProtection(debug, encryption)) PasswordEnvelope.V1_OVERHEAD_BYTES else 0,
            passwordProtectionEnabled = localTellDropboxProtection(debug, encryption),
            initialSchedule = BackupSchedule(frequency = BackupFrequency.OFF, time = LocalTime.of(2, 0)),
            storageNamespace = "localtell",
        )

    fun initialize(application: Application) {
        // Retire old WorkManager jobs even in debug or when cloud backup is disabled.
        // Compatibility workers never perform network or database operations.
        val manager = WorkManager.getInstance(application)
        oldWorks.forEach { manager.cancelUniqueWork(it) }
        // Debug APKs must not write encrypted test data into the production backup directory.
        // Real in-place migration is limited to the original release application sandbox/signature.
        val legacy = if (BuildConfig.DEBUG) null else LegacyStorageMapping(
            credentials = LegacyCredentialMapping(
                preferenceName = "localtell_dropbox_credentials",
                valueKey = "credential",
                keystoreAlias = "localtell_dropbox_credentials_v1",
            ),
            settingsPreferences = "localtell_dropbox_backup",
            ownershipPreferences = "localtell_dropbox_ownership",
            preferredTime = LocalTime.of(2, 0),
            obsoleteWorkNames = oldWorks,
        )
        sync = initializeLocalTellDropbox(application, config(), LocalTellBackupAdapter(application), legacy)
    }
}

@Composable
internal fun LibraryDropboxCard(busy: Boolean, savedCount: Int) {
    val activity = LocalActivity.current ?: return
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.dropbox_title), style = MaterialTheme.typography.titleMedium)
            if (BuildConfig.DEBUG) {
                Text(stringResource(R.string.ar_localtell_test_folder, LibraryDropboxIntegration.sync.config.backupLocation),
                    style = MaterialTheme.typography.bodySmall)
            } else {
                Text(stringResource(R.string.dropbox_location), style = MaterialTheme.typography.bodySmall)
            }
            if (savedCount > AppLimits.current.maxSavedPlaces) {
                Text(stringResource(R.string.ar_localtell_saved_overflow), color = MaterialTheme.colorScheme.error)
            }
            if (!busy) {
                DropboxSyncPanel(
                    sync = LibraryDropboxIntegration.sync,
                    activity = activity,
                    showEnableControl = false,
                    label = { id ->
                        stringResource(when (id) {
                            SyncR.string.ar_dropbox_connect -> R.string.dropbox_connect
                            SyncR.string.ar_dropbox_disconnect -> R.string.dropbox_disconnect
                            SyncR.string.ar_dropbox_sync -> R.string.dropbox_sync_now
                            SyncR.string.ar_dropbox_status_no_backup -> R.string.dropbox_status_no_backup
                            SyncR.string.ar_dropbox_restore -> R.string.dropbox_restore_backup
                            SyncR.string.ar_dropbox_replace -> R.string.ar_localtell_restore_empty
                            SyncR.string.ar_dropbox_merge -> R.string.dropbox_merge_remote
                            SyncR.string.ar_dropbox_keep_local -> R.string.dropbox_use_local
                            SyncR.string.ar_dropbox_cancel -> R.string.cancel
                            else -> id
                        })
                    },
                    errorLabel = { error ->
                        when (error) {
                            SyncError.INVALID_SELECTION -> R.string.ar_localtell_restore_safety
                            SyncError.CAPACITY_OR_ADAPTER -> R.string.ar_localtell_sync_error
                            SyncError.NETWORK -> R.string.dropbox_error_network
                            SyncError.AUTHORIZATION_REQUIRED -> R.string.dropbox_error_authorization
                            SyncError.STORAGE -> R.string.dropbox_error_storage
                            SyncError.INVALID_BACKUP -> R.string.dropbox_error_invalid_backup
                            SyncError.PERMISSION -> R.string.dropbox_error_permission
                            SyncError.QUOTA -> R.string.dropbox_error_quota
                            else -> null
                        }?.let { DropboxUiLocale.localizedContext(activity, LibraryDropboxIntegration.sync.config).getString(it) }
                    },
                )
            }
            if (LibraryDropboxIntegration.sync.config.retentionEnabled) {
                Text(stringResource(R.string.dropbox_retention), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
