package com.example.pdf

enum class ToolCategory(val title: String) {
    ORGANIZE_PAGES("Organize & Pages"),
    EDIT_REDACT("Edit, Annotate & Redact"),
    SIGN_FORMS("Signatures & Forms"),
    CONVERT("Convert To & From PDF"),
    CREATE_DESIGN("Create & Design"),
    OCR_OPTIMIZE("OCR, Color & Optimize"),
    SECURITY_COMPARE("Security & Compare")
}

enum class MonkRole {
    MEDITATE_READER,
    MERGE_TWINS,
    SPLIT_CHOP,
    ORGANIZE_ARCHITECT,
    CONVERT_JUGGLER,
    COMPRESS_SQUISH,
    LOCK_GUARDIAN,
    SIGN_SCRIBE,
    OCR_DETECTIVE,
    PACKS_CARRIER,
    CAMERA_SCANNER,
    STUDIO_DESIGNER,
    REDACT_CENSOR,
    COMPARE_DIFF,
    QR_CREATOR,
    CROP_TRIMMER,
    RESIZE_SCALER,
    BOOKLET_FOLDER,
    WATERMARK_STAMPER,
    NUMBER_COUNTER,
    BOOKMARK_RIBBON,
    FORM_BUILDER,
    IMG_TO_PDF,
    PDF_TO_IMG,
    DOC_TO_PDF,
    PDF_TO_DOC,
    IMG_CONVERTER,
    PDF_AUTHOR,
    COLOR_PAINTER,
    UNLOCK_KEY,
    METADATA_TAGGER,
    VERIFY_SHIELD
}

