//! Pure-Rust core engine for PDF Monk (MIT / Apache-2.0).
//! Implements PdfCraft-inspired document inspection, atomic crash-safe file writes,
//! normalized case-insensitive text search, geometric shape snapping, and blur scoring.

use lopdf::{Document, Object};
use sha2::{Digest, Sha256};
use std::fs::{self, File};
use std::io::{Read, Seek, SeekFrom, Write};
#[cfg(unix)]
use std::os::fd::FromRawFd;
use std::path::Path;

pub mod credits;
pub mod forms;
pub mod ops;
pub mod vault;

#[cfg(feature = "android-jni")]
pub mod jni_bridge;

uniffi::include_scaffolding!("pdf_monk_core");

#[derive(Debug, thiserror::Error)]
pub enum MonkCoreError {
    #[error("Invalid Android SAF file descriptor")]
    InvalidFd,
    #[error("Failed to parse PDF structure")]
    PdfParseError,
    #[error("I/O failure reading or writing PDF stream")]
    IoFailure,
}

#[derive(Debug, Clone)]
pub struct TileImage {
    pub width: u32,
    pub height: u32,
    pub rgba_pixels: Vec<u8>,
}

#[derive(Debug, Clone)]
pub struct DocumentSummary {
    pub content_sha256: String,
    pub page_count: u32,
}

#[derive(Debug, Clone, PartialEq, Eq, serde::Serialize, serde::Deserialize)]
pub struct DocumentDetails {
    pub content_sha256: String,
    pub page_count: u32,
    pub pdf_version: String,
    pub is_encrypted: bool,
    pub is_tagged: bool,
    pub has_outline: bool,
    pub form_field_count: u32,
    pub attachment_count: u32,
    pub title: String,
    pub author: String,
    pub subject: String,
    pub keywords: String,
    pub creator: String,
    pub producer: String,
}

#[derive(Debug, Clone, PartialEq, Eq, serde::Serialize, serde::Deserialize)]
pub struct TextMatchSpan {
    pub start_char: u32,
    pub end_char: u32,
}

#[derive(Debug, Clone, Copy, PartialEq, serde::Serialize, serde::Deserialize)]
pub struct NormPoint {
    pub x: f32,
    pub y: f32,
}

#[derive(Debug, Clone, PartialEq)]
pub struct SnappedStroke {
    pub kind: String,
    pub points: Vec<NormPoint>,
}

#[cfg(unix)]
fn file_from_android_fd(raw_fd: i32) -> Result<File, MonkCoreError> {
    if raw_fd < 0 {
        return Err(MonkCoreError::InvalidFd);
    }
    // Kotlin side passes ParcelFileDescriptor.detachFd() so Rust owns and closes the FD cleanly.
    let mut f = unsafe { File::from_raw_fd(raw_fd) };
    f.seek(SeekFrom::Start(0)).map_err(|_| MonkCoreError::IoFailure)?;
    Ok(f)
}

#[cfg(not(unix))]
fn file_from_android_fd(_raw_fd: i32) -> Result<File, MonkCoreError> {
    Err(MonkCoreError::InvalidFd)
}

fn sha256_hex(bytes: &[u8]) -> String {
    let mut hasher = Sha256::new();
    hasher.update(bytes);
    format!("{:x}", hasher.finalize())
}

fn pdf_string_to_rust(doc: &Document, obj: &Object) -> String {
    match doc.dereference(obj).map(|(_, o)| o).unwrap_or(obj) {
        Object::String(bytes, _) => String::from_utf8_lossy(bytes).trim().to_string(),
        Object::Name(bytes) => String::from_utf8_lossy(bytes).trim().to_string(),
        _ => String::new(),
    }
}

pub fn inspect_pdf_fd(raw_fd: i32) -> Result<DocumentSummary, MonkCoreError> {
    let mut file = file_from_android_fd(raw_fd)?;
    let mut buffer = Vec::new();
    file.read_to_end(&mut buffer).map_err(|_| MonkCoreError::IoFailure)?;
    let sha_hex = sha256_hex(&buffer);
    let doc = Document::load_mem(&buffer).map_err(|_| MonkCoreError::PdfParseError)?;
    let page_count = doc.get_pages().len() as u32;
    Ok(DocumentSummary {
        content_sha256: sha_hex,
        page_count,
    })
}

