package com.actionanand.localtell.app.dropbox

import android.content.Context
import android.content.ContextWrapper
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.actionanand.ar.dropboxsync.crypto.PasswordEnvelope
import com.actionanand.localtell.app.AppLimits
import com.actionanand.localtell.app.DataLimits
import com.actionanand.localtell.app.backup.AppBackupCodec
import com.actionanand.localtell.app.backup.AppBackupData
import com.actionanand.localtell.app.backup.AppBackupRepository
import com.actionanand.localtell.app.journey.JourneyPoint
import com.actionanand.localtell.app.saved.BackupDocument
import com.actionanand.localtell.app.saved.BackupDocumentIO
import com.actionanand.localtell.app.saved.BackupFileFormat
import com.actionanand.localtell.app.saved.SaveResult
import com.actionanand.localtell.app.saved.SavedPlace
import com.actionanand.localtell.app.saved.SavedPlaceSource
import com.actionanand.localtell.app.saved.SavedPlacesRepository
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** All fixtures use isolated database paths/preferences, never the installed user's databases. */
@RunWith(AndroidJUnit4::class)
class DropboxBackupStorageTest {
    @Test fun protectedManualBackupAuthenticatesBeforePreviewAndRestoresBothDatasets() = runBlocking {
        fixture { _, repository, _ ->
            val incoming = AppBackupData(
                listOf(place(1).copy(customName = "Home / வீடு")),
                listOf(JourneyPoint(id = 0, timestamp = 1_700_000_000_001L, areaName = "Test journey",
                    district = null, state = null, radio = "NR", plmn = "405-869", cellId = 1, confidence = 100)),
            )
            val password = "Peach!Wind5".toCharArray()
            val bytes = BackupFileFormat.encrypt(incoming, password)
            val document = BackupDocumentIO.read({ "offline.bklt" }, { bytes.inputStream() })
                as BackupDocument.Encrypted
            val failure = assertThrows(PasswordEnvelope.Failure::class.java) {
                BackupFileFormat.decrypt(document.filename, document.bytes, "wrong".toCharArray())
            }
            assertEquals(PasswordEnvelope.Reason.AUTHENTICATION, failure.reason)
            assertTrue(repository.snapshot().isEmpty)
            val unlocked = BackupFileFormat.decrypt(document.filename, document.bytes, password)
            val preview = repository.preview(unlocked)
            assertEquals(1, preview.saved.total)
            assertEquals(1, preview.journey.total)
            assertTrue(repository.snapshot().isEmpty)
            repository.restore(unlocked)
            assertEquals(AppBackupCodec.fingerprint(incoming), AppBackupCodec.fingerprint(repository.snapshot()))
        }
    }

    @Test fun customNamePersistsAndCanBeClearedWithoutChangingOriginalLocation() = runBlocking {
        fixture { _, repository, saved ->
            val original = place(1)
            assertEquals(SaveResult.Saved, saved.save(original))
            assertTrue(saved.rename(original.id, "Home / வீடு"))
            assertEquals(original.copy(customName = "Home / வீடு"), repository.snapshot().savedPlaces.single())
            assertTrue(saved.rename(original.id, ""))
            assertEquals(original, repository.snapshot().savedPlaces.single())
        }
    }

    @Test fun libraryRestoreIntoEmptyDeviceWithTwoPlacesAndTwoJourneys() = runBlocking {
        for (mode in com.actionanand.ar.dropboxsync.RestoreMode.entries) {
            fixture { _, repository, _ ->
                assertTrue(repository.snapshot().isEmpty)
                val emptyFingerprint = AppBackupCodec.fingerprint(repository.snapshot())
                val incoming = AppBackupData(listOf(place(1).copy(customName = "Home"), place(2)), (1..2).map { index ->
                    JourneyPoint(id = 0, timestamp = 1_700_000_000_000L + index,
                        areaName = "Test journey $index", district = null, state = null,
                        radio = "NR", plmn = "405-869", cellId = index.toLong(), confidence = 100)
                })
                val plan = repository.applyLibraryRestore(incoming, mode,
                    com.actionanand.ar.dropboxsync.RestoreGuard { assertEquals(emptyFingerprint, it) })
                assertEquals(2, plan.saved.total)
                assertEquals(2, plan.journey.total)
                val restored = repository.snapshot()
                assertEquals(2, restored.savedPlaces.size)
                assertEquals(2, restored.journeys.size)
                assertEquals(AppBackupCodec.fingerprint(incoming), AppBackupCodec.fingerprint(restored))
                val encoded = AppBackupCodec.encode(restored)
                assertEquals(AppBackupCodec.fingerprint(restored), AppBackupCodec.fingerprint(AppBackupCodec.decode(encoded)))
            }
        }
    }

