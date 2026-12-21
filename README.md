<div align="center">

<img src="docs/images/pdf_monk_feature_banner.jpg" alt="PDF Monk Feature Banner" width="100%" />

<br /><br />

<img src="app/src/main/res/drawable/img_monk_icon_fg.jpg" alt="PDF Monk Emblem" width="96" />

# PDF Monk

**One quiet temple on your device for reading, annotating, converting, securing, and organizing PDFs — completely offline, with zero cloud uploads.**

<p>
  <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024--37)-FF6A1A?style=for-the-badge&logo=android&logoColor=white" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.4.21" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/MCP-JSON--RPC%202.0%20Local-1E9E63?style=for-the-badge" alt="Local MCP JSON-RPC 2.0" />
  <img src="https://img.shields.io/badge/Package-it.applabs.pdf.monk-281D18?style=for-the-badge" alt="Package ID" />
</p>

</div>

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

## Feature Status & Roadmap

A clear view of everything **live and tested** in PDF Monk today alongside what is **on the horizon**:

### Working Now

| Status | Module | Implemented Capabilities |
| :---: | :--- | :--- |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **19 Offline PDF Tools** | Merge, Split (ranges / interval / burst), Page Organizer, Images -> PDF (scan filters), Docs -> PDF (DOCX/ODT/EPUB/MD/HTML/CSV/JSON/TXT), Create PDF, PDF -> Images/ZIP, PDF -> DOCX/MD/HTML/TXT, ML Kit OCR, Compress, AES-128 Lock & Unlock, Flatten & Grayscale, Signature Pad, Watermark, Page Numbers, ZXing QR Stamp, Metadata Editor, Line Diff (`PdfMonkEngine`, `DocumentFormatConverter`) |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **Drive-Style Reader & Doodle Mode** | Pinch/double-tap zoom, right-edge fast-scroll thumb, floating page pill, live Find-in-PDF text search, night reading invert, and full Doodle overlay (`Pen`, `Highlighter`, `Eraser`, `Pan`, color swatches, width presets, undo/redo, bake into PDF copy/overwrite) |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **App Folders & Local Vault** | Room SQLite vault index (`pdf_monk_vault.db`), built-in & custom App Folders, `Quick Access` pinning, instant search across filename/folder/tag, rename, move/copy to folder, `FileProvider` share, `MediaStore.Downloads/PDFMonk` export |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **Pure-Kotlin Local MCP Connector** | Zero-dependency HTTP/1.1 + SSE `ServerSocket` JSON-RPC 2.0 (`2024-11-05`) server, Bearer token security, loopback & Wi-Fi LAN modes, 9 Vault MCP tools, request audit log, self-test & interactive MCP client console |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **Saffron Glass UI & Custom Art** | Light Sanctuary & high-contrast Dark Obsidian themes, edge-to-edge system bar styling, `FloatingIslandBottomBar`, slide-out drawer with preferences, custom `MonkUiIcons`, 10 Nano Banana Monk vectors & adaptive launcher icon |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **One-Click Support Packs** | Optional local installer for JetBrainsMono fonts, sample reference PDFs, Markdown templates & open-source notices (`SupportPackManager`) |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **Automated GitHub CI/CD** | Unit & Robolectric test suite (`testDebugUnitTest`), debug CI artifact builds, and automated versioned APK + Play Store `.aab` GitHub Releases (`release-apk.yml`) |

### In Plan

| Status | Planned Enhancement | Scope |
| :---: | :--- | :--- |
| <img src="docs/images/badge_planned.svg" alt="In Plan" width="88" /> | **Biometric & PIN Folder Lock** | Optional `BiometricPrompt` gate around sensitive App Folders inside Vault |
| <img src="docs/images/badge_planned.svg" alt="In Plan" width="88" /> | **In-PDF Text Selection & Notes** | Interactive selectable text layer and anchored sticky annotations inside `PdfReaderScreen` |
| <img src="docs/images/badge_planned.svg" alt="In Plan" width="88" /> | **Live Camera Document Scanner** | CameraX viewfinder with automatic edge detection & perspective crop before `IMAGES_TO_PDF` |
| <img src="docs/images/badge_planned.svg" alt="In Plan" width="88" /> | **Folder Batch Pipelines** | Queue compress, watermark, or AES-128 encryption across an entire App Folder at once |
| <img src="docs/images/badge_planned.svg" alt="In Plan" width="88" /> | **Tablet Two-Pane Reader** | Canonical List-Detail layout pairing Vault browser alongside live Reader on `Expanded` screens |
| <img src="docs/images/badge_planned.svg" alt="In Plan" width="88" /> | **Encrypted Archive Backup** | Single-file `.monkvault` export & restore for cross-device migration without cloud storage |

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

