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
        if let Ok(dest) = item_dict.get(b"Dest") {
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
    fn parse_page_ranges_validates_and_dedups() {
        assert_eq!(parse_page_ranges("1,3,2-4", 5).unwrap(), vec![1, 3, 2, 4]);
        assert!(parse_page_ranges("0", 5).is_err());
        assert!(parse_page_ranges("4-2", 5).is_err());
        assert!(parse_page_ranges("9", 5).is_err());
    }
}
