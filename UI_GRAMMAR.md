# PDF Monk — Human Interface & UI Grammar

> **One quiet temple for documents.**  
> *Clarity through restraint. One task, one control. Document first, chrome invisible.*

This document is the authoritative UI grammar for **PDF Monk** (`it.applabs.pdf.monk`), written as a disciplined, platform-level design specification combining **Apple's clarity and restraint** with **Adobe Scan's effortless document-editing rhythm**, dressed exclusively in the **Calm Saffron & Liquid Glass** brand palette.

---

## 1. Core Philosophy

1. **The Document Is the Hero.**  
   UI exists solely to frame, adjust, or export the page. During scanning, cropping, reviewing, and reading, buttons recede and the sheet commands the viewport.
2. **One Task, One UI.**  
   A file may arrive through different flows (live camera, gallery import, Vault, external share sheet), **but every single editing task resolves to exactly one canonical interface**. Never ship two different sliders, two different crop handles, or two separate settings lists for the same action.
3. **Zero Unnecessary Chrome.**  
   Separate content with **surface contrast and whitespace** before reaching for borders. Reserve shadows for floating navigation chrome and resting document paper—never for text, icons, or nested rows.
4. **Thumb-First Reachability.**  
   Primary navigation lives in a compact **4-tab frosted glass pill** paired with a **detached circular Scan FAB** on the trailing side (mirrors automatically in RTL). Keep `≥ 104.dp` bottom scroll padding so content is never occluded.
5. **One Accent Speaks Action.**  
   **Monk Saffron (`#FF5E14`)** is the single universal "tap me / active state" signal. Ninety percent of every screen remains neutral warm alabaster or velvety espresso obsidian.
6. **Instant, Reassuring Offline Feedback.**  
   Save the PDF first, open it immediately, and run heavy work (like OCR) quietly in the background with a calm circular indicator beside the thumbnail.

---

## 2. Color System (Official Calm Saffron Tokens)

Grounded directly in `app/src/main/java/com/example/ui/theme/Color.kt`. Never introduce ad-hoc hex values or a second brand color.

### 2.1 Brand & Interactive Accent
| Token | Hex | Role |
| :--- | :--- | :--- |
| `MonkOrangePrimary` | `#FF5E14` | Primary pill CTAs, active nav tab, selected switches, crop corner dot |
| `MonkOrangeVibrant` | `#FF7A33` | Dark-mode active states, viewfinder locked edge, shutter progress arc |
| `MonkOrangeDeep` | `#D84300` | Gradient tail, pressed emphasis |
| `MonkAmberAccent` | `#FFA94D` | Warm secondary glow, subtle ambient wash |
| `MonkCoralSoft` | `#FFD8C4` | Light-mode `primaryContainer` |
| `MonkCreamHighlight` | `#FFF1E8` | Soft highlight wash |

### 2.2 Light Sanctuary Surfaces (Editorial Warm Paper)
| Token | Hex | Role |
| :--- | :--- | :--- |
| `LightBackground` | `#FCFAF8` | Canvas base behind all screens |
| `LightSurface` | `#FFFFFF` | Primary cards, paper previews |
| `LightSurfaceContainer` | `#FAF4EF` | Subtle grouped container tint |
| `LightSurfaceVariant` | `#F6EFE9` | Unselected chips, pill tracks |
| `LightOutline` | `#E7DCD2` | Hairline separators (`0.6.dp`–`0.8.dp`) |
| `LightTextPrimary` | `#18120E` | Primary espresso ink |
| `LightTextSecondary` | `#6B584C` | Supporting metadata & captions |

### 2.3 Dark Obsidian Surfaces (Velvety Espresso)
| Token | Hex | Role |
| :--- | :--- | :--- |
| `DarkBackground` | `#0E0A08` | Canvas base |
| `DarkSurface` | `#19130F` | Primary cards |
| `DarkSurfaceContainer` | `#1F1713` | Grouped sheets & studio decks |
| `DarkSurfaceVariant` | `#281F19` | Chips & inactive tracks |
| `DarkSurfaceContainerHigh` | `#2B211B` | Modal sheets & elevated bars |
| `DarkSurfaceContainerHighest` | `#362A22` | Highest dialog layer |
| `DarkOutline` | `#5E4A3E` | Subtle hairline |
| `DarkTextPrimary` | `#FFFCF9` | Primary ivory ink |
| `DarkTextSecondary` | `#D9C5B9` | Secondary warm muted text |

