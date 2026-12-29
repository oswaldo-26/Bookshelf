# Bookshelf

Bookshelf is an Android app for reading PDFs and writing book-length manuscripts. It keeps library and writing data on the device.

## Features

### Reading

- Import PDF books from the device or scan a selected folder.
- Organize books into shelves and ordered series.
- Track reading progress, sessions, pages read, reading time, calendar activity, and streaks.
- Use bookmarks, highlights, notes, and sticky notes while reading.
- Browse a PDF’s table of contents and page thumbnails.
- Adjust page tone, brightness, margins, page-turn animation, and zoom. Zoomed pages can be panned and their position locked.
- View reading activity and analytics in Profile.
- Check for newer app versions in Settings and open the matching GitHub release.

### Writing

- Create book projects with titled, reorderable chapters.
- Write plain prose with automatic local saving, word counts, and manuscript word goals.
- Use undo/redo, find and replace, adjustable editor text size, focus mode, and a full-project reading view.
- Create draft checkpoints, browse recent versions, and restore an earlier draft. Up to 12 checkpoints are kept per chapter.
- Export a complete manuscript as DOCX or PDF, with chapters in order and each chapter starting on a new page.

## Build

### Requirements

- Android Studio with Android SDK Platform 36
- JDK 17

Open the project in Android Studio and build the `app` debug variant, or run the Gradle wrapper from the project root:

```powershell
.\gradlew.bat :app:assembleDebug
```

On macOS or Linux:

```sh
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/Bookshelf.apk`.

## GitHub releases

Push a semantic version tag such as `v1.0.1` to build a versioned APK and publish it on the repository’s GitHub Releases page. Before publishing, configure the `BOOKSHELF_SIGNING_BUNDLE` Actions secret with the stable Android signing bundle. Each release renders the version-specific README directly in its description and also attaches it as a `README-vX.Y.Z.md` asset. The README lists commits since the prior version tag as feature and fix notes:

```sh
git tag v1.0.1
git push origin v1.0.1
```

The workflow builds a release APK and attaches `Bookshelf.apk` to the release. Releases signed with the configured stable key can install over earlier releases signed with that same key.

## Web PWA (PC & Browser)

A standalone, installable Progressive Web App lives in `web/` and deploys automatically to GitHub Pages via `.github/workflows/pages.yml`. Once **Settings → Pages → Source: GitHub Actions** is enabled on GitHub, open the published site in Chrome or Edge and click **Install app** to use Bookshelf offline on desktop or mobile.

## Technology

- Kotlin and Jetpack Compose
- AndroidX Material 3
- PDFBox Android for PDF reading and document handling
- ML Kit text recognition

## Data and privacy

Bookshelf stores app settings, reading activity, and writing projects locally on the device. Writing project metadata and chapter text are stored in the app’s private files area. There is no cloud sync in this version.
