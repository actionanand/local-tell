package com.actionanand.localtell.app.dropbox

import com.actionanand.localtell.app.BuildConfig
import java.io.File
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class CloudBackupFeatureTest {
    private fun projectFile(path: String) = listOf(File("../$path"), File(path)).first { it.isFile }
    private fun projectText(path: String) = projectFile(path).readText().replace("\r\n", "\n")

    @Test fun appConfigDeclaresEnableCloudBackupAsJsonBooleanAndBuildConfigMirrorsIt() {
        val value = JSONObject(projectText("app-config.json")).get("enableCloudBackup")
        assertTrue("enableCloudBackup must be a JSON boolean, not ${value.javaClass.simpleName}", value is Boolean)
        assertEquals(value, BuildConfig.ENABLE_CLOUD_BACKUP)
        assertEquals(BuildConfig.ENABLE_CLOUD_BACKUP, CloudBackupFeature.enabled)
    }

    @Test fun gradleRejectsStringBooleansForEnableCloudBackup() {
        val gradle = projectText("app/build.gradle.kts")
        assertTrue(gradle.contains("require(value is Boolean)"))
        assertTrue(gradle.contains("buildConfigField(\"boolean\", \"ENABLE_CLOUD_BACKUP\""))
    }

    @Test fun enabledFeatureExposesCloudBackupAndLocalBackup() {
        assertEquals(listOf(BackupScreenSection.LOCAL_BACKUP, BackupScreenSection.CLOUD_BACKUP), backupScreenSections(true))
    }

    @Test fun disabledFeatureHidesCloudSectionButKeepsLocalBackupAndRestore() {
        assertEquals(listOf(BackupScreenSection.LOCAL_BACKUP), backupScreenSections(false))
    }

    @Test fun libraryIsTheOnlyCloudImplementationAndReceivesTheFeatureFlag() {
        val integration = projectText("app/src/main/java/com/actionanand/localtell/app/dropbox/LibraryDropboxIntegration.kt")
        val activity = projectText("app/src/main/java/com/actionanand/localtell/app/MainActivity.kt")
        val worker = projectText("app/src/main/java/com/actionanand/localtell/app/dropbox/DropboxBackupWorker.kt")
        assertTrue(integration.contains("enabled = CloudBackupFeature.enabled"))
        assertTrue(integration.contains("oldWorks.forEach { manager.cancelUniqueWork(it) }"))
        assertTrue(activity.contains("if (CloudBackupFeature.enabled) lifecycleScope.launch"))
        assertFalse(activity.contains("DropboxConnectionViewModel"))
        assertEquals(2, Regex("Result.success", RegexOption.LITERAL).findAll(worker).count())
        assertFalse(projectText("app/build.gradle.kts").contains("USE_AR_DROPBOX_SYNC"))
    }
}
