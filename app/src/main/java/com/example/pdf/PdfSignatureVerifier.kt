package com.example.pdf

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.PDSignature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bouncycastle.asn1.ASN1UTCTime
import org.bouncycastle.asn1.ASN1GeneralizedTime
import org.bouncycastle.asn1.cms.Attribute
import org.bouncycastle.asn1.cms.CMSAttributes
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
import java.security.interfaces.DSAPublicKey
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SignatureStatus {
    /** Cryptographic CMS/PKCS#7 digest & signature match the covered /ByteRange and cover the full file. */
    VALID,
    /** Signature math passes, but bytes were appended after signing, or cert is expired / self-signed. */
    WARNING,
    /** Cryptographic check failed or /Contents / /ByteRange are corrupted — possible tampering. */
    INVALID
}

data class CertificateChainEntry(
    val role: String,
    val commonName: String,
    val organization: String,
    val issuerCommonName: String,
    val validFromLabel: String,
    val validUntilLabel: String,
    val isExpired: Boolean,
    val serialHex: String,
    val sha256Fingerprint: String,
    val signatureAlgorithm: String,
    val keySpec: String
)

data class VerifiedPdfSignature(
    val fieldName: String,
    val status: SignatureStatus,
    val statusSummary: String,
    val cryptoIntegrityOk: Boolean,
    val coversWholeFile: Boolean,
    val appendedBytesAfterSign: Long,
    val signerName: String,
    val organization: String,
    val issuerName: String,
    val issuerCommonName: String,
    val detectedAuthority: String,
    val isIndianGovtOrCcaIssuer: Boolean,
    val isSelfSigned: Boolean,
    val signingDateLabel: String,
    val signingDateSource: String,
    val validFromLabel: String,
    val validUntilLabel: String,
    val isCertExpired: Boolean,
    val isCertNotYetValid: Boolean,
    val wasValidAtSigningTime: Boolean? = null,
    val subFilter: String,
    val reason: String,
    val location: String,
    val contactInfo: String,
    val signatureAlgorithm: String,
    val keySpec: String,
    val serialHex: String,
    val sha256Fingerprint: String,
    val certificateCount: Int,
    val chain: List<CertificateChainEntry>,
    val errorDetail: String
) {
    /** Compact fingerprint for display (first 11 byte pairs). */
    val shortFingerprint: String
        get() = if (sha256Fingerprint.length > 35) sha256Fingerprint.take(35) + "…" else sha256Fingerprint
}

data class PdfSignatureReport(
    val fileName: String,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val signatures: List<VerifiedPdfSignature>
) {
    val hasSignatures: Boolean get() = signatures.isNotEmpty()
    val overallStatus: SignatureStatus
        get() = when {
            signatures.any { it.status == SignatureStatus.INVALID } -> SignatureStatus.INVALID
            signatures.any { it.status == SignatureStatus.WARNING } -> SignatureStatus.WARNING
            else -> SignatureStatus.VALID
        }

    fun toShareableSummary(): String = buildString {
        appendLine("PDF Monk — Digital Signature Verification Report")
        appendLine("File: $fileName")
        appendLine("Pages: $pageCount")
        appendLine("Overall Status: ${when (overallStatus) {
            SignatureStatus.VALID -> "VALID (Unmodified)"
            SignatureStatus.WARNING -> "NEEDS REVIEW"
            SignatureStatus.INVALID -> "INVALID / ALTERED"
        }}")
        appendLine("Signatures Found: ${signatures.size}")
        signatures.forEachIndexed { i, sig ->
            appendLine()
            appendLine("— Signature #${i + 1}: ${sig.fieldName} —")
            appendLine("Status: ${sig.status.name} — ${sig.statusSummary}")
            appendLine("Signer: ${sig.signerName}")
            if (sig.organization.isNotBlank()) appendLine("Organization: ${sig.organization}")
            appendLine("Issued By: ${sig.issuerCommonName}")
            if (sig.detectedAuthority.isNotBlank()) appendLine("Authority: ${sig.detectedAuthority}")
            appendLine("Signed On: ${sig.signingDateLabel}")
            if (sig.validFromLabel.isNotBlank() && sig.validUntilLabel.isNotBlank()) {
                appendLine("Certificate Validity: ${sig.validFromLabel} to ${sig.validUntilLabel}${if (sig.isCertExpired) " (EXPIRED)" else ""}")
            }
            if (sig.reason.isNotBlank()) appendLine("Reason: ${sig.reason}")
            if (sig.location.isNotBlank()) appendLine("Location: ${sig.location}")
            appendLine("Crypto Integrity: ${if (sig.cryptoIntegrityOk) "Verified" else "Failed"}")
            appendLine("File Coverage: ${if (sig.coversWholeFile) "Full document (0 bytes added)" else "Partial (${sig.appendedBytesAfterSign} bytes added after signing)"}")
            appendLine("Standard: ${sig.subFilter}")
            if (sig.signatureAlgorithm.isNotBlank()) appendLine("Algorithm: ${sig.signatureAlgorithm} (${sig.keySpec})")
            if (sig.serialHex.isNotBlank()) appendLine("Serial: ${sig.serialHex}")
            if (sig.sha256Fingerprint.isNotBlank()) appendLine("SHA-256: ${sig.sha256Fingerprint}")
        }
        appendLine()
        appendLine("Verified offline on-device using PKCS#7 / CMS math.")
    }
}

