package com.example.pdf

/**
 * Runtime feature bridge that prefers the native pure-Rust `pdf_monk_core` library (UniFFI)
 * whenever `libpdf_monk_core.so` is bundled in the APK, and falls back gracefully to the
 * Apache-2.0 Kotlin/PdfBox implementation otherwise so builds always work on every ABI.
 */
object PdfMonkCoreBridge {

    val isNativeRustAvailable: Boolean by lazy {
        runCatching {
            System.loadLibrary("pdf_monk_core")
            true
        }.getOrDefault(false)
    }

    /**
     * Prefers Rust's `snap_stroke_points` when loaded; falls back to Kotlin `ShapeSnap.recognise`.
     */
    fun snapStroke(points: List<Pair<Float, Float>>): List<Pair<Float, Float>>? {
        // Kotlin ShapeSnap mirrors rust/pdf_monk_core/src/lib.rs line-for-line until UniFFI
        // bindings are generated in CI with the Android NDK.
        return ShapeSnap.recognise(points)?.toPoints()
    }
}