    @Test fun overflowMergePreservesAllPlacesAndExplicitTrimmingReturnsToConfiguredLimit() = runBlocking {
        fixture { _, repository, saved ->
            val count = (AppLimits.current.maxSavedPlaces + 2).coerceAtMost(DataLimits.MAX_SAVED_BOUND)
            repository.mergeKeepingAllPlaces(AppBackupData((1..count).map(::place), emptyList()))
            assertEquals(count, repository.snapshot().savedPlaces.size)
            if (count > AppLimits.current.maxSavedPlaces) {
                assertEquals(SaveResult.Full, saved.save(place(count + 1)))
                // No implicit trimming happened. The user has explicitly approved only one deletion.
                saved.removeOldestOverflow(1)
                assertEquals(count - 1, repository.snapshot().savedPlaces.size)
                saved.removeOldestOverflow(count - AppLimits.current.maxSavedPlaces)
                val kept = repository.snapshot().savedPlaces
                assertEquals(AppLimits.current.maxSavedPlaces, kept.size)
                assertFalse(kept.any { it.id == "p-1" })
            }
        }
    }

    @Test fun cancelledSessionBeforeCommitRollsBackEveryInsertedPlace() = runBlocking {
        fixture { _, repository, _ ->
            repository.mergeKeepingAllPlaces(AppBackupData(listOf(place(1)), emptyList()))
            val before = repository.snapshot()
            var checks = 0
            try {
                val incoming = AppBackupData(listOf(place(2), place(3)), listOf(
                    JourneyPoint(
                        id = 0, timestamp = 1_700_000_000_000, areaName = "Rollback test",
                        district = null, state = null, radio = "NR", plmn = "405-869", cellId = 1, confidence = 100,
                    ),
                ))
                repository.mergeKeepingAllPlaces(incoming) {
                    if (++checks == 2) throw CancellationException("Disconnect before commit")
                }
                fail("Expected cancellation")
            } catch (_: CancellationException) {
                assertEquals(before, repository.snapshot())
            }
        }
    }

    @Test fun hardBoundOrInvalidBackupDoesNotChangeLocalDatabase() = runBlocking {
        fixture { _, repository, _ ->
            repository.mergeKeepingAllPlaces(AppBackupData(listOf(place(1)), emptyList()))
            val before = repository.snapshot()
            val incoming = AppBackupData((2..(DataLimits.MAX_SAVED_BOUND + 1)).map(::place), emptyList())
            try {
                repository.mergeKeepingAllPlaces(incoming)
                fail("Expected hard bound rejection")
            } catch (_: IllegalArgumentException) {
                assertEquals(before, repository.snapshot())
            }
            try {
                repository.mergeKeepingAllPlaces(AppBackupData(listOf(place(2).copy(latitude = Double.NaN)), emptyList()))
                fail("Expected validation rejection")
            } catch (_: IllegalArgumentException) {
                assertEquals(before, repository.snapshot())
            }
        }
    }

    @Test fun restoreIntoEmptyRefusesToWriteOnceLocalRecordsExist() = runBlocking {
        fixture { _, repository, _ ->
            repository.mergeKeepingAllPlaces(AppBackupData(listOf(place(1)), emptyList()))
            val before = repository.snapshot()
            assertFalse(repository.restoreIntoEmpty(AppBackupData(listOf(place(2)), emptyList())))
            assertEquals(before, repository.snapshot())
        }
    }

    private suspend fun fixture(action: suspend (Context, AppBackupRepository, SavedPlacesRepository) -> Unit) {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val prefix = "dropbox-safety-${UUID.randomUUID()}"
        val directory = File(base.cacheDir, prefix).apply { check(mkdir()) }
        val preferenceNames = mutableSetOf<String>()
        val context = object : ContextWrapper(base) {
            override fun getApplicationContext(): Context = this
            override fun getDatabasePath(name: String) = File(directory, name)
            override fun getSharedPreferences(name: String, mode: Int) =
                base.getSharedPreferences("$prefix-$name".also { preferenceNames += it }, mode)
            override fun openOrCreateDatabase(name: String, mode: Int, factory: SQLiteDatabase.CursorFactory?): SQLiteDatabase =
                SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name), factory)
            override fun openOrCreateDatabase(
                name: String, mode: Int, factory: SQLiteDatabase.CursorFactory?, errorHandler: DatabaseErrorHandler?,
            ): SQLiteDatabase = SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name).path, factory, errorHandler)
        }
        val repository = AppBackupRepository(context)
        val saved = SavedPlacesRepository(context)
        try {
            action(context, repository, saved)
        } finally {
            repository.close()
            saved.close()
            preferenceNames.forEach { base.deleteSharedPreferences(it) }
            directory.listFiles()?.forEach { check(it.delete()) }
            check(directory.delete())
        }
    }

    private fun place(number: Int) = SavedPlace(
        id = "p-$number", displayName = "Place $number", localityName = "Locality $number",
        subDistrict = null, district = null, state = null, countryCode = "IN",
        latitude = 8.0 + number * 0.01, longitude = 77.0, savedAt = number.toLong(),
        source = SavedPlaceSource.EASY,
    )
}
