package com.example.security

import com.example.data.local.AnnotationDao
import com.example.data.local.PdfAnnotationEntity
import com.example.data.local.VaultEntity
import com.example.data.repository.PdfVaultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class MonkArchiveEntry(
    val zipPath: String,
    val fileName: String,
    val folderName: String,
    val actionTag: String,
    val isFavorite: Boolean,
    val isEncrypted: Boolean,
    val pageCount: Int,
    val annotations: List<MonkArchiveAnnotation> = emptyList()
)

@Serializable
data class MonkArchiveAnnotation(
    val pageIndex: Int,
    val kind: String,
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float,
    val selectedText: String = "",
    val noteText: String = "",
    val colorArgb: Int = 0xFFFFD54F.toInt()
)

@Serializable
data class MonkArchiveManifest(
    val formatVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val protectedFolders: List<String> = emptyList(),
    val entries: List<MonkArchiveEntry> = emptyList()
)

data class ArchiveExportSummary(
    val docCount: Int,
    val annotationCount: Int,
    val archiveSizeBytes: Long
)

data class ArchiveRestoreSummary(
    val restoredDocs: Int,
    val restoredAnnotations: Int,
    val foldersTouched: Int
)

object MonkVaultArchiveManager {

    private val MAGIC_HEADER = "MONKVAULT1".toByteArray(Charsets.US_ASCII)
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
    }
    private val secureRandom = SecureRandom()

    suspend fun exportEncryptedArchive(
        docs: List<VaultEntity>,
        annotations: List<PdfAnnotationEntity>,
        protectedFolders: Set<String>,
        password: String,
        outputStream: OutputStream
    ): ArchiveExportSummary = withContext(Dispatchers.IO) {
        require(password.length >= 4) { "Passphrase must be at least 4 characters." }
        require(docs.isNotEmpty()) { "No documents in Vault to archive." }

        val annotationsByDoc = annotations.groupBy { it.documentId }
        val manifestEntries = mutableListOf<MonkArchiveEntry>()
        val zipOutBaos = ByteArrayOutputStream()
        var exportedAnnots = 0

        ZipOutputStream(zipOutBaos).use { zos ->
            docs.forEachIndexed { idx, doc ->
                val srcFile = File(doc.filePath)
                if (!srcFile.exists() || !srcFile.isFile) return@forEachIndexed
                val safeName = doc.fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val zipPath = "files/${idx}_$safeName"
                zos.putNextEntry(ZipEntry(zipPath))
                srcFile.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()

                val docAnnots = annotationsByDoc[doc.id].orEmpty().map { a ->
                    MonkArchiveAnnotation(
                        pageIndex = a.pageIndex,
                        kind = a.kind,
                        normLeft = a.normLeft,
                        normTop = a.normTop,
                        normRight = a.normRight,
                        normBottom = a.normBottom,
                        selectedText = a.selectedText,
                        noteText = a.noteText,
                        colorArgb = a.colorArgb
                    )
                }
                exportedAnnots += docAnnots.size
                manifestEntries += MonkArchiveEntry(
                    zipPath = zipPath,
                    fileName = doc.fileName,
                    folderName = doc.folderName,
                    actionTag = doc.actionTag,
                    isFavorite = doc.isFavorite,
                    isEncrypted = doc.isEncrypted,
                    pageCount = doc.pageCount,
                    annotations = docAnnots
                )
            }

            val manifest = MonkArchiveManifest(
                protectedFolders = protectedFolders.sorted(),
                entries = manifestEntries
            )
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(json.encodeToString(MonkArchiveManifest.serializer(), manifest).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        val encryptedBlob = encryptBytes(zipOutBaos.toByteArray(), password)
        outputStream.write(encryptedBlob)
        outputStream.flush()

        ArchiveExportSummary(
            docCount = manifestEntries.size,
            annotationCount = exportedAnnots,
            archiveSizeBytes = encryptedBlob.size.toLong()
        )
    }

    suspend fun importEncryptedArchive(
        inputStream: InputStream,
        password: String,
        repository: PdfVaultRepository,
        annotationDao: AnnotationDao,
        onFolderRestored: suspend (folder: String, isProtected: Boolean) -> Unit = { _, _ -> }
    ): ArchiveRestoreSummary = withContext(Dispatchers.IO) {
        require(password.length >= 4) { "Enter the archive passphrase." }
        val rawBlob = inputStream.readBytes()
        val zipBytes = decryptBytes(rawBlob, password)

        val entriesPayload = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    entriesPayload[entry.name] = zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val manifestBytes = entriesPayload["manifest.json"]
            ?: throw IllegalStateException("Corrupt archive: manifest missing.")
        val manifest = json.decodeFromString(MonkArchiveManifest.serializer(), manifestBytes.toString(Charsets.UTF_8))

        val protectedSet = manifest.protectedFolders.toSet()
        var restoredDocs = 0
        var restoredAnnotations = 0
        val foldersTouched = LinkedHashSet<String>()

        manifest.entries.forEach { item ->
            val pdfBytes = entriesPayload[item.zipPath] ?: return@forEach
            val folder = repository.normalizeFolderName(item.folderName)
            foldersTouched.add(folder)
            onFolderRestored(folder, protectedSet.any { it.equals(folder, ignoreCase = true) })

            val baseName = item.fileName.substringBeforeLast('.')
            val destFile = repository.createVaultFile(baseName, "pdf", folder)
            destFile.writeBytes(pdfBytes)

            val saved = repository.registerOutputPdf(
                file = destFile,
                actionTag = item.actionTag.ifBlank { "Restored" },
                isEncrypted = item.isEncrypted,
                folderName = folder,
                isFavorite = item.isFavorite
            )
            restoredDocs++

            item.annotations.forEach { ann ->
                annotationDao.insert(
                    PdfAnnotationEntity(
                        documentId = saved.id,
                        pageIndex = ann.pageIndex,
                        kind = ann.kind,
                        normLeft = ann.normLeft,
                        normTop = ann.normTop,
                        normRight = ann.normRight,
                        normBottom = ann.normBottom,
                        selectedText = ann.selectedText,
                        noteText = ann.noteText,
                        colorArgb = ann.colorArgb
                    )
                )
                restoredAnnotations++
            }
        }

        ArchiveRestoreSummary(
            restoredDocs = restoredDocs,
            restoredAnnotations = restoredAnnotations,
            foldersTouched = foldersTouched.size
        )
    }

    fun encryptBytes(plain: ByteArray, password: String): ByteArray {
        val salt = ByteArray(SALT_LEN).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { secureRandom.nextBytes(it) }
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherText = cipher.doFinal(plain)

        return ByteArrayOutputStream().apply {
            write(MAGIC_HEADER)
            write(salt)
            write(iv)
            write(cipherText)
        }.toByteArray()
    }

    fun decryptBytes(blob: ByteArray, password: String): ByteArray {
        val minSize = MAGIC_HEADER.size + SALT_LEN + IV_LEN + 16
        require(blob.size >= minSize) { "Invalid .monkvault archive file." }
        val header = blob.copyOfRange(0, MAGIC_HEADER.size)
        require(header.contentEquals(MAGIC_HEADER)) { "Unsupported archive header (expected MONKVAULT1)." }

        val saltStart = MAGIC_HEADER.size
        val ivStart = saltStart + SALT_LEN
        val cipherStart = ivStart + IV_LEN
        val salt = blob.copyOfRange(saltStart, ivStart)
        val iv = blob.copyOfRange(ivStart, cipherStart)
        val cipherText = blob.copyOfRange(cipherStart, blob.size)

        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return try {
            cipher.doFinal(cipherText)
        } catch (e: Exception) {
            throw IllegalArgumentException("Incorrect archive passphrase or corrupted file.", e)
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val encoded = factory.generateSecret(spec).encoded
        return SecretKeySpec(encoded, "AES")
    }
}
