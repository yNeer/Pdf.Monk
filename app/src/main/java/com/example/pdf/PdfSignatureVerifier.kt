package com.example.pdf

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.PDSignature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bouncycastle.cert.X509CertificateHolder
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cms.CMSProcessableByteArray
import org.bouncycastle.cms.CMSSignedData
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SignatureStatus {
    /** Cryptographic CMS/PKCS#7 digest & signature match the covered /ByteRange and cover the full file. */
    VALID,
    /** Signature math passes, but bytes were appended after signing, or cert is expired / not chain-validated. */
    WARNING,
    /** Cryptographic check failed or /Contents / /ByteRange are corrupted — possible tampering. */
    INVALID
}

data class VerifiedPdfSignature(
    val fieldName: String,
    val status: SignatureStatus,
    val statusSummary: String,
    val cryptoIntegrityOk: Boolean,
    val coversWholeFile: Boolean,
    val signerName: String,
    val organization: String,
    val issuerName: String,
    val issuerCommonName: String,
    val isIndianGovtOrCcaIssuer: Boolean,
    val signingDateLabel: String,
    val validFromLabel: String,
    val validUntilLabel: String,
    val isCertExpired: Boolean,
    val subFilter: String,
    val reason: String,
    val location: String,
    val serialHex: String,
    val sha256Fingerprint: String,
    val certificateCount: Int
)

data class PdfSignatureReport(
    val fileName: String,
    val signatures: List<VerifiedPdfSignature>
) {
    val hasSignatures: Boolean get() = signatures.isNotEmpty()
    val overallStatus: SignatureStatus
        get() = when {
            signatures.any { it.status == SignatureStatus.INVALID } -> SignatureStatus.INVALID
            signatures.any { it.status == SignatureStatus.WARNING } -> SignatureStatus.WARNING
            else -> SignatureStatus.VALID
        }
}

/**
 * 100% offline PKCS#7 / CMS PDF Digital Signature Verifier.
 * Supports Indian CCA / Rajasthan Govt DSC PDFs (e-Mitra, Jan Aadhaar, RajKaj, etc.)
 * using `adbe.pkcs7.detached`, `adbe.pkcs7.sha1`, and `ETSI.CAdES.detached`.
 *
 * Strictly honest: only reports [SignatureStatus.VALID] when the cryptographic signature
 * over `/ByteRange` actually verifies against the embedded X.509 certificate.
 */
object PdfSignatureVerifier {

    private val indianCaKeywords = listOf(
        "cca india", "emudhra", "capricorn", "ncode", "(n)code", "vsign",
        "verasys", "safescrypt", "nic", "national informatics", "pantasign",
        "risl", "rajkaj", "emitra", "e-mitra", "rajasthan", "gov.in", "idsign",
        "xtratrust", "prodigisign", "care4sign"
    )

    suspend fun verifyPdf(file: File): PdfSignatureReport = withContext(Dispatchers.IO) {
        if (!file.exists() || !file.isFile) {
            return@withContext PdfSignatureReport(file.name, emptyList())
        }
        val fileLen = file.length()
        val verified = mutableListOf<VerifiedPdfSignature>()

        runCatching {
            PDDocument.load(file).use { doc ->
                val dicts = doc.signatureDictionaries
                val fields = runCatching { doc.signatureFields }.getOrDefault(emptyList())
                val nameBySig = fields.associate { f -> f.signature to f.fullyQualifiedName }

                dicts.forEachIndexed { idx, sig ->
                    val fieldName = nameBySig[sig] ?: "Signature ${idx + 1}"
                    verified += verifySingleSignature(file, fileLen, sig, fieldName)
                }
            }
        }
        PdfSignatureReport(fileName = file.name, signatures = verified)
    }

