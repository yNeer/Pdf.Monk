package com.example.pdf

/**
 * Runtime feature bridge that executes native compiled pure-Rust `pdf_monk_core` functions via JNI
 * whenever `libpdf_monk_core.so` is bundled in the APK (compiled in CI with `cargo-ndk --features android-jni`),
 * and falls back gracefully to the Apache-2.0 Kotlin/PdfBox implementation in JVM unit tests or non-NDK builds.
 */
object PdfMonkCoreBridge {

    val isNativeRustAvailable: Boolean by lazy {
        try {
            System.loadLibrary("pdf_monk_core")
            true
        } catch (e: UnsatisfiedLinkError) {
            e.message?.contains("already loaded in another classloader", ignoreCase = true) == true
        } catch (_: Throwable) {
            false
        }
    }

    val engineVersionLabel: String
        get() = if (isNativeRustAvailable) {
            runCatching { nativeVersion() }.getOrDefault("pdf_monk_core (native)")
        } else {
            "Kotlin/PdfBox fallback (Rust ready)"
        }

    /**
     * Strictly executes Rust's `snap_stroke_points` over JNI (no Kotlin duplicate).
     */
    fun snapStroke(points: List<Pair<Float, Float>>): List<Pair<Float, Float>>? {
        if (!isNativeRustAvailable || points.size < 4) return null
        val flat = FloatArray(points.size * 2)
        points.forEachIndexed { idx, (x, y) ->
            flat[idx * 2] = x
            flat[idx * 2 + 1] = y
        }
        val snapped = nativeSnapStroke(flat) ?: return null
        if (snapped.size < 4 || snapped.size % 2 != 0) return null
        return List(snapped.size / 2) { i -> snapped[i * 2] to snapped[i * 2 + 1] }
    }

    /**
     * Prefers Rust's fsync + atomic rename writer when `libpdf_monk_core.so` is loaded.
     */
    fun atomicWriteBytes(targetPath: String, content: ByteArray): Boolean {
        if (isNativeRustAvailable) {
            return runCatching { nativeAtomicWriteFile(targetPath, content) }.getOrDefault(false)
        }
        return false
    }

    /**
     * Prefers Rust's `lopdf` metadata & SHA-256 inspector JSON when native library is loaded.
     */
    fun inspectPdfBytesJson(bytes: ByteArray): String? {
        if (!isNativeRustAvailable) return null
        return runCatching { nativeInspectPdfBytesJson(bytes) }.getOrNull()
    }

    /**
     * Prefers Rust's normalized case-insensitive matcher when native library is loaded.
     */
    fun searchTextNormalizedJson(
        haystack: String,
        query: String,
        caseSensitive: Boolean = false,
        wholeWords: Boolean = false
    ): String? {
        if (!isNativeRustAvailable) return null
        return runCatching {
            nativeSearchTextJson(haystack, query, caseSensitive, wholeWords)
        }.getOrNull()
    }

    /**
     * Prefers Rust's `lopdf` page rotator when native library is loaded.
     */
    fun rotatePagesNative(
        inputPath: String,
        pageSpec: String,
        degrees: Int,
        outputPath: String
    ): Int {
        if (!isNativeRustAvailable) return -1
        return runCatching {
            nativeRotatePages(inputPath, pageSpec, degrees, outputPath)
        }.getOrDefault(-1)
    }

    /**
     * Prefers Rust's `lopdf` header/footer/page-number stamper when native library is loaded.
     * Returns stamped page count on success, or `-1` when unavailable/failed so caller falls back.
     */
    fun stampHeaderFooterNative(
        inputPath: String,
        outputPath: String,
        options: HeaderFooterOptions
    ): Int {
        if (!isNativeRustAvailable) return -1
        val json = org.json.JSONObject().apply {
            put("header_enabled", options.headerEnabled)
            put("header_text", options.headerText)
            put("header_alignment", options.headerAlignment.name)
            put("show_header_divider", options.showHeaderDivider)
            put("footer_enabled", options.footerEnabled)
            put("footer_text", options.footerText)
            put("footer_alignment", options.footerAlignment.name)
            put("show_footer_divider", options.showFooterDivider)
            put("page_numbers_enabled", options.pageNumbersEnabled)
            put("number_position", options.numberPosition.name)
            put("number_format", options.numberFormat.name)
            put("start_number", options.startNumber)
            put("skip_first_page", options.skipFirstPage)
            put("font_size_pt", options.fontSizePt.toDouble())
            put("margin_pt", options.marginPt.toDouble())
            put("color_rgb", org.json.JSONArray(listOf(options.colorRgb.first.toDouble(), options.colorRgb.second.toDouble(), options.colorRgb.third.toDouble())))
            put("accent_rgb", org.json.JSONArray(listOf(options.accentRgb.first.toDouble(), options.accentRgb.second.toDouble(), options.accentRgb.third.toDouble())))
        }.toString()
        return runCatching {
            nativeStampHeaderFooterJson(inputPath, outputPath, json)
        }.getOrDefault(-1)
    }

