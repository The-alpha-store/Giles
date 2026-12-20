# ORBYN

Dark-first Material 3 Android file manager and universal digital workspace built with Kotlin, Jetpack Compose, Navigation Compose, and SQLite.

## Features

- **Home Dashboard**: Real `StatFs` device storage metrics, indexed file & category counts, quick actions (New Folder, Photo Picker, Import Files, New Space), recent files, and real SHA-256 duplicate scanning & cleanup.
- **File Explorer**: App-private internal storage plus user-mounted Storage Access Framework (`OpenDocumentTree`) folders, breadcrumbs, list/grid toggle, sorting, type/hidden filters, multi-select delete, real ZIP compression & extraction (with Zip-Slip protection), copy/move/rename/delete, and create text/code files.
- **File Details & Preview**: Native `PdfRenderer` multi-page PDF viewer, sampled `BitmapFactory` image viewer with dimensions, real `MediaPlayer` audio player with seek bar, editable UTF-8 text/code editor with save, `MediaMetadataRetriever` video metadata, ZIP archive entry list & extract, async SHA-256 checksum, bookmarks, and Space links.
- **Spaces (Workspaces)**: SQLite-backed collections across folders with Space notes, create/delete Spaces, non-destructive linking/unlinking, and interactive Knowledge Graph.
- **Universal Search**: Timed real search across local files (with full-text snippets), Spaces, and mounted SAF trees, supporting operators (`modified:last-week`, `type:pdf`, `type:md`, `size:>1mb`) and keyword expansion.
- **Activity Log**: Persistent SQLite chronological log of file operations, indexing, scans, and Space links with category filtering and clear-all support.
- **Android Integration**: Zero broad storage permissions—uses `PickMultipleVisualMedia`, `OpenMultipleDocuments`, `OpenDocumentTree` with persistable permissions, and `FileProvider` for `ACTION_SEND` sharing and `ACTION_VIEW` external launching.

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