# ORBYN

Obsidian Emerald Material 3 Android file manager and universal storage workspace built with Kotlin, Jetpack Compose, Navigation Compose, and SQLite.

## Features

- **Real Device & SD Card Storage**: Detects and browses Internal Storage (`/storage/emulated/0`), removable SD cards & USB OTG drives (via `StorageManager` + hot-plug broadcast receiver), App-Private Vault, persistable SAF folders (`OpenDocumentTree`), and read-only `/system` inspection.
- **Full Read/Write Operations**: Grant **All Files Access** (Android 11+) or legacy storage permissions (Android 8–10) to directly create folders/files, edit text/code, copy/cut/paste across volumes (`Internal ↔ SD Card ↔ Vault ↔ SAF`), move, rename, delete, compress `.zip`, extract `.zip` (Zip-Slip protected), and compute SHA-256 checksums.
- **Home Dashboard**: Side-by-side Canvas arc gauges (Internal, SD Card/SAF, Indexed), live dot-matrix category distribution chart, Spaces deck, quick actions, and SHA-256 duplicate cleaner.
- **Volumes & Integrations Hub**: Paired visual cards for every mounted volume with live `StatFs` capacity bars, `R/W` / `RO` / `LOCKED` status, one-tap permission setup, and SAF mount/unmount controls.
- **Local Storage Command Console**: Deterministic shell accessible from the glowing center orb executing real commands (`volumes`, `ls`, `du`, `pwd`, `mkdir`, `touch`, `cat`, `stat`, `hash`, `zip`, `rm`, `find`, `dup`, `help`) with structured JSON output and timing.
- **File Inspector & Previews**: Native `PdfRenderer` multi-page PDF viewer, sampled `BitmapFactory` image viewer, `MediaPlayer` audio playback, `MediaMetadataRetriever` video metadata, editable UTF-8 text/code editor, ZIP contents viewer, JSON Inspector tab, and `FileProvider` sharing/external opening.
- **Spaces, Knowledge Graph & Timeline**: SQLite-backed virtual Spaces & notes, radial multi-color Space-to-file Canvas graph, and grouped `Today / Yesterday / Earlier` vertical Timeline spine.
- **Adaptive Layout**: Bottom navigation bar with glowing center Console orb on phones; full left Navigation Rail on tablets/expanded screens.

## Build

```bash
./gradlew :app:assembleDebug
```

## GitHub Actions APK Build

Push to `main`/`master`, open a pull request, push a `v*` tag, or run **Build Android APK** manually from the **Actions** tab (`.github/workflows/build.yml`). Built APKs are uploaded as `ORBYN-debug-apk` and `ORBYN-release-apk` artifacts, and tag pushes (`v*`) attach them to a GitHub Release.

To re-sign release APKs with your own keystore, add these repository secrets:

- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`