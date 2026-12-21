//! Pure-Rust PDF Monk GUI library crate (shared by Linux desktop binary & Android NativeActivity).

pub mod app;
pub mod theme;

pub use app::PdfMonkApp;

#[cfg(target_os = "android")]
#[no_mangle]
fn android_main(app: android_activity::AndroidApp) {
    let options = eframe::NativeOptions {
        android_app: Some(app),
        ..Default::default()
    };
    let _ = eframe::run_native(
        "PDF Monk",
        options,
        Box::new(|cc| Ok(Box::new(PdfMonkApp::new(cc)))),
    );
}
