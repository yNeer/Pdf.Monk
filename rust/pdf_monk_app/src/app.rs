//! Full pure-Rust UI for PDF Monk built on `egui` / `eframe`.
//! Preserves PDF Monk's Calm Saffron Light & Dark Obsidian palette, layout, and PdfCraft-style
//! reader ergonomics (Home, Tools, Vault, Reader w/ Search + Doodle/ShapeSnap + Bookmarks + Info,
//! About w/ GitHub link, and dedicated Open-Source & Inspirations screen).

use crate::theme::{format_bytes, MonkPalette, AMBER, COBALT, EMERALD, SAFFRON, SAFFRON_DEEP};
use egui::{
    Align, Color32, CornerRadius, Frame, Layout, Margin, Painter, Pos2, RichText, ScrollArea,
    Sense, Stroke, Vec2,
};
use pdf_monk_core::credits::{self, OpenSourceCategory};
use pdf_monk_core::ops::{self, MetadataUpdate, PdfFormFieldInfo, PdfOutlineEntry};
use pdf_monk_core::vault::{VaultEntry, VaultState};
use pdf_monk_core::{
    inspect_pdf_bytes, search_text_normalized, snap_stroke_points, DocumentDetails, NormPoint,
};
use std::fs;
use std::path::PathBuf;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
enum Screen {
    Home,
    Tools,
    Vault,
    Reader,
    About,
    OpenSource,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
enum ReaderTab {
    Text,
    Search,
    Doodle,
    Bookmarks,
    Info,
}

#[derive(Debug, Clone)]
struct DoodleStroke {
    points: Vec<NormPoint>,
    color: Color32,
    snapped_kind: Option<String>,
}

struct ActiveDocument {
    entry: VaultEntry,
    details: DocumentDetails,
    page_texts: Vec<String>,
    outline: Vec<PdfOutlineEntry>,
    forms: Vec<PdfFormFieldInfo>,
    current_page: usize,
    zoom: f32,
    tab: ReaderTab,
    search_query: String,
    case_sensitive: bool,
    whole_words: bool,
    bookmark_draft: String,
    doodle_strokes: Vec<DoodleStroke>,
    active_stroke: Vec<NormPoint>,
    shape_snap_enabled: bool,
}

fn one_line_stat(ui: &mut egui::Ui, pal: MonkPalette, text: &str, accent: Color32) {
    Frame::new()
        .fill(pal.card.gamma_multiply(0.88))
        .stroke(Stroke::new(0.8_f32, pal.border))
        .corner_radius(CornerRadius::same(12))
        .inner_margin(Margin::symmetric(12, 7))
        .show(ui, |ui| {
            ui.horizontal(|ui| {
                let (dot_rect, _) = ui.allocate_exact_size(Vec2::splat(7.0), Sense::hover());
                ui.painter().circle_filled(dot_rect.center(), 3.5, accent);
                ui.label(RichText::new(text).small().color(pal.muted));
            });
        });
}

fn card(ui: &mut egui::Ui, pal: MonkPalette, add_contents: impl FnOnce(&mut egui::Ui)) {
    Frame::new()
        .fill(pal.card)
        .stroke(Stroke::new(0.9_f32, pal.border))
        .corner_radius(CornerRadius::same(16))
        .inner_margin(Margin::same(16))
        .show(ui, add_contents);
}

fn tag_badge(ui: &mut egui::Ui, text: &str, accent: Color32) {
    Frame::new()
        .fill(accent.gamma_multiply(0.16))
        .stroke(Stroke::new(0.7_f32, accent.gamma_multiply(0.45)))
        .corner_radius(CornerRadius::same(8))
        .inner_margin(Margin::symmetric(7, 2))
        .show(ui, |ui| {
            ui.label(RichText::new(text).small().strong().color(accent));
        });
}

pub struct PdfMonkApp {
    screen: Screen,
    dark_mode: bool,
    vault_path: PathBuf,
    vault: VaultState,
    toast: Option<String>,
    home_search: String,

    vault_folder_filter: String,
    vault_search: String,
    vault_import_path: String,
    vault_import_folder: String,

    tool_new_title: String,
    tool_new_text: String,
    tool_new_out: String,
    tool_merge_inputs: String,
    tool_merge_out: String,
    tool_input: String,
    tool_pages: String,
    tool_rotate_deg: i64,
    tool_split_every: u32,
    tool_out: String,
    tool_meta_title: String,
    tool_meta_author: String,

    active_doc: Option<ActiveDocument>,

    oss_search: String,
    oss_category: Option<OpenSourceCategory>,
}

impl PdfMonkApp {
    pub fn new(_cc: &eframe::CreationContext<'_>) -> Self {
        let vault_path = VaultState::default_storage_path();
        let vault = VaultState::load_from(&vault_path);
        Self {
            screen: Screen::Home,
            dark_mode: false,
            vault_path,
            vault,
            toast: None,
            home_search: String::new(),
            vault_folder_filter: "All".to_string(),
            vault_search: String::new(),
            vault_import_path: String::new(),
            vault_import_folder: "Quick Access".to_string(),
            tool_new_title: "PDF Monk Note".to_string(),
            tool_new_text: "Hello from PDF Monk pure-Rust engine!\nOffline, fast, and atomic.".to_string(),
            tool_new_out: "monk_note.pdf".to_string(),
            tool_merge_inputs: String::new(),
            tool_merge_out: "merged.pdf".to_string(),
            tool_input: String::new(),
            tool_pages: "1".to_string(),
            tool_rotate_deg: 90,
            tool_split_every: 1,
            tool_out: "output.pdf".to_string(),
            tool_meta_title: String::new(),
            tool_meta_author: String::new(),
            active_doc: None,
            oss_search: String::new(),
            oss_category: None,
        }
    }