## Visual Showcase & Screenshots

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/images/screen_home_light.jpg" alt="Home Sanctuary Light Mode" width="100%" />
      <br /><strong>Home Sanctuary (Light)</strong><br />
      <sub>Bento overview, folder chips, search pill, and floating island bar</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/images/screen_reader_doodle.jpg" alt="Drive-Style PDF Reader and Doodle Overlay" width="100%" />
      <br /><strong>Drive Reader &amp; Doodle Mode</strong><br />
      <sub>Fast-scroll thumb, floating page pill, ink swatches &amp; highlighter</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/images/screen_vault_dark.jpg" alt="Dark Obsidian App Vault and MCP Bridge" width="100%" />
      <br /><strong>Dark Obsidian Vault &amp; MCP</strong><br />
      <sub>Warm obsidian cards, bright accents, and local MCP bridge</sub>
    </td>
  </tr>
</table>

<br />

<div align="center">
  <img src="docs/images/monk_theme_palette.svg" alt="Light Sanctuary vs Dark Obsidian Theme System" width="100%" />
  <br /><br />
  <img src="docs/images/monk_icons_showcase.svg" alt="MonkUiIcons Custom Vector Iconography" width="100%" />
</div>

### Nano Banana Monk Companions & Studio Artwork

Every PDF tool and empty state pairs with a dedicated monk character inside the app (`app/src/main/res/drawable/`):

<table>
  <tr>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_reader.png" width="76" alt="Reader Monk" /><br /><sub><b>Meditate Reader</b></sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_merge.png" width="76" alt="Merge Twins Monk" /><br /><sub><b>Merge Twins</b></sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_split.png" width="76" alt="Split Chop Monk" /><br /><sub><b>Split Chop</b></sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_organize.png" width="76" alt="Organize Architect Monk" /><br /><sub><b>Organize Architect</b></sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_convert.png" width="76" alt="Convert Juggler Monk" /><br /><sub><b>Convert Juggler</b></sub></td>
  </tr>
  <tr>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_compress.png" width="76" alt="Compress Squish Monk" /><br /><sub><b>Compress Squish</b></sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_lock.png" width="76" alt="Lock Guardian Monk" /><br /><sub><b>Lock Guardian</b></sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_sign.png" width="76" alt="Sign Scribe Monk" /><br /><sub><b>Sign Scribe</b></sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_ocr.png" width="76" alt="OCR Detective Monk" /><br /><sub><b>OCR Detective</b></sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_packs.png" width="76" alt="Packs Carrier Monk" /><br /><sub><b>Packs Carrier</b></sub></td>
  </tr>
</table>

<table>
  <tr>
    <td align="center" width="50%">
      <img src="app/src/main/res/drawable/img_hero_monk_banner.jpg" alt="Glass Frosted Sheets Banner" width="100%" />
      <br /><sub><b>Studio Hero Surface</b> (`img_hero_monk_banner.jpg`)</sub>
    </td>
    <td align="center" width="50%">
      <img src="app/src/main/res/drawable/img_empty_vault.jpg" alt="Calm Empty Vault Illustration" width="100%" />
      <br /><sub><b>Empty Vault Sanctuary</b> (`img_empty_vault.jpg`)</sub>
    </td>
  </tr>
</table>

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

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

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

## 2. UI & Design

PDF Monk follows a calm, uncluttered sanctuary aesthetic inspired by saffron robes, frosted rice paper, and obsidian slate:

- **Themes & Contrast (`PdfMonkTheme`, `Color.kt`, `Theme.kt`)**: Explicit `ThemeMode.SYSTEM`, `ThemeMode.LIGHT` (warm ivory `#FFFDFB`, saffron `#FF6A1A`, soft peach glass), and `ThemeMode.DARK` (obsidian `#16100D`, roasted umber cards `#281D18`, warm-white ink `#FFFBF8`, vibrant semantic accents via `MonkGlassPalette`, and dynamic edge-to-edge system bars in `MainActivity`).
- **Spatial Layout & Navigation (`AppNavigation.kt`, `GlassComponents.kt`)**:
  - `MonkBackgroundAura` renders soft ambient saffron/amber glows behind an edge-to-edge `Scaffold`.
  - `FloatingIslandBottomBar` provides capsule navigation across the four main tabs (`Home`, `Tools`, `Vault`, `Packs`).
  - `ModalNavigationDrawer` offers quick theme switching, default page size (`A4`, `LETTER`, `FIT`), compression slider, Vault metrics, and direct access to the **MCP Connector**.