### 2.4 True Void (Studio Camera Only)
- **Studio Black (`#000000`)** is reserved exclusively for the **live Camera Scanner header and shutter deck** so the viewfinder recedes completely and the paper sheet pops.

### 2.5 Semantic Status (Sparsely Used)
Use strictly for meaning, never as decoration:
- **Success:** `#1C9A60` (light) / `#5AE6A2` (dark) — saved confirmations, verified signatures, installed language packs.
- **Warning:** `#E08600` / `#FFC157` — blur hint, missing permission, caution states.
- **Error:** `#D63628` / `#FF867C` — failed op, destructive confirm.
- **Info:** `#2676D8` / `#7CB8FF` — informational metadata only.

---

## 3. Typography

Grounded in `app/src/main/java/com/example/ui/theme/Type.kt`. Tight negative tracking at display sizes creates crisp, confident editorial pacing.

| Style | Family | Weight | Size / Line Height | Tracking | Use |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `displaySmall` | Space Grotesk | SemiBold | `34sp / 38sp` | `-0.37sp` | Hero titles |
| `headlineMedium` | Space Grotesk | SemiBold | `26sp / 30sp` | `-0.28sp` | Primary screen headers |
| `headlineSmall` | Space Grotesk | SemiBold | `21sp / 25sp` | `-0.22sp` | Studio & sub-page titles |
| `titleLarge` | Space Grotesk | SemiBold | `18sp / 23sp` | `-0.22sp` | Sheet headers, wordmark |
| `titleMedium` | Plus Jakarta Sans | SemiBold | `16sp / 21sp` | `-0.22sp` | Card titles, PDF filenames |
| `titleSmall` | Plus Jakarta Sans | SemiBold | `14sp / 18sp` | `-0.18sp` | Section labels, list rows |
| `bodyLarge` | Plus Jakarta Sans | Normal | `16sp / 23sp` | `-0.25sp` | Primary reading copy |
| `bodyMedium` | Plus Jakarta Sans | Normal | `14sp / 20sp` | `-0.16sp` | Supporting copy |
| `bodySmall` | Plus Jakarta Sans | Normal | `12sp / 16sp` | `0sp` | Metadata (`12p · 2.4 MB`) |
| `labelLarge` | Plus Jakarta Sans | SemiBold | `14sp / 18sp` | `-0.14sp` | Buttons, active mode tabs |
| `labelMedium` | JetBrains Mono | Medium | `11sp / 14sp` | `+0.2sp` | Status pills, `OCR…`, counters |
| `labelSmall` | JetBrains Mono | Normal | `10sp / 13sp` | `0sp` | Micro metadata |

**Rules:**
- Prefer **SemiBold (`600`)** over Heavy/Black (`800`/`900`) for display headlines.
- Use sentence case for descriptions and subtitles; Title Case for tool titles and buttons.
- Format metadata compactly with middle dots (`·`) — e.g., `2p · 410 KB · A4`.

---

## 4. Spacing, Shape & Elevation

### 4.1 Spacing Rhythm (Base `4dp` / `8dp`)
- **Screen horizontal margin:** `20.dp` (lists & studios) · `14.dp`–`18.dp` (camera decks)
- **Vertical section rhythm:** `18.dp`–`22.dp` between distinct groups
- **Card internal padding:** `16.dp` (standard) · `12.dp` (compact preview bars)
- **Row vertical spacing:** `12.dp`–`14.dp`
- **Minimum touch target:** `48.dp × 48.dp` on every interactive control

### 4.2 Shape Grammar
| Radius | Use |
| :--- | :--- |
| `0.dp` | Full-bleed viewfinder preview & studio bars |
| `6.dp`–`8.dp` | Miniature page thumbnails, paper silhouettes |
| `12.dp`–`14.dp` | Mode chips, preset cards, inner controls |
| `18.dp`–`22.dp` | Primary cards (`GlassBentoCard`), grouped action cards |
| `32.dp` | Floating bottom navigation island |
| `9999.dp` (Pill) | Primary CTAs, search input, status pills, shutter ring |

