package com.example.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class StudioPageSize(val label: String, val widthPt: Float, val heightPt: Float) {
    A4("A4", PDRectangle.A4.width, PDRectangle.A4.height),
    LETTER("US Letter", PDRectangle.LETTER.width, PDRectangle.LETTER.height)
}

enum class StudioPaperStyle(
    val label: String,
    val bgArgb: Int,
    val accentArgb: Int,
    val hasLetterheadFrame: Boolean
) {
    CLASSIC_WHITE("Clean White", 0xFFFFFFFF.toInt(), 0xFFFF6A1A.toInt(), false),
    SAFFRON_HEADER("Saffron Header", 0xFFFFFFFF.toInt(), 0xFFE65100.toInt(), true),
    WARM_IVORY("Warm Ivory", 0xFFFFFAF2.toInt(), 0xFFB8541A.toInt(), true),
    NAVY_FORMAL("Formal Navy", 0xFFFBFCFE.toInt(), 0xFF1D4E89.toInt(), true)
}

enum class StudioFontFamily(val label: String) {
    SANS("Sans"),
    SERIF("Serif"),
    MONO("Mono")
}

enum class StudioTextAlign(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

sealed interface StudioElement {
    val id: Long
    val xFraction: Float
    val yFraction: Float
    val widthFraction: Float

    data class TextElement(
        override val id: Long,
        override val xFraction: Float,
        override val yFraction: Float,
        override val widthFraction: Float,
        val text: String,
        val fontFamily: StudioFontFamily = StudioFontFamily.SANS,
        val fontSizePt: Float = 12f,
        val bold: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val align: StudioTextAlign = StudioTextAlign.LEFT,
        val textColorArgb: Int = 0xFF1F1611.toInt(),
        val fillColorArgb: Int? = null,
        val borderColorArgb: Int? = null
    ) : StudioElement

    data class ImageElement(
        override val id: Long,
        override val xFraction: Float,
        override val yFraction: Float,
        override val widthFraction: Float,
        val bitmap: Bitmap,
        val label: String = "Image",
        val opacity: Float = 1f,
        val roundedCorners: Boolean = false,
        val framedBorder: Boolean = false,
        val isSignature: Boolean = false
    ) : StudioElement

    data class DividerElement(
        override val id: Long,
        override val xFraction: Float,
        override val yFraction: Float,
        override val widthFraction: Float,
        val colorArgb: Int = 0xFFD9C5B8.toInt(),
        val thicknessPt: Float = 1.4f
    ) : StudioElement

    data class TableElement(
        override val id: Long,
        override val xFraction: Float,
        override val yFraction: Float,
        override val widthFraction: Float,
        val rows: List<List<String>>,
        val headerRow: Boolean = true,
        val headerBgArgb: Int = 0xFFFFF1E8.toInt(),
        val borderColorArgb: Int = 0xFFD9C5B8.toInt(),
        val textColorArgb: Int = 0xFF1F1611.toInt(),
        val fontSizePt: Float = 9.5f,
        val rowHeightPt: Float = 22f
    ) : StudioElement
}

enum class StudioTemplateKind(val label: String, val defaultFileName: String) {
    LEAVE_APPLICATION("Leave Application", "Leave_Application_Letter"),
    FORMAL_LETTER("Formal Letter", "Formal_Request_Letter"),
    INVOICE("Invoice / Quote", "Invoice_Sheet"),
    NOTICE_FLYER("Notice / Flyer", "Official_Notice_Flyer"),
    RESUME_CARD("Bio / Profile", "Profile_Summary_Sheet"),
    BLANK("Blank Starter", "New_Monk_Document"),
    PURE_BLANK("Pure White Page", "Blank_White_Page")
}

object DocumentStudioTemplates {

    fun buildTemplate(kind: StudioTemplateKind, startId: Long = 100L): List<StudioElement> {
        var nextId = startId
        fun id() = nextId++

        return when (kind) {
            StudioTemplateKind.LEAVE_APPLICATION -> listOf(
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.06f,
                    widthFraction = 0.84f,
                    text = "LEAVE APPLICATION",
                    fontFamily = StudioFontFamily.SERIF,
                    fontSizePt = 19f,
                    bold = true,
                    align = StudioTextAlign.CENTER,
                    textColorArgb = 0xFFE65100.toInt()
                ),
                StudioElement.DividerElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.115f,
                    widthFraction = 0.84f,
                    colorArgb = 0xFFFFB284.toInt(),
                    thicknessPt = 1.6f
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.62f,
                    yFraction = 0.14f,
                    widthFraction = 0.30f,
                    text = "Date: Dec 21, 2026",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 11f,
                    align = StudioTextAlign.RIGHT,
                    textColorArgb = 0xFF5A4336.toInt()
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.16f,
                    widthFraction = 0.52f,
                    text = "To,\nThe Manager / Principal,\n[Organization or School Name],\n[City, State]",
                    fontFamily = StudioFontFamily.SERIF,
                    fontSizePt = 12f
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.28f,
                    widthFraction = 0.84f,
                    text = "Subject: Request for Leave from [Start Date] to [End Date]",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 12f,
                    bold = true,
                    textColorArgb = 0xFF1F1611.toInt(),
                    fillColorArgb = 0xFFFFF1E6.toInt(),
                    borderColorArgb = 0xFFFFCBA8.toInt()
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.36f,
                    widthFraction = 0.84f,
                    text = "Respected Sir / Madam,\n\nI am writing to respectfully request leave for [Number] day(s), from [Start Date] to [End Date], due to [personal / medical / family] reasons.\n\nI have coordinated my active tasks so workflow remains uninterrupted during my absence, and I will resume duties on [Return Date].\n\nThank you kindly for considering my request.",
                    fontFamily = StudioFontFamily.SERIF,
                    fontSizePt = 12f
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.72f,
                    widthFraction = 0.55f,
                    text = "Yours sincerely,\n\n[Your Full Name]\n[Department / ID / Phone]",
                    fontFamily = StudioFontFamily.SERIF,
                    fontSizePt = 12f,
                    bold = true
                )
            )

            StudioTemplateKind.FORMAL_LETTER -> listOf(
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.06f,
                    widthFraction = 0.84f,
                    text = "[YOUR FULL NAME]\n[Street Address, City]  |  [Phone]  |  [Email]",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 12f,
                    bold = true,
                    textColorArgb = 0xFF1D4E89.toInt()
                ),
                StudioElement.DividerElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.13f,
                    widthFraction = 0.84f,
                    colorArgb = 0xFF1D4E89.toInt(),
                    thicknessPt = 2.0f
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.16f,
                    widthFraction = 0.65f,
                    text = "December 21, 2026\n\nTo,\n[Recipient Name & Title]\n[Company / Authority Name]",
                    fontFamily = StudioFontFamily.SERIF,
                    fontSizePt = 11.5f
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.30f,
                    widthFraction = 0.84f,
                    text = "Subject: Formal Application / Proposal Regarding [Topic]",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 12.5f,
                    bold = true
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.36f,
                    widthFraction = 0.84f,
                    text = "Dear [Recipient Name],\n\nPlease accept this letter regarding [purpose of application or request]. Below is a clear summary of my qualifications and key details for your review:\n\n* Key Highlight 1: [Detail or achievement]\n* Key Highlight 2: [Supporting context]\n\nI welcome the opportunity to discuss this further at your convenience. Thank you for your time and consideration.",
                    fontFamily = StudioFontFamily.SERIF,
                    fontSizePt = 11.5f
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.72f,
                    widthFraction = 0.50f,
                    text = "Warm regards,\n\n[Your Signature Below]\n[Your Full Name]",
                    fontFamily = StudioFontFamily.SERIF,
                    fontSizePt = 12f
                )
            )

            StudioTemplateKind.NOTICE_FLYER -> listOf(
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.07f,
                    widthFraction = 0.84f,
                    text = "OFFICIAL NOTICE & ANNOUNCEMENT",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 20f,
                    bold = true,
                    align = StudioTextAlign.CENTER,
                    textColorArgb = 0xFFFFFFFF.toInt(),
                    fillColorArgb = 0xFFE65100.toInt()
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.17f,
                    widthFraction = 0.84f,
                    text = "[Event / Schedule / Community Title]",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 15f,
                    bold = true,
                    align = StudioTextAlign.CENTER,
                    textColorArgb = 0xFF1F1611.toInt()
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.24f,
                    widthFraction = 0.84f,
                    text = "Tap '+ Photo' below to insert a poster banner, logo, or picture anywhere on this page and drag it into place.",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 11.5f,
                    align = StudioTextAlign.CENTER,
                    textColorArgb = 0xFF4A372D.toInt(),
                    fillColorArgb = 0xFFFFF5EE.toInt(),
                    borderColorArgb = 0xFFFFCBA8.toInt()
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.62f,
                    widthFraction = 0.84f,
                    text = "Date & Time: [Saturday, 10:00 AM]\nVenue: [Main Hall / Address]\nContact: [Organizer Name & Phone]",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 12f,
                    bold = true,
                    fillColorArgb = 0xFFF4F7FA.toInt(),
                    borderColorArgb = 0xFFD0DCE8.toInt()
                )
            )

            StudioTemplateKind.RESUME_CARD -> listOf(
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.06f,
                    widthFraction = 0.62f,
                    text = "[YOUR FULL NAME]\n[Role / Profession]\n[City]  |  [Phone]  |  [Email]",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 14f,
                    bold = true,
                    textColorArgb = 0xFF1F1611.toInt()
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.72f,
                    yFraction = 0.06f,
                    widthFraction = 0.20f,
                    text = "Add Photo\nvia '+ Photo'",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 9.5f,
                    align = StudioTextAlign.CENTER,
                    textColorArgb = 0xFF7B6153.toInt(),
                    fillColorArgb = 0xFFFFF3EB.toInt(),
                    borderColorArgb = 0xFFFFB284.toInt()
                ),
                StudioElement.DividerElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.17f,
                    widthFraction = 0.84f,
                    colorArgb = 0xFFE65100.toInt(),
                    thicknessPt = 1.8f
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.20f,
                    widthFraction = 0.84f,
                    text = "PROFILE SUMMARY\nDedicated specialist with hands-on experience delivering clear results, collaborative teamwork, and dependable documentation.",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 11.5f
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.34f,
                    widthFraction = 0.84f,
                    text = "EXPERIENCE & EDUCATION\n* [Role / Degree] - [Organization] ([Years])\n* [Key Accomplishment or Certification]",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 11.5f
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.52f,
                    widthFraction = 0.84f,
                    text = "CORE SKILLS\nCommunication  |  Project Planning  |  Technical Writing  |  Design",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 11f,
                    fillColorArgb = 0xFFFFF8F3.toInt(),
                    borderColorArgb = 0xFFEAD4C6.toInt()
                )
            )

            StudioTemplateKind.INVOICE -> listOf(
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.06f,
                    widthFraction = 0.56f,
                    text = "INVOICE / QUOTATION",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 20f,
                    bold = true,
                    textColorArgb = 0xFFFF5E14.toInt()
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.64f,
                    yFraction = 0.065f,
                    widthFraction = 0.28f,
                    text = "Invoice #INV-101\nDate: 26 Dec 2026",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 10f,
                    align = StudioTextAlign.RIGHT,
                    textColorArgb = 0xFF6B5548.toInt()
                ),
                StudioElement.DividerElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.13f,
                    widthFraction = 0.84f,
                    colorArgb = 0xFFFFD8C4.toInt(),
                    thicknessPt = 1.6f
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.16f,
                    widthFraction = 0.42f,
                    text = "Bill To:\n[Client / Company Name]\n[Address, City]",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 10.5f
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.52f,
                    yFraction = 0.16f,
                    widthFraction = 0.40f,
                    text = "From:\n[Your Business Name]\n[Phone / Email]",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 10.5f,
                    align = StudioTextAlign.RIGHT
                ),
                StudioElement.TableElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.29f,
                    widthFraction = 0.84f,
                    rows = listOf(
                        listOf("Item Description", "Qty", "Rate", "Amount"),
                        listOf("Design / Service A", "1", "Rs. 2,500", "Rs. 2,500"),
                        listOf("Consultation / Support", "2", "Rs. 750", "Rs. 1,500"),
                        listOf("Total", "", "", "Rs. 4,000")
                    ),
                    headerRow = true,
                    headerBgArgb = 0xFFFFF1E8.toInt(),
                    borderColorArgb = 0xFFE7CFC0.toInt(),
                    textColorArgb = 0xFF1F1611.toInt(),
                    fontSizePt = 9.5f,
                    rowHeightPt = 24f
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.52f,
                    widthFraction = 0.84f,
                    text = "Payment Terms: Due within 15 days. Thank you for your business!",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 9.5f,
                    italic = true,
                    textColorArgb = 0xFF6B5548.toInt()
                )
            )

            StudioTemplateKind.BLANK -> listOf(
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.08f,
                    widthFraction = 0.84f,
                    text = "Document Title",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 20f,
                    bold = true,
                    textColorArgb = 0xFF1F1611.toInt()
                ),
                StudioElement.TextElement(
                    id = id(),
                    xFraction = 0.08f,
                    yFraction = 0.16f,
                    widthFraction = 0.84f,
                    text = "Tap to edit text, drag elements anywhere on the page, or add photos and signatures below.",
                    fontFamily = StudioFontFamily.SANS,
                    fontSizePt = 12f
                )
            )

            StudioTemplateKind.PURE_BLANK -> emptyList()
        }
    }
}

