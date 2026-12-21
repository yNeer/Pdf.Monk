(function () {
  const PDF_TOOLS = [
    // 1. Organize & Pages
    {
      name: "Merge PDFs",
      cat: "organize",
      catLabel: "Organize & Pages",
      badge: "PDFBox",
      monk: "images/companions/monk_vec_merge.png",
      desc: "Combine multiple Vault PDFs in any custom order cleanly into a new local scroll."
    },
    {
      name: "Split & Extract",
      cat: "organize",
      catLabel: "Organize & Pages",
      badge: "Even/Odd",
      monk: "images/companions/monk_vec_split.png",
      desc: "Split by range ('1-3, 5'), every N pages, even-only, or odd-only pages."
    },
    {
      name: "Page Organizer",
      cat: "organize",
      catLabel: "Organize & Pages",
      badge: "Bulk Rotate",
      monk: "images/companions/monk_vec_organize.png",
      desc: "Reorder thumbnails, rotate single or all pages +90 degrees, duplicate, or delete."
    },
    {
      name: "Resize & N-Up Pages",
      cat: "organize",
      catLabel: "Organize & Pages",
      badge: "2-Up / 4-Up",
      monk: "images/companions/monk_vec_organize.png",
      desc: "Convert page dimensions to A4, Letter, Legal, or A5 and arrange 1, 2, or 4 pages per sheet."
    },
    {
      name: "Booklet & Poster Print",
      cat: "organize",
      catLabel: "Organize & Pages",
      badge: "Imposition",
      monk: "images/companions/monk_vec_split.png",
      desc: "Generate saddle-stitch folded booklets or 2x2 enlarged poster tiles across printable sheets."
    },

    // 2. Edit, Annotate & Redact
    {
      name: "Redact PDF",
      cat: "edit",
      catLabel: "Edit & Redact",
      badge: "Permanent",
      monk: "images/companions/monk_vec_redact.png",
      desc: "Draw permanent black or white redaction boxes and rasterize pages so censored content cannot be extracted."
    },
    {
      name: "Watermark Studio",
      cat: "edit",
      catLabel: "Edit & Redact",
      badge: "Overlay",
      monk: "images/companions/monk_vec_sign.png",
      desc: "Overlay angled translucent text watermarks across pages with customizable opacity and size."
    },
    {
      name: "Header, Footer & Numbers",
      cat: "edit",
      catLabel: "Edit & Redact",
      badge: "Page X of Y",
      monk: "images/companions/monk_vec_organize.png",
      desc: "Stamp clean 'Page X of Y' numbering and custom header bands across every page."
    },
    {
      name: "Bookmarks & TOC",
      cat: "edit",
      catLabel: "Edit & Redact",
      badge: "Outline",
      monk: "images/companions/monk_vec_organize.png",
      desc: "Embed clickable PDF outline bookmarks and optionally prepend a formatted Table of Contents page."
    },

    // 3. Signatures & Forms
    {
      name: "Sign PDF (3 Modes)",
      cat: "sign",
      catLabel: "Signatures & Forms",
      badge: "Copy to All",
      monk: "images/companions/monk_vec_sign.png",
      desc: "Draw on the ink pad, type stylized signatures, or pick a signature image — with an Apply to All Pages toggle."
    },
    {
      name: "Forms Fill & Builder",
      cat: "sign",
      catLabel: "Signatures & Forms",
      badge: "AcroForm",
      monk: "images/companions/monk_vec_sign.png",
      desc: "Fill or flatten existing PDF form fields, or add new interactive Text, Date, and Checkbox fields."
    },

    // 4. Convert To & From PDF
    {
      name: "Images to PDF",
      cat: "convert",
      catLabel: "Convert",
      badge: "Margin/Orient",
      monk: "images/companions/monk_vec_convert.png",
      desc: "Convert JPG, PNG, and WebP photos into PDF with margin presets, orientation, and scan contrast filters."
    },
    {
      name: "PDF to Images / ZIP",
      cat: "convert",
      catLabel: "Convert",
      badge: "DPI + Gray",
      monk: "images/companions/monk_vec_convert.png",
      desc: "Rasterize PDF pages at adjustable DPI into PNG or JPG archives with optional grayscale conversion."
    },
    {
      name: "Docs to PDF (8 Formats)",
      cat: "convert",
      catLabel: "Convert",
      badge: "DOCX/ODT/EPUB",
      monk: "images/companions/monk_vec_convert.png",
      desc: "Pure-Kotlin parsers transform DOCX, ODT, EPUB, Markdown, HTML, CSV, JSON, and TXT into PDFs."
    },
    {
      name: "Extract & Export Text",
      cat: "convert",
      catLabel: "Convert",
      badge: "6 Formats",
      monk: "images/companions/monk_vec_convert.png",
      desc: "Extract PDF text cleanly into DOCX, Markdown, HTML, TXT, CSV, or structured JSON files."
    },
    {
      name: "Image Format Converter",
      cat: "convert",
      catLabel: "Convert",
      badge: "PNG/JPG/WebP",
      monk: "images/companions/monk_vec_convert.png",
      desc: "Batch convert images offline between PNG, JPG, and WebP with adjustable compression quality."
    },

    // 5. Create & Design
    {
      name: "Live Camera Page Scanner",
      cat: "create",
      catLabel: "Create & Design",
      badge: "CameraX",
      monk: "images/companions/monk_vec_scanner.png",
      desc: "CameraX viewfinder with torch toggle, Sobel document boundary auto-crop, and trim controls before PDF assembly."
    },
    {
      name: "Word & Canvas Studio",
      cat: "create",
      catLabel: "Create & Design",
      badge: "Rich Studio",
      monk: "images/companions/monk_vec_studio.png",
      desc: "Drag-and-drop letter, application & flyer designer with styled text boxes, photos, signatures & DOCX/PDF export."
    },
    {
      name: "Write PDF from Scratch",
      cat: "create",
      catLabel: "Create & Design",
      badge: "Markdown",
      monk: "images/companions/monk_vec_sign.png",
      desc: "Author styled PDFs directly from built-in templates or clean Markdown."
    },
    {
      name: "Passport & Photo Grid",
      cat: "create",
      catLabel: "Create & Design",
      badge: "Cut Marks",
      monk: "images/companions/monk_vec_packs.png",
      desc: "Arrange repeatable passport ID photos with hairline cut marks, or build 2x2 and 3x2 photo collage pages."
    },
    {
      name: "QR Generator & Stamp",
      cat: "create",
      catLabel: "Create & Design",
      badge: "UPI + PNG",
      monk: "images/companions/monk_vec_qr.png",
      desc: "Create standard text/URL QR codes or UPI payment links, export standalone PNGs, or stamp onto any PDF."
    },

    // 6. OCR, Color & Optimization
    {
      name: "Compress PDF",
      cat: "ocr",
      catLabel: "OCR & Optimize",
      badge: "Size Saver",
      monk: "images/companions/monk_vec_compress.png",
      desc: "Shrink PDF file sizes locally using stream packing and adjustable image DPI resampling."
    },
    {
      name: "Offline OCR & Searchable",
      cat: "ocr",
      catLabel: "OCR & Optimize",
      badge: "Tesseract 4",
      monk: "images/companions/monk_vec_ocr.png",
      desc: "Recognize text from scans via Apache-2.0 Tesseract4Android and embed a standard invisible searchable text layer."
    },
    {
      name: "Color Modes & Flatten",
      cat: "ocr",
      catLabel: "OCR & Optimize",
      badge: "4 Modes",
      monk: "images/companions/monk_vec_compress.png",
      desc: "Flatten layers or transform pages to Grayscale, 1-Bit B&W Threshold, or Dark-Mode Inverted PDF."
    },

    // 7. Security & Compare
    {
      name: "Protect PDF",
      cat: "security",
      catLabel: "Security & Compare",
      badge: "AES-128",
      monk: "images/companions/monk_vec_lock.png",
      desc: "Protect sensitive PDFs with AES-128 password encryption plus print, copy, and edit permissions."
    },
    {
      name: "Unlock PDF",
      cat: "security",
      catLabel: "Security & Compare",
      badge: "Decrypt",
      monk: "images/companions/monk_vec_lock.png",
      desc: "Remove password protection offline when authorized by entering the document password."
    },
    {
      name: "Metadata & Inspector",
      cat: "security",
      catLabel: "Security & Compare",
      badge: "Inspector",
      monk: "images/companions/monk_vec_ocr.png",
      desc: "Inspect internal PDF version, dimensions, and encryption status; edit Title, Author & Keywords."
    },
    {
      name: "Compare Two PDFs",
      cat: "security",
      catLabel: "Security & Compare",
      badge: "Visual Diff",
      monk: "images/companions/monk_vec_compare.png",
      desc: "Compare two PDFs side by side with pixel-level visual diff overlay and line-by-line text comparison."
    }
  ];

  const MCP_TOOLS = [
    {
      name: "list_vault_pdfs",
      summary: "List documents in Vault & App Folders",
      request: {
        jsonrpc: "2.0",
        id: 1,
        method: "tools/call",
        params: {
          name: "list_vault_pdfs",
          arguments: { folder: "Quick Access", query: "Guide" }
        }
      },
      response: {
        jsonrpc: "2.0",
        id: 1,
        result: {
          documents: [
            { id: 1, fileName: "Leave_Application_Letter.pdf", folder: "Quick Access", pageCount: 1 }
          ]
        }
      }
    },
    {
      name: "search_pdf_text",
      summary: "Find 1-based page numbers matching a query",
      request: {
        jsonrpc: "2.0",
        id: 2,
        method: "tools/call",
        params: {
          name: "search_pdf_text",
          arguments: { docId: 1, query: "Leave" }
        }
      },
      response: {
        jsonrpc: "2.0",
        id: 2,
        result: { docId: 1, query: "Leave", matchingPages: [1] }
      }
    },
    {
      name: "extract_pdf_text",
      summary: "Extract plain text from any unlocked Vault PDF",
      request: {
        jsonrpc: "2.0",
        id: 3,
        method: "tools/call",
        params: {
          name: "extract_pdf_text",
          arguments: { docId: 2, maxChars: 8000 }
        }
      },
      response: {
        jsonrpc: "2.0",
        id: 3,
        result: { docId: 2, fileName: "Operations_Brief_Q4.pdf", text: "Q4 Operations & Budget Brief..." }
      }
    },
    {
      name: "merge_pdfs",
      summary: "Combine multiple Vault PDFs directly into a folder",
      request: {
        jsonrpc: "2.0",
        id: 4,
        method: "tools/call",
        params: {
          name: "merge_pdfs",
          arguments: { docIds: [1, 2], outputName: "Combined_Packet", folderName: "Work" }
        }
      },
      response: {
        jsonrpc: "2.0",
        id: 4,
        result: { createdDocId: 3, fileName: "Combined_Packet_48120.pdf", folder: "Work", pages: 4 }
      }
    },
    {
      name: "watermark_pdf",
      summary: "Stamp diagonal translucent watermark onto pages",
      request: {
        jsonrpc: "2.0",
        id: 5,
        method: "tools/call",
        params: {
          name: "watermark_pdf",
          arguments: { docId: 2, text: "CONFIDENTIAL", opacity: 0.25, folderName: "Work" }
        }
      },
      response: {
        jsonrpc: "2.0",
        id: 5,
        result: { createdDocId: 4, actionTag: "Watermarked", folder: "Work" }
      }
    },
    {
      name: "create_pdf_from_markdown",
      summary: "Generate a formatted PDF directly from Markdown",
      request: {
        jsonrpc: "2.0",
        id: 6,
        method: "tools/call",
        params: {
          name: "create_pdf_from_markdown",
          arguments: { title: "Monk Notes", markdown: "# Morning Notes\n- Local sync verified", folderName: "Study" }
        }
      },
      response: {
        jsonrpc: "2.0",
        id: 6,
        result: { createdDocId: 5, fileName: "Monk_Notes_90312.pdf", folder: "Study" }
      }
    }
  ];

  // 1. Dynamic Theme Handling
  const root = document.documentElement;
  const savedTheme = localStorage.getItem("pdf_monk_site_theme");
  const systemDark = window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
  let currentTheme = savedTheme || (systemDark ? "dark" : "light");

  function applyTheme(theme) {
    currentTheme = theme;
    root.setAttribute("data-theme", theme);
    localStorage.setItem("pdf_monk_site_theme", theme);
    const sunIcons = document.querySelectorAll(".theme-icon-sun");
    const moonIcons = document.querySelectorAll(".theme-icon-moon");
    sunIcons.forEach(el => { el.style.display = theme === "dark" ? "block" : "none"; });
    moonIcons.forEach(el => { el.style.display = theme === "dark" ? "none" : "block"; });
  }

  applyTheme(currentTheme);

  document.querySelectorAll("[data-toggle-theme]").forEach(btn => {
    btn.addEventListener("click", () => {
      applyTheme(currentTheme === "dark" ? "light" : "dark");
    });
  });

  // 2. Smart GitHub Releases Link Detection
  const host = window.location.hostname;
  const pathParts = window.location.pathname.split("/").filter(Boolean);
  let repoReleasesUrl = "https://github.com";
  if (host.endsWith(".github.io") && pathParts.length >= 1) {
    const owner = host.replace(".github.io", "");
    const repo = pathParts[0];
    repoReleasesUrl = `https://github.com/${owner}/${repo}/releases/latest`;
    document.querySelectorAll("[data-release-link]").forEach(a => {
      a.setAttribute("href", repoReleasesUrl);
    });
    document.querySelectorAll("[data-repo-link]").forEach(a => {
      a.setAttribute("href", `https://github.com/${owner}/${repo}`);
    });
  }

  // 3. Render 19 PDF Tools Grid + Category Filters
  const toolsGrid = document.getElementById("toolsGrid");
  const filterTabs = document.getElementById("toolFilterTabs");
  let activeCat = "all";

  function renderTools() {
    if (!toolsGrid) return;
    const filtered = activeCat === "all" ? PDF_TOOLS : PDF_TOOLS.filter(t => t.cat === activeCat);
    toolsGrid.innerHTML = filtered.map(tool => `
      <article class="glass-card tool-card">
        <div class="tool-top">
          <img class="tool-monk" src="${tool.monk}" alt="${tool.name}" loading="lazy" />
          <span class="badge-pill">${tool.badge}</span>
        </div>
        <h4>${tool.name}</h4>
        <p>${tool.desc}</p>
      </article>
    `).join("");
  }

  if (filterTabs) {
    filterTabs.addEventListener("click", e => {
      const btn = e.target.closest("[data-cat]");
      if (!btn) return;
      activeCat = btn.getAttribute("data-cat");
      filterTabs.querySelectorAll(".tab-chip").forEach(c => c.classList.remove("active"));
      btn.classList.add("active");
      renderTools();
    });
  }
  renderTools();

  // 4. Interactive MCP JSON-RPC Tool Explorer
  const mcpListEl = document.getElementById("mcpToolList");
  const mcpReqEl = document.getElementById("mcpRequestCode");
  const mcpResEl = document.getElementById("mcpResponseCode");
  const mcpSummaryEl = document.getElementById("mcpActiveSummary");
  let selectedMcpIdx = 0;

  function renderMcpExplorer() {
    if (!mcpListEl || !mcpReqEl || !mcpResEl) return;
    mcpListEl.innerHTML = MCP_TOOLS.map((t, i) => `
      <button type="button" class="mcp-tool-btn ${i === selectedMcpIdx ? "active" : ""}" data-mcp-idx="${i}">
        <span>${t.name}</span>
        <span class="badge-pill info">RPC</span>
      </button>
    `).join("");
    const active = MCP_TOOLS[selectedMcpIdx];
    mcpSummaryEl.textContent = active.summary;
    mcpReqEl.textContent = JSON.stringify(active.request, null, 2);
    mcpResEl.textContent = JSON.stringify(active.response, null, 2);
  }

  if (mcpListEl) {
    mcpListEl.addEventListener("click", e => {
      const btn = e.target.closest("[data-mcp-idx]");
      if (!btn) return;
      selectedMcpIdx = Number(btn.getAttribute("data-mcp-idx"));
      renderMcpExplorer();
    });
  }
  renderMcpExplorer();

  // 5. Screen Gallery Lightbox
  const lightbox = document.getElementById("screenLightbox");
  const lightboxImg = document.getElementById("lightboxImg");
  const lightboxTitle = document.getElementById("lightboxTitle");
  const lightboxClose = document.getElementById("lightboxClose");

  document.querySelectorAll("[data-lightbox-src]").forEach(card => {
    card.addEventListener("click", () => {
      if (!lightbox) return;
      lightboxImg.src = card.getAttribute("data-lightbox-src");
      lightboxTitle.textContent = card.getAttribute("data-lightbox-title") || "PDF Monk Screen";
      lightbox.classList.add("open");
    });
  });

  if (lightbox && lightboxClose) {
    lightboxClose.addEventListener("click", () => lightbox.classList.remove("open"));
    lightbox.addEventListener("click", e => {
      if (e.target === lightbox) lightbox.classList.remove("open");
    });
  }

  // 6. Mobile Side Drawer
  const drawer = document.getElementById("mobileDrawer");
  const drawerBackdrop = document.getElementById("drawerBackdrop");
  const openDrawerBtn = document.getElementById("openDrawerBtn");
  const closeDrawerBtn = document.getElementById("closeDrawerBtn");

  function setDrawer(open) {
    if (!drawer || !drawerBackdrop) return;
    drawer.classList.toggle("open", open);
    drawerBackdrop.classList.toggle("open", open);
  }

  if (openDrawerBtn) openDrawerBtn.addEventListener("click", () => setDrawer(true));
  if (closeDrawerBtn) closeDrawerBtn.addEventListener("click", () => setDrawer(false));
  if (drawerBackdrop) drawerBackdrop.addEventListener("click", () => setDrawer(false));
  document.querySelectorAll("[data-drawer-link]").forEach(a => {
    a.addEventListener("click", () => setDrawer(false));
  });
})();