    fn palette(&self) -> MonkPalette {
        if self.dark_mode {
            MonkPalette::dark()
        } else {
            MonkPalette::light()
        }
    }

    fn save_vault(&mut self) {
        if let Err(e) = self.vault.save_atomic(&self.vault_path) {
            self.toast = Some(format!("Vault save failed: {e}"));
        }
    }

    fn open_url(&mut self, url: &str) {
        if let Err(e) = open::that(url) {
            self.toast = Some(format!("Open URL manually ({url}): {e}"));
        }
    }

    fn open_document(&mut self, entry: VaultEntry) {
        let path = PathBuf::from(&entry.file_path);
        let bytes = match fs::read(&path) {
            Ok(b) => b,
            Err(e) => {
                self.toast = Some(format!("Cannot read file: {e}"));
                return;
            }
        };
        let details = match inspect_pdf_bytes(bytes) {
            Ok(d) => d,
            Err(e) => {
                self.toast = Some(format!("Invalid PDF: {e}"));
                return;
            }
        };
        let page_texts = ops::extract_text_pages(&path).unwrap_or_default();
        let outline = ops::extract_outline(&path).unwrap_or_default();
        let forms = ops::list_form_fields(&path).unwrap_or_default();
        let saved = self.vault.reader_state_by_sha.get(&details.content_sha256);
        let max_idx = details.page_count.saturating_sub(1) as usize;
        let current_page = saved
            .map(|s| (s.last_page as usize).min(max_idx))
            .unwrap_or(0);
        let zoom = saved.map(|s| s.zoom_scale).unwrap_or(1.0);
        self.active_doc = Some(ActiveDocument {
            entry,
            details,
            page_texts,
            outline,
            forms,
            current_page,
            zoom,
            tab: ReaderTab::Text,
            search_query: String::new(),
            case_sensitive: false,
            whole_words: false,
            bookmark_draft: String::new(),
            doodle_strokes: Vec::new(),
            active_stroke: Vec::new(),
            shape_snap_enabled: true,
        });
        self.screen = Screen::Reader;
    }

