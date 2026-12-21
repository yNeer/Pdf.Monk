# PDF Monk

> *One quiet temple on your device for reading, annotating, converting, securing, and organizing PDFs — completely offline, with zero cloud uploads.*

---

## 1. Overview & Tech Stack

**PDF Monk** (`it.applabs.pdf.monk`) is an offline-first Android PDF studio and local document vault with 19 on-device PDF tools, a Google Drive-style reader with freehand ink doodling, structured App Folders, and a zero-dependency pure-Kotlin Model Context Protocol (MCP) connector.

| Layer | Technology | What It Does | Why It Was Chosen |
| :--- | :--- | :--- | :--- |
| **Platform / Language** | Kotlin `2.4.21` + Android SDK 37 (`minSdk 24`) | Native Android execution & coroutines concurrency | Type safety, structured async (`Dispatchers.IO`), broad device support |
| **UI & Styling** | Jetpack Compose + Material 3 + `MonkGlassPalette` | Saffron-orange translucent glass bento cards, custom `MonkUiIcons`, `PlayfulBabyMonkVector` artwork | Smooth spring physics, adaptive layouts, high-contrast Light & Dark modes |
| **Navigation & State** | Navigation Compose (`@Serializable`) + `MainViewModel` (`StateFlow`) | Type-safe screen routing & unidirectional reactive UI state | Compile-time route safety and lifecycle-aware collection (`collectAsStateWithLifecycle`) |
| **PDF & Document Engine** | `PdfBox-Android 2.0.27.0` + Android `PdfRenderer` + `DocumentFormatConverter` | Merging, splitting, compression, AES-128 locking, signatures, watermarks, numbering, DOCX/ODT/EPUB/MD/HTML/CSV/JSON conversion | Permissive Apache-2.0 / pure-Kotlin parsing and fast hardware-backed page rasterization |
| **OCR & QR** | ML Kit Text Recognition (`16.0.1`) + ZXing Core (`3.5.4`) | On-device OCR into searchable PDFs and offline QR stamp generation | Zero-network document scanning and deterministic vector barcode rendering |
| **Local Storage** | Room `2.7.0` (`MonkDatabase`) + Preferences DataStore (`1.1.7`) | Persistent local PDF index, folders, favorites, and user theme/export presets | Reliable offline SQLite persistence (`vault_documents`) with lightweight typed preferences |
| **Local MCP Connector** | `MonkMcpLocalServer` (`java.net.ServerSocket`) + `MonkMcpJsonRpc` + `MonkMcpClient` (`HttpURLConnection`) | Embedded JSON-RPC 2.0 (`2024-11-05`) MCP server & client over loopback or Wi-Fi LAN | Zero external server frameworks; enables AI/automation clients to inspect & edit Vault PDFs locally |
| **Optional Assets & Build** | OkHttp `4.10.0` (`SupportPackManager`) + Gradle `9.3.1` / AGP `9.1.1` + KSP | User-triggered download of open-source fonts/samples + fast incremental builds | Keeps base APK lean while allowing optional offline font/template expansion |

---

## 2. UI & Design

PDF Monk follows a calm, uncluttered sanctuary aesthetic inspired by saffron robes, frosted rice paper, and obsidian slate:

- **Themes & Contrast (`PdfMonkTheme`, `Color.kt`, `Theme.kt`)**: Explicit `ThemeMode.SYSTEM`, `ThemeMode.LIGHT` (warm ivory `#FFFDFB`, saffron `#FF6A1A`, soft peach glass), and `ThemeMode.DARK` (obsidian `#16100D`, roasted umber cards `#281D18`, warm-white ink `#FFFBF8`, vibrant semantic accents via `MonkGlassPalette`, and dynamic edge-to-edge system bars in `MainActivity`).
- **Spatial Layout & Navigation (`AppNavigation.kt`, `GlassComponents.kt`)**:
  - `MonkBackgroundAura` renders soft ambient saffron/amber glows behind an edge-to-edge `Scaffold`.
  - `FloatingIslandBottomBar` provides capsule navigation across the four main tabs (`Home`, `Tools`, `Vault`, `Packs`).
  - `ModalNavigationDrawer` offers quick theme switching, default page size (`A4`, `LETTER`, `FIT`), compression slider, Vault metrics, and direct access to the **MCP Connector**.
