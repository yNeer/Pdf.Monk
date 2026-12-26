//! Optional direct zero-codegen Android JNI bridge (`--features android-jni`).
//! Bound directly by `com.example.pdf.PdfMonkCoreBridge` whenever `libpdf_monk_core.so` is bundled.

use crate::{
    atomic_write_file, inspect_pdf_bytes, ops, search_text_normalized, snap_stroke_points,
    NormPoint,
};
use jni::objects::{JByteArray, JClass, JFloatArray, JString};
use jni::sys::{jboolean, jint, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use std::path::PathBuf;

fn jstr_to_string(env: &mut JNIEnv, s: JString) -> String {
    env.get_string(&s).map(|v| v.into()).unwrap_or_default()
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeVersion(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    env.new_string(format!("pdf_monk_core/{}", env!("CARGO_PKG_VERSION")))
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeAtomicWriteFile(
    mut env: JNIEnv,
    _class: JClass,
    target_path: JString,
    content: JByteArray,
) -> jboolean {
    let path = jstr_to_string(&mut env, target_path);
    let Ok(bytes) = env.convert_byte_array(&content) else {
        return JNI_FALSE;
    };
    if atomic_write_file(path, bytes).is_ok() {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeInspectPdfBytesJson(
    env: JNIEnv,
    _class: JClass,
    pdf_bytes: JByteArray,
) -> jstring {
    let Ok(bytes) = env.convert_byte_array(&pdf_bytes) else {
        return std::ptr::null_mut();
    };
    let Ok(details) = inspect_pdf_bytes(bytes) else {
        return std::ptr::null_mut();
    };
    let json = serde_json::json!({
        "contentSha256": details.content_sha256,
        "pageCount": details.page_count,
        "pdfVersion": details.pdf_version,
        "isEncrypted": details.is_encrypted,
        "isTagged": details.is_tagged,
        "hasOutline": details.has_outline,
        "formFieldCount": details.form_field_count,
        "attachmentCount": details.attachment_count,
        "title": details.title,
        "author": details.author,
        "subject": details.subject,
        "keywords": details.keywords,
        "creator": details.creator,
        "producer": details.producer,
    })
    .to_string();
    env.new_string(json)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

/// Accepts flat `[x0, y0, x1, y1, ...]` and returns snapped flat `FloatArray` or `null`.
#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeSnapStroke(
    env: JNIEnv,
    _class: JClass,
    xy_points: JFloatArray,
) -> jni::sys::jfloatArray {
    let Ok(len) = env.get_array_length(&xy_points) else {
        return std::ptr::null_mut();
    };
    if len < 8 || len % 2 != 0 {
        return std::ptr::null_mut();
    }
    let mut raw = vec![0.0f32; len as usize];
    if env.get_float_array_region(&xy_points, 0, &mut raw).is_err() {
        return std::ptr::null_mut();
    }
    let pts: Vec<NormPoint> = raw
        .chunks_exact(2)
        .map(|c| NormPoint { x: c[0], y: c[1] })
        .collect();
    let Some(snapped) = snap_stroke_points(pts) else {
        return std::ptr::null_mut();
    };
    let flat: Vec<f32> = snapped.points.iter().flat_map(|p| [p.x, p.y]).collect();
    let Ok(out) = env.new_float_array(flat.len() as i32) else {
        return std::ptr::null_mut();
    };
    if env.set_float_array_region(&out, 0, &flat).is_err() {
        return std::ptr::null_mut();
    }
    out.into_raw()
}

/// Returns JSON array of `[startChar, endChar]` pairs.
#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeSearchTextJson(
    mut env: JNIEnv,
    _class: JClass,
    haystack: JString,
    query: JString,
    case_sensitive: jboolean,
    whole_words: jboolean,
) -> jstring {
    let h = jstr_to_string(&mut env, haystack);
    let q = jstr_to_string(&mut env, query);
    let spans = search_text_normalized(h, q, case_sensitive == JNI_TRUE, whole_words == JNI_TRUE);
    let arr: Vec<[u32; 2]> = spans.into_iter().map(|s| [s.start_char, s.end_char]).collect();
    let json = serde_json::to_string(&arr).unwrap_or_else(|_| "[]".to_string());
    env.new_string(json)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeRotatePages(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    page_spec: JString,
    degrees: jint,
    output_path: JString,
) -> jint {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let spec = jstr_to_string(&mut env, page_spec);
    let out = PathBuf::from(jstr_to_string(&mut env, output_path));
    ops::rotate_pages_to_file(&inp, &spec, degrees as i64, &out)
        .map(|n| n as jint)
        .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeStampHeaderFooterJson(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    output_path: JString,
    spec_json: JString,
) -> jint {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let out = PathBuf::from(jstr_to_string(&mut env, output_path));
    let json = jstr_to_string(&mut env, spec_json);
    let Ok(spec) = serde_json::from_str::<ops::HeaderFooterSpec>(&json) else {
        return -1;
    };
    ops::stamp_header_footer_and_numbers(&inp, &out, &spec)
        .map(|n| n as jint)
        .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeInspectFormsJson(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
) -> jstring {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let Ok(fields) = crate::forms::inspect_form_fields_detailed(&inp) else {
        return std::ptr::null_mut();
    };
    let json = serde_json::to_string(&fields).unwrap_or_else(|_| "[]".to_string());
    env.new_string(json)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeAddFillableFieldsJson(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    output_path: JString,
    fields_json: JString,
) -> jint {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let out = PathBuf::from(jstr_to_string(&mut env, output_path));
    let json = jstr_to_string(&mut env, fields_json);
    let Ok(specs) = serde_json::from_str::<Vec<crate::forms::NewFormFieldInput>>(&json) else {
        return -1;
    };
    crate::forms::add_fillable_fields(&inp, &out, &specs)
        .map(|n| n as jint)
        .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeFillOrFlattenFormJson(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    output_path: JString,
    request_json: JString,
) -> jint {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let out = PathBuf::from(jstr_to_string(&mut env, output_path));
    let json = jstr_to_string(&mut env, request_json);
    let Ok(req) = serde_json::from_str::<crate::forms::FillFormRequest>(&json) else {
        return -1;
    };
    crate::forms::fill_or_flatten_form(&inp, &out, &req)
        .map(|n| n as jint)
        .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeMergePdfsJson(
    mut env: JNIEnv,
    _class: JClass,
    inputs_json: JString,
    output_path: JString,
) -> jint {
    let json = jstr_to_string(&mut env, inputs_json);
    let out = PathBuf::from(jstr_to_string(&mut env, output_path));
    let Ok(paths) = serde_json::from_str::<Vec<String>>(&json) else {
        return -1;
    };
    let bufs: Vec<PathBuf> = paths.into_iter().map(PathBuf::from).collect();
    ops::merge_pdf_files(&bufs, &out)
        .map(|n| n as jint)
        .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeExtractPages(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    page_spec: JString,
    output_path: JString,
) -> jint {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let spec = jstr_to_string(&mut env, page_spec);
    let out = PathBuf::from(jstr_to_string(&mut env, output_path));
    ops::extract_pages_to_file(&inp, &spec, &out)
        .map(|n| n as jint)
        .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeDeletePages(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    page_spec: JString,
    output_path: JString,
) -> jint {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let spec = jstr_to_string(&mut env, page_spec);
    let out = PathBuf::from(jstr_to_string(&mut env, output_path));
    ops::delete_pages_to_file(&inp, &spec, &out)
        .map(|n| n as jint)
        .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeSplitEveryNJson(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    chunk_size: jint,
    out_dir: JString,
) -> jstring {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let dir = PathBuf::from(jstr_to_string(&mut env, out_dir));
    if chunk_size <= 0 {
        return std::ptr::null_mut();
    }
    let Ok(parts) = ops::split_pdf_every_n(&inp, chunk_size as u32, &dir) else {
        return std::ptr::null_mut();
    };
    let strings: Vec<String> = parts
        .into_iter()
        .map(|p| p.to_string_lossy().to_string())
        .collect();
    let json = serde_json::to_string(&strings).unwrap_or_else(|_| "[]".to_string());
    env.new_string(json)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeOptimizePdf(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    output_path: JString,
) -> jni::sys::jlong {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let out = PathBuf::from(jstr_to_string(&mut env, output_path));
    ops::optimize_pdf_file(&inp, &out)
        .map(|(_, new_sz)| new_sz as jni::sys::jlong)
        .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeSetMetadataJson(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    output_path: JString,
    meta_json: JString,
) -> jboolean {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let out = PathBuf::from(jstr_to_string(&mut env, output_path));
    let json = jstr_to_string(&mut env, meta_json);
    let Ok(update) = serde_json::from_str::<ops::MetadataUpdate>(&json) else {
        return JNI_FALSE;
    };
    if ops::set_metadata_to_file(&inp, &update, &out).is_ok() {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeExtractTextPagesJson(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
) -> jstring {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let Ok(pages) = ops::extract_text_pages(&inp) else {
        return std::ptr::null_mut();
    };
    let json = serde_json::to_string(&pages).unwrap_or_else(|_| "[]".to_string());
    env.new_string(json)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeSearchPdfJson(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    query: JString,
    case_sensitive: jboolean,
    whole_words: jboolean,
) -> jstring {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let q = jstr_to_string(&mut env, query);
    let Ok(hits) = ops::search_pdf_file(&inp, &q, case_sensitive == JNI_TRUE, whole_words == JNI_TRUE)
    else {
        return std::ptr::null_mut();
    };
    let json = serde_json::to_string(&hits).unwrap_or_else(|_| "[]".to_string());
    env.new_string(json)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeExtractOutlineJson(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
) -> jstring {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let Ok(entries) = ops::extract_outline(&inp) else {
        return std::ptr::null_mut();
    };
    let json = serde_json::to_string(&entries).unwrap_or_else(|_| "[]".to_string());
    env.new_string(json)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeCreateTextPdf(
    mut env: JNIEnv,
    _class: JClass,
    title: JString,
    text: JString,
    output_path: JString,
) -> jni::sys::jlong {
    let t = jstr_to_string(&mut env, title);
    let body = jstr_to_string(&mut env, text);
    let out = PathBuf::from(jstr_to_string(&mut env, output_path));
    ops::create_text_pdf_file(&t, &body, &out)
        .map(|sz| sz as jni::sys::jlong)
        .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeStampWatermarkJson(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    output_path: JString,
    spec_json: JString,
) -> jint {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let out = PathBuf::from(jstr_to_string(&mut env, output_path));
    let json = jstr_to_string(&mut env, spec_json);
    let Ok(spec) = serde_json::from_str::<ops::WatermarkSpec>(&json) else {
        return -1;
    };
    ops::stamp_watermark_to_file(&inp, &out, &spec)
        .map(|n| n as jint)
        .unwrap_or(-1)
}

#[derive(serde::Deserialize)]
struct OrganizePagesRequest {
    order_1based: Vec<u32>,
    #[serde(default)]
    rotations_deg: Vec<i64>,
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeOrganizePagesJson(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    output_path: JString,
    request_json: JString,
) -> jint {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let out = PathBuf::from(jstr_to_string(&mut env, output_path));
    let json = jstr_to_string(&mut env, request_json);
    let Ok(req) = serde_json::from_str::<OrganizePagesRequest>(&json) else {
        return -1;
    };
    ops::organize_pages_to_file(&inp, &out, &req.order_1based, &req.rotations_deg)
        .map(|n| n as jint)
        .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeBlurScore(
    env: JNIEnv,
    _class: JClass,
    image_bytes: JByteArray,
) -> jni::sys::jfloat {
    let Ok(bytes) = env.convert_byte_array(&image_bytes) else {
        return -1.0;
    };
    crate::compute_laplacian_blur_score(bytes).unwrap_or(-1.0)
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeCropPages(
    mut env: JNIEnv,
    _class: JClass,
    input_path: JString,
    output_path: JString,
    left: jni::sys::jfloat,
    top: jni::sys::jfloat,
    right: jni::sys::jfloat,
    bottom: jni::sys::jfloat,
    target_page_0based: jint,
) -> jint {
    let inp = PathBuf::from(jstr_to_string(&mut env, input_path));
    let out = PathBuf::from(jstr_to_string(&mut env, output_path));
    ops::crop_pages_to_file(&inp, &out, left, top, right, bottom, target_page_0based)
        .map(|n| n as jint)
        .unwrap_or(-1)
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeMaintainRecentAndTrash(
    mut env: JNIEnv,
    _class: JClass,
    recent_dir: JString,
    trash_dir: JString,
    now_ms: jni::sys::jlong,
    recent_max_age_ms: jni::sys::jlong,
    trash_max_age_ms: jni::sys::jlong,
) -> jni::sys::jlong {
    let recent = PathBuf::from(jstr_to_string(&mut env, recent_dir));
    let trash = PathBuf::from(jstr_to_string(&mut env, trash_dir));
    let (moved, purged) = ops::maintain_recent_and_trash(
        &recent,
        &trash,
        now_ms.max(0) as u64,
        recent_max_age_ms.max(0) as u64,
        trash_max_age_ms.max(0) as u64,
    );
    ((moved as i64) << 32) | (purged as i64 & 0xFFFF_FFFF)
}

#[no_mangle]
pub extern "system" fn Java_com_example_pdf_PdfMonkCoreBridge_nativeDetectDocumentBounds(
    env: JNIEnv,
    _class: JClass,
    image_bytes: JByteArray,
) -> jni::sys::jfloatArray {
    let Ok(bytes) = env.convert_byte_array(&image_bytes) else {
        return std::ptr::null_mut();
    };
    let Ok(bounds) = crate::detect_document_bounds_from_bytes(&bytes) else {
        return std::ptr::null_mut();
    };
    let Ok(arr) = env.new_float_array(4) else {
        return std::ptr::null_mut();
    };
    if env.set_float_array_region(&arr, 0, &bounds).is_err() {
        return std::ptr::null_mut();
    }
    arr.into_raw()
}

