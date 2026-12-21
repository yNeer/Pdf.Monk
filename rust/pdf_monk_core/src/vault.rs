//! Pure-Rust local vault catalog, user bookmarks, form suggestions, and reading progress store.
//! Uses atomic temp-file + fsync + rename persistence so crashes never corrupt user data.

use crate::{atomic_write_file, inspect_pdf_bytes, MonkCoreError};
use serde::{Deserialize, Serialize};
use std::collections::HashMap;
use std::fs;
use std::path::{Path, PathBuf};
use std::time::{SystemTime, UNIX_EPOCH};

pub const DEFAULT_FOLDERS: &[&str] = &["Quick Access", "Work", "Study", "Receipts", "Personal"];

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct VaultEntry {
    pub id: u64,
    pub file_name: String,
    pub file_path: String,
    pub page_count: u32,
    pub size_bytes: u64,
    pub folder_name: String,
    pub action_tag: String,
    pub sha256: String,
    pub is_favorite: bool,
    pub is_encrypted: bool,
    pub added_at_secs: u64,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct UserBookmark {
    pub name: String,
    pub page_index: u32,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct ReaderProgress {
    pub last_page: u32,
    pub zoom_scale: f32,
    pub updated_at_secs: u64,
}

#[derive(Debug, Clone, Default, Serialize, Deserialize)]
pub struct VaultState {
    pub next_id: u64,
    pub folders: Vec<String>,
    pub documents: Vec<VaultEntry>,
    pub bookmarks_by_sha: HashMap<String, Vec<UserBookmark>>,
    pub reader_state_by_sha: HashMap<String, ReaderProgress>,
    pub form_suggestions: Vec<String>,
}

fn now_secs() -> u64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_secs())
        .unwrap_or(0)
}

impl VaultState {
    pub fn with_defaults() -> Self {
        Self {
            next_id: 1,
            folders: DEFAULT_FOLDERS.iter().map(|s| s.to_string()).collect(),
            documents: Vec::new(),
            bookmarks_by_sha: HashMap::new(),
            reader_state_by_sha: HashMap::new(),
            form_suggestions: Vec::new(),
        }
    }

    pub fn load_from(path: &Path) -> Self {
        let Ok(raw) = fs::read_to_string(path) else {
            return Self::with_defaults();
        };
        let mut parsed: Self = serde_json::from_str(&raw).unwrap_or_else(|_| Self::with_defaults());
        if parsed.folders.is_empty() {
            parsed.folders = DEFAULT_FOLDERS.iter().map(|s| s.to_string()).collect();
        }
        if parsed.next_id == 0 {
            parsed.next_id = parsed.documents.iter().map(|d| d.id).max().unwrap_or(0) + 1;
        }
        parsed
    }

    pub fn save_atomic(&self, path: &Path) -> Result<(), MonkCoreError> {
        let json = serde_json::to_vec_pretty(self).map_err(|_| MonkCoreError::IoFailure)?;
        atomic_write_file(path.to_string_lossy().to_string(), json)
    }

    pub fn register_file(
        &mut self,
        file_path: &Path,
        folder_name: &str,
        action_tag: &str,
    ) -> Result<VaultEntry, MonkCoreError> {
        let bytes = fs::read(file_path).map_err(|_| MonkCoreError::IoFailure)?;
        let details = inspect_pdf_bytes(bytes.clone())?;
        let file_name = file_path
            .file_name()
            .and_then(|n| n.to_str())
            .unwrap_or("document.pdf")
            .to_string();
        let entry = VaultEntry {
            id: self.next_id.max(1),
            file_name,
            file_path: file_path.to_string_lossy().to_string(),
            page_count: details.page_count,
            size_bytes: bytes.len() as u64,
            folder_name: if folder_name.trim().is_empty() {
                "Quick Access".to_string()
            } else {
                folder_name.trim().to_string()
            },
            action_tag: if action_tag.trim().is_empty() {
                "Imported".to_string()
            } else {
                action_tag.trim().to_string()
            },
            sha256: details.content_sha256,
            is_favorite: folder_name.eq_ignore_ascii_case("Quick Access"),
            is_encrypted: details.is_encrypted,
            added_at_secs: now_secs(),
        };
        if !self.folders.iter().any(|f| f.eq_ignore_ascii_case(&entry.folder_name)) {
            self.folders.push(entry.folder_name.clone());
        }
        self.next_id = entry.id + 1;
        self.documents.insert(0, entry.clone());
        Ok(entry)
    }

