package com.example.pdf

enum class ToolCategory(val title: String) {
    ORGANIZE("Organize & Structure"),
    CONVERT_TO("Convert To PDF"),
    CONVERT_FROM("Convert From PDF"),
    OPTIMIZE_SECURITY("Optimize & Security"),
    SIGN_INSPECT("Sign, Stamp & Inspect")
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
    PACKS_CARRIER
}

enum class PdfToolType(
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val category: ToolCategory,
    val monkRole: MonkRole,
    val badge: String
) {
    MERGE(
        title = "Merge PDFs",
        shortTitle = "Merge",
        subtitle = "Combine multiple PDFs in any custom order",
        category = ToolCategory.ORGANIZE,
        monkRole = MonkRole.MERGE_TWINS,
        badge = "PDFBox"
    ),
    SPLIT(
        title = "Split & Extract",
        shortTitle = "Split",
        subtitle = "Split by range, fixed interval, or burst every page",
        category = ToolCategory.ORGANIZE,
        monkRole = MonkRole.SPLIT_CHOP,
        badge = "Ranges"
    ),
    ORGANIZE(
        title = "Page Organizer",
        shortTitle = "Organize",
        subtitle = "Reorder, rotate 90/180/270, duplicate or delete pages",
        category = ToolCategory.ORGANIZE,
        monkRole = MonkRole.ORGANIZE_ARCHITECT,
        badge = "Visual"
    ),
    IMAGES_TO_PDF(
        title = "Images & Scan to PDF",
        shortTitle = "Img -> PDF",
        subtitle = "Turn photos into crisp PDFs with scan contrast & B&W filters",
        category = ToolCategory.CONVERT_TO,
        monkRole = MonkRole.CONVERT_JUGGLER,
        badge = "Scanner"
    ),
    DOC_TO_PDF(
        title = "Docs to PDF",
        shortTitle = "Doc -> PDF",
        subtitle = "Convert DOCX, ODT, EPUB, Markdown, HTML, CSV, JSON, TXT",
        category = ToolCategory.CONVERT_TO,
        monkRole = MonkRole.CONVERT_JUGGLER,
        badge = "8 Formats"
    ),
    LETTER_STUDIO(
        title = "Word & Canvas Studio",
        shortTitle = "Write & Design",
        subtitle = "Create letters, applications & flyers with Word text, photos & signatures",
        category = ToolCategory.CONVERT_TO,
        monkRole = MonkRole.SIGN_SCRIBE,
        badge = "Word+Canva"
    ),
    CREATE_PDF(
        title = "Create PDF Document",
        shortTitle = "Create PDF",
        subtitle = "Author styled PDFs from templates or rich Markdown offline",
        category = ToolCategory.CONVERT_TO,
        monkRole = MonkRole.SIGN_SCRIBE,
        badge = "Markdown"
    ),
    PDF_TO_IMAGES(
        title = "PDF to Images / ZIP",
        shortTitle = "PDF -> Img",
        subtitle = "Render high-DPI PNG or JPG pages into Vault & ZIP bundle",
        category = ToolCategory.CONVERT_FROM,
        monkRole = MonkRole.CONVERT_JUGGLER,
        badge = "PNG/ZIP"
    ),
    PDF_TO_DOCS(
        title = "PDF to Word / MD / HTML",
        shortTitle = "PDF -> Doc",
        subtitle = "Export PDF text & structure to DOCX, Markdown, HTML, or TXT",
        category = ToolCategory.CONVERT_FROM,
        monkRole = MonkRole.CONVERT_JUGGLER,
        badge = "DOCX/MD"
    ),
    OCR_SCAN(
        title = "Offline OCR & Searchable",
        shortTitle = "OCR Scan",
        subtitle = "Extract text from scanned image PDFs & build text PDFs",
        category = ToolCategory.CONVERT_FROM,
        monkRole = MonkRole.OCR_DETECTIVE,
        badge = "On-Device"
    ),
    COMPRESS(
        title = "Compress & Shrink",
        shortTitle = "Compress",
        subtitle = "Reduce PDF size via stream packing or DPI resampling",
        category = ToolCategory.OPTIMIZE_SECURITY,
        monkRole = MonkRole.COMPRESS_SQUISH,
        badge = "Size Saver"
    ),
    PROTECT(
        title = "Encrypt & Lock PDF",
        shortTitle = "Lock PDF",
        subtitle = "AES-128 password lock with print, copy & edit permissions",
        category = ToolCategory.OPTIMIZE_SECURITY,
        monkRole = MonkRole.LOCK_GUARDIAN,
        badge = "AES-128"
    ),
    UNLOCK(
        title = "Unlock PDF",
        shortTitle = "Unlock",
        subtitle = "Decrypt password-protected PDFs when authorized",
        category = ToolCategory.OPTIMIZE_SECURITY,
        monkRole = MonkRole.LOCK_GUARDIAN,
        badge = "Decrypt"
    ),
    FLATTEN(
        title = "Flatten & Grayscale",
        shortTitle = "Flatten",
        subtitle = "Bake forms/annotations & convert to print-ready grayscale",
        category = ToolCategory.OPTIMIZE_SECURITY,
        monkRole = MonkRole.COMPRESS_SQUISH,
        badge = "Print Safe"
    ),
    SIGN(
        title = "Sign & Draw on PDF",
        shortTitle = "Sign PDF",
        subtitle = "Sketch crisp handwritten signatures and stamp onto any page",
        category = ToolCategory.SIGN_INSPECT,
        monkRole = MonkRole.SIGN_SCRIBE,
        badge = "Ink Pad"
    ),
    WATERMARK(
        title = "Watermark Studio",
        shortTitle = "Watermark",
        subtitle = "Overlay angled translucent text stamps with custom opacity",
        category = ToolCategory.SIGN_INSPECT,
        monkRole = MonkRole.SIGN_SCRIBE,
        badge = "Stamp"
    ),
    PAGE_NUMBERS(
        title = "Page Numbers & Header",
        shortTitle = "Numbering",
        subtitle = "Stamp Page X of Y and custom header/footer across pages",
        category = ToolCategory.SIGN_INSPECT,
        monkRole = MonkRole.ORGANIZE_ARCHITECT,
        badge = "Layout"
    ),
    QR_STAMP(
        title = "QR Code Stamp",
        shortTitle = "QR Stamp",
        subtitle = "Embed offline ZXing QR codes on any PDF page",
        category = ToolCategory.SIGN_INSPECT,
        monkRole = MonkRole.PACKS_CARRIER,
        badge = "ZXing"
    ),
    METADATA(
        title = "Metadata & Inspector",
        shortTitle = "Inspect",
        subtitle = "Inspect PDF internals and edit Title, Author & Keywords",
        category = ToolCategory.SIGN_INSPECT,
        monkRole = MonkRole.OCR_DETECTIVE,
        badge = "Metadata"
    ),
    COMPARE(
        title = "Compare Two PDFs",
        shortTitle = "Compare",
        subtitle = "Offline line-by-line text & page count diff between two PDFs",
        category = ToolCategory.SIGN_INSPECT,
        monkRole = MonkRole.OCR_DETECTIVE,
        badge = "Diff"
    )
}
