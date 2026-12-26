package com.example.pdf

/**
 * Modular descriptor metadata powering step hints, search tags, and zero-reupload
 * pipeline chaining across all offline PDF Monk tools.
 */
data class PdfToolDescriptor(
    val tool: PdfToolType,
    val keywords: List<String>,
    val stepHint: String,
    val chainTargets: List<PdfToolType>
)

object PdfToolRegistry {

    private val defaultChainTargets = listOf(
        PdfToolType.COMPRESS,
        PdfToolType.SIGN,
        PdfToolType.WATERMARK,
        PdfToolType.PAGE_NUMBERS,
        PdfToolType.PROTECT
    )

    val descriptors: Map<PdfToolType, PdfToolDescriptor> = mapOf(
        PdfToolType.MERGE to PdfToolDescriptor(
            tool = PdfToolType.MERGE,
            keywords = listOf("combine", "join", "append", "merge"),
            stepHint = "Pick 2+ PDFs -> Arrange order -> Merge -> Chain or Export",
            chainTargets = listOf(PdfToolType.PAGE_NUMBERS, PdfToolType.COMPRESS, PdfToolType.WATERMARK, PdfToolType.BOOKMARKS_TOC, PdfToolType.PROTECT)
        ),
        PdfToolType.SPLIT to PdfToolDescriptor(
            tool = PdfToolType.SPLIT,
            keywords = listOf("range", "even", "odd", "burst", "extract", "interval"),
            stepHint = "Pick PDF -> Choose range / interval / even-odd -> Split -> Chain",
            chainTargets = listOf(PdfToolType.COMPRESS, PdfToolType.SIGN, PdfToolType.PROTECT, PdfToolType.WATERMARK)
        ),
        PdfToolType.ORGANIZE to PdfToolDescriptor(
            tool = PdfToolType.ORGANIZE,
            keywords = listOf("sort", "reorder", "rotate", "delete", "duplicate"),
            stepHint = "Pick PDF -> Rotate, reorder, or remove thumbnails -> Rebuild -> Chain",
            chainTargets = listOf(PdfToolType.PAGE_NUMBERS, PdfToolType.COMPRESS, PdfToolType.SIGN, PdfToolType.PROTECT)
        ),
        PdfToolType.RESIZE_NUP to PdfToolDescriptor(
            tool = PdfToolType.RESIZE_NUP,
            keywords = listOf("a4", "letter", "legal", "a5", "nup", "2-up", "4-up", "sheet", "resize"),
            stepHint = "Pick PDF -> Set target size & pages per sheet -> Rebuild -> Chain",
            chainTargets = listOf(PdfToolType.COMPRESS, PdfToolType.PAGE_NUMBERS, PdfToolType.WATERMARK, PdfToolType.PROTECT)
        ),
        PdfToolType.BOOKLET_POSTER to PdfToolDescriptor(
            tool = PdfToolType.BOOKLET_POSTER,
            keywords = listOf("booklet", "poster", "tile", "imposition", "saddle", "fold"),
            stepHint = "Pick PDF -> Choose Booklet or 2x2 Poster Print -> Generate -> Chain",
            chainTargets = listOf(PdfToolType.PAGE_NUMBERS, PdfToolType.COMPRESS, PdfToolType.PDF_TO_IMAGES)
        ),
        PdfToolType.REDACT to PdfToolDescriptor(
            tool = PdfToolType.REDACT,
            keywords = listOf("redact", "censor", "blackout", "privacy", "sanitize"),
            stepHint = "Pick PDF -> Set redaction box & color -> Burn & Rasterize -> Chain",
            chainTargets = listOf(PdfToolType.COMPRESS, PdfToolType.WATERMARK, PdfToolType.PROTECT)
        ),
        PdfToolType.WATERMARK to PdfToolDescriptor(
            tool = PdfToolType.WATERMARK,
            keywords = listOf("watermark", "stamp", "confidential", "draft", "overlay"),
            stepHint = "Pick PDF -> Set text, opacity, angle & size -> Stamp -> Chain",
            chainTargets = listOf(PdfToolType.FLATTEN, PdfToolType.COMPRESS, PdfToolType.PROTECT)
        ),
        PdfToolType.PAGE_NUMBERS to PdfToolDescriptor(
            tool = PdfToolType.PAGE_NUMBERS,
            keywords = listOf("header", "footer", "number", "pagination", "bates"),
            stepHint = "Pick PDF -> Add header text & Page X of Y alignment -> Apply -> Chain",
            chainTargets = listOf(PdfToolType.WATERMARK, PdfToolType.COMPRESS, PdfToolType.PROTECT)
        ),
        PdfToolType.BOOKMARKS_TOC to PdfToolDescriptor(
            tool = PdfToolType.BOOKMARKS_TOC,
            keywords = listOf("bookmark", "outline", "toc", "table of contents", "index"),
            stepHint = "Pick PDF -> Add Title:Page outline entries -> Embed & Prepend TOC -> Chain",
            chainTargets = listOf(PdfToolType.PAGE_NUMBERS, PdfToolType.PROTECT, PdfToolType.COMPRESS)
        ),
        PdfToolType.SIGN to PdfToolDescriptor(
            tool = PdfToolType.SIGN,
            keywords = listOf("signature", "draw", "type", "initial", "autograph"),
            stepHint = "Pick PDF -> Draw, type, or pick signature image -> Single or All pages",
            chainTargets = listOf(PdfToolType.FLATTEN, PdfToolType.PROTECT, PdfToolType.COMPRESS)
        ),
        PdfToolType.FORMS_STUDIO to PdfToolDescriptor(
            tool = PdfToolType.FORMS_STUDIO,
            keywords = listOf("form", "acroform", "checkbox", "textfield", "date", "fill", "flatten"),
            stepHint = "Pick PDF -> Fill existing form or add Text/Checkbox/Date fields -> Save",
            chainTargets = listOf(PdfToolType.SIGN, PdfToolType.FLATTEN, PdfToolType.PROTECT)
        ),
        PdfToolType.IMAGES_TO_PDF to PdfToolDescriptor(
            tool = PdfToolType.IMAGES_TO_PDF,
            keywords = listOf("jpg", "png", "webp", "photo", "margin", "orientation"),
            stepHint = "Pick photos -> Configure margins, orientation & scan filter -> Build PDF",
            chainTargets = listOf(PdfToolType.OCR_SCAN, PdfToolType.COMPRESS, PdfToolType.PAGE_NUMBERS, PdfToolType.PROTECT)
        ),
        PdfToolType.PDF_TO_IMAGES to PdfToolDescriptor(
            tool = PdfToolType.PDF_TO_IMAGES,
            keywords = listOf("png", "jpg", "render", "export", "zip", "grayscale"),
            stepHint = "Pick PDF -> Choose PNG/JPG, DPI width & grayscale -> Export ZIP",
            chainTargets = emptyList()
        ),
        PdfToolType.DOC_TO_PDF to PdfToolDescriptor(
            tool = PdfToolType.DOC_TO_PDF,
            keywords = listOf("docx", "odt", "epub", "markdown", "html", "csv", "json", "txt"),
            stepHint = "Pick DOCX/ODT/EPUB/MD/CSV/JSON -> Choose paper preset -> Convert",
            chainTargets = listOf(PdfToolType.PAGE_NUMBERS, PdfToolType.WATERMARK, PdfToolType.SIGN, PdfToolType.PROTECT)
        ),
        PdfToolType.PDF_TO_DOCS to PdfToolDescriptor(
            tool = PdfToolType.PDF_TO_DOCS,
            keywords = listOf("word", "docx", "markdown", "csv", "json", "txt", "copy"),
            stepHint = "Pick PDF -> Select DOCX, MD, HTML, CSV, JSON, or TXT -> Extract & Copy",
            chainTargets = emptyList()
        ),
        PdfToolType.IMAGE_CONVERTER to PdfToolDescriptor(
            tool = PdfToolType.IMAGE_CONVERTER,
            keywords = listOf("png", "jpg", "webp", "convert", "image"),
            stepHint = "Pick images -> Select target format & quality -> Batch Convert offline",
            chainTargets = emptyList()
        ),
        PdfToolType.CAMERA_SCAN to PdfToolDescriptor(
            tool = PdfToolType.CAMERA_SCAN,
            keywords = listOf("camera", "camerax", "crop", "deskew", "edge"),
            stepHint = "Frame document -> Capture & Auto Edge Crop -> Build multi-page PDF",
            chainTargets = listOf(PdfToolType.OCR_SCAN, PdfToolType.COMPRESS, PdfToolType.SIGN)
        ),
        PdfToolType.LETTER_STUDIO to PdfToolDescriptor(
            tool = PdfToolType.LETTER_STUDIO,
            keywords = listOf("letter", "application", "flyer", "editor", "word", "canvas"),
            stepHint = "Pick layout -> Drag & edit Word blocks, photos & signatures -> Export PDF/DOCX",
            chainTargets = listOf(PdfToolType.WATERMARK, PdfToolType.COMPRESS, PdfToolType.PROTECT)
        ),
        PdfToolType.CREATE_PDF to PdfToolDescriptor(
            tool = PdfToolType.CREATE_PDF,
            keywords = listOf("write", "markdown", "template", "author"),
            stepHint = "Load template or write Markdown -> Generate clean offline PDF -> Chain",
            chainTargets = listOf(PdfToolType.PAGE_NUMBERS, PdfToolType.WATERMARK, PdfToolType.SIGN, PdfToolType.PROTECT)
        ),
        PdfToolType.PHOTO_COLLAGE to PdfToolDescriptor(
            tool = PdfToolType.PHOTO_COLLAGE,
            keywords = listOf("passport", "collage", "id photo", "cut marks", "grid"),
            stepHint = "Pick photos -> Choose Passport Grid (cut marks) or 2x2/3x2 -> Build PDF",
            chainTargets = listOf(PdfToolType.COMPRESS, PdfToolType.PDF_TO_IMAGES)
        ),
        PdfToolType.QR_STAMP to PdfToolDescriptor(
            tool = PdfToolType.QR_STAMP,
            keywords = listOf("qr", "upi", "payment", "barcode", "link"),
            stepHint = "Enter URL or build UPI payment link -> Preview QR -> Export PNG or Stamp PDF",
            chainTargets = listOf(PdfToolType.FLATTEN, PdfToolType.PROTECT)
        ),
        PdfToolType.COMPRESS to PdfToolDescriptor(
            tool = PdfToolType.COMPRESS,
            keywords = listOf("shrink", "size", "dpi", "optimize", "kb", "mb"),
            stepHint = "Pick PDF -> Tune JPEG quality & DPI width -> Compress -> Chain",
            chainTargets = listOf(PdfToolType.PROTECT, PdfToolType.WATERMARK, PdfToolType.SIGN)
        ),
        PdfToolType.OCR_SCAN to PdfToolDescriptor(
            tool = PdfToolType.OCR_SCAN,
            keywords = listOf("ocr", "recognize", "searchable", "tesseract", "text"),
            stepHint = "Pick scanned PDF -> Run Tesseract OCR -> Extract or embed 3 Tr text layer",
            chainTargets = listOf(PdfToolType.COMPRESS, PdfToolType.PDF_TO_DOCS, PdfToolType.PROTECT)
        ),
        PdfToolType.FLATTEN to PdfToolDescriptor(
            tool = PdfToolType.FLATTEN,
            keywords = listOf("flatten", "grayscale", "black", "white", "1-bit", "invert", "dark mode"),
            stepHint = "Pick PDF -> Pick Flatten, Grayscale, 1-Bit B&W, or Dark Invert -> Run -> Chain",
            chainTargets = listOf(PdfToolType.COMPRESS, PdfToolType.PROTECT)
        ),
        PdfToolType.PROTECT to PdfToolDescriptor(
            tool = PdfToolType.PROTECT,
            keywords = listOf("password", "encrypt", "aes", "permissions", "lock"),
            stepHint = "Pick PDF -> Set open/owner passwords & permissions -> Lock with AES-128",
            chainTargets = emptyList()
        ),
        PdfToolType.UNLOCK to PdfToolDescriptor(
            tool = PdfToolType.UNLOCK,
            keywords = listOf("decrypt", "remove password", "unlock"),
            stepHint = "Pick locked PDF -> Enter current password -> Decrypt -> Chain",
            chainTargets = listOf(PdfToolType.ORGANIZE, PdfToolType.SIGN, PdfToolType.COMPRESS, PdfToolType.WATERMARK)
        ),
        PdfToolType.METADATA to PdfToolDescriptor(
            tool = PdfToolType.METADATA,
            keywords = listOf("title", "author", "keywords", "subject", "info"),
            stepHint = "Pick PDF -> Inspect page metrics & edit info tags -> Save -> Chain",
            chainTargets = listOf(PdfToolType.PROTECT, PdfToolType.COMPRESS)
        ),
        PdfToolType.COMPARE to PdfToolDescriptor(
            tool = PdfToolType.COMPARE,
            keywords = listOf("diff", "compare", "visual", "side-by-side"),
            stepHint = "Pick Left PDF & Right PDF -> Run Visual + Text Diff -> Review changes",
            chainTargets = emptyList()
        ),
        PdfToolType.VERIFY_SIGNATURE to PdfToolDescriptor(
            tool = PdfToolType.VERIFY_SIGNATURE,
            keywords = listOf("verify", "digital signature", "green tick", "dsc", "pkcs7", "cms", "cca", "emitra", "e-mitra", "jan aadhaar", "rajkaj", "rajasthan", "gov"),
            stepHint = "Pick signed PDF -> Verify offline PKCS#7 -> Inspect certificate details",
            chainTargets = listOf(PdfToolType.METADATA, PdfToolType.PROTECT)
        ),
        PdfToolType.CROP_PDF to PdfToolDescriptor(
            tool = PdfToolType.CROP_PDF,
            keywords = listOf("crop", "auto crop", "manual crop", "trim", "margin", "margins", "whitespace", "cut edges"),
            stepHint = "Pick PDF -> Choose Auto Crop or Manual Crop -> Apply to page or all pages",
            chainTargets = listOf(PdfToolType.COMPRESS, PdfToolType.RESIZE_NUP, PdfToolType.WATERMARK)
        )
    )

    fun descriptorFor(tool: PdfToolType): PdfToolDescriptor =
        descriptors[tool] ?: PdfToolDescriptor(
            tool = tool,
            keywords = emptyList(),
            stepHint = "Select file -> Configure options -> Process & Chain or Export",
            chainTargets = defaultChainTargets
        )

    fun matchesQuery(tool: PdfToolType, query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        val desc = descriptorFor(tool)
        return tool.title.lowercase().contains(q) ||
            tool.shortTitle.lowercase().contains(q) ||
            tool.subtitle.lowercase().contains(q) ||
            tool.badge.lowercase().contains(q) ||
            tool.category.title.lowercase().contains(q) ||
            desc.keywords.any { it.contains(q) }
    }
}