- **Handcrafted Visual System**:
  - **Custom Iconography (`MonkUiIcons`)**: Monk-inspired vector strokes (`TempleHome`, `LotusTools`, `ScrollVault`, `BridgeLink`, `CalligraphyNib`, `LotusHeart`, `SaffronSun`, `TempleMoon`, etc.).
  - **Illustrated Companions (`MonkVectorArt`)**: Role-based vector monk illustrations (`MonkRole.MEDITATE_READER`, `MERGE_TWINS`, `SPLIT_CHOP`, `LOCK_GUARDIAN`, `SIGN_SCRIBE`, etc.) plus custom adaptive launcher artwork (`ic_launcher_foreground.xml`).
  - **Google Drive-Style Reader (`PdfReaderScreen`, `PdfDriveDoodleOverlay`)**: Pinch-to-zoom, double-tap zoom, right-edge fast-scroll thumb, floating page counter pill, top Find-in-PDF bar, night reading color inversion, and a docked **Doodle Canvas** with pen/highlighter/eraser, palette swatches, stroke thickness presets, undo/redo, and save-as-copy or overwrite.
- **Reusable Building Blocks**: `GlassBentoCard` (with press bounce animation and `LocalContentColor` enforcement), `MonkSearchPill`, `MonkSquircleIconButton`, `MonkIconBadge`, `MonkTagBadge`, `MonkPrimaryButton`, `MonkGlassButton`, `SaveToAppFolderDialog`, and `CreateAppFolderDialog`.

---

## 3. Pages & Wiremap

All destinations are defined as type-safe `@Serializable` routes in `AppNavigation.kt`:

| Route Key | Screen Composable | Access Scope | Purpose |
| :--- | :--- | :--- | :--- |
| `RouteHome` | `HomeScreen` | Bottom Island (Tab 1) | Sanctuary dashboard: quick stats, App Folders strip, MCP status shortcut, Quick Access PDFs, featured tools, and one-tap PDF import |
| `RouteTools` | `ToolsHubScreen` | Bottom Island (Tab 2) | Searchable, category-filtered catalog of all **19 PDF tools** across 5 groups |
| `RouteVault` | `VaultScreen` | Bottom Island (Tab 3) | Full local document manager: instant search, App Folder chips, tag filters, Favorites, rename, move/copy to folders, share, and Downloads export |
| `RoutePacks` | `SupportPacksScreen` | Bottom Island (Tab 4) | One-click installer for optional JetBrainsMono fonts, sample PDFs, Markdown templates, and open-source notices |
| `RouteMcpConnector` | `McpConnectorScreen` | Drawer & Home Card | Local pure-Kotlin MCP HTTP/SSE server controls, Bearer token guard, live request log, JSON-RPC self-test, and built-in MCP client tester |
| `RouteReader(docId)` | `PdfReaderScreen` | From Vault / Home / Tool Output | Full-screen Google Drive-style PDF reader, text search, night invert, and live vector Doodle annotation mode |
| `RouteToolStudio(toolName, docId)` | `ToolStudioScreen` | From Home / Tools / Reader Menu | Dedicated studio workspace adapting per `PdfToolType` (page visual grid, signature pad, diff viewer, batch file pickers, progress & output actions) |

### Screen Hierarchy

```text
PdfMonkAppRoot (ModalNavigationDrawer + MonkBackgroundAura)
├── Top Bar Tabs (FloatingIslandBottomBar visible)
│   ├── RouteHome ──────────▶ RouteReader / RouteToolStudio / RouteVault(folder) / RouteMcpConnector
│   ├── RouteTools ─────────▶ RouteToolStudio(toolName)
│   ├── RouteVault ─────────▶ RouteReader(docId) / AppFolderDialogs
│   └── RoutePacks
└── Focused Studios (Chrome hidden)
    ├── RouteReader(docId) ─▶ Doodle Mode / Find-in-PDF / Quick Open in ToolStudio
    ├── RouteToolStudio ────▶ Output Preview -> Open in Reader / Save to Folder / Share / Downloads
    └── RouteMcpConnector ──▶ Local Server (127.0.0.1 / Wi-Fi LAN) & Client Console
```

---

## 4. Core Functions

- **19 On-Device PDF Tools (`PdfMonkEngine`, `DocumentFormatConverter`, `MainViewModel`)**:
  - *Organize*: `mergePdfs()`, `splitPdfByRanges()`, `splitPdfEveryNPages()`, `burstPdf()`, `organizePages()` (reorder, rotate 90/180/270, duplicate, delete).
  - *Convert To PDF*: `imagesToPdf()` (with `ScanFilterMode` contrast/B&W filters), `DocumentFormatConverter.convertDocumentToPdf()` (DOCX, ODT, EPUB, Markdown, HTML, CSV, JSON, TXT), `createPdfFromTextOrMarkdown()`.
  - *Convert From PDF*: `pdfToImagesZip()`, `DocumentFormatConverter.exportPdfToFormat()` (DOCX, MD, HTML, TXT), `runOcrScan()` using ML Kit (`TextRecognition`) + searchable PDF synthesis.
  - *Optimize & Security*: `compressPdf()` (stream packing + DPI resampling), `protectPdf()` (AES-128 user/owner password & permissions), `unlockPdf()`, `flattenAndGrayscalePdf()`.
  - *Sign, Stamp & Inspect*: `stampSignature()` (`SignatureDrawPad`), `watermarkPdf()`, `addPageNumbersAndHeader()`, `stampQrCode()` (`generateQrBitmap()` via ZXing), `inspectMetadata()` & `updateMetadata()`, `comparePdfs()` (line-by-line text diff).
