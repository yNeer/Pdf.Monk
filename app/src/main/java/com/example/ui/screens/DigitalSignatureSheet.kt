package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pdf.CertificateChainEntry
import com.example.pdf.PdfSignatureReport
import com.example.pdf.SignatureStatus
import com.example.pdf.VerifiedPdfSignature
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorCrimsonDark
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SuccessEmeraldDark
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberDark
import kotlinx.coroutines.launch

internal fun copyTextToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

internal fun shareVerificationReport(context: Context, report: PdfSignatureReport) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Signature Report: ${report.fileName}")
        putExtra(Intent.EXTRA_TEXT, report.toShareableSummary())
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share Verification Report"))
    }
}

@Composable
private fun signatureStatusAccent(status: SignatureStatus): Color {
    val glass = LocalMonkGlass.current
    return when (status) {
        SignatureStatus.VALID -> if (glass.isDark) SuccessEmeraldDark else SuccessEmerald
        SignatureStatus.WARNING -> if (glass.isDark) WarningAmberDark else WarningAmber
        SignatureStatus.INVALID -> if (glass.isDark) ErrorCrimsonDark else ErrorCrimson
    }
}

/**
 * Compact frosted-glass pill shown inside PdfReaderScreen when a PDF contains digital signatures.
 */
@Composable
fun DigitalSignatureStatusPill(
    report: PdfSignatureReport,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalMonkGlass.current
    val status = report.overallStatus
    val accent = signatureStatusAccent(status)
    val icon = when (status) {
        SignatureStatus.VALID -> Icons.Rounded.Verified
        SignatureStatus.WARNING -> Icons.Rounded.WarningAmber
        SignatureStatus.INVALID -> Icons.Rounded.ErrorOutline
    }
    val label = when (status) {
        SignatureStatus.VALID -> if (report.signatures.size > 1) "${report.signatures.size} Signatures Valid" else "Signature Valid"
        SignatureStatus.WARNING -> "Signed · Review"
        SignatureStatus.INVALID -> "Signature Invalid"
    }
    val shape = RoundedCornerShape(999.dp)
    Surface(
        shape = shape,
        color = glass.navIslandSurface.copy(alpha = 0.96f),
        modifier = modifier
            .shadow(4.dp, shape, ambientColor = Color.Black.copy(alpha = 0.08f), spotColor = Color.Black.copy(alpha = 0.10f))
            .clip(shape)
            .border(0.6.dp, accent.copy(alpha = 0.45f), shape)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SignatureReportContent(report = report)
        }
    }
}

/**
 * Single canonical verification report view shared by both the Verify Signature tool
 * and the PDF Reader bottom sheet (One Task, One UI).
 */
@Composable
fun SignatureReportContent(
    report: PdfSignatureReport,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var copiedReport by remember(report) { mutableStateOf(false) }
    var exportingCert by remember(report) { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SignatureVerdictHeroCard(report = report)

        report.signatures.forEachIndexed { idx, sig ->
            if (report.signatures.size > 1) {
                Text(
                    text = "SIGNATURE ${idx + 1} OF ${report.signatures.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                )
            }
            SignatureChecklistCard(sig = sig)
            SignatureCertificateCard(sig = sig)
        }

        // Report actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MonkGlassButton(
                onClick = {
                    copyTextToClipboard(context, "Signature Report", report.toShareableSummary())
                    copiedReport = true
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (copiedReport) "Copied" else "Copy Report")
            }
            MonkGlassButton(
                onClick = { shareVerificationReport(context, report) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share Text")
            }
        }
        MonkPrimaryButton(
            enabled = !exportingCert,
            onClick = {
                exportingCert = true
                scope.launch {
                    com.example.pdf.SignatureCertificatePdfExporter.exportAndShare(context, report)
                    exportingCert = false
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (exportingCert) "Creating Certificate…" else "Create Verification Certificate PDF")
        }

        Text(
            text = "Offline check validates PKCS#7 / CMS cryptographic integrity against the embedded X.509 certificate. Online CRL / OCSP revocation is not queried.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SignatureVerdictHeroCard(report: PdfSignatureReport) {
    val glass = LocalMonkGlass.current
    val status = report.overallStatus
    val accent = signatureStatusAccent(status)
    val icon = when (status) {
        SignatureStatus.VALID -> Icons.Rounded.Verified
        SignatureStatus.WARNING -> Icons.Rounded.WarningAmber
        SignatureStatus.INVALID -> Icons.Rounded.ErrorOutline
    }
    val headline = when (status) {
        SignatureStatus.VALID -> if (report.signatures.size > 1) "${report.signatures.size} Signatures Valid" else "Signature Valid"
        SignatureStatus.WARNING -> "Needs Review"
        SignatureStatus.INVALID -> "Invalid Signature"
    }
    val subtitle = when (status) {
        SignatureStatus.VALID -> "Document has not been modified since it was signed."
        SignatureStatus.WARNING -> report.signatures.firstOrNull { it.status == SignatureStatus.WARNING }?.statusSummary
            ?: "Review certificate validity or post-sign updates."
        SignatureStatus.INVALID -> report.signatures.firstOrNull { it.status == SignatureStatus.INVALID }?.statusSummary
            ?: "Signature failed verification — file may be altered."
    }
    val primarySig = report.signatures.firstOrNull()
    val authorityLabel = primarySig?.detectedAuthority.orEmpty()

    GlassBentoCard(elevated = false, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (glass.isDark) 0.18f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = headline,
                    tint = accent,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = headline,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (authorityLabel.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent.copy(alpha = if (glass.isDark) 0.16f else 0.10f))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = authorityLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }
            }
        }
    }
}

