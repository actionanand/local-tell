# AR Dropbox Sync feature integration

This experimental LocalTell Android branch consumes the unpublished library at `4a6d65ce861db9797354e8113ddd279b8dd7bb19`. No Central or JitPack release is needed. Feature CI checks out that exact public commit, builds its four artifacts into a job-local Maven repository, validates them and uses the compiled dependency to build LocalTell.

Local development: clone `actionanand/ar-dropbox-sync` alongside LocalTell, checkout the pinned commit, and use the normal LocalTell Android build (with its existing DROPBOX_APP_KEY environment variable). Alternatively set LOCALTELL_DROPBOX_SYNC_SOURCE to the source checkout. Set LOCALTELL_DROPBOX_MAVEN_REPO to an explicitly populated local Maven repository to test compiled artifacts instead. External dependencies still require normal Gradle repository access.

The library owns authorization, secure credentials, transport, password protection, conflict checking and scheduling. LocalTell owns the existing .bklt schema, logical fingerprint, saved-place and journey SQLite transactions, and local export/import UI. The old implementation remains compiled for reference and explicit legacy comparison with `-PuseArDropboxSync=false`; its worker and scheduler entry points are gated off when the library is enabled. Never switch engines on the same active installation casually: they have separate journals and credentials.

## Debug APK safety

- Existing feature workflow debug application ID suffix is unchanged. The default plaintext debug build uses the existing `/localtell-managed-backups` directory in the Dropbox App Folder, matching production. It can review and restore existing backups; uploads are append-only and retention deletion is disabled for debug builds. Use a test Dropbox account if possible. The existing app key and SDK manifest callback are unchanged. Debug starts with frequency OFF on first use of the dataset and password management disabled, matching LocalTell's plaintext backup contract. Select Manual or Daily/Weekly explicitly. Authorization can persist from earlier debug builds, but this folder has its own library journal.
- Release retention is three verified owned backups; debug retention deletion is disabled for safety. Optional encrypted testing requires `-PlocaltellDropboxTestEncryption=true` and uses the original separate `/localtell-library-test-backups` dataset. Previously configured passwords and encrypted backups are preserved there.
- Replacement is deliberately allowed only when the host database is empty. Use Merge for nonempty data or Keep local for conflicts. The transaction rechecks the fingerprint before writing and before committing. Over-limit saved places are preserved; trim manually before uploads.
- The existing release configuration uses the original folder, app key, plaintext mode, filename prefix, 12 MiB limit and 2 AM scheduling. It maps legacy credentials, settings and ownership using the library migration API. It is **not** approved for deployment until an in-place signed upgrade is tested, including pending legacy receipts, migration and old work cancellation.
- A GitHub-hosted debug APK may not update an existing debug APK signed with a different debug keystore. Do not uninstall an app containing real data to work around a signing mismatch; export local data first and test on a separate device/profile.

## Manual verification

From Settings > Backup & Restore, connect Dropbox; select Manual; back up synthetic saved places and journey records without a password; review and merge or restore into an empty device; verify retention, network restrictions, daily/weekly scheduling, restart, conflicts on two devices and disconnect/reconnect. Password workflows belong to the separately opted-in encrypted test configuration. Verify local export/share/restore remain unchanged.

The new library UI uses its resource labels, with existing LocalTell translations reused for common controls and the safety labels localized in English, Tamil and Sanskrit. Remaining library-only controls currently use the library's English resources. Keep this branch out of production until live tests, localization polish, rollback strategy and signed migration are reviewed.

No version bump, publishing, data-repository changes or production deployment is part of this integration.

The host explicitly supplies `appFolderName = "LocalTell"`, `managedDirectory = "/localtell-managed-backups"` for plaintext backups, and `retentionCount = 3`. The app key, not the display folder name, controls Dropbox authorization. The new library defaults to unlimited retention if the count is omitted, zero or negative; count one uses a revision-conditional fixed filename. LocalTell retains its explicit count of three, with deletion disabled in debug until live integration testing succeeds. Existing unowned backups are preserved.

Empty-device restore now presents a popup automatically, with a compact review and safe mode choices. Errors no longer append internal enum names. The feature workflow executes the isolated SQLite backup instrumentation suite, including the two-place/two-journey empty-device restore regression. Debug retention remains disabled.

The Daily and Weekly trailing sync icons now invoke Sync now, like LocalTell master. Weekly weekday selection uses accessible, locale-ordered horizontal chips with theme-colored selection inline and in the schedule/network dialog. The existing schedule button opens configuration separately. The two-action schedule and time dialogs place Cancel on the right.

The library now includes complete English, Tamil and Sanskrit UI resources and follows LocalTell's selected locale. Device default follows Android resource selection. Host-specific restore previews use AppLanguageManager; other typed errors fall back to the library translations. See AR Dropbox Sync documentation/LOCALIZATION.md for extending languages.

Unsupported primary host languages use English by default, even when another supported language appears later in the system locale list. LocalTell explicitly configures `defaultLanguage = DropboxLanguage.ENGLISH`. There is no separate Dropbox language picker or user preference: the library follows the host language automatically. Adapter previews and custom errors resolve through the same scoped resource locale.

Uses the standard Material Sync icon; Save is the rightmost action in settings/time/password dialogs. Backup-list cards show date, AM/PM time and size. Automatic restore prompts are limited to empty local data and claimed once per cloud revision in the connected session; nonempty conflicts remain reviewable through explicit sync. Activity recreation and language changes do not reopen dismissed restore tickets.

Retention validation: LocalTell now opts in to managed-directory retention with count 3, including debug APKs. Only validated matching backups in the dedicated managed subfolder are eligible; manual exports outside it remain untouched. A successful Sync now (including an up-to-date sync) triggers cleanup after validating the three newest retained snapshots. A valid matching manual file copied inside this reserved subfolder is eligible for deletion. Debug retention is no longer disabled; this supersedes earlier test-phase notes.
