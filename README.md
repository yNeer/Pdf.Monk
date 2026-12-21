<div align="center">

<img src="docs/images/pdf_monk_feature_banner.jpg" alt="PDF Monk Feature Banner" width="100%" />

<br /><br />

<img src="app/src/main/res/drawable/img_monk_icon_fg.jpg" alt="PDF Monk Emblem" width="104" />

# PDF Monk

*One quiet temple on your device for reading, doodling, converting, securing, and organizing PDFs — completely offline, with zero cloud noise.*

<p>
  <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024--37)-FF6A1A?style=for-the-badge&logo=android&logoColor=white" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.4.21" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/MCP-JSON--RPC%202.0%20Local-1E9E63?style=for-the-badge" alt="Local MCP JSON-RPC 2.0" />
  <img src="https://img.shields.io/badge/100%25%20Offline-Zero%20Tracking-281D18?style=for-the-badge" alt="100% Offline" />
</p>

<br />

<img src="docs/images/monk_pillars_visual.svg" alt="PDF Monk Four Pillars" width="100%" />

</div>

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

## Illustrated Experiences — Crafted in Calm Saffron & Glass

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/images/banana_monk_tools_alchemy.jpg" alt="Nano Banana Monk 20 PDF Tools" width="100%" />
      <br /><strong>20 Offline PDF Tools + Word &amp; Canvas Studio</strong><br />
      <sub>Design letters &amp; applications with styled text and photos, merge scrolls, split ranges, scan OCR, compress streams, and seal with AES-128 — all on-device.</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/images/banana_monk_doodle_studio.jpg" alt="Nano Banana Monk Doodle Studio" width="100%" />
      <br /><strong>Drive-Style Reader &amp; Live Doodle Canvas</strong><br />
      <sub>Glide through pages, pinch-zoom, search text, and sketch vector ink or highlights directly onto PDFs.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <img src="docs/images/banana_monk_vault_guardian.jpg" alt="Nano Banana Monk Vault Guardian" width="100%" />
      <br /><strong>App Folders &amp; Quiet Vault</strong><br />
      <sub>Pin favorites to Quick Access, sort into custom App Folders, and find any document in one breath.</sub>
    </td>
    <td width="50%" align="center">
      <img src="docs/images/banana_monk_mcp_bridge.jpg" alt="Nano Banana Monk MCP Bridge" width="100%" />
      <br /><strong>Pure-Kotlin Local MCP Bridge</strong><br />
      <sub>Connect local AI or LAN clients to 9 live Vault tools over ServerSocket with zero external dependencies.</sub>
    </td>
  </tr>
</table>

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

## Inside the App — Screen Gallery

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/images/screen_home_light.jpg" alt="Home Sanctuary Light Mode" width="100%" />
      <br /><strong>Home Sanctuary (Light)</strong><br />
      <sub>Bento overview, quick search pill, App Folders &amp; floating island bar</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/images/screen_tools_hub.jpg" alt="20 PDF Tools Bento Hub" width="100%" />
      <br /><strong>20 PDF Tools Hub</strong><br />
      <sub>Category pills &amp; responsive Bento cards paired with Monk companions</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/images/screen_reader_doodle.jpg" alt="Google Drive-Style PDF Reader and Doodle Overlay" width="100%" />
      <br /><strong>Drive Reader &amp; Doodle Mode</strong><br />
      <sub>Fast-scroll thumb, floating page pill, ink swatches &amp; highlighter</sub>
    </td>
  </tr>
</table>

<br />

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/images/screen_vault_dark.jpg" alt="Dark Obsidian App Vault" width="76%" />
      <br /><strong>Dark Obsidian App Folders &amp; Vault</strong><br />
      <sub>High-contrast warm obsidian surfaces, Quick Access favorites &amp; instant search</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/images/screen_mcp_bridge.jpg" alt="Pure-Kotlin Local MCP Connector" width="76%" />
      <br /><strong>Pure-Kotlin Local MCP Bridge</strong><br />
      <sub>Zero-dependency HTTP/SSE server exposing 9 Vault tools locally</sub>
    </td>
  </tr>
