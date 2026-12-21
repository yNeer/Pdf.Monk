package com.example.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.local.MonkDatabase
import com.example.data.repository.PdfVaultRepository
import com.example.pdf.PdfMonkEngine
import java.io.File

class PdfBatchWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_FOLDER = "folder"
        const val KEY_ACTION = "action"
        const val KEY_QUALITY = "quality"
        const val KEY_WATERMARK = "watermark"
        const val KEY_PASSWORD = "password"
        const val KEY_PROCESSED = "processed_count"
    }

    override suspend fun doWork(): Result {
        val folderName = inputData.getString(KEY_FOLDER) ?: return Result.failure()
        val action = inputData.getString(KEY_ACTION) ?: return Result.failure()
        val quality = inputData.getInt(KEY_QUALITY, 72)
        val watermarkText = inputData.getString(KEY_WATERMARK) ?: "CONFIDENTIAL"
        val password = inputData.getString(KEY_PASSWORD) ?: ""

        val db = MonkDatabase.getInstance(applicationContext)
        val engine = PdfMonkEngine(applicationContext)
        val repo = PdfVaultRepository(applicationContext, db.vaultDao(), engine, db.vaultFtsDao())

        val allDocs = repo.getAllDocuments()
        val targets = allDocs.filter { doc ->
            val inFolder = if (folderName.equals("Quick Access", ignoreCase = true)) {
                doc.isFavorite || doc.folderName.equals("Quick Access", ignoreCase = true)
            } else {
                doc.folderName.equals(folderName, ignoreCase = true)
            }
            inFolder && !doc.isEncrypted
        }
        if (targets.isEmpty()) {
            return Result.success(workDataOf(KEY_PROCESSED to 0))
        }

        var succeeded = 0
        for ((idx, doc) in targets.withIndex()) {
            setProgress(workDataOf("current" to idx + 1, "total" to targets.size, "file" to doc.fileName))
            val src = File(doc.filePath)
            if (!src.exists()) continue
            val base = doc.fileName.substringBeforeLast('.')
            runCatching {
                when (action) {
                    "COMPRESS" -> {
                        val tmp = repo.createVaultFile("${base}_cmp_tmp", "pdf", doc.folderName)
                        engine.compressPdf(src, tmp, quality, 1150)
                        val finalOut = repo.createVaultFile("${base}_cmp", "pdf", doc.folderName)
                        tmp.renameTo(finalOut)
                        repo.registerOutputPdf(finalOut, "Compressed", folderName = doc.folderName)
                    }
                    "WATERMARK" -> {
                        val tmp = repo.createVaultFile("${base}_wm_tmp", "pdf", doc.folderName)
                        engine.stampWatermark(src, tmp, watermarkText, 0.28f, 38f, 44f)
                        val finalOut = repo.createVaultFile("${base}_wm", "pdf", doc.folderName)
                        tmp.renameTo(finalOut)
                        repo.registerOutputPdf(finalOut, "Watermarked", folderName = doc.folderName)
                    }
                    "ENCRYPT" -> {
                        if (password.length >= 2) {
                            val tmp = repo.createVaultFile("${base}_lock_tmp", "pdf", doc.folderName)
                            engine.encryptPdf(src, tmp, password, password, true, true, false)
                            val finalOut = repo.createVaultFile("${base}_lock", "pdf", doc.folderName)
                            tmp.renameTo(finalOut)
                            repo.registerOutputPdf(finalOut, "Protected", isEncrypted = true, folderName = doc.folderName)
                        }
                    }
                }
                succeeded++
            }
        }
        return Result.success(workDataOf(KEY_PROCESSED to succeeded))
    }
}