    fn render_top_bar(&mut self, ctx: &egui::Context, pal: MonkPalette) {
        egui::TopBottomPanel::top("monk_top_bar")
            .frame(
                Frame::new()
                    .fill(pal.card)
                    .stroke(Stroke::new(0.8_f32, pal.border))
                    .inner_margin(Margin::symmetric(16, 10)),
            )
            .show(ctx, |ui| {
                ui.horizontal(|ui| {
                    ui.label(RichText::new("PDF Monk").size(20.0).strong().color(pal.text));
                    tag_badge(ui, "RUST CORE", SAFFRON);
                    tag_badge(ui, "100% OFFLINE", EMERALD);
                    ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                        let theme_label = if self.dark_mode { "Light" } else { "Dark" };
                        if ui.button(theme_label).clicked() {
                            self.dark_mode = !self.dark_mode;
                        }
                        if self.screen == Screen::OpenSource && ui.button("← About").clicked() {
                            self.screen = Screen::About;
                        }
                        if self.screen == Screen::Reader && ui.button("← Vault").clicked() {
                            self.screen = Screen::Vault;
                        }
                    });
                });
            });
    }

    fn render_bottom_nav(&mut self, ctx: &egui::Context, pal: MonkPalette) {
        egui::TopBottomPanel::bottom("monk_bottom_nav")
            .frame(
                Frame::new()
                    .fill(pal.card)
                    .stroke(Stroke::new(0.8_f32, pal.border))
                    .inner_margin(Margin::symmetric(16, 8)),
            )
            .show(ctx, |ui| {
                ui.horizontal(|ui| {
                    let nav = [
                        (Screen::Home, "Home"),
                        (Screen::Tools, "Tools"),
                        (Screen::Vault, "Vault"),
                        (Screen::About, "About"),
                    ];
                    let btn_w = (ui.available_width() - 24.0) / nav.len() as f32;
                    for (target, label) in nav {
                        let active = self.screen == target
                            || (target == Screen::About && self.screen == Screen::OpenSource)
                            || (target == Screen::Vault && self.screen == Screen::Reader);
                        let text = RichText::new(label)
                            .strong()
                            .color(if active { Color32::WHITE } else { pal.text });
                        let btn = egui::Button::new(text)
                            .fill(if active { SAFFRON } else { pal.card_elevated })
                            .corner_radius(CornerRadius::same(12))
                            .min_size(Vec2::new(btn_w.max(64.0), 34.0));
                        if ui.add(btn).clicked() {
                            self.screen = target;
                        }
                    }
                });
            });
    }

    fn render_home(&mut self, ui: &mut egui::Ui, pal: MonkPalette) {
        Frame::new()
            .fill(SAFFRON)
            .corner_radius(CornerRadius::same(20))
            .inner_margin(Margin::same(22))
            .show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.label(
                    RichText::new("PURE RUST  •  ZERO CLOUD  •  100% OFFLINE")
                        .small()
                        .strong()
                        .color(Color32::from_rgba_unmultiplied(255, 255, 255, 225)),
                );
                ui.add_space(6.0);
                ui.label(
                    RichText::new("Every PDF tool,\nin one calm Rust vault.")
                        .size(26.0)
                        .strong()
                        .color(Color32::WHITE),
                );
                ui.add_space(8.0);
                if ui
                    .add(
                        egui::Button::new(RichText::new("Create or Merge PDF →").strong().color(SAFFRON_DEEP))
                            .fill(Color32::WHITE)
                            .corner_radius(CornerRadius::same(18))
                            .min_size(Vec2::new(180.0, 36.0)),
                    )
                    .clicked()
                {
                    self.screen = Screen::Tools;
                }
            });

        ui.add_space(10.0);
        let status = if self.vault.documents.is_empty() {
            "Empty vault ready · Pure-Rust engine active · 0 bytes leave this device".to_string()
        } else {
            format!(
                "{} PDFs · {} pages · {} on-device · 0 bytes uploaded",
                self.vault.documents.len(),
                self.vault.total_pages(),
                format_bytes(self.vault.total_bytes())
            )
        };
        one_line_stat(ui, pal, &status, EMERALD);

        ui.add_space(10.0);
        ui.horizontal(|ui| {
            ui.label(RichText::new("Quick Actions").strong());
            if ui.button("Tools Studio").clicked() {
                self.screen = Screen::Tools;
            }
            if ui.button("Open Vault").clicked() {
                self.screen = Screen::Vault;
            }
            if ui.button("About & GitHub").clicked() {
                self.screen = Screen::About;
            }
            if ui.button("Open-Source & Credits").clicked() {
                self.screen = Screen::OpenSource;
            }
        });

        ui.add_space(10.0);
        ui.horizontal(|ui| {
            ui.label("Spotlight search:");
            ui.text_edit_singleline(&mut self.home_search);
        });

        ui.add_space(10.0);
        ui.label(RichText::new("Recent in Vault").size(16.0).strong());
        let q = self.home_search.trim().to_lowercase();
        let docs: Vec<VaultEntry> = self
            .vault
            .documents
            .iter()
            .filter(|d| {
                q.is_empty()
                    || d.file_name.to_lowercase().contains(&q)
                    || d.folder_name.to_lowercase().contains(&q)
            })
            .take(5)
            .cloned()
            .collect();

        if docs.is_empty() {
            card(ui, pal, |ui| {
                ui.label(
                    RichText::new("No documents yet. Create a text PDF in Tools or register a PDF path in Vault.")
                        .color(pal.muted),
                );
            });
        } else {
            let mut to_open: Option<VaultEntry> = None;
            for doc in docs {
                card(ui, pal, |ui| {
                    ui.horizontal(|ui| {
                        ui.vertical(|ui| {
                            ui.label(RichText::new(&doc.file_name).strong());
                            ui.label(
                                RichText::new(format!(
                                    "{} · {}p · {}",
                                    doc.folder_name,
                                    doc.page_count,
                                    format_bytes(doc.size_bytes)
                                ))
                                .small()
                                .color(pal.muted),
                            );
                        });
                        ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                            if ui.button("Open").clicked() {
                                to_open = Some(doc.clone());
                            }
                            tag_badge(ui, &doc.action_tag, SAFFRON);
                        });
                    });
                });
                ui.add_space(6.0);
            }
            if let Some(entry) = to_open {
                self.open_document(entry);
            }
        }
    }

    fn render_tools(&mut self, ui: &mut egui::Ui, pal: MonkPalette) {
        ui.label(RichText::new("Pure-Rust PDF Tools").size(22.0).strong());
        one_line_stat(
            ui,
            pal,
            "All operations execute natively in pure Rust (`lopdf`) with atomic temp+fsync+rename saves",
            EMERALD,
        );
        ui.add_space(10.0);

        let mut new_toast: Option<String> = None;
        let mut need_save = false;

        card(ui, pal, |ui| {
            ui.label(RichText::new("Create A4 Text PDF").strong().color(SAFFRON));
            ui.horizontal(|ui| {
                ui.label("Title:");
                ui.text_edit_singleline(&mut self.tool_new_title);
                ui.label("Output:");
                ui.text_edit_singleline(&mut self.tool_new_out);
            });
            ui.add(
                egui::TextEdit::multiline(&mut self.tool_new_text)
                    .desired_rows(3)
                    .desired_width(f32::INFINITY),
            );
            if ui.button("Generate PDF & Add to Vault").clicked() {
                let out_path = PathBuf::from(self.tool_new_out.trim());
                match ops::create_text_pdf_file(&self.tool_new_title, &self.tool_new_text, &out_path) {
                    Ok(sz) => {
                        let _ = self.vault.register_file(&out_path, "Quick Access", "Created");
                        need_save = true;
                        new_toast = Some(format!("Created {} ({sz} bytes)", out_path.display()));
                    }
                    Err(e) => new_toast = Some(format!("Create failed: {e}")),
                }
            }
        });
        ui.add_space(8.0);

        card(ui, pal, |ui| {
            ui.label(RichText::new("Merge PDFs (comma-separated paths)").strong().color(COBALT));
            ui.text_edit_singleline(&mut self.tool_merge_inputs);
            ui.horizontal(|ui| {
                ui.label("Output:");
                ui.text_edit_singleline(&mut self.tool_merge_out);
                if ui.button("Merge").clicked() {
                    let inputs: Vec<PathBuf> = self
                        .tool_merge_inputs
                        .split(',')
                        .map(|s| s.trim())
                        .filter(|s| !s.is_empty())
                        .map(PathBuf::from)
                        .collect();
                    let out = PathBuf::from(self.tool_merge_out.trim());
                    match ops::merge_pdf_files(&inputs, &out) {
                        Ok(pages) => {
                            let _ = self.vault.register_file(&out, "Work", "Merged");
                            need_save = true;
                            new_toast = Some(format!("Merged {pages} pages -> {}", out.display()));
                        }
                        Err(e) => new_toast = Some(format!("Merge failed: {e}")),
                    }
                }
            });
        });
        ui.add_space(8.0);

        card(ui, pal, |ui| {
            ui.label(RichText::new("Organize, Rotate, Split & Optimize").strong().color(AMBER));
            ui.horizontal(|ui| {
                ui.label("Input PDF:");
                ui.text_edit_singleline(&mut self.tool_input);
                ui.label("Output PDF/Dir:");
                ui.text_edit_singleline(&mut self.tool_out);
            });
            ui.horizontal(|ui| {
                ui.label("Pages (e.g. 1,3-5 or all):");
                ui.text_edit_singleline(&mut self.tool_pages);
                ui.label("Rotate°:");
                ui.add(egui::DragValue::new(&mut self.tool_rotate_deg).speed(90));
                ui.label("Split every:");
                ui.add(egui::DragValue::new(&mut self.tool_split_every).range(1..=100));
            });
            ui.horizontal_wrapped(|ui| {
                let inp = PathBuf::from(self.tool_input.trim());
                let out = PathBuf::from(self.tool_out.trim());
                if ui.button("Extract Pages").clicked() {
                    new_toast = Some(match ops::extract_pages_to_file(&inp, &self.tool_pages, &out) {
                        Ok(n) => format!("Extracted {n} page(s) -> {}", out.display()),
                        Err(e) => format!("Extract failed: {e}"),
                    });
                }
                if ui.button("Delete Pages").clicked() {
                    new_toast = Some(match ops::delete_pages_to_file(&inp, &self.tool_pages, &out) {
                        Ok(n) => format!("Saved {n} page(s) -> {}", out.display()),
                        Err(e) => format!("Delete failed: {e}"),
                    });
                }
                if ui.button("Rotate Pages").clicked() {
                    new_toast = Some(
                        match ops::rotate_pages_to_file(&inp, &self.tool_pages, self.tool_rotate_deg, &out) {
                            Ok(n) => format!("Rotated {n} page(s) -> {}", out.display()),
                            Err(e) => format!("Rotate failed: {e}"),
                        },
                    );
                }
                if ui.button("Split Every N").clicked() {
                    new_toast = Some(match ops::split_pdf_every_n(&inp, self.tool_split_every, &out) {
                        Ok(files) => format!("Split into {} file(s) in {}", files.len(), out.display()),
                        Err(e) => format!("Split failed: {e}"),
                    });
                }
                if ui.button("Optimize / Compress").clicked() {
                    new_toast = Some(match ops::optimize_pdf_file(&inp, &out) {
                        Ok((a, b)) => format!("Optimized {a} -> {b} bytes"),
                        Err(e) => format!("Optimize failed: {e}"),
                    });
                }
            });
            ui.separator();
            ui.horizontal(|ui| {
                ui.label("Meta Title:");
                ui.text_edit_singleline(&mut self.tool_meta_title);
                ui.label("Author:");
                ui.text_edit_singleline(&mut self.tool_meta_author);
                if ui.button("Save Metadata").clicked() {
                    let inp = PathBuf::from(self.tool_input.trim());
                    let out = PathBuf::from(self.tool_out.trim());
                    let upd = MetadataUpdate {
                        title: Some(self.tool_meta_title.clone()),
                        author: Some(self.tool_meta_author.clone()),
                        ..Default::default()
                    };
                    new_toast = Some(match ops::set_metadata_to_file(&inp, &upd, &out) {
                        Ok(sz) => format!("Metadata updated ({sz} bytes)"),
                        Err(e) => format!("Metadata update failed: {e}"),
                    });
                }
            });
        });

        if let Some(msg) = new_toast {
            self.toast = Some(msg);
        }
        if need_save {
            self.save_vault();
        }
    }

    fn render_vault(&mut self, ui: &mut egui::Ui, pal: MonkPalette) {
        ui.label(RichText::new("Offline Rust Vault").size(22.0).strong());
        one_line_stat(
            ui,
            pal,
            &format!(
                "{} PDFs · {} pages · {} · {} starred",
                self.vault.documents.len(),
                self.vault.total_pages(),
                format_bytes(self.vault.total_bytes()),
                self.vault.favorite_count()
            ),
            EMERALD,
        );
        ui.add_space(8.0);

        let mut need_save = false;
        let mut new_toast: Option<String> = None;

        card(ui, pal, |ui| {
            ui.horizontal(|ui| {
                ui.label("Import PDF path:");
                ui.text_edit_singleline(&mut self.vault_import_path);
                ui.label("Folder:");
                ui.text_edit_singleline(&mut self.vault_import_folder);
                if ui.button("Add to Vault").clicked() {
                    let path = PathBuf::from(self.vault_import_path.trim());
                    match self.vault.register_file(&path, &self.vault_import_folder, "Imported") {
                        Ok(entry) => {
                            self.vault_import_path.clear();
                            need_save = true;
                            new_toast = Some(format!("Added {}", entry.file_name));
                        }
                        Err(e) => new_toast = Some(format!("Import failed: {e}")),
                    }
                }
            });
        });
        ui.add_space(8.0);

        ui.horizontal_wrapped(|ui| {
            let mut folders = vec!["All".to_string()];
            folders.extend(self.vault.folders.clone());
            for f in folders {
                let selected = self.vault_folder_filter == f;
                if ui.selectable_label(selected, &f).clicked() {
                    self.vault_folder_filter = f;
                }
            }
            ui.separator();
            ui.label("Search:");
            ui.text_edit_singleline(&mut self.vault_search);
        });
        ui.add_space(8.0);

        let q = self.vault_search.trim().to_lowercase();
        let docs: Vec<VaultEntry> = self
            .vault
            .documents
            .iter()
            .filter(|d| {
                let ok_folder = self.vault_folder_filter == "All"
                    || d.folder_name.eq_ignore_ascii_case(&self.vault_folder_filter);
                let ok_q = q.is_empty()
                    || d.file_name.to_lowercase().contains(&q)
                    || d.folder_name.to_lowercase().contains(&q)
                    || d.action_tag.to_lowercase().contains(&q);
                ok_folder && ok_q
            })
            .cloned()
            .collect();

        let mut to_open: Option<VaultEntry> = None;
        if docs.is_empty() {
            card(ui, pal, |ui| {
                ui.label(RichText::new("No PDFs match the current filter.").color(pal.muted));
            });
        } else {
            for doc in docs {
                card(ui, pal, |ui| {
                    ui.horizontal(|ui| {
                        ui.vertical(|ui| {
                            ui.label(RichText::new(&doc.file_name).strong());
                            ui.label(
                                RichText::new(format!(
                                    "{} · {}p · {} · {}",
                                    doc.folder_name,
                                    doc.page_count,
                                    format_bytes(doc.size_bytes),
                                    &doc.sha256[..doc.sha256.len().min(10)]
                                ))
                                .small()
                                .color(pal.muted),
                            );
                        });
                        ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                            if ui.button("Delete").clicked() {
                                self.vault.remove_document(doc.id);
                                need_save = true;
                            }
                            let star = if doc.is_favorite { "★" } else { "☆" };
                            if ui.button(star).clicked() {
                                self.vault.toggle_favorite(doc.id);
                                need_save = true;
                            }
                            if ui.button("Read").clicked() {
                                to_open = Some(doc.clone());
                            }
                        });
                    });
                });
                ui.add_space(6.0);
            }
        }

        if let Some(msg) = new_toast {
            self.toast = Some(msg);
        }
        if need_save {
            self.save_vault();
        }
        if let Some(entry) = to_open {
            self.open_document(entry);
        }
    }

    fn render_reader(&mut self, ui: &mut egui::Ui, pal: MonkPalette) {
        let mut need_save = false;
        {
            let Some(ref mut doc) = self.active_doc else {
                ui.label("No document open. Select one from Vault.");
                return;
            };

            let total = doc.details.page_count.max(1) as usize;
            let progress = (doc.current_page + 1) as f32 / total as f32;
            ui.horizontal(|ui| {
                ui.label(RichText::new(&doc.entry.file_name).size(18.0).strong());
                ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                    ui.label(format!("Page {} / {}", doc.current_page + 1, total));
                    if ui.button("Next →").clicked() && doc.current_page + 1 < total {
                        doc.current_page += 1;
                        self.vault.remember_reader_progress(
                            &doc.details.content_sha256,
                            doc.current_page as u32,
                            doc.zoom,
                        );
                    }
                    if ui.button("← Prev").clicked() && doc.current_page > 0 {
                        doc.current_page -= 1;
                        self.vault.remember_reader_progress(
                            &doc.details.content_sha256,
                            doc.current_page as u32,
                            doc.zoom,
                        );
                    }
                });
            });
            ui.add(egui::ProgressBar::new(progress).fill(SAFFRON).desired_height(4.0));
            ui.add_space(6.0);

            ui.horizontal(|ui| {
                for (tab, label) in [
                    (ReaderTab::Text, "Text"),
                    (ReaderTab::Search, "Search"),
                    (ReaderTab::Doodle, "Doodle & ShapeSnap"),
                    (ReaderTab::Bookmarks, "Bookmarks"),
                    (ReaderTab::Info, "Properties & Forms"),
                ] {
                    if ui.selectable_label(doc.tab == tab, label).clicked() {
                        doc.tab = tab;
                    }
                }
            });
            ui.separator();

            match doc.tab {
                ReaderTab::Text => {
                    let text = doc
                        .page_texts
                        .get(doc.current_page)
                        .map(|s| s.as_str())
                        .unwrap_or("(No extractable text stream on this page.)");
                    Frame::new()
                        .fill(pal.card)
                        .stroke(Stroke::new(0.8_f32, pal.border))
                        .corner_radius(CornerRadius::same(14))
                        .inner_margin(Margin::same(18))
                        .show(ui, |ui| {
                            ui.label(RichText::new(text).size(14.5 * doc.zoom.clamp(0.7, 2.0)));
                        });
                }
                ReaderTab::Search => {
                    ui.horizontal(|ui| {
                        ui.label("Find:");
                        ui.text_edit_singleline(&mut doc.search_query);
                        ui.checkbox(&mut doc.case_sensitive, "Aa");
                        ui.checkbox(&mut doc.whole_words, "Whole word");
                    });
                    let q = doc.search_query.trim().to_string();
                    if !q.is_empty() {
                        let mut total_hits = 0usize;
                        let mut jumps = Vec::new();
                        for (pidx, ptext) in doc.page_texts.iter().enumerate() {
                            let spans = search_text_normalized(
                                ptext.clone(),
                                q.clone(),
                                doc.case_sensitive,
                                doc.whole_words,
                            );
                            if !spans.is_empty() {
                                total_hits += spans.len();
                                jumps.push((pidx, spans.len(), spans[0].clone(), ptext.clone()));
                            }
                        }
                        ui.label(format!("{total_hits} match(es) across {} page(s)", jumps.len()));
                        for (pidx, count, first, text) in jumps {
                            let chars: Vec<char> = text.chars().collect();
                            let s = (first.start_char as usize).saturating_sub(24);
                            let e = ((first.end_char as usize) + 36).min(chars.len());
                            let snippet: String = chars[s..e].iter().collect();
                            ui.horizontal(|ui| {
                                if ui.button(format!("Page {} ({count})", pidx + 1)).clicked() {
                                    doc.current_page = pidx;
                                    doc.tab = ReaderTab::Text;
                                }
                                ui.label(RichText::new(snippet).small().color(pal.muted));
                            });
                        }
                    }
                }
                ReaderTab::Doodle => {
                    ui.horizontal(|ui| {
                        ui.checkbox(&mut doc.shape_snap_enabled, "ShapeSnap (Line / Rect / Oval)");
                        if ui.button("Undo").clicked() {
                            doc.doodle_strokes.pop();
                        }
                        if ui.button("Clear").clicked() {
                            doc.doodle_strokes.clear();
                        }
                        ui.label(format!("{} strokes", doc.doodle_strokes.len()));
                    });
                    let desired = Vec2::new(ui.available_width(), 340.0);
                    let (rect, resp) = ui.allocate_exact_size(desired, Sense::drag());
                    let painter: Painter = ui.painter_at(rect);
                    painter.rect_filled(rect, CornerRadius::same(14), Color32::WHITE);
                    painter.rect_stroke(
                        rect,
                        CornerRadius::same(14),
                        Stroke::new(1.0_f32, pal.border),
                        egui::StrokeKind::Inside,
                    );
                    if resp.dragged() {
                        if let Some(pos) = resp.interact_pointer_pos() {
                            let nx = ((pos.x - rect.left()) / rect.width()).clamp(0.0, 1.0);
                            let ny = ((pos.y - rect.top()) / rect.height()).clamp(0.0, 1.0);
                            doc.active_stroke.push(NormPoint { x: nx, y: ny });
                        }
                    }
                    if resp.drag_stopped() && !doc.active_stroke.is_empty() {
                        let raw = std::mem::take(&mut doc.active_stroke);
                        let (pts, kind) = if doc.shape_snap_enabled {
                            if let Some(s) = snap_stroke_points(raw.clone()) {
                                (s.points, Some(s.kind))
                            } else {
                                (raw, None)
                            }
                        } else {
                            (raw, None)
                        };
                        doc.doodle_strokes.push(DoodleStroke {
                            points: pts,
                            color: SAFFRON,
                            snapped_kind: kind,
                        });
                    }
                    for stroke in &doc.doodle_strokes {
                        let pts: Vec<Pos2> = stroke
                            .points
                            .iter()
                            .map(|p| {
                                Pos2::new(
                                    rect.left() + p.x * rect.width(),
                                    rect.top() + p.y * rect.height(),
                                )
                            })
                            .collect();
                        if pts.len() >= 2 {
                            painter.add(egui::Shape::line(pts, Stroke::new(3.0_f32, stroke.color)));
                        }
                        if let Some(ref k) = stroke.snapped_kind {
                            if let Some(first) = stroke.points.first() {
                                painter.text(
                                    Pos2::new(
                                        rect.left() + first.x * rect.width(),
                                        rect.top() + first.y * rect.height() - 10.0,
                                    ),
                                    egui::Align2::LEFT_BOTTOM,
                                    k,
                                    egui::FontId::proportional(11.0),
                                    EMERALD,
                                );
                            }
                        }
                    }
                    if doc.active_stroke.len() >= 2 {
                        let pts: Vec<Pos2> = doc
                            .active_stroke
                            .iter()
                            .map(|p| {
                                Pos2::new(
                                    rect.left() + p.x * rect.width(),
                                    rect.top() + p.y * rect.height(),
                                )
                            })
                            .collect();
                        painter.add(egui::Shape::line(pts, Stroke::new(3.0_f32, SAFFRON_DEEP)));
                    }
                }
                ReaderTab::Bookmarks => {
                    ui.horizontal(|ui| {
                        ui.label("Label:");
                        ui.text_edit_singleline(&mut doc.bookmark_draft);
                        if ui.button("Toggle Bookmark on Current Page").clicked() {
                            let lbl = if doc.bookmark_draft.trim().is_empty() {
                                format!("Page {}", doc.current_page + 1)
                            } else {
                                doc.bookmark_draft.clone()
                            };
                            self.vault.toggle_bookmark(
                                &doc.details.content_sha256,
                                doc.current_page as u32,
                                &lbl,
                            );
                            doc.bookmark_draft.clear();
                            need_save = true;
                        }
                    });
                    let bms = self.vault.bookmarks_for(&doc.details.content_sha256).to_vec();
                    for b in bms {
                        ui.horizontal(|ui| {
                            if ui.button(format!("p.{} — {}", b.page_index + 1, b.name)).clicked() {
                                doc.current_page = b.page_index as usize;
                                doc.tab = ReaderTab::Text;
                            }
                        });
                    }
                    if !doc.outline.is_empty() {
                        ui.separator();
                        ui.label(RichText::new("Embedded Outline").strong());
                        for o in &doc.outline {
                            if ui.button(format!("p.{} — {}", o.page_index + 1, o.title)).clicked() {
                                doc.current_page = o.page_index as usize;
                                doc.tab = ReaderTab::Text;
                            }
                        }
                    }
                }
                ReaderTab::Info => {
                    let d = &doc.details;
                    ui.label(format!("PDF Version: {}", d.pdf_version));
                    ui.label(format!("SHA-256: {}", d.content_sha256));
                    ui.label(format!("Title: {}", d.title));
                    ui.label(format!("Author: {}", d.author));
                    ui.label(format!(
                        "Encrypted: {} | Tagged: {} | Outline: {}",
                        d.is_encrypted, d.is_tagged, d.has_outline
                    ));
                    ui.label(format!(
                        "Form Fields: {} | Attachments: {}",
                        d.form_field_count, d.attachment_count
                    ));
                    if !doc.forms.is_empty() {
                        ui.separator();
                        ui.label(RichText::new("AcroForm Fields").strong());
                        for f in &doc.forms {
                            ui.label(format!("[{}] {} = {:?}", f.field_type, f.name, f.value));
                        }
                    }
                }
            }
        }
        if need_save {
            self.save_vault();
        }
    }

    fn render_about(&mut self, ui: &mut egui::Ui, pal: MonkPalette) {
        card(ui, pal, |ui| {
            ui.vertical_centered(|ui| {
                ui.label(RichText::new(credits::APP_STUDIO_NAME).size(26.0).strong());
                ui.label(
                    RichText::new(format!(
                        "Version {} (Build {}) · {}",
                        credits::APP_VERSION,
                        credits::APP_BUILD,
                        credits::APP_PACKAGE_ID
                    ))
                    .color(pal.muted),
                );
                ui.add_space(6.0);
                ui.horizontal_wrapped(|ui| {
                    tag_badge(ui, "PURE RUST", SAFFRON);
                    tag_badge(ui, "100% OFFLINE", EMERALD);
                    tag_badge(ui, credits::APP_LICENSE, COBALT);
                });
                ui.add_space(6.0);
                ui.label("Private offline PDF workbench written in pure Rust with atomic crash-safe saves, zero cloud uploads, and zero telemetry.");
            });
        });
        ui.add_space(8.0);

        one_line_stat(
            ui,
            pal,
            &format!(
                "{} PDFs · {} pages · {} local · pdf_monk_core native Rust",
                self.vault.documents.len(),
                self.vault.total_pages(),
                format_bytes(self.vault.total_bytes())
            ),
            EMERALD,
        );
        ui.add_space(8.0);

        let mut url_to_open: Option<&'static str> = None;
        let mut copy_repo = false;
        card(ui, pal, |ui| {
            ui.label(RichText::new("GitHub & Downloads").strong());
            ui.label(RichText::new(credits::REPO_URL).color(COBALT));
            ui.horizontal(|ui| {
                if ui.button("Open yNeer/Pdf.Monk on GitHub").clicked() {
                    url_to_open = Some(credits::REPO_URL);
                }
                if ui.button("Releases").clicked() {
                    url_to_open = Some(credits::RELEASES_URL);
                }
                if ui.button("Issues").clicked() {
                    url_to_open = Some(credits::ISSUES_URL);
                }
                if ui.button("Copy Link").clicked() {
                    copy_repo = true;
                }
            });
        });
        if let Some(u) = url_to_open {
            self.open_url(u);
        }
        if copy_repo {
            ui.ctx().copy_text(credits::REPO_URL.to_string());
            self.toast = Some("GitHub link copied".to_string());
        }
        ui.add_space(8.0);

        let mut open_oss = false;
        card(ui, pal, |ui| {
            ui.horizontal(|ui| {
                ui.vertical(|ui| {
                    ui.label(RichText::new("Open-Source & Inspirations").strong());
                    ui.label(
                        RichText::new(format!(
                            "{} libraries, Rust crates & tools · {} inspired apps",
                            credits::LIBRARIES.len(),
                            credits::INSPIRATIONS.len()
                        ))
                        .small()
                        .color(pal.muted),
                    );
                });
                ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                    if ui.button("View All →").clicked() {
                        open_oss = true;
                    }
                });
            });
        });
        if open_oss {
            self.screen = Screen::OpenSource;
        }
    }

    fn render_open_source(&mut self, ui: &mut egui::Ui, pal: MonkPalette) {
        ui.label(RichText::new("Open-Source & Inspirations").size(22.0).strong());
        one_line_stat(
            ui,
            pal,
            &format!(
                "{} open-source packages · {} inspirations · Zero AGPL",
                credits::LIBRARIES.len(),
                credits::INSPIRATIONS.len()
            ),
            EMERALD,
        );
        ui.add_space(8.0);

        ui.horizontal(|ui| {
            ui.label("Filter:");
            ui.text_edit_singleline(&mut self.oss_search);
            if ui.button("← Back to About").clicked() {
                self.screen = Screen::About;
            }
        });
        ui.horizontal_wrapped(|ui| {
            if ui.selectable_label(self.oss_category.is_none(), "All").clicked() {
                self.oss_category = None;
            }
            for cat in OpenSourceCategory::ALL {
                if ui.selectable_label(self.oss_category == Some(cat), cat.label()).clicked() {
                    self.oss_category = Some(cat);
                }
            }
        });
        ui.add_space(8.0);

        let mut url_to_open: Option<&'static str> = None;
        let q = self.oss_search.trim().to_lowercase();
        for item in credits::LIBRARIES {
            if self.oss_category.is_some() && self.oss_category != Some(item.category) {
                continue;
            }
            if !q.is_empty()
                && !item.name.to_lowercase().contains(&q)
                && !item.license.to_lowercase().contains(&q)
                && !item.purpose.to_lowercase().contains(&q)
            {
                continue;
            }
            card(ui, pal, |ui| {
                ui.horizontal(|ui| {
                    ui.label(RichText::new(item.name).strong());
                    tag_badge(ui, item.version, COBALT);
                    tag_badge(ui, item.license, EMERALD);
                    ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                        if ui.button("Open ↗").clicked() {
                            url_to_open = Some(item.url);
                        }
                    });
                });
                ui.label(RichText::new(item.purpose).small().color(pal.muted));
            });
            ui.add_space(5.0);
        }

        ui.add_space(10.0);
        ui.label(RichText::new("Apps & Projects That Inspired PDF Monk").size(18.0).strong());
        for insp in credits::INSPIRATIONS {
            if !q.is_empty()
                && !insp.name.to_lowercase().contains(&q)
                && !insp.maker.to_lowercase().contains(&q)
                && !insp.what_inspired.to_lowercase().contains(&q)
            {
                continue;
            }
            card(ui, pal, |ui| {
                ui.horizontal(|ui| {
                    ui.label(RichText::new(insp.name).strong());
                    tag_badge(ui, insp.maker, AMBER);
                    if let Some(url) = insp.url {
                        ui.with_layout(Layout::right_to_left(Align::Center), |ui| {
                            if ui.button("Open ↗").clicked() {
                                url_to_open = Some(url);
                            }
                        });
                    }
                });
                ui.label(RichText::new(insp.what_inspired).small().color(pal.muted));
            });
            ui.add_space(5.0);
        }

        if let Some(u) = url_to_open {
            self.open_url(u);
        }
    }
}

