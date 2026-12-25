package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pdf.PdfSignatureReport
import com.example.pdf.SignatureStatus
import com.example.pdf.VerifiedPdfSignature
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkTagBadge
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorCrimsonDark
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SuccessEmeraldDark
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberDark

/**
 * Compact frosted-glass pill shown inside PdfReaderScreen when a PDF contains digital signatures.
 * Shows the honest Green Tick when PKCS#7/CMS verification succeeds over the full /ByteRange.
 */
@Composable
fun DigitalSignatureStatusPill(
    report: PdfSignatureReport,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    val status = report.overallStatus
    val accent = when (status) {
        SignatureStatus.VALID -> if (glass.isDark) SuccessEmeraldDark else SuccessEmerald
        SignatureStatus.WARNING -> if (glass.isDark) WarningAmberDark else WarningAmber
        SignatureStatus.INVALID -> if (glass.isDark) ErrorCrimsonDark else ErrorCrimson
    }
    val icon = when (status) {
        SignatureStatus.VALID -> Icons.Rounded.Verified
        SignatureStatus.WARNING -> Icons.Rounded.WarningAmber
        SignatureStatus.INVALID -> Icons.Rounded.ErrorOutline
    }
    val label = when (status) {
        SignatureStatus.VALID -> if (report.signatures.size > 1) "${report.signatures.size} Signatures Valid" else "Signature Valid"
        SignatureStatus.WARNING -> "Signed · Check Details"
        SignatureStatus.INVALID -> "Signature Invalid"
    }
    val shape = RoundedCornerShape(999.dp)
    Surface(
        shape = shape,
        color = glass.navIslandSurface.copy(alpha = 0.96f),
        modifier = modifier
            .shadow(6.dp, shape, ambientColor = accent.copy(alpha = 0.18f), spotColor = accent.copy(alpha = 0.22f))
            .clip(shape)
            .border(0.7.dp, accent.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick)
            .testTag("digital_signature_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "· Details",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DigitalSignatureVerificationSheet(
    report: PdfSignatureReport,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SignatureVerificationSummaryHeader(report)
            report.signatures.forEach { sig ->
                SignatureCertificateCard(sig)
            }
            Text(
                text = "Offline cryptographic check verifies that the document bytes match the embedded signer certificate. Final legal trust chain verification depends on the issuing Certifying Authority (CA) root.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun SignatureVerificationSummaryHeader(report: PdfSignatureReport) {
    val glass = LocalMonkGlass.current
    val status = report.overallStatus
    val accent = when (status) {
        SignatureStatus.VALID -> if (glass.isDark) SuccessEmeraldDark else SuccessEmerald
        SignatureStatus.WARNING -> if (glass.isDark) WarningAmberDark else WarningAmber
        SignatureStatus.INVALID -> if (glass.isDark) ErrorCrimsonDark else ErrorCrimson
    }
    val icon = when (status) {
        SignatureStatus.VALID -> Icons.Rounded.Verified
        SignatureStatus.WARNING -> Icons.Rounded.WarningAmber
        SignatureStatus.INVALID -> Icons.Rounded.ErrorOutline
    }
    val title = when (status) {
        SignatureStatus.VALID -> "Digital Signature Verified"
        SignatureStatus.WARNING -> "Signature Needs Review"
        SignatureStatus.INVALID -> "Invalid Digital Signature"
    }
    val subtitle = when (status) {
        SignatureStatus.VALID -> "Green check verified offline: document has not been modified since signing."
        SignatureStatus.WARNING -> "Review expiration or incremental updates below."
        SignatureStatus.INVALID -> "Document may have been altered or signature bytes are corrupted."
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(accent.copy(alpha = if (glass.isDark) 0.16f else 0.10f))
            .border(0.7.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(28.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SignatureCertificateCard(sig: VerifiedPdfSignature) {
    val glass = LocalMonkGlass.current
    val accent = when (sig.status) {
        SignatureStatus.VALID -> if (glass.isDark) SuccessEmeraldDark else SuccessEmerald
        SignatureStatus.WARNING -> if (glass.isDark) WarningAmberDark else WarningAmber
        SignatureStatus.INVALID -> if (glass.isDark) ErrorCrimsonDark else ErrorCrimson
    }
    GlassBentoCard(elevated = true, cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when (sig.status) {
                            SignatureStatus.VALID -> Icons.Rounded.Verified
                            SignatureStatus.WARNING -> Icons.Rounded.WarningAmber
                            SignatureStatus.INVALID -> Icons.Rounded.ErrorOutline
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = sig.signerName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (sig.isIndianGovtOrCcaIssuer) {
                    MonkTagBadge(text = "CCA / GOV", accent = accent)
                }
            }
            Text(
                text = sig.statusSummary,
                style = MaterialTheme.typography.bodySmall,
                color = accent
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            SigDetailRow("Field", sig.fieldName)
            if (sig.organization.isNotBlank()) SigDetailRow("Organization", sig.organization)
            SigDetailRow("Issued By", sig.issuerCommonName)
            if (sig.signingDateLabel.isNotBlank()) SigDetailRow("Signed On", sig.signingDateLabel)
            if (sig.validFromLabel.isNotBlank() && sig.validUntilLabel.isNotBlank()) {
                val expTag = if (sig.isCertExpired) " (Expired)" else ""
                SigDetailRow("Validity", "${sig.validFromLabel} → ${sig.validUntilLabel}$expTag")
            }
            if (sig.reason.isNotBlank()) SigDetailRow("Reason", sig.reason)
            if (sig.location.isNotBlank()) SigDetailRow("Location", sig.location)
            SigDetailRow("Integrity", if (sig.cryptoIntegrityOk) "Verified (Math OK)" else "Failed")
            SigDetailRow("Coverage", if (sig.coversWholeFile) "Full Document" else "Partial / Modified After Sign")
            SigDetailRow("Standard", sig.subFilter)
            if (sig.serialHex.isNotBlank()) SigDetailRow("Serial", sig.serialHex.take(24))
            if (sig.sha256Fingerprint.isNotBlank()) SigDetailRow("SHA-256", sig.sha256Fingerprint)
        }
    }
}

@Composable
private fun SigDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
