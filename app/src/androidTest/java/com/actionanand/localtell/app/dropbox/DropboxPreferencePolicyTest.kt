package com.actionanand.localtell.app.dropbox

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.actionanand.ar.dropboxsync.RetentionScope
import com.actionanand.ar.dropboxsync.SyncError
import com.actionanand.ar.dropboxsync.SyncResult
import com.actionanand.ar.dropboxsync.crypto.PasswordEnvelope
import com.actionanand.localtell.app.BuildConfig
import com.actionanand.localtell.app.backup.AppBackupCodec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DropboxPreferencePolicyTest {
    @Test fun preferencesAlwaysUseDeveloperSettings() = runBlocking {
        val sync = LibraryDropboxIntegration.sync
        val policy = sync.preferencePolicy
        val config = sync.config
        val encrypted = localTellDropboxProtection(BuildConfig.DEBUG, BuildConfig.DROPBOX_TEST_ENCRYPTION)
        val maxBytes = AppBackupCodec.MAX_BYTES.toLong() + if (encrypted) PasswordEnvelope.V1_OVERHEAD_BYTES else 0
        assertEquals(3, config.retentionCount)
        assertEquals(RetentionScope.MANAGED_DIRECTORY, config.retentionScope)
        assertEquals("bklt", config.backupFileExtension)
        assertEquals(20L * 1024 * 1024, AppBackupCodec.MAX_BYTES.toLong())
        assertEquals(maxBytes, config.maxBackupBytes)
        assertFalse(policy.showSizeSettings)
        assertFalse(policy.showRetentionSettings)
        assertFalse(policy.allowSizeChanges)
        assertFalse(policy.allowRetentionChanges)
        assertEquals(SyncResult.Failure(SyncError.DISABLED), sync.setBackupSizeLimit(1024L * 1024))
        assertEquals(SyncResult.Failure(SyncError.DISABLED), sync.setBackupRetention(101))
        val saved = (sync.backupPreferences() as SyncResult.Success).value
        assertEquals(maxBytes, saved.maxBackupBytes)
        assertEquals(3, saved.retentionCount)
    }
}
