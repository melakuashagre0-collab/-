package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.DecimalFormat

object PdfHelper {

    fun getBooksDir(context: Context): File {
        val dir = File(context.filesDir, "books")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Extracts the genuine display file name from content URI
     */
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
        if (result == null) {
            val path = uri.path
            val cut = path?.lastIndexOf('/') ?: -1
            if (cut != -1) {
                result = path?.substring(cut + 1)
            }
        }
        return result ?: "textbook.pdf"
    }

    fun getFileSizeBytes(context: Context, uri: Uri): Long {
        var size: Long = 0
        if (uri.scheme == "file") {
            try {
                uri.path?.let { p ->
                    val f = File(p)
                    if (f.exists()) size = f.length()
                }
            } catch (_: Exception) {}
        }
        if (size <= 0 && uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIndex != -1) {
                            size = cursor.getLong(sizeIndex)
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        if (size <= 0) {
            try {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    size = pfd.statSize
                }
            } catch (_: Exception) {}
        }
        return size
    }

    /**
     * Estimates or queries the real file size from URI
     */
    fun getFileSizeFormatted(context: Context, uri: Uri): String {
        val size = getFileSizeBytes(context, uri)
        return if (size > 0) formatFileSize(size) else "PDF ፋይል"
    }

    /**
     * Copies a user-picked PDF from content Uri to app's internal storage.
     * Verifies positive byte count to ensure real PDF data is preserved.
     */
    @Throws(IOException::class)
    fun copyUriToAppStorage(context: Context, uri: Uri, targetFileName: String): Pair<String, String> {
        val booksDir = getBooksDir(context)
        val safeName = targetFileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destinationFile = File(booksDir, safeName)

        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("የተመረጠውን ፋይል መክፈት አልተቻለም")

        inputStream.use { input ->
            FileOutputStream(destinationFile).use { output ->
                input.copyTo(output)
                output.flush()
            }
        }

        if (!destinationFile.exists() || destinationFile.length() == 0L) {
            throw IOException("የተመረጠው PDF ፋይል ባዶ ነው ወይም አልተቀዳም")
        }

        val sizeFormatted = formatFileSize(destinationFile.length())
        return Pair(destinationFile.absolutePath, sizeFormatted)
    }

    fun formatFileSize(sizeInBytes: Long): String {
        if (sizeInBytes <= 0) return "0 B"
        val kb = sizeInBytes / 1024.0
        val mb = kb / 1024.0
        val df = DecimalFormat("#.#")
        return when {
            mb >= 1.0 -> "${df.format(mb)} MB"
            kb >= 1.0 -> "${df.format(kb)} KB"
            else -> "$sizeInBytes B"
        }
    }

    /**
     * Opens the PDF in system's PDF viewer app using FileProvider
     */
    fun openPdfWithSystemViewer(context: Context, filePath: String, bookTitle: String) {
        val file = File(filePath)
        if (!file.exists()) {
            Toast.makeText(context, "የመጽሐፉ ፋይል አልተገኘም!", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, file)

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "በየትኛው መተግበሪያ ይከፈት?"))
        } catch (e: Exception) {
            Toast.makeText(context, "ፋይሉን ለመክፈት ተስማሚ የPDF መተግበሪያ አልተገኘም", Toast.LENGTH_LONG).show()
        }
    }
}
