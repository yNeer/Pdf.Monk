# PDF Monk — Official Brand Kit & Design System

> **Tagline:** *One quiet temple on your device for reading, doodling, converting, securing, and organizing PDFs — 100% Free Forever, Open Source, 100% Offline.*
>
> **Creator / Publisher:** PDF Monk · `itAppLabs`  
> **Repository:** <https://github.com/yNeer/Pdf.Monk>  
> **Design Language:** *Calm Saffron & Liquid Glass* (Material 3 · Light Sanctuary & Dark Obsidian)

---

## 1. Brand Essence & Positioning

### Mission
Give everyone a fast, private, studio-grade PDF toolkit that never uploads a file, never shows an ad, and never locks features behind a subscription.

### Brand Pillars
| Pillar | Promise | Proof Point |
| :--- | :--- | :--- |
| **Calm** | Warm, uncluttered surfaces with zero visual noise | *Calm Saffron* alabaster & obsidian glass UI |
| **Private** | Documents never leave the device | 100% offline processing, zero tracking, zero telemetry |
| **Fast & Native** | Instant execution on real hardware | Single-engine Rust core (`pdf_monk_core`) + per-ABI APKs (~17–20 MB) |
| **Free & Open** | Transparent, community-auditable software | Open source, zero ads, zero paywalls, zero watermarks |
| **Complete** | Replace 10 separate utility apps | 28 dedicated PDF tools across 7 categories + Drive-style reader |

### Brand Personality
- **Warm & Grounded** — saffron sunlight, rice-paper whites, warm espresso inks (never harsh sterile blue or neon purple).
- **Focused & Quiet** — compact controls, minimal scrolling, generous breathing room.
- **Playful Yet Capable** — charming baby monk companions paired with pro-grade Rust tooling.

---

## 2. Voice, Tone & Copy Guidelines

Write short, calm, direct sentences. Name the action clearly. Never use hype, exclamation spam, or dark-pattern urgency.

| Do | Don't |
| :--- | :--- |
| `Merge 3 PDFs Offline` | `MERGE NOW — AMAZING FAST PDF!!` |
| `Saved offline · Zero cloud` | `Upload complete to secure AI cloud` |
| `100% Free · Open Source · Offline` | `Unlock PRO to remove watermark` |
| `Tap to choose PDF` / `Change` | `No file selected yet. Please click the button below to browse your device.` |
| `Encrypt with AES-128` | `Military-grade unbreakable vault lock!` |

**Formatting Rules**
- Use sentence case for body copy and subtitles; Title Case for tool titles and buttons.
- Use `·` (middle dot) or `|` for compact metadata pills (`12p · 2.4 MB`, `28 · Rust Native`).
- Always surface privacy/offline status subtly as calm reassurance (`OFFLINE`, `Rust Native`), never as a loud banner.

---

## 3. Logo, Emblem & Clear Space

### Primary Assets
- **App Emblem (Foreground):** `app/src/main/res/drawable/img_monk_icon_fg` (displayed inside a rounded squircle `RoundedCornerShape(size * 0.32f)` with a subtle saffron border `primary @ 50% alpha`).
- **Feature Banner:** `docs/images/pdf_monk_feature_banner.jpg`
- **Footer Sanctuary Banner:** `docs/images/sanctuary_footer_banner.jpg`
- **Vector Dividers & Diagrams:** `docs/images/monk_lotus_divider.svg`, `docs/images/monk_pillars_visual.svg`, `docs/images/monk_theme_palette.svg`, `docs/images/monk_icons_showcase.svg`, `docs/images/monk_tool_categories.svg`, `docs/images/monk_mcp_architecture.svg`

### Clear Space & Sizing
- Maintain at least **0.25× emblem width** of empty space on all four sides.
- Minimum digital display size: **24 dp / 24 px** (app bar badge uses `34 dp`, hero/feature icons use `46–104 dp`).
- Never stretch, skew, apply harsh drop shadows, recolor the monk orange outside the official palette, or place the emblem on busy unblurred photography.

### Approved Lockups
- **App Bar Lockup:** `34 dp` squircle emblem + `PDF Monk` (`Space Grotesk SemiBold 18sp`) + `OFFLINE` tag badge (`JetBrains Mono`).
- **Wordmark Only:** **PDF Monk** in `Space Grotesk Bold`, tracking `-0.3sp`.

---

## 4. Complete Color System