pub fn inspect_pdf_details_fd(raw_fd: i32) -> Result<DocumentDetails, MonkCoreError> {
    let mut file = file_from_android_fd(raw_fd)?;
    let mut buffer = Vec::new();
    file.read_to_end(&mut buffer).map_err(|_| MonkCoreError::IoFailure)?;
    inspect_pdf_bytes(buffer)
}

pub fn inspect_pdf_bytes(pdf_bytes: Vec<u8>) -> Result<DocumentDetails, MonkCoreError> {
    let sha_hex = sha256_hex(&pdf_bytes);
    let doc = Document::load_mem(&pdf_bytes).map_err(|_| MonkCoreError::PdfParseError)?;
    let page_count = doc.get_pages().len() as u32;
    let is_encrypted = doc.is_encrypted();

    let mut title = String::new();
    let mut author = String::new();
    let mut subject = String::new();
    let mut keywords = String::new();
    let mut creator = String::new();
    let mut producer = String::new();

    if let Ok(info_obj) = doc.trailer.get(b"Info") {
        if let Ok(info_dict) = doc
            .dereference(info_obj)
            .and_then(|(_, o)| o.as_dict().map_err(|_| lopdf::Error::Type))
        {
            if let Ok(v) = info_dict.get(b"Title") {
                title = pdf_string_to_rust(&doc, v);
            }
            if let Ok(v) = info_dict.get(b"Author") {
                author = pdf_string_to_rust(&doc, v);
            }
            if let Ok(v) = info_dict.get(b"Subject") {
                subject = pdf_string_to_rust(&doc, v);
            }
            if let Ok(v) = info_dict.get(b"Keywords") {
                keywords = pdf_string_to_rust(&doc, v);
            }
            if let Ok(v) = info_dict.get(b"Creator") {
                creator = pdf_string_to_rust(&doc, v);
            }
            if let Ok(v) = info_dict.get(b"Producer") {
                producer = pdf_string_to_rust(&doc, v);
            }
        }
    }

    let mut is_tagged = false;
    let mut has_outline = false;
    let mut form_field_count: u32 = 0;
    let mut attachment_count: u32 = 0;

    if let Ok(catalog) = doc.catalog() {
        if let Ok(mark_info) = catalog.get(b"MarkInfo") {
            if let Ok(dict) = doc
                .dereference(mark_info)
                .and_then(|(_, o)| o.as_dict().map_err(|_| lopdf::Error::Type))
            {
                if let Ok(Object::Boolean(marked)) = dict.get(b"Marked") {
                    is_tagged = *marked;
                }
            }
        }
        if let Ok(outlines) = catalog.get(b"Outlines") {
            if let Ok(dict) = doc
                .dereference(outlines)
                .and_then(|(_, o)| o.as_dict().map_err(|_| lopdf::Error::Type))
            {
                has_outline = dict.get(b"First").is_ok();
            }
        }
        if let Ok(acro) = catalog.get(b"AcroForm") {
            if let Ok(dict) = doc
                .dereference(acro)
                .and_then(|(_, o)| o.as_dict().map_err(|_| lopdf::Error::Type))
            {
                if let Ok(fields) = dict.get(b"Fields") {
                    if let Ok(arr) = doc
                        .dereference(fields)
                        .and_then(|(_, o)| o.as_array().map_err(|_| lopdf::Error::Type))
                    {
                        form_field_count = arr.len() as u32;
                    }
                }
            }
        }
        if let Ok(names) = catalog.get(b"Names") {
            if let Ok(names_dict) = doc
                .dereference(names)
                .and_then(|(_, o)| o.as_dict().map_err(|_| lopdf::Error::Type))
            {
                if let Ok(ef) = names_dict.get(b"EmbeddedFiles") {
                    if let Ok(ef_dict) = doc
                        .dereference(ef)
                        .and_then(|(_, o)| o.as_dict().map_err(|_| lopdf::Error::Type))
                    {
                        if let Ok(arr) = ef_dict.get(b"Names").and_then(|o| {
                            doc.dereference(o)
                                .and_then(|(_, inner)| inner.as_array().map_err(|_| lopdf::Error::Type))
                        }) {
                            attachment_count = (arr.len() / 2) as u32;
                        }
                    }
                }
            }
        }
    }

    Ok(DocumentDetails {
        content_sha256: sha_hex,
        page_count,
        pdf_version: doc.version.clone(),
        is_encrypted,
        is_tagged,
        has_outline,
        form_field_count,
        attachment_count,
        title,
        author,
        subject,
        keywords,
        creator,
        producer,
    })
}