object DocumentStudioEngine {

    suspend fun renderStudioToPdf(
        elements: List<StudioElement>,
        outputPdf: File,
        title: String,
        pageSize: StudioPageSize,
        paperStyle: StudioPaperStyle
    ): Int = withContext(Dispatchers.IO) {
        val doc = PDDocument()
        doc.documentInformation.title = title
        doc.documentInformation.creator = "PDF Monk Word & Canvas Studio"

        val rect = PDRectangle(pageSize.widthPt, pageSize.heightPt)
        val page = PDPage(rect)
        doc.addPage(page)

        val pageW = rect.width
        val pageH = rect.height

        PDPageContentStream(doc, page).use { cs ->
            // 1. Paper Background
            setNonStrokingColorArgb(cs, paperStyle.bgArgb)
            cs.addRect(0f, 0f, pageW, pageH)
            cs.fill()

            // 2. Optional Letterhead Top Bar + Crisp Frame
            if (paperStyle.hasLetterheadFrame) {
                setNonStrokingColorArgb(cs, paperStyle.accentArgb)
                cs.addRect(0f, pageH - 10f, pageW, 10f)
                cs.fill()

                setStrokingColorArgb(cs, paperStyle.accentArgb)
                cs.setLineWidth(0.6f)
                val frameAlpha = PDExtendedGraphicsState().apply { strokingAlphaConstant = 0.28f }
                cs.setGraphicsStateParameters(frameAlpha)
                cs.addRect(22f, 22f, pageW - 44f, pageH - 44f)
                cs.stroke()
                val fullAlpha = PDExtendedGraphicsState().apply { strokingAlphaConstant = 1.0f }
                cs.setGraphicsStateParameters(fullAlpha)
            }

            val opaqueGs = PDExtendedGraphicsState().apply {
                nonStrokingAlphaConstant = 1f
                strokingAlphaConstant = 1f
            }

            for (el in elements) {
                when (el) {
                    is StudioElement.DividerElement -> {
                        cs.setGraphicsStateParameters(opaqueGs)
                        val x1 = (el.xFraction * pageW).coerceIn(12f, pageW - 24f)
                        val w = (el.widthFraction * pageW).coerceIn(24f, pageW - x1 - 12f)
                        val y = (pageH - el.yFraction * pageH).coerceIn(18f, pageH - 18f)
                        setStrokingColorArgb(cs, el.colorArgb)
                        cs.setLineWidth(el.thicknessPt.coerceIn(0.6f, 8f))
                        cs.moveTo(x1, y)
                        cs.lineTo(x1 + w, y)
                        cs.stroke()
                    }

                    is StudioElement.ImageElement -> {
                        val bmp = if (el.roundedCorners) createRoundedBitmap(el.bitmap) else el.bitmap
                        val pdImage = LosslessFactory.createFromImage(doc, bmp)
                        if (bmp !== el.bitmap) bmp.recycle()

                        val drawW = (el.widthFraction * pageW).coerceIn(24f, pageW - 24f)
                        val drawH = drawW * (el.bitmap.height.toFloat() / el.bitmap.width.coerceAtLeast(1))
                        val x = (el.xFraction * pageW).coerceIn(8f, (pageW - drawW - 8f).coerceAtLeast(8f))
                        val topY = pageH - el.yFraction * pageH
                        val y = (topY - drawH).coerceIn(8f, (pageH - drawH - 8f).coerceAtLeast(8f))

                        val gs = PDExtendedGraphicsState().apply {
                            nonStrokingAlphaConstant = el.opacity.coerceIn(0.15f, 1f)
                        }
                        cs.setGraphicsStateParameters(gs)
                        cs.drawImage(pdImage, x, y, drawW, drawH)

                        if (el.framedBorder) {
                            cs.setGraphicsStateParameters(opaqueGs)
                            setStrokingColorArgb(cs, paperStyle.accentArgb)
                            cs.setLineWidth(1.2f)
                            cs.addRect(x, y, drawW, drawH)
                            cs.stroke()
                        }
                        cs.setGraphicsStateParameters(opaqueGs)
                    }

                    is StudioElement.TableElement -> {
                        cs.setGraphicsStateParameters(opaqueGs)
                        val rows = el.rows
                        if (rows.isNotEmpty()) {
                            val colCount = rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
                            val tableW = (el.widthFraction * pageW).coerceIn(80f, pageW - 20f)
                            val colW = tableW / colCount.toFloat()
                            val rowH = el.rowHeightPt.coerceIn(16f, 48f)
                            val tableX = (el.xFraction * pageW).coerceIn(8f, (pageW - tableW - 8f).coerceAtLeast(8f))
                            var curTopY = (pageH - el.yFraction * pageH).coerceIn(28f, pageH - 12f)
                            val fontSize = el.fontSizePt.coerceIn(7f, 16f)
                            val regularFont = resolvePdfFont(StudioFontFamily.SANS, bold = false, italic = false)
                            val boldFont = resolvePdfFont(StudioFontFamily.SANS, bold = true, italic = false)

                            rows.forEachIndexed { rIdx, row ->
                                val bottomY = curTopY - rowH
                                if (bottomY < 10f) return@forEachIndexed
                                val isHeader = el.headerRow && rIdx == 0
                                if (isHeader) {
                                    setNonStrokingColorArgb(cs, el.headerBgArgb)
                                    cs.addRect(tableX, bottomY, tableW, rowH)
                                    cs.fill()
                                }
                                setStrokingColorArgb(cs, el.borderColorArgb)
                                cs.setLineWidth(0.7f)
                                for (cIdx in 0 until colCount) {
                                    val cellX = tableX + cIdx * colW
                                    cs.addRect(cellX, bottomY, colW, rowH)
                                    cs.stroke()
                                    val rawCell = row.getOrNull(cIdx).orEmpty()
                                    val clean = sanitizeType1(rawCell).take(42)
                                    if (clean.isNotEmpty()) {
                                        val font = if (isHeader) boldFont else regularFont
                                        var display = clean
                                        val maxTextW = (colW - 8f).coerceAtLeast(12f)
                                        while (display.length > 1) {
                                            val w = runCatching { font.getStringWidth(display) / 1000f * fontSize }
                                                .getOrDefault(display.length * fontSize * 0.5f)
                                            if (w <= maxTextW) break
                                            display = display.dropLast(1)
                                        }
                                        setNonStrokingColorArgb(cs, el.textColorArgb)
                                        val baselineY = bottomY + (rowH - fontSize) / 2f + fontSize * 0.18f
                                        cs.beginText()
                                        cs.setFont(font, fontSize)
                                        cs.newLineAtOffset(cellX + 4f, baselineY)
                                        cs.showText(display)
                                        cs.endText()
                                    }
                                }
                                curTopY = bottomY
                            }
                        }
                    }

                    is StudioElement.TextElement -> {
                        cs.setGraphicsStateParameters(opaqueGs)
                        val font = resolvePdfFont(el.fontFamily, el.bold, el.italic)
                        val fontSize = el.fontSizePt.coerceIn(8f, 44f)
                        val lineHeight = fontSize * 1.38f
                        val hasBox = el.fillColorArgb != null || el.borderColorArgb != null
                        val boxPadX = if (hasBox) 10f else 2f
                        val boxPadY = if (hasBox) 8f else 2f

                        val boxW = (el.widthFraction * pageW).coerceIn(60f, pageW - 20f)
                        val x = (el.xFraction * pageW).coerceIn(8f, (pageW - boxW - 8f).coerceAtLeast(8f))
                        val topY = (pageH - el.yFraction * pageH).coerceIn(28f, pageH - 12f)

                        val wrappedLines = wrapParagraphs(
                            text = el.text,
                            font = font,
                            fontSize = fontSize,
                            availableWidth = (boxW - boxPadX * 2f).coerceAtLeast(24f)
                        )
                        val contentH = (wrappedLines.size.coerceAtLeast(1) * lineHeight) + boxPadY * 2f
                        val boxBottomY = (topY - contentH).coerceAtLeast(10f)

                        el.fillColorArgb?.let { fillArgb ->
                            setNonStrokingColorArgb(cs, fillArgb)
                            cs.addRect(x, boxBottomY, boxW, contentH)
                            cs.fill()
                        }
                        el.borderColorArgb?.let { borderArgb ->
                            setStrokingColorArgb(cs, borderArgb)
                            cs.setLineWidth(0.9f)
                            cs.addRect(x, boxBottomY, boxW, contentH)
                            cs.stroke()
                        }

                        setNonStrokingColorArgb(cs, el.textColorArgb)
                        var baselineY = topY - boxPadY - fontSize * 0.88f
                        for (line in wrappedLines) {
                            if (baselineY < 10f) break
                            if (line.isNotEmpty()) {
                                val textWidth = runCatching { font.getStringWidth(line) / 1000f * fontSize }
                                    .getOrDefault(line.length * fontSize * 0.5f)
                                val lineX = when (el.align) {
                                    StudioTextAlign.LEFT -> x + boxPadX
                                    StudioTextAlign.CENTER -> x + ((boxW - textWidth) / 2f).coerceAtLeast(boxPadX)
                                    StudioTextAlign.RIGHT -> x + (boxW - boxPadX - textWidth).coerceAtLeast(boxPadX)
                                }
                                cs.beginText()
                                cs.setFont(font, fontSize)
                                cs.newLineAtOffset(lineX, baselineY)
                                cs.showText(line)
                                cs.endText()
                                if (el.underline) {
                                    setStrokingColorArgb(cs, el.textColorArgb)
                                    cs.setLineWidth((fontSize * 0.06f).coerceAtLeast(0.6f))
                                    cs.moveTo(lineX, baselineY - 1.5f)
                                    cs.lineTo(lineX + textWidth, baselineY - 1.5f)
                                    cs.stroke()
                                }
                            }
                            baselineY -= lineHeight
                        }
                    }
                }
            }
        }

        doc.save(outputPdf)
        val pages = doc.numberOfPages
        doc.close()
        pages
    }

