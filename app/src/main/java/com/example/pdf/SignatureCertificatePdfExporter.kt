package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a crisp, printable A4 Digital Signature Verification Certificate PDF
 * matching the exact calm UI hierarchy shown in PDF Monk's verifier sheet.
 */
object SignatureCertificatePdfExporter {

    private const val PAGE_W = 595 // A4 pt @ 72dpi
    private const val PAGE_H = 842
    private const val MARGIN = 36f

    suspend fun exportAndShare(
        context: Context,
        report: PdfSignatureReport
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val outDir = File(context.cacheDir, "certificates").apply { mkdirs() }
            val safeBase = report.fileName
                .substringBeforeLast('.')
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .ifBlank { "Document" }
            val outFile = File(outDir, "${safeBase}_Verification_Certificate.pdf")

            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
            val page = doc.startPage(pageInfo)
            drawCertificatePage(page.canvas, report)
            doc.finishPage(page)

            FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Verification Certificate — ${report.fileName}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Save or Share Verification Certificate").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            outFile
        }
    }

    private fun drawCertificatePage(canvas: Canvas, report: PdfSignatureReport) {
        val accent = when (report.overallStatus) {
            SignatureStatus.VALID -> Color.rgb(28, 154, 96)
            SignatureStatus.WARNING -> Color.rgb(224, 134, 0)
            SignatureStatus.INVALID -> Color.rgb(214, 54, 40)
        }
        val bgPaint = Paint().apply { color = Color.rgb(252, 250, 248) }
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), PAGE_H.toFloat(), bgPaint)

        // Outer hairline frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(231, 220, 210)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(
            RectF(MARGIN - 12f, MARGIN - 12f, PAGE_W - MARGIN + 12f, PAGE_H - MARGIN + 12f),
            16f, 16f, framePaint
        )

        var y = MARGIN + 14f

        // Header brand line
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 94, 20)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("PDF MONK  ·  OFFLINE VERIFICATION CERTIFICATE", MARGIN, y, brandPaint)
        y += 22f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 18, 14)
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(107, 88, 76)
            textSize = 10.5f
            typeface = Typeface.SANS_SERIF
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 18, 14)
            textSize = 10.5f
            typeface = Typeface.SANS_SERIF
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 18, 14)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(42, 34, 28)
            textSize = 8.6f
            typeface = Typeface.MONOSPACE
        }

        canvas.drawText(report.fileName.take(44), MARGIN, y, titlePaint)
        y += 16f
        val nowStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        canvas.drawText("Pages: ${report.pageCount}  ·  Signatures: ${report.signatures.size}  ·  Verified: $nowStr", MARGIN, y, subPaint)
        y += 22f

        // Status verdict banner
        val bannerRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + 66f)
        val bannerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(26, Color.red(accent), Color.green(accent), Color.blue(accent))
        }
        val bannerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, Color.red(accent), Color.green(accent), Color.blue(accent))
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(bannerRect, 12f, 12f, bannerFill)
        canvas.drawRoundRect(bannerRect, 12f, 12f, bannerStroke)

        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawCircle(MARGIN + 30f, y + 33f, 14f, circlePaint)
        val symbolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val symbol = when (report.overallStatus) {
            SignatureStatus.VALID -> "✓"
            SignatureStatus.WARNING -> "!"
            SignatureStatus.INVALID -> "✕"
        }
        canvas.drawText(symbol, MARGIN + 30f, y + 39f, symbolPaint)

        val headline = when (report.overallStatus) {
            SignatureStatus.VALID -> if (report.signatures.size > 1) "${report.signatures.size} Signatures Valid" else "Signature Valid"
            SignatureStatus.WARNING -> "Needs Review"
            SignatureStatus.INVALID -> "Invalid Signature"
        }
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(headline, MARGIN + 56f, y + 29f, headPaint)
        val summaryLine = report.signatures.firstOrNull()?.statusSummary.orEmpty().take(78)
        canvas.drawText(summaryLine, MARGIN + 56f, y + 48f, subPaint)
        y += 86f

        val sig = report.signatures.firstOrNull()
        if (sig != null) {
            // 4-point checklist card
            val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(235, 227, 219)
                strokeWidth = 0.7f
            }

            val checks = listOf(
                Triple("Document Integrity", if (sig.cryptoIntegrityOk) "CMS / PKCS#7 signature matches covered bytes" else "Cryptographic check failed", sig.cryptoIntegrityOk),
                Triple("File Coverage", if (sig.coversWholeFile) "Full document · 0 bytes added" else "${sig.appendedBytesAfterSign} bytes appended after signing", sig.coversWholeFile),
                Triple(
                    "Certificate Validity",
                    when {
                        sig.isCertExpired && sig.wasValidAtSigningTime == true -> "Valid when signed · Expired on ${sig.validUntilLabel}"
                        sig.isCertExpired -> "Expired on ${sig.validUntilLabel}"
                        sig.isCertNotYetValid -> "Not valid until ${sig.validFromLabel}"
                        sig.validUntilLabel.isNotBlank() -> "Valid until ${sig.validUntilLabel}"
                        else -> "Validity dates unavailable"
                    },
                    !sig.isCertExpired && !sig.isCertNotYetValid
                ),
                Triple(
                    "Issuing Authority",
                    if (sig.isSelfSigned) "Self-signed certificate" else sig.detectedAuthority.ifBlank { sig.issuerCommonName },
                    !sig.isSelfSigned
                )
            )

            val checkTop = y
            val checkHeight = checks.size * 38f + 16f
            canvas.drawRoundRect(RectF(MARGIN, checkTop, PAGE_W - MARGIN, checkTop + checkHeight), 12f, 12f, cardFill)
            canvas.drawRoundRect(RectF(MARGIN, checkTop, PAGE_W - MARGIN, checkTop + checkHeight), 12f, 12f, framePaint)

            checks.forEachIndexed { idx, (label, detail, ok) ->
                val ry = checkTop + 24f + idx * 38f
                val dotColor = if (ok) Color.rgb(28, 154, 96) else if (label == "Document Integrity" && !sig.cryptoIntegrityOk) Color.rgb(214, 54, 40) else Color.rgb(224, 134, 0)
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dotColor }
                canvas.drawCircle(MARGIN + 18f, ry + 3f, 7f, dotPaint)
                val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 9.5f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                canvas.drawText(if (ok) "✓" else "!", MARGIN + 18f, ry + 6.5f, tickPaint)
                canvas.drawText(label, MARGIN + 34f, ry, boldBodyPaint)
                canvas.drawText(detail.take(72), MARGIN + 34f, ry + 13f, subPaint)
                if (idx < checks.lastIndex) {
                    canvas.drawLine(MARGIN + 14f, ry + 22f, PAGE_W - MARGIN - 14f, ry + 22f, dividerPaint)
                }
            }
            y += checkHeight + 18f

            // Signer & Technical Details card
            val rows = buildList {
                add("Signer" to sig.signerName)
                if (sig.organization.isNotBlank()) add("Organization" to sig.organization)
                add("Issued By" to sig.issuerCommonName)
                add("Signed On" to sig.signingDateLabel)
                if (sig.validFromLabel.isNotBlank() && sig.validUntilLabel.isNotBlank()) {
                    add("Validity" to "${sig.validFromLabel} → ${sig.validUntilLabel}${if (sig.isCertExpired) " · Expired" else ""}")
                }
                if (sig.reason.isNotBlank()) add("Reason" to sig.reason)
                if (sig.location.isNotBlank()) add("Location" to sig.location)
                add("Field" to sig.fieldName)
                add("Standard" to sig.subFilter)
                if (sig.signatureAlgorithm.isNotBlank()) add("Algorithm" to "${sig.signatureAlgorithm} · ${sig.keySpec}")
                if (sig.serialHex.isNotBlank()) add("Serial" to sig.serialHex)
            }

            val detTop = y
            val detHeight = 26f + rows.size * 22f + 44f
            canvas.drawRoundRect(RectF(MARGIN, detTop, PAGE_W - MARGIN, detTop + detHeight), 12f, 12f, cardFill)
            canvas.drawRoundRect(RectF(MARGIN, detTop, PAGE_W - MARGIN, detTop + detHeight), 12f, 12f, framePaint)

            val secTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(255, 94, 20)
                textSize = 10f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("CERTIFICATE & TECHNICAL DETAILS", MARGIN + 16f, detTop + 20f, secTitlePaint)

            var ry = detTop + 40f
            rows.forEach { (k, v) ->
                canvas.drawText(k, MARGIN + 16f, ry, subPaint)
                val valAlign = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
                canvas.drawText(v.take(52), PAGE_W - MARGIN - 16f, ry, valAlign)
                ry += 22f
            }

            canvas.drawLine(MARGIN + 16f, ry - 8f, PAGE_W - MARGIN - 16f, ry - 8f, dividerPaint)
            canvas.drawText("SHA-256 Fingerprint:", MARGIN + 16f, ry + 7f, subPaint)
            val fp = sig.sha256Fingerprint
            if (fp.length > 48) {
                canvas.drawText(fp.take(48), MARGIN + 16f, ry + 21f, monoPaint)
                canvas.drawText(fp.drop(48), MARGIN + 16f, ry + 33f, monoPaint)
            } else {
                canvas.drawText(fp, MARGIN + 16f, ry + 21f, monoPaint)
            }
            y += detHeight + 18f

            // Certificate Chain summary (if space)
            if (sig.chain.isNotEmpty() && y + 70f < PAGE_H - MARGIN - 36f) {
                canvas.drawText("CERTIFICATE CHAIN (${sig.chain.size})", MARGIN + 4f, y, secTitlePaint)
                y += 14f
                sig.chain.take(3).forEachIndexed { idx, entry ->
                    if (y + 30f < PAGE_H - MARGIN - 36f) {
                        canvas.drawText("${idx + 1}. ${entry.role}: ${entry.commonName.take(48)}", MARGIN + 8f, y, boldBodyPaint)
                        y += 13f
                        canvas.drawText("Issuer: ${entry.issuerCommonName.take(42)}  ·  ${entry.validFromLabel} → ${entry.validUntilLabel}", MARGIN + 18f, y, subPaint)
                        y += 18f
                    }
                }
            }
        }

        // Footer disclaimer
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(120, 102, 90)
            textSize = 8.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Generated 100% offline by PDF Monk · PKCS#7 / CMS integrity verified on-device (no online CRL/OCSP query).",
            PAGE_W / 2f,
            PAGE_H - MARGIN,
            footPaint
        )
    }
}