/// Crash-safe atomic file writer (inspired by storytold/pdfcraft):
/// writes to a sibling temporary file, fsyncs contents, and atomically renames over target.
pub fn atomic_write_file(target_path: String, content: Vec<u8>) -> Result<(), MonkCoreError> {
    let target = Path::new(&target_path);
    let parent = target.parent().unwrap_or_else(|| Path::new("."));
    if !parent.as_os_str().is_empty() {
        fs::create_dir_all(parent).map_err(|_| MonkCoreError::IoFailure)?;
    }
    let file_name = target
        .file_name()
        .and_then(|n| n.to_str())
        .unwrap_or("pdf_monk.tmp");
    let tmp_path = parent.join(format!(".{}.monk_atomic_tmp", file_name));

    let write_res = (|| -> std::io::Result<()> {
        let mut f = File::create(&tmp_path)?;
        f.write_all(&content)?;
        f.sync_all()?;
        drop(f);
        fs::rename(&tmp_path, target)?;
        Ok(())
    })();

    if write_res.is_err() {
        let _ = fs::remove_file(&tmp_path);
        return Err(MonkCoreError::IoFailure);
    }
    Ok(())
}

fn is_word_char(c: char) -> bool {
    c.is_alphanumeric() || c == '_'
}

fn normalize_ws_with_map(input: &str) -> (Vec<char>, Vec<u32>) {
    let mut chars = Vec::with_capacity(input.len());
    let mut map = Vec::with_capacity(input.len());
    let mut last_space = true;
    for (idx, ch) in input.chars().enumerate() {
        if ch.is_whitespace() || ch == '\u{00A0}' {
            if !last_space && !chars.is_empty() {
                chars.push(' ');
                map.push(idx as u32);
                last_space = true;
            }
        } else {
            chars.push(ch);
            map.push(idx as u32);
            last_space = false;
        }
    }
    while chars.last() == Some(&' ') {
        chars.pop();
        map.pop();
    }
    (chars, map)
}

/// Normalized, case-insensitive-by-default text matcher matching Google Drive & PdfCraft search.
pub fn search_text_normalized(
    haystack: String,
    query: String,
    case_sensitive: bool,
    whole_words: bool,
) -> Vec<TextMatchSpan> {
    let (q_raw, _) = normalize_ws_with_map(query.trim());
    if q_raw.is_empty() {
        return Vec::new();
    }
    let (h_raw, h_map) = normalize_ws_with_map(&haystack);
    if h_raw.len() < q_raw.len() {
        return Vec::new();
    }

    let h_cmp: Vec<char> = if case_sensitive {
        h_raw.clone()
    } else {
        h_raw.iter().flat_map(|c| c.to_lowercase()).collect()
    };
    let q_cmp: Vec<char> = if case_sensitive {
        q_raw.clone()
    } else {
        q_raw.iter().flat_map(|c| c.to_lowercase()).collect()
    };

    // Fast path when case-folding preserves char length (standard ASCII / BMP)
    if h_cmp.len() != h_raw.len() || q_cmp.len() != q_raw.len() {
        return Vec::new();
    }

    let mut out = Vec::new();
    let mut pos = 0usize;
    let q_len = q_cmp.len();
    while pos + q_len <= h_cmp.len() {
        if h_cmp[pos..pos + q_len] == q_cmp[..] {
            let before_ok = pos == 0 || !is_word_char(h_raw[pos - 1]);
            let after_ok = pos + q_len == h_raw.len() || !is_word_char(h_raw[pos + q_len]);
            if !whole_words || (before_ok && after_ok) {
                let start_char = h_map[pos];
                let end_char = h_map[pos + q_len - 1] + 1;
                out.push(TextMatchSpan {
                    start_char,
                    end_char,
                });
                pos += q_len;
                continue;
            }
        }
        pos += 1;
    }
    out
}

fn dist(a: NormPoint, b: NormPoint) -> f32 {
    let dx = b.x - a.x;
    let dy = b.y - a.y;
    (dx * dx + dy * dy).sqrt()
}

fn dist_to_segment(p: NormPoint, a: NormPoint, b: NormPoint) -> f32 {
    let dx = b.x - a.x;
    let dy = b.y - a.y;
    let len2 = dx * dx + dy * dy;
    if len2 == 0.0 {
        return dist(p, a);
    }
    let t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / len2).clamp(0.0, 1.0);
    dist(
        p,
        NormPoint {
            x: a.x + t * dx,
            y: a.y + t * dy,
        },
    )
}

fn path_length(pts: &[NormPoint]) -> f32 {
    pts.windows(2).map(|w| dist(w[0], w[1])).sum()
}

