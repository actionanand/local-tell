package com.actionanand.localtell.app.dropbox

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.actionanand.ar.dropboxsync.SyncError
import com.actionanand.ar.dropboxsync.SyncResult
import com.actionanand.localtell.app.BuildConfig
import com.actionanand.localtell.app.backup.AppBackupCodec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DropboxPreferencePolicyTest {
    @Test fun preferencesAreAvailableOnlyInTheIsolatedDebugMode() = runBlocking {
        val sync = LibraryDropboxIntegration.sync
        val policy = sync.preferencePolicy
        assertEquals(3, sync.config.retentionCount)
        assertEquals("bklt", sync.config.backupFileExtension)
        assertEquals(20L * 1024 * 1024, AppBackupCodec.MAX_BYTES.toLong())
        assertEquals(AppBackupCodec.MAX_BYTES.toLong() + if (BuildConfig.DEBUG && BuildConfig.DROPBOX_TEST_ENCRYPTION) 57L else 0L,
            sync.config.maxBackupBytes)
        if (!BuildConfig.DROPBOX_TEST_ENCRYPTION) {
            assertFalse(policy.showSizeSettings)
            assertFalse(policy.showRetentionSettings)
            return@runBlocking
        }
        assertTrue(policy.showSizeSettings)
        assertTrue(policy.showRetentionSettings)
        val hardLimit = AppBackupCodec.MAX_BYTES.toLong() + 57
        assertEquals(hardLimit, policy.hardMaxBackupBytes)
        val initial = (sync.backupPreferences() as SyncResult.Success).value
        try {
            assertTrue(sync.setBackupSizeLimit(1024L * 1024) is SyncResult.Success)
            assertTrue(sync.setBackupRetention(101) is SyncResult.Success)
            val saved = (sync.backupPreferences() as SyncResult.Success).value
            assertEquals(1024L * 1024, saved.maxBackupBytes)
            assertEquals(101, saved.retentionCount)
            assertEquals(SyncResult.Failure(SyncError.INVALID_SELECTION), sync.setBackupSizeLimit(hardLimit + 1))
            assertEquals(SyncResult.Failure(SyncError.INVALID_SELECTION), sync.setBackupRetention(1))
        } finally {
            sync.setBackupSizeLimit(initial.maxBackupBytes)
            sync.setBackupRetention(initial.retentionCount, confirmCleanup = true)
        }
    }
}