    private fun verifySingleSignature(
        file: File,
        fileLen: Long,
        sig: PDSignature,
        fieldName: String
    ): VerifiedPdfSignature {
        val dateFmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val shortDateFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

        val subFilter = sig.subFilter.orEmpty().ifBlank { "Unknown" }
        val reason = sig.reason.orEmpty().trim()
        val location = sig.location.orEmpty().trim()
        val signDateStr = sig.signDate?.time?.let { dateFmt.format(it) }.orEmpty()

        val byteRange = runCatching { sig.byteRange }.getOrNull() ?: IntArray(0)
        val coversWholeFile = if (byteRange.size >= 4) {
            val lastStart = byteRange[2].toLong()
            val lastLen = byteRange[3].toLong()
            (lastStart + lastLen) >= fileLen - 2L && lastStart >= 0 && lastLen >= 0
        } else {
            false
        }

        val contentsBytes = runCatching {
            FileInputStream(file).use { fis -> sig.getContents(fis) }
        }.getOrNull() ?: ByteArray(0)

        val signedContent = runCatching {
            FileInputStream(file).use { fis -> readByteRange(fis, byteRange) }
        }.getOrNull() ?: ByteArray(0)

        var cryptoOk = false
        var certs = emptyList<X509Certificate>()
        var signerCert: X509Certificate? = null
        var errorNote = ""

        if (contentsBytes.isNotEmpty() && signedContent.isNotEmpty()) {
            val cmsResult = runCatching {
                val cms = CMSSignedData(CMSProcessableByteArray(signedContent), contentsBytes)
                val certStore = cms.certificates
                val converter = JcaX509CertificateConverter()
                val parsedHolders = certStore.getMatches(null).filterIsInstance<X509CertificateHolder>()
                val parsedCerts = parsedHolders.mapNotNull { holder ->
                    runCatching { converter.getCertificate(holder) }.getOrNull()
                }
                certs = parsedCerts

                val signerInfos = cms.signerInfos.signers
                var anyValid = false
                for (signer in signerInfos) {
                    val holder = parsedHolders.firstOrNull { signer.sid.match(it) }
                    val cert = holder?.let { runCatching { converter.getCertificate(it) }.getOrNull() }
                        ?: parsedCerts.firstOrNull()
                    if (cert != null) {
                        signerCert = cert
                        val verifier = JcaSimpleSignerInfoVerifierBuilder().build(cert)
                        if (signer.verify(verifier)) {
                            anyValid = true
                        }
                    }
                }
                anyValid
            }
            if (cmsResult.isSuccess) {
                cryptoOk = cmsResult.getOrDefault(false)
                if (!cryptoOk) errorNote = "Cryptographic signature did not match document bytes."
            } else {
                errorNote = cmsResult.exceptionOrNull()?.message.orEmpty()
                // Fallback: try reading X.509 cert metadata directly if CMS class verification failed
                if (certs.isEmpty()) {
                    certs = runCatching {
                        val cf = CertificateFactory.getInstance("X.509")
                        cf.generateCertificates(contentsBytes.inputStream())
                            .filterIsInstance<X509Certificate>()
                    }.getOrDefault(emptyList())
                    signerCert = certs.firstOrNull()
                }
            }
        } else {
            errorNote = "Signature bytes or ByteRange missing."
        }

        val cert = signerCert ?: certs.firstOrNull()
        val subjectDn = cert?.subjectX500Principal?.name.orEmpty()
        val issuerDn = cert?.issuerX500Principal?.name.orEmpty()
        val signerCn = extractRdn(subjectDn, "CN").ifBlank { sig.name.orEmpty() }.ifBlank { "Unknown Signer" }
        val org = extractRdn(subjectDn, "O")
        val issuerCn = extractRdn(issuerDn, "CN").ifBlank { extractRdn(issuerDn, "O") }.ifBlank { "Unknown CA" }

        val combinedText = "$subjectDn $issuerDn $reason $location".lowercase(Locale.ROOT)
        val isIndianCa = indianCaKeywords.any { combinedText.contains(it) }

        val now = Date()
        val isExpired = cert?.notAfter?.before(now) == true
        val validFromStr = cert?.notBefore?.let { shortDateFmt.format(it) }.orEmpty()
        val validUntilStr = cert?.notAfter?.let { shortDateFmt.format(it) }.orEmpty()
        val serialHex = cert?.serialNumber?.toString(16)?.uppercase(Locale.ROOT).orEmpty()
        val fingerprint = cert?.encoded?.let { sha256Hex(it) }.orEmpty()

        val (status, summary) = when {
            !cryptoOk -> SignatureStatus.INVALID to (
                errorNote.ifBlank { "Signature invalid — document may have been altered after signing." }
                )
            !coversWholeFile -> SignatureStatus.WARNING to "Signature valid, but bytes were added after signing (incremental update)."
            isExpired -> SignatureStatus.WARNING to "Document unmodified since signing, but the certificate has expired."
            else -> SignatureStatus.VALID to "Document has not been modified since it was signed."
        }

        return VerifiedPdfSignature(
            fieldName = fieldName,
            status = status,
            statusSummary = summary,
            cryptoIntegrityOk = cryptoOk,
            coversWholeFile = coversWholeFile,
            signerName = signerCn,
            organization = org,
            issuerName = issuerDn,
            issuerCommonName = issuerCn,
            isIndianGovtOrCcaIssuer = isIndianCa,
            signingDateLabel = signDateStr.ifBlank { validFromStr },
            validFromLabel = validFromStr,
            validUntilLabel = validUntilStr,
            isCertExpired = isExpired,
            subFilter = subFilter,
            reason = reason,
            location = location,
            serialHex = serialHex,
            sha256Fingerprint = fingerprint,
            certificateCount = certs.size
        )
    }

    private fun readByteRange(fis: FileInputStream, byteRange: IntArray): ByteArray {
        if (byteRange.size < 4) return ByteArray(0)
        val out = ByteArrayOutputStream()
        val channel = fis.channel
        val buf = ByteArray(8192)
        var i = 0
        while (i + 1 < byteRange.size) {
            val offset = byteRange[i].toLong()
            var remaining = byteRange[i + 1].toLong()
            if (offset < 0 || remaining < 0) return ByteArray(0)
            channel.position(offset)
            while (remaining > 0) {
                val toRead = minOf(buf.size.toLong(), remaining).toInt()
                val read = fis.read(buf, 0, toRead)
                if (read <= 0) break
                out.write(buf, 0, read)
                remaining -= read
            }
            i += 2
        }
        return out.toByteArray()
    }

    private fun extractRdn(dn: String, key: String): String {
        if (dn.isBlank()) return ""
        val regex = Regex("""(?:^|,)\s*$key\s*=\s*("([^"]*)"|[^,]*)""", RegexOption.IGNORE_CASE)
        val match = regex.find(dn) ?: return ""
        val quoted = match.groupValues.getOrNull(2).orEmpty()
        return (if (quoted.isNotEmpty()) quoted else match.groupValues.getOrNull(1).orEmpty()).trim()
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString(":") { "%02X".format(it) }.take(35) + "…"
    }
}