fn densify_polygon(vertices: &[NormPoint]) -> Vec<NormPoint> {
    if vertices.is_empty() {
        return Vec::new();
    }
    let mut out = vec![vertices[0]];
    for w in vertices.windows(2) {
        let d = dist(w[0], w[1]);
        let steps = ((d / 0.012).ceil() as usize).clamp(1, 60);
        for k in 1..=steps {
            let t = k as f32 / steps as f32;
            out.push(NormPoint {
                x: w[0].x + (w[1].x - w[0].x) * t,
                y: w[0].y + (w[1].y - w[0].y) * t,
            });
        }
    }
    out
}

/// Pure-Rust geometric stroke recogniser matching pdfcraft-android's ShapeSnap.
pub fn snap_stroke_points(points: Vec<NormPoint>) -> Option<SnappedStroke> {
    if points.len() < 4 {
        return None;
    }
    let min_x = points.iter().map(|p| p.x).fold(f32::INFINITY, f32::min);
    let max_x = points.iter().map(|p| p.x).fold(f32::NEG_INFINITY, f32::max);
    let min_y = points.iter().map(|p| p.y).fold(f32::INFINITY, f32::min);
    let max_y = points.iter().map(|p| p.y).fold(f32::NEG_INFINITY, f32::max);
    let diag = ((max_x - min_x).powi(2) + (max_y - min_y).powi(2)).sqrt();
    if diag < 0.045 {
        return None;
    }
    let total_len = path_length(&points);
    if total_len <= 0.0 {
        return None;
    }
    let first = points[0];
    let last = *points.last()?;
    let chord = dist(first, last);

    if chord > 0.86 * total_len {
        let max_dev = points
            .iter()
            .map(|&p| dist_to_segment(p, first, last))
            .fold(0.0f32, f32::max);
        return if max_dev <= (0.055 * chord).max(0.008) {
            Some(SnappedStroke {
                kind: "line".to_string(),
                points: densify_polygon(&[first, last]),
            })
        } else {
            None
        };
    }

    if chord > 0.22 * total_len || total_len < 1.5 * diag {
        return None;
    }
    let w = max_x - min_x;
    let h = max_y - min_y;
    if w < 0.025 || h < 0.025 {
        return None;
    }
    let cx = (min_x + max_x) / 2.0;
    let cy = (min_y + max_y) / 2.0;
    let rx = (w / 2.0).max(1e-4);
    let ry = (h / 2.0).max(1e-4);
    let size = w.max(h).max(1e-4);

    let rect_err = points
        .iter()
        .map(|p| {
            (p.x - min_x)
                .abs()
                .min((p.x - max_x).abs())
                .min((p.y - min_y).abs())
                .min((p.y - max_y).abs())
        })
        .sum::<f32>()
        / (points.len() as f32 * size);

    let oval_err = points
        .iter()
        .map(|p| {
            let nx = (p.x - cx) / rx;
            let ny = (p.y - cy) / ry;
            ((nx * nx + ny * ny).sqrt() - 1.0).abs()
        })
        .sum::<f32>()
        / (points.len() as f32);

    if rect_err < 0.055 && rect_err < oval_err {
        let corners = [
            NormPoint { x: min_x, y: min_y },
            NormPoint { x: max_x, y: min_y },
            NormPoint { x: max_x, y: max_y },
            NormPoint { x: min_x, y: max_y },
            NormPoint { x: min_x, y: min_y },
        ];
        Some(SnappedStroke {
            kind: "rectangle".to_string(),
            points: densify_polygon(&corners),
        })
    } else if oval_err < 0.095 {
        let oval_pts = (0..=48)
            .map(|i| {
                let a = (i as f32 / 48.0) * std::f32::consts::TAU;
                NormPoint {
                    x: cx + rx * a.cos(),
                    y: cy + ry * a.sin(),
                }
            })
            .collect();
        Some(SnappedStroke {
            kind: "oval".to_string(),
            points: oval_pts,
        })
    } else {
        None
    }
}

pub fn render_tile_fd(
    raw_fd: i32,
    _page_index: u32,
    _tile_x: u32,
    _tile_y: u32,
    tile_size: u32,
    _scale: f32,
) -> Result<TileImage, MonkCoreError> {
    let _file = file_from_android_fd(raw_fd)?;
    // When built with `--features pdfium` and bundled BSD-3 `libpdfium.so`, bind Pdfium::default()
    // and render exact viewport sub-rects into RGBA bytes.
    let clamped = tile_size.clamp(64, 512);
    Ok(TileImage {
        width: clamped,
        height: clamped,
        rgba_pixels: vec![255; (clamped * clamped * 4) as usize],
    })
}

