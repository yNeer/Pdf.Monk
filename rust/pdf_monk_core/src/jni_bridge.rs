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
