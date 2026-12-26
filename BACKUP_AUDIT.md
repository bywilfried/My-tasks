# Backup audit and portable transfer

Baseline: My-tasks main 6189091 (version 0.9.0). The portable feature uses a separate versioned JSON envelope; it does not change automatic backup, Drive upload, Android Backup Agent or the old import button.

## Existing backups

| Area | Historical JSON backup |
|---|---|
| Tasks and subtasks | Task entities, recurrence, status, parent links; parent links are updated on restore. Existing task UUIDs or matching CalDAV remote task identities are skipped, not overwritten. |
| Reminders and locations | Alarm rows, geofences and places. Old formats have migration paths. |
| Tags, lists and filters | Tags and tag relationships, custom filters, CalDAV accounts and calendars, list metadata. Duplicate metadata is skipped or mapped by existing identifiers/name/URL. |
| Synchronization state | Dirty/synced versions, CalDAV task records and cached VTODO, legacy Google Tasks migration. Account password and error fields are serialization-transient. Account names, URLs and usernames are present. |
| Comments and files | Comment rows, attachment rows and task-attachment relations, not the actual attachment file contents. Local paths and URI permissions may not work on another device. |
| Preferences | All default Android SharedPreferences values of five types: int, long, string, boolean and string set. Float values, separate stores and OS settings are not included. Import ignores five bookkeeping keys (current version, Android backup time, device install version, last backup, install date); other keys are applied without a positive allowlist. |
| Fork appearance | SharedPreferences palette seeds (day/night), dynamic color, grouping, font size, padding, color, global empty group selection and launcher choice are included **if explicitly written**. The stored launcher index alone is not a PackageManager alias restore. |
| Per-list grouping and sorting | DataStore filter_sort_... values, including independent empty group visibility/selection, are not exported. |
| Widgets | Stored settings use the preference key plus Android widget ID. The file contains those keys, including fork-specific font, padding, group color, visibility and chosen tags. Import does not bind or remap Android widget instances; ID collisions are possible. Layout and widget placement belong to the launcher. |
| Android backup | TasksBackupAgent uses TasksFileBackupHelper to transfer the same internal backup.json, not a separate full application snapshot. |
| Google Drive / scheduled backup | TasksJsonExporter writes the same backup to internal storage, copies to configured local directory, schedules Drive upload, and notifies Android BackupManager. |
| Restore safety | Historical import processes metadata/preferences then tasks. No encompassing transaction; IOException is logged and legacy callers may receive a partial result. Existing functionality is retained for compatibility. |

## New portable format (schema 1)

- Three export choices: data only, portable configuration (including widget templates), or both. Files are created with Android document picker. Explicit marker, schema version, timestamp and typed preference values.
- Positive allowlists for SharedPreferences/DataStore/widget settings; no tokens, passwords, cloud authentication, debug/subscription state, install IDs, storage URI grants, private backup paths, or transient synchronization preferences. Task content itself can contain private information. Account metadata remains part of data export; accounts may require authentication again.
- The data block reuses the known task exporter with preferences omitted. Historical JSON remains readable using its original import flow. New portable import prompts for data, settings and widget templates separately.
- A widget template must be mapped to an existing target widget. No attempt to bind or place widgets automatically; task collapse IDs are deliberately excluded. Custom filter references can be mapped by title, tags by UUID or unique matching name, and list preferences by matching calendar UUID; missing target filters or tag/list/location references are skipped rather than blindly using local IDs.
- The explicit settings recorded in the source are merged. Unspecified app preferences are not globally cleared (except empty tag selection, where absence means all); mapped widget templates reset absent supported settings to their defaults. Platform language/permissions/notification channels, custom ringtone URIs and attached file bytes are not transferred. Some preference changes need an app restart.
- Launcher aliases are changed only for an allowed icon choice and within rollback handling; defaults remain edition-specific.
- Restore creates an app-private portable-recovery.json (exportable from the same screen), then runs task import in a Room immediate transaction with errors propagated, without legacy preference writes. Preference edits use synchronous SharedPreferences commit and atomic DataStore edit. On failure, touched preferences, changed cached VTODO files and launcher aliases are restored to their previous values; database inserts roll back. This is not a cross-store crash-proof transaction: abrupt process termination or disk failure may require the recovery file. Recovery import follows the same merge semantics and does not erase existing tasks.
- Backup limit 32 MiB to avoid unbounded JSON parsing; export fails rather than silently truncating. No archive encryption; store backup files securely.
- English, French, German, Spanish, Italian, Dutch and Portuguese UI strings; other locales fall back to English.

## Verification

Branch-only CI validates generic debug/release APKs and identities, Android/JVM tests, lint, plus backup instrumentation tests across API 30–37 (Android 11 through the compile SDK). The tests exercise actual Android database and content resolver behavior; interactive document providers and launcher widget placement still require device testing. No release publication.
