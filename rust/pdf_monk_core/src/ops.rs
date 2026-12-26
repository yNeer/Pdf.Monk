//! Pure-Rust PDF document operations built on `lopdf` (MIT) and atomic crash-safe writes.
//! Supports creating PDFs, merging, splitting, extracting/deleting/rotating pages, metadata edits,
//! text extraction, outline bookmarks, AcroForm listing, and object pruning/compression.

use crate::{atomic_write_file, search_text_normalized, MonkCoreError, TextMatchSpan};
use lopdf::content::{Content, Operation};
use lopdf::{dictionary, Bookmark, Document, Object, ObjectId, Stream};
use serde::{Deserialize, Serialize};
use std::collections::BTreeMap;
use std::fs;
use std::path::{Path, PathBuf};

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct PdfOutlineEntry {
    pub title: String,
    pub page_index: u32,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct PdfFormFieldInfo {
    pub name: String,
    pub field_type: String,
    pub value: String,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct PdfPageSearchResult {
    pub page_index: u32,
    pub spans: Vec<TextMatchSpan>,
    pub snippet: String,
}

#[derive(Debug, Clone, Default, Serialize, Deserialize)]
pub struct MetadataUpdate {
    pub title: Option<String>,
    pub author: Option<String>,
    pub subject: Option<String>,
    pub keywords: Option<String>,
    pub creator: Option<String>,
    pub producer: Option<String>,
}

/// Parses a human-friendly 1-based page range string such as `"1,3,5-7"` into sorted unique 1-based page numbers.
pub fn parse_page_ranges(spec: &str, max_pages: u32) -> Result<Vec<u32>, MonkCoreError> {
    let mut out = Vec::new();
    for part in spec.split(',') {
        let trimmed = part.trim();
        if trimmed.is_empty() {
            continue;
        }
        if let Some((a, b)) = trimmed.split_once('-') {
            let start: u32 = a.trim().parse().map_err(|_| MonkCoreError::PdfParseError)?;
            let end: u32 = b.trim().parse().map_err(|_| MonkCoreError::PdfParseError)?;
            if start == 0 || end == 0 || start > end {
                return Err(MonkCoreError::PdfParseError);
            }
            for p in start..=end.min(max_pages) {
                if !out.contains(&p) {
                    out.push(p);
                }
            }
        } else {
            let p: u32 = trimmed.parse().map_err(|_| MonkCoreError::PdfParseError)?;
            if p == 0 || p > max_pages {
                return Err(MonkCoreError::PdfParseError);
            }
            if !out.contains(&p) {
                out.push(p);
            }
        }
    }
    if out.is_empty() {
        return Err(MonkCoreError::PdfParseError);
    }
    Ok(out)
}

fn save_doc_to_bytes(doc: &mut Document) -> Result<Vec<u8>, MonkCoreError> {
    let mut buf = Vec::new();
    doc.save_to(&mut buf).map_err(|_| MonkCoreError::IoFailure)?;
    Ok(buf)
}

fn save_doc_atomic(doc: &mut Document, target: &Path) -> Result<u64, MonkCoreError> {
    let bytes = save_doc_to_bytes(doc)?;
    let len = bytes.len() as u64;
    atomic_write_file(target.to_string_lossy().to_string(), bytes)?;
    Ok(len)
}

pub(crate) fn save_doc_atomic_pub(doc: &mut Document, target: &Path) -> Result<u64, MonkCoreError> {
    save_doc_atomic(doc, target)
}

/// Generates a clean A4 PDF containing lines of Helvetica text (wraps automatically every page).
pub fn create_text_pdf_bytes(title: &str, lines: &[&str]) -> Vec<u8> {
    let mut doc = Document::with_version("1.5");
    let pages_id = doc.new_object_id();
    let font_id = doc.add_object(dictionary! {
        "Type" => "Font",
        "Subtype" => "Type1",
        "BaseFont" => "Helvetica",
    });
    let resources_id = doc.add_object(dictionary! {
        "Font" => dictionary! {
            "F1" => font_id,
        },
    });

    let lines_per_page = 40usize;
    let effective_lines: Vec<String> = if lines.is_empty() {
        vec![String::new()]
    } else {
        lines.iter().map(|s| s.to_string()).collect()
    };

    let mut page_ids = Vec::new();
    for chunk in effective_lines.chunks(lines_per_page) {
        let mut ops = vec![
            Operation::new("BT", vec![]),
            Operation::new("Tf", vec!["F1".into(), 12.into()]),
            Operation::new("Td", vec![54.into(), 788.into()]),
        ];
        for (i, line) in chunk.iter().enumerate() {
            if i > 0 {
                ops.push(Operation::new("Td", vec![0.into(), (-18).into()]));
            }
            ops.push(Operation::new("Tj", vec![Object::string_literal(line.as_str())]));
        }
        ops.push(Operation::new("ET", vec![]));

        let content = Content { operations: ops };
        let encoded = content.encode().unwrap_or_default();
        let content_id = doc.add_object(Stream::new(dictionary! {}, encoded));
        let page_id = doc.add_object(dictionary! {
            "Type" => "Page",
            "Parent" => pages_id,
            "MediaBox" => vec![0.into(), 0.into(), 595.into(), 842.into()],
            "Resources" => resources_id,
            "Contents" => content_id,
        });
        page_ids.push(page_id);
    }

    doc.objects.insert(
        pages_id,
        Object::Dictionary(dictionary! {
            "Type" => "Pages",
            "Kids" => page_ids.iter().copied().map(Object::Reference).collect::<Vec<_>>(),
            "Count" => page_ids.len() as i64,
        }),
    );
    let catalog_id = doc.add_object(dictionary! {
        "Type" => "Catalog",
        "Pages" => pages_id,
    });
    let info_id = doc.add_object(dictionary! {
        "Title" => Object::string_literal(title),
        "Creator" => Object::string_literal("PDF Monk Rust Core"),
        "Producer" => Object::string_literal("PDF Monk (lopdf pure Rust)"),
    });
    doc.trailer.set("Root", catalog_id);
    doc.trailer.set("Info", info_id);
    doc.compress();
    save_doc_to_bytes(&mut doc).unwrap_or_default()
}

/// Atomically writes a new text PDF to `out_path`.
pub fn create_text_pdf_file(title: &str, text: &str, out_path: &Path) -> Result<u64, MonkCoreError> {
    let lines: Vec<&str> = text.lines().collect();
    let bytes = create_text_pdf_bytes(title, &lines);
    let len = bytes.len() as u64;
    atomic_write_file(out_path.to_string_lossy().to_string(), bytes)?;
    Ok(len)
}

/// Merges multiple PDF files in order into `out_path` atomically, preserving pages and creating bookmarks.
pub fn merge_pdf_files(inputs: &[PathBuf], out_path: &Path) -> Result<u32, MonkCoreError> {
    if inputs.is_empty() {
        return Err(MonkCoreError::PdfParseError);
    }
    let mut documents = Vec::with_capacity(inputs.len());
    for path in inputs {
        let doc = Document::load(path).map_err(|_| MonkCoreError::PdfParseError)?;
        documents.push((
            path.file_stem()
                .and_then(|s| s.to_str())
                .unwrap_or("Document")
                .to_string(),
            doc,
        ));
    }

    let mut max_id = 1;
    let mut objects: BTreeMap<ObjectId, Object> = BTreeMap::new();
    let mut pages: BTreeMap<ObjectId, Object> = BTreeMap::new();
    let mut bookmarks: Vec<(String, ObjectId)> = Vec::new();

    for (title, mut doc) in documents {
        doc.renumber_objects_with(max_id);
        max_id = doc.max_id + 1;

        let mut first_page_id: Option<ObjectId> = None;
        for (_, object_id) in doc.get_pages() {
            if let Ok(obj) = doc.get_object(object_id) {
                if first_page_id.is_none() {
                    first_page_id = Some(object_id);
                }
                pages.insert(object_id, obj.clone());
            }
        }
        if let Some(pid) = first_page_id {
            bookmarks.push((title, pid));
        }
        objects.extend(doc.objects);
    }

    let mut merged = Document::with_version("1.5");
    merged.objects = objects;

    // Create a clean merged Pages root + Catalog
    let mut pages_kids = Vec::with_capacity(pages.len());
    let pages_id = (max_id, 0);
    max_id += 1;

    for (pid, mut page_obj) in pages {
        if let Ok(dict) = page_obj.as_dict_mut() {
            dict.set("Parent", pages_id);
        }
        merged.objects.insert(pid, page_obj);
        pages_kids.push(Object::Reference(pid));
    }

    merged.objects.insert(
        pages_id,
        Object::Dictionary(dictionary! {
            "Type" => "Pages",
            "Kids" => pages_kids.clone(),
            "Count" => pages_kids.len() as i64,
        }),
    );

    let catalog_id = (max_id, 0);
    max_id += 1;
    merged.objects.insert(
        catalog_id,
        Object::Dictionary(dictionary! {
            "Type" => "Catalog",
            "Pages" => pages_id,
        }),
    );
    merged.trailer.set("Root", catalog_id);
    merged.max_id = max_id;

    for (title, page_id) in bookmarks {
        let bm = Bookmark::new(title, [0.0, 0.0, 0.0], 0, page_id);
        merged.add_bookmark(bm, None);
    }
    merged.adjust_zero_pages();
    merged.build_outline();
    merged.compress();

    let total = merged.get_pages().len() as u32;
    save_doc_atomic(&mut merged, out_path)?;
    Ok(total)
}

/// Extracts specific 1-based pages (e.g. `"1,3-5"`) from `input` into `out_path`.
pub fn extract_pages_to_file(
    input: &Path,
    page_spec: &str,
    out_path: &Path,
) -> Result<u32, MonkCoreError> {
    let mut doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let total = doc.get_pages().len() as u32;
    let keep = parse_page_ranges(page_spec, total)?;
    let to_delete: Vec<u32> = (1..=total).filter(|p| !keep.contains(p)).collect();
    if !to_delete.is_empty() {
        doc.delete_pages(&to_delete);
    }
    doc.prune_objects();
    doc.compress();
    let remaining = doc.get_pages().len() as u32;
    save_doc_atomic(&mut doc, out_path)?;
    Ok(remaining)
}

/// Deletes specified 1-based pages from `input` and saves atomically to `out_path`.
pub fn delete_pages_to_file(
    input: &Path,
    page_spec: &str,
    out_path: &Path,
) -> Result<u32, MonkCoreError> {
    let mut doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let total = doc.get_pages().len() as u32;
    let drop_pages = parse_page_ranges(page_spec, total)?;
    if drop_pages.len() as u32 >= total {
        return Err(MonkCoreError::PdfParseError);
    }
    doc.delete_pages(&drop_pages);
    doc.prune_objects();
    doc.compress();
    let remaining = doc.get_pages().len() as u32;
    save_doc_atomic(&mut doc, out_path)?;
    Ok(remaining)
}

/// Splits `input` into chunks of `every_n` pages inside `out_dir`, returning created file paths.
pub fn split_pdf_every_n(
    input: &Path,
    every_n: u32,
    out_dir: &Path,
) -> Result<Vec<PathBuf>, MonkCoreError> {
    if every_n == 0 {
        return Err(MonkCoreError::PdfParseError);
    }
    fs::create_dir_all(out_dir).map_err(|_| MonkCoreError::IoFailure)?;
    let doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let total = doc.get_pages().len() as u32;
    let stem = input
        .file_stem()
        .and_then(|s| s.to_str())
        .unwrap_or("split");

    let mut out_files = Vec::new();
    let mut start = 1u32;
    let mut part = 1u32;
    while start <= total {
        let end = (start + every_n - 1).min(total);
        let spec = if start == end {
            format!("{start}")
        } else {
            format!("{start}-{end}")
        };
        let target = out_dir.join(format!("{stem}_part{part:02}_p{start}-{end}.pdf"));
        extract_pages_to_file(input, &spec, &target)?;
        out_files.push(target);
        start = end + 1;
        part += 1;
    }
    Ok(out_files)
}

/// Rotates selected 1-based pages (or all pages when `page_spec` is empty/`"all"`) by `degrees` (multiples of 90).
pub fn rotate_pages_to_file(
    input: &Path,
    page_spec: &str,
    degrees: i64,
    out_path: &Path,
) -> Result<u32, MonkCoreError> {
    let mut doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let pages = doc.get_pages();
    let total = pages.len() as u32;
    let targets = if page_spec.trim().is_empty() || page_spec.trim().eq_ignore_ascii_case("all") {
        (1..=total).collect::<Vec<_>>()
    } else {
        parse_page_ranges(page_spec, total)?
    };
    let delta = degrees.rem_euclid(360);
    let mut updated = 0u32;
    for p in targets {
        if let Some(&page_id) = pages.get(&p) {
            if let Ok(dict) = doc.get_object_mut(page_id).and_then(|o| o.as_dict_mut()) {
                let current = dict.get(b"Rotate").and_then(|o| o.as_i64()).unwrap_or(0);
                dict.set("Rotate", (current + delta).rem_euclid(360));
                updated += 1;
            }
        }
    }
    save_doc_atomic(&mut doc, out_path)?;
    Ok(updated)
}

/// Updates Info dictionary metadata fields and saves atomically to `out_path`.
pub fn set_metadata_to_file(
    input: &Path,
    update: &MetadataUpdate,
    out_path: &Path,
) -> Result<u64, MonkCoreError> {
    let mut doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let info_id = if let Ok(info_ref) = doc.trailer.get(b"Info").and_then(|o| o.as_reference()) {
        info_ref
    } else {
        let id = doc.add_object(dictionary! {});
        doc.trailer.set("Info", id);
        id
    };
    if let Ok(dict) = doc.get_object_mut(info_id).and_then(|o| o.as_dict_mut()) {
        if let Some(ref v) = update.title {
            dict.set("Title", Object::string_literal(v.as_str()));
        }
        if let Some(ref v) = update.author {
            dict.set("Author", Object::string_literal(v.as_str()));
        }
        if let Some(ref v) = update.subject {
            dict.set("Subject", Object::string_literal(v.as_str()));
        }
        if let Some(ref v) = update.keywords {
            dict.set("Keywords", Object::string_literal(v.as_str()));
        }
        if let Some(ref v) = update.creator {
            dict.set("Creator", Object::string_literal(v.as_str()));
        }
        if let Some(ref v) = update.producer {
            dict.set("Producer", Object::string_literal(v.as_str()));
        }
    }
    save_doc_atomic(&mut doc, out_path)
}

/// Optimizes a PDF by pruning unreferenced objects and re-compressing streams. Returns `(old_bytes, new_bytes)`.
pub fn optimize_pdf_file(input: &Path, out_path: &Path) -> Result<(u64, u64), MonkCoreError> {
    let old_size = fs::metadata(input).map_err(|_| MonkCoreError::IoFailure)?.len();
    let mut doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    doc.prune_objects();
    doc.delete_zero_length_streams();
    doc.compress();
    let new_size = save_doc_atomic(&mut doc, out_path)?;
    Ok((old_size, new_size))
}

/// Extracts plain text for each page (0-based index order) using pure-Rust `lopdf::Document::extract_text`.
pub fn extract_text_pages(input: &Path) -> Result<Vec<String>, MonkCoreError> {
    let doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let pages = doc.get_pages();
    let mut out = Vec::with_capacity(pages.len());
    for page_num in pages.keys() {
        let text = doc.extract_text(&[*page_num]).unwrap_or_default();
        out.push(text);
    }
    Ok(out)
}

/// Searches every page in a PDF using normalized case-insensitive matching by default.
pub fn search_pdf_file(
    input: &Path,
    query: &str,
    case_sensitive: bool,
    whole_words: bool,
) -> Result<Vec<PdfPageSearchResult>, MonkCoreError> {
    let pages = extract_text_pages(input)?;
    let mut results = Vec::new();
    for (idx, text) in pages.into_iter().enumerate() {
        let spans = search_text_normalized(text.clone(), query.to_string(), case_sensitive, whole_words);
        if !spans.is_empty() {
            let first = &spans[0];
            let chars: Vec<char> = text.chars().collect();
            let s = (first.start_char as usize).saturating_sub(32);
            let e = ((first.end_char as usize) + 48).min(chars.len());
            let snippet = chars[s..e]
                .iter()
                .collect::<String>()
                .split_whitespace()
                .collect::<Vec<_>>()
                .join(" ");
            results.push(PdfPageSearchResult {
                page_index: idx as u32,
                spans,
                snippet,
            });
        }
    }
    Ok(results)
}

/// Lists embedded AcroForm fields (`name`, `field_type`, `value`).
pub fn list_form_fields(input: &Path) -> Result<Vec<PdfFormFieldInfo>, MonkCoreError> {
    let doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let mut fields_out = Vec::new();
    let Ok(catalog) = doc.catalog() else {
        return Ok(fields_out);
    };
    let Ok(acro) = catalog.get(b"AcroForm") else {
        return Ok(fields_out);
    };
    let Ok((_, Object::Dictionary(acro_dict))) = doc.dereference(acro) else {
        return Ok(fields_out);
    };
    let Ok(fields_obj) = acro_dict.get(b"Fields") else {
        return Ok(fields_out);
    };
    let Ok((_, Object::Array(arr))) = doc.dereference(fields_obj) else {
        return Ok(fields_out);
    };

    for item in arr {
        if let Ok((_, Object::Dictionary(fd))) = doc.dereference(item) {
            let name = fd
                .get(b"T")
                .ok()
                .map(|o| read_string(&doc, o))
                .unwrap_or_else(|| "(Unnamed)".to_string());
            let field_type = fd
                .get(b"FT")
                .ok()
                .map(|o| read_string(&doc, o))
                .unwrap_or_else(|| "Field".to_string());
            let value = fd
                .get(b"V")
                .ok()
                .map(|o| read_string(&doc, o))
                .unwrap_or_default();
            fields_out.push(PdfFormFieldInfo {
                name,
                field_type,
                value,
            });
        }
    }
    Ok(fields_out)
}

/// Extracts top-level embedded outline bookmarks mapped to 0-based page indices.
pub fn extract_outline(input: &Path) -> Result<Vec<PdfOutlineEntry>, MonkCoreError> {
    let doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let mut out = Vec::new();
    let pages = doc.get_pages();
    let id_to_index: BTreeMap<ObjectId, u32> = pages
        .into_iter()
        .enumerate()
        .map(|(idx, (_, oid))| (oid, idx as u32))
        .collect();

    let Ok(catalog) = doc.catalog() else {
        return Ok(out);
    };
    let Ok(outlines_obj) = catalog.get(b"Outlines") else {
        return Ok(out);
    };
    let Ok((_, Object::Dictionary(outlines_dict))) = doc.dereference(outlines_obj) else {
        return Ok(out);
    };
    let mut cur_opt = outlines_dict.get(b"First").ok().cloned();
    let mut guard = 0usize;
    while let Some(cur) = cur_opt {
        if guard > 512 {
            break;
        }
        guard += 1;
        let Ok((_, Object::Dictionary(item_dict))) = doc.dereference(&cur) else {
            break;
        };
        let title = item_dict
            .get(b"Title")
            .ok()
            .map(|o| read_string(&doc, o))
            .unwrap_or_else(|| "Untitled".to_string());
        let mut page_index = 0u32;
        let dest_obj = item_dict.get(b"Dest").ok().or_else(|| {
            item_dict
                .get(b"A")
                .ok()
                .and_then(|a| doc.dereference(a).ok().map(|(_, o)| o))
                .and_then(|o| o.as_dict().ok())
                .and_then(|ad| {
                    let is_goto = ad
                        .get(b"S")
                        .ok()
                        .and_then(|s| s.as_name().ok())
                        .map(|n| n == b"GoTo")
                        .unwrap_or(false);
                    if is_goto {
                        ad.get(b"D").ok()
                    } else {
                        None
                    }
                })
        });
        if let Some(dest) = dest_obj {
            if let Ok((_, Object::Array(arr))) = doc.dereference(dest) {
                if let Some(Object::Reference(pid)) = arr.first() {
                    if let Some(&idx) = id_to_index.get(pid) {
                        page_index = idx;
                    }
                }
            }
        }
        out.push(PdfOutlineEntry { title, page_index });
        cur_opt = item_dict.get(b"Next").ok().cloned();
    }
    Ok(out)
}

fn read_string(doc: &Document, obj: &Object) -> String {
    match doc.dereference(obj).map(|(_, o)| o).unwrap_or(obj) {
        Object::String(bytes, _) => String::from_utf8_lossy(bytes).trim().to_string(),
        Object::Name(bytes) => String::from_utf8_lossy(bytes).trim().to_string(),
        _ => String::new(),
    }
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct HeaderFooterSpec {
    #[serde(default = "default_true")]
    pub header_enabled: bool,
    #[serde(default)]
    pub header_text: String,
    #[serde(default = "default_left")]
    pub header_alignment: String,
    #[serde(default)]
    pub show_header_divider: bool,
    #[serde(default)]
    pub footer_enabled: bool,
    #[serde(default)]
    pub footer_text: String,
    #[serde(default = "default_left")]
    pub footer_alignment: String,
    #[serde(default)]
    pub show_footer_divider: bool,
    #[serde(default = "default_true")]
    pub page_numbers_enabled: bool,
    #[serde(default = "default_bottom_center")]
    pub number_position: String,
    #[serde(default = "default_page_x_of_y")]
    pub number_format: String,
    #[serde(default = "default_one")]
    pub start_number: u32,
    #[serde(default)]
    pub skip_first_page: bool,
    #[serde(default = "default_font_size")]
    pub font_size_pt: f32,
    #[serde(default = "default_margin")]
    pub margin_pt: f32,
    #[serde(default = "default_body_rgb")]
    pub color_rgb: [f32; 3],
    #[serde(default = "default_accent_rgb")]
    pub accent_rgb: [f32; 3],
}

fn default_true() -> bool { true }
fn default_one() -> u32 { 1 }
fn default_font_size() -> f32 { 10.0 }
fn default_margin() -> f32 { 24.0 }
fn default_left() -> String { "LEFT".to_string() }
fn default_bottom_center() -> String { "BOTTOM_CENTER".to_string() }
fn default_page_x_of_y() -> String { "PAGE_X_OF_Y".to_string() }
fn default_body_rgb() -> [f32; 3] { [0.28, 0.22, 0.18] }
fn default_accent_rgb() -> [f32; 3] { [0.85, 0.33, 0.06] }

fn approx_helvetica_width(text: &str, size: f32) -> f32 {
    text.chars()
        .map(|c| match c {
            'i' | 'l' | 'I' | '.' | ',' | ':' | ';' | '!' | ' ' => 0.28,
            'm' | 'w' | 'M' | 'W' => 0.80,
            'A'..='Z' => 0.65,
            _ => 0.52,
        })
        .sum::<f32>()
        * size
}

fn format_page_label(fmt: &str, num: u32, total: u32) -> String {
    match fmt.to_ascii_uppercase().as_str() {
        "X_SLASH_Y" => format!("{num} / {total}"),
        "PAGE_X" => format!("Page {num}"),
        "X_ONLY" => format!("{num}"),
        _ => format!("Page {num} of {total}"),
    }
}

fn resolve_band_tokens(raw: &str, base_name: &str, page_num: u32, total: u32) -> String {
    raw.replace("{file}", base_name)
        .replace("{FILE}", base_name)
        .replace("{page}", &page_num.to_string())
        .replace("{PAGE}", &page_num.to_string())
        .replace("{total}", &total.to_string())
        .replace("{TOTAL}", &total.to_string())
        .chars()
        .filter(|c| c.is_ascii() && !c.is_ascii_control())
        .collect()
}

fn page_media_box(doc: &Document, page_id: ObjectId) -> (f32, f32) {
    let to_f32 = |o: &Object| -> Option<f32> {
        match o {
            Object::Real(v) => Some(*v),
            Object::Integer(v) => Some(*v as f32),
            _ => None,
        }
    };
    if let Ok(dict) = doc.get_object(page_id).and_then(|o| o.as_dict()) {
        if let Ok(mb) = dict.get(b"MediaBox").and_then(|o| o.as_array()) {
            if mb.len() == 4 {
                let x0 = to_f32(&mb[0]).unwrap_or(0.0);
                let y0 = to_f32(&mb[1]).unwrap_or(0.0);
                let x1 = to_f32(&mb[2]).unwrap_or(595.0);
                let y1 = to_f32(&mb[3]).unwrap_or(842.0);
                return ((x1 - x0).abs().max(100.0), (y1 - y0).abs().max(100.0));
            }
        }
    }
    (595.0, 842.0)
}

fn aligned_x(align: &str, width: f32, text_w: f32, margin: f32) -> f32 {
    match align.to_ascii_uppercase().as_str() {
        "CENTER" => (width - text_w) / 2.0,
        "RIGHT" => (width - text_w - margin).max(margin),
        _ => margin,
    }
}

/// Pure-Rust Header, Footer, hairline divider, and Page Number stamper (`lopdf`).
/// Uses atomic temp-file + fsync + rename save so the target PDF is never corrupted.
pub fn stamp_header_footer_and_numbers(
    input: &Path,
    output: &Path,
    spec: &HeaderFooterSpec,
) -> Result<u32, MonkCoreError> {
    let mut doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let pages: Vec<(u32, ObjectId)> = doc.get_pages().into_iter().collect();
    let total = pages.len() as u32;
    let start_num = spec.start_number.max(1);
    let font_size = spec.font_size_pt.clamp(6.0, 20.0);
    let band_size = (font_size - 0.5).clamp(6.0, 18.0);
    let margin = spec.margin_pt.clamp(12.0, 72.0);
    let displayed_total = if spec.skip_first_page {
        start_num + total.saturating_sub(2)
    } else {
        start_num + total.saturating_sub(1)
    };
    let base_name = input
        .file_stem()
        .and_then(|s| s.to_str())
        .unwrap_or("Document");

    let font_id = doc.add_object(dictionary! {
        "Type" => "Font",
        "Subtype" => "Type1",
        "BaseFont" => "Helvetica",
    });

    let mut stamped = 0u32;
    for (idx, (_pnum, page_id)) in pages.iter().enumerate() {
        if spec.skip_first_page && idx == 0 {
            continue;
        }
        stamped += 1;
        let page_num = start_num + if spec.skip_first_page { (idx - 1) as u32 } else { idx as u32 };
        let (pw, ph) = page_media_box(&doc, *page_id);
        let mut ops: Vec<Operation> = vec![Operation::new("q", vec![])];

        if spec.header_enabled && spec.show_header_divider && !spec.header_text.trim().is_empty() {
            let line_y = ph - margin - 6.0;
            ops.push(Operation::new("RG", vec![0.75.into(), 0.70.into(), 0.66.into()]));
            ops.push(Operation::new("w", vec![0.6.into()]));
            ops.push(Operation::new("m", vec![margin.into(), line_y.into()]));
            ops.push(Operation::new("l", vec![(pw - margin).into(), line_y.into()]));
            ops.push(Operation::new("S", vec![]));
        }

        if spec.footer_enabled && spec.show_footer_divider && !spec.footer_text.trim().is_empty() {
            let line_y = margin + band_size + 4.0;
            ops.push(Operation::new("RG", vec![0.75.into(), 0.70.into(), 0.66.into()]));
            ops.push(Operation::new("w", vec![0.6.into()]));
            ops.push(Operation::new("m", vec![margin.into(), line_y.into()]));
            ops.push(Operation::new("l", vec![(pw - margin).into(), line_y.into()]));
            ops.push(Operation::new("S", vec![]));
        }

        if spec.header_enabled && !spec.header_text.trim().is_empty() {
            let text = resolve_band_tokens(spec.header_text.trim(), base_name, page_num, displayed_total);
            if !text.is_empty() {
                let tw = approx_helvetica_width(&text, band_size);
                let x = aligned_x(&spec.header_alignment, pw, tw, margin);
                let [r, g, b] = spec.accent_rgb;
                ops.push(Operation::new("BT", vec![]));
                ops.push(Operation::new("Tf", vec!["FMonkHF".into(), band_size.into()]));
                ops.push(Operation::new("rg", vec![r.into(), g.into(), b.into()]));
                ops.push(Operation::new("Td", vec![x.into(), (ph - margin).into()]));
                ops.push(Operation::new("Tj", vec![Object::string_literal(text.as_str())]));
                ops.push(Operation::new("ET", vec![]));
            }
        }

        if spec.footer_enabled && !spec.footer_text.trim().is_empty() {
            let text = resolve_band_tokens(spec.footer_text.trim(), base_name, page_num, displayed_total);
            if !text.is_empty() {
                let tw = approx_helvetica_width(&text, band_size);
                let x = aligned_x(&spec.footer_alignment, pw, tw, margin);
                let [r, g, b] = spec.color_rgb;
                ops.push(Operation::new("BT", vec![]));
                ops.push(Operation::new("Tf", vec!["FMonkHF".into(), band_size.into()]));
                ops.push(Operation::new("rg", vec![r.into(), g.into(), b.into()]));
                ops.push(Operation::new("Td", vec![x.into(), margin.into()]));
                ops.push(Operation::new("Tj", vec![Object::string_literal(text.as_str())]));
                ops.push(Operation::new("ET", vec![]));
            }
        }

        if spec.page_numbers_enabled {
            let label = format_page_label(&spec.number_format, page_num, displayed_total);
            let lw = approx_helvetica_width(&label, font_size);
            let (px, py) = match spec.number_position.to_ascii_uppercase().as_str() {
                "TOP_LEFT" => (margin, ph - margin),
                "TOP_CENTER" => ((pw - lw) / 2.0, ph - margin),
                "TOP_RIGHT" => ((pw - lw - margin).max(margin), ph - margin),
                "BOTTOM_LEFT" => (margin, margin),
                "BOTTOM_RIGHT" => ((pw - lw - margin).max(margin), margin),
                _ => ((pw - lw) / 2.0, margin),
            };
            let [r, g, b] = spec.color_rgb;
            ops.push(Operation::new("BT", vec![]));
            ops.push(Operation::new("Tf", vec!["FMonkHF".into(), font_size.into()]));
            ops.push(Operation::new("rg", vec![r.into(), g.into(), b.into()]));
            ops.push(Operation::new("Td", vec![px.into(), py.into()]));
            ops.push(Operation::new("Tj", vec![Object::string_literal(label.as_str())]));
            ops.push(Operation::new("ET", vec![]));
        }

        ops.push(Operation::new("Q", vec![]));
        let stream_id = doc.add_object(Stream::new(
            dictionary! {},
            Content { operations: ops }.encode().unwrap_or_default(),
        ));

        // Attach /FMonkHF font to page Resources safely (preserving existing fonts)
        let res_id_opt = doc
            .get_object(*page_id)
            .ok()
            .and_then(|o| o.as_dict().ok())
            .and_then(|d| d.get(b"Resources").ok())
            .and_then(|r| r.as_reference().ok());

        if let Some(res_id) = res_id_opt {
            let mut font_dict = doc
                .get_object(res_id)
                .ok()
                .and_then(|o| o.as_dict().ok())
                .and_then(|d| d.get(b"Font").ok())
                .and_then(|f| doc.dereference(f).ok().map(|(_, o)| o.clone()))
                .and_then(|o| o.as_dict().ok().cloned())
                .unwrap_or_else(lopdf::Dictionary::new);
            font_dict.set("FMonkHF", Object::Reference(font_id));
            if let Ok(res_dict) = doc.get_object_mut(res_id).and_then(|o| o.as_dict_mut()) {
                res_dict.set("Font", Object::Dictionary(font_dict));
            }
        } else if let Ok(pdict) = doc.get_object_mut(*page_id).and_then(|o| o.as_dict_mut()) {
            let mut res_dict = pdict
                .get(b"Resources")
                .ok()
                .and_then(|o| o.as_dict().ok())
                .cloned()
                .unwrap_or_else(lopdf::Dictionary::new);
            let mut font_dict = res_dict
                .get(b"Font")
                .ok()
                .and_then(|o| o.as_dict().ok())
                .cloned()
                .unwrap_or_else(lopdf::Dictionary::new);
            font_dict.set("FMonkHF", Object::Reference(font_id));
            res_dict.set("Font", Object::Dictionary(font_dict));
            pdict.set("Resources", Object::Dictionary(res_dict));
        }

        // Append overlay stream to page /Contents
        if let Ok(pdict) = doc.get_object_mut(*page_id).and_then(|o| o.as_dict_mut()) {
            let new_contents = match pdict.get(b"Contents").ok().cloned() {
                Some(Object::Array(mut arr)) => {
                    arr.push(Object::Reference(stream_id));
                    Object::Array(arr)
                }
                Some(existing) => Object::Array(vec![existing, Object::Reference(stream_id)]),
                None => Object::Reference(stream_id),
            };
            pdict.set("Contents", new_contents);
        }
    }

    doc.compress();
    save_doc_atomic(&mut doc, output)?;
    Ok(stamped)
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct WatermarkSpec {
    pub text: String,
    #[serde(default = "default_wm_opacity")]
    pub opacity: f32,
    #[serde(default = "default_wm_font_size")]
    pub font_size_pt: f32,
    #[serde(default = "default_wm_rotation")]
    pub rotation_deg: f32,
    #[serde(default = "default_wm_color")]
    pub color_rgb: [f32; 3],
}

fn default_wm_opacity() -> f32 {
    0.22
}
fn default_wm_font_size() -> f32 {
    48.0
}
fn default_wm_rotation() -> f32 {
    42.0
}
fn default_wm_color() -> [f32; 3] {
    [0.85, 0.33, 0.06]
}

fn escape_pdf_literal(s: &str) -> String {
    let mut out = String::with_capacity(s.len());
    for ch in s.chars() {
        let safe = if ch.is_ascii() && (ch as u32) >= 32 { ch } else { ' ' };
        match safe {
            '\\' => out.push_str("\\\\"),
            '(' => out.push_str("\\("),
            ')' => out.push_str("\\)"),
            c => out.push(c),
        }
    }
    out
}

/// Stamps a rotated, semi-transparent text watermark across every page using pure-Rust `lopdf`.
pub fn stamp_watermark_to_file(
    input: &Path,
    output: &Path,
    spec: &WatermarkSpec,
) -> Result<u32, MonkCoreError> {
    let text = spec.text.trim();
    if text.is_empty() {
        return Err(MonkCoreError::PdfParseError);
    }
    let mut doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let pages: Vec<(u32, ObjectId)> = doc.get_pages().into_iter().collect();
    if pages.is_empty() {
        return Err(MonkCoreError::PdfParseError);
    }

    let font_id = doc.add_object(dictionary! {
        "Type" => "Font",
        "Subtype" => "Type1",
        "BaseFont" => "Helvetica-Bold",
    });
    let alpha = spec.opacity.clamp(0.05, 1.0);
    let gs_id = doc.add_object(dictionary! {
        "Type" => "ExtGState",
        "ca" => alpha,
        "CA" => alpha,
    });

    let font_size = spec.font_size_pt.clamp(12.0, 140.0);
    let angle_rad = spec.rotation_deg.to_radians();
    let cos_a = angle_rad.cos();
    let sin_a = angle_rad.sin();
    let [r, g, b] = [
        spec.color_rgb[0].clamp(0.0, 1.0),
        spec.color_rgb[1].clamp(0.0, 1.0),
        spec.color_rgb[2].clamp(0.0, 1.0),
    ];
    let escaped = escape_pdf_literal(text);
    let approx_width = (text.chars().count() as f32) * font_size * 0.54;

    let mut stamped = 0u32;
    for (_, page_id) in pages {
        stamped += 1;
        let (pw, ph) = {
            let mut w = 595.0f32;
            let mut h = 842.0f32;
            if let Ok(pdict) = doc.get_object(page_id).and_then(|o| o.as_dict()) {
                if let Ok(mb) = pdict.get(b"MediaBox").and_then(|o| {
                    doc.dereference(o)
                        .and_then(|(_, inner)| inner.as_array().map_err(|_| lopdf::Error::Type))
                }) {
                    if mb.len() == 4 {
                        let x0 = mb[0].as_float().or_else(|_| mb[0].as_i64().map(|v| v as f32)).unwrap_or(0.0);
                        let y0 = mb[1].as_float().or_else(|_| mb[1].as_i64().map(|v| v as f32)).unwrap_or(0.0);
                        let x1 = mb[2].as_float().or_else(|_| mb[2].as_i64().map(|v| v as f32)).unwrap_or(595.0);
                        let y1 = mb[3].as_float().or_else(|_| mb[3].as_i64().map(|v| v as f32)).unwrap_or(842.0);
                        w = (x1 - x0).abs().max(100.0);
                        h = (y1 - y0).abs().max(100.0);
                    }
                }
            }
            (w, h)
        };

        let tx = (pw * 0.5) - (approx_width * 0.5 * cos_a) + (font_size * 0.25 * sin_a);
        let ty = (ph * 0.5) - (approx_width * 0.5 * sin_a) - (font_size * 0.25 * cos_a);

        let stream_str = format!(
            "q\n/GSMonkWM gs\n{r:.3} {g:.3} {b:.3} rg\nBT\n/FMonkWM {font_size:.2} Tf\n{cos_a:.4} {sin_a:.4} {nsin:.4} {cos_a:.4} {tx:.2} {ty:.2} Tm\n({escaped}) Tj\nET\nQ\n",
            nsin = -sin_a
        );
        let stream_id = doc.add_object(Stream::new(dictionary! {}, stream_str.into_bytes()));

        let res_id_opt = doc
            .get_object(page_id)
            .ok()
            .and_then(|o| o.as_dict().ok())
            .and_then(|d| d.get(b"Resources").ok())
            .and_then(|r| r.as_reference().ok());

        if let Some(res_id) = res_id_opt {
            let mut font_dict = doc
                .get_object(res_id)
                .ok()
                .and_then(|o| o.as_dict().ok())
                .and_then(|d| d.get(b"Font").ok())
                .and_then(|f| doc.dereference(f).ok().map(|(_, o)| o.clone()))
                .and_then(|o| o.as_dict().ok().cloned())
                .unwrap_or_else(lopdf::Dictionary::new);
            font_dict.set("FMonkWM", Object::Reference(font_id));

            let mut gs_dict = doc
                .get_object(res_id)
                .ok()
                .and_then(|o| o.as_dict().ok())
                .and_then(|d| d.get(b"ExtGState").ok())
                .and_then(|f| doc.dereference(f).ok().map(|(_, o)| o.clone()))
                .and_then(|o| o.as_dict().ok().cloned())
                .unwrap_or_else(lopdf::Dictionary::new);
            gs_dict.set("GSMonkWM", Object::Reference(gs_id));

            if let Ok(res_dict) = doc.get_object_mut(res_id).and_then(|o| o.as_dict_mut()) {
                res_dict.set("Font", Object::Dictionary(font_dict));
                res_dict.set("ExtGState", Object::Dictionary(gs_dict));
            }
        } else if let Ok(pdict) = doc.get_object_mut(page_id).and_then(|o| o.as_dict_mut()) {
            let mut res_dict = pdict
                .get(b"Resources")
                .ok()
                .and_then(|o| o.as_dict().ok())
                .cloned()
                .unwrap_or_else(lopdf::Dictionary::new);
            let mut font_dict = res_dict
                .get(b"Font")
                .ok()
                .and_then(|o| o.as_dict().ok())
                .cloned()
                .unwrap_or_else(lopdf::Dictionary::new);
            font_dict.set("FMonkWM", Object::Reference(font_id));
            let mut gs_dict = res_dict
                .get(b"ExtGState")
                .ok()
                .and_then(|o| o.as_dict().ok())
                .cloned()
                .unwrap_or_else(lopdf::Dictionary::new);
            gs_dict.set("GSMonkWM", Object::Reference(gs_id));
            res_dict.set("Font", Object::Dictionary(font_dict));
            res_dict.set("ExtGState", Object::Dictionary(gs_dict));
            pdict.set("Resources", Object::Dictionary(res_dict));
        }

        if let Ok(pdict) = doc.get_object_mut(page_id).and_then(|o| o.as_dict_mut()) {
            let new_contents = match pdict.get(b"Contents").ok().cloned() {
                Some(Object::Array(mut arr)) => {
                    arr.push(Object::Reference(stream_id));
                    Object::Array(arr)
                }
                Some(existing) => Object::Array(vec![existing, Object::Reference(stream_id)]),
                None => Object::Reference(stream_id),
            };
            pdict.set("Contents", new_contents);
        }
    }

    doc.compress();
    save_doc_atomic(&mut doc, output)?;
    Ok(stamped)
}

/// Reorders, duplicates, deletes, or rotates pages according to `order_1based` and optional `rotations_deg`.
pub fn organize_pages_to_file(
    input: &Path,
    output: &Path,
    order_1based: &[u32],
    rotations_deg: &[i64],
) -> Result<u32, MonkCoreError> {
    if order_1based.is_empty() {
        return Err(MonkCoreError::PdfParseError);
    }
    let mut doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let pages_map = doc.get_pages();
    let max_pages = pages_map.len() as u32;
    if max_pages == 0 {
        return Err(MonkCoreError::PdfParseError);
    }

    let pages_id = doc
        .catalog()
        .and_then(|c| c.get(b"Pages"))
        .and_then(|o| o.as_reference())
        .map_err(|_| MonkCoreError::PdfParseError)?;

    let mut kids = Vec::with_capacity(order_1based.len());
    for (idx, &pnum) in order_1based.iter().enumerate() {
        if pnum == 0 || pnum > max_pages {
            return Err(MonkCoreError::PdfParseError);
        }
        let src_id = *pages_map.get(&pnum).ok_or(MonkCoreError::PdfParseError)?;
        let mut cloned_obj = doc.get_object(src_id).map_err(|_| MonkCoreError::PdfParseError)?.clone();
        let rot = rotations_deg.get(idx).copied().unwrap_or(0);
        if let Ok(dict) = cloned_obj.as_dict_mut() {
            dict.set("Parent", Object::Reference(pages_id));
            if rot != 0 {
                let prev = dict.get(b"Rotate").and_then(|o| o.as_i64()).unwrap_or(0);
                let next = (prev + rot).rem_euclid(360);
                dict.set("Rotate", Object::Integer(next));
            }
        }
        let new_page_id = doc.add_object(cloned_obj);
        kids.push(Object::Reference(new_page_id));
    }

    if let Ok(pages_dict) = doc.get_object_mut(pages_id).and_then(|o| o.as_dict_mut()) {
        pages_dict.set("Kids", Object::Array(kids.clone()));
        pages_dict.set("Count", Object::Integer(kids.len() as i64));
    }

    doc.prune_objects();
    doc.compress();
    save_doc_atomic(&mut doc, output)?;
    Ok(kids.len() as u32)
}

/// Pure-Rust PDF page cropper using normalized top-down fractions (`0.0..=1.0`).
/// Pass `target_page_0based < 0` to crop all pages, or a 0-based page index for a single page.
/// Returns the number of cropped pages.
pub fn crop_pages_to_file(
    input: &Path,
    output: &Path,
    left: f32,
    top: f32,
    right: f32,
    bottom: f32,
    target_page_0based: i32,
) -> Result<u32, MonkCoreError> {
    let l = left.clamp(0.0, 0.48);
    let t = top.clamp(0.0, 0.48);
    let r = right.clamp((l + 0.10).min(1.0), 1.0);
    let b = bottom.clamp((t + 0.10).min(1.0), 1.0);

    let mut doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let pages = doc.get_pages();
    let total = pages.len();
    if total == 0 {
        return Err(MonkCoreError::PdfParseError);
    }

    let num_val = |o: &Object| -> Option<f32> {
        match o {
            Object::Real(v) => Some(*v),
            Object::Integer(v) => Some(*v as f32),
            _ => None,
        }
    };

    let mut cropped = 0u32;
    for (idx0, (_page_num, page_id)) in pages.into_iter().enumerate() {
        if target_page_0based >= 0 && idx0 != target_page_0based as usize {
            continue;
        }
        let box_rect: [f32; 4] = doc
            .get_object(page_id)
            .ok()
            .and_then(|o| o.as_dict().ok())
            .and_then(|dict| {
                dict.get(b"CropBox")
                    .or_else(|_| dict.get(b"MediaBox"))
                    .ok()
                    .and_then(|o| o.as_array().ok())
                    .and_then(|arr| {
                        if arr.len() == 4 {
                            Some([
                                num_val(&arr[0]).unwrap_or(0.0),
                                num_val(&arr[1]).unwrap_or(0.0),
                                num_val(&arr[2]).unwrap_or(595.0),
                                num_val(&arr[3]).unwrap_or(842.0),
                            ])
                        } else {
                            None
                        }
                    })
            })
            .unwrap_or([0.0, 0.0, 595.0, 842.0]);

        let x0_base = box_rect[0];
        let y0_base = box_rect[1];
        let x1_base = box_rect[2];
        let y1_base = box_rect[3];
        let w = (x1_base - x0_base).abs().max(1.0);
        let h = (y1_base - y0_base).abs().max(1.0);

        let new_x0 = x0_base + w * l;
        let new_x1 = (x0_base + w * r).max(new_x0 + 10.0);
        // PDF Y-axis runs bottom-up while UI crop fractions run top-down.
        let new_y_top = y1_base - h * t;
        let new_y_bot = (y1_base - h * b).min(new_y_top - 10.0);

        if let Ok(dict) = doc.get_object_mut(page_id).and_then(|o| o.as_dict_mut()) {
            dict.set(
                "CropBox",
                Object::Array(vec![
                    Object::Real(new_x0),
                    Object::Real(new_y_bot),
                    Object::Real(new_x1),
                    Object::Real(new_y_top),
                ]),
            );
            cropped += 1;
        }
    }

    save_doc_atomic(&mut doc, output)?;
    Ok(cropped)
}

/// Pure-Rust two-stage retention cleanup for `/storage/emulated/0/PDF MONK`:
/// 1. PDFs in `recent_dir` older than `recent_max_age_ms` (default 30d) move to `trash_dir`.
/// 2. PDFs in `trash_dir` older than `trash_max_age_ms` (default 10d) are permanently deleted.
/// Returns `(moved_to_trash, purged_from_trash)`.
pub fn maintain_recent_and_trash(
    recent_dir: &Path,
    trash_dir: &Path,
    now_ms: u64,
    recent_max_age_ms: u64,
    trash_max_age_ms: u64,
) -> (u32, u32) {
    let mut moved = 0u32;
    let mut purged = 0u32;

    let file_mtime_ms = |p: &Path| -> Option<u64> {
        let m = fs::metadata(p).ok()?.modified().ok()?;
        let dur = m.duration_since(std::time::UNIX_EPOCH).ok()?;
        Some(dur.as_millis() as u64)
    };

    let is_pdf = |p: &Path| -> bool {
        p.is_file()
            && p.extension()
                .and_then(|e| e.to_str())
                .map(|e| e.eq_ignore_ascii_case("pdf"))
                .unwrap_or(false)
    };

    if recent_dir.is_dir() {
        let _ = fs::create_dir_all(trash_dir);
        let cutoff = now_ms.saturating_sub(recent_max_age_ms);
        if let Ok(entries) = fs::read_dir(recent_dir) {
            for entry in entries.flatten() {
                let path = entry.path();
                if !is_pdf(&path) {
                    continue;
                }
                if let Some(mtime) = file_mtime_ms(&path) {
                    if mtime < cutoff {
                        let file_name = path
                            .file_name()
                            .and_then(|s| s.to_str())
                            .unwrap_or("expired.pdf");
                        let mut dest = trash_dir.join(file_name);
                        let mut idx = 1u32;
                        while dest.exists() {
                            let stem = Path::new(file_name)
                                .file_stem()
                                .and_then(|s| s.to_str())
                                .unwrap_or("expired");
                            dest = trash_dir.join(format!("{stem}_{idx}.pdf"));
                            idx += 1;
                        }
                        let ok = fs::rename(&path, &dest).is_ok()
                            || (fs::copy(&path, &dest).is_ok() && fs::remove_file(&path).is_ok());
                        if ok {
                            if let Ok(f) = fs::OpenOptions::new().write(true).open(&dest) {
                                let ts = std::time::UNIX_EPOCH + std::time::Duration::from_millis(now_ms);
                                let _ = f.set_modified(ts);
                            }
                            moved += 1;
                        }
                    }
                }
            }
        }
    }

    if trash_dir.is_dir() {
        let cutoff = now_ms.saturating_sub(trash_max_age_ms);
        if let Ok(entries) = fs::read_dir(trash_dir) {
            for entry in entries.flatten() {
                let path = entry.path();
                if !is_pdf(&path) {
                    continue;
                }
                if let Some(mtime) = file_mtime_ms(&path) {
                    if mtime < cutoff && fs::remove_file(&path).is_ok() {
                        purged += 1;
                    }
                }
            }
        }
    }

    (moved, purged)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn create_merge_extract_rotate_and_search_roundtrip() {
        let dir = std::env::temp_dir().join(format!("monk_ops_{}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        fs::create_dir_all(&dir).unwrap();

        let a = dir.join("a.pdf");
        let b = dir.join("b.pdf");
        let merged = dir.join("merged.pdf");
        let extracted = dir.join("extracted.pdf");
        let rotated = dir.join("rotated.pdf");
        let optimized = dir.join("optimized.pdf");

        create_text_pdf_file("Doc A", "Hello PDF Monk\nRust engine active", &a).unwrap();
        create_text_pdf_file("Doc B", "Second document invoice total due", &b).unwrap();

        assert_eq!(merge_pdf_files(&[a.clone(), b.clone()], &merged).unwrap(), 2);
        let hits = search_pdf_file(&merged, "rust engine", false, false).unwrap();
        assert_eq!(hits.len(), 1);
        assert_eq!(hits[0].page_index, 0);

        let inv_hits = search_pdf_file(&merged, "INVOICE", false, true).unwrap();
        assert_eq!(inv_hits.len(), 1);
        assert_eq!(inv_hits[0].page_index, 1);

        assert_eq!(extract_pages_to_file(&merged, "2", &extracted).unwrap(), 1);
        assert_eq!(rotate_pages_to_file(&extracted, "all", 90, &rotated).unwrap(), 1);
        let (_, new_sz) = optimize_pdf_file(&rotated, &optimized).unwrap();
        assert!(new_sz > 0);

        let parts = split_pdf_every_n(&merged, 1, &dir.join("parts")).unwrap();
        assert_eq!(parts.len(), 2);

        set_metadata_to_file(
            &merged,
            &MetadataUpdate {
                title: Some("Merged Title".to_string()),
                author: Some("Rust Author".to_string()),
                ..Default::default()
            },
            &merged,
        )
        .unwrap();
        let details = crate::inspect_pdf_bytes(fs::read(&merged).unwrap()).unwrap();
        assert_eq!(details.title, "Merged Title");
        assert_eq!(details.author, "Rust Author");

        let _ = fs::remove_dir_all(&dir);
    }

    #[test]
    fn stamp_header_footer_adds_header_footer_skip_cover_and_numbers() {
        let dir = std::env::temp_dir().join(format!("monk_hf_{}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        fs::create_dir_all(&dir).unwrap();

        let p1 = dir.join("p1.pdf");
        let p2 = dir.join("p2.pdf");
        let p3 = dir.join("p3.pdf");
        let src = dir.join("src.pdf");
        let out = dir.join("out.pdf");

        create_text_pdf_file("Cover", "Cover Page", &p1).unwrap();
        create_text_pdf_file("Body1", "Body One", &p2).unwrap();
        create_text_pdf_file("Body2", "Body Two", &p3).unwrap();
        merge_pdf_files(&[p1, p2, p3], &src).unwrap();

        let spec = HeaderFooterSpec {
            header_enabled: true,
            header_text: "CONFIDENTIAL".to_string(),
            header_alignment: "RIGHT".to_string(),
            show_header_divider: true,
            footer_enabled: true,
            footer_text: "Internal Copy".to_string(),
            footer_alignment: "LEFT".to_string(),
            show_footer_divider: true,
            page_numbers_enabled: true,
            number_position: "BOTTOM_RIGHT".to_string(),
            number_format: "X_SLASH_Y".to_string(),
            start_number: 5,
            skip_first_page: true,
            font_size_pt: 10.0,
            margin_pt: 24.0,
            color_rgb: [0.28, 0.22, 0.18],
            accent_rgb: [0.85, 0.33, 0.06],
        };

        let stamped = stamp_header_footer_and_numbers(&src, &out, &spec).unwrap();
        assert_eq!(stamped, 2);
        let texts = extract_text_pages(&out).unwrap();
        assert!(!texts[0].contains("CONFIDENTIAL"));
        assert!(texts[1].contains("CONFIDENTIAL"));
        assert!(texts[1].contains("Internal Copy"));
        assert!(texts[1].contains("5 / 6"));
        assert!(texts[2].contains("6 / 6"));

        let _ = fs::remove_dir_all(&dir);
    }

    #[test]
    fn parse_page_ranges_validates_and_dedups() {
        assert_eq!(parse_page_ranges("1,3,2-4", 5).unwrap(), vec![1, 3, 2, 4]);
        assert!(parse_page_ranges("0", 5).is_err());
        assert!(parse_page_ranges("4-2", 5).is_err());
        assert!(parse_page_ranges("9", 5).is_err());
    }

    #[test]
    fn watermark_and_organize_roundtrip() {
        let dir = std::env::temp_dir().join(format!("monk_wm_org_{}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        fs::create_dir_all(&dir).unwrap();

        let p1 = dir.join("p1.pdf");
        let p2 = dir.join("p2.pdf");
        let src = dir.join("src.pdf");
        let wm = dir.join("wm.pdf");
        let org = dir.join("org.pdf");

        create_text_pdf_file("P1", "Alpha Page", &p1).unwrap();
        create_text_pdf_file("P2", "Beta Page", &p2).unwrap();
        merge_pdf_files(&[p1, p2], &src).unwrap();

        let stamped = stamp_watermark_to_file(
            &src,
            &wm,
            &WatermarkSpec {
                text: "CONFIDENTIAL".to_string(),
                opacity: 0.25,
                font_size_pt: 44.0,
                rotation_deg: 40.0,
                color_rgb: [0.85, 0.33, 0.06],
            },
        )
        .unwrap();
        assert_eq!(stamped, 2);
        let wm_texts = extract_text_pages(&wm).unwrap();
        assert!(wm_texts[0].contains("CONFIDENTIAL"));
        assert!(wm_texts[1].contains("CONFIDENTIAL"));

        // Reverse order, duplicate page 1, rotate middle page 90°
        let out_count = organize_pages_to_file(&wm, &org, &[2, 1, 1], &[0, 90, 180]).unwrap();
        assert_eq!(out_count, 3);
        let org_texts = extract_text_pages(&org).unwrap();
        assert_eq!(org_texts.len(), 3);
        assert!(org_texts[0].contains("Beta Page"));
        assert!(org_texts[1].contains("Alpha Page"));
        assert!(org_texts[2].contains("Alpha Page"));

        let _ = fs::remove_dir_all(&dir);
    }

    #[test]
    fn crop_pages_updates_cropbox_correctly() {
        let dir = std::env::temp_dir().join(format!("monk_crop_{}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        fs::create_dir_all(&dir).unwrap();
        let src = dir.join("src.pdf");
        let out = dir.join("cropped.pdf");
        create_text_pdf_file("Crop", "Hello Crop", &src).unwrap();

        let count = crop_pages_to_file(&src, &out, 0.10, 0.10, 0.90, 0.90, -1).unwrap();
        assert_eq!(count, 1);

        let doc = Document::load(&out).unwrap();
        let (_, page_id) = doc.get_pages().into_iter().next().unwrap();
        let dict = doc.get_object(page_id).unwrap().as_dict().unwrap();
        let cb = dict.get(b"CropBox").unwrap().as_array().unwrap();
        assert_eq!(cb.len(), 4);

        let _ = fs::remove_dir_all(&dir);
    }
}
