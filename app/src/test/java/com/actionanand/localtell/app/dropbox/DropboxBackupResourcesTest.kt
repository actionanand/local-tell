package com.actionanand.localtell.app.dropbox

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element

class DropboxBackupResourcesTest {
    private fun strings(directory: String): Map<String, String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/$directory/strings.xml"))
        val nodes = document.getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) as Element }
            .associate { it.getAttribute("name") to it.textContent }
    }

    @Test fun dropboxResourcesExistInAllLanguagesWithMatchingFormatArguments() {
        val english = strings("values").filterKeys { it.startsWith("dropbox_") || it.startsWith("manual_backup_") }
        val arguments = Regex("%\\d+\\$[ds]")
        for (directory in listOf("values-ta", "values-sa")) {
            val translated = strings(directory).filterKeys { it.startsWith("dropbox_") || it.startsWith("manual_backup_") }
            assertEquals(english.keys, translated.keys)
            english.forEach { (name, text) ->
                assertEquals(name, arguments.findAll(text).map { it.value }.toSet(),
                    arguments.findAll(translated.getValue(name)).map { it.value }.toSet())
            }
        }
    }

    @Test fun englishApostrophesAreEscapedForAndroidAndBackupLocationIsAccurate() {
        val english = strings("values")
        english.filterKeys { it.startsWith("dropbox_") }.forEach { (name, value) ->
            assertFalse("Unescaped apostrophe in $name", Regex("(?<!\\\\)'").containsMatchIn(value))
        }
        for (directory in listOf("values", "values-ta", "values-sa")) {
            val localized = strings(directory)
            assertTrue(localized.getValue("dropbox_location").contains("Apps / LocalTell / localtell-managed-backups"))
            assertTrue(localized.getValue("dropbox_location")
                .endsWith(LibraryDropboxIntegration.MANAGED_DIRECTORY.removePrefix("/")))
            // The folder-help toggle and its Apps / AR Apps paragraph were removed from the Dropbox card.
            for (removed in listOf("dropbox_folder_scope", "dropbox_folder_help", "dropbox_hide_help")) {
                assertFalse("$removed must stay removed in $directory", localized.containsKey(removed))
            }
            assertTrue(localized.getValue("dropbox_retention").isNotBlank())
            assertTrue(localized.getValue("backup_privacy").isNotBlank())
        }
        assertTrue(english.getValue("backup_privacy").contains("password-protected"))
        assertEquals("Only backups created through LocalTell are managed automatically.", english.getValue("dropbox_retention"))
        assertFalse(english.getValue("dropbox_retention").contains("%"))
        assertTrue(english.getValue("dropbox_copy_diagnostic").isNotBlank())
    }

    @Test fun restoreAndConflictDialogStringsExistInAllLanguages() {
        for (directory in listOf("values", "values-ta", "values-sa")) {
            val localized = strings(directory)
            for (name in listOf(
                "dropbox_restore_title", "dropbox_restore_message", "dropbox_restore_backup", "dropbox_last_restored",
                "dropbox_status_restore_available", "dropbox_use_local", "dropbox_merge_remote", "cancel",
            )) {
                assertTrue("$name missing in $directory", localized[name]?.isNotBlank() == true)
            }
            val raw = File("src/main/res/$directory/strings.xml").readText()
            for (name in listOf("dropbox_restore_title", "dropbox_restore_message", "dropbox_restore_backup")) {
                assertEquals("$name must be declared once in $directory", 1, Regex("name=\"$name\"").findAll(raw).count())
                assertFalse("$name contains markup in $directory", localized.getValue(name).contains('<'))
            }
            assertTrue(localized.getValue("dropbox_last_restored").contains("%1\$s"))
        }
        assertEquals("Restore backup", strings("values").getValue("dropbox_restore_backup"))
    }

    @Test fun backupScreenDelegatesCloudUiToLibrary() {
        val source = File("src/main/java/com/actionanand/localtell/app/backup/BackupRestoreScreen.kt").readText()
        assertTrue(source.contains("LibraryDropboxCard(busy = state.busy, savedCount = state.savedCount)"))
        assertFalse(source.contains("private fun DropboxBackupCard"))
    }
}