Grounded directly in [Color.kt](file:///home/antigravity/yNeer/Pdf.Monk/app/src/main/java/com/example/ui/theme/Color.kt) and [Theme.kt](file:///home/antigravity/yNeer/Pdf.Monk/app/src/main/java/com/example/ui/theme/Theme.kt).

### 4.1 Brand Saffron Palette
| Token | Hex | RGB | Role |
| :--- | :--- | :--- | :--- |
| `MonkOrangePrimary` | `#FF5E14` | `255, 94, 20` | Primary brand accent, light-mode CTAs, active nav pill |
| `MonkOrangeDeep` | `#D84300` | `216, 67, 0` | Pressed/gradient end, tertiary, light-mode container text |
| `MonkOrangeVibrant` | `#FF7A33` | `255, 122, 51` | Dark-mode primary, gradient start, hover specular glow |
| `MonkAmberAccent` | `#FFA94D` | `255, 169, 77` | Secondary accent, warm bokeh orbs, subtle icon badge wash |
| `MonkCoralSoft` | `#FFD8C4` | `255, 216, 196` | Light-mode `primaryContainer` |
| `MonkCreamHighlight` | `#FFF1E8` | `255, 241, 232` | Soft highlight wash |

**Signature Brand Gradient (Primary CTAs & Active Navigation Pill):**
```text
linear-gradient(135deg, #FF7A33 0%, #FF5E14 50%, #D84300 100%)
```

### 4.2 Light Sanctuary Surfaces (Warm Alabaster)
| Token | Hex | Role |
| :--- | :--- | :--- |
| `LightBackground` | `#FFF8F4` | App canvas base |
| `LightSurface` | `#FFFFFF` | Pure cards, paper previews, `surfaceContainerLowest` |
| `LightSurfaceContainer` | `#FFF2EA` | Low container elevation |
| `LightSurfaceVariant` | `#FFEDE2` | Secondary containers, chips, inactive tracks |
| `LightOutline` | `#E7CFC0` | Soft warm hairlines & borders |
| `LightTextPrimary` | `#1F1611` | High-contrast espresso ink |
| `LightTextSecondary` | `#6B5548` | Secondary labels & metadata |

### 4.3 Dark Obsidian Surfaces (High-Contrast Warm Espresso)
| Token | Hex | Role |
| :--- | :--- | :--- |
| `DarkBackground` | `#140F0C` | App canvas base |
| `DarkSurface` | `#1F1713` | Base card surface |
| `DarkSurfaceContainer` | `#281D17` | Low container elevation |
| `DarkSurfaceVariant` | `#33251D` | Secondary containers & chips |
| `DarkSurfaceContainerHigh` | `#362820` | Elevated sheets & dialogs |
| `DarkSurfaceContainerHighest` | `#423128` | Highest modal layer |
| `DarkOutline` | `#836350` | Warm luminous divider |
| `DarkTextPrimary` | `#FFFBF8` | Crisp ivory ink |
| `DarkTextSecondary` | `#E6D2C5` | Warm muted secondary text |

### 4.4 Semantic Status Pairs (Accessible Light + Dark)
| Meaning | Light Hex | Dark Hex | Usage |
| :--- | :--- | :--- | :--- |
| **Success** (`SuccessEmerald`) | `#1E9E63` | `#5AE6A2` | Rust Native badge, saved toasts, OCR ready, strong password |
| **Warning** (`WarningAmber`) | `#E88B00` | `#FFC157` | Caution hints, medium password strength, draft states |
| **Error** (`ErrorCrimson`) | `#D93829` | `#FF867C` | Failed ops, destructive actions, redaction warnings |
| **Info** (`InfoCobalt`) | `#2A7DE1` | `#7CB8FF` | Format tags, inspector metadata, AcroForm overlays |

### 4.5 Companion Character Vector Palette
| Token | Hex | Usage |
| :--- | :--- | :--- |
| `MonkRobeOrange` | `#FF661A` | Primary monk robe |
| `MonkRobeShadow` | `#D64400` | Robe folds & shading |
| `MonkSkinWarm` | `#FFD4B8` | Face & hands |
| `MonkSkinBlush` | `#FFA382` | Cheeks & soft warmth |
| `MonkInkDark` | `#261811` | Outlines, eyes, default signature ink |
| `MonkGoldHalo` | `#FFC145` | Subtle aura & glow rings |

### 4.6 Web / CSS Custom Properties (Ready to Copy)
```css
:root {
  /* Brand Saffron */
  --monk-orange: #FF5E14;
  --monk-orange-deep: #D84300;
  --monk-orange-vibrant: #FF7A33;
  --monk-amber: #FFA94D;
  --monk-coral-soft: #FFD8C4;
  --monk-cream: #FFF1E8;

  /* Light Sanctuary */
  --monk-bg: #FFF8F4;
  --monk-surface: #FFFFFF;
  --monk-surface-container: #FFF2EA;
  --monk-surface-variant: #FFEDE2;
  --monk-outline: #E7CFC0;
  --monk-text: #1F1611;
  --monk-text-muted: #6B5548;

  /* Semantic */
  --monk-success: #1E9E63;
  --monk-warning: #E88B00;
  --monk-error: #D93829;
  --monk-info: #2A7DE1;

  /* Glass */
  --monk-glass: rgba(255, 255, 255, 0.82);
  --monk-glass-elevated: rgba(255, 255, 255, 0.95);
  --monk-glass-border: rgba(255, 174, 130, 0.36);
  --monk-glow: rgba(255, 94, 20, 0.15);
  --monk-nav-island: rgba(255, 255, 255, 0.95);

  /* Fonts */
  --font-display: "Space Grotesk", system-ui, sans-serif;
  --font-body: "Plus Jakarta Sans", system-ui, sans-serif;
  --font-mono: "JetBrains Mono", ui-monospace, monospace;
}

[data-theme="dark"] {
  --monk-bg: #140F0C;
  --monk-surface: #1F1713;
  --monk-surface-container: #281D17;
  --monk-surface-variant: #33251D;
  --monk-outline: #836350;
  --monk-text: #FFFBF8;
  --monk-text-muted: #E6D2C5;

  --monk-success: #5AE6A2;
  --monk-warning: #FFC157;
  --monk-error: #FF867C;
  --monk-info: #7CB8FF;

  --monk-glass: rgba(44, 32, 26, 0.90);
  --monk-glass-elevated: rgba(57, 41, 33, 0.95);
  --monk-glass-border: rgba(255, 194, 158, 0.36);
  --monk-glow: rgba(255, 94, 20, 0.24);
  --monk-nav-island: rgba(38, 27, 21, 0.96);
}
```

---

## 5. Liquid Glass Surface System

From `MonkGlassPalette` ([Theme.kt](file:///home/antigravity/yNeer/Pdf.Monk/app/src/main/java/com/example/ui/theme/Theme.kt)) and `MonkBackgroundAura` / `GlassBentoCard` ([GlassComponents.kt](file:///home/antigravity/yNeer/Pdf.Monk/app/src/main/java/com/example/ui/components/GlassComponents.kt)):

| Property | Light Sanctuary | Dark Obsidian |
| :--- | :--- | :--- |
| `glassSurface` | `#FFFFFF @ 82%` | `#2C201A @ 90%` |
| `glassSurfaceElevated` | `#FFFFFF @ 95%` | `#392921 @ 95%` |
| `navIslandSurface` | `#FFFFFF @ 95%` | `#261B15 @ 96%` |
| `glassBorder` | `#FFAE82 @ 36%` | `#FFC29E @ 36%` |
| `glassHighlight` | `#FFE5D6 @ 55%` | `#FF9655 @ 18%` |
| `warmGlow` | `#FF5E14 @ 15%` | `#FF5E14 @ 24%` |

**Layered Lighting Recipe**
1. **Ambient Aura Backdrop (`MonkBackgroundAura`):** 3 soft radial orbs (warm saffron top-right, golden amber mid-left, subtle ember bottom-right) gently drifting on a 14s reverse `LinearEasing` loop via GPU `drawBehind`.
2. **Specular Border:** `1.dp` diagonal linear gradient from crisp white (`94%` light / `24%` dark) → `glassBorder` → soft tinted edge.
3. **Card Sheen:** Vertical gradient from `glassSurfaceElevated` (or `glassSurface`) down to `86–94%` opacity.
4. **Saffron-Tinted Elevation Shadow:** Never pure black — use `ambientColor = #FF5E14 @ 12–18%`, `spotColor = #FF5E14 @ 16–24%` (`6.dp` resting, `14.dp` elevated/hovered, `18.dp` floating bottom island).

---

## 6. Typography

Grounded directly in [Type.kt](file:///home/antigravity/yNeer/Pdf.Monk/app/src/main/java/com/example/ui/theme/Type.kt).

| Family | File | Purpose |
| :--- | :--- | :--- |
| **Space Grotesk** | `res/font/space_grotesk` | Display, headlines, screen titles, brand wordmark |
| **Plus Jakarta Sans** | `res/font/plus_jakarta_sans` | Body text, subtitles, card titles, primary buttons |
| **JetBrains Mono** | `res/font/jetbrains_mono` | Badges, tags, counters, file metadata, version/SHA tags |

### Type Scale (`MonkTypography`)
| Style | Font | Weight | Size / Line Height | Tracking |
| :--- | :--- | :--- | :--- | :--- |
| `displaySmall` | Space Grotesk | Bold | `32sp / 38sp` | `-0.5sp` |
| `headlineMedium` | Space Grotesk | Bold | `24sp / 30sp` | `-0.3sp` |
| `headlineSmall` | Space Grotesk | SemiBold | `20sp / 26sp` | `-0.2sp` |
| `titleLarge` | Space Grotesk | SemiBold | `18sp / 24sp` | `0sp` |
| `titleMedium` | Plus Jakarta Sans | SemiBold | `15sp / 21sp` | `0sp` |
| `titleSmall` | Plus Jakarta Sans | SemiBold | `13sp / 18sp` | `0sp` |
| `bodyLarge` | Plus Jakarta Sans | Normal | `15sp / 22sp` | `0sp` |
| `bodyMedium` | Plus Jakarta Sans | Normal | `13sp / 19sp` | `0sp` |
| `bodySmall` | Plus Jakarta Sans | Normal | `12sp / 16sp` | `0sp` |
| `labelLarge` | Plus Jakarta Sans | SemiBold | `13sp / 18sp` | `0sp` |
| `labelMedium` | JetBrains Mono | Medium | `11sp / 14sp` | `+0.2sp` |
| `labelSmall` | JetBrains Mono | Normal | `10sp / 13sp` | `0sp` |

---

## 7. Shape, Spacing & Layout Grid

### Shape Tokens (`MonkShapes`)
| Token | Radius | Typical Component |
| :--- | :--- | :--- |
| `extraSmall` | `10.dp` | Page previews, small chips |
| `small` | `14.dp` | Segmented switch inner pill, compact tiles |
| `medium` | `20.dp` | Glass buttons, toast pills, studio cards |
| `large` | `26.dp` | Hero banners, elevated Bento cards (`24–28.dp`) |
| `extraLarge` | `32.dp` | Floating island bottom navigation bar |

### Spacing & Touch Ergonomics
- **Horizontal Screen Margin:** `16.dp`
- **Tool Studio Rhythm:** `10.dp` vertical gap between cards · `12.dp` inner card padding
- **Home Screen Rhythm:** `12.dp` vertical gap · `158.dp` hero banner height
- **Max Content Width:** `860.dp` (Tool Studio) · `920.dp` (Home) · `1040.dp` (Tools Hub)
- **Minimum Touch Target:** `48.dp × 48.dp` (all buttons, squircle icons, chips)

---

## 8. Motion & Interaction Physics

- **Ambient Liquid Glass Drift:** `infiniteRepeatable(tween(14000, LinearEasing), Reverse)` driving 3 radial orbs inside `drawBehind`.
- **Interactive Spring Bounce:** `spring(dampingRatio = MediumBouncy, stiffness = Medium)`
  - `GlassBentoCard` press: `1.0f → 0.965f` (hover: `1.012f`)
  - `MonkPrimaryButton` press: `1.0f → 0.955f`
  - `MonkGlassButton` press: `1.0f → 0.96f`
  - `MonkSquircleIconButton` press: `1.0f → 0.90f`
  - `MonkSegmentedSwitch` active pill: `0.96f → 1.0f` + subtle white specular border
- **Navigation Transitions (`AppNavigation.kt`):** Shared-axis Material 3 `fadeIn`/`fadeOut` + `slideInHorizontally`/`slideOutHorizontally` + `scaleIn`/`scaleOut` with `FastOutSlowInEasing`.
- **Bottom Island Pill:** `AnimatedVisibility` (`fadeIn(180ms) + expandHorizontally(LowBouncy)`) with `animateContentSize`.
- **Glass Toast Pill (`MonkGlassToastPill`):** Positioned with `windowInsetsPadding(WindowInsets.navigationBars)` above the bottom island; semantic accent border & icon; tap-to-dismiss; immediately replaces prior toast.
- **PDF Reader Long-Press Selection:** `withTimeout(longPressTimeoutMillis)` + `HapticFeedbackType.LongPress` — zero conflict with tap-to-toggle-chrome, double-tap zoom, pinch-zoom, or scrolling.

---

## 9. Core UI Components

| Component | Purpose | Key Visual Trait |
| :--- | :--- | :--- |
| `GlassBentoCard` | Primary content container | Elevated glass sheen, specular border, bouncy tap physics |
| `MonkPrimaryButton` | Main tool/screen CTA | Saffron gradient fill, white `1.dp` glass rim, bold icon + text |
| `MonkGlassButton` | Secondary action | Elevated frosted surface, primary tint, `20.dp` radius |
| `MonkIconBadge` | Tool/section icon tile | Squircle `0.32× size`, translucent accent-to-amber wash |
| `MonkSquircleIconButton` | App bar & icon actions | `48.dp` target around `38.dp` rounded squircle |
| `MonkSearchPill` | Global & hub search | `24.dp` frosted pill with saffron search glyph |
| `FloatingIslandBottomBar` | Primary tab navigation | `32.dp` floating glass island with expanding saffron pill |
| `MonkSegmentedSwitch` | View & mode toggles | Glass track + spring-scaled orange active segment |
| `MonkGlassToastPill` | Status notifications | Floating glass pill, emerald/error/info semantic icon |
| `VaultPdfPickerCard` | Shared PDF selector | Whole-card clickable, `"Choose"` / `"Change"` states |

---

## 10. Iconography & 15 Monk Companions

### 7 Tool Categories
1. **Organize & Pages** — Merge, Split, Organize, Resize/N-Up, Booklet/Poster
2. **Edit, Annotate & Redact** — Redact, Watermark, Header/Footer/Numbers, Bookmarks/TOC
3. **Signatures & Forms** — Sign PDF, Forms Fill & Builder
4. **Convert To & From PDF** — Images → PDF, PDF → Images, Docs → PDF, PDF → Docs, Image Converter
5. **Create & Design** — Camera Scan, Word & Canvas Studio, Create PDF, Photo Collage, QR Stamp
6. **OCR, Color & Optimize** — Compress, OCR Scan, Color Modes & Flatten
7. **Security & Compare** — Protect (AES-128), Unlock, Metadata, Compare (Visual Diff)

### 15 Illustrated Companions (`app/src/main/res/drawable/`)
`monk_vec_reader` · `monk_vec_merge` · `monk_vec_split` · `monk_vec_organize` · `monk_vec_convert` · `monk_vec_compress` · `monk_vec_lock` · `monk_vec_sign` · `monk_vec_ocr` · `monk_vec_packs` · `monk_vec_scanner` · `monk_vec_studio` · `monk_vec_redact` · `monk_vec_compare` · `monk_vec_qr`

---

## 11. Marketing & Showcase Asset Inventory (`docs/images/`)

- **Banners:** `pdf_monk_feature_banner.jpg`, `sanctuary_footer_banner.jpg`
- **Editorial Illustrations:** `banana_monk_tools_alchemy.jpg`, `banana_monk_doodle_studio.jpg`, `banana_monk_vault_guardian.jpg`, `banana_monk_mcp_bridge.jpg`
- **SVG System Graphics:** `monk_pillars_visual.svg`, `monk_theme_palette.svg`, `monk_icons_showcase.svg`, `monk_tool_categories.svg`, `monk_mcp_architecture.svg`, `monk_lotus_divider.svg`, `badge_working.svg`
- **19 Screen & Feature Mockups:** `screen_home_light.jpg`, `screen_tools_hub.jpg`, `screen_reader_doodle.jpg`, `screen_vault_dark.jpg`, `screen_mcp_bridge.jpg`, `mockup_open_source_offline.jpg`, `mockup_merge_split.jpg`, `mockup_page_organizer.jpg`, `mockup_resize_booklet.jpg`, `mockup_redact_pdf.jpg`, `mockup_watermark_studio.jpg`, `mockup_header_footer.jpg`, `mockup_forms_studio.jpg`, `mockup_sign_pdf.jpg`, `mockup_images_to_pdf.jpg`, `mockup_docs_export.jpg`, `mockup_camera_scanner.jpg`, `mockup_word_canvas.jpg`, `mockup_ocr_compress.jpg`

---

## 12. Accessibility & Contrast Standards

- **Light Mode:** `#1F1611` on `#FFF8F4` / `#FFFFFF` provides crisp WCAG AAA-level reading contrast.
- **Dark Mode:** `#FFFBF8` on `#140F0C` / `#1F1713` and `#E6D2C5` secondary text avoid muddy low-contrast brown-on-brown.
- **Semantic Badges:** Dark mode shifts accents brighter (`#5AE6A2`, `#FFC157`, `#FF867C`, `#7CB8FF`) so icons and tags remain legible over obsidian glass.
- **Touch Targets:** Minimum `48.dp` on interactive controls; `minimumInteractiveComponentSize()` on compact pins and swatches.
- **Motion Respect:** Ambient orbs are subtle, low-contrast, and GPU-composited (`drawBehind`) so they stay calm and never compete with text legibility.