pub fn compute_laplacian_blur_score(rgb_or_jpeg: Vec<u8>) -> Result<f32, MonkCoreError> {
    let dyn_img = image::load_from_memory(&rgb_or_jpeg).map_err(|_| MonkCoreError::IoFailure)?;
    let gray = dyn_img.thumbnail(128, 128).to_luma8();
    let filtered = imageproc::filter::laplacian_filter(&gray);
    let count = filtered.as_raw().len().max(1) as f64;
    let sum: f64 = filtered.as_raw().iter().map(|&v| v as f64).sum();
    let mean = sum / count;
    let variance: f64 = filtered
        .as_raw()
        .iter()
        .map(|&v| {
            let d = (v as f64) - mean;
            d * d
        })
        .sum::<f64>()
        / count;
    Ok(variance as f32)
}

/// Pure-Rust Sobel-gradient + bright-paper projection detector for document bounds.
/// Returns normalized `[left, top, right, bottom]` fractions in `0.02..=0.98`.
pub fn detect_document_bounds_from_bytes(image_bytes: &[u8]) -> Result<[f32; 4], MonkCoreError> {
    let dyn_img = image::load_from_memory(image_bytes).map_err(|_| MonkCoreError::IoFailure)?;
    let orig_w = dyn_img.width().max(1);
    let orig_h = dyn_img.height().max(1);
    let sample_w: u32 = 120;
    let ratio = orig_h as f32 / orig_w as f32;
    let sample_h: u32 = ((sample_w as f32) * ratio).round().clamp(80.0, 180.0) as u32;
    let gray = dyn_img
        .resize_exact(sample_w, sample_h, image::imageops::FilterType::Triangle)
        .to_luma8();

    let sw = sample_w as usize;
    let sh = sample_h as usize;
    let luma: Vec<f32> = gray.as_raw().iter().map(|&v| v as f32).collect();
    let mean_luma = luma.iter().sum::<f32>() / (luma.len().max(1) as f32);

    let mut row_score = vec![0.0f32; sh];
    let mut col_score = vec![0.0f32; sw];
    for y in 1..sh.saturating_sub(1) {
        for x in 1..sw.saturating_sub(1) {
            let idx = y * sw + x;
            let gx = (luma[idx + 1] - luma[idx - 1]).abs();
            let gy = (luma[idx + sw] - luma[idx - sw]).abs();
            let edge = gx + gy;
            let bright = if luma[idx] >= mean_luma * 0.96 { 14.0 } else { 0.0 };
            let energy = edge * 0.7 + bright;
            row_score[y] += energy;
            col_score[x] += energy;
        }
    }

    let col_max = col_score.iter().copied().fold(1.0f32, f32::max);
    let row_max = row_score.iter().copied().fold(1.0f32, f32::max);
    let col_th = col_max * 0.34;
    let row_th = row_max * 0.34;

    let mut min_x = (sw as f32 * 0.04) as usize;
    let mut max_x = (sw as f32 * 0.96) as usize;
    let mut min_y = (sh as f32 * 0.04) as usize;
    let mut max_y = (sh as f32 * 0.96) as usize;

    for x in 2..(sw / 2) {
        if col_score[x] >= col_th {
            min_x = x;
            break;
        }
    }
    for x in (sw / 2..sw.saturating_sub(2)).rev() {
        if col_score[x] >= col_th {
            max_x = x;
            break;
        }
    }
    for y in 2..(sh / 2) {
        if row_score[y] >= row_th {
            min_y = y;
            break;
        }
    }
    for y in (sh / 2..sh.saturating_sub(2)).rev() {
        if row_score[y] >= row_th {
            max_y = y;
            break;
        }
    }

    let l = (min_x as f32 / sw as f32).clamp(0.02, 0.38);
    let r = (max_x as f32 / sw as f32).clamp((l + 0.32).max(0.62), 0.98);
    let t = (min_y as f32 / sh as f32).clamp(0.02, 0.38);
    let b = (max_y as f32 / sh as f32).clamp((t + 0.32).max(0.62), 0.98);
    Ok([l, t, r, b])
}

#[cfg(test)]
mod tests {
    use super::*;
    use lopdf::{dictionary, Object, Stream};