enum class PdfToolType(
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val category: ToolCategory,
    val monkRole: MonkRole,
    val badge: String
) {
    // 1. Organize & Pages
    MERGE(
        title = "Merge PDFs",
        shortTitle = "Merge",
        subtitle = "Combine multiple PDFs in any custom order",
        category = ToolCategory.ORGANIZE_PAGES,
        monkRole = MonkRole.MERGE_TWINS,
        badge = "Combine"
    ),
    SPLIT(
        title = "Split & Extract",
        shortTitle = "Split",
        subtitle = "Split by range, fixed interval, even/odd, or manual points",
        category = ToolCategory.ORGANIZE_PAGES,
        monkRole = MonkRole.SPLIT_CHOP,
        badge = "Even/Odd"
    ),
    ORGANIZE(
        title = "Page Organizer",
        shortTitle = "Organize",
        subtitle = "Reorder, rotate single or all pages, duplicate or delete",
        category = ToolCategory.ORGANIZE_PAGES,
        monkRole = MonkRole.ORGANIZE_ARCHITECT,
        badge = "Visual"
    ),
    RESIZE_NUP(
        title = "Resize & N-Up Pages",
        shortTitle = "Resize / N-Up",
        subtitle = "Convert to A4, Letter, custom size or 2-up / 4-up sheets",
        category = ToolCategory.ORGANIZE_PAGES,
        monkRole = MonkRole.RESIZE_SCALER,
        badge = "N-Up"
    ),
    BOOKLET_POSTER(
        title = "Booklet & Poster Print",
        shortTitle = "Booklet",
        subtitle = "Create folded saddle-stitch booklets or 2x2 poster tile prints",
        category = ToolCategory.ORGANIZE_PAGES,
        monkRole = MonkRole.BOOKLET_FOLDER,
        badge = "Impose"
    ),
    CROP_PDF(
        title = "Crop PDF (Auto & Manual)",
        shortTitle = "Crop PDF",
        subtitle = "Auto-detect margins or manually trim edges on one or all pages",
        category = ToolCategory.ORGANIZE_PAGES,
        monkRole = MonkRole.CROP_TRIMMER,
        badge = "Auto/Manual"
    ),

    // 2. Edit, Annotate & Redact
    REDACT(
        title = "Redact PDF",
        shortTitle = "Redact",
        subtitle = "Burn permanent black or white redaction boxes over sensitive areas",
        category = ToolCategory.EDIT_REDACT,
        monkRole = MonkRole.REDACT_CENSOR,
        badge = "Permanent"
    ),
    WATERMARK(
        title = "Watermark Studio",
        shortTitle = "Watermark",
        subtitle = "Overlay angled translucent text stamps with custom opacity",
        category = ToolCategory.EDIT_REDACT,
        monkRole = MonkRole.WATERMARK_STAMPER,
        badge = "Stamp"
    ),
    PAGE_NUMBERS(
        title = "Header, Footer & Numbers",
        shortTitle = "Numbering",
        subtitle = "Stamp Page X of Y and custom header/footer across pages",
        category = ToolCategory.EDIT_REDACT,
        monkRole = MonkRole.NUMBER_COUNTER,
        badge = "Layout"
    ),
    BOOKMARKS_TOC(
        title = "Bookmarks & TOC",
        shortTitle = "Bookmarks",
        subtitle = "Generate PDF outline bookmarks and an optional Table of Contents page",
        category = ToolCategory.EDIT_REDACT,
        monkRole = MonkRole.BOOKMARK_RIBBON,
        badge = "Outline"
    ),

    // 3. Signatures & Forms
    SIGN(
        title = "Sign PDF",
        shortTitle = "Sign PDF",
        subtitle = "Draw, type, or pick a signature image with copy-to-all pages",
        category = ToolCategory.SIGN_FORMS,
        monkRole = MonkRole.SIGN_SCRIBE,
        badge = "3 Modes"
    ),
    FORMS_STUDIO(
        title = "Forms Fill & Builder",
        shortTitle = "PDF Forms",
        subtitle = "Fill or flatten existing fields and add text, checkbox or date fields",
        category = ToolCategory.SIGN_FORMS,
        monkRole = MonkRole.FORM_BUILDER,
        badge = "Fillable"
    ),

    // 4. Convert To & From PDF
    IMAGES_TO_PDF(
        title = "Images to PDF",
        shortTitle = "Img -> PDF",
        subtitle = "JPG, PNG, WebP to PDF with margin, orientation & scan filters",
        category = ToolCategory.CONVERT,
        monkRole = MonkRole.IMG_TO_PDF,
        badge = "Scanner"
    ),
    PDF_TO_IMAGES(
        title = "PDF to Images / ZIP",
        shortTitle = "PDF -> Img",
        subtitle = "Render PNG or JPG pages with DPI control & grayscale toggle",
        category = ToolCategory.CONVERT,
        monkRole = MonkRole.PDF_TO_IMG,
        badge = "PNG/JPG"
    ),
    DOC_TO_PDF(
        title = "Docs to PDF",
        shortTitle = "Doc -> PDF",
        subtitle = "Convert DOCX, ODT, EPUB, Markdown, HTML, CSV, JSON, TXT",
        category = ToolCategory.CONVERT,
        monkRole = MonkRole.DOC_TO_PDF,
        badge = "8 Formats"
    ),
    PDF_TO_DOCS(
        title = "Extract & Export Text",
        shortTitle = "PDF -> Text",
        subtitle = "Export PDF content to DOCX, Markdown, HTML, TXT, CSV, or JSON",
        category = ToolCategory.CONVERT,
        monkRole = MonkRole.PDF_TO_DOC,
        badge = "6 Formats"
    ),
    IMAGE_CONVERTER(
        title = "Image Format Converter",
        shortTitle = "Img Convert",
        subtitle = "Batch convert JPG, PNG, and WebP images offline with quality slider",
        category = ToolCategory.CONVERT,
        monkRole = MonkRole.IMG_CONVERTER,
        badge = "PNG/WebP"
    ),

    // 5. Create & Design
    CAMERA_SCAN(
        title = "Live Camera Page Scanner",
        shortTitle = "Camera Scan",
        subtitle = "Live viewfinder with automatic document edge crop to PDF",
        category = ToolCategory.CREATE_DESIGN,
        monkRole = MonkRole.CAMERA_SCANNER,
        badge = "Live Scan"
    ),
    LETTER_STUDIO(
        title = "Word & Canvas Studio",
        shortTitle = "Write & Design",
        subtitle = "Create letters, applications & flyers with Word text, photos & signatures",
        category = ToolCategory.CREATE_DESIGN,
        monkRole = MonkRole.STUDIO_DESIGNER,
        badge = "Rich Studio"
    ),
    CREATE_PDF(
        title = "Write PDF from Scratch",
        shortTitle = "Create PDF",
        subtitle = "Author styled PDFs from templates or rich Markdown offline",
        category = ToolCategory.CREATE_DESIGN,
        monkRole = MonkRole.PDF_AUTHOR,
        badge = "Markdown"
    ),
    PHOTO_COLLAGE(
        title = "Passport & Photo Grid",
        shortTitle = "Photo Grid",
        subtitle = "Arrange passport ID photos with cut marks or 2x2 / 3x2 collages",
        category = ToolCategory.CREATE_DESIGN,
        monkRole = MonkRole.PACKS_CARRIER,
        badge = "Cut Marks"
    ),
    QR_STAMP(
        title = "QR Code Generator & Stamp",
        shortTitle = "QR Stamp",
        subtitle = "Create UPI payment or URL QR codes and embed onto any PDF",
        category = ToolCategory.CREATE_DESIGN,
        monkRole = MonkRole.QR_CREATOR,
        badge = "UPI + QR"
    ),

    // 6. OCR, Color & Optimization
    COMPRESS(
        title = "Compress PDF",
        shortTitle = "Compress",
        subtitle = "Reduce PDF size via quality & DPI resampling offline",
        category = ToolCategory.OCR_OPTIMIZE,
        monkRole = MonkRole.COMPRESS_SQUISH,
        badge = "Size Saver"
    ),
    OCR_SCAN(
        title = "Offline OCR & Searchable",
        shortTitle = "OCR Scan",
        subtitle = "Recognize text offline and build searchable PDFs",
        category = ToolCategory.OCR_OPTIMIZE,
        monkRole = MonkRole.OCR_DETECTIVE,
        badge = "Offline OCR"
    ),
    FLATTEN(
        title = "Color Modes & Flatten",
        shortTitle = "Color Modes",
        subtitle = "Flatten layers or convert to Grayscale, 1-bit B&W, or Inverted Dark PDF",
        category = ToolCategory.OCR_OPTIMIZE,
        monkRole = MonkRole.COLOR_PAINTER,
        badge = "4 Modes"
    ),

    // 7. Security & Compare
    PROTECT(
        title = "Protect PDF",
        shortTitle = "Lock PDF",
        subtitle = "AES-128 password lock with print, copy & edit permissions",
        category = ToolCategory.SECURITY_COMPARE,
        monkRole = MonkRole.LOCK_GUARDIAN,
        badge = "AES-128"
    ),
    UNLOCK(
        title = "Unlock PDF",
        shortTitle = "Unlock",
        subtitle = "Decrypt password-protected PDFs when authorized",
        category = ToolCategory.SECURITY_COMPARE,
        monkRole = MonkRole.UNLOCK_KEY,
        badge = "Decrypt"
    ),
    METADATA(
        title = "Metadata & Inspector",
        shortTitle = "Inspect",
        subtitle = "Inspect PDF internals and edit Title, Author & Keywords",
        category = ToolCategory.SECURITY_COMPARE,
        monkRole = MonkRole.METADATA_TAGGER,
        badge = "Metadata"
    ),
    COMPARE(
        title = "Compare Two PDFs",
        shortTitle = "Compare",
        subtitle = "Visual side-by-side page diff & line-by-line text comparison",
        category = ToolCategory.SECURITY_COMPARE,
        monkRole = MonkRole.COMPARE_DIFF,
        badge = "Visual Diff"
    ),
    VERIFY_SIGNATURE(
        title = "Verify Digital Signature",
        shortTitle = "Verify Sign",
        subtitle = "Offline PKCS#7 & green-tick check for e-Mitra, Jan Aadhaar, RajKaj & CCA India PDFs",
        category = ToolCategory.SECURITY_COMPARE,
        monkRole = MonkRole.VERIFY_SHIELD,
        badge = "Green Tick"
    )
}