- **Handcrafted Visual System**:
  - **Custom Iconography (`MonkUiIcons`)**: Monk-inspired vector strokes (`TempleHome`, `LotusTools`, `ScrollVault`, `BridgeLink`, `CalligraphyNib`, `LotusHeart`, `SaffronSun`, `TempleMoon`, etc.).
  - **Illustrated Companions (`MonkVectorArt`)**: Role-based vector monk illustrations paired with PNG companions plus custom adaptive launcher artwork (`ic_launcher_foreground.xml`).
  - **Google Drive-Style Reader (`PdfReaderScreen`, `PdfDriveDoodleOverlay`)**: Pinch-to-zoom, double-tap zoom, right-edge fast-scroll thumb, floating page counter pill, top Find-in-PDF bar, night reading color inversion, and a docked **Doodle Canvas** with pen/highlighter/eraser, palette swatches, stroke thickness presets, undo/redo, and save-as-copy or overwrite.
- **Reusable Building Blocks**: `GlassBentoCard` (with press bounce animation and `LocalContentColor` enforcement), `MonkSearchPill`, `MonkSquircleIconButton`, `MonkIconBadge`, `MonkTagBadge`, `MonkPrimaryButton`, `MonkGlassButton`, `SaveToAppFolderDialog`, and `CreateAppFolderDialog`.

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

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

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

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
  - Exposes 9 live Vault tools: `list_vault_pdfs`, `search_pdf_text`, `extract_pdf_text`, `inspect_pdf_metadata`, `merge_pdfs`, `split_pdf`, `compare_pdfs`, `watermark_pdf`, and `create_pdf_from_markdown`.
  - Protected by configurable random Bearer token (`generateToken()`) and default `127.0.0.1` loopback binding (`McpBindMode.LOOPBACK_ONLY` or optional `WIFI_LAN`).

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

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

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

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

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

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

No API keys or cloud credentials are needed to build or run PDF Monk. For release signing or CI builds, use `.env.example` as a reference (signing keys are listed in `secrets.ignoreList` so they are never packaged into `BuildConfig`):

```dotenv
# Local Release APK Signing (alias must be "upload")
KEYSTORE_PATH=./my-upload-key.jks
STORE_PASSWORD=your_keystore_password_here
KEY_PASSWORD=your_upload_key_password_here

# GitHub Actions Secret (base64 -w 0 my-upload-key.jks)
RELEASE_KEYSTORE_BASE64=base64_encoded_jks_file_contents_here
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
2. **Versioned APK Release (`release-apk.yml`)**: Runs automatically on pushes to `main` / `master`, when pushing a `v*` tag, or manually via **Actions -> Release APK -> Run workflow**.
   - Reads `versionName` and `versionCode` directly from `app/build.gradle.kts`.
   - Publishes a GitHub Release named **`PDF Monk v<versionName>`** with `PDF-Monk-v<versionName>-debug.apk` and `PDF-Monk-v<versionName>-sha256.txt`.
   - When the following **Repository Secrets** are added in GitHub (**Settings -> Secrets and variables -> Actions**), the pipeline also signs and attaches **`PDF-Monk-v<versionName>-release.apk`** and the Google Play Store bundle **`PDF-Monk-v<versionName>-release.aab`**:
     - `RELEASE_KEYSTORE_BASE64`: Base64-encoded upload keystore (`base64 -w 0 my-upload-key.jks`, key alias `upload`)
     - `STORE_PASSWORD`: Keystore password
     - `KEY_PASSWORD`: Upload key password

### Public Repository Privacy Checklist

- `.gitignore` excludes `.env`, `.env.*` (except `.env.example`), `local.properties`, `.build-outputs/`, `debug.keystore`, `*.jks`, `*.keystore`, `*.p12`, `*.apk`, `*.aab`, `google-services.json`, `secrets.properties`, and `keystore.properties`.
- No personal emails, credentials, hardcoded tokens, or private backend URLs are stored in source control.
