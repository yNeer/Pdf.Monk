package com.example.pdf

/**
 * Runtime feature bridge that executes native compiled pure-Rust `pdf_monk_core` functions via JNI
 * whenever `libpdf_monk_core.so` is bundled in the APK (compiled in CI with `cargo-ndk --features android-jni`),
 * and falls back gracefully to the Apache-2.0 Kotlin/PdfBox implementation in JVM unit tests or non-NDK builds.
 */
object PdfMonkCoreBridge {

    val isNativeRustAvailable: Boolean by lazy {
        runCatching {
            System.loadLibrary("pdf_monk_core")
            true
        }.getOrDefault(false)
    }

    val engineVersionLabel: String
        get() = if (isNativeRustAvailable) {
            runCatching { nativeVersion() }.getOrDefault("pdf_monk_core (native)")
        } else {
            "Kotlin/PdfBox fallback (Rust ready)"
        }

    /**
     * Prefers Rust's `snap_stroke_points` over JNI when loaded; falls back to Kotlin `ShapeSnap.recognise`.
     */
    fun snapStroke(points: List<Pair<Float, Float>>): List<Pair<Float, Float>>? {
        if (isNativeRustAvailable && points.size >= 4) {
            val flat = FloatArray(points.size * 2)
            points.forEachIndexed { idx, (x, y) ->
                flat[idx * 2] = x
                flat[idx * 2 + 1] = y
            }
            val snapped = runCatching { nativeSnapStroke(flat) }.getOrNull()
            if (snapped != null && snapped.size >= 4 && snapped.size % 2 == 0) {
                return List(snapped.size / 2) { i -> snapped[i * 2] to snapped[i * 2 + 1] }
            }
            return null
        }
        return ShapeSnap.recognise(points)?.toPoints()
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
}