    pub fn total_pages(&self) -> u64 {
        self.documents.iter().map(|d| d.page_count as u64).sum()
    }

    pub fn total_bytes(&self) -> u64 {
        self.documents.iter().map(|d| d.size_bytes).sum()
    }

    pub fn favorite_count(&self) -> usize {
        self.documents.iter().filter(|d| d.is_favorite).count()
    }

    pub fn toggle_favorite(&mut self, doc_id: u64) -> Option<bool> {
        let doc = self.documents.iter_mut().find(|d| d.id == doc_id)?;
        doc.is_favorite = !doc.is_favorite;
        Some(doc.is_favorite)
    }

    pub fn remove_document(&mut self, doc_id: u64) -> bool {
        let before = self.documents.len();
        self.documents.retain(|d| d.id != doc_id);
        self.documents.len() < before
    }

    pub fn add_folder(&mut self, name: &str) -> bool {
        let clean = name.trim();
        if clean.is_empty() || self.folders.iter().any(|f| f.eq_ignore_ascii_case(clean)) {
            return false;
        }
        self.folders.push(clean.to_string());
        true
    }

    pub fn toggle_bookmark(&mut self, doc_sha: &str, page_index: u32, label: &str) -> bool {
        let list = self.bookmarks_by_sha.entry(doc_sha.to_string()).or_default();
        if let Some(pos) = list.iter().position(|b| b.page_index == page_index) {
            list.remove(pos);
            false
        } else {
            let name = if label.trim().is_empty() {
                format!("Page {}", page_index + 1)
            } else {
                label.trim().to_string()
            };
            list.push(UserBookmark { name, page_index });
            list.sort_by_key(|b| b.page_index);
            true
        }
    }

    pub fn bookmarks_for(&self, doc_sha: &str) -> &[UserBookmark] {
        self.bookmarks_by_sha
            .get(doc_sha)
            .map(|v| v.as_slice())
            .unwrap_or(&[])
    }

    pub fn remember_reader_progress(&mut self, doc_sha: &str, last_page: u32, zoom_scale: f32) {
        self.reader_state_by_sha.insert(
            doc_sha.to_string(),
            ReaderProgress {
                last_page,
                zoom_scale: zoom_scale.clamp(0.5, 4.0),
                updated_at_secs: now_secs(),
            },
        );
    }

    pub fn remember_form_suggestion(&mut self, value: &str) {
        let clean = value.trim();
        if clean.len() < 2 {
            return;
        }
        self.form_suggestions.retain(|v| !v.eq_ignore_ascii_case(clean));
        self.form_suggestions.insert(0, clean.to_string());
        self.form_suggestions.truncate(40);
    }

    pub fn default_storage_path() -> PathBuf {
        let base = std::env::var_os("XDG_DATA_HOME")
            .map(PathBuf::from)
            .or_else(|| std::env::var_os("HOME").map(|h| PathBuf::from(h).join(".local/share")))
            .unwrap_or_else(std::env::temp_dir);
        base.join("pdf-monk").join("vault.json")
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::ops::create_text_pdf_bytes;

    #[test]
    fn vault_register_bookmark_and_persist_roundtrip() {
        let dir = std::env::temp_dir().join(format!("monk_vault_{}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        fs::create_dir_all(&dir).unwrap();
        let pdf_path = dir.join("sample.pdf");
        let pdf_bytes = create_text_pdf_bytes("Sample", &["Hello from Rust vault"]);
        fs::write(&pdf_path, &pdf_bytes).unwrap();

        let store_path = dir.join("vault.json");
        let mut vault = VaultState::with_defaults();
        let entry = vault.register_file(&pdf_path, "Study", "Created").unwrap();
        assert_eq!(entry.page_count, 1);
        assert_eq!(vault.total_pages(), 1);
        assert!(vault.toggle_bookmark(&entry.sha256, 0, "Intro"));
        vault.remember_reader_progress(&entry.sha256, 0, 1.5);
        vault.remember_form_suggestion("Jane Doe");
        vault.save_atomic(&store_path).unwrap();

        let loaded = VaultState::load_from(&store_path);
        assert_eq!(loaded.documents.len(), 1);
        assert_eq!(loaded.bookmarks_for(&entry.sha256).len(), 1);
        assert_eq!(loaded.bookmarks_for(&entry.sha256)[0].name, "Intro");
        assert_eq!(loaded.form_suggestions, vec!["Jane Doe".to_string()]);
        let _ = fs::remove_dir_all(&dir);
    }
}