</table>

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

## What Is Working & What Is In Plan

### Working Today

| Status | Experience | Highlights |
| :---: | :--- | :--- |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **Word &amp; Canvas Studio** | Interactive page designer (`DocumentStudioScreen`) to craft applications, formal letters, notices, and profile sheets with draggable text boxes, Sans/Serif/Mono fonts, Bold/Italic, alignment, color swatches, card fills, Gallery photos, drawn signatures, A4/Letter letterhead frames, and 1-tap PDF or Word (`.docx`) export |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **20 On-Device PDF Tools** | Word &amp; Canvas Studio, Merge, Split, Page Organizer, Scan-filtered Images -> PDF, 8 Docs -> PDF (DOCX/ODT/EPUB/MD/HTML/CSV/JSON/TXT), Markdown Authoring, PDF -> PNG/ZIP, PDF -> DOCX/MD/HTML/TXT, ML Kit OCR, Compress, AES-128 Lock & Unlock, Flatten, Signature Pad, Watermark, Page Numbers, QR Stamp, Metadata Editor, Line Diff |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **Drive-Style Reader & Doodle** | Pinch/double-tap zoom, right-edge scrubber, floating page counter pill, Find-in-PDF text search, night invert toggle, and vector Doodle overlay (`Pen`, `Highlighter`, `Eraser`, `Pan`, colors, width dots, undo/redo, save copy or overwrite) |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **Clean App Folders & Vault** | Starts completely empty with zero bundled sample clutter — local Room SQLite catalog, custom & built-in folders (`Quick Access`, `Work`, `Study`, `Receipts`, `Personal`), instant search, favorites, `FileProvider` share, `Downloads/PDFMonk` export |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **Zero-Dep MCP Connector** | Embedded `java.net.ServerSocket` HTTP/SSE JSON-RPC 2.0 server, Bearer token protection, loopback & Wi-Fi LAN modes, 9 live PDF tools, live request log, self-test & built-in client console |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **Light & Dark Glass UI** | Seamless Light Sanctuary & high-contrast Dark Obsidian themes, edge-to-edge bars, `FloatingIslandBottomBar`, slide-out drawer preferences, custom `MonkUiIcons` & 10 Nano Banana Monk artworks |
| <img src="docs/images/badge_working.svg" alt="Working" width="88" /> | **Support Packs & CI Builds** | Optional one-click installer for JetBrainsMono fonts, Markdown letter templates & license manual, plus automated GitHub Actions builds & versioned releases |

### In Plan

| Status | Upcoming Milestone | Direction |
| :---: | :--- | :--- |
| <img src="docs/images/badge_planned.svg" alt="In Plan" width="88" /> | **Biometric Folder Sanctuary** | Optional `BiometricPrompt` & PIN protection for private App Folders |
| <img src="docs/images/badge_planned.svg" alt="In Plan" width="88" /> | **Selectable Text & Sticky Notes** | Interactive text selection highlights and anchored margin notes in `PdfReaderScreen` |
| <img src="docs/images/badge_planned.svg" alt="In Plan" width="88" /> | **Live Camera Page Scanner** | CameraX viewfinder with automatic document edge crop before `IMAGES_TO_PDF` |
| <img src="docs/images/badge_planned.svg" alt="In Plan" width="88" /> | **Folder Batch Workflows** | One-tap compress, watermark, or encrypt across an entire App Folder |
| <img src="docs/images/badge_planned.svg" alt="In Plan" width="88" /> | **Tablet Two-Pane Reader** | Canonical List-Detail split view on tablets & foldables |
| <img src="docs/images/badge_planned.svg" alt="In Plan" width="88" /> | **Encrypted `.monkvault` Archive** | Offline single-file export & restore across devices without cloud servers |

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

## Crafted Visual Language & Companions