/**
 * 100% offline PKCS#7 / CMS PDF Digital Signature Verifier.
 * Built for Indian CCA & Rajasthan Govt DSC PDFs (e-Mitra, Jan Aadhaar, RajKaj,
 * eMudhra, Capricorn, (n)Code, VSign, NIC, SafeScrypt, Verasys, PantaSign, XtraTrust, etc.)
 * using `adbe.pkcs7.detached`, `adbe.pkcs7.sha1`, and `ETSI.CAdES.detached`.
 *
 * Strictly honest: only reports [SignatureStatus.VALID] when the cryptographic signature
 * over `/ByteRange` actually verifies against the embedded X.509 certificate,
 * covers the whole file, and the certificate is within its validity window.
 */
object PdfSignatureVerifier {

    private data class AuthorityRule(val keywords: List<String>, val label: String)

    private val portalRules = listOf(
        AuthorityRule(listOf("emitra", "e-mitra"), "e-Mitra · Rajasthan"),
        AuthorityRule(listOf("jan aadhaar", "janaadhaar", "jan-aadhaar"), "Jan Aadhaar · Rajasthan"),
        AuthorityRule(listOf("rajkaj"), "RajKaj · Rajasthan"),
        AuthorityRule(listOf("raj esign", "rajesign", "esign"), "Raj eSign · Rajasthan"),
        AuthorityRule(listOf("risl"), "RISL · Govt of Rajasthan"),
        AuthorityRule(listOf("digilocker"), "DigiLocker · India"),
        AuthorityRule(listOf("uidai", "aadhaar"), "UIDAI · Aadhaar")
    )

    private val ccaRules = listOf(
        AuthorityRule(listOf("doit&c", "doitc"), "DoIT&C-GoR · Govt of Rajasthan"),
        AuthorityRule(listOf("emudhra"), "eMudhra · CCA India"),
        AuthorityRule(listOf("capricorn"), "Capricorn · CCA India"),
        AuthorityRule(listOf("(n)code", "ncode"), "(n)Code Solutions · CCA India"),
        AuthorityRule(listOf("vsign"), "VSign · CCA India"),
        AuthorityRule(listOf("verasys"), "Verasys · CCA India"),
        AuthorityRule(listOf("safescrypt"), "SafeScrypt · CCA India"),
        AuthorityRule(listOf("pantasign"), "PantaSign · CCA India"),
        AuthorityRule(listOf("xtratrust"), "XtraTrust · CCA India"),
        AuthorityRule(listOf("idsign"), "IDSign · CCA India"),
        AuthorityRule(listOf("prodigisign"), "ProDigiSign · CCA India"),
        AuthorityRule(listOf("care4sign"), "Care4Sign · CCA India"),
        AuthorityRule(listOf("national informatics", "nicca", " nic "), "NIC · Govt of India"),
        AuthorityRule(listOf("cca india"), "CCA India"),
        AuthorityRule(listOf("rajasthan"), "Govt of Rajasthan"),
        AuthorityRule(listOf("gov.in"), "Govt of India")
    )

