package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.R
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary
import java.io.File

/**
 * Adds (or removes) a subtle extra footer strip below the last page of exported PDFs:
 *   [PDF Monk Logo]  PDF MONK · Free & Open Source        [Google Play]  [GitHub]
 *
 * The strip extends the last page's MediaBox downward so zero original content is ever covered.
 * Both "Google Play" and "GitHub" are real clickable PDF link annotations (PDAnnotationLink).
 */
object PdfMonkBrandFooter {

    const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=it.applabs.pdf.monk"
    const val GITHUB_URL = "https://github.com/yNeer/Pdf.Monk"
    private const val STRIP_HEIGHT_PT = 34f
    private const val MARKER_PREFIX = "pdf_monk_footer_"

    fun appendLastPageStrip(context: Context, pdfFile: File): Boolean {
        if (!pdfFile.exists() || pdfFile.length() == 0L) return false
        val tmpFile = File(pdfFile.parentFile, "${pdfFile.name}.pmfooter.tmp")
        return runCatching {
            PDDocument.load(pdfFile).use { doc ->
                if (doc.isEncrypted || doc.numberOfPages <= 0) return false
                val lastPage = doc.getPage(doc.numberOfPages - 1)

                // Avoid double-stamping if our footer links already exist on the last page
                val alreadyStamped = lastPage.annotations.any { ann ->
                    ann.annotationName?.startsWith(MARKER_PREFIX) == true ||
                        (ann is PDAnnotationLink && (ann.action as? PDActionURI)?.uri == PLAY_STORE_URL)
                }
                if (alreadyStamped) return false

                val origMedia = lastPage.mediaBox ?: PDRectangle.A4
                val origCrop = lastPage.cropBox
                val x0 = origMedia.lowerLeftX
                val width = origMedia.width
                val stripTopY = origMedia.lowerLeftY
                val stripBottomY = stripTopY - STRIP_HEIGHT_PT

                // Extend MediaBox (and CropBox if present) downward for the extra strip
                lastPage.mediaBox = PDRectangle(x0, stripBottomY, width, origMedia.height + STRIP_HEIGHT_PT)
                if (origCrop != null) {
                    lastPage.cropBox = PDRectangle(
                        origCrop.lowerLeftX,
                        origCrop.lowerLeftY - STRIP_HEIGHT_PT,
                        origCrop.width,
                        origCrop.height + STRIP_HEIGHT_PT
                    )
                }

                val logoBmp = runCatching {
                    BitmapFactory.decodeResource(context.resources, R.drawable.img_monk_icon_fg)?.let { raw ->
                        Bitmap.createScaledBitmap(raw, 72, 72, true).also { scaled ->
                            if (scaled !== raw) raw.recycle()
                        }
                    }
                }.getOrNull()

                val playBtnW = 68f
                val ghBtnW = 48f
                val btnH = 16f
                val btnY = stripBottomY + (STRIP_HEIGHT_PT - btnH) / 2f
                val rightPad = 14f
                val ghX = x0 + width - rightPad - ghBtnW
                val playX = ghX - 8f - playBtnW

                PDPageContentStream(doc, lastPage, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    // Warm alabaster strip background (#FFF8F4)
                    cs.setNonStrokingColor(255, 248, 244)
                    cs.addRect(x0, stripBottomY, width, STRIP_HEIGHT_PT)
                    cs.fill()

                    // Soft saffron hairline divider at top of strip (#FF5E14)
                    cs.setStrokingColor(255, 94, 20)
                    cs.setLineWidth(0.75f)
                    cs.moveTo(x0, stripTopY)
                    cs.lineTo(x0 + width, stripTopY)
                    cs.stroke()

                    // Brand logo emblem
                    var cursorX = x0 + 14f
                    if (logoBmp != null) {
                        val pdImage = LosslessFactory.createFromImage(doc, logoBmp)
                        val iconSize = 18f
                        cs.drawImage(pdImage, cursorX, stripBottomY + (STRIP_HEIGHT_PT - iconSize) / 2f, iconSize, iconSize)
                        cursorX += iconSize + 6f
                        logoBmp.recycle()
                    }

                    // "PDF MONK" bold title
                    cs.beginText()
                    cs.setFont(PDType1Font.HELVETICA_BOLD, 8.5f)
                    cs.setNonStrokingColor(31, 22, 17)
                    cs.newLineAtOffset(cursorX, stripBottomY + 13.5f)
                    cs.showText("PDF MONK")
                    cs.endText()
                    cursorX += 51f

                    // "· Free & Open Source" calm subtitle
                    if (width > 300f) {
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA, 7.5f)
                        cs.setNonStrokingColor(107, 85, 72)
                        cs.newLineAtOffset(cursorX, stripBottomY + 13.5f)
                        cs.showText("·  Free & Open Source")
                        cs.endText()
                    }

                    // Right-side clickable pill buttons
                    if (playX > cursorX + 12f) {
                        // Google Play pill
                        cs.setNonStrokingColor(255, 94, 20)
                        cs.addRect(playX, btnY, playBtnW, btnH)
                        cs.fill()
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA_BOLD, 7.2f)
                        cs.setNonStrokingColor(255, 255, 255)
                        cs.newLineAtOffset(playX + 11f, btnY + 5.2f)
                        cs.showText("Google Play")
                        cs.endText()

                        // GitHub pill
                        cs.setNonStrokingColor(38, 27, 21)
                        cs.addRect(ghX, btnY, ghBtnW, btnH)
                        cs.fill()
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA_BOLD, 7.2f)
                        cs.setNonStrokingColor(255, 251, 248)
                        cs.newLineAtOffset(ghX + 11.5f, btnY + 5.2f)
                        cs.showText("GitHub")
                        cs.endText()
                    }
                }

