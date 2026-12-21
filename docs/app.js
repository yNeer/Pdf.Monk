(function () {
  const PDF_TOOLS = [
    {
      name: "Merge PDFs",
      cat: "organize",
      catLabel: "Organize",
      badge: "PDFBox",
      monk: "images/companions/monk_vec_merge.png",
      desc: "Combine multiple Vault PDFs in any custom order cleanly into a new local scroll."
    },
    {
      name: "Split & Extract",
      cat: "organize",
      catLabel: "Organize",
      badge: "Ranges",
      monk: "images/companions/monk_vec_split.png",
      desc: "Extract custom page ranges ('1-3, 5'), split every N pages, or burst each page individually."
    },
    {
      name: "Page Organizer",
      cat: "organize",
      catLabel: "Organize",
      badge: "Visual Grid",
      monk: "images/companions/monk_vec_organize.png",
      desc: "Visually drag-reorder, rotate 90/180/270 degrees, duplicate, or delete pages."
    },
    {
      name: "Images & Scan to PDF",
      cat: "convert_to",
      catLabel: "Convert To",
      badge: "Scanner",
      monk: "images/companions/monk_vec_convert.png",
      desc: "Convert photos into crisp PDFs with document contrast enhancement & B&W scan filters."
    },
    {
      name: "Docs to PDF (8 Formats)",
      cat: "convert_to",
      catLabel: "Convert To",
      badge: "DOCX/ODT/EPUB",
      monk: "images/companions/monk_vec_convert.png",
      desc: "Pure-Kotlin parsers transform DOCX, ODT, EPUB, Markdown, HTML, CSV, JSON, and TXT into PDFs."
    },
    {
      name: "Word & Canvas Studio",
      cat: "convert_to",
      catLabel: "Convert To",
      badge: "Word+Canva",
      monk: "images/companions/monk_vec_sign.png",
      desc: "Drag-and-drop letter, application & flyer designer with styled text boxes, photos, signatures & DOCX/PDF export."
    },
    {
      name: "Create PDF Document",
      cat: "convert_to",
      catLabel: "Convert To",
      badge: "Markdown",
      monk: "images/companions/monk_vec_sign.png",
      desc: "Author styled PDFs directly from built-in templates (Invoice, Resume, Notes) or Markdown."
    },
    {
      name: "PDF to Images / ZIP",
      cat: "convert_from",
      catLabel: "Convert From",
      badge: "PNG/JPG ZIP",
      monk: "images/companions/monk_vec_convert.png",
      desc: "Rasterize PDF pages at high DPI into PNG/JPG images bundled inside a shareable ZIP archive."
    },
    {
      name: "PDF to Word / MD / HTML",
      cat: "convert_from",
      catLabel: "Convert From",
      badge: "4 Formats",
      monk: "images/companions/monk_vec_convert.png",
      desc: "Export structured PDF text cleanly into DOCX, Markdown, HTML, or plain TXT files."
    },
    {
      name: "Offline OCR & Searchable",
      cat: "convert_from",
      catLabel: "Convert From",
      badge: "ML Kit",
      monk: "images/companions/monk_vec_ocr.png",
      desc: "Recognize text from scanned image PDFs on-device with ML Kit and build searchable text PDFs."
    },
    {
      name: "Compress & Shrink",
      cat: "security",
      catLabel: "Security",
      badge: "Size Saver",
      monk: "images/companions/monk_vec_compress.png",
      desc: "Shrink PDF file sizes locally using stream packing and adjustable image DPI resampling."
    },
    {
      name: "Encrypt & Lock PDF",
      cat: "security",
      catLabel: "Security",
      badge: "AES-128",
      monk: "images/companions/monk_vec_lock.png",
      desc: "Protect sensitive PDFs with AES-128 password encryption plus print, copy, and edit permissions."
    },
    {
      name: "Unlock PDF",
      cat: "security",
      catLabel: "Security",
      badge: "Decrypt",
      monk: "images/companions/monk_vec_lock.png",
      desc: "Remove password protection offline when authorized by entering the document password."
    },
    {
      name: "Flatten & Grayscale",
      cat: "security",
      catLabel: "Security",
      badge: "Print Safe",
      monk: "images/companions/monk_vec_compress.png",
      desc: "Bake form fields and annotations permanently while optionally converting pages to grayscale."
    },
    {
      name: "Sign & Draw on PDF",
      cat: "sign",
      catLabel: "Sign & Inspect",
      badge: "Ink Pad",
      monk: "images/companions/monk_vec_sign.png",
      desc: "Sketch smooth handwritten signatures on the finger ink pad and stamp onto any PDF page."
    },
    {
      name: "Watermark Studio",
      cat: "sign",
      catLabel: "Sign & Inspect",
      badge: "Overlay",
      monk: "images/companions/monk_vec_sign.png",
      desc: "Overlay angled translucent text watermarks across pages with customizable opacity."
    },
    {
      name: "Page Numbers & Header",
      cat: "sign",
      catLabel: "Sign & Inspect",
      badge: "Layout",
      monk: "images/companions/monk_vec_organize.png",
      desc: "Stamp clean 'Page X of Y' numbering and custom header or footer bands across documents."
    },
    {
      name: "QR Code Stamp",
      cat: "sign",
      catLabel: "Sign & Inspect",
      badge: "ZXing",
      monk: "images/companions/monk_vec_packs.png",
      desc: "Generate crisp ZXing vector QR codes offline and place them onto any selected PDF page."
    },
    {
      name: "Metadata & Inspector",
      cat: "sign",
      catLabel: "Sign & Inspect",
      badge: "Inspector",
      monk: "images/companions/monk_vec_ocr.png",
      desc: "Inspect internal PDF version, dimensions, and encryption status; edit Title, Author & Keywords."
    },
    {
      name: "Compare Two PDFs",
      cat: "sign",
      catLabel: "Sign & Inspect",
      badge: "Line Diff",
      monk: "images/companions/monk_vec_ocr.png",
      desc: "Run a side-by-side offline text and page count diff between two Vault PDF versions."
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
