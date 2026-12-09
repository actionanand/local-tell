# AR Dropbox Sync in LocalTell

LocalTell consumes the reusable [AR Dropbox Sync](https://github.com/actionanand/ar-dropbox-sync) Android library. This document covers only LocalTell-specific integration. For generic library setup, supported configuration and APIs, refer to the library README and its documentation.

## Current dependency and build

LocalTell consumes the public Maven Central release directly:

```kotlin
implementation("io.github.actionanand.ar:dropbox-sync-compose:1.0.1")
```

The root settings declare `google()`, `mavenCentral()` and a JitPack repository filtered to the AR Dropbox Sync multi-module group. No sibling source checkout, composite build, Maven-local staging, direct Dropbox SDK dependency or legacy engine selection is required. Feature CI checks all four public POMs from the selected registry and then builds the app using normal Gradle dependency resolution.

To switch to JitPack after verifying public availability, comment out the Maven Central implementation and uncomment this adjacent alternative in `app/build.gradle.kts`:

```kotlin
implementation("com.github.actionanand.ar-dropbox-sync:dropbox-sync-compose:1.0.1")
```

Keep only one active dependency. The Compose module transitively resolves the Android, core and crypto modules. App configuration, Kotlin imports, Dropbox credentials and backup data remain the same when switching registries at the same library version.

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
| managedDirectory | /localtell-managed-backups |
| backupFilePrefix / extension | LocalTell / bklt |
| retentionCount | 3 |
| retentionEnabled | true, including debug |
| retentionScope | MANAGED_DIRECTORY |
| maxBackupBytes | AppBackupCodec.MAX_BYTES (12 MiB); encrypted test adds 57 bytes |
| passwordProtectionEnabled | false for ordinary builds |
| initialSchedule | OFF, 2:00 AM local, Sunday, connected network |
| storageNamespace | localtell |
| defaultLanguage | ENGLISH |

Optional debug encryption (`-PlocaltellDropboxTestEncryption=true`) selects /localtell-library-test-backups and enables password protection. That is a separate dataset. Use synthetic data and a separate Dropbox test account where possible.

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