    fun exportElementsToPlainText(elements: List<StudioElement>): String {
        return elements
            .sortedBy { it.yFraction }
            .mapNotNull { el ->
                when (el) {
                    is StudioElement.TextElement -> el.text.trim().takeIf { it.isNotEmpty() }
                    is StudioElement.TableElement -> el.rows.joinToString("\n") { row ->
                        row.joinToString(" | ") { it.trim() }
                    }.takeIf { it.isNotBlank() }
                    else -> null
                }
            }
            .joinToString("\n\n")
    }

    private fun resolvePdfFont(family: StudioFontFamily, bold: Boolean, italic: Boolean): PDFont {
        return when (family) {
            StudioFontFamily.SANS -> when {
                bold && italic -> PDType1Font.HELVETICA_BOLD_OBLIQUE
                bold -> PDType1Font.HELVETICA_BOLD
                italic -> PDType1Font.HELVETICA_OBLIQUE
                else -> PDType1Font.HELVETICA
            }
            StudioFontFamily.SERIF -> when {
                bold && italic -> PDType1Font.TIMES_BOLD_ITALIC
                bold -> PDType1Font.TIMES_BOLD
                italic -> PDType1Font.TIMES_ITALIC
                else -> PDType1Font.TIMES_ROMAN
            }
            StudioFontFamily.MONO -> when {
                bold && italic -> PDType1Font.COURIER_BOLD_OBLIQUE
                bold -> PDType1Font.COURIER_BOLD
                italic -> PDType1Font.COURIER_OBLIQUE
                else -> PDType1Font.COURIER
            }
        }
    }

