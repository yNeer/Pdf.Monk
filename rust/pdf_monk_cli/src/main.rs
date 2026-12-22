use clap::{Parser, Subcommand};
use pdf_monk_core::credits;
use pdf_monk_core::ops::{self, MetadataUpdate};
use pdf_monk_core::{compute_laplacian_blur_score, inspect_pdf_bytes};
use std::fs;
use std::path::PathBuf;
use std::process::ExitCode;

#[derive(Parser)]
#[command(
    name = "pdf-monk-cli",
    version = credits::APP_VERSION,
    about = "PDF Monk — pure-Rust offline PDF workbench"
)]
struct Cli {
    #[command(subcommand)]
    command: Commands,
}

#[derive(Subcommand)]
enum Commands {
    /// Inspect PDF metadata, page count, permissions, forms, outline, and SHA-256
    Info {
        file: PathBuf,
        #[arg(long)]
        json: bool,
    },
    /// Extract plain text from a PDF (all pages or one 1-based page)
    Text {
        file: PathBuf,
        #[arg(long)]
        page: Option<u32>,
    },
    /// Case-insensitive normalized search across a PDF
    Search {
        file: PathBuf,
        query: String,
        #[arg(long)]
        case_sensitive: bool,
        #[arg(long)]
        whole_words: bool,
    },
    /// Create a new A4 text PDF
    New {
        #[arg(long)]
        out: PathBuf,
        #[arg(long, default_value = "PDF Monk Document")]
        title: String,
        #[arg(long)]
        text: String,
    },
    /// Merge multiple PDF files in order (adds bookmarks per file)
    Merge {
        #[arg(required = true)]
        inputs: Vec<PathBuf>,
        #[arg(long)]
        out: PathBuf,
    },
    /// Extract specific 1-based pages (e.g. "1,3-5")
    Extract {
        file: PathBuf,
        #[arg(long)]
        pages: String,
        #[arg(long)]
        out: PathBuf,
    },
    /// Delete specific 1-based pages
    Delete {
        file: PathBuf,
        #[arg(long)]
        pages: String,
        #[arg(long)]
        out: PathBuf,
    },
    /// Split a PDF every N pages into an output directory
    Split {
        file: PathBuf,
        #[arg(long, default_value_t = 1)]
        every: u32,
        #[arg(long)]
        out_dir: PathBuf,
    },
    /// Rotate pages by degrees (default 90, all pages unless --pages given)
    Rotate {
        file: PathBuf,
        #[arg(long, default_value_t = 90)]
        degrees: i64,
        #[arg(long, default_value = "all")]
        pages: String,
        #[arg(long)]
        out: PathBuf,
    },
    /// Update PDF Info metadata
    Meta {
        file: PathBuf,
        #[arg(long)]
        title: Option<String>,
        #[arg(long)]
        author: Option<String>,
        #[arg(long)]
        subject: Option<String>,
        #[arg(long)]
        keywords: Option<String>,
        #[arg(long)]
        out: PathBuf,
    },
    /// Stamp custom header, footer, hairline dividers, and page numbers
    HeaderFooter {
        file: PathBuf,
        #[arg(long)]
        out: PathBuf,
        #[arg(long, default_value = "")]
        header: String,
        #[arg(long, default_value = "LEFT")]
        header_align: String,
        #[arg(long)]
        header_divider: bool,
        #[arg(long, default_value = "")]
        footer: String,
        #[arg(long, default_value = "LEFT")]
        footer_align: String,
        #[arg(long)]
        footer_divider: bool,
        #[arg(long, default_value = "BOTTOM_CENTER")]
        position: String,
        #[arg(long, default_value = "PAGE_X_OF_Y")]
        format: String,
        #[arg(long, default_value_t = 1)]
        start: u32,
        #[arg(long)]
        skip_first: bool,
        #[arg(long)]
        no_numbers: bool,
    },
    /// List embedded outline bookmarks
    Outline { file: PathBuf },
    /// List embedded AcroForm fields
    Forms { file: PathBuf },
    /// Prune unused objects and re-compress streams atomically
    Optimize {
        file: PathBuf,
        #[arg(long)]
        out: PathBuf,
    },
    /// Compute Laplacian sharpness/blur score for a JPEG or PNG image
    Blur { image: PathBuf },
    /// Print PDF Monk info, GitHub link, open-source licenses & inspirations
    Credits,
}

