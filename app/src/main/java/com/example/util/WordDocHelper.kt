package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class ProcessedWordDoc(
    val backupFilePath: String,
    val fileName: String,
    val fileSizeFormatted: String,
    val base64Payload: String
)

object WordDocHelper {

    private const val TAG = "WordDocHelper"
    const val MAX_WORD_SIZE_BYTES = 15L * 1024L * 1024L // 15 MB

    val WORD_MIME_TYPES = arrayOf(
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    )

    fun getAnnouncementDocsDir(context: Context): File {
        val dir = File(context.filesDir, "announcement_docs")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun getFileName(context: Context, uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1) {
                            result = cursor.getString(nameIndex)
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        if (result.isNullOrBlank()) {
            val path = uri.path
            val cut = path?.lastIndexOf('/') ?: -1
            if (cut != -1 && path != null) {
                result = path.substring(cut + 1)
            }
        }
        val cleaned = result?.trim()?.takeIf { it.isNotBlank() } ?: return "document.docx"
        val lower = cleaned.lowercase()
        return if (lower.endsWith(".doc") || lower.endsWith(".docx")) {
            cleaned
        } else {
            val mime = try {
                context.contentResolver.getType(uri)?.lowercase()
            } catch (_: Exception) {
                null
            }
            if (mime == "application/msword") "$cleaned.doc" else "$cleaned.docx"
        }
    }

    fun isWordDocument(context: Context, uri: Uri): Boolean {
        val mime = try {
            context.contentResolver.getType(uri)?.lowercase()
        } catch (_: Exception) {
            null
        }
        if (mime != null && WORD_MIME_TYPES.any { it.equals(mime, ignoreCase = true) }) {
            return true
        }
        val name = getRawFileName(context, uri)?.lowercase() ?: ""
        return name.endsWith(".doc") || name.endsWith(".docx")
    }

    private fun getRawFileName(context: Context, uri: Uri): String? {
        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx != -1) {
                            val n = cursor.getString(idx)
                            if (!n.isNullOrBlank()) return n
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        val path = uri.path
        val cut = path?.lastIndexOf('/') ?: -1
        return if (cut != -1 && path != null) path.substring(cut + 1) else path
    }

    fun getExtension(fileName: String?): String {
        val lower = fileName?.trim()?.lowercase() ?: return "docx"
        return if (lower.endsWith(".doc") && !lower.endsWith(".docx")) "doc" else "docx"
    }

    fun getExtensionLabel(fileName: String?): String {
        return if (getExtension(fileName) == "doc") "DOC" else "DOCX"
    }

    fun getMimeTypeForFileName(fileName: String?): String {
        return if (getExtension(fileName) == "doc") {
            "application/msword"
        } else {
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        }
    }

    fun buildSafeDownloadFileName(annId: String, originalFileName: String?): String {
        val ext = getExtension(originalFileName)
        val rawBase = (originalFileName ?: "document")
            .substringBeforeLast('.')
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "document" }
        return "ann_doc_${annId.take(8)}_${rawBase}.$ext"
    }

    fun getFileSizeFormatted(context: Context, uri: Uri): String {
        val size = PdfHelper.getFileSizeBytes(context, uri)
        return if (size > 0) PdfHelper.formatFileSize(size) else "Word ፋይል"
    }

    /**
     * Reads a picked .doc or .docx URI safely using bounded streaming to avoid OOM on low-RAM phones,
     * writes a backup copy into app internal filesDir, and returns Base64 cloud payload + file metadata.
     */
    fun processAndSaveWordDoc(context: Context, uri: Uri, annId: String): ProcessedWordDoc? {
        return try {
            val reportedSize = PdfHelper.getFileSizeBytes(context, uri)
            if (reportedSize > MAX_WORD_SIZE_BYTES) {
                Log.w(TAG, "Word file exceeds 15MB limit: $reportedSize")
                return null
            }

            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val byteOut = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var totalBytes = 0L

            inputStream.use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    totalBytes += read
                    if (totalBytes > MAX_WORD_SIZE_BYTES) {
                        Log.w(TAG, "Word stream exceeded 15MB limit while reading")
                        return null
                    }
                    byteOut.write(buffer, 0, read)
                }
            }

            val bytes = byteOut.toByteArray()
            if (bytes.isEmpty()) return null

            val fileName = getFileName(context, uri)
            val ext = getExtension(fileName)
            val mime = getMimeTypeForFileName(fileName)
            val sizeFormatted = PdfHelper.formatFileSize(bytes.size.toLong())

            val docsDir = getAnnouncementDocsDir(context)
            val backupFile = File(docsDir, "ann_doc_backup_${annId}.$ext")
            FileOutputStream(backupFile).use { out ->
                out.write(bytes)
                out.flush()
            }

            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val dataUri = "data:$mime;base64,$base64"
            UiPerformanceUtils.markFileExists(backupFile.absolutePath, true)

            ProcessedWordDoc(
                backupFilePath = backupFile.absolutePath,
                fileName = fileName,
                fileSizeFormatted = sizeFormatted,
                base64Payload = dataUri
            )
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "OutOfMemoryError processing Word doc", e)
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error processing Word doc", e)
            null
        }
    }

    fun decodeBase64ToBytes(dataUri: String?): ByteArray? {
        if (dataUri.isNullOrBlank()) return null
        return try {
            val cleanBase64 = if (dataUri.contains(",")) {
                dataUri.substringAfter(",")
            } else {
                dataUri
            }
            Base64.decode(cleanBase64, Base64.DEFAULT)
        } catch (e: Exception) {
            Log.e(TAG, "Error decoding Word base64", e)
            null
        }
    }

    /**
     * Opens the downloaded .doc / .docx file via Android FileProvider + Intent.createChooser ("Open with")
     * so students can open it in any installed Word / WPS Office / Google Docs app on their phone.
     */
    fun openWordWithChooser(
        context: Context,
        filePath: String,
        displayFileName: String? = null
    ): Boolean {
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) {
            Toast.makeText(
                context,
                "የWord ፋይሉ አልተገኘም! እባክዎ መጀመሪያ Download ያድርጉ።",
                Toast.LENGTH_SHORT
            ).show()
            return false
        }

        return try {
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, file)
            val mimeType = getMimeTypeForFileName(displayFileName ?: file.name)

            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooserTitle = if (!displayFileName.isNullOrBlank()) {
                "Open with — $displayFileName"
            } else {
                "በየትኛው መተግበሪያ ይከፈት? (Open with)"
            }
            val chooser = Intent.createChooser(viewIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "ይህን Word ፋይል ለመክፈት Word፣ WPS Office ወይም Google Docs መተግበሪያ ያስፈልጋል።",
                Toast.LENGTH_LONG
            ).show()
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error launching Open with chooser for Word doc", e)
            Toast.makeText(
                context,
                "ፋይሉን መክፈት አልተቻለም። እባክዎ የWord መክፈቻ መተግበሪያ መኖሩን ያረጋግጡ።",
                Toast.LENGTH_LONG
            ).show()
            false
        }
    }
}