impl eframe::App for PdfMonkApp {
    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        let pal = self.palette();
        pal.apply(ctx);
        self.render_top_bar(ctx, pal);
        self.render_bottom_nav(ctx, pal);

        egui::CentralPanel::default()
            .frame(Frame::new().fill(pal.bg).inner_margin(Margin::same(16)))
            .show(ctx, |ui| {
                if let Some(msg) = self.toast.clone() {
                    Frame::new()
                        .fill(EMERALD.gamma_multiply(0.18))
                        .stroke(Stroke::new(0.8_f32, EMERALD))
                        .corner_radius(CornerRadius::same(10))
                        .inner_margin(Margin::symmetric(12, 6))
                        .show(ui, |ui| {
                            ui.horizontal(|ui| {
                                ui.label(RichText::new(&msg).color(pal.text));
                                if ui.button("×").clicked() {
                                    self.toast = None;
                                }
                            });
                        });
                    ui.add_space(8.0);
                }

                ScrollArea::vertical().show(ui, |ui| match self.screen {
                    Screen::Home => self.render_home(ui, pal),
                    Screen::Tools => self.render_tools(ui, pal),
                    Screen::Vault => self.render_vault(ui, pal),
                    Screen::Reader => self.render_reader(ui, pal),
                    Screen::About => self.render_about(ui, pal),
                    Screen::OpenSource => self.render_open_source(ui, pal),
                });
            });
    }
}
