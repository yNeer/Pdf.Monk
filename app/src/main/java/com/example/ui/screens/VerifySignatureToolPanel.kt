package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.VaultEntity
import com.example.pdf.PdfSignatureReport
import com.example.pdf.PdfSignatureVerifier
import com.example.ui.components.GlassBentoCard
import com.example.ui.theme.WarningAmber
import java.io.File

/**
 * Rebuilt single-scroll Digital Signature Verification studio.
 * Reuses [SignatureReportContent] from DigitalSignatureSheet.kt so both the tool screen
 * and the PDF Reader pill present the exact same canonical verification UI (One Task, One UI).
 */
@Composable
fun VerifySignatureToolPanel(
    selectedDoc: VaultEntity?,
    documents: List<VaultEntity>,
    onSelectDoc: (VaultEntity) -> Unit,
    onImportExternal: () -> Unit
) {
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

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        VaultPdfPickerCard(
            label = "Signed PDF",
            selectedDoc = selectedDoc,
            documents = documents,
            onSelectDoc = onSelectDoc,
            onImportExternal = onImportExternal
        )

        when {
            selectedDoc == null -> {
                GlassBentoCard(elevated = false, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            "Verify Digital Signatures",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Select any signed PDF — e-Mitra, Jan Aadhaar, RajKaj, CCA India, bank, or court document — to verify its PKCS#7 signature offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            selectedDoc.isEncrypted -> {
                GlassBentoCard(elevated = false, cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Password-Protected PDF",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Unlock the document first so its embedded signatures can be verified.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            loading -> {
                GlassBentoCard(elevated = false, cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Checking signature & certificate chain…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            report == null || !report!!.hasSignatures -> {
                GlassBentoCard(elevated = false, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            "No Digital Signature Found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "This PDF does not contain an embedded PKCS#7 / CMS digital signature. Visually stamped images or text are not cryptographic signatures.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            else -> {
                SignatureReportContent(report = report!!)
            }
        }
    }
}