@Composable
private fun SignatureChecklistCard(sig: VerifiedPdfSignature) {
    val glass = LocalMonkGlass.current
    val okColor = if (glass.isDark) SuccessEmeraldDark else SuccessEmerald
    val warnColor = if (glass.isDark) WarningAmberDark else WarningAmber
    val errColor = if (glass.isDark) ErrorCrimsonDark else ErrorCrimson

    GlassBentoCard(elevated = false, cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            VerifyCheckRow(
                title = "Document Integrity",
                detail = if (sig.cryptoIntegrityOk) "CMS / PKCS#7 signature matches bytes" else sig.errorDetail.ifBlank { "Cryptographic check failed" },
                icon = if (sig.cryptoIntegrityOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                accent = if (sig.cryptoIntegrityOk) okColor else errColor
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            VerifyCheckRow(
                title = "File Coverage",
                detail = if (sig.coversWholeFile) "Full document · 0 bytes added" else "${sig.appendedBytesAfterSign} bytes added after signing",
                icon = if (sig.coversWholeFile) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                accent = if (sig.coversWholeFile) okColor else warnColor
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            val validityOk = !sig.isCertExpired && !sig.isCertNotYetValid
            VerifyCheckRow(
                title = "Certificate Validity",
                detail = when {
                    sig.isCertExpired && sig.wasValidAtSigningTime == true ->
                        "Valid when signed · Expired on ${sig.validUntilLabel}"
                    sig.isCertExpired -> "Expired on ${sig.validUntilLabel}"
                    sig.isCertNotYetValid -> "Not valid until ${sig.validFromLabel}"
                    sig.validUntilLabel.isNotBlank() -> "Valid until ${sig.validUntilLabel}"
                    else -> "Validity dates unavailable"
                },
                icon = if (validityOk && sig.validUntilLabel.isNotBlank()) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                accent = if (validityOk && sig.validUntilLabel.isNotBlank()) okColor else warnColor
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            VerifyCheckRow(
                title = "Issuing Authority",
                detail = when {
                    sig.isSelfSigned -> "Self-signed certificate (not CA-issued)"
                    sig.detectedAuthority.isNotBlank() -> sig.detectedAuthority
                    else -> sig.issuerCommonName
                },
                icon = if (sig.isSelfSigned) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                accent = if (sig.isSelfSigned) warnColor else okColor
            )
        }
    }
}

@Composable
private fun VerifyCheckRow(
    title: String,
    detail: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SignatureCertificateCard(sig: VerifiedPdfSignature) {
    val context = LocalContext.current
    var expanded by remember(sig.serialHex, sig.fieldName) { mutableStateOf(false) }
    var copiedHash by remember(sig.sha256Fingerprint) { mutableStateOf(false) }

    GlassBentoCard(elevated = false, cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = sig.signerName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (sig.organization.isNotBlank()) {
                    Text(
                        text = sig.organization,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            SigDetailRow("Issued By", sig.issuerCommonName)
            SigDetailRow(
                "Signed On",
                if (sig.signingDateSource.isNotBlank()) "${sig.signingDateLabel} (${sig.signingDateSource})" else sig.signingDateLabel
            )
            if (sig.validFromLabel.isNotBlank() && sig.validUntilLabel.isNotBlank()) {
                val expTag = if (sig.isCertExpired) " · Expired" else ""
                SigDetailRow("Validity", "${sig.validFromLabel} → ${sig.validUntilLabel}$expTag")
            }
            if (sig.reason.isNotBlank()) SigDetailRow("Reason", sig.reason)
            if (sig.location.isNotBlank()) SigDetailRow("Location", sig.location)
            if (sig.contactInfo.isNotBlank()) SigDetailRow("Contact", sig.contactInfo)
            SigDetailRow("Field", sig.fieldName)

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (sig.chain.size > 1) "Technical & Certificate Chain (${sig.chain.size})" else "Technical Details",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SigDetailRow("Standard", sig.subFilter)
                    if (sig.signatureAlgorithm.isNotBlank()) {
                        SigDetailRow("Algorithm", "${sig.signatureAlgorithm}${if (sig.keySpec.isNotBlank()) " · ${sig.keySpec}" else ""}")
                    }
                    if (sig.serialHex.isNotBlank()) {
                        SigDetailRow("Serial", sig.serialHex)
                    }
                    if (sig.sha256Fingerprint.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "SHA-256 Fingerprint",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = sig.sha256Fingerprint,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = {
                                    copyTextToClipboard(context, "SHA-256 Fingerprint", sig.sha256Fingerprint)
                                    copiedHash = true
                                }
                            ) {
                                Icon(
                                    imageVector = if (copiedHash) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy SHA-256",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (sig.chain.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "CERTIFICATE CHAIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        sig.chain.forEachIndexed { idx, entry ->
                            ChainEntryRow(entry = entry, index = idx)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChainEntryRow(entry: CertificateChainEntry, index: Int) {
    val glass = LocalMonkGlass.current
    val expiredColor = if (glass.isDark) WarningAmberDark else WarningAmber
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (glass.isDark) 0.35f else 0.55f))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "${index + 1}. ${entry.role}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (entry.isExpired) expiredColor else MaterialTheme.colorScheme.primary
        )
        Text(
            text = entry.commonName,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "Issuer: ${entry.issuerCommonName} · ${entry.validFromLabel} → ${entry.validUntilLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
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
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