### 4.3 Elevation Philosophy
1. **Flat tonal shift** is the default divider (`LightBackground` → `LightSurface`).
2. **Soft hairline (`0.6.dp`–`0.8.dp`)** separates rows inside a grouped card—never draw heavy boxes inside boxes.
3. **Resting document shadow** gives scanned PDF pages physical weight on the studio canvas.
4. **Saffron-tinted subtle glow (`0.08`–`0.16` alpha)** appears only on elevated interactive cards or the floating navigation island.

---

## 5. Adobe Scan–Inspired Document Editing Grammar

Every document-editing flow follows a single, predictable **3-layer studio chassis**:

```text
┌──────────────────────────────────────────────────────────┐
│  [Back/Close]     Centered Title / Filename    [Action]  │  ← Quiet Top Bar
├──────────────────────────────────────────────────────────┤
│                                                          │
│               Full-Scale Page Preview                    │  ← Hero Canvas
│            (direct touch gestures only)                  │
│                                                          │
├──────────────────────────────────────────────────────────┤
│           Contextual Mode Strip / Hint Pill              │  ← Live Feedback
├──────────────────────────────────────────────────────────┤
│   [ Tool 1 ]  [ Tool 2 ]  [ Primary CTA ]  [ Tool 4 ]    │  ← Single Action Deck
└──────────────────────────────────────────────────────────┘
```

### 5.1 Viewfinder Grammar (`CameraScannerScreen`)
- **Top Bar (`#000000`):** `Close` · Compact status pills (`AUTO`/`MANUAL` + `OCR ON`/`OCR OFF`) · `Edit` shortcut (active when ≥ 1 page captured).
- **Live Paper Lock:** Real-time Otsu luminance detection renders a **translucent saffron highlight fill (`20%`)** + crisp white corner brackets directly over the detected sheet.
- **Auto-Capture Hold:** Steady lock for `~1.05s` fills the **shutter ring's saffron arc from `0° → 360°`** and snaps automatically.
- **Mode Carousel:** `Whiteboard` · `Book` · `Document` · `ID Card` · `Business Card` · `Receipt` — active label in `MonkOrangeVibrant` with a `20.dp × 2.5.dp` pill underline.
- **5-Control Shutter Row (Centered Shutter):** `Gallery` · `Auto-Enhance` · **Hollow Thin-Ring Shutter (`76.dp`)** · `Flash` · `Page Stack Thumbnail (with count badge)`.
- **Smart Card & Book Behavior:**
  - **ID Card / Business Card:** Step `1/2` (Front) offers **both** `Keep Front · Next Back` (auto-combines both onto 1 A4 page on step `2/2`) **and** `Save Single Page PDF (Skip Back Side)`.
  - **Book:** Dashed center spine line; confirming flattens the 4-corner quad and splits the spread cleanly into 2 pages.

### 5.2 Crop Grammar (Unified Everywhere)
- **Zero slider bars for cropping.** Every crop surface uses **direct touch manipulation**.
- **Corner Handle Anatomy (Universal):** Circular handle — `17px` / `9.5.dp` white outer ring with `10.5px` / `6.dp` `MonkOrangePrimary` inner dot. Turns `MonkOrangeVibrant` and scales slightly while dragging.
- **Exterior Mask:** `Black @ 45%` EvenOdd cutout outside the active crop region.
- **Camera Scanner Crop:** Independent 4-corner perspective quad (`NormalizedCropQuad`) with `Matrix.setPolyToPoly` homography flattening on save.
- **PDF Crop Tool:** Same circular white/saffron handle style with `Auto / Manual / Reset` controls and `0°–360°` rotation dial.

### 5.3 Review & Edit Studio Grammar
- **Post-Scan AND Post-Save:** Opening `Edit Scan & Filters` on any saved PDF in the reader loads its pages right back into the exact same **Review & Edit studio** (Crop, Rotate 90°, Live Filter Filmstrip, Add Page, Delete, Re-save PDF).
- **Save-First, OCR-After:** Saving a scan writes and opens the PDF **immediately**. Tesseract OCR runs asynchronously in the background, showing a crisp **`12.dp` circular saffron spinner badge** on the top-end corner of the PDF thumbnail (plus `OCR…` tag) until complete.

---

## 6. The "One Task, One UI" Canonical Matrix

If a user wants to perform a task, there is **exactly one canonical interface** for it—regardless of how they arrived at the file:

