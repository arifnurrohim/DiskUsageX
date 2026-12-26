# Disk UsageX

<p align="center">
  <img src="docs/screenshots/og.png" alt="DiskUsageX — Android storage analyzer" width="720">
</p>

A fast, private disk usage analyzer for Android. Scan your storage, see what is taking up space, and clean it up — with no ads, no tracking, and no data collection.

Website: **https://arifnurrohim.my.id/diskusagex/**

## Download

Grab the latest APK from the [Releases](https://github.com/arifnurrohim/DiskUsageX/releases/latest) page. Each release includes a SHA-256 checksum.

- Package: `app.arifnurrohim.diskusage`
- Minimum Android: 8.0 (API 26)
- Target Android: 16 (API 36)

## Screenshots

<p align="center">
  <img src="docs/screenshots/files.png" alt="Files tab showing the largest files" width="250">
  <img src="docs/screenshots/folders.png" alt="Folders tab showing subfolders and files in the current path" width="250">
  <img src="docs/screenshots/types.png" alt="Types tab showing storage usage by file type" width="250">
</p>

- **Files**: biggest first, with size, full path, and checkboxes for bulk actions.
- **Folders**: subfolders and files for the current path, with sizes and file counts.
- **Types**: a size breakdown by group; tap a group to filter the file lists.

## Features

- **Scan** internal storage and supported SD cards, with progress and cancel
- **Files** view: all files sorted by size, name, or date, with bulk selection and delete
- **Folders** view: browse the folder tree; shows both subfolders and files in the current path, with the active type filter applied
- **Types** view: see storage usage per file type, tap a type to filter files and folders, or "Show all files"
- **Storage map** (optional): interactive treemap of folders and files
- **Folder rules**: include only specific folders and exclude folders from scans
- **Whitelist**: swipe any file left or right to hide it from Files and Folders; manage and restore hidden files in Settings
- **Open with**: pick an app once per file extension and it is remembered; reset choices in Settings
- **Scan options**: scan on launch, hidden files, hidden folders, scan on demand
- **Statistics**: scan history with recovered space and a bar chart
- **Wildcard search**: use `*` in Files and Folders search to match zero or more characters against item names (including numbered prefixes like `(1)`)
- **Last-scan cache**: instantly restores your previous results on launch
- **Themes**: dark/light with lavender, teal, and pink accents

### Search with wildcards

Search matches item names in full (case-insensitive), including the numbered prefix. `*` matches zero or more characters; without `*`, the name must match exactly. Compiled patterns and filtered results are cached for fast lookups.

| Query | Matches |
|-------|---------|
| `(1)` | `(1)` exactly |
| `(1)*` | `(1)`, `(12)`, `(100)` |
| `(*)` | any item with a numbered prefix |
| `*name*` | any item containing "name" |
| `*` | all items |

## Build

Requirements: JDK 17+ (21 recommended) and the Android SDK with platform 37 or 36 and matching build-tools. The build script compiles resources with `aapt2`, Java with `javac`, dexes with `d8`, aligns, and signs — no Gradle needed.

```bash
./tools/build.sh
```

Output: `build/DiskUsageX-<version>.apk`.

### Signing

For a release build, provide signing values via environment variables or a local (git-ignored) `env_diskusage` file:

```bash
KEYSTORE=release.keystore
KEY_ALIAS=diskusage
STORE_PASS=...
KEY_PASS=...
```

Without a keystore configured, the build is signed with a generated debug key.

### CI

- `.github/workflows/build.yml` builds a development APK on every push and pull request.
- `.github/workflows/release.yml` builds and publishes a signed GitHub Release when a tag like `v1.1.0` is pushed. Repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_PASSWORD`, `KEY_ALIAS`.

Versioning follows `MAJOR.MINOR.PATCH` with patch numbers capped at 9 (`1.1.9` → `1.2.0`). Versions live in `version.properties`.

## Permissions

- `MANAGE_EXTERNAL_STORAGE` (and legacy read/write storage on older Android versions) — needed to scan and manage files
- `INTERNET` — only for the manual "Check for updates" against GitHub Releases; the app never sends user data
- No in-app APK installer; updates open the GitHub Releases page in your browser

## License

No license has been specified for this repository yet.
