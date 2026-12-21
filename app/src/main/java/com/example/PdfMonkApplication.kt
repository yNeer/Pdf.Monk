package com.example

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import java.io.File

class PdfMonkApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize PdfBox-Android resource loader for offline PDF processing
        PDFBoxResourceLoader.init(applicationContext)

        // Ensure local offline directories exist
        File(filesDir, "vault").mkdirs()
        File(filesDir, "support_packs").mkdirs()
        File(cacheDir, "exports").mkdirs()
    }
}