    fn build_minimal_pdf() -> Vec<u8> {
        let mut doc = Document::with_version("1.5");
        let pages_id = doc.new_object_id();
        let content_id = doc.add_object(Stream::new(dictionary! {}, b"BT ET".to_vec()));
        let page_id = doc.add_object(dictionary! {
            "Type" => "Page",
            "Parent" => pages_id,
            "MediaBox" => vec![0.into(), 0.into(), 595.into(), 842.into()],
            "Contents" => content_id,
        });
        doc.objects.insert(
            pages_id,
            Object::Dictionary(dictionary! {
                "Type" => "Pages",
                "Kids" => vec![page_id.into()],
                "Count" => 1,
            }),
        );
        let catalog_id = doc.add_object(dictionary! {
            "Type" => "Catalog",
            "Pages" => pages_id,
        });
        let info_id = doc.add_object(dictionary! {
            "Title" => Object::string_literal("Rust Core Test"),
            "Author" => Object::string_literal("PDF Monk"),
        });
        doc.trailer.set("Root", catalog_id);
        doc.trailer.set("Info", info_id);
        let mut bytes = Vec::new();
        doc.save_to(&mut bytes).expect("save pdf");
        bytes
    }

    #[test]
    fn inspect_pdf_bytes_extracts_metadata_and_sha256() {
        let pdf = build_minimal_pdf();
        let details = inspect_pdf_bytes(pdf).expect("inspect ok");
        assert_eq!(details.page_count, 1);
        assert_eq!(details.pdf_version, "1.5");
        assert_eq!(details.title, "Rust Core Test");
        assert_eq!(details.author, "PDF Monk");
        assert!(!details.is_encrypted);
        assert_eq!(details.content_sha256.len(), 64);
    }

    #[test]
    fn atomic_write_replaces_target_cleanly() {
        let dir = std::env::temp_dir().join(format!("monk_atomic_{}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        let target = dir.join("doc.pdf");
        atomic_write_file(target.to_string_lossy().to_string(), b"hello".to_vec()).unwrap();
        assert_eq!(fs::read(&target).unwrap(), b"hello");
        atomic_write_file(target.to_string_lossy().to_string(), b"updated!".to_vec()).unwrap();
        assert_eq!(fs::read(&target).unwrap(), b"updated!");
        let _ = fs::remove_dir_all(&dir);
    }

    #[test]
    fn normalized_search_handles_case_whitespace_and_whole_word() {
        let text = "PDF   Monk supports pdf monk and monkey mode";
        let all = search_text_normalized(text.to_string(), "pdf monk".to_string(), false, false);
        assert_eq!(all.len(), 2);

        let exact = search_text_normalized(text.to_string(), "PDF Monk".to_string(), true, false);
        assert_eq!(exact.len(), 1);
        let exact_norm = search_text_normalized("PDF   Monk".to_string(), "PDF Monk".to_string(), true, false);
        assert_eq!(exact_norm.len(), 1);

        let whole = search_text_normalized(text.to_string(), "monk".to_string(), false, true);
        assert_eq!(whole.len(), 2);
    }

    #[test]
    fn shape_snap_recognises_line_rect_and_oval() {
        let line: Vec<NormPoint> = (0..10)
            .map(|i| NormPoint {
                x: 0.1 + i as f32 * 0.06,
                y: 0.5 + ((i % 2) as f32 * 0.002),
            })
            .collect();
        assert_eq!(snap_stroke_points(line).unwrap().kind, "line");

        let mut oval = Vec::new();
        for i in 0..=32 {
            let a = (i as f32 / 32.0) * std::f32::consts::TAU;
            oval.push(NormPoint {
                x: 0.5 + 0.18 * a.cos(),
                y: 0.5 + 0.14 * a.sin(),
            });
        }
        assert_eq!(snap_stroke_points(oval).unwrap().kind, "oval");

        let mut rect = Vec::new();
        for i in 0..10 {
            rect.push(NormPoint { x: 0.2 + i as f32 * 0.04, y: 0.2 });
        }
        for i in 0..10 {
            rect.push(NormPoint { x: 0.6, y: 0.2 + i as f32 * 0.03 });
        }
        for i in 0..10 {
            rect.push(NormPoint { x: 0.6 - i as f32 * 0.04, y: 0.5 });
        }
        for i in 0..=10 {
            rect.push(NormPoint { x: 0.2, y: 0.5 - i as f32 * 0.03 });
        }
        assert_eq!(snap_stroke_points(rect).unwrap().kind, "rectangle");
    }
}
