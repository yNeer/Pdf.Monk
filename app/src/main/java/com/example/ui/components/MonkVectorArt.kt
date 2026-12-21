package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.pdf.MonkRole
import com.example.ui.theme.MonkGoldHalo
import com.example.ui.theme.MonkOrangePrimary

@Composable
fun PlayfulBabyMonkVector(
    role: MonkRole,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    animate: Boolean = true
) {
    val drawableRes = when (role) {
        MonkRole.MEDITATE_READER -> R.drawable.monk_vec_reader
        MonkRole.MERGE_TWINS -> R.drawable.monk_vec_merge
        MonkRole.SPLIT_CHOP -> R.drawable.monk_vec_split
        MonkRole.ORGANIZE_ARCHITECT -> R.drawable.monk_vec_organize
        MonkRole.CONVERT_JUGGLER -> R.drawable.monk_vec_convert
        MonkRole.COMPRESS_SQUISH -> R.drawable.monk_vec_compress
        MonkRole.LOCK_GUARDIAN -> R.drawable.monk_vec_lock
        MonkRole.SIGN_SCRIBE -> R.drawable.monk_vec_sign
        MonkRole.OCR_DETECTIVE -> R.drawable.monk_vec_ocr
        MonkRole.PACKS_CARRIER -> R.drawable.monk_vec_packs
        MonkRole.CAMERA_SCANNER -> R.drawable.monk_vec_scanner
        MonkRole.STUDIO_DESIGNER -> R.drawable.monk_vec_studio
        MonkRole.REDACT_CENSOR -> R.drawable.monk_vec_redact
        MonkRole.COMPARE_DIFF -> R.drawable.monk_vec_compare
        MonkRole.QR_CREATOR -> R.drawable.monk_vec_qr
    }

    val transition = rememberInfiniteTransition(label = "monk_float")
    val floatOffset by transition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )
    val haloPulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )

    val dy = if (animate) floatOffset else 0f
    val scale = if (animate) haloPulse else 1f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MonkGoldHalo.copy(alpha = 0.30f),
                        MonkOrangePrimary.copy(alpha = 0.10f),
                        Color.Transparent
                    )
                ),
                radius = (this.size.minDimension * 0.48f) * scale
            )
        }
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = role.name.lowercase().replace('_', ' '),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = dy.dp.toPx()
                }
        )
    }
}