<div align="center">
  <img src="docs/images/monk_theme_palette.svg" alt="Light Sanctuary vs Dark Obsidian Theme System" width="100%" />
  <br /><br />
  <img src="docs/images/monk_icons_showcase.svg" alt="MonkUiIcons Custom Vector Iconography" width="100%" />
  <br /><br />
  <img src="docs/images/monk_tool_categories.svg" alt="19 Offline PDF Tools Overview" width="100%" />
</div>

### Meet the 10 Nano Banana Monk Companions

Each tool inside PDF Monk pairs with its own illustrated helper (`app/src/main/res/drawable/`):

<table>
  <tr>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_reader.png" width="84" alt="Reader Monk" /><br /><strong>Meditate Reader</strong><br /><sub>Google Drive-style viewing</sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_merge.png" width="84" alt="Merge Twins Monk" /><br /><strong>Merge Twins</strong><br /><sub>Unite multi-file scrolls</sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_split.png" width="84" alt="Split Chop Monk" /><br /><strong>Split Chop</strong><br /><sub>Ranges, intervals, burst</sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_organize.png" width="84" alt="Organize Architect Monk" /><br /><strong>Organize Architect</strong><br /><sub>Reorder, rotate &amp; clean</sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_convert.png" width="84" alt="Convert Juggler Monk" /><br /><strong>Convert Juggler</strong><br /><sub>8 doc formats &amp; images</sub></td>
  </tr>
  <tr>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_compress.png" width="84" alt="Compress Squish Monk" /><br /><strong>Compress Squish</strong><br /><sub>Shrink streams &amp; DPI</sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_lock.png" width="84" alt="Lock Guardian Monk" /><br /><strong>Lock Guardian</strong><br /><sub>AES-128 cipher &amp; unlock</sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_sign.png" width="84" alt="Sign Scribe Monk" /><br /><strong>Sign Scribe</strong><br /><sub>Ink signatures &amp; stamps</sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_ocr.png" width="84" alt="OCR Detective Monk" /><br /><strong>OCR Detective</strong><br /><sub>ML Kit text &amp; diff</sub></td>
    <td align="center" width="20%"><img src="app/src/main/res/drawable/monk_vec_packs.png" width="84" alt="Packs Carrier Monk" /><br /><strong>Packs Carrier</strong><br /><sub>Fonts, QR &amp; templates</sub></td>
  </tr>
</table>

<table>
  <tr>
    <td align="center" width="50%">
      <img src="app/src/main/res/drawable/img_hero_monk_banner.jpg" alt="Glass Frosted Sheets Banner" width="100%" />
      <br /><sub><strong>Translucent Frosted Glass Backdrop</strong> — Warm saffron gradients &amp; layered rice-paper sheets</sub>
    </td>
    <td align="center" width="50%">
      <img src="app/src/main/res/drawable/img_empty_vault.jpg" alt="Calm Empty Vault Illustration" width="100%" />
      <br /><sub><strong>Quiet Vault Sanctuary</strong> — Calm empty-folder illustration when starting fresh</sub>
    </td>
  </tr>
</table>

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

## Local MCP Connector & Quiet Flow

<div align="center">
  <img src="docs/images/monk_mcp_architecture.svg" alt="Pure-Kotlin MCP Bridge Architecture" width="100%" />
</div>

<br />

```mermaid
flowchart LR
    U([Open PDF Monk]) --> H[Home Sanctuary]
    U -->|ACTION_VIEW PDF| R[Drive-Style Reader]
    H -->|Browse 20 Tools| T[Tools Hub] --> TS[Tool & Word/Canvas Studio]
    H -->|App Folders| V[Vault] --> R
    R -->|Pen & Highlighter| D[Doodle Overlay] -->|Save Copy / Overwrite| V
    TS -->|PdfBox / ML Kit / ZXing| OUT[Result Card] --> V
    OUT -->|Export| DL[Downloads / Share]
```

<p align="center"><img src="docs/images/monk_lotus_divider.svg" alt="Section divider" width="100%" /></p>

## Tech Stack & Architecture Notes