    private fun sanitizeType1(text: String): String {
        return buildString {
            for (ch in text.replace("\t", "    ")) {
                when {
                    ch.code in 32..126 || ch.code in 160..255 -> append(ch)
                    ch == '\u2013' || ch == '\u2014' -> append('-')
                    ch == '\u2018' || ch == '\u2019' -> append('\'')
                    ch == '\u201C' || ch == '\u201D' -> append('"')
                    ch == '\u2022' -> append('*')
                    else -> append(' ')
                }
            }
        }
    }

    private fun wrapParagraphs(
        text: String,
        font: PDFont,
        fontSize: Float,
        availableWidth: Float
    ): List<String> {
        val result = mutableListOf<String>()
        val paragraphs = text.split("\n")
        for (rawPara in paragraphs) {
            val clean = sanitizeType1(rawPara)
            if (clean.isBlank()) {
                result.add("")
                continue
            }
            val words = clean.split(Regex("\\s+"))
            var current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                val w = runCatching { font.getStringWidth(candidate) / 1000f * fontSize }
                    .getOrDefault(candidate.length * fontSize * 0.52f)
                if (w > availableWidth && current.isNotEmpty()) {
                    result.add(current.toString())
                    current = StringBuilder(word)
                } else {
                    current = StringBuilder(candidate)
                }
            }
            if (current.isNotEmpty()) result.add(current.toString())
        }
        return if (result.isEmpty()) listOf("") else result
    }

    private fun setNonStrokingColorArgb(cs: PDPageContentStream, argb: Int) {
        val r = android.graphics.Color.red(argb) / 255f
        val g = android.graphics.Color.green(argb) / 255f
        val b = android.graphics.Color.blue(argb) / 255f
        cs.setNonStrokingColor(r, g, b)
    }

    private fun setStrokingColorArgb(cs: PDPageContentStream, argb: Int) {
        val r = android.graphics.Color.red(argb) / 255f
        val g = android.graphics.Color.green(argb) / 255f
        val b = android.graphics.Color.blue(argb) / 255f
        cs.setStrokingColor(r, g, b)
    }

    private fun createRoundedBitmap(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val radius = minOf(src.width, src.height) * 0.12f
        val rect = RectF(0f, 0f, src.width.toFloat(), src.height.toFloat())
        canvas.drawRoundRect(rect, radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }
}
