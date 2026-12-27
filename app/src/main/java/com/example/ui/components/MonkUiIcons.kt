package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom Monk-inspired geometric UI icons (24x24 grid) blending serene temple-arch,
 * origami lotus, and calligraphy stroke silhouettes with crisp functional clarity.
 */
object MonkUiIcons {

    private val Ink = SolidColor(Color.Black)

    val TempleHome: ImageVector by lazy {
        ImageVector.Builder("MonkTempleHome", 24.dp, 24.dp, 24f, 24f).apply {
            // Swept temple roof eaves
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2.5f, 10.5f)
                quadTo(7f, 8.5f, 12f, 3.5f)
                quadTo(17f, 8.5f, 21.5f, 10.5f)
            }
            // Sanctuary walls
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.5f, 10f)
                lineTo(5.5f, 19.5f)
                quadTo(5.5f, 20.5f, 6.5f, 20.5f)
                lineTo(17.5f, 20.5f)
                quadTo(18.5f, 20.5f, 18.5f, 19.5f)
                lineTo(18.5f, 10f)
            }
            // Inner monk-hood arch doorway
            path(
                stroke = Ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 20.5f)
                lineTo(9.5f, 15f)
                quadTo(12f, 11.8f, 14.5f, 15f)
                lineTo(14.5f, 20.5f)
            }
        }.build()
    }

    val LotusTools: ImageVector by lazy {
        ImageVector.Builder("MonkLotusTools", 24.dp, 24.dp, 24f, 24f).apply {
            // Center lotus petal (pointed monk hood silhouette)
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.5f)
                quadTo(16.2f, 8.5f, 14.5f, 14.5f)
                lineTo(12f, 16.5f)
                lineTo(9.5f, 14.5f)
                quadTo(7.8f, 8.5f, 12f, 3.5f)
                close()
            }
            // Left petal
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.2f, 14.2f)
                quadTo(4.2f, 12.5f, 3.5f, 7.5f)
                quadTo(7.8f, 7.2f, 10.2f, 11.2f)
            }
            // Right petal
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.8f, 14.2f)
                quadTo(19.8f, 12.5f, 20.5f, 7.5f)
                quadTo(16.2f, 7.2f, 13.8f, 11.2f)
            }
            // Base bowl arc
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(5.5f, 18.2f)
                quadTo(12f, 21.2f, 18.5f, 18.2f)
            }
        }.build()
    }

    val ScrollVault: ImageVector by lazy {
        ImageVector.Builder("MonkScrollVault", 24.dp, 24.dp, 24f, 24f).apply {
            // Rounded folder / temple chest
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 7f)
                quadTo(3.5f, 5f, 5.5f, 5f)
                lineTo(9.5f, 5f)
                lineTo(11.5f, 7.5f)
                lineTo(18.5f, 7.5f)
                quadTo(20.5f, 7.5f, 20.5f, 9.5f)
                lineTo(20.5f, 17.5f)
                quadTo(20.5f, 19.5f, 18.5f, 19.5f)
                lineTo(5.5f, 19.5f)
                quadTo(3.5f, 19.5f, 3.5f, 17.5f)
                close()
            }
            // Serene monk forehead-dot / lotus seal inside vault
            path(
                stroke = Ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(9f, 13.8f)
                quadTo(12f, 11f, 15f, 13.8f)
                moveTo(12f, 15.8f)
                lineTo(12f, 15.9f)
            }
        }.build()
    }

    val ScrollDownload: ImageVector by lazy {
        ImageVector.Builder("MonkScrollDownload", 24.dp, 24.dp, 24f, 24f).apply {
            // Downward arrow
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f)
                lineTo(12f, 14.5f)
                moveTo(8.2f, 11f)
                lineTo(12f, 14.8f)
                lineTo(15.8f, 11f)
            }
            // Curved scroll cradle
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 15.5f)
                quadTo(4f, 19.5f, 7.5f, 19.5f)
                lineTo(16.5f, 19.5f)
                quadTo(20f, 19.5f, 20f, 15.5f)
            }
        }.build()
    }

    val ZenMenu: ImageVector by lazy {
        ImageVector.Builder("MonkZenMenu", 24.dp, 24.dp, 24f, 24f).apply {
            // Three calligraphic staggered lines + prayer bead dot
            path(
                stroke = Ink,
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4.5f, 7f)
                lineTo(15.5f, 7f)
                moveTo(4.5f, 12f)
                lineTo(19.5f, 12f)
                moveTo(8.5f, 17f)
                lineTo(19.5f, 17f)
            }
            path(fill = Ink, pathFillType = PathFillType.NonZero) {
                moveTo(19.2f, 7f)
                arcTo(1.2f, 1.2f, 0f, true, true, 16.8f, 7f)
                arcTo(1.2f, 1.2f, 0f, true, true, 19.2f, 7f)
                close()
            }
        }.build()
    }

    val SaffronSun: ImageVector by lazy {
        ImageVector.Builder("MonkSaffronSun", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(16f, 12f)
                arcTo(4f, 4f, 0f, true, true, 8f, 12f)
                arcTo(4f, 4f, 0f, true, true, 16f, 12f)
                moveTo(12f, 3.2f); lineTo(12f, 5.2f)
                moveTo(12f, 18.8f); lineTo(12f, 20.8f)
                moveTo(3.2f, 12f); lineTo(5.2f, 12f)
                moveTo(18.8f, 12f); lineTo(20.8f, 12f)
                moveTo(5.8f, 5.8f); lineTo(7.2f, 7.2f)
                moveTo(16.8f, 16.8f); lineTo(18.2f, 18.2f)
                moveTo(18.2f, 5.8f); lineTo(16.8f, 7.2f)
                moveTo(7.2f, 16.8f); lineTo(5.8f, 18.2f)
            }
        }.build()
    }

    val TempleMoon: ImageVector by lazy {
        ImageVector.Builder("MonkTempleMoon", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.5f, 14.5f)
                arcTo(7.8f, 7.8f, 0f, true, true, 10.5f, 4.5f)
                arcTo(6.2f, 6.2f, 0f, false, false, 19.5f, 14.5f)
                close()
            }
            path(fill = Ink, pathFillType = PathFillType.NonZero) {
                moveTo(18.2f, 6.5f)
                arcTo(1.2f, 1.2f, 0f, true, true, 15.8f, 6.5f)
                arcTo(1.2f, 1.2f, 0f, true, true, 18.2f, 6.5f)
                close()
            }
        }.build()
    }

    val PdfScroll: ImageVector by lazy {
        ImageVector.Builder("MonkPdfScroll", 24.dp, 24.dp, 24f, 24f).apply {
            // Document body with soft monk hood fold
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 3.5f)
                lineTo(14f, 3.5f)
                lineTo(18.5f, 8f)
                lineTo(18.5f, 19f)
                quadTo(18.5f, 20.5f, 17f, 20.5f)
                lineTo(7f, 20.5f)
                quadTo(5.5f, 20.5f, 5.5f, 19f)
                lineTo(5.5f, 5f)
                quadTo(5.5f, 3.5f, 7f, 3.5f)
                close()
            }
            path(
                stroke = Ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 3.5f)
                lineTo(14f, 8f)
                lineTo(18.5f, 8f)
                // Inner lotus loop curve
                moveTo(9f, 15.5f)
                quadTo(12f, 10.2f, 15f, 15.5f)
                quadTo(12f, 17.5f, 9f, 15.5f)
            }
        }.build()
    }

    val TempleLock: ImageVector by lazy {
        ImageVector.Builder("MonkTempleLock", 24.dp, 24.dp, 24f, 24f).apply {
            // Rounded temple-arch lock body
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.5f, 11.5f)
                quadTo(5.5f, 10f, 7f, 10f)
                lineTo(17f, 10f)
                quadTo(18.5f, 10f, 18.5f, 11.5f)
                lineTo(18.5f, 18.5f)
                quadTo(18.5f, 20.5f, 16.5f, 20.5f)
                lineTo(7.5f, 20.5f)
                quadTo(5.5f, 20.5f, 5.5f, 18.5f)
                close()
                // Shackle arch
                moveTo(8.5f, 10f)
                lineTo(8.5f, 7.2f)
                quadTo(12f, 2.8f, 15.5f, 7.2f)
                lineTo(15.5f, 10f)
            }
            // Keyhole dot
            path(fill = Ink, pathFillType = PathFillType.NonZero) {
                moveTo(13.3f, 15f)
                arcTo(1.3f, 1.3f, 0f, true, true, 10.7f, 15f)
                arcTo(1.3f, 1.3f, 0f, true, true, 13.3f, 15f)
                close()
            }
        }.build()
    }

    val LotusHeart: ImageVector by lazy {
        ImageVector.Builder("MonkLotusHeart", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 19.8f)
                curveTo(7f, 16.2f, 3.5f, 12.6f, 3.5f, 8.6f)
                arcTo(4.5f, 4.5f, 0f, false, true, 12f, 6.8f)
                arcTo(4.5f, 4.5f, 0f, false, true, 20.5f, 8.6f)
                curveTo(20.5f, 12.6f, 17f, 16.2f, 12f, 19.8f)
                close()
            }
        }.build()
    }

    val LotusHeartFilled: ImageVector by lazy {
        ImageVector.Builder("MonkLotusHeartFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = Ink, pathFillType = PathFillType.NonZero) {
                moveTo(12f, 20f)
                curveTo(7f, 16.4f, 3.5f, 12.8f, 3.5f, 8.6f)
                arcTo(4.5f, 4.5f, 0f, false, true, 12f, 6.8f)
                arcTo(4.5f, 4.5f, 0f, false, true, 20.5f, 8.6f)
                curveTo(20.5f, 12.8f, 17f, 16.4f, 12f, 20f)
                close()
            }
        }.build()
    }

    val LotusShare: ImageVector by lazy {
        ImageVector.Builder("MonkLotusShare", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 15f)
                lineTo(12f, 4f)
                moveTo(8.2f, 7.8f)
                lineTo(12f, 4f)
                lineTo(15.8f, 7.8f)
                moveTo(5f, 13.5f)
                lineTo(5f, 18.5f)
                quadTo(5f, 20f, 6.5f, 20f)
                lineTo(17.5f, 20f)
                quadTo(19f, 20f, 19f, 18.5f)
                lineTo(19f, 13.5f)
            }
        }.build()
    }

    val CalligraphyNib: ImageVector by lazy {
        ImageVector.Builder("MonkCalligraphyNib", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.5f, 3.8f)
                lineTo(20.2f, 7.5f)
                lineTo(9.2f, 18.5f)
                lineTo(4.2f, 19.8f)
                lineTo(5.5f, 14.8f)
                close()
                moveTo(13.8f, 6.5f)
                lineTo(17.5f, 10.2f)
            }
        }.build()
    }

    val BridgeLink: ImageVector by lazy {
        ImageVector.Builder("MonkBridgeLink", 24.dp, 24.dp, 24f, 24f).apply {
            // Left sanctuary link loop
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.5f, 15.5f)
                lineTo(7.2f, 15.5f)
                arcTo(3.5f, 3.5f, 0f, false, true, 7.2f, 8.5f)
                lineTo(10.5f, 8.5f)
                // Right link loop
                moveTo(13.5f, 8.5f)
                lineTo(16.8f, 8.5f)
                arcTo(3.5f, 3.5f, 0f, false, true, 16.8f, 15.5f)
                lineTo(13.5f, 15.5f)
                // Center bridge bar
                moveTo(8.5f, 12f)
                lineTo(15.5f, 12f)
            }
            // Top & bottom lotus pulse dots
            path(fill = Ink, pathFillType = PathFillType.NonZero) {
                moveTo(13.2f, 4.5f)
                arcTo(1.2f, 1.2f, 0f, true, true, 10.8f, 4.5f)
                arcTo(1.2f, 1.2f, 0f, true, true, 13.2f, 4.5f)
                moveTo(13.2f, 19.5f)
                arcTo(1.2f, 1.2f, 0f, true, true, 10.8f, 19.5f)
                arcTo(1.2f, 1.2f, 0f, true, true, 13.2f, 19.5f)
                close()
            }
        }.build()
    }

    val CropCorners: ImageVector by lazy {
        ImageVector.Builder("MonkCropCorners", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Top-left & bottom-right L brackets
                moveTo(3.5f, 7.5f); lineTo(16.5f, 7.5f); lineTo(16.5f, 20.5f)
                moveTo(7.5f, 3.5f); lineTo(7.5f, 16.5f); lineTo(20.5f, 16.5f)
            }
            path(fill = Ink, pathFillType = PathFillType.NonZero) {
                moveTo(13.2f, 12f)
                arcTo(1.2f, 1.2f, 0f, true, true, 10.8f, 12f)
                arcTo(1.2f, 1.2f, 0f, true, true, 13.2f, 12f)
                close()
            }
        }.build()
    }

    val VerifiedShield: ImageVector by lazy {
        ImageVector.Builder("MonkVerifiedShield", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.2f)
                lineTo(19f, 6.2f)
                lineTo(19f, 11.6f)
                quadTo(19f, 17.5f, 12f, 20.8f)
                quadTo(5f, 17.5f, 5f, 11.6f)
                lineTo(5f, 6.2f)
                close()
                // Calm checkmark
                moveTo(8.8f, 12.2f)
                lineTo(11f, 14.4f)
                lineTo(15.4f, 9.8f)
            }
        }.build()
    }

    val MergeScrolls: ImageVector by lazy {
        ImageVector.Builder("MonkMergeScrolls", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Back sheet
                moveTo(8f, 4f)
                lineTo(17.5f, 4f)
                quadTo(19.5f, 4f, 19.5f, 6f)
                lineTo(19.5f, 15.5f)
                // Front sheet
                moveTo(4.5f, 9f)
                quadTo(4.5f, 7.5f, 6f, 7.5f)
                lineTo(14.5f, 7.5f)
                quadTo(16f, 7.5f, 16f, 9f)
                lineTo(16f, 18.5f)
                quadTo(16f, 20f, 14.5f, 20f)
                lineTo(6f, 20f)
                quadTo(4.5f, 20f, 4.5f, 18.5f)
                close()
                // Plus emblem
                moveTo(10.2f, 11.6f); lineTo(10.2f, 15.9f)
                moveTo(8.1f, 13.75f); lineTo(12.3f, 13.75f)
            }
        }.build()
    }

    val SplitBlade: ImageVector by lazy {
        ImageVector.Builder("MonkSplitBlade", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Left half page
                moveTo(9.5f, 5f)
                lineTo(5.5f, 5f)
                quadTo(4f, 5f, 4f, 6.5f)
                lineTo(4f, 17.5f)
                quadTo(4f, 19f, 5.5f, 19f)
                lineTo(9.5f, 19f)
                // Right half page
                moveTo(14.5f, 5f)
                lineTo(18.5f, 5f)
                quadTo(20f, 5f, 20f, 6.5f)
                lineTo(20f, 17.5f)
                quadTo(20f, 19f, 18.5f, 19f)
                lineTo(14.5f, 19f)
                // Center dashed split line
                moveTo(12f, 3.5f); lineTo(12f, 7f)
                moveTo(12f, 10.2f); lineTo(12f, 13.8f)
                moveTo(12f, 17f); lineTo(12f, 20.5f)
            }
        }.build()
    }

    val CameraLens: ImageVector by lazy {
        ImageVector.Builder("MonkCameraLens", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Viewfinder corners
                moveTo(4f, 8.5f); lineTo(4f, 6f); quadTo(4f, 4f, 6f, 4f); lineTo(8.5f, 4f)
                moveTo(15.5f, 4f); lineTo(18f, 4f); quadTo(20f, 4f, 20f, 6f); lineTo(20f, 8.5f)
                moveTo(4f, 15.5f); lineTo(4f, 18f); quadTo(4f, 20f, 6f, 20f); lineTo(8.5f, 20f)
                moveTo(15.5f, 20f); lineTo(18f, 20f); quadTo(20f, 20f, 20f, 18f); lineTo(20f, 15.5f)
                // Center aperture circle
                moveTo(15.5f, 12f)
                arcTo(3.5f, 3.5f, 0f, true, true, 8.5f, 12f)
                arcTo(3.5f, 3.5f, 0f, true, true, 15.5f, 12f)
            }
        }.build()
    }

    val PurePage: ImageVector by lazy {
        ImageVector.Builder("MonkPurePage", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = Ink,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 3.5f)
                lineTo(14f, 3.5f)
                lineTo(18.5f, 8f)
                lineTo(18.5f, 19f)
                quadTo(18.5f, 20.5f, 17f, 20.5f)
                lineTo(7f, 20.5f)
                quadTo(5.5f, 20.5f, 5.5f, 19f)
                lineTo(5.5f, 5f)
                quadTo(5.5f, 3.5f, 6.5f, 3.5f)
                close()
                moveTo(14f, 3.5f)
                lineTo(14f, 8f)
                lineTo(18.5f, 8f)
            }
        }.build()
    }
}