- **Google Drive-Style Reader & Doodle Pipeline (`PdfReaderScreen`, `PdfMonkEngine.burnDoodlesIntoPdf`)**:
  - Page bitmap rendering via `PdfRenderer` with optional night inversion matrix.
  - Live `DoodleStroke` drawing (`PEN`, `HIGHLIGHTER`, `ERASER`, `PAN`) with undo/redo stacks baked vector-cleanly onto PDF pages (`saveDoodlesToPdf()`).
- **App Folders & Vault Management (`PdfVaultRepository`, `VaultDao`, `VaultScreen`)**:
  - Organizes files into built-in (`Quick Access`, `General`, `Work`, `Study`, `Receipts`, `Personal`) and user-created custom folders (`createAppFolder()`, `moveDocumentToAppFolder()`, `saveCopyToAppFolder()`).
  - Instant multi-field search (`fileName`, `folderName`, `actionTag`), favorites toggling (`toggleFavorite()`), system `FileProvider` sharing (`buildShareIntent()`), and public export to `Downloads/PDFMonk/` (`saveToDownloads()`).
- **Zero-Dependency Pure-Kotlin MCP Connector (`MonkMcpLocalServer`, `MonkMcpJsonRpc`, `MonkMcpClient`)**:
  - Speaks MCP JSON-RPC `2.0` (`initialize`, `ping`, `tools/list`, `tools/call`, `resources/list`, `resources/read`) over `POST /mcp`, `GET /sse`, and `GET /health`.
  - Exposes 8 live Vault tools: `list_vault_pdfs`, `search_pdf_text`, `extract_pdf_text`, `inspect_pdf_metadata`, `merge_pdfs`, `split_pdf`, `compare_pdfs`, `watermark_pdf`, and `create_pdf_from_markdown`.
  - Protected by configurable random Bearer token (`generateToken()`) and default `127.0.0.1` loopback binding (`McpBindMode.LOOPBACK_ONLY` or optional `WIFI_LAN`).

---

## 5. Flowcharts

### (a) Primary User Journey

```mermaid
flowchart LR
    U([Open PDF Monk]) --> H[Home Sanctuary]
    U -->|ACTION_VIEW PDF| R[Drive-Style PDF Reader]
    H -->|Pick PDF / Sample| R
    H -->|Browse 19 Tools| T[Tools Hub] --> TS[Tool Studio]
    H -->|Manage Folders| V[App Folders & Vault] --> R
    R -->|Pen / Highlighter| D[Doodle Overlay] -->|Save Copy / Overwrite| V
    TS -->|PdfBox / ML Kit / ZXing| OUT[Result Card]
    OUT -->|Store| V
    OUT -->|Export| DL[Downloads / System Share]
```

### (b) Local Storage, Processing & Optional MCP / Support Pack Sync

```mermaid
flowchart TD
    UI[Compose Screens] <-->|StateFlow| VM[MainViewModel]
    VM <--> REPO[PdfVaultRepository]
    REPO <--> ROOM[(Room: pdf_monk_vault.db)]
    REPO <--> FS[(Internal Files: files/vault/)]
    VM <--> PREF[(DataStore: pdf_monk_prefs)]
    VM --> ENG[PdfMonkEngine / DocumentFormatConverter]
    ENG --> FS
    MCP[Local AI / LAN Client] -->|HTTP JSON-RPC + Bearer Token| SRV[MonkMcpLocalServer]
    SRV --> RPC[MonkMcpJsonRpc] --> REPO
    RPC --> ENG
    VM -.->|User-Initiated Only| PACKS[SupportPackManager -> GitHub Raw Assets]
```

---

## 6. Database & Storage

PDF Monk operates **100% locally** without Firebase, user accounts, analytics SDKs, or cloud storage. (The `google-services` plugin is configured with `MissingGoogleServicesStrategy.WARN` and `googleServices.missing.passthrough=true` and no Firebase/Google backend libraries are compiled.)

### Room Database (`MonkDatabase` — `pdf_monk_vault.db`, version `2`)

Table: **`vault_documents`** (`VaultEntity`)

