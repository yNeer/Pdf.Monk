use sha2::{Digest, Sha256};
use std::fs::File;
use std::io::{Read, Seek, SeekFrom};
#[cfg(unix)]
use std::os::fd::FromRawFd;

uniffi::include_scaffolding!("pdf_monk_core");

#[derive(Debug, thiserror::Error)]
pub enum MonkCoreError {
    #[error("Invalid Android SAF file descriptor")]
    InvalidFd,
    #[error("Failed to parse PDF structure")]
    PdfParseError,
    #[error("I/O failure reading PDF stream")]
    IoFailure,
}

pub struct TileImage {
    pub width: u32,
    pub height: u32,
    pub rgba_pixels: Vec<u8>,
}

pub struct DocumentSummary {
    pub content_sha256: String,
    pub page_count: u32,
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

pub fn inspect_pdf_fd(raw_fd: i32) -> Result<DocumentSummary, MonkCoreError> {
    let mut file = file_from_android_fd(raw_fd)?;
    let mut hasher = Sha256::new();
    let mut buffer = Vec::new();
    file.read_to_end(&mut buffer).map_err(|_| MonkCoreError::IoFailure)?;
    hasher.update(&buffer);
    let sha_hex = format!("{:x}", hasher.finalize());

    let doc = lopdf::Document::load_mem(&buffer).map_err(|_| MonkCoreError::PdfParseError)?;
    let page_count = doc.get_pages().len() as u32;

    Ok(DocumentSummary {
        content_sha256: sha_hex,
        page_count,
    })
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