    /**
     * Prefers Rust's `lopdf` AcroForm inspector when native library is loaded.
     */
    fun inspectFormsNative(inputPath: String): List<PdfFormFieldInfo>? {
        if (!isNativeRustAvailable) return null
        val json = runCatching { nativeInspectFormsJson(inputPath) }.getOrNull() ?: return null
        return runCatching {
            val arr = org.json.JSONArray(json)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                PdfFormFieldInfo(
                    name = o.optString("name", "field_${i + 1}"),
                    isCheckBox = o.optBoolean("is_checkbox", false),
                    textValue = o.optString("text_value", ""),
                    isChecked = o.optBoolean("is_checked", false),
                    isReadOnly = o.optBoolean("is_read_only", false)
                )
            }
        }.getOrNull()
    }

    /**
     * Prefers Rust's `lopdf` AcroForm builder with real `/AP` appearance streams when native library is loaded.
     */
    fun addFillableFieldsNative(
        inputPath: String,
        outputPath: String,
        specs: List<NewFormFieldSpec>
    ): Int {
        if (!isNativeRustAvailable || specs.isEmpty()) return -1
        val arr = org.json.JSONArray()
        specs.forEach { s ->
            arr.put(org.json.JSONObject().apply {
                put("name", s.name)
                put("kind", s.kind.name)
                put("page_index", s.pageIndex)
                put("norm_x", s.normX.toDouble())
                put("norm_y", s.normY.toDouble())
                put("norm_w", s.normW.toDouble())
                put("norm_h", s.normH.toDouble())
                put("default_value", s.defaultValue)
            })
        }
        return runCatching {
            nativeAddFillableFieldsJson(inputPath, outputPath, arr.toString())
        }.getOrDefault(-1)
    }

    /**
     * Prefers Rust's `lopdf` AcroForm filler & flattener when native library is loaded.
     */
    fun fillOrFlattenFormNative(
        inputPath: String,
        outputPath: String,
        textValues: Map<String, String>,
        checkValues: Map<String, Boolean>,
        flatten: Boolean
    ): Int {
        if (!isNativeRustAvailable) return -1
        val req = org.json.JSONObject().apply {
            put("text_values", org.json.JSONObject(textValues))
            put("check_values", org.json.JSONObject(checkValues))
            put("flatten", flatten)
        }.toString()
        return runCatching {
            nativeFillOrFlattenFormJson(inputPath, outputPath, req)
        }.getOrDefault(-1)
    }

    /**
     * Prefers Rust's `lopdf` PDF merger when native library is loaded.
     */
    fun mergePdfsNative(inputPaths: List<String>, outputPath: String): Int {
        if (!isNativeRustAvailable || inputPaths.isEmpty()) return -1
        val json = org.json.JSONArray(inputPaths).toString()
        return runCatching { nativeMergePdfsJson(json, outputPath) }.getOrDefault(-1)
    }

    /**
     * Prefers Rust's `lopdf` page extractor (`"1,3,5-7"`) when native library is loaded.
     */
    fun extractPagesNative(inputPath: String, pageSpec: String, outputPath: String): Int {
        if (!isNativeRustAvailable) return -1
        return runCatching { nativeExtractPages(inputPath, pageSpec, outputPath) }.getOrDefault(-1)
    }

    /**
     * Prefers Rust's `lopdf` page deleter when native library is loaded.
     */
    fun deletePagesNative(inputPath: String, pageSpec: String, outputPath: String): Int {
        if (!isNativeRustAvailable) return -1
        return runCatching { nativeDeletePages(inputPath, pageSpec, outputPath) }.getOrDefault(-1)
    }

    /**
     * Prefers Rust's `lopdf` fixed-size splitter when native library is loaded.
     */
    fun splitEveryNNative(inputPath: String, chunkSize: Int, outDir: String): List<String>? {
        if (!isNativeRustAvailable || chunkSize <= 0) return null
        val json = runCatching { nativeSplitEveryNJson(inputPath, chunkSize, outDir) }.getOrNull()
            ?: return null
        return runCatching {
            val arr = org.json.JSONArray(json)
            List(arr.length()) { i -> arr.getString(i) }
        }.getOrNull()
    }

    /**
     * Prefers Rust's `lopdf` object-pruning & compression optimizer when native library is loaded.
     * Returns new file size in bytes, or `-1` on fallback.
     */
    fun optimizePdfNative(inputPath: String, outputPath: String): Long {
        if (!isNativeRustAvailable) return -1L
        return runCatching { nativeOptimizePdf(inputPath, outputPath) }.getOrDefault(-1L)
    }

    /**
     * Prefers Rust's `lopdf` metadata writer when native library is loaded.
     */
    fun setMetadataNative(
        inputPath: String,
        outputPath: String,
        title: String? = null,
        author: String? = null,
        subject: String? = null,
        keywords: String? = null,
        creator: String? = null,
        producer: String? = null
    ): Boolean {
        if (!isNativeRustAvailable) return false
        val json = org.json.JSONObject().apply {
            if (title != null) put("title", title)
            if (author != null) put("author", author)
            if (subject != null) put("subject", subject)
            if (keywords != null) put("keywords", keywords)
            if (creator != null) put("creator", creator)
            if (producer != null) put("producer", producer)
        }.toString()
        return runCatching { nativeSetMetadataJson(inputPath, outputPath, json) }.getOrDefault(false)
    }

    /**
     * Prefers Rust's `lopdf` per-page text extractor when native library is loaded.
     */
    fun extractTextPagesNative(inputPath: String): List<String>? {
        if (!isNativeRustAvailable) return null
        val json = runCatching { nativeExtractTextPagesJson(inputPath) }.getOrNull() ?: return null
        return runCatching {
            val arr = org.json.JSONArray(json)
            List(arr.length()) { i -> arr.getString(i) }
        }.getOrNull()
    }

    /**
     * Prefers Rust's `lopdf` PDF search engine when native library is loaded.
     */
    fun searchPdfNativeJson(
        inputPath: String,
        query: String,
        caseSensitive: Boolean = false,
        wholeWords: Boolean = false
    ): String? {
        if (!isNativeRustAvailable) return null
        return runCatching {
            nativeSearchPdfJson(inputPath, query, caseSensitive, wholeWords)
        }.getOrNull()
    }

    /**
     * Prefers Rust's `lopdf` bookmark/outline extractor when native library is loaded.
     */
    fun extractOutlineNativeJson(inputPath: String): String? {
        if (!isNativeRustAvailable) return null
        return runCatching { nativeExtractOutlineJson(inputPath) }.getOrNull()
    }

    /**
     * Prefers Rust's `lopdf` text PDF generator when native library is loaded.
     */
    fun createTextPdfNative(title: String, text: String, outputPath: String): Long {
        if (!isNativeRustAvailable) return -1L
        return runCatching { nativeCreateTextPdf(title, text, outputPath) }.getOrDefault(-1L)
    }

    /**
     * Prefers Rust's `lopdf` rotated semi-transparent watermark stamper when native library is loaded.
     */
    fun stampWatermarkNative(
        inputPath: String,
        outputPath: String,
        text: String,
        opacity: Float = 0.22f,
        fontSizePt: Float = 48f,
        rotationDeg: Float = 42f,
        colorRgb: Triple<Float, Float, Float> = Triple(0.85f, 0.33f, 0.06f)
    ): Int {
        if (!isNativeRustAvailable) return -1
        val json = org.json.JSONObject().apply {
            put("text", text)
            put("opacity", opacity.toDouble())
            put("font_size_pt", fontSizePt.toDouble())
            put("rotation_deg", rotationDeg.toDouble())
            put(
                "color_rgb",
                org.json.JSONArray(
                    listOf(colorRgb.first.toDouble(), colorRgb.second.toDouble(), colorRgb.third.toDouble())
                )
            )
        }.toString()
        return runCatching { nativeStampWatermarkJson(inputPath, outputPath, json) }.getOrDefault(-1)
    }

    /**
     * Prefers Rust's `lopdf` page organizer (reorder/duplicate/delete/rotate) when native library is loaded.
     */
    fun organizePagesNative(
        inputPath: String,
        outputPath: String,
        order1Based: List<Int>,
        rotationsDeg: List<Int> = emptyList()
    ): Int {
        if (!isNativeRustAvailable || order1Based.isEmpty()) return -1
        val req = org.json.JSONObject().apply {
            put("order_1based", org.json.JSONArray(order1Based))
            put("rotations_deg", org.json.JSONArray(rotationsDeg))
        }.toString()
        return runCatching { nativeOrganizePagesJson(inputPath, outputPath, req) }.getOrDefault(-1)
    }

    /**
     * Prefers Rust's Laplacian blur sharpness scorer when native library is loaded.
     */
    fun blurScoreNative(imageBytes: ByteArray): Float {
        if (!isNativeRustAvailable) return -1f
        return runCatching { nativeBlurScore(imageBytes) }.getOrDefault(-1f)
    }

    @JvmStatic
    private external fun nativeVersion(): String

    @JvmStatic
    private external fun nativeAtomicWriteFile(targetPath: String, content: ByteArray): Boolean

    @JvmStatic
    private external fun nativeInspectPdfBytesJson(pdfBytes: ByteArray): String?

    @JvmStatic
    private external fun nativeSnapStroke(xyPoints: FloatArray): FloatArray?

    @JvmStatic
    private external fun nativeSearchTextJson(
        haystack: String,
        query: String,
        caseSensitive: Boolean,
        wholeWords: Boolean
    ): String?

    @JvmStatic
    private external fun nativeRotatePages(
        inputPath: String,
        pageSpec: String,
        degrees: Int,
        outputPath: String
    ): Int

    @JvmStatic
    private external fun nativeStampHeaderFooterJson(
        inputPath: String,
        outputPath: String,
        specJson: String
    ): Int

    @JvmStatic
    private external fun nativeInspectFormsJson(inputPath: String): String?

    @JvmStatic
    private external fun nativeAddFillableFieldsJson(
        inputPath: String,
        outputPath: String,
        fieldsJson: String
    ): Int

    @JvmStatic
    private external fun nativeFillOrFlattenFormJson(
        inputPath: String,
        outputPath: String,
        requestJson: String
    ): Int

    @JvmStatic
    private external fun nativeMergePdfsJson(inputsJson: String, outputPath: String): Int

    @JvmStatic
    private external fun nativeExtractPages(inputPath: String, pageSpec: String, outputPath: String): Int

    @JvmStatic
    private external fun nativeDeletePages(inputPath: String, pageSpec: String, outputPath: String): Int

    @JvmStatic
    private external fun nativeSplitEveryNJson(inputPath: String, chunkSize: Int, outDir: String): String?

    @JvmStatic
    private external fun nativeOptimizePdf(inputPath: String, outputPath: String): Long

    @JvmStatic
    private external fun nativeSetMetadataJson(inputPath: String, outputPath: String, metaJson: String): Boolean

    @JvmStatic
    private external fun nativeExtractTextPagesJson(inputPath: String): String?

    @JvmStatic
    private external fun nativeSearchPdfJson(
        inputPath: String,
        query: String,
        caseSensitive: Boolean,
        wholeWords: Boolean
    ): String?

    @JvmStatic
    private external fun nativeExtractOutlineJson(inputPath: String): String?

    @JvmStatic
    private external fun nativeCreateTextPdf(title: String, text: String, outputPath: String): Long

    @JvmStatic
    private external fun nativeStampWatermarkJson(inputPath: String, outputPath: String, specJson: String): Int

    @JvmStatic
    private external fun nativeOrganizePagesJson(inputPath: String, outputPath: String, requestJson: String): Int

    fun cropPagesNative(
        inputPath: String,
        outputPath: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        targetPage0Based: Int = -1
    ): Int {
        if (!isNativeRustAvailable) return -1
        return runCatching {
            nativeCropPages(inputPath, outputPath, left, top, right, bottom, targetPage0Based)
        }.getOrDefault(-1)
    }

    fun maintainRecentAndTrashNative(
        recentDir: String,
        trashDir: String,
        nowMs: Long,
        recentMaxAgeMs: Long,
        trashMaxAgeMs: Long
    ): Pair<Int, Int>? {
        if (!isNativeRustAvailable) return null
        return runCatching {
            val packed = nativeMaintainRecentAndTrash(recentDir, trashDir, nowMs, recentMaxAgeMs, trashMaxAgeMs)
            val moved = (packed ushr 32).toInt()
            val purged = (packed and 0xFFFF_FFFFL).toInt()
            moved to purged
        }.getOrNull()
    }

    fun detectDocumentBoundsNative(imageBytes: ByteArray): NormalizedCropRect? {
        if (!isNativeRustAvailable) return null
        return runCatching {
            val arr = nativeDetectDocumentBounds(imageBytes) ?: return null
            if (arr.size != 4) return null
            NormalizedCropRect(left = arr[0], top = arr[1], right = arr[2], bottom = arr[3])
        }.getOrNull()
    }

    @JvmStatic
    private external fun nativeBlurScore(imageBytes: ByteArray): Float

    @JvmStatic
    private external fun nativeDetectDocumentBounds(imageBytes: ByteArray): FloatArray?

    @JvmStatic
    private external fun nativeCropPages(
        inputPath: String,
        outputPath: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        targetPage0Based: Int
    ): Int

    @JvmStatic
    private external fun nativeMaintainRecentAndTrash(
        recentDir: String,
        trashDir: String,
        nowMs: Long,
        recentMaxAgeMs: Long,
        trashMaxAgeMs: Long
    ): Long
}