| Column | Type | Notes |
| :--- | :--- | :--- |
| `id` | `Long` (PK, autoGenerate) | Unique document identifier (`pdfmonk://vault/{id}`) |
| `fileName` | `String` | Display filename (`*.pdf`) |
| `filePath` | `String` | Absolute path inside `context.filesDir/vault/...` |
| `pageCount` | `Int` | Cached page count from `PdfMonkEngine.getPageCount()` |
| `sizeBytes` | `Long` | File size in bytes |
| `actionTag` | `String` | Provenance label (`Sample`, `Imported`, `Merged`, `Split`, `Doodled`, `Protected`, etc.) |
| `folderName` | `String` | App Folder name (default `"General"`, migrated in v1 -> v2 via `MIGRATION_1_2`) |
| `isEncrypted` | `Boolean` | True when AES-128 password-protected |
| `isFavorite` | `Boolean` | Pins document into `Quick Access` |
| `createdAt` | `Long` | Epoch milliseconds |

### Preferences DataStore (`pdf_monk_prefs`)

| Key | Type | Default |
| :--- | :--- | :--- |
| `theme_mode` | `String` (`ThemeMode`) | `"SYSTEM"` |
| `page_preset` | `String` (`PagePreset`) | `"A4"` |
| `compression_quality` | `Int` (`20..100`) | `78` |
| `keep_original` | `Boolean` | `true` |
| `reader_invert` | `Boolean` | `false` |
| `custom_folders` | `Set<String>` | Empty set |

### On-Device Directories & Export

- **App Vault Files**: `context.filesDir/vault/` (subdirectories per folder slug, e.g., `quick_access/`, `work/`, `study/`)
- **Support Packs**: `context.filesDir/support_packs/` (`fonts/`, `samples/`, `templates/`, `docs/`)
- **Share Staging**: `context.cacheDir/exports/` served strictly via scoped `FileProvider` (`${applicationId}.fileprovider`)
- **User Export**: Public `Downloads/PDFMonk/` written via Android `MediaStore.Downloads` (`API 29+`) without requiring broad external storage permissions

---

## 7. Setup, Build & CI/CD Release

### Source Tree (Top 2 Levels of `app/src/`)

```text
app/src/
├── main/
│   ├── AndroidManifest.xml
│   ├── java/com/example/
│   └── res/
├── test/
│   └── java/com/example/
└── androidTest/
    └── java/com/example/
```

Inside `app/src/main/java/com/example/`: `data/` (`local`, `repository`, `support`), `mcp/` (`MonkMcpClient`, `MonkMcpJsonRpc`, `MonkMcpLocalServer`), `pdf/` (`DocumentFormatConverter`, `PdfMonkEngine`, `PdfToolType`), and `ui/` (`MainViewModel`, `components`, `navigation`, `screens`, `theme`).

### Environment Configuration

No API keys or cloud credentials are needed to build or run PDF Monk. `.env.example` exists solely as an optional placeholder file:

```dotenv
# Optional build environment variables.
# Keep keys commented out if unused so they are not packaged in the APK.
# GEMINI_API_KEY=MY_GEMINI_API_KEY
```

### Local Build & Test Commands

```bash
# Make Gradle wrapper executable and restore debug keystore (first clone)
chmod +x gradlew
[ -f debug.keystore ] || base64 -d debug.keystore.base64 > debug.keystore

# Run all JVM & Robolectric unit tests
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug

# Output: app/build/outputs/apk/debug/app-debug.apk
```

### GitHub Actions CI/CD & Version-Named APK Releases

Two workflows are configured under `.github/workflows/`:

1. **Continuous Integration (`android-ci.yml`)**: Runs on every push and pull request to `main` / `master`, executes `:app:testDebugUnitTest` and `:app:assembleDebug`, and uploads `PDF-Monk-v<versionName>-debug.apk` with a SHA-256 checksum.
2. **Versioned APK Release (`release-apk.yml`)**: Triggered when pushing a version tag (for example `git tag v1.0 && git push origin v1.0`) or manually via **Actions -> Release APK -> Run workflow**.
   - Reads `versionName` and `versionCode` directly from `app/build.gradle.kts`.
   - Publishes a GitHub Release named **`PDF Monk v<versionName>`** with `PDF-Monk-v<versionName>-debug.apk` and `PDF-Monk-v<versionName>-sha256.txt`.
   - When the following **Repository Secrets** are added in GitHub (**Settings -> Secrets and variables -> Actions**), the pipeline also signs and attaches **`PDF-Monk-v<versionName>-release.apk`**:
     - `RELEASE_KEYSTORE_BASE64`: Base64-encoded upload keystore (`base64 -w 0 my-upload-key.jks`, key alias `upload`)
     - `STORE_PASSWORD`: Keystore password
     - `KEY_PASSWORD`: Upload key password

### Public Repository Privacy Checklist

- `.gitignore` excludes `.env`, `.env.*` (except `.env.example`), `local.properties`, `.build-outputs/`, `debug.keystore`, `*.jks`, `*.keystore`, `*.p12`, `*.apk`, `*.aab`, `google-services.json`, `secrets.properties`, and `keystore.properties`.
- No personal emails, credentials, hardcoded tokens, or private backend URLs are stored in source control.