| Layer | Technology | Purpose |
| :--- | :--- | :--- |
| **UI & Motion** | Jetpack Compose + Material 3 + `MonkGlassPalette` | Responsive Bento cards, spring physics, custom `MonkUiIcons`, Light & Dark themes |
| **Word & Canvas** | `DocumentStudioScreen` + `DocumentStudioEngine` | Interactive Canva/Word page studio with draggable text/photos/signatures & PDF/DOCX export |
| **PDF & Conversion** | `PdfBox-Android 2.0.27.0` + Android `PdfRenderer` + `DocumentFormatConverter` | Pure on-device PDF manipulation & DOCX/ODT/EPUB/MD/HTML/CSV/JSON conversion |
| **Vision & Barcodes** | ML Kit Text Recognition + ZXing Core | Offline OCR into searchable PDFs & deterministic QR stamps |
| **Local Persistence** | Room (`pdf_monk_vault.db`) + DataStore (`pdf_monk_prefs`) | Local document/folder index & appearance/compression preferences |
| **Local MCP Bridge** | `MonkMcpLocalServer` (`ServerSocket`) + `MonkMcpJsonRpc` + `MonkMcpClient` | Zero-dependency JSON-RPC 2.0 (`2024-11-05`) bridge over `127.0.0.1` or Wi-Fi LAN |

<details>
<summary><strong>Explore Screen Routes, Room Schema, DataStore Keys & Local Sync Flow</strong></summary>

### Type-Safe Navigation Routes (`AppNavigation.kt`)

| Route Key | Screen | Purpose |
| :--- | :--- | :--- |
| `RouteHome` | `HomeScreen` | Hero sanctuary, folder strip, Quick Access docs, search & featured tools |
| `RouteTools` | `ToolsHubScreen` | Searchable Bento catalog of all 20 PDF tools |
| `RouteVault` | `VaultScreen` | Clean empty-start Vault with folder chips, tag filters, Favorites, rename/move/copy & Downloads export |
| `RoutePacks` | `SupportPacksScreen` | Optional one-click installer for JetBrainsMono fonts, templates & license manual |
| `RouteMcpConnector` | `McpConnectorScreen` | Local MCP server controls, Bearer token guard, logs & test client |
| `RouteReader(docId)` | `PdfReaderScreen` | Full-screen Drive-style reader, text search, night invert & Doodle canvas |
| `RouteToolStudio(toolName, docId)` | `ToolStudioScreen` / `DocumentStudioScreen` | Interactive Word+Canva layout studio or tailored `PdfToolType` workspace |

### Local Storage Layout

- **Room Table `vault_documents`** (`MonkDatabase` v2): `id`, `fileName`, `filePath`, `pageCount`, `sizeBytes`, `actionTag`, `folderName`, `isEncrypted`, `isFavorite`, `createdAt`.
- **DataStore `pdf_monk_prefs`**: `theme_mode`, `page_preset`, `compression_quality`, `keep_original`, `reader_invert`, `custom_folders`.
- **Device Directories**: `files/vault/`, `files/support_packs/`, `cache/exports/` (scoped via `FileProvider`), and `Downloads/PDFMonk/` (`MediaStore.Downloads`).

```mermaid
flowchart TD
    UI[Compose Screens] <-->|StateFlow| VM[MainViewModel]
    VM <--> REPO[PdfVaultRepository]
    REPO <--> ROOM[(Room: pdf_monk_vault.db)]
    REPO <--> FS[(files/vault/)]
    VM <--> PREF[(DataStore: pdf_monk_prefs)]
    VM --> ENG[PdfMonkEngine / DocumentFormatConverter] --> FS
    MCP[Local / LAN Client] -->|HTTP + Bearer Token| SRV[MonkMcpLocalServer] --> RPC[MonkMcpJsonRpc] --> REPO
```

</details>

### Quick Local Build

```bash
chmod +x gradlew
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

<br />

<div align="center">

<img src="docs/images/sanctuary_footer_banner.jpg" alt="PDF Monk Tranquil Sanctuary" width="100%" />

<br /><br />

*Quiet mind. Crisp documents. Everything stays yours.*

</div>
