package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.VaultEntity
import com.example.pdf.PdfSignatureReport
import com.example.pdf.PdfSignatureVerifier
import com.example.pdf.SignatureStatus
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSegmentedSwitch
import com.example.ui.components.MonkTagBadge
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorCrimsonDark
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SuccessEmeraldDark
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberDark
import java.io.File

/**
 * Clean 3-tab Digital Signature Verification studio (29th tool in PDF Monk):
 *  - Verify: Pick PDF & view honest offline PKCS#7 / green-tick status
 *  - Certificates: Detailed X.509 certificate cards for each signer
 *  - Guide: Explains Green Tick / Amber / Red badges & supported Indian CCA PDFs
 */
@Composable
fun VerifySignatureToolPanel(
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit
) {
    val glass = LocalMonkGlass.current
    var activeTab by remember { mutableIntStateOf(0) }
    var loading by remember(selectedDoc?.id) { mutableStateOf(false) }
    var report by remember(selectedDoc?.id) { mutableStateOf<PdfSignatureReport?>(null) }

    LaunchedEffect(selectedDoc?.id) {
        val doc = selectedDoc ?: run {
            report = null
            loading = false
            return@LaunchedEffect
        }
        if (doc.isEncrypted) {
            report = null
            loading = false
            return@LaunchedEffect
        }
        loading = true
        report = runCatching { PdfSignatureVerifier.verifyPdf(File(doc.filePath)) }.getOrNull()
        loading = false
    }

    val sigCount = report?.signatures?.size ?: 0
    val tabs = listOf(
        "Verify",
        if (sigCount > 0) "Certs ($sigCount)" else "Certs",
        "Guide"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MonkSegmentedSwitch(
            options = tabs,
            selectedIndex = activeTab,
            onSelect = { activeTab = it },
            modifier = Modifier.testTag("verify_signature_tabs")
        )

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                val forward = targetState > initialState
                if (forward) {
                    (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 10 } + fadeOut(tween(140)))
                } else {
                    (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 8 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(140)))
                }
            },
            label = "verify_sig_tab_content"
        ) { tab ->
            when (tab) {
                0 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    VaultPdfPickerCard(
                        label = "Signed PDF to Verify",
                        selectedDoc = selectedDoc,
                        documents = documents,
                        onSelectDoc = onSelectDoc,
                        onImportExternal = onImportExternal
                    )

                    when {
                        selectedDoc == null -> {
                            GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(36.dp))
                                    Text("Check Digital Signatures Offline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Pick any signed PDF (e-Mitra, Jan Aadhaar, RajKaj, CCA India, court or bank document) to verify its PKCS#7 signature on-device.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        selectedDoc.isEncrypted -> {
                            GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(28.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("PDF Is Password-Protected", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("Unlock the PDF first so signatures can be verified.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        loading -> {
                            GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Text("Verifying /ByteRange & CMS signature...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        report == null || !report!!.hasSignatures -> {
                            GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = InfoCobalt, modifier = Modifier.size(34.dp))
                                    Text("No Digital Signature Found", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "This PDF does not contain an embedded PKCS#7 / CMS digital signature dictionary.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        else -> {
                            val r = report!!
                            val status = r.overallStatus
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
                            val headline = when (status) {
                                SignatureStatus.VALID -> if (r.signatures.size > 1) "${r.signatures.size} Valid Signatures" else "Signature Valid"
                                SignatureStatus.WARNING -> "Signed · Check Details"
                                SignatureStatus.INVALID -> "Signature Invalid"
                            }
                            val note = when (status) {
                                SignatureStatus.VALID -> "Cryptographic signature matches the covered document bytes."
                                SignatureStatus.WARNING -> "Signature math passed, but check certificate expiry or later edits."
                                SignatureStatus.INVALID -> "Signature failed verification — file may have been altered."
                            }

                            GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = headline, tint = accent, modifier = Modifier.size(36.dp))
                                    }
                                    Text(headline, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = accent)
                                    Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                                    if (r.signatures.any { it.isIndianGovtOrCcaIssuer }) {
                                        MonkTagBadge(text = "INDIAN CCA / GOV ISSUER DETECTED", accent = accent)
                                    }
                                    MonkPrimaryButton(
                                        onClick = { activeTab = 1 },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Inspect ${r.signatures.size} Certificate${if (r.signatures.size > 1) "s" else ""}")
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val r = report
                    if (r == null || !r.hasSignatures) {
                        GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("No certificates to display", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Pick a signed PDF on the Verify tab to inspect signer certificates and fingerprints.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        r.signatures.forEach { sig ->
                            SignatureCertificateCard(sig = sig)
                        }
                    }
                }

                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GuideStatusRow(
                        icon = Icons.Rounded.Verified,
                        accent = SuccessEmerald,
                        title = "Green Tick — Valid Signature",
                        body = "CMS / PKCS#7 signature math passed over the full /ByteRange with no bytes added after signing."
                    )
                    GuideStatusRow(
                        icon = Icons.Rounded.WarningAmber,
                        accent = WarningAmber,
                        title = "Amber — Check Details",
                        body = "The signature is mathematically intact, but the certificate has expired or incremental updates were appended."
                    )
                    GuideStatusRow(
                        icon = Icons.Rounded.ErrorOutline,
                        accent = ErrorCrimson,
                        title = "Red — Invalid / Altered",
                        body = "Cryptographic verification failed or signature bytes are corrupted. Do not trust this document without re-verifying."
                    )
                    GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Supported Formats (100% Offline)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "adbe.pkcs7.detached, adbe.pkcs7.sha1, ETSI.CAdES.detached — including Rajasthan Govt e-Mitra, Jan Aadhaar, RajKaj, eMudhra, Capricorn, (n)Code, VSign, NIC & XtraTrust DSC PDFs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideStatusRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    body: String
) {
    GlassBentoCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
