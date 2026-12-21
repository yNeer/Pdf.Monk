//! Desktop Linux entrypoint for the pure-Rust PDF Monk egui application.

fn main() -> eframe::Result<()> {
    let options = eframe::NativeOptions {
        viewport: egui::ViewportBuilder::default()
            .with_title("PDF Monk — Pure Rust Studio")
            .with_inner_size([980.0, 720.0])
            .with_min_inner_size([400.0, 560.0]),
        ..Default::default()
    };
    eframe::run_native(
        "PDF Monk",
        options,
        Box::new(|cc| Ok(Box::new(pdf_monk_app::PdfMonkApp::new(cc)))),
    )
}
