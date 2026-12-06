# AR Dropbox Sync feature integration

This experimental LocalTell Android branch consumes the unpublished library at `d3018dfd0ad5953794a023dd42f1932e8f3fabeb`. No Central or JitPack release is needed. Feature CI checks out that exact public commit, builds its four artifacts into a job-local Maven repository, validates them and uses the compiled dependency to build LocalTell.

Local development: clone `actionanand/ar-dropbox-sync` alongside LocalTell, checkout the pinned commit, and use the normal LocalTell Android build (with its existing DROPBOX_APP_KEY environment variable). Alternatively set LOCALTELL_DROPBOX_SYNC_SOURCE to the source checkout. Set LOCALTELL_DROPBOX_MAVEN_REPO to an explicitly populated local Maven repository to test compiled artifacts instead. External dependencies still require normal Gradle repository access.

The library owns authorization, secure credentials, transport, password protection, conflict checking and scheduling. LocalTell owns the existing .bklt schema, logical fingerprint, saved-place and journey SQLite transactions, and local export/import UI. The old implementation remains compiled for reference and explicit legacy comparison with `-PuseArDropboxSync=false`; its worker and scheduler entry points are gated off when the library is enabled. Never switch engines on the same active installation casually: they have separate journals and credentials.

## Debug APK safety

- Existing feature workflow debug application ID suffix is unchanged. The debug build uses `/localtell-library-test-backups` in the Dropbox App Folder, NOT the production `/localtell-managed-backups` directory. Use a test Dropbox account if possible. The existing app key and SDK manifest callback are unchanged. Debug starts disconnected, with frequency OFF and password management enabled. Select Manual or Daily/Weekly explicitly, then configure a password.
- Retention is three verified owned backups in the isolated folder. Plaintext testing is possible on a fresh test installation with `-PlocaltellDropboxTestEncryption=false`. Previously configured passwords remain active per library policy.
- Replacement is deliberately allowed only when the host database is empty. Use Merge for nonempty data or Keep local for conflicts. The transaction rechecks the fingerprint before writing and before committing. Over-limit saved places are preserved; trim manually before uploads.
- The existing release configuration uses the original folder, app key, plaintext mode, filename prefix, 12 MiB limit and 2 AM scheduling. It maps legacy credentials, settings and ownership using the library migration API. It is **not** approved for deployment until an in-place signed upgrade is tested, including pending legacy receipts, migration and old work cancellation.
- A GitHub-hosted debug APK may not update an existing debug APK signed with a different debug keystore. Do not uninstall an app containing real data to work around a signing mismatch; export local data first and test on a separate device/profile.

## Manual verification

From Settings > Backup & Restore, connect Dropbox; select Manual; configure password; back up synthetic saved places and journey records; review and merge or restore into an empty device; verify correct and incorrect passwords, password change, retention, network restrictions, daily/weekly scheduling, restart, conflicts on two devices and disconnect/reconnect. Verify local export/share/restore remain unchanged.

The new library UI uses its resource labels, with existing LocalTell translations reused for common controls and the safety labels localized in English, Tamil and Sanskrit. Remaining library-only controls currently use the library's English resources. Keep this branch out of production until live tests, localization polish, rollback strategy and signed migration are reviewed.

No version bump, publishing, data-repository changes or production deployment is part of this integration.