fn run() -> Result<(), String> {
    let cli = Cli::parse();
    match cli.command {
        Commands::Info { file, json } => {
            let bytes = fs::read(&file).map_err(|e| format!("Failed reading {:?}: {e}", file))?;
            let d = inspect_pdf_bytes(bytes).map_err(|e| e.to_string())?;
            if json {
                let val = serde_json::json!({
                    "file": file.to_string_lossy(),
                    "sha256": d.content_sha256,
                    "pages": d.page_count,
                    "pdf_version": d.pdf_version,
                    "encrypted": d.is_encrypted,
                    "tagged": d.is_tagged,
                    "has_outline": d.has_outline,
                    "form_fields": d.form_field_count,
                    "attachments": d.attachment_count,
                    "title": d.title,
                    "author": d.author,
                    "subject": d.subject,
                    "keywords": d.keywords,
                    "creator": d.creator,
                    "producer": d.producer,
                });
                println!("{}", serde_json::to_string_pretty(&val).unwrap());
            } else {
                println!("File:        {}", file.display());
                println!("Pages:       {}", d.page_count);
                println!("PDF Version: {}", d.pdf_version);
                println!("SHA-256:     {}", d.content_sha256);
                println!("Encrypted:   {}", d.is_encrypted);
                println!("Tagged:      {}", d.is_tagged);
                println!("Outline:     {}", d.has_outline);
                println!("Form Fields: {}", d.form_field_count);
                println!("Attachments: {}", d.attachment_count);
                if !d.title.is_empty() {
                    println!("Title:       {}", d.title);
                }
                if !d.author.is_empty() {
                    println!("Author:      {}", d.author);
                }
            }
        }
        Commands::Text { file, page } => {
            let pages = ops::extract_text_pages(&file).map_err(|e| e.to_string())?;
            if let Some(p) = page {
                let idx = p.saturating_sub(1) as usize;
                let text = pages.get(idx).ok_or_else(|| format!("Page {p} out of range"))?;
                println!("{text}");
            } else {
                for (i, text) in pages.iter().enumerate() {
                    println!("--- Page {} ---\n{text}", i + 1);
                }
            }
        }
        Commands::Search {
            file,
            query,
            case_sensitive,
            whole_words,
        } => {
            let hits = ops::search_pdf_file(&file, &query, case_sensitive, whole_words)
                .map_err(|e| e.to_string())?;
            if hits.is_empty() {
                println!("No matches found for \"{query}\".");
            } else {
                for h in hits {
                    println!(
                        "Page {} ({} hit(s)): {}",
                        h.page_index + 1,
                        h.spans.len(),
                        h.snippet
                    );
                }
            }
        }
        Commands::New { out, title, text } => {
            let written = ops::create_text_pdf_file(&title, &text, &out).map_err(|e| e.to_string())?;
            println!("Created {} ({written} bytes)", out.display());
        }
        Commands::Merge { inputs, out } => {
            let pages = ops::merge_pdf_files(&inputs, &out).map_err(|e| e.to_string())?;
            println!("Merged {} files -> {} ({pages} pages)", inputs.len(), out.display());
        }
        Commands::Extract { file, pages, out } => {
            let count = ops::extract_pages_to_file(&file, &pages, &out).map_err(|e| e.to_string())?;
            println!("Extracted {count} page(s) -> {}", out.display());
        }
        Commands::Delete { file, pages, out } => {
            let count = ops::delete_pages_to_file(&file, &pages, &out).map_err(|e| e.to_string())?;
            println!("Saved {count} remaining page(s) -> {}", out.display());
        }
        Commands::Split {
            file,
            every,
            out_dir,
        } => {
            let files = ops::split_pdf_every_n(&file, every, &out_dir).map_err(|e| e.to_string())?;
            println!("Split into {} file(s) in {}", files.len(), out_dir.display());
        }
        Commands::Rotate {
            file,
            degrees,
            pages,
            out,
        } => {
            let count = ops::rotate_pages_to_file(&file, &pages, degrees, &out)
                .map_err(|e| e.to_string())?;
            println!("Rotated {count} page(s) by {degrees}° -> {}", out.display());
        }
        Commands::Meta {
            file,
            title,
            author,
            subject,
            keywords,
            out,
        } => {
            let upd = MetadataUpdate {
                title,
                author,
                subject,
                keywords,
                ..Default::default()
            };
            let bytes = ops::set_metadata_to_file(&file, &upd, &out).map_err(|e| e.to_string())?;
            println!("Updated metadata -> {} ({bytes} bytes)", out.display());
        }
        Commands::HeaderFooter {
            file,
            out,
            header,
            header_align,
            header_divider,
            footer,
            footer_align,
            footer_divider,
            position,
            format,
            start,
            skip_first,
            no_numbers,
        } => {
            let spec = ops::HeaderFooterSpec {
                header_enabled: !header.trim().is_empty(),
                header_text: header,
                header_alignment: header_align,
                show_header_divider: header_divider,
                footer_enabled: !footer.trim().is_empty(),
                footer_text: footer,
                footer_alignment: footer_align,
                show_footer_divider: footer_divider,
                page_numbers_enabled: !no_numbers,
                number_position: position,
                number_format: format,
                start_number: start,
                skip_first_page: skip_first,
                font_size_pt: 10.0,
                margin_pt: 24.0,
                color_rgb: [0.28, 0.22, 0.18],
                accent_rgb: [0.85, 0.33, 0.06],
            };
            let stamped = ops::stamp_header_footer_and_numbers(&file, &out, &spec)
                .map_err(|e| e.to_string())?;
            println!("Stamped header/footer/numbers on {stamped} page(s) -> {}", out.display());
        }
        Commands::Outline { file } => {
            let entries = ops::extract_outline(&file).map_err(|e| e.to_string())?;
            if entries.is_empty() {
                println!("No embedded outline entries.");
            } else {
                for e in entries {
                    println!("p.{} — {}", e.page_index + 1, e.title);
                }
            }
        }
        Commands::Forms { file } => {
            let fields = ops::list_form_fields(&file).map_err(|e| e.to_string())?;
            if fields.is_empty() {
                println!("No AcroForm fields found.");
            } else {
                for f in fields {
                    println!("[{}] {} = {:?}", f.field_type, f.name, f.value);
                }
            }
        }
        Commands::Optimize { file, out } => {
            let (old_sz, new_sz) = ops::optimize_pdf_file(&file, &out).map_err(|e| e.to_string())?;
            println!("Optimized {} -> {} ({old_sz} -> {new_sz} bytes)", file.display(), out.display());
        }
        Commands::Blur { image } => {
            let bytes = fs::read(&image).map_err(|e| format!("Failed reading {:?}: {e}", image))?;
            let score = compute_laplacian_blur_score(bytes).map_err(|e| e.to_string())?;
            println!("Laplacian sharpness score: {score:.2}");
        }
        Commands::Credits => {
            print!("{}", credits::format_credits_text());
        }
    }
    Ok(())
}

fn main() -> ExitCode {
    match run() {
        Ok(()) => ExitCode::SUCCESS,
        Err(msg) => {
            eprintln!("error: {msg}");
            ExitCode::FAILURE
        }
    }
}
