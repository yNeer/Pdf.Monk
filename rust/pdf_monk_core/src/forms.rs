//! Pure-Rust AcroForm inspector, builder, filler, and flattener built on `lopdf` (MIT).
//! Writes real PDF Widget annotations, `/AcroForm` field dictionaries, `/Helv` default resources,
//! and atomic temp-file + fsync + rename outputs — including visible appearance baking on flatten.

use crate::ops::save_doc_atomic_pub;
use crate::MonkCoreError;
use lopdf::content::{Content, Operation};
use lopdf::{dictionary, Dictionary, Document, Object, ObjectId, Stream};
use serde::{Deserialize, Serialize};
use std::collections::HashMap;
use std::path::Path;

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct FormFieldDetails {
    pub name: String,
    pub field_type: String,
    pub is_checkbox: bool,
    pub text_value: String,
    pub is_checked: bool,
    pub is_read_only: bool,
    pub page_index: u32,
    pub norm_x: f32,
    pub norm_y: f32,
    pub norm_w: f32,
    pub norm_h: f32,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct NewFormFieldInput {
    pub name: String,
    /// `"TEXT"`, `"DATE"`, or `"CHECKBOX"`
    pub kind: String,
    pub page_index: u32,
    pub norm_x: f32,
    pub norm_y: f32,
    #[serde(default = "default_norm_w")]
    pub norm_w: f32,
    #[serde(default = "default_norm_h")]
    pub norm_h: f32,
    #[serde(default)]
    pub default_value: String,
}

fn default_norm_w() -> f32 { 0.32 }
fn default_norm_h() -> f32 { 0.04 }

#[derive(Debug, Clone, Default, Serialize, Deserialize)]
pub struct FillFormRequest {
    #[serde(default)]
    pub text_values: HashMap<String, String>,
    #[serde(default)]
    pub check_values: HashMap<String, bool>,
    #[serde(default)]
    pub flatten: bool,
}

fn read_pdf_text(doc: &Document, obj: &Object) -> String {
    match doc.dereference(obj).map(|(_, o)| o).unwrap_or(obj) {
        Object::String(bytes, _) => String::from_utf8_lossy(bytes).trim().to_string(),
        Object::Name(bytes) => String::from_utf8_lossy(bytes).trim().to_string(),
        _ => String::new(),
    }
}

fn obj_to_f32(o: &Object) -> Option<f32> {
    match o {
        Object::Real(v) => Some(*v),
        Object::Integer(v) => Some(*v as f32),
        _ => None,
    }
}

fn page_box(doc: &Document, page_id: ObjectId) -> (f32, f32) {
    if let Ok(dict) = doc.get_object(page_id).and_then(|o| o.as_dict()) {
        if let Ok(mb) = dict.get(b"MediaBox").and_then(|o| o.as_array()) {
            if mb.len() == 4 {
                let x0 = obj_to_f32(&mb[0]).unwrap_or(0.0);
                let y0 = obj_to_f32(&mb[1]).unwrap_or(0.0);
                let x1 = obj_to_f32(&mb[2]).unwrap_or(595.0);
                let y1 = obj_to_f32(&mb[3]).unwrap_or(842.0);
                return ((x1 - x0).abs().max(100.0), (y1 - y0).abs().max(100.0));
            }
        }
    }
    (595.0, 842.0)
}

fn parse_rect(doc: &Document, dict: &Dictionary) -> Option<[f32; 4]> {
    let rect_obj = dict.get(b"Rect").ok()?;
    let (_, Object::Array(arr)) = doc.dereference(rect_obj).ok()? else {
        return None;
    };
    if arr.len() != 4 {
        return None;
    }
    let a = obj_to_f32(&arr[0])?;
    let b = obj_to_f32(&arr[1])?;
    let c = obj_to_f32(&arr[2])?;
    let d = obj_to_f32(&arr[3])?;
    Some([a.min(c), b.min(d), a.max(c), b.max(d)])
}

fn collect_widget_page_map(doc: &Document) -> HashMap<ObjectId, u32> {
    let mut map = HashMap::new();
    for (idx, (_, page_id)) in doc.get_pages().into_iter().enumerate() {
        let Ok(pdict) = doc.get_object(page_id).and_then(|o| o.as_dict()) else {
            continue;
        };
        let Ok(annots_obj) = pdict.get(b"Annots") else {
            continue;
        };
        if let Ok((_, Object::Array(annots))) = doc.dereference(annots_obj) {
            for a in annots {
                if let Object::Reference(aid) = a {
                    map.insert(*aid, idx as u32);
                }
            }
        }
    }
    map
}

fn collect_field_ids(doc: &Document, items: &[Object], out: &mut Vec<ObjectId>) {
    for item in items {
        let Ok(fid) = item.as_reference() else {
            continue;
        };
        let Ok(dict) = doc.get_object(fid).and_then(|o| o.as_dict()) else {
            continue;
        };
        let has_kids = dict.get(b"Kids").is_ok();
        let has_ft = dict.get(b"FT").is_ok();
        if has_ft || !has_kids {
            out.push(fid);
        }
        if let Ok(kids_obj) = dict.get(b"Kids") {
            if let Ok((_, Object::Array(kids))) = doc.dereference(kids_obj) {
                // Only recurse if these kids are child fields (not pure widgets with same dict)
                let child_fields: Vec<Object> = kids
                    .iter()
                    .filter(|k| {
                        k.as_reference()
                            .ok()
                            .and_then(|kid_id| doc.get_object(kid_id).ok())
                            .and_then(|o| o.as_dict().ok())
                            .map(|kd| kd.get(b"T").is_ok() || kd.get(b"FT").is_ok())
                            .unwrap_or(false)
                    })
                    .cloned()
                    .collect();
                if !child_fields.is_empty() {
                    collect_field_ids(doc, &child_fields, out);
                }
            }
        }
    }
}

/// Inspects all AcroForm fields (including position in normalized 0..1 page coordinates).
pub fn inspect_form_fields_detailed(input: &Path) -> Result<Vec<FormFieldDetails>, MonkCoreError> {
    let doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let pages: Vec<ObjectId> = doc.get_pages().into_values().collect();
    let widget_page_map = collect_widget_page_map(&doc);

    let Ok(catalog) = doc.catalog() else {
        return Ok(Vec::new());
    };
    let Ok(acro_obj) = catalog.get(b"AcroForm") else {
        return Ok(Vec::new());
    };
    let Ok((_, Object::Dictionary(acro_dict))) = doc.dereference(acro_obj) else {
        return Ok(Vec::new());
    };
    let Ok(fields_obj) = acro_dict.get(b"Fields") else {
        return Ok(Vec::new());
    };
    let Ok((_, Object::Array(root_fields))) = doc.dereference(fields_obj) else {
        return Ok(Vec::new());
    };

    let mut field_ids = Vec::new();
    collect_field_ids(&doc, root_fields, &mut field_ids);

    let mut result = Vec::new();
    for fid in field_ids {
        let Ok(fd) = doc.get_object(fid).and_then(|o| o.as_dict()) else {
            continue;
        };
        let name = fd
            .get(b"T")
            .ok()
            .map(|o| read_pdf_text(&doc, o))
            .filter(|s| !s.is_empty())
            .unwrap_or_else(|| format!("field_{}", result.len() + 1));
        let ft = fd
            .get(b"FT")
            .ok()
            .map(|o| read_pdf_text(&doc, o))
            .unwrap_or_else(|| "Tx".to_string());
        let is_checkbox = ft.eq_ignore_ascii_case("Btn");
        let ff = fd.get(b"Ff").and_then(|o| o.as_i64()).unwrap_or(0);
        let is_read_only = (ff & 1) != 0;
        let text_value = fd
            .get(b"V")
            .ok()
            .map(|o| read_pdf_text(&doc, o))
            .unwrap_or_default();
        let is_checked = is_checkbox
            && !text_value.is_empty()
            && !text_value.eq_ignore_ascii_case("Off");

        let page_index = widget_page_map.get(&fid).copied().unwrap_or(0);
        let (pw, ph) = pages
            .get(page_index as usize)
            .map(|&pid| page_box(&doc, pid))
            .unwrap_or((595.0, 842.0));

        let (nx, ny, nw, nh) = if let Some([x0, y0, x1, y1]) = parse_rect(&doc, fd) {
            (
                (x0 / pw).clamp(0.0, 1.0),
                ((ph - y1) / ph).clamp(0.0, 1.0),
                ((x1 - x0) / pw).clamp(0.02, 1.0),
                ((y1 - y0) / ph).clamp(0.02, 1.0),
            )
        } else {
            (0.1, 0.1, 0.3, 0.04)
        };

        result.push(FormFieldDetails {
            name,
            field_type: ft,
            is_checkbox,
            text_value,
            is_checked,
            is_read_only,
            page_index,
            norm_x: nx,
            norm_y: ny,
            norm_w: nw,
            norm_h: nh,
        });
    }
    Ok(result)
}

/// Ensures `/AcroForm` exists with `/Helv` font resource and `/NeedAppearances true`.
fn ensure_acro_form(doc: &mut Document) -> ObjectId {
    let existing = doc
        .catalog()
        .ok()
        .and_then(|c| c.get(b"AcroForm").ok())
        .and_then(|o| o.as_reference().ok());

    let helv_id = doc.add_object(dictionary! {
        "Type" => "Font",
        "Subtype" => "Type1",
        "BaseFont" => "Helvetica",
    });

    if let Some(acro_id) = existing {
        if let Ok(acro_dict) = doc.get_object_mut(acro_id).and_then(|o| o.as_dict_mut()) {
            acro_dict.set("NeedAppearances", Object::Boolean(true));
            if acro_dict.get(b"DA").is_err() {
                acro_dict.set("DA", Object::string_literal("/Helv 11 Tf 0.12 0.12 0.14 rg"));
            }
            if acro_dict.get(b"DR").is_err() {
                acro_dict.set(
                    "DR",
                    Object::Dictionary(dictionary! {
                        "Font" => dictionary! { "Helv" => Object::Reference(helv_id) },
                    }),
                );
            }
        }
        return acro_id;
    }

    let acro_id = doc.add_object(dictionary! {
        "Fields" => Vec::<Object>::new(),
        "NeedAppearances" => Object::Boolean(true),
        "DA" => Object::string_literal("/Helv 11 Tf 0.12 0.12 0.14 rg"),
        "DR" => dictionary! {
            "Font" => dictionary! { "Helv" => Object::Reference(helv_id) },
        },
    });
    if let Ok(root_id) = doc.trailer.get(b"Root").and_then(|o| o.as_reference()) {
        if let Ok(cat) = doc.get_object_mut(root_id).and_then(|o| o.as_dict_mut()) {
            cat.set("AcroForm", Object::Reference(acro_id));
        }
    }
    acro_id
}

fn build_text_appearance(doc: &mut Document, w: f32, h: f32, value: &str, font_id: ObjectId) -> ObjectId {
    let clean: String = value.chars().filter(|c| c.is_ascii() && !c.is_ascii_control()).collect();
    let mut ops = vec![
        Operation::new("q", vec![]),
        Operation::new("rg", vec![0.97.into(), 0.98.into(), 1.0.into()]),
        Operation::new("re", vec![0.into(), 0.into(), w.into(), h.into()]),
        Operation::new("f", vec![]),
        Operation::new("RG", vec![0.20.into(), 0.44.into(), 0.92.into()]),
        Operation::new("w", vec![0.9.into()]),
        Operation::new("re", vec![0.45.into(), 0.45.into(), (w - 0.9).max(1.0).into(), (h - 0.9).max(1.0).into()]),
        Operation::new("S", vec![]),
    ];
    if !clean.is_empty() {
        let fs = (h * 0.56).clamp(8.0, 12.0);
        let ty = ((h - fs) * 0.5 + 1.0).max(2.0);
        ops.push(Operation::new("BT", vec![]));
        ops.push(Operation::new("Tf", vec!["Helv".into(), fs.into()]));
        ops.push(Operation::new("rg", vec![0.12.into(), 0.12.into(), 0.15.into()]));
        ops.push(Operation::new("Td", vec![4.into(), ty.into()]));
        ops.push(Operation::new("Tj", vec![Object::string_literal(clean.as_str())]));
        ops.push(Operation::new("ET", vec![]));
    }
    ops.push(Operation::new("Q", vec![]));
    let bytes = Content { operations: ops }.encode().unwrap_or_default();
    doc.add_object(Stream::new(
        dictionary! {
            "Type" => "XObject",
            "Subtype" => "Form",
            "BBox" => vec![0.into(), 0.into(), w.into(), h.into()],
            "Resources" => dictionary! { "Font" => dictionary! { "Helv" => Object::Reference(font_id) } },
        },
        bytes,
    ))
}

fn build_checkbox_appearance(doc: &mut Document, size: f32, checked: bool) -> ObjectId {
    let mut ops = vec![
        Operation::new("q", vec![]),
        Operation::new("rg", vec![0.97.into(), 0.98.into(), 1.0.into()]),
        Operation::new("re", vec![0.into(), 0.into(), size.into(), size.into()]),
        Operation::new("f", vec![]),
        Operation::new("RG", vec![0.20.into(), 0.44.into(), 0.92.into()]),
        Operation::new("w", vec![1.1.into()]),
        Operation::new("re", vec![0.55.into(), 0.55.into(), (size - 1.1).max(1.0).into(), (size - 1.1).max(1.0).into()]),
        Operation::new("S", vec![]),
    ];
    if checked {
        ops.push(Operation::new("RG", vec![0.10.into(), 0.58.into(), 0.36.into()]));
        ops.push(Operation::new("w", vec![1.8.into()]));
        ops.push(Operation::new("m", vec![(size * 0.22).into(), (size * 0.50).into()]));
        ops.push(Operation::new("l", vec![(size * 0.42).into(), (size * 0.26).into()]));
        ops.push(Operation::new("l", vec![(size * 0.78).into(), (size * 0.76).into()]));
        ops.push(Operation::new("S", vec![]));
    }
    ops.push(Operation::new("Q", vec![]));
    let bytes = Content { operations: ops }.encode().unwrap_or_default();
    doc.add_object(Stream::new(
        dictionary! {
            "Type" => "XObject",
            "Subtype" => "Form",
            "BBox" => vec![0.into(), 0.into(), size.into(), size.into()],
        },
        bytes,
    ))
}

/// Adds interactive AcroForm Widget fields (`TEXT`, `DATE`, `CHECKBOX`) with real `/AP` appearance
/// streams so they display crisply in EVERY PDF viewer (Android, Chrome, Preview, Acrobat).
pub fn add_fillable_fields(
    input: &Path,
    output: &Path,
    specs: &[NewFormFieldInput],
) -> Result<u32, MonkCoreError> {
    if specs.is_empty() {
        return Err(MonkCoreError::PdfParseError);
    }
    let mut doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let pages: Vec<ObjectId> = doc.get_pages().into_values().collect();
    if pages.is_empty() {
        return Err(MonkCoreError::PdfParseError);
    }
    let acro_id = ensure_acro_form(&mut doc);
    let font_id = doc.add_object(dictionary! {
        "Type" => "Font",
        "Subtype" => "Type1",
        "BaseFont" => "Helvetica",
    });

    let mut added_field_refs: Vec<Object> = Vec::new();
    for (idx, spec) in specs.iter().enumerate() {
        let p_idx = (spec.page_index as usize).min(pages.len() - 1);
        let page_id = pages[p_idx];
        let (pw, ph) = page_box(&doc, page_id);
        let name = if spec.name.trim().is_empty() {
            format!("field_{}", idx + 1)
        } else {
            spec.name.trim().to_string()
        };
        let is_cb = spec.kind.eq_ignore_ascii_case("CHECKBOX");
        let is_date = spec.kind.eq_ignore_ascii_case("DATE");

        let w = if is_cb {
            (spec.norm_h.max(0.022) * ph).clamp(16.0, 32.0)
        } else {
            (spec.norm_w.clamp(0.10, 0.90) * pw).clamp(64.0, pw - 20.0)
        };
        let h = if is_cb {
            w
        } else {
            (spec.norm_h.clamp(0.024, 0.16) * ph).clamp(20.0, 96.0)
        };

        let x0 = (spec.norm_x.clamp(0.0, 0.96) * pw).min((pw - w - 4.0).max(4.0)).max(4.0);
        let top_y = (spec.norm_y.clamp(0.0, 0.96) * ph).min((ph - h - 4.0).max(4.0));
        let y0 = (ph - top_y - h).max(4.0);
        let rect = vec![x0.into(), y0.into(), (x0 + w).into(), (y0 + h).into()];

        let field_id = if is_cb {
            let checked = matches!(
                spec.default_value.trim().to_ascii_lowercase().as_str(),
                "true" | "yes" | "1" | "checked"
            );
            let ap_off = build_checkbox_appearance(&mut doc, w, false);
            let ap_on = build_checkbox_appearance(&mut doc, w, true);
            let val_name = if checked { "Yes" } else { "Off" };
            doc.add_object(dictionary! {
                "Type" => "Annot",
                "Subtype" => "Widget",
                "FT" => "Btn",
                "T" => Object::string_literal(name.as_str()),
                "V" => Object::Name(val_name.as_bytes().to_vec()),
                "AS" => Object::Name(val_name.as_bytes().to_vec()),
                "Rect" => rect,
                "F" => 4,
                "P" => Object::Reference(page_id),
                "BS" => dictionary! { "W" => 1.1 },
                "AP" => dictionary! {
                    "N" => dictionary! {
                        "Off" => Object::Reference(ap_off),
                        "Yes" => Object::Reference(ap_on),
                    },
                },
            })
        } else {
            let init_val = if spec.default_value.trim().is_empty() && is_date {
                "YYYY-MM-DD"
            } else {
                spec.default_value.trim()
            };
            let ap_norm = build_text_appearance(&mut doc, w, h, init_val, font_id);
            doc.add_object(dictionary! {
                "Type" => "Annot",
                "Subtype" => "Widget",
                "FT" => "Tx",
                "T" => Object::string_literal(name.as_str()),
                "V" => Object::string_literal(init_val),
                "Rect" => rect,
                "F" => 4,
                "P" => Object::Reference(page_id),
                "DA" => Object::string_literal("/Helv 10.5 Tf 0.12 0.12 0.15 rg"),
                "BS" => dictionary! { "W" => 0.9 },
                "AP" => dictionary! {
                    "N" => Object::Reference(ap_norm),
                },
            })
        };

        // Append widget to page /Annots
        if let Ok(pdict) = doc.get_object_mut(page_id).and_then(|o| o.as_dict_mut()) {
            let new_annots = match pdict.get(b"Annots").ok().cloned() {
                Some(Object::Array(mut arr)) => {
                    arr.push(Object::Reference(field_id));
                    Object::Array(arr)
                }
                _ => Object::Array(vec![Object::Reference(field_id)]),
            };
            pdict.set("Annots", new_annots);
        }
        added_field_refs.push(Object::Reference(field_id));
    }

    if let Ok(acro_dict) = doc.get_object_mut(acro_id).and_then(|o| o.as_dict_mut()) {
        let mut fields_arr = acro_dict
            .get(b"Fields")
            .ok()
            .and_then(|o| o.as_array().ok())
            .cloned()
            .unwrap_or_default();
        fields_arr.extend(added_field_refs);
        acro_dict.set("Fields", Object::Array(fields_arr));
    }

    doc.compress();
    save_doc_atomic_pub(&mut doc, output)?;
    Ok(pages.len() as u32)
}

/// Fills existing AcroForm fields in pure Rust and updates their visible `/AP` appearance streams.
/// When `flatten` is true, bakes the filled values straight into the page content stream and locks them.
pub fn fill_or_flatten_form(
    input: &Path,
    output: &Path,
    req: &FillFormRequest,
) -> Result<u32, MonkCoreError> {
    let mut doc = Document::load(input).map_err(|_| MonkCoreError::PdfParseError)?;
    let pages: Vec<ObjectId> = doc.get_pages().into_values().collect();
    let widget_page_map = collect_widget_page_map(&doc);
    let font_id = doc.add_object(dictionary! {
        "Type" => "Font",
        "Subtype" => "Type1",
        "BaseFont" => "Helvetica",
    });

    let root_fields: Vec<Object> = doc
        .catalog()
        .ok()
        .and_then(|c| c.get(b"AcroForm").ok())
        .and_then(|o| doc.dereference(o).ok().map(|(_, inner)| inner.clone()))
        .and_then(|o| o.as_dict().ok().cloned())
        .and_then(|d| d.get(b"Fields").ok().cloned())
        .and_then(|o| doc.dereference(&o).ok().map(|(_, inner)| inner.clone()))
        .and_then(|o| o.as_array().ok().cloned())
        .unwrap_or_default();

    let mut field_ids = Vec::new();
    collect_field_ids(&doc, &root_fields, &mut field_ids);

    // Track baked text overlays per page when flattening
    let mut bake_by_page: HashMap<ObjectId, Vec<Operation>> = HashMap::new();

    for fid in field_ids {
        let Some((name, is_cb, rect_opt, current_val)) = doc
            .get_object(fid)
            .ok()
            .and_then(|o| o.as_dict().ok())
            .map(|fd| {
                let name = fd.get(b"T").ok().map(|o| read_pdf_text(&doc, o)).unwrap_or_default();
                let ft = fd.get(b"FT").ok().map(|o| read_pdf_text(&doc, o)).unwrap_or_default();
                let val = fd.get(b"V").ok().map(|o| read_pdf_text(&doc, o)).unwrap_or_default();
                (name, ft.eq_ignore_ascii_case("Btn"), parse_rect(&doc, fd), val)
            })
        else {
            continue;
        };

        let (w, h) = rect_opt
            .map(|[x0, y0, x1, y1]| ((x1 - x0).max(16.0), (y1 - y0).max(16.0)))
            .unwrap_or((160.0, 24.0));

        if is_cb {
            let checked = req
                .check_values
                .get(&name)
                .copied()
                .unwrap_or(!current_val.is_empty() && !current_val.eq_ignore_ascii_case("Off"));
            let val_name = if checked { "Yes" } else { "Off" };
            let ap_off = build_checkbox_appearance(&mut doc, w.min(h), false);
            let ap_on = build_checkbox_appearance(&mut doc, w.min(h), true);
            if let Ok(fd) = doc.get_object_mut(fid).and_then(|o| o.as_dict_mut()) {
                fd.set("V", Object::Name(val_name.as_bytes().to_vec()));
                fd.set("AS", Object::Name(val_name.as_bytes().to_vec()));
                fd.set(
                    "AP",
                    dictionary! {
                        "N" => dictionary! {
                            "Off" => Object::Reference(ap_off),
                            "Yes" => Object::Reference(ap_on),
                        },
                    },
                );
                if req.flatten {
                    let ff = fd.get(b"Ff").and_then(|o| o.as_i64()).unwrap_or(0);
                    fd.set("Ff", ff | 1);
                }
            }
            if req.flatten && checked {
                if let (Some([x0, y0, x1, y1]), Some(&pidx)) = (rect_opt, widget_page_map.get(&fid)) {
                    if let Some(&pid) = pages.get(pidx as usize) {
                        let s = (x1 - x0).min(y1 - y0);
                        let ops = bake_by_page.entry(pid).or_default();
                        ops.push(Operation::new("q", vec![]));
                        ops.push(Operation::new("RG", vec![0.10.into(), 0.58.into(), 0.36.into()]));
                        ops.push(Operation::new("w", vec![1.6.into()]));
                        ops.push(Operation::new("m", vec![(x0 + s * 0.2).into(), (y0 + s * 0.5).into()]));
                        ops.push(Operation::new("l", vec![(x0 + s * 0.42).into(), (y0 + s * 0.25).into()]));
                        ops.push(Operation::new("l", vec![(x0 + s * 0.8).into(), (y0 + s * 0.78).into()]));
                        ops.push(Operation::new("S", vec![]));
                        ops.push(Operation::new("Q", vec![]));
                    }
                }
            }
        } else {
            let new_val = req.text_values.get(&name).cloned().unwrap_or(current_val);
            let ap = build_text_appearance(&mut doc, w, h, &new_val, font_id);
            if let Ok(fd) = doc.get_object_mut(fid).and_then(|o| o.as_dict_mut()) {
                fd.set("V", Object::string_literal(new_val.as_str()));
                fd.set("AP", dictionary! { "N" => Object::Reference(ap) });
                if req.flatten {
                    let ff = fd.get(b"Ff").and_then(|o| o.as_i64()).unwrap_or(0);
                    fd.set("Ff", ff | 1);
                }
            }
            if req.flatten && !new_val.trim().is_empty() {
                if let (Some([x0, y0, _x1, y1]), Some(&pidx)) = (rect_opt, widget_page_map.get(&fid)) {
                    if let Some(&pid) = pages.get(pidx as usize) {
                        let fs = ((y1 - y0) * 0.55).clamp(8.0, 12.0);
                        let clean: String = new_val
                            .chars()
                            .filter(|c| c.is_ascii() && !c.is_ascii_control())
                            .collect();
                        let ops = bake_by_page.entry(pid).or_default();
                        ops.push(Operation::new("q", vec![]));
                        ops.push(Operation::new("BT", vec![]));
                        ops.push(Operation::new("Tf", vec!["FMonkForm".into(), fs.into()]));
                        ops.push(Operation::new("rg", vec![0.10.into(), 0.10.into(), 0.12.into()]));
                        ops.push(Operation::new("Td", vec![(x0 + 4.0).into(), (y0 + (y1 - y0 - fs) * 0.5 + 1.0).into()]));
                        ops.push(Operation::new("Tj", vec![Object::string_literal(clean.as_str())]));
                        ops.push(Operation::new("ET", vec![]));
                        ops.push(Operation::new("Q", vec![]));
                    }
                }
            }
        }
    }

    if req.flatten {
        for (pid, ops) in bake_by_page {
            let sid = doc.add_object(Stream::new(
                dictionary! {},
                Content { operations: ops }.encode().unwrap_or_default(),
            ));
            let res_id_opt = doc
                .get_object(pid)
                .ok()
                .and_then(|o| o.as_dict().ok())
                .and_then(|d| d.get(b"Resources").ok())
                .and_then(|r| r.as_reference().ok());
            if let Some(res_id) = res_id_opt {
                let mut fdict = doc
                    .get_object(res_id)
                    .ok()
                    .and_then(|o| o.as_dict().ok())
                    .and_then(|d| d.get(b"Font").ok())
                    .and_then(|f| doc.dereference(f).ok().map(|(_, o)| o.clone()))
                    .and_then(|o| o.as_dict().ok().cloned())
                    .unwrap_or_default();
                fdict.set("FMonkForm", Object::Reference(font_id));
                if let Ok(rd) = doc.get_object_mut(res_id).and_then(|o| o.as_dict_mut()) {
                    rd.set("Font", Object::Dictionary(fdict));
                }
            }
            if let Ok(pdict) = doc.get_object_mut(pid).and_then(|o| o.as_dict_mut()) {
                let new_c = match pdict.get(b"Contents").ok().cloned() {
                    Some(Object::Array(mut arr)) => {
                        arr.push(Object::Reference(sid));
                        Object::Array(arr)
                    }
                    Some(existing) => Object::Array(vec![existing, Object::Reference(sid)]),
                    None => Object::Reference(sid),
                };
                pdict.set("Contents", new_c);
            }
        }
        // Strip Widget annotations from every page so viewers show baked content without stale boxes.
        for &pid in &pages {
            let kept_annots: Option<Vec<Object>> = doc
                .get_object(pid)
                .ok()
                .and_then(|o| o.as_dict().ok())
                .and_then(|d| d.get(b"Annots").ok())
                .and_then(|a| doc.dereference(a).ok().map(|(_, o)| o.clone()))
                .and_then(|o| o.as_array().ok().cloned())
                .map(|arr| {
                    arr.into_iter()
                        .filter(|entry| {
                            let is_widget = doc
                                .dereference(entry)
                                .ok()
                                .and_then(|(_, o)| o.as_dict().ok())
                                .and_then(|d| d.get(b"Subtype").ok())
                                .and_then(|s| s.as_name().ok())
                                .map(|n| n == b"Widget")
                                .unwrap_or(false);
                            !is_widget
                        })
                        .collect()
                });
            if let Some(kept) = kept_annots {
                if let Ok(pdict) = doc.get_object_mut(pid).and_then(|o| o.as_dict_mut()) {
                    if kept.is_empty() {
                        pdict.remove(b"Annots");
                    } else {
                        pdict.set("Annots", Object::Array(kept));
                    }
                }
            }
        }
        // Remove /AcroForm/Fields so flattened PDFs report 0 remaining interactive fields.
        if let Ok(cat_id) = doc.trailer.get(b"Root").and_then(|o| o.as_reference()) {
            let acro_id_opt = doc
                .get_object(cat_id)
                .ok()
                .and_then(|o| o.as_dict().ok())
                .and_then(|d| d.get(b"AcroForm").ok())
                .and_then(|a| a.as_reference().ok());
            if let Some(acro_id) = acro_id_opt {
                if let Ok(adict) = doc.get_object_mut(acro_id).and_then(|o| o.as_dict_mut()) {
                    adict.set("Fields", Object::Array(Vec::new()));
                }
            } else if let Ok(cdict) = doc.get_object_mut(cat_id).and_then(|o| o.as_dict_mut()) {
                cdict.remove(b"AcroForm");
            }
        }
    }

    doc.compress();
    save_doc_atomic_pub(&mut doc, output)?;
    Ok(pages.len() as u32)
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::ops::create_text_pdf_file;
    use std::fs;

    #[test]
    fn add_inspect_fill_and_flatten_acroform_roundtrip() {
        let dir = std::env::temp_dir().join(format!("monk_forms_{}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        fs::create_dir_all(&dir).unwrap();

        let src = dir.join("base.pdf");
        let with_fields = dir.join("fillable.pdf");
        let filled = dir.join("filled.pdf");
        let flat = dir.join("flat.pdf");

        create_text_pdf_file("Application", "Applicant Form", &src).unwrap();

        let specs = vec![
            NewFormFieldInput {
                name: "Applicant_Name".to_string(),
                kind: "TEXT".to_string(),
                page_index: 0,
                norm_x: 0.12,
                norm_y: 0.28,
                norm_w: 0.45,
                norm_h: 0.04,
                default_value: "".to_string(),
            },
            NewFormFieldInput {
                name: "Signed_Date".to_string(),
                kind: "DATE".to_string(),
                page_index: 0,
                norm_x: 0.12,
                norm_y: 0.36,
                norm_w: 0.25,
                norm_h: 0.04,
                default_value: "2026-12-22".to_string(),
            },
            NewFormFieldInput {
                name: "Agree_Terms".to_string(),
                kind: "CHECKBOX".to_string(),
                page_index: 0,
                norm_x: 0.12,
                norm_y: 0.44,
                norm_w: 0.04,
                norm_h: 0.03,
                default_value: "false".to_string(),
            },
        ];

        assert_eq!(add_fillable_fields(&src, &with_fields, &specs).unwrap(), 1);
        let inspected = inspect_form_fields_detailed(&with_fields).unwrap();
        assert_eq!(inspected.len(), 3);
        assert_eq!(inspected[0].name, "Applicant_Name");
        assert!(!inspected[0].is_checkbox);
        assert_eq!(inspected[1].text_value, "2026-12-22");
        assert!(inspected[2].is_checkbox);
        assert!(!inspected[2].is_checked);

        let mut text_values = HashMap::new();
        text_values.insert("Applicant_Name".to_string(), "Aarav Sharma".to_string());
        let mut check_values = HashMap::new();
        check_values.insert("Agree_Terms".to_string(), true);

        fill_or_flatten_form(
            &with_fields,
            &filled,
            &FillFormRequest {
                text_values: text_values.clone(),
                check_values: check_values.clone(),
                flatten: false,
            },
        )
        .unwrap();

        let after_fill = inspect_form_fields_detailed(&filled).unwrap();
        assert_eq!(after_fill[0].text_value, "Aarav Sharma");
        assert!(after_fill[2].is_checked);

        fill_or_flatten_form(
            &filled,
            &flat,
            &FillFormRequest {
                text_values,
                check_values,
                flatten: true,
            },
        )
        .unwrap();

        let after_flat = inspect_form_fields_detailed(&flat).unwrap();
        assert_eq!(after_flat.len(), 0);
        let text = crate::ops::extract_text_pages(&flat).unwrap();
        assert!(text[0].contains("Aarav Sharma"));

        let _ = fs::remove_dir_all(&dir);
    }
}
