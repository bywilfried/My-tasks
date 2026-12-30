# My Tasks

An open-source Android task manager focused on flexible organization, customizable widgets and everyday productivity.

<div align="center">

[![Latest release](https://img.shields.io/github/v/release/bywilfried/My-tasks?label=Latest%20release)](https://github.com/bywilfried/My-tasks/releases/latest)
[![Download APK](https://img.shields.io/badge/Download-APK-blue)](https://github.com/bywilfried/My-tasks/releases/latest)
![Android 8.0+ (API 26)](https://img.shields.io/badge/Android-8.0%2B-3ddc84)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue)](LICENSE)

[![Add to Obtainium](https://img.shields.io/badge/Obtainium-Add%20app-3949ab)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/bywilfried/My-tasks)
[![Add F-Droid / Neo Store repository](https://img.shields.io/badge/F--Droid%20%2F%20Neo%20Store-Add%20repository-287b45)](https://fdroid.link/#https://bywilfried-fdroid.netlify.app/fdroid/repo?fingerprint=45856715E3E255BF1C2347FD9AE9C6E660208785635F514634787F944B843C1F)

[Explore the source](https://github.com/bywilfried/My-tasks/tree/main) · [Releases](https://github.com/bywilfried/My-tasks/releases) · [Report an issue](https://github.com/bywilfried/My-tasks/issues) · [☕ Support development](https://buymeacoffee.com/bywilfried)

[Verify APK](#apk-signature-verification) · [Privacy policy](PRIVACY.md) · [Other apps](https://apps.bywilfried.fr)

</div>

## Features

- Tasks, subtasks, recurring tasks and reminders.
- Direct editing of newly created subtasks from the task editor and existing tags from the tag picker.
- Material 3 task editor customization: reorder fields and show or hide them with visibility controls.
- Lists, tags, filters and places.
- Select locations on the map with a GPS-coordinate fallback if an address cannot be retrieved.
- Three tag grouping modes for tasks and subtasks.
- Configurable empty tag groups, independently for each list and widget.
- Quick task creation directly inside tag groups.
- Customizable group headers, tag chips and home screen widgets.
- Centralized management of lists, tags, filters and places, with drag-and-drop reordering.
- CalDAV synchronization and local task management.

## Builds and variants

| Edition | Android package |
| --- | --- |
| Tasks | `com.bywilfried.tasks` |
| Tasks-dev | `com.bywilfried.tasksdev` |

Both editions can be installed side by side.

The APK filename and GitHub Actions artifact name include the actual Android version name (for example, `Tasks-0.10.0.apk` for Release and `Tasks-0.10.0-dev.apk` for Dev).

Use the [Build Dev workflow](https://github.com/bywilfried/My-tasks/actions/workflows/bundle.yml) to test a branch, or the [Build Release workflow](https://github.com/bywilfried/My-tasks/actions/workflows/release.yml) to build the stable APK from main.

## APK signature verification

**Official release package:** `com.bywilfried.tasks`

**SHA-256 signing certificate fingerprint:**

```text
52:6F:69:3C:25:C3:99:B7:86:71:B6:D8:C1:CB:49:27:DF:EA:02:1B:9D:FA:7A:91:3B:A8:70:57:D9:D7:0F:F1
```

With the Android SDK Build Tools installed, check the signature of your downloaded APK (replace the example filename with its actual local filename):

```bash
apksigner verify --verbose --print-certs "app.apk"
```

Verify that the command succeeds and that the SHA-256 certificate digest matches the expected value above. The signing certificate fingerprint remains the same while the same signing key is used; the SHA-256 checksum of the APK file itself generally changes with each build. This fingerprint is for the official release package, not the F-Droid repository signing certificate. Debug builds may have different signing keys.

Reference: [Release build v0.10.0](https://github.com/bywilfried/My-tasks/actions/runs/52410012250).

## Acknowledgements

My Tasks is based on [Tasks.org](https://github.com/tasks/tasks), which in turn builds on the open-source Astrid Android application. Many thanks to the original developers, translators and contributors for their work.
