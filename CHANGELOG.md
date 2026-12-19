# Changelog

## [1.3.0] - 2026-12-20

### Added
- Optional root access setting (off by default) that adds the `/` filesystem to Select storages and the folder picker
- Termux home (`/data/data/com.termux/files/home`) added to Select storages when root access is enabled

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
