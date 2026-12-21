//! Calm Saffron Light & Dark Obsidian design tokens matching PDF Monk's visual identity.

use egui::{Color32, CornerRadius, Stroke, Visuals};

pub const SAFFRON: Color32 = Color32::from_rgb(0xFF, 0x6A, 0x1A);
pub const SAFFRON_DEEP: Color32 = Color32::from_rgb(0xD9, 0x4E, 0x0A);
pub const EMERALD: Color32 = Color32::from_rgb(0x1E, 0x9E, 0x63);
pub const COBALT: Color32 = Color32::from_rgb(0x2F, 0x6F, 0xED);
pub const AMBER: Color32 = Color32::from_rgb(0xF4, 0x9D, 0x1A);

#[derive(Clone, Copy)]
pub struct MonkPalette {
    pub dark: bool,
    pub bg: Color32,
    pub card: Color32,
    pub card_elevated: Color32,
    pub border: Color32,
    pub text: Color32,
    pub muted: Color32,
}

impl MonkPalette {
    pub fn light() -> Self {
        Self {
            dark: false,
            bg: Color32::from_rgb(0xFF, 0xF7, 0xF0),
            card: Color32::from_rgb(0xFF, 0xFF, 0xFF),
            card_elevated: Color32::from_rgb(0xFF, 0xFC, 0xF8),
            border: Color32::from_rgb(0xED, 0xDD, 0xCE),
            text: Color32::from_rgb(0x28, 0x1D, 0x18),
            muted: Color32::from_rgb(0x6D, 0x5B, 0x51),
        }
    }

    pub fn dark() -> Self {
        Self {
            dark: true,
            bg: Color32::from_rgb(0x14, 0x0F, 0x0D),
            card: Color32::from_rgb(0x22, 0x1A, 0x16),
            card_elevated: Color32::from_rgb(0x2B, 0x21, 0x1C),
            border: Color32::from_rgb(0x40, 0x31, 0x2A),
            text: Color32::from_rgb(0xFF, 0xF5, 0xEE),
            muted: Color32::from_rgb(0xB8, 0xA4, 0x99),
        }
    }

    pub fn apply(&self, ctx: &egui::Context) {
        let mut visuals = if self.dark {
            Visuals::dark()
        } else {
            Visuals::light()
        };
        visuals.panel_fill = self.bg;
        visuals.window_fill = self.card;
        visuals.override_text_color = Some(self.text);
        visuals.selection.bg_fill = SAFFRON.gamma_multiply(0.32);
        visuals.selection.stroke = Stroke::new(1.0_f32, SAFFRON);
        visuals.widgets.noninteractive.bg_fill = self.card;
        visuals.widgets.noninteractive.bg_stroke = Stroke::new(0.8_f32, self.border);
        visuals.widgets.noninteractive.corner_radius = CornerRadius::same(12);
        visuals.widgets.inactive.bg_fill = self.card_elevated;
        visuals.widgets.inactive.bg_stroke = Stroke::new(0.9_f32, self.border);
        visuals.widgets.inactive.corner_radius = CornerRadius::same(10);
        visuals.widgets.hovered.bg_fill = SAFFRON.gamma_multiply(0.16);
        visuals.widgets.hovered.bg_stroke = Stroke::new(1.0_f32, SAFFRON);
        visuals.widgets.active.bg_fill = SAFFRON;
        visuals.widgets.active.fg_stroke = Stroke::new(1.0_f32, Color32::WHITE);
        ctx.set_visuals(visuals);
    }
}

pub fn format_bytes(bytes: u64) -> String {
    if bytes < 1024 {
        format!("{bytes} B")
    } else if bytes < 1024 * 1024 {
        format!("{:.1} KB", bytes as f64 / 1024.0)
    } else {
        format!("{:.2} MB", bytes as f64 / (1024.0 * 1024.0))
    }
}
