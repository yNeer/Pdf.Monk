//! Single-source-of-truth metadata, GitHub links, open-source stack, and inspirations for PDF Monk.

use serde::{Deserialize, Serialize};

pub const APP_NAME: &str = "PDF Monk";
pub const APP_STUDIO_NAME: &str = "PDF Monk Studio";
pub const APP_PACKAGE_ID: &str = "it.applabs.pdf.monk";
pub const APP_VERSION: &str = "1.0";
pub const APP_BUILD: u32 = 1;
pub const APP_LICENSE: &str = "Apache-2.0";

pub const REPO_URL: &str = "https://github.com/yNeer/Pdf.Monk";
pub const RELEASES_URL: &str = "https://github.com/yNeer/Pdf.Monk/releases";
pub const ISSUES_URL: &str = "https://github.com/yNeer/Pdf.Monk/issues";

#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
pub enum OpenSourceCategory {
    Engines,
    RustCore,
    RustUi,
    AndroidHost,
    FontsAndTools,
}

impl OpenSourceCategory {
    pub const ALL: [OpenSourceCategory; 5] = [
        Self::Engines,
        Self::RustCore,
        Self::RustUi,
        Self::AndroidHost,
        Self::FontsAndTools,
    ];

    pub fn label(self) -> &'static str {
        match self {
            Self::Engines => "PDF & OCR Engines",
            Self::RustCore => "Rust Core Crates",
            Self::RustUi => "Rust UI & CLI",
            Self::AndroidHost => "Android Host",
            Self::FontsAndTools => "Fonts, Specs & Tools",
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct OpenSourceItem {
    pub name: &'static str,
    pub version: &'static str,
    pub license: &'static str,
    pub category: OpenSourceCategory,
    pub purpose: &'static str,
    pub url: &'static str,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct InspirationItem {
    pub name: &'static str,
    pub maker: &'static str,
    pub what_inspired: &'static str,
    pub url: Option<&'static str>,
}

pub const LIBRARIES: &[OpenSourceItem] = &[
    // Rust Core Crates
    OpenSourceItem {
        name: "lopdf",
        version: "0.34",
        license: "MIT",
        category: OpenSourceCategory::RustCore,
        purpose: "Pure-Rust PDF parsing, merge, split, extract, rotate, delete, metadata, forms, outline, text extraction & optimization.",
        url: "https://github.com/J-F-Liu/lopdf",
    },
    OpenSourceItem {
        name: "pdf-writer",
        version: "0.12",
        license: "MIT / Apache-2.0",
        category: OpenSourceCategory::RustCore,
        purpose: "Low-level pure-Rust PDF generator for clean standards-compliant documents.",
        url: "https://github.com/typst/pdf-writer",
    },
    OpenSourceItem {
        name: "image & imageproc",
        version: "0.25",
        license: "MIT / Apache-2.0",
        category: OpenSourceCategory::RustCore,
        purpose: "Pure-Rust JPEG/PNG decoding and Laplacian blur detection for document scanning.",
        url: "https://github.com/image-rs/imageproc",
    },
    OpenSourceItem {
        name: "serde & serde_json",
        version: "1.0",
        license: "MIT / Apache-2.0",
        category: OpenSourceCategory::RustCore,
        purpose: "Atomic JSON persistence for Vault catalog, bookmarks, reading state, and form suggestions.",
        url: "https://github.com/serde-rs/serde",
    },
    OpenSourceItem {
        name: "flate2 & zip",
        version: "1.0 / 2.2",
        license: "MIT / Apache-2.0",
        category: OpenSourceCategory::RustCore,
        purpose: "Deflate stream compression and archive packaging in pure Rust.",
        url: "https://github.com/rust-lang/flate2-rs",
    },
    OpenSourceItem {
        name: "sha2",
        version: "0.10",
        license: "MIT / Apache-2.0",
        category: OpenSourceCategory::RustCore,
        purpose: "SHA-256 content fingerprinting for document identity and verification.",
        url: "https://github.com/RustCrypto/hashes",
    },
    OpenSourceItem {
        name: "thiserror",
        version: "2.0",
        license: "MIT / Apache-2.0",
        category: OpenSourceCategory::RustCore,
        purpose: "Strongly-typed error definitions across Rust engine, CLI, and FFI.",
        url: "https://github.com/dtolnay/thiserror",
    },
    OpenSourceItem {
        name: "UniFFI",
        version: "0.28",
        license: "MPL-2.0",
        category: OpenSourceCategory::RustCore,
        purpose: "Cross-language FFI scaffolding between Rust core and host platforms.",
        url: "https://github.com/mozilla/uniffi-rs",
    },
    OpenSourceItem {
        name: "jni (optional)",
        version: "0.21",
        license: "MIT / Apache-2.0",
        category: OpenSourceCategory::RustCore,
        purpose: "Direct zero-codegen Android JNI bridge compiled into libpdf_monk_core.so.",
        url: "https://github.com/jni-rs/jni-rs",
    },
    OpenSourceItem {
        name: "pdfium-render (optional)",
        version: "0.8",
        license: "MIT / Apache-2.0",
        category: OpenSourceCategory::RustCore,
        purpose: "Optional Rust feature bindings for BSD-3 libpdfium tiled rendering.",
        url: "https://github.com/ajrcarey/pdfium-render",
    },
    // Rust UI & CLI
    OpenSourceItem {
        name: "egui & eframe",
        version: "0.31",
        license: "MIT / Apache-2.0",
        category: OpenSourceCategory::RustUi,
        purpose: "Pure-Rust immediate-mode UI framework powering pdf_monk_app on Linux desktop and Android NativeActivity.",
        url: "https://github.com/emilk/egui",
    },
    OpenSourceItem {
        name: "clap",
        version: "4.5",
        license: "MIT / Apache-2.0",
        category: OpenSourceCategory::RustUi,
        purpose: "Pure-Rust CLI argument parser powering pdf_monk_cli.",
        url: "https://github.com/clap-rs/clap",
    },
    OpenSourceItem {
        name: "open",
        version: "5.3",
        license: "MIT",
        category: OpenSourceCategory::RustUi,
        purpose: "Cross-platform launcher for opening GitHub, Releases, and open-source links.",
        url: "https://github.com/Byron/open-rs",
    },
    // PDF & OCR Engines (Android host)
    OpenSourceItem {
        name: "PdfBox-Android",
        version: "2.0.27.0",
        license: "Apache-2.0",
        category: OpenSourceCategory::Engines,
        purpose: "Optional Android host engine for AcroForm appearance streams and fallback PDF ops.",
        url: "https://github.com/TomRoush/PdfBox-Android",
    },
    OpenSourceItem {
        name: "Tesseract4Android",
        version: "4.9.0",
        license: "Apache-2.0",
        category: OpenSourceCategory::Engines,
        purpose: "On-device multi-language OCR engine with tessdata_fast language packs.",
        url: "https://github.com/adaptech-cz/Tesseract4Android",
    },
    OpenSourceItem {
        name: "ZXing Core",
        version: "3.5.4",
        license: "Apache-2.0",
        category: OpenSourceCategory::Engines,
        purpose: "Offline QR code and UPI stamp generation.",
        url: "https://github.com/zxing/zxing",
    },
    OpenSourceItem {
        name: "Android PdfRenderer",
        version: "AOSP",
        license: "Apache-2.0",
        category: OpenSourceCategory::Engines,
        purpose: "Hardware-accelerated PDF page rendering & PrintDocumentAdapter.",
        url: "https://source.android.com",
    },
    // Android Host
    OpenSourceItem {
        name: "Kotlin, Coroutines & Compose",
        version: "2.4.21 / BOM 2026.06.01",
        license: "Apache-2.0",
        category: OpenSourceCategory::AndroidHost,
        purpose: "Android host shell providing CameraX, BiometricPrompt, Room FTS4, and Material 3 fallback UI.",
        url: "https://github.com/JetBrains/kotlin",
    },
    OpenSourceItem {
        name: "CameraX & AndroidX Biometric",
        version: "1.5.0 / 1.1.0",
        license: "Apache-2.0",
        category: OpenSourceCategory::AndroidHost,
        purpose: "Live camera document scanning and hardware biometric folder locking on Android.",
        url: "https://developer.android.com/training/camerax",
    },
    // Fonts & Specs
    OpenSourceItem {
        name: "JetBrains Mono",
        version: "Support Pack",
        license: "SIL OFL 1.1",
        category: OpenSourceCategory::FontsAndTools,
        purpose: "Optional crisp monospace typeface for code/data PDF rendering.",
        url: "https://github.com/JetBrains/JetBrainsMono",
    },
    OpenSourceItem {
        name: "Model Context Protocol (MCP)",
        version: "2024-11-05",
        license: "MIT Spec",
        category: OpenSourceCategory::FontsAndTools,
        purpose: "Local JSON-RPC 2.0 protocol specification for zero-cloud agent workflows.",
        url: "https://github.com/modelcontextprotocol/specification",
    },
    OpenSourceItem {
        name: "Rust & Cargo Toolchain",
        version: "Edition 2021",
        license: "MIT / Apache-2.0",
        category: OpenSourceCategory::FontsAndTools,
        purpose: "Memory-safe native compiler powering core, CLI, GUI, and Android NDK builds.",
        url: "https://www.rust-lang.org",
    },
];

pub const INSPIRATIONS: &[InspirationItem] = &[
    InspirationItem {
        name: "PdfCraft (Rust)",
        maker: "storytold",
        what_inspired: "Pure-Rust workspace architecture (engine core + CLI + GUI), atomic crash-safe saves, and zero-telemetry offline PDF engineering.",
        url: Some("https://github.com/storytold/pdfcraft"),
    },
    InspirationItem {
        name: "PdfCraft for Android",
        maker: "bearcraft-studios",
        what_inspired: "Mobile reader toolbar grouping, Fill & Sign dock, ShapeSnap stroke recognition, saved signatures, bookmarks, and rich document properties.",
        url: Some("https://github.com/bearcraft-studios/pdfcraft-android"),
    },
    InspirationItem {
        name: "Google Drive PDF Viewer",
        maker: "Google",
        what_inspired: "Calm continuous scrolling, case-insensitive highlighted in-PDF search with snippet drawer, and fast-scroll ergonomics.",
        url: Some("https://drive.google.com"),
    },
    InspirationItem {
        name: "Canva & Microsoft Word",
        maker: "Canva / Microsoft",
        what_inspired: "Offline Word & Canvas page design studio with text frames, letterheads, images, signatures, and direct export.",
        url: None,
    },
    InspirationItem {
        name: "Apple iOS / macOS Finder & Settings",
        maker: "Apple",
        what_inspired: "Frosted bento surfaces, inset-grouped About & Settings rows, Spotlight search pill, and clean two-pane Vault layout.",
        url: None,
    },
    InspirationItem {
        name: "Stirling-PDF & iLovePDF Workflows",
        maker: "Community / Ecosystem",
        what_inspired: "Focused single-purpose tools chained cleanly with zero re-uploads (Merge -> Compress -> Sign -> Protect), running 100% locally.",
        url: Some("https://github.com/Stirling-Tools/Stirling-PDF"),
    },
];

pub fn format_credits_text() -> String {
    let mut out = String::new();
    out.push_str(&format!("{APP_STUDIO_NAME} v{APP_VERSION} ({APP_PACKAGE_ID})\n"));
    out.push_str(&format!("License: {APP_LICENSE}\n"));
    out.push_str(&format!("GitHub: {REPO_URL}\n"));
    out.push_str(&format!("Releases: {RELEASES_URL}\n"));
    out.push_str(&format!("Issues: {ISSUES_URL}\n\n"));
    out.push_str(&format!("=== Open-Source Libraries & Tools ({}) ===\n", LIBRARIES.len()));
    for item in LIBRARIES {
        out.push_str(&format!(
            "- {} ({}) [{}] — {} ({})\n",
            item.name, item.version, item.license, item.purpose, item.url
        ));
    }
    out.push_str(&format!("\n=== Inspirations ({}) ===\n", INSPIRATIONS.len()));
    for insp in INSPIRATIONS {
        if let Some(url) = insp.url {
            out.push_str(&format!("- {} ({}) — {} [{}]\n", insp.name, insp.maker, insp.what_inspired, url));
        } else {
            out.push_str(&format!("- {} ({}) — {}\n", insp.name, insp.maker, insp.what_inspired));
        }
    }
    out
}
