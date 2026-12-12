# AR Dropbox Sync in LocalTell

LocalTell consumes the reusable [AR Dropbox Sync](https://github.com/actionanand/ar-dropbox-sync) Android library. This document covers only LocalTell-specific integration. For generic library setup, supported configuration and APIs, refer to the library README and its documentation.

## Current dependency and build

LocalTell consumes the public Maven Central release directly:

```kotlin
implementation("io.github.actionanand.ar:dropbox-sync-compose:1.2.0")
implementation("io.github.actionanand.ar:sync-crypto:1.2.0")
```

The root settings declare `google()`, `mavenCentral()` and a JitPack repository filtered to the AR Dropbox Sync multi-module group. No sibling source checkout, composite build, Maven-local staging, direct Dropbox SDK dependency or legacy engine selection is required. Feature CI checks all four public POMs from the selected registry and then builds the app using normal Gradle dependency resolution.

To switch to JitPack after verifying public availability, comment out both Maven Central implementations and uncomment these adjacent alternatives in `app/build.gradle.kts`:

```kotlin
implementation("com.github.actionanand.ar-dropbox-sync:dropbox-sync-compose:1.2.0")
implementation("com.github.actionanand.ar-dropbox-sync:sync-crypto:1.2.0")
```

Keep both declared modules on one registry and version. The Compose module transitively resolves the Android, core and crypto modules; the explicit crypto declaration exposes its API on the app compile classpath. App configuration, Kotlin imports, Dropbox credentials and backup data remain the same when switching registries at the same library version.

## Module architecture and distribution

The [library build configuration at tag 1.2.0](https://github.com/actionanand/ar-dropbox-sync/blob/1.2.0/build.gradle.kts) publishes each module with its project name as artifact ID. The Android library modules use the Android Gradle plugin; the core and crypto modules use Kotlin/JVM. The sample application is not a published library module.

| Module | Packaging | Purpose | Direct internal dependencies |
| --- | --- | --- | --- |
| [dropbox-sync-compose](https://github.com/actionanand/ar-dropbox-sync/blob/1.2.0/dropbox-sync-compose/build.gradle.kts) | AAR | Compose/Material user interface and controls for the Dropbox feature | `api(project(":dropbox-sync"))` |
| [dropbox-sync](https://github.com/actionanand/ar-dropbox-sync/blob/1.2.0/dropbox-sync/build.gradle.kts) | AAR | Android-facing integration, Dropbox SDK, transport and WorkManager scheduling | `api(project(":sync-core"))`; `implementation(project(":sync-crypto"))` |
| [sync-core](https://github.com/actionanand/ar-dropbox-sync/blob/1.2.0/sync-core/build.gradle.kts) | JAR | Platform-independent Kotlin sync contracts and logic | None |
| [sync-crypto](https://github.com/actionanand/ar-dropbox-sync/blob/1.2.0/sync-crypto/build.gradle.kts) | JAR | Encryption and decryption of backup data | None |

**AAR (Android Archive)** packages compiled classes and can also include Android resources, manifest entries, consumer ProGuard rules and other Android-specific files. **JAR (Java Archive)** packages JVM bytecode (including compiled Kotlin) and ordinary resources. JAR modules do not participate in Android resource or manifest merging. Neither is an installable application; APK/AAB packaging is performed by the consuming Android app.

```text
LocalTell
  ├── dropbox-sync-compose (AAR)
  │     └── dropbox-sync (AAR)
  │           ├── sync-core (JAR)
  │           └── sync-crypto (JAR)
  └── sync-crypto (same JAR, direct API access)
```

LocalTell declares the Compose module for the supplied Compose UI and the crypto module for direct access to the shared encryption API. Gradle resolves all four modules through published dependency metadata with a single copy of each. The `api` dependencies expose their public API to consumers; the crypto implementation dependency alone would only be resolved transitively for runtime. The direct crypto dependency prepares the app for encrypted manual exports; manual export encryption is not implemented by the dependency upgrade alone. An Android app that implements its own UI may consume the Android module without the Compose module.

### Artifact coordinates

Gradle uses `groupId:artifactId:version`. Maven Central lists separate artifacts under a registered namespace. JitPack builds from the GitHub repository and shows the project name `ar-dropbox-sync`; this multi-module project's published group includes both the GitHub owner and repository name.

| Module | Maven Central (1.2.0) | JitPack (1.2.0) |
| --- | --- | --- |
| Compose | `io.github.actionanand.ar:dropbox-sync-compose:1.2.0` | `com.github.actionanand.ar-dropbox-sync:dropbox-sync-compose:1.2.0` |
| Android | `io.github.actionanand.ar:dropbox-sync:1.2.0` | `com.github.actionanand.ar-dropbox-sync:dropbox-sync:1.2.0` |
| Core | `io.github.actionanand.ar:sync-core:1.2.0` | `com.github.actionanand.ar-dropbox-sync:sync-core:1.2.0` |
| Crypto | `io.github.actionanand.ar:sync-crypto:1.2.0` | `com.github.actionanand.ar-dropbox-sync:sync-crypto:1.2.0` |

Use the explicit Compose module coordinate in LocalTell. The repository-level JitPack coordinate `com.github.actionanand:ar-dropbox-sync:1.2.0` is not the verified module-specific dependency; do not substitute it. Registry publication and availability are independent. A successful Maven Central release does not establish JitPack availability.

### Switching registries

In `app/build.gradle.kts`, enable exactly one pair of module coordinates:

```kotlin
// Maven Central (preferred).
implementation("io.github.actionanand.ar:dropbox-sync-compose:1.2.0")
implementation("io.github.actionanand.ar:sync-crypto:1.2.0")
// JitPack (alternative).
// implementation("com.github.actionanand.ar-dropbox-sync:dropbox-sync-compose:1.2.0")
// implementation("com.github.actionanand.ar-dropbox-sync:sync-crypto:1.2.0")
```

The existing `settings.gradle.kts` includes:

```kotlin
repositories {
    google()
    mavenCentral()
    maven("https://jitpack.io") {
        content { includeGroup("com.github.actionanand.ar-dropbox-sync") }
    }
}
```

The filter limits JitPack resolution to the AR Dropbox Sync group. To switch, verify the desired release is available on JitPack, comment both Maven Central lines, uncomment both JitPack lines, and rebuild/test. Do not mix groups because their classes overlap despite different group IDs. No publishing plugin, signing key, new Dropbox App Key, app configuration change or import change is needed to consume the same library version from a different registry. Feature CI verifies the four POMs from the selected registry before building.

Links: [Maven Central modules](https://central.sonatype.com/namespace/io.github.actionanand.ar) · [JitPack project](https://jitpack.io/#actionanand/ar-dropbox-sync) · [Library publishing guide](https://github.com/actionanand/ar-dropbox-sync/blob/1.2.0/documentation/PUBLISHING.md).

## Local development

For local development set the existing public Dropbox App Key and build from the LocalTell repository:

```bash
export DROPBOX_APP_KEY=YOUR_EXISTING_PUBLIC_APP_KEY
gradle :app:assembleDebug
```

Keep the original Dropbox app registration and callback. Never embed a Dropbox App Secret.

## LocalTell configuration

Source: app/src/main/java/com/actionanand/localtell/app/dropbox/LibraryDropboxIntegration.kt.

| Setting | Value |
| --- | --- |
| appName / appFolderName | LocalTell |
| appKey | Existing DROPBOX_APP_KEY |
| enabled | Existing app-config.json enableCloudBackup flag |
| managedDirectory | Production: /localtell-managed-backups; debug: /localtell-debug-backups; encrypted debug: /localtell-library-test-backups |
| backupFilePrefix / extension | LocalTell / bklt |
| retentionCount | 3 |
| retentionEnabled | true, including debug |
| retentionScope | MANAGED_DIRECTORY |
| maxBackupBytes | AppBackupCodec.MAX_BYTES (20 MiB); encrypted builds add PasswordEnvelope.V1_OVERHEAD_BYTES |
| passwordProtectionEnabled | true for release and opt-in encrypted debug builds; false for ordinary debug |
| password policy | 8–18 Unicode code points; uppercase, lowercase, number, symbol, offline weak-password screening including LocalTell variants |
| user-editable size/retention | disabled in every build |
| initialSchedule | OFF, 2:00 AM local, Sunday, connected network |
| storageNamespace | localtell |
| defaultLanguage | ENGLISH |

Optional debug encryption (`-PlocaltellDropboxTestEncryption=true`) selects /localtell-library-test-backups and enables password protection. Ordinary debug uses /localtell-debug-backups. Release always requires password protection and retains /localtell-managed-backups. All builds keep three-backup retention and fixed size policy; neither editor is exposed. Use synthetic data and a separate Dropbox test account for debug testing. All builds consume the published 1.2.0 artifacts; temporary candidate source sets and local repository overrides have been removed. The single initializer owns the shared password policy and host terms. Existing passwords are authenticated without new-creation rules. New uploads pause until password setup or authentication succeeds.

The managed folder is reserved for automatic snapshots. Retention runs only after a fresh verified upload, not an already-current sync; cutoff timestamp ties are preserved. A valid matching manual backup copied into that folder may be removed. Store manual exports outside the managed folder. Invalid or differently encrypted backups can remain beyond three. Read-only checks, navigation and language changes do not delete backups.

The library handles Dropbox authorization, transport, scheduling and snapshot comparison. LocalTell owns .bklt encoding, logical fingerprint, domain validation and transactional SQLite restoration. The local import/export/share feature is independent. Nonempty LocalTell datasets allow merge rather than destructive replacement. Saved-place overflow is preserved within hard bounds; trim before subsequent uploads where required.

## UI and localization

The shared Material panel inherits LocalTell's theme and active locale. English, Tamil and Sanskrit are included, with English for unsupported primary languages. No independent Dropbox language setting exists. Host-generated previews use LocalTell's locale manager and the library's effective resource context. Save is rightmost in settings dialogs; weekday chips use the theme; list cards show date, AM/PM time and size. Empty-device restore is offered once per connected session/revision. Nonempty conflicts require explicit review; language changes do not re-open dismissed tickets.

## Migration and rollout

See [LocalTell migration](ar-dropbox-sync-migration.md). The release path maps legacy credentials, settings, ownership and obsolete workers. Debug builds do not exercise real signed production migration. The old engine, scheduler, OAuth logic and UI have been removed. Only credential/settings migration and inert compatibility workers for persisted WorkManager names remain.

Before rollout:
- Verify CI on the exact library and app commit and install the feature APK.
- Test empty-device restore, nonempty merge, no-op sync, all three networks, scheduling, locale switches, disconnect/reconnect and local export.
- Verify actual Dropbox retention with five or more synthetic managed backups and a manual file outside the folder.
- Test an in-place signed upgrade and legacy key/work cancellation. Do not uninstall real data to work around debug signing mismatch.
- Verify anonymous published dependency resolution and successful feature CI before merging to main-android.

No app version bump or production rollout is implied by a feature build.