    suspend fun verifyPdf(file: File): PdfSignatureReport = withContext(Dispatchers.IO) {
        if (!file.exists() || !file.isFile) {
            return@withContext PdfSignatureReport(file.name, 0L, 0, emptyList())
        }
        val fileLen = file.length()
        val verified = mutableListOf<VerifiedPdfSignature>()
        var pageCount = 0

        runCatching {
            PDDocument.load(file).use { doc ->
                pageCount = doc.numberOfPages
                val dicts = doc.signatureDictionaries
                val fields = runCatching { doc.signatureFields }.getOrDefault(emptyList())
                val nameBySig = fields.associate { f -> f.signature to f.fullyQualifiedName }

                dicts.forEachIndexed { idx, sig ->
                    val fieldName = nameBySig[sig] ?: "Signature ${idx + 1}"
                    verified += verifySingleSignature(file, fileLen, sig, fieldName)
                }
            }
        }
        PdfSignatureReport(
            fileName = file.name,
            fileSizeBytes = fileLen,
            pageCount = pageCount,
            signatures = verified
        )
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
        val contactInfo = sig.contactInfo.orEmpty().trim()

        var signDateSource = "PDF metadata"
        var signingDate: Date? = sig.signDate?.time

        val byteRange = runCatching { sig.byteRange }.getOrNull() ?: IntArray(0)
        val coveredEnd = if (byteRange.size >= 4) {
            byteRange[2].toLong() + byteRange[3].toLong()
        } else {
            0L
        }
        val appendedBytes = (fileLen - coveredEnd).coerceAtLeast(0L)
        val coversWholeFile = if (byteRange.size >= 4) {
            byteRange[2] >= 0 && byteRange[3] >= 0 && appendedBytes <= 2L
        } else {
            false
        }

        val rawContentsBytes = runCatching {
            FileInputStream(file).use { fis -> sig.getContents(fis) }
        }.getOrNull() ?: ByteArray(0)
        // Strip trailing 0x00 padding sometimes appended by older e-Mitra / NIC signers
        val contentsBytes = trimTrailingZeros(rawContentsBytes)

        val signedContent = runCatching {
            FileInputStream(file).use { fis -> readByteRange(fis, byteRange) }
        }.getOrNull() ?: ByteArray(0)

        var cryptoOk = false
        var certs = emptyList<X509Certificate>()
        var signerCert: X509Certificate? = null
        var errorNote = ""

        if (contentsBytes.isNotEmpty() && signedContent.isNotEmpty()) {
            val cmsResult = runCatching {
                val cms = if (subFilter.equals("adbe.pkcs7.sha1", ignoreCase = true)) {
                    val sha1Digest = MessageDigest.getInstance("SHA-1").digest(signedContent)
                    CMSSignedData(CMSProcessableByteArray(sha1Digest), contentsBytes)
                } else {
                    CMSSignedData(CMSProcessableByteArray(signedContent), contentsBytes)
                }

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
                    if (signingDate == null) {
                        extractCmsSigningTime(signer.signedAttributes?.get(CMSAttributes.signingTime))?.let {
                            signingDate = it
                            signDateSource = "CMS timestamp"
                        }
                    }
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
                if (!cryptoOk) errorNote = "Cryptographic signature did not match the covered PDF bytes."
            } else {
                errorNote = cmsResult.exceptionOrNull()?.message.orEmpty()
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
            errorNote = "Signature bytes or /ByteRange are missing."
        }

        val cert = signerCert ?: certs.firstOrNull()
        val subjectDn = cert?.subjectX500Principal?.name.orEmpty()
        val issuerDn = cert?.issuerX500Principal?.name.orEmpty()
        val signerCn = extractRdn(subjectDn, "CN").ifBlank { sig.name.orEmpty() }.ifBlank { "Unknown Signer" }
        val org = extractRdn(subjectDn, "O")
        val issuerCn = extractRdn(issuerDn, "CN").ifBlank { extractRdn(issuerDn, "O") }.ifBlank { "Unknown CA" }
        val isSelfSigned = cert != null && subjectDn.isNotBlank() && subjectDn == issuerDn

        val combinedText = " $subjectDn $issuerDn $reason $location ${sig.name.orEmpty()} ".lowercase(Locale.ROOT)
        val portalMatch = portalRules.firstOrNull { rule -> rule.keywords.any { combinedText.contains(it) } }?.label
        val ccaMatch = ccaRules.firstOrNull { rule -> rule.keywords.any { combinedText.contains(it) } }?.label
        val detectedAuthority = when {
            portalMatch != null && ccaMatch != null && !portalMatch.equals(ccaMatch, ignoreCase = true) ->
                "$portalMatch · $ccaMatch"
            portalMatch != null -> portalMatch
            ccaMatch != null -> ccaMatch
            else -> ""
        }
        val isIndianCa = portalMatch != null || ccaMatch != null

        val now = Date()
        val isExpired = cert?.notAfter?.before(now) == true
        val isNotYetValid = cert?.notBefore?.after(now) == true
        val wasValidAtSigning: Boolean? = if (cert != null && signingDate != null) {
            !signingDate!!.before(cert.notBefore) && !signingDate!!.after(cert.notAfter)
        } else null
        val validFromStr = cert?.notBefore?.let { shortDateFmt.format(it) }.orEmpty()
        val validUntilStr = cert?.notAfter?.let { shortDateFmt.format(it) }.orEmpty()
        val serialHex = cert?.serialNumber?.toString(16)?.uppercase(Locale.ROOT).orEmpty()
        val fingerprint = cert?.encoded?.let { sha256FullHex(it) }.orEmpty()
        val sigAlgo = cert?.sigAlgName.orEmpty()
        val keySpec = describeKeySpec(cert)

        val signingDateLabel = signingDate?.let { dateFmt.format(it) } ?: "Not specified"
        if (signingDate == null) signDateSource = ""

        val orderedChain = buildCertificateChain(certs, cert, shortDateFmt, now)

        val (status, summary) = when {
            !cryptoOk -> SignatureStatus.INVALID to (
                errorNote.ifBlank { "Signature invalid — document may have been altered after signing." }
                )
            !coversWholeFile -> SignatureStatus.WARNING to
                "Signature math passed, but $appendedBytes bytes were appended after signing."
            isExpired && wasValidAtSigning == true -> SignatureStatus.WARNING to
                "Valid when signed on $signingDateLabel. Certificate expired later on $validUntilStr."
            isExpired -> SignatureStatus.WARNING to
                "Document unmodified since signing, but the signer certificate expired on $validUntilStr."
            isNotYetValid -> SignatureStatus.WARNING to
                "Document unmodified since signing, but certificate is not valid until $validFromStr."
            isSelfSigned -> SignatureStatus.WARNING to
                "Document unmodified, but signed with a self-signed certificate (not issued by a CA)."
            else -> SignatureStatus.VALID to
                "Cryptographic signature matches the full document. No alterations detected."
        }

        return VerifiedPdfSignature(
            fieldName = fieldName,
            status = status,
            statusSummary = summary,
            cryptoIntegrityOk = cryptoOk,
            coversWholeFile = coversWholeFile,
            appendedBytesAfterSign = appendedBytes,
            signerName = signerCn,
            organization = org,
            issuerName = issuerDn,
            issuerCommonName = issuerCn,
            detectedAuthority = detectedAuthority,
            isIndianGovtOrCcaIssuer = isIndianCa,
            isSelfSigned = isSelfSigned,
            signingDateLabel = signingDateLabel,
            signingDateSource = signDateSource,
            validFromLabel = validFromStr,
            validUntilLabel = validUntilStr,
            isCertExpired = isExpired,
            isCertNotYetValid = isNotYetValid,
            wasValidAtSigningTime = wasValidAtSigning,
            subFilter = subFilter,
            reason = reason,
            location = location,
            contactInfo = contactInfo,
            signatureAlgorithm = sigAlgo,
            keySpec = keySpec,
            serialHex = serialHex,
            sha256Fingerprint = fingerprint,
            certificateCount = certs.size,
            chain = orderedChain,
            errorDetail = errorNote
        )
    }

    private fun buildCertificateChain(
        allCerts: List<X509Certificate>,
        signerCert: X509Certificate?,
        dateFmt: SimpleDateFormat,
        now: Date
    ): List<CertificateChainEntry> {
        if (allCerts.isEmpty()) return emptyList()
        val ordered = mutableListOf<X509Certificate>()
        var current = signerCert ?: allCerts.first()
        val visited = mutableSetOf<String>()
        while (visited.add(current.subjectX500Principal.name + current.serialNumber)) {
            ordered += current
            val issuerName = current.issuerX500Principal.name
            if (issuerName == current.subjectX500Principal.name) break
            val next = allCerts.firstOrNull {
                it.subjectX500Principal.name == issuerName &&
                    !visited.contains(it.subjectX500Principal.name + it.serialNumber)
            } ?: break
            current = next
        }
        // Include any extra unlinked certificates embedded in the CMS bag
        allCerts.forEach { c ->
            if (visited.add(c.subjectX500Principal.name + c.serialNumber)) {
                ordered += c
            }
        }
        return ordered.mapIndexed { idx, c ->
            val subj = c.subjectX500Principal.name
            val iss = c.issuerX500Principal.name
            val isSelf = subj == iss
            val role = when {
                idx == 0 && isSelf -> "Self-Signed Signer"
                idx == 0 -> "Signer Certificate"
                isSelf -> "Root CA"
                else -> "Intermediate CA"
            }
            CertificateChainEntry(
                role = role,
                commonName = extractRdn(subj, "CN").ifBlank { extractRdn(subj, "O") }.ifBlank { "Certificate #${idx + 1}" },
                organization = extractRdn(subj, "O"),
                issuerCommonName = extractRdn(iss, "CN").ifBlank { extractRdn(iss, "O") }.ifBlank { "Unknown CA" },
                validFromLabel = dateFmt.format(c.notBefore),
                validUntilLabel = dateFmt.format(c.notAfter),
                isExpired = c.notAfter.before(now),
                serialHex = c.serialNumber.toString(16).uppercase(Locale.ROOT),
                sha256Fingerprint = sha256FullHex(c.encoded),
                signatureAlgorithm = c.sigAlgName.orEmpty(),
                keySpec = describeKeySpec(c)
            )
        }
    }

    private fun extractCmsSigningTime(attr: Attribute?): Date? {
        if (attr == null || attr.attrValues.size() == 0) return null
        val raw = attr.attrValues.getObjectAt(0)
        return runCatching {
            when (raw) {
                is ASN1UTCTime -> raw.date
                is ASN1GeneralizedTime -> raw.date
                else -> null
            }
        }.getOrNull()
    }

    private fun describeKeySpec(cert: X509Certificate?): String {
        val pk = cert?.publicKey ?: return ""
        return when (pk) {
            is RSAPublicKey -> "RSA ${pk.modulus.bitLength()}-bit"
            is ECPublicKey -> "ECDSA ${pk.params.order.bitLength()}-bit"
            is DSAPublicKey -> "DSA ${pk.params.p.bitLength()}-bit"
            else -> pk.algorithm.orEmpty()
        }
    }

    private fun trimTrailingZeros(bytes: ByteArray): ByteArray {
        var end = bytes.size
        while (end > 0 && bytes[end - 1].toInt() == 0) {
            end--
        }
        return if (end == bytes.size) bytes else bytes.copyOf(end)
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

    private fun sha256FullHex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString(":") { "%02X".format(it) }
    }
}