| Task | Single Canonical UI | Notes |
| :--- | :--- | :--- |
| **Capture / Scan Pages** | `CameraScannerScreen` (Viewfinder) | Matte-black bars, 5-control shutter row, live Otsu overlay |
| **Adjust Crop Corners** | Circular White/Saffron Touch Handles | Zero sliders; `Auto / Manual / No Crop` pills only |
| **Edit Scanned Pages / Filters** | `CameraScannerScreen` (Review Studio) | Live filter filmstrip used both after scan and after save |
| **Resize & N-Up Sheets** | `RESIZE_NUP` Visual Studio | Proportional sheet preview + horizontal paper silhouette strip |
| **Compress PDF** | `COMPRESS` Savings Meter | Single Before → After card + `−XX%` pill + quality slider |
| **Watermark Stamp** | `WATERMARK` Live A4 Preview | Circular `38.dp` color swatches with active halo ring + live tilt preview |
| **Brand Footer Opt-Out** | Single `Switch` in **Settings** | Never duplicate with a stacked segmented bar |
| **OCR Language Downloads** | **Settings → OCR Languages** | One home only; never repeated in `Offline Assets` |
| **Non-OCR Bundles (Fonts/Templates)** | **Profile → Offline Assets** | Strictly non-OCR assets |
| **Profile Quick Navigation** | Top `MonkGroupedActionCard` | Never repeat those same 4 links in a card below |
| **Tools Grid / List Toggle** | Compact header `IconButton` | Never burn a full-width segmented bar row above the fold |
| **Reusable Text Presets** | `Profile → Presets` | Grouped by `Personal + Name` / `Organization + Name` |

---

## 7. Do's and Don'ts

### Do
- Keep the **document preview** large, centered, and unobstructed.
- Use **one single `MonkOrangePrimary` accent** for primary CTAs and active states.
- Give generous breathing room (`20.dp` screen margin, `16.dp` card padding, `18.dp`–`22.dp` section gap).
- Provide instant save/open feedback, running heavy OCR work quietly in the background.
- Reuse the exact same circular handle, swatch, pill, and card primitives across every studio.

### Don't
- Don't offer two different controls for the same boolean or setting on one screen.
- Don't duplicate navigation destinations in both a quick-action grid and a list right underneath.
- Don't bring back slider bars for cropping—touch handles are faster and clearer.
- Don't list OCR language packs in multiple screens.
- Don't mix competing bright badge colors (blue, green, amber, orange) inside the same quiet card when neutral warm gray + one orange accent communicates more clearly.
- Don't place heavy borders on every nested box—let tonal background contrast and whitespace group items.

---

## 8. Motion & Haptics

- **Interactive Press Feedback:** Subtle spring scale (`1.0f → 0.975f` on cards, `0.90f` on shutter button) using `Spring.DampingRatioMediumBouncy`.
- **Live Edge Lock Interpolation:** Smooth `spring(stiffness = Spring.StiffnessMediumLow)` glides the viewfinder highlight box onto detected paper without jitter.
- **Auto-Capture Ring Sweep:** Linear `0° → 360°` arc sweep around the shutter over `~1.05s`.
- **Haptics:** Trigger `HapticFeedbackType.LongPress` on shutter snap and `HapticFeedbackType.TextHandleMove` when dragging selection cursors across words.

---

## 9. Responsive Behavior

- **Compact Phone (`< 600.dp`):** 2-column tool grid, single-column studios, full-bleed camera viewfinder.
- **Large Phone / Foldable (`600.dp`–`679.dp`):** Studios lock gracefully to `maxWidth = 860.dp` centered with generous side air.
- **Tablet (`≥ 680.dp`):** 3-column (4-column at `≥ 980.dp`) Tools Studio grid; Vault supports split-pane preview; bottom navigation island stays compact and centered.

---

## 10. Bottom Navigation Blueprint — Detached Side Scan FAB

Primary screens (`Home`, `Tools`, `Vault`, `Profile`) use a **4-tab frosted glass pill** paired with a **detached circular Scan FAB** on the trailing edge (automatically mirrors in RTL layouts via `Row`).

```text
┌─────────────────────────────────────────────┐     ┌───────────┐
│  [ Home ]  [ Tools ]  [ Vault ]  [ Profile ]│     │  (Scan)   │
└─────────────────────────────────────────────┘     └───────────┘
 ◄──────── 4-tab pill (60dp height) ─────────►  10dp  56dp circle
```

