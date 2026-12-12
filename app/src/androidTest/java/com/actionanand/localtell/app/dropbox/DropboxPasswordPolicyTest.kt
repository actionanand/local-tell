package com.actionanand.localtell.app.dropbox

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.actionanand.ar.dropboxsync.DropboxSync
import com.actionanand.ar.dropboxsync.PasswordRule
import com.actionanand.ar.dropboxsync.crypto.PasswordEnvelope
import com.actionanand.localtell.app.backup.AppBackupCodec
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DropboxPasswordPolicyTest {
    @Test fun productionEncryptionUsesThePackagedPolicyAndStoredLimit() {
        val production = LibraryDropboxIntegration.config(debug = false, encryption = false)
        assertTrue(production.passwordProtectionEnabled)
        assertEquals(LibraryDropboxIntegration.MANAGED_DIRECTORY, production.managedDirectory)
        assertEquals(PasswordEnvelope.V1_OVERHEAD_BYTES, DropboxSync.ARDS_V1_OVERHEAD_BYTES)
        assertEquals(AppBackupCodec.MAX_BYTES.toLong() + PasswordEnvelope.V1_OVERHEAD_BYTES, production.maxBackupBytes)
        assertEquals(localTellDropboxPasswordPolicy, LibraryDropboxIntegration.sync.passwordPolicy)
        assertEquals(localTellWeakPasswordTerms, LibraryDropboxIntegration.sync.weakPasswordTerms)
        assertTrue(PasswordRule.WEAK_PASSWORD in localTellDropboxPasswordPolicy.validate("Password1!").failures)
        assertTrue(localTellDropboxPasswordPolicy.validate("Ta9!kX3z").isValid)
        val weak = "LocalTell1!".toCharArray()
        val strong = "LocalTellRidge9!".toCharArray()
        try {
            assertTrue(PasswordRule.WEAK_PASSWORD in LibraryDropboxIntegration.sync.validateNewBackupPassword(weak).failures)
            assertTrue(LibraryDropboxIntegration.sync.validateNewBackupPassword(strong).isValid)
        } finally {
            weak.fill('\u0000')
            strong.fill('\u0000')
        }
        val debug = LibraryDropboxIntegration.config(debug = true, encryption = true)
        assertTrue(debug.passwordProtectionEnabled)
        assertEquals(LibraryDropboxIntegration.ENCRYPTED_TEST_DIRECTORY, debug.managedDirectory)
        val ordinaryDebug = LibraryDropboxIntegration.config(debug = true, encryption = false)
        assertEquals(LibraryDropboxIntegration.DEBUG_DIRECTORY, ordinaryDebug.managedDirectory)
        assertFalse(ordinaryDebug.passwordProtectionEnabled)
        assertEquals(AppBackupCodec.MAX_BYTES.toLong(), ordinaryDebug.maxBackupBytes)
    }
}
