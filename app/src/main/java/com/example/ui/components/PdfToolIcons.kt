package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.automirrored.rounded.ViewQuilt
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.DynamicForm
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Html
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.pdf.PdfColorTransformMode
import com.example.pdf.PdfToolType
import com.example.pdf.ToolCategory
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.MonkAmberAccent
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber

/**
 * Centralized, non-deprecated icon & accent registry so every tool, category, chip, and
 * processing mode renders consistent high-craft iconography across the entire app.
 */
object PdfToolIcons {

    fun forTool(tool: PdfToolType): ImageVector = when (tool) {
        PdfToolType.MERGE -> MonkUiIcons.MergeScrolls
        PdfToolType.SPLIT -> MonkUiIcons.SplitBlade
        PdfToolType.ORGANIZE -> Icons.AutoMirrored.Rounded.ViewQuilt
        PdfToolType.RESIZE_NUP -> Icons.Rounded.AspectRatio
        PdfToolType.BOOKLET_POSTER -> Icons.AutoMirrored.Rounded.MenuBook
        PdfToolType.REDACT -> Icons.Rounded.VisibilityOff
        PdfToolType.WATERMARK -> Icons.Rounded.WaterDrop
        PdfToolType.PAGE_NUMBERS -> Icons.Rounded.FormatListNumbered
        PdfToolType.BOOKMARKS_TOC -> Icons.Rounded.BookmarkAdd
        PdfToolType.SIGN -> MonkUiIcons.CalligraphyNib
        PdfToolType.FORMS_STUDIO -> Icons.Rounded.DynamicForm
        PdfToolType.IMAGES_TO_PDF -> Icons.Rounded.PhotoLibrary
        PdfToolType.PDF_TO_IMAGES -> Icons.Rounded.Collections
        PdfToolType.DOC_TO_PDF -> Icons.Rounded.Description
        PdfToolType.PDF_TO_DOCS -> Icons.AutoMirrored.Rounded.TextSnippet
        PdfToolType.IMAGE_CONVERTER -> Icons.Rounded.Image
        PdfToolType.CAMERA_SCAN -> MonkUiIcons.CameraLens
        PdfToolType.LETTER_STUDIO -> Icons.Rounded.EditNote
        PdfToolType.CREATE_PDF -> MonkUiIcons.PurePage
        PdfToolType.PHOTO_COLLAGE -> Icons.Rounded.GridOn
        PdfToolType.QR_STAMP -> Icons.Rounded.QrCode2
        PdfToolType.COMPRESS -> Icons.Rounded.Compress
        PdfToolType.OCR_SCAN -> Icons.Rounded.DocumentScanner
        PdfToolType.FLATTEN -> Icons.Rounded.Palette
        PdfToolType.PROTECT -> MonkUiIcons.TempleLock
        PdfToolType.UNLOCK -> Icons.Rounded.LockOpen
        PdfToolType.METADATA -> Icons.Rounded.Info
        PdfToolType.COMPARE -> Icons.AutoMirrored.Rounded.CompareArrows
        PdfToolType.VERIFY_SIGNATURE -> MonkUiIcons.VerifiedShield
        PdfToolType.CROP_PDF -> MonkUiIcons.CropCorners
    }

    fun forCategory(category: ToolCategory): ImageVector = when (category) {
        ToolCategory.ORGANIZE_PAGES -> MonkUiIcons.PdfScroll
        ToolCategory.EDIT_REDACT -> MonkUiIcons.CalligraphyNib
        ToolCategory.SIGN_FORMS -> MonkUiIcons.VerifiedShield
        ToolCategory.CONVERT -> Icons.Rounded.SwapHoriz
        ToolCategory.CREATE_DESIGN -> MonkUiIcons.LotusTools
        ToolCategory.OCR_OPTIMIZE -> Icons.Rounded.Tune
        ToolCategory.SECURITY_COMPARE -> MonkUiIcons.TempleLock
    }

    fun accentForCategory(category: ToolCategory): Color = when (category) {
        ToolCategory.ORGANIZE_PAGES -> MonkOrangePrimary
        ToolCategory.EDIT_REDACT -> MonkAmberAccent
        ToolCategory.SIGN_FORMS -> InfoCobalt
        ToolCategory.CONVERT -> SuccessEmerald
        ToolCategory.CREATE_DESIGN -> MonkOrangePrimary
        ToolCategory.OCR_OPTIMIZE -> WarningAmber
        ToolCategory.SECURITY_COMPARE -> InfoCobalt
    }

    fun forColorMode(mode: PdfColorTransformMode): Pair<ImageVector, Color> = when (mode) {
        PdfColorTransformMode.STANDARD_FLAT -> Icons.Rounded.LayersClear to MonkOrangePrimary
        PdfColorTransformMode.GRAYSCALE -> Icons.Rounded.Contrast to InfoCobalt
        PdfColorTransformMode.BLACK_WHITE_1BIT -> Icons.Rounded.FilterBAndW to SuccessEmerald
        PdfColorTransformMode.INVERT_DARK_MODE -> Icons.Rounded.DarkMode to MonkAmberAccent
    }

    fun forExportFormat(ext: String): ImageVector = when (ext.lowercase()) {
        "docx", "odt" -> Icons.Rounded.Description
        "md", "epub" -> Icons.Rounded.Code
        "html" -> Icons.Rounded.Html
        "csv" -> Icons.Rounded.TableChart
        "json" -> Icons.Rounded.DataObject
        "txt" -> Icons.AutoMirrored.Rounded.TextSnippet
        else -> Icons.Rounded.AutoAwesome
    }
}