                // Add clickable PDF hyperlink annotations
                val noBorder = PDBorderStyleDictionary().apply { setWidth(0f) }
                if (playX > x0 + 110f) {
                    val playLink = PDAnnotationLink().apply {
                        annotationName = "${MARKER_PREFIX}play"
                        rectangle = PDRectangle(playX, btnY, playBtnW, btnH)
                        borderStyle = noBorder
                        action = PDActionURI().apply { uri = PLAY_STORE_URL }
                    }
                    val ghLink = PDAnnotationLink().apply {
                        annotationName = "${MARKER_PREFIX}github"
                        rectangle = PDRectangle(ghX, btnY, ghBtnW, btnH)
                        borderStyle = noBorder
                        action = PDActionURI().apply { uri = GITHUB_URL }
                    }
                    lastPage.annotations.add(playLink)
                    lastPage.annotations.add(ghLink)
                }

                // Make the brand text area also open Play Store when tapped
                val brandLink = PDAnnotationLink().apply {
                    annotationName = "${MARKER_PREFIX}brand"
                    rectangle = PDRectangle(x0 + 10f, stripBottomY + 4f, (playX - x0 - 16f).coerceAtLeast(110f), STRIP_HEIGHT_PT - 8f)
                    borderStyle = noBorder
                    action = PDActionURI().apply { uri = PLAY_STORE_URL }
                }
                lastPage.annotations.add(brandLink)

                doc.save(tmpFile)
            }
            if (tmpFile.exists() && tmpFile.length() > 0L) {
                tmpFile.copyTo(pdfFile, overwrite = true)
                tmpFile.delete()
                true
            } else {
                tmpFile.delete()
                false
            }
        }.getOrElse {
            tmpFile.delete()
            false
        }
    }

    /** Removes a previously appended PDF Monk footer strip and restores original page bounds. */
    fun removeLastPageStrip(pdfFile: File): Boolean {
        if (!pdfFile.exists() || pdfFile.length() == 0L) return false
        val tmpFile = File(pdfFile.parentFile, "${pdfFile.name}.pmunfooter.tmp")
        return runCatching {
            var removed = false
            PDDocument.load(pdfFile).use { doc ->
                if (doc.isEncrypted || doc.numberOfPages <= 0) return false
                val lastPage = doc.getPage(doc.numberOfPages - 1)
                val anns = lastPage.annotations
                val toRemove = anns.filter { it.annotationName?.startsWith(MARKER_PREFIX) == true }
                if (toRemove.isEmpty()) return false
                anns.removeAll(toRemove)
                val m = lastPage.mediaBox
                if (m != null && m.height > STRIP_HEIGHT_PT + 50f) {
                    lastPage.mediaBox = PDRectangle(m.lowerLeftX, m.lowerLeftY + STRIP_HEIGHT_PT, m.width, m.height - STRIP_HEIGHT_PT)
                }
                val c = lastPage.cropBox
                if (c != null && c.height > STRIP_HEIGHT_PT + 50f) {
                    lastPage.cropBox = PDRectangle(c.lowerLeftX, c.lowerLeftY + STRIP_HEIGHT_PT, c.width, c.height - STRIP_HEIGHT_PT)
                }
                removed = true
                doc.save(tmpFile)
            }
            if (removed && tmpFile.exists() && tmpFile.length() > 0L) {
                tmpFile.copyTo(pdfFile, overwrite = true)
                tmpFile.delete()
                true
            } else {
                tmpFile.delete()
                false
            }
        }.getOrElse {
            tmpFile.delete()
            false
        }
    }
}