- **Pill Container:** `height = 60.dp`, `RoundedCornerShape(30.dp)`, `glass.navIslandSurface`, `0.7.dp` hairline border, `14.dp` soft elevation shadow.
- **Tab Expansion:** Selected tab smoothly expands via `animateFloatAsState` weight (`1.38f` selected vs `0.87f` unselected) with icon + label; unselected tabs show crisp `20.dp` icons so labels never truncate on narrow phones.
- **Gap:** `Arrangement.spacedBy(10.dp)` cleanly separates navigation destinations from the primary capture action.
- **Detached Scan FAB:** `56.dp` `CircleShape`, saffron gradient (`MonkOrangeVibrant → MonkOrangePrimary`), subtle white inner rim (`1.5.dp`), `14.dp` saffron-tinted shadow, `24.dp` white icon.
- **Scroll Clearance:** Every root scrollable screen keeps **`≥ 104.dp` bottom padding** so the last row clears the floating bar comfortably.

---

## 11. Multi-Theme Linking Matrix

Semantic tokens allow PDF Monk's **Calm Saffron** default to map cleanly onto native platform visual languages if a user selects a theme skin in Settings:

| Semantic Token | Calm Saffron *(Default)* | Samsung One UI | Apple iOS (HIG) | Android (Material 3E) |
| :--- | :--- | :--- | :--- | :--- |
| **Primary Accent** | `#FF5E14` / `#FF7A33` | One UI Blue `#0381FE` | System Blue `#007AFF` | Dynamic Primary / Tonal |
| **Card Corner Radius** | `18.dp`–`22.dp` | `26.dp` | `12.dp`–`16.dp` | `16.dp`–`28.dp` |
| **Canvas (Light / Dark)** | `#FCFAF8` / `#0E0A08` | `#F6F6F6` / `#000000` | `#F2F2F7` / `#000000` | `surfaceContainerLowest` |
| **Surface (Light / Dark)** | `#FFFFFF` / `#19130F` | `#FFFFFF` / `#171717` | `#FFFFFF` / `#1C1C1E` | `surfaceContainerLow` |
| **Hairline Divider** | `#E7DCD2` / `#5E4A3E` | `#E6E6E6` / `#2E2E2E` | `#C6C6C8` / `#38383A` | `outlineVariant` |
| **Top Header Style** | Quiet Editorial Title | Collapsible Viewing Area | Large Title → Inline Blur | Top App Bar (Medium) |
| **Live OCR Status** | `12.dp` Saffron Spinner | One UI Circular Progress | Compact Activity Spinner | M3 Circular Progress |
| **Icon Family** | Rounded / Monk Vectors | One UI Rounded Line | SF Symbols–style Outline | Material Symbols Rounded |

---

## 12. Element-Type Catalog Highlights

Key canonical widget specs enforced across all studios and settings screens:

| Element | Canonical Spec |
| :--- | :--- |
| **Primary Pill CTA** | `height = 50.dp`–`52.dp`, `CircleShape`, `MonkOrangePrimary` fill, `labelLarge` SemiBold |
| **Toggle Switch** | Track `46.dp × 27.dp`, thumb `21.dp`, saffron active fill — one switch per setting |
| **Quality / Value Slider** | `6.dp` rounded track, `20.dp` circular white/saffron thumb — *never used for cropping* |
| **OCR Language Row (3-State)** | Leading language label + size → Trailing: `Download` icon → `CircularProgressIndicator` → green `Installed` check |
| **Crop Corner Handle** | `9.5.dp` white outer ring + `6.dp` `MonkOrangePrimary` inner dot; scales on drag |
| **Live Color Swatch** | `38.dp` `CircleShape` dot with active outer halo ring |
| **Grouped Action Card** | `RoundedCornerShape(20.dp)`, `0.6.dp` internal hairlines, zero nested card borders |
| **Bottom Navigation** | `60.dp` 4-tab pill + `10.dp` gap + `56.dp` detached circular Scan FAB |

---

## 13. Official Platform Guideline References

- **Samsung One UI Design Guidelines:** https://developer.samsung.com/one-ui
- **Apple Human Interface Guidelines (HIG):** https://developer.apple.com/design/human-interface-guidelines
- **Android Material 3 Expressive (M3E):** https://m3.material.io

---

*This UI Grammar is a living contract: any new screen, tool, or flow must conform to **"One Task, One UI"** and reuse the canonical primitives above before merging.*
