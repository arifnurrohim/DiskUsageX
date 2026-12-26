# Changelog

## [1.2.9] - 2026-12-25

- Removed in-app APK download/install and `REQUEST_INSTALL_PACKAGES`; updates open the GitHub Releases page in a browser
- Disabled cleartext network traffic (`usesCleartextTraffic=false`)

## [1.2.8] - 2026-12-25

- Top-right Settings is a gear-only button, pinned to the end of the top bar

## [1.2.7] - 2026-12-25

- Keep the labeled Settings button pinned to the top-right while the storage selector shrinks beside it

## [1.2.6] - 2026-12-25

- Prioritize the labeled Settings button in the top bar so its label stays visible at large font sizes

## [1.2.5] - 2026-12-25

- Made the top-right Settings button clearly visible and labeled; top bar now shrinks safely on narrow screens and large fonts

## [1.2.4] - 2026-12-25

- Wildcard (`*`) search in Files and Folders, matching numbered prefixes with cached patterns and results

## [1.2.3] - 2026-12-22

- Reset open-with choices now lets you clear selected file types or reset all

## [1.2.2] - 2026-12-22

- Added manual "Check for updates" in Settings (GitHub releases)

## [1.2.1] - 2026-12-22

### Added
- Apps file type group for package files (`.apk`, `.apks`, `.xapk`, `.apkm`, `.aab`)


## [1.2.0] - 2026-12-20

### Added
- Checkboxes in the Folders tab for selecting and deleting files, with a shared selection bar
- Search field in Files to filter by file name or full path
- Search field in Folders to filter the current folder's folders and files

## [1.1.0] - 2026-12-15

### Added
- Swipe a file left or right to whitelist (hide) it from Files and Folders, with slide animation
- Whitelisted files dialog in Settings: compact list, per-file X restore, and Restore all
- Open-with picker remembers the chosen app per file extension; reset in Settings
- Included folders filter, plus scanning options (scan on launch, hidden files/folders)
- Folders tab lists files in the current path and honors the Types filter
- Show all moved to the Types tab; active type filter shown in Files/Folders headers
- Statistics dialog with scan history bar chart
- Last-scan cache restored on launch with timestamp
- Select all / Deselect all for enabled file types
- Moved file size left and checkbox right; tapping a file opens it, long-press shows details

## [1.0.0] - 2026-12-13

- Initial release: disk usage scanner with Map, Files, Folders and Types views.
