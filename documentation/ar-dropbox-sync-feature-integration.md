# AR Dropbox Sync in LocalTell

LocalTell consumes the reusable [AR Dropbox Sync](https://github.com/actionanand/ar-dropbox-sync) Android library. This document covers only LocalTell-specific integration. For generic library setup, supported configuration and APIs, refer to the library README and its documentation.

## Current dependency and build

The feature branch uses the unpublished, pinned library commit `02ff4c3a05e7d3d4babb30801115b9865e715b86` (version 1.0.0). Feature CI checks out that revision, stages its four artifacts in a job-local Maven repository, validates them and builds the Android APK. Registry publication is not required for this feature build.

For WSL2/Linux local development, clone the public library beside LocalTell:

```sh
git clone https://github.com/actionanand/ar-dropbox-sync.git
cd ar-dropbox-sync
git checkout 02ff4c3a05e7d3d4babb30801115b9865e715b86
cd ../local-tell
export DROPBOX_APP_KEY=YOUR_EXISTING_PUBLIC_APP_KEY
gradle :app:assembleDebug
```

Alternatively set LOCALTELL_DROPBOX_SYNC_SOURCE to the library checkout path, or LOCALTELL_DROPBOX_MAVEN_REPO to a populated local Maven repository. Keep the original Dropbox app registration and callback. Do not add a Dropbox App Secret.

After public release and anonymous consumption verification, change LocalTell's build to resolve the published dependency normally from Maven Central (or JitPack, not both). Remove the mandatory sibling checkout and feature CI unpublished staging for normal release builds. Do not merge this source-only integration into main-android before that dependency path is ready.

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

The managed folder is reserved for automatic snapshots. Successful sync, including already-current sync, verifies the retained backups and prunes older eligible snapshots. A valid matching manual backup copied into that folder may be removed. Store manual exports outside the managed folder. Invalid or differently encrypted backups can remain beyond three. Read-only checks, navigation and language changes do not delete backups.

The library handles Dropbox authorization, transport, scheduling and snapshot comparison. LocalTell owns .bklt encoding, logical fingerprint, domain validation and transactional SQLite restoration. The local import/export/share feature is independent. Nonempty LocalTell datasets allow merge rather than destructive replacement. Saved-place overflow is preserved within hard bounds; trim before subsequent uploads where required.

## UI and localization

The shared Material panel inherits LocalTell's theme and active locale. English, Tamil and Sanskrit are included, with English for unsupported primary languages. No independent Dropbox language setting exists. Host-generated previews use LocalTell's locale manager and the library's effective resource context. Save is rightmost in settings dialogs; weekday chips use the theme; list cards show date, AM/PM time and size. Empty-device restore is offered once per connected session/revision. Nonempty conflicts require explicit review; language changes do not re-open dismissed tickets.

## Migration and rollout

See [LocalTell migration](ar-dropbox-sync-migration.md). The release path maps legacy credentials, settings, ownership and obsolete workers. Debug builds do not exercise real signed production migration. Old implementation remains available for explicit comparison via -PuseArDropboxSync=false; do not run both engines concurrently or casually switch engines on an active dataset.

Before rollout:
- Verify CI on the exact library and app commit and install the feature APK.
- Test empty-device restore, nonempty merge, no-op sync, all three networks, scheduling, locale switches, disconnect/reconnect and local export.
- Verify actual Dropbox retention with five or more synthetic managed backups and a manual file outside the folder.
- Test an in-place signed upgrade and legacy key/work cancellation. Do not uninstall real data to work around debug signing mismatch.
- Verify anonymous published dependency resolution and update production Gradle settings before merging to main-android.

No app version bump or production rollout is implied by a feature build.
