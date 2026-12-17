package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.room.withTransaction
import com.example.data.local.AcademicArchiveHelper
import com.example.data.local.OfficialRulesData
import com.example.data.local.SchoolDao
import com.example.data.local.SchoolDatabase
import com.example.data.local.TeacherAuthHelper
import com.example.data.model.AnnouncementEntity
import com.example.data.model.HomeroomArchiveSheetEntity
import com.example.data.model.SchoolRuleEntity
import com.example.data.model.StudentEntity
import com.example.data.model.StudentResultEntity
import com.example.data.model.SubjectGradeSheetEntity
import com.example.data.model.SubjectTeacherEntity
import com.example.data.model.TeacherSectionCodeEntity
import com.example.data.model.TextbookEntity
import com.example.data.model.UsefulLinkEntity
import com.example.util.PdfHelper
import com.example.notification.NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

data class RemoteTextbook(
    val id: String,
    val title: String,
    val subject: String,
    val grade: String,
    val fileName: String,
    val fileSizeFormatted: String,
    val chunkCount: Int = 0,
    val pdfBase64: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class SyncResult(
    val success: Boolean,
    val studentCount: Int = 0,
    val announcementCount: Int = 0,
    val ruleCount: Int = 0,
    val textbookCount: Int = 0,
    val usefulLinkCount: Int = 0,
    val message: String = ""
)

object SupabaseSyncService {

    private const val TAG = "SupabaseSync"
    private const val BASE_URL = "https://txuofjmtktoujoqaatmd.supabase.co/rest/v1"
    private const val API_KEY = "sb_publishable_2dkvxyM4rEapThNCu39Sag_DcC1hf4R"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    @Volatile
    internal var baseUrlOverride: String? = null

    private fun apiUrl(path: String): String = "${baseUrlOverride ?: BASE_URL}$path"

    private data class RemoteFetchOutcome<T>(
        val data: T,
        val reachedServer: Boolean
    )

    // Fast client for metadata sync (prevents refresh lag)
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    // Dedicated client for downloading/uploading larger payloads without timing out
    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val SAMPLE_BOOK_IDS = setOf(
        "book-9-math", "book-9-phys", "book-9-bio", "book-9-eng",
        "book-10-chem", "book-10-math", "book-10-phys",
        "book-11-phys", "book-11-chem", "book-11-math",
        "book-12-math", "book-12-phys", "book-12-eng"
    )

    fun isSampleBookId(id: String): Boolean {
        return SAMPLE_BOOK_IDS.contains(id) || id.contains("sample", ignoreCase = true)
    }

    fun isNetworkAvailable(context: Context?): Boolean {
        if (context == null) return true
        return try {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val activeNetwork = cm.activeNetwork ?: return false
            val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    private fun logTransientIssue(operation: String, error: Exception) {
        if (error is CancellationException) throw error
        Log.w(TAG, "$operation: ${error::class.java.simpleName} - ${error.message}")
    }

    // 1. Fetch remote students by query filter (paginates automatically if >= 1000 rows)
    suspend fun fetchRemoteStudentsByQuery(queryFilter: String): List<StudentEntity> =
        fetchRemoteStudentsByQueryInternal(queryFilter).data

    private suspend fun fetchRemoteStudentsByQueryInternal(queryFilter: String): RemoteFetchOutcome<List<StudentEntity>> =
        withContext(Dispatchers.IO) {
            val pageSize = 1000
            var offset = 0
            val collected = linkedMapOf<String, StudentEntity>()

            try {
                while (true) {
                    val request = Request.Builder()
                        .url(apiUrl("/students?$queryFilter&select=*&limit=$pageSize&offset=$offset&order=section.asc,name.asc"))
                        .header("apikey", API_KEY)
                        .header("Authorization", "Bearer $API_KEY")
                        .get()
                        .build()

                    val pageCount = client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@withContext RemoteFetchOutcome(emptyList(), false)
                        val body = response.body?.string()?.trimStart() ?: return@withContext RemoteFetchOutcome(emptyList(), false)
                        if (!body.startsWith("[")) return@withContext RemoteFetchOutcome(emptyList(), false)
                        val jsonArray = JSONArray(body)
                        val count = jsonArray.length()
                        for (i in 0 until count) {
                            val obj = jsonArray.getJSONObject(i)
                            val rawId = obj.optString("id").trim()
                            val rawName = obj.optString("name").trim()
                            val rawGrade = obj.optString("grade").trim()
                            val rawSection = obj.optString("section").trim().uppercase()
                            if (rawName.isNotBlank() && rawGrade.isNotBlank()) {
                                val resolvedId = rawId.ifBlank { UUID.randomUUID().toString() }
                                collected[resolvedId] = StudentEntity(
                                    id = resolvedId,
                                    name = rawName,
                                    grade = rawGrade,
                                    section = rawSection.ifBlank { "A" },
                                    createdAt = System.currentTimeMillis()
                                )
                            }
                        }
                        count
                    }
                    if (pageCount < pageSize) break
                    offset += pageSize
                }
                RemoteFetchOutcome(collected.values.toList(), true)
            } catch (e: Exception) {
                logTransientIssue("Error fetching students for query $queryFilter", e)
                RemoteFetchOutcome(emptyList(), false)
            }
        }

    // 1.1 Fetch all students from remote Supabase concurrently per grade (ensures zero row truncations)
    suspend fun fetchRemoteStudents(): List<StudentEntity> = coroutineScope {
        val grades = listOf("9", "10", "11", "12")
        val gradeTasks = grades.map { g ->
            async(Dispatchers.IO) { fetchRemoteStudentsByQuery("grade=eq.$g") }
        }
        gradeTasks.awaitAll().flatten()
    }

    private suspend fun fetchRemoteStudentsByGradesInternal(): Map<String, RemoteFetchOutcome<List<StudentEntity>>> =
        coroutineScope {
            val grades = listOf("9", "10", "11", "12")
            grades.map { g ->
                g to async(Dispatchers.IO) { fetchRemoteStudentsByQueryInternal("grade=eq.$g") }
            }.associate { (g, deferred) -> g to deferred.await() }
        }

    data class ParsedAnnouncementPayload(
        val cleanText: String,
        val imageUrl: String?,
        val voiceUrl: String?,
        val voiceDurationSec: Int,
        val wordDocUrl: String? = null,
        val wordFileName: String? = null,
        val wordFileSize: String? = null
    )

    fun parseAnnouncementPayload(id: String, rawText: String): ParsedAnnouncementPayload {
        val lines = rawText.split("\n")
        val cleanLines = mutableListOf<String>()
        var imageUrl: String? = null
        var voiceUrl: String? = null
        var voiceDurationSec = 0
        var wordDocUrl: String? = null
        var wordFileName: String? = null
        var wordFileSize: String? = null

        for (line in lines) {
            when {
                line == "[IMG_REF]" -> {
                    imageUrl = "CHUNKED_IMG:$id"
                }
                line.startsWith("[IMG]") -> {
                    val v = line.removePrefix("[IMG]").trim()
                    if (v.isNotBlank()) imageUrl = v
                }
                line.startsWith("[VOICE_REF:") && line.endsWith("]") -> {
                    val durStr = line.removePrefix("[VOICE_REF:").removeSuffix("]").trim()
                    voiceDurationSec = durStr.toIntOrNull() ?: 0
                    voiceUrl = "CHUNKED_VOICE:$id"
                }
                line.startsWith("[VOICE:") && line.contains("]") -> {
                    val headerEnd = line.indexOf(']')
                    val durStr = line.substring(7, headerEnd).trim()
                    voiceDurationSec = durStr.toIntOrNull() ?: 0
                    val v = line.substring(headerEnd + 1).trim()
                    if (v.isNotBlank()) voiceUrl = v
                }
                line.startsWith("[WORD_REF:") && line.endsWith("]") -> {
                    val jsonBody = line.removePrefix("[WORD_REF:").removeSuffix("]").trim()
                    wordDocUrl = "CHUNKED_WORD:$id"
                    try {
                        val obj = JSONObject(jsonBody)
                        wordFileName = obj.optString("name").takeIf { it.isNotBlank() } ?: "document.docx"
                        wordFileSize = obj.optString("size").takeIf { it.isNotBlank() }
                    } catch (_: Exception) {
                        wordFileName = "document.docx"
                    }
                }
                else -> cleanLines.add(line)
            }
        }

        // Handle legacy single-line inline [IMG] if present without newline
        var cleanText = cleanLines.joinToString("\n").trim()
        if (imageUrl == null && cleanText.contains("[IMG]")) {
            val idx = cleanText.indexOf("[IMG]")
            val inlineImg = cleanText.substring(idx + 5).trim()
            if (inlineImg.isNotBlank()) imageUrl = inlineImg
            cleanText = cleanText.substring(0, idx).trim()
        }

        return ParsedAnnouncementPayload(
            cleanText = cleanText,
            imageUrl = imageUrl,
            voiceUrl = voiceUrl,
            voiceDurationSec = voiceDurationSec,
            wordDocUrl = wordDocUrl,
            wordFileName = wordFileName,
            wordFileSize = wordFileSize
        )
    }

    // 2. Fetch all announcements from remote Supabase (excluding textbook payloads, chunks & useful links)
    suspend fun fetchRemoteAnnouncements(): List<AnnouncementEntity> =
        fetchRemoteAnnouncementsInternal().data

    private suspend fun fetchRemoteAnnouncementsInternal(): RemoteFetchOutcome<List<AnnouncementEntity>> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(apiUrl("/announcements?section=not.in.(TEXTBOOK,TEXTBOOK_CHUNK,TEXTBOOK_PAYLOAD,USEFUL_LINK,ANN_MEDIA_CHUNK,CLASS_RESULTS,TEACHER_AUTH,SUBJECT_TEACHER_AUTH,ARCHIVE_SUBJECT_SHEET,ARCHIVE_HOMEROOM_SHEET)&select=*&order=created_at.desc"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .get()
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val body = response.body?.string()?.trimStart() ?: return@withContext RemoteFetchOutcome(emptyList(), false)
                    if (!body.startsWith("[")) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val jsonArray = JSONArray(body)
                    val list = mutableListOf<AnnouncementEntity>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val id = obj.optString("id")
                        val rawText = obj.optString("text")
                        val parsed = parseAnnouncementPayload(id, rawText)

                        list.add(
                            AnnouncementEntity(
                                id = id,
                                title = obj.optString("title"),
                                text = parsed.cleanText,
                                imageUrl = parsed.imageUrl,
                                voiceUrl = parsed.voiceUrl,
                                voiceDurationSec = parsed.voiceDurationSec,
                                wordDocUrl = parsed.wordDocUrl,
                                wordFileName = parsed.wordFileName,
                                wordFileSize = parsed.wordFileSize,
                                targetGrade = obj.optString("target", "all"),
                                targetSection = obj.optString("section", "all"),
                                createdAt = System.currentTimeMillis(),
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                    RemoteFetchOutcome(list, true)
                }
            } catch (e: Exception) {
                logTransientIssue("Error fetching announcements", e)
                RemoteFetchOutcome(emptyList(), false)
            }
        }

    // 2.0.1 Fetch chunked photo or voice binary from Supabase with real streaming progress
    suspend fun fetchRemoteAnnouncementMedia(
        targetKey: String,
        onProgress: ((current: Int, total: Int) -> Unit)? = null
    ): String? = withContext(Dispatchers.IO) {
        try {
            val chunkUrl = apiUrl("/announcements?section=eq.ANN_MEDIA_CHUNK&target=eq.$targetKey&select=id,text&order=id.asc")
            val request = Request.Builder()
                .url(chunkUrl)
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .get()
                .build()

            val bodyString = downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val respBody = response.body ?: return@use null
                val contentLength = respBody.contentLength()
                val source = respBody.source()
                val buffer = java.io.ByteArrayOutputStream()
                val chunkBuf = ByteArray(4096)
                var totalBytesRead = 0L
                val inputStream = source.inputStream()
                while (true) {
                    val read = inputStream.read(chunkBuf)
                    if (read == -1) break
                    buffer.write(chunkBuf, 0, read)
                    totalBytesRead += read
                    if (contentLength > 0L) {
                        val pct = ((totalBytesRead * 70L) / contentLength).toInt().coerceIn(5, 75)
                        onProgress?.invoke(pct, 100)
                    } else {
                        val approxPct = (5 + (totalBytesRead / 4096L).toInt() * 3).coerceIn(5, 70)
                        onProgress?.invoke(approxPct, 100)
                    }
                }
                buffer.toString("UTF-8")
            } ?: return@withContext null

            val trimmed = bodyString.trimStart()
            if (!trimmed.startsWith("[")) return@withContext null
            val array = JSONArray(trimmed)
            val total = array.length()
            if (total <= 0) return@withContext null

            val sb = StringBuilder()
            for (i in 0 until total) {
                sb.append(array.getJSONObject(i).optString("text"))
                val assemblePct = (75 + ((i + 1) * 15) / total).coerceIn(76, 90)
                onProgress?.invoke(assemblePct, 100)
            }
            sb.toString().takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            logTransientIssue("Error fetching remote announcement media for $targetKey", e)
            null
        }
    }

    // 2.1 Fetch all remote textbooks uploaded to Supabase (Lightweight metadata - takes ~50ms!)
    suspend fun fetchRemoteTextbooks(): List<RemoteTextbook> =
        fetchRemoteTextbooksInternal().data

    private suspend fun fetchRemoteTextbooksInternal(): RemoteFetchOutcome<List<RemoteTextbook>> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(apiUrl("/announcements?section=eq.TEXTBOOK&select=id,title,text,target,section,created_at&order=created_at.desc"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .get()
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val body = response.body?.string()?.trimStart() ?: return@withContext RemoteFetchOutcome(emptyList(), false)
                    if (!body.startsWith("[")) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val jsonArray = JSONArray(body)
                    val list = mutableListOf<RemoteTextbook>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val id = obj.optString("id")
                        // Do not load any sample or placeholder textbooks
                        if (isSampleBookId(id)) continue
                        val rawText = obj.optString("text")
                        var title = obj.optString("title").removePrefix("[TEXTBOOK] ").trim()
                        var subject = "General"
                        var grade = obj.optString("target").removePrefix("TEXTBOOK_").trim()
                        var fileName = "$id.pdf"
                        var fileSizeFormatted = "5.0 MB"
                        var chunkCount = 0
                        var pdfBase64: String? = null

                        try {
                            val payload = JSONObject(rawText)
                            if (payload.has("title")) title = payload.optString("title", title)
                            if (payload.has("subject")) subject = payload.optString("subject", subject)
                            if (payload.has("grade")) grade = payload.optString("grade", grade)
                            if (payload.has("fileName")) fileName = payload.optString("fileName", fileName)
                            if (payload.has("fileSizeFormatted")) fileSizeFormatted = payload.optString("fileSizeFormatted", fileSizeFormatted)
                            if (payload.has("chunkCount")) chunkCount = payload.optInt("chunkCount", 0)
                            if (payload.has("pdfBase64")) pdfBase64 = payload.optString("pdfBase64", null)
                        } catch (_: Exception) {}

                        list.add(
                            RemoteTextbook(
                                id = id,
                                title = title,
                                subject = subject,
                                grade = if (grade.isNotEmpty()) grade else "9",
                                fileName = fileName,
                                fileSizeFormatted = fileSizeFormatted,
                                chunkCount = chunkCount,
                                pdfBase64 = pdfBase64,
                                createdAt = System.currentTimeMillis()
                            )
                        )
                    }
                    RemoteFetchOutcome(list, true)
                }
            } catch (e: Exception) {
                logTransientIssue("Error fetching remote textbooks", e)
                RemoteFetchOutcome(emptyList(), false)
            }
        }

    // 2.2 Fetch textbook PDF binary (Reassembles chunks or legacy payload without timing out)
    suspend fun fetchRemoteTextbookPdf(
        id: String,
        onProgress: ((current: Int, total: Int) -> Unit)? = null
    ): String? = withContext(Dispatchers.IO) {
        try {
            // First: Check if chunks exist for this textbook
            val chunkUrl = apiUrl("/announcements?section=eq.TEXTBOOK_CHUNK&target=eq.$id&select=id,text&order=id.asc")
            val chunkRequest = Request.Builder()
                .url(chunkUrl)
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .get()
                .build()

            val chunksBody = downloadClient.newCall(chunkRequest).execute().use { response ->
                if (response.isSuccessful) response.body?.string() else null
            }

            val trimmedChunks = chunksBody?.trimStart()
            if (!trimmedChunks.isNullOrEmpty() && trimmedChunks.startsWith("[")) {
                val array = JSONArray(trimmedChunks)
                val total = array.length()
                if (total > 0) {
                    val sb = StringBuilder()
                    for (i in 0 until total) {
                        val obj = array.getJSONObject(i)
                        sb.append(obj.optString("text"))
                        onProgress?.invoke(i + 1, total)
                    }
                    val fullData = sb.toString()
                    if (fullData.isNotEmpty()) {
                        return@withContext fullData
                    }
                }
            }

            // Fallback: Check direct single announcement or payload record
            val legacyRequest = Request.Builder()
                .url(apiUrl("/announcements?id=eq.$id&select=text"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .get()
                .build()

            downloadClient.newCall(legacyRequest).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string()?.trimStart() ?: return@use null
                if (!body.startsWith("[")) return@use null
                val array = JSONArray(body)
                if (array.length() > 0) {
                    val rawText = array.getJSONObject(0).optString("text")
                    try {
                        val payload = JSONObject(rawText)
                        return@use payload.optString("pdfBase64", null)
                    } catch (_: Exception) {
                        return@use rawText
                    }
                }
                null
            }
        } catch (e: Exception) {
            logTransientIssue("Error fetching remote textbook PDF", e)
            null
        }
    }

    // 3. Fetch all rules from remote Supabase
    suspend fun fetchRemoteRules(): List<SchoolRuleEntity> =
        fetchRemoteRulesInternal().data

    private suspend fun fetchRemoteRulesInternal(): RemoteFetchOutcome<List<SchoolRuleEntity>> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(apiUrl("/rules?select=*&order=created_at.asc"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .get()
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val body = response.body?.string()?.trimStart() ?: return@withContext RemoteFetchOutcome(emptyList(), false)
                    if (!body.startsWith("[")) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val jsonArray = JSONArray(body)
                    val list = mutableListOf<SchoolRuleEntity>()
                    val baseTime = System.currentTimeMillis()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        list.add(
                            SchoolRuleEntity(
                                id = obj.optString("id"),
                                title = obj.optString("title"),
                                text = obj.optString("text"),
                                createdAt = baseTime + (i * 1000L)
                            )
                        )
                    }
                    RemoteFetchOutcome(list, true)
                }
            } catch (e: Exception) {
                logTransientIssue("Error fetching rules", e)
                RemoteFetchOutcome(emptyList(), false)
            }
        }

    // 4. Push student to Supabase
    suspend fun pushStudent(student: StudentEntity): Boolean = withContext(Dispatchers.IO) {
        val json = JSONObject().apply {
            put("id", student.id)
            put("name", student.name)
            put("grade", student.grade)
            put("section", student.section)
        }

        val request = Request.Builder()
            .url(apiUrl("/students"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .header("Prefer", "resolution=merge-duplicates")
            .post(json.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error pushing student", e)
            false
        }
    }

    // 5. Delete student from Supabase
    suspend fun deleteRemoteStudent(id: String): Boolean = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(apiUrl("/students?id=eq.$id"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .delete()
            .build()

        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error deleting student", e)
            false
        }
    }

    private fun deleteMediaChunksSync(targetKey: String) {
        try {
            val req = Request.Builder()
                .url(apiUrl("/announcements?section=eq.ANN_MEDIA_CHUNK&target=eq.$targetKey"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .delete()
                .build()
            client.newCall(req).execute().close()
        } catch (_: Exception) {}
    }

    // 6. Push announcement (with optional chunked photo & voice payload) to Supabase
    suspend fun pushAnnouncement(
        announcement: AnnouncementEntity,
        onProgress: ((progressPercent: Int) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val chunkSize = 28_000
            val imgData = announcement.imageUrl?.takeIf { it.isNotBlank() }
            val voiceData = announcement.voiceUrl?.takeIf { it.isNotBlank() }
            val wordData = announcement.wordDocUrl?.takeIf { it.isNotBlank() }

            val needsImgChunkUpload = imgData != null && !imgData.startsWith("CHUNKED_IMG:")
            val needsVoiceChunkUpload = voiceData != null && !voiceData.startsWith("CHUNKED_VOICE:")
            val needsWordChunkUpload = wordData != null && !wordData.startsWith("CHUNKED_WORD:")

            val imgChunks = if (needsImgChunkUpload) {
                imgData!!.chunked(chunkSize)
            } else emptyList()

            val voiceChunks = if (needsVoiceChunkUpload) {
                voiceData!!.chunked(chunkSize)
            } else emptyList()

            val wordChunks = if (needsWordChunkUpload) {
                wordData!!.chunked(chunkSize)
            } else emptyList()

            val totalUnits = (imgChunks.size + voiceChunks.size + wordChunks.size + 1).coerceAtLeast(1)
            var completedUnits = 0

            if (needsImgChunkUpload) {
                deleteMediaChunksSync("IMG_${announcement.id}")
                for ((i, chunk) in imgChunks.withIndex()) {
                    val chunkJson = JSONObject().apply {
                        put("id", "annimg_${announcement.id}_${String.format(Locale.US, "%03d", i)}")
                        put("title", "[ANN_IMG_$i]")
                        put("text", chunk)
                        put("target", "IMG_${announcement.id}")
                        put("section", "ANN_MEDIA_CHUNK")
                    }
                    val req = Request.Builder()
                        .url(apiUrl("/announcements"))
                        .header("apikey", API_KEY)
                        .header("Authorization", "Bearer $API_KEY")
                        .header("Prefer", "resolution=merge-duplicates")
                        .post(chunkJson.toString().toRequestBody(JSON_MEDIA_TYPE))
                        .build()
                    var ok = false
                    for (attempt in 1..2) {
                        ok = downloadClient.newCall(req).execute().use { it.isSuccessful }
                        if (ok) break
                    }
                    if (!ok) return@withContext false
                    completedUnits++
                    onProgress?.invoke(((completedUnits.toFloat() / totalUnits) * 85f + 10f).toInt().coerceIn(10, 95))
                }
            }

            if (needsVoiceChunkUpload) {
                deleteMediaChunksSync("VOICE_${announcement.id}")
                for ((i, chunk) in voiceChunks.withIndex()) {
                    val chunkJson = JSONObject().apply {
                        put("id", "annvoc_${announcement.id}_${String.format(Locale.US, "%03d", i)}")
                        put("title", "[ANN_VOC_$i]")
                        put("text", chunk)
                        put("target", "VOICE_${announcement.id}")
                        put("section", "ANN_MEDIA_CHUNK")
                    }
                    val req = Request.Builder()
                        .url(apiUrl("/announcements"))
                        .header("apikey", API_KEY)
                        .header("Authorization", "Bearer $API_KEY")
                        .header("Prefer", "resolution=merge-duplicates")
                        .post(chunkJson.toString().toRequestBody(JSON_MEDIA_TYPE))
                        .build()
                    var ok = false
                    for (attempt in 1..2) {
                        ok = downloadClient.newCall(req).execute().use { it.isSuccessful }
                        if (ok) break
                    }
                    if (!ok) return@withContext false
                    completedUnits++
                    onProgress?.invoke(((completedUnits.toFloat() / totalUnits) * 85f + 10f).toInt().coerceIn(10, 95))
                }
            }

            if (needsWordChunkUpload) {
                deleteMediaChunksSync("WORD_${announcement.id}")
                for ((i, chunk) in wordChunks.withIndex()) {
                    val chunkJson = JSONObject().apply {
                        put("id", "annwrd_${announcement.id}_${String.format(Locale.US, "%04d", i)}")
                        put("title", "[ANN_WORD_$i]")
                        put("text", chunk)
                        put("target", "WORD_${announcement.id}")
                        put("section", "ANN_MEDIA_CHUNK")
                    }
                    val req = Request.Builder()
                        .url(apiUrl("/announcements"))
                        .header("apikey", API_KEY)
                        .header("Authorization", "Bearer $API_KEY")
                        .header("Prefer", "resolution=merge-duplicates")
                        .post(chunkJson.toString().toRequestBody(JSON_MEDIA_TYPE))
                        .build()
                    var ok = false
                    for (attempt in 1..2) {
                        ok = downloadClient.newCall(req).execute().use { it.isSuccessful }
                        if (ok) break
                    }
                    if (!ok) return@withContext false
                    completedUnits++
                    onProgress?.invoke(((completedUnits.toFloat() / totalUnits) * 85f + 10f).toInt().coerceIn(10, 95))
                }
            }

            val payloadParts = mutableListOf<String>()
            if (announcement.text.isNotBlank()) {
                payloadParts.add(announcement.text.trim())
            }
            if (imgData != null) {
                payloadParts.add("[IMG_REF]")
            }
            if (voiceData != null) {
                payloadParts.add("[VOICE_REF:${announcement.voiceDurationSec}]")
            }
            if (wordData != null) {
                val wordMeta = JSONObject().apply {
                    put("name", announcement.wordFileName?.takeIf { it.isNotBlank() } ?: "document.docx")
                    put("size", announcement.wordFileSize?.takeIf { it.isNotBlank() } ?: "")
                }
                payloadParts.add("[WORD_REF:$wordMeta]")
            }

            val json = JSONObject().apply {
                put("id", announcement.id)
                put("title", announcement.title)
                put("text", payloadParts.joinToString("\n"))
                put("target", announcement.targetGrade)
                put("section", announcement.targetSection)
            }

            val request = Request.Builder()
                .url(apiUrl("/announcements"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .header("Prefer", "resolution=merge-duplicates")
                .post(json.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            val ok = client.newCall(request).execute().use { it.isSuccessful }
            if (ok) {
                onProgress?.invoke(100)
            }
            ok
        } catch (e: Exception) {
            logTransientIssue("Error pushing announcement", e)
            false
        }
    }

    // 7. Delete announcement and its media chunks from Supabase
    suspend fun deleteRemoteAnnouncement(id: String): Boolean = withContext(Dispatchers.IO) {
        deleteMediaChunksSync("IMG_$id")
        deleteMediaChunksSync("VOICE_$id")
        deleteMediaChunksSync("WORD_$id")
        val request = Request.Builder()
            .url(apiUrl("/announcements?id=eq.$id"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .delete()
            .build()

        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error deleting announcement", e)
            false
        }
    }

    // 7.1 Fetch useful links from Supabase
    suspend fun fetchRemoteUsefulLinks(): List<UsefulLinkEntity> =
        fetchRemoteUsefulLinksInternal().data

    private suspend fun fetchRemoteUsefulLinksInternal(): RemoteFetchOutcome<List<UsefulLinkEntity>> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(apiUrl("/announcements?section=eq.USEFUL_LINK&select=*&order=created_at.desc"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .get()
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val body = response.body?.string()?.trimStart() ?: return@withContext RemoteFetchOutcome(emptyList(), false)
                    if (!body.startsWith("[")) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val jsonArray = JSONArray(body)
                    val list = mutableListOf<UsefulLinkEntity>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val id = obj.optString("id")
                        val title = obj.optString("title")
                        val rawText = obj.optString("text")
                        var url = ""
                        var description = ""
                        var category = obj.optString("target", "አጠቃላይ")

                        try {
                            val payload = JSONObject(rawText)
                            url = payload.optString("url", "")
                            description = payload.optString("description", "")
                            if (payload.has("category")) {
                                category = payload.optString("category", category)
                            }
                        } catch (_: Exception) {
                            url = rawText
                        }

                        if (url.isNotBlank()) {
                            list.add(
                                UsefulLinkEntity(
                                    id = id,
                                    title = title,
                                    url = url,
                                    description = description,
                                    category = category,
                                    createdAt = System.currentTimeMillis()
                                )
                            )
                        }
                    }
                    RemoteFetchOutcome(list, true)
                }
            } catch (e: Exception) {
                logTransientIssue("Error fetching useful links", e)
                RemoteFetchOutcome(emptyList(), false)
            }
        }

    // 7.2 Push useful link to Supabase
    suspend fun pushUsefulLink(link: UsefulLinkEntity): Boolean = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("url", link.url)
            put("description", link.description)
            put("category", link.category)
        }

        val json = JSONObject().apply {
            put("id", link.id)
            put("title", link.title)
            put("text", payload.toString())
            put("target", link.category)
            put("section", "USEFUL_LINK")
        }

        val request = Request.Builder()
            .url(apiUrl("/announcements"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .header("Prefer", "resolution=merge-duplicates")
            .post(json.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error pushing useful link", e)
            false
        }
    }

    // 7.3 Delete useful link from Supabase
    suspend fun deleteRemoteUsefulLink(id: String): Boolean = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(apiUrl("/announcements?id=eq.$id"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .delete()
            .build()

        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error deleting useful link", e)
            false
        }
    }

    // 8. Push rule to Supabase
    suspend fun pushRule(rule: SchoolRuleEntity): Boolean = withContext(Dispatchers.IO) {
        val json = JSONObject().apply {
            put("id", rule.id)
            put("title", rule.title)
            put("text", rule.text)
        }

        val request = Request.Builder()
            .url(apiUrl("/rules"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .header("Prefer", "resolution=merge-duplicates")
            .post(json.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error pushing rule", e)
            false
        }
    }

    // 8.0.1 Delete rule from Supabase
    suspend fun deleteRemoteRule(id: String): Boolean = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(apiUrl("/rules?id=eq.$id"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .delete()
            .build()

        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error deleting rule", e)
            false
        }
    }

    // 8.1 Push textbook to Supabase with chunked payload (guarantees fast delivery without HTTP 500)
    suspend fun pushTextbook(
        textbook: TextbookEntity,
        pdfBase64: String? = null,
        onProgress: ((current: Int, total: Int) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val chunkSize = 450_000 // characters of Base64 (~330 KB per chunk)
            val totalChunks = if (!pdfBase64.isNullOrEmpty()) {
                (pdfBase64.length + chunkSize - 1) / chunkSize
            } else 0

            // 1. Push lightweight metadata (under 300 bytes, makes student refresh instant!)
            val payload = JSONObject().apply {
                put("id", textbook.id)
                put("title", textbook.title)
                put("subject", textbook.subject)
                put("grade", textbook.grade)
                put("fileName", textbook.fileName)
                put("fileSizeFormatted", textbook.fileSizeFormatted)
                put("chunkCount", totalChunks)
            }

            val json = JSONObject().apply {
                put("id", textbook.id)
                put("title", "[TEXTBOOK] ${textbook.title}")
                put("text", payload.toString())
                put("target", "TEXTBOOK_${textbook.grade}")
                put("section", "TEXTBOOK")
            }

            val request = Request.Builder()
                .url(apiUrl("/announcements"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .header("Prefer", "resolution=merge-duplicates")
                .post(json.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            val metaSuccess = client.newCall(request).execute().use { it.isSuccessful }
            if (!metaSuccess) return@withContext false

            // 2. Push chunks if PDF data is present (with retry and rollback on chunk failure)
            if (!pdfBase64.isNullOrEmpty() && totalChunks > 0) {
                for (i in 0 until totalChunks) {
                    val start = i * chunkSize
                    val end = minOf(start + chunkSize, pdfBase64.length)
                    val chunkData = pdfBase64.substring(start, end)
                    val chunkId = "chunk_${textbook.id}_${String.format(Locale.US, "%03d", i)}"

                    val chunkJson = JSONObject().apply {
                        put("id", chunkId)
                        put("title", "[CHUNK_$i] ${textbook.id}")
                        put("text", chunkData)
                        put("target", textbook.id)
                        put("section", "TEXTBOOK_CHUNK")
                    }

                    val chunkReq = Request.Builder()
                        .url(apiUrl("/announcements"))
                        .header("apikey", API_KEY)
                        .header("Authorization", "Bearer $API_KEY")
                        .header("Prefer", "resolution=merge-duplicates")
                        .post(chunkJson.toString().toRequestBody(JSON_MEDIA_TYPE))
                        .build()

                    var chunkOk = false
                    for (attempt in 1..2) {
                        chunkOk = downloadClient.newCall(chunkReq).execute().use { it.isSuccessful }
                        if (chunkOk) break
                    }
                    if (!chunkOk) {
                        deleteRemoteTextbook(textbook.id)
                        return@withContext false
                    }
                    onProgress?.invoke(i + 1, totalChunks)
                }
            }
            true
        } catch (e: Exception) {
            logTransientIssue("Error pushing textbook to Supabase", e)
            false
        }
    }

    // 8.2 Delete textbook and all its chunks from Supabase
    suspend fun deleteRemoteTextbook(id: String): Boolean = withContext(Dispatchers.IO) {
        var success = false
        // 1. Delete metadata record
        try {
            val requestAnn = Request.Builder()
                .url(apiUrl("/announcements?id=eq.$id"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .delete()
                .build()
            client.newCall(requestAnn).execute().use {
                if (it.isSuccessful) success = true
            }
        } catch (_: Exception) {}

        // 2. Delete all chunk records for this book
        try {
            val requestChunks = Request.Builder()
                .url(apiUrl("/announcements?section=eq.TEXTBOOK_CHUNK&target=eq.$id"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .delete()
                .build()
            client.newCall(requestChunks).execute().use {
                if (it.isSuccessful) success = true
            }
        } catch (_: Exception) {}

        success
    }

    // 8.3 Purge all sample / placeholder textbooks from Supabase Cloud
    suspend fun purgeSampleTextbooksFromCloud(): Boolean = withContext(Dispatchers.IO) {
        for (id in SAMPLE_BOOK_IDS) {
            deleteRemoteTextbook(id)
        }
        true
    }

    // 8.4 Homeroom Class Results Cloud Sync (CLASS_RESULTS)
    data class RemoteClassResultsSection(
        val grade: String,
        val section: String,
        val isPublished: Boolean,
        val updatedAt: Long,
        val rows: List<StudentResultEntity>
    )

    suspend fun pushSectionResults(
        grade: String,
        section: String,
        results: List<StudentResultEntity>,
        isPublished: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanGrade = grade.trim()
        val cleanSection = section.trim().uppercase()
        val updatedAt = System.currentTimeMillis()
        val rowArray = JSONArray()
        for (r in results) {
            val rowObj = JSONObject().apply {
                put("id", r.id)
                put("code", TeacherAuthHelper.normalizeCode(r.studentCode))
                put("name", r.studentName.trim())
                put("total", r.totalScore.trim())
                put("avg", r.averageScore.trim())
                put("rank", r.rank.trim())
                put("passed", r.passed)
            }
            rowArray.put(rowObj)
        }
        val payload = JSONObject().apply {
            put("grade", cleanGrade)
            put("section", cleanSection)
            put("isPublished", isPublished)
            put("updatedAt", updatedAt)
            put("rows", rowArray)
        }
        val json = JSONObject().apply {
            put("id", "res_${cleanGrade}_${cleanSection}")
            put("title", "[CLASS_RESULTS] Grade $cleanGrade - $cleanSection")
            put("text", payload.toString())
            put("target", "${cleanGrade}_${cleanSection}")
            put("section", "CLASS_RESULTS")
        }
        val request = Request.Builder()
            .url(apiUrl("/announcements"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .header("Prefer", "resolution=merge-duplicates")
            .post(json.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error pushing class results for $cleanGrade-$cleanSection", e)
            false
        }
    }

    suspend fun deleteRemoteSectionResults(grade: String, section: String): Boolean = withContext(Dispatchers.IO) {
        val cleanGrade = grade.trim()
        val cleanSection = section.trim().uppercase()
        val recordId = "res_${cleanGrade}_${cleanSection}"
        val request = Request.Builder()
            .url(apiUrl("/announcements?id=eq.$recordId"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .delete()
            .build()
        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error deleting class results $recordId", e)
            false
        }
    }

    suspend fun fetchRemoteClassResults(): List<RemoteClassResultsSection> =
        fetchRemoteClassResultsInternal().data

    private suspend fun fetchRemoteClassResultsInternal(): RemoteFetchOutcome<List<RemoteClassResultsSection>> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(apiUrl("/announcements?section=eq.CLASS_RESULTS&select=*"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .get()
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val body = response.body?.string()?.trimStart() ?: return@withContext RemoteFetchOutcome(emptyList(), false)
                    if (!body.startsWith("[")) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val arr = JSONArray(body)
                    val sections = mutableListOf<RemoteClassResultsSection>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val rawText = obj.optString("text")
                        try {
                            val payload = JSONObject(rawText)
                            val grade = payload.optString("grade").trim()
                            val section = payload.optString("section").trim().uppercase()
                            val isPublished = payload.optBoolean("isPublished", false)
                            val updatedAt = payload.optLong("updatedAt", System.currentTimeMillis())
                            val rowsArr = payload.optJSONArray("rows") ?: JSONArray()
                            val parsedRows = mutableListOf<StudentResultEntity>()
                            for (j in 0 until rowsArr.length()) {
                                val rObj = rowsArr.getJSONObject(j)
                                val code = TeacherAuthHelper.normalizeCode(rObj.optString("code"))
                                val name = rObj.optString("name").trim()
                                if (code.isNotBlank() && name.isNotBlank()) {
                                    parsedRows.add(
                                        StudentResultEntity(
                                            id = rObj.optString("id").ifBlank { "${grade}_${section}_${code}" },
                                            studentCode = code,
                                            studentName = name,
                                            grade = grade,
                                            section = section,
                                            totalScore = rObj.optString("total"),
                                            averageScore = rObj.optString("avg"),
                                            rank = rObj.optString("rank"),
                                            passed = rObj.optBoolean("passed", false),
                                            isPublished = isPublished,
                                            updatedAt = updatedAt
                                        )
                                    )
                                }
                            }
                            if (grade.isNotBlank() && section.isNotBlank()) {
                                sections.add(
                                    RemoteClassResultsSection(
                                        grade = grade,
                                        section = section,
                                        isPublished = isPublished,
                                        updatedAt = updatedAt,
                                        rows = parsedRows
                                    )
                                )
                            }
                        } catch (_: Exception) {}
                    }
                    RemoteFetchOutcome(sections, true)
                }
            } catch (e: Exception) {
                logTransientIssue("Error fetching class results", e)
                RemoteFetchOutcome(emptyList(), false)
            }
        }

    data class RemoteCodeLookupResult(
        val reachedServer: Boolean,
        val result: StudentResultEntity? = null
    )

    suspend fun lookupRemotePublishedResultByCode(rawCode: String): RemoteCodeLookupResult = withContext(Dispatchers.IO) {
        val targetCode = TeacherAuthHelper.normalizeCode(rawCode)
        if (targetCode.isBlank()) return@withContext RemoteCodeLookupResult(false, null)
        val outcome = fetchRemoteClassResultsInternal()
        if (!outcome.reachedServer) {
            return@withContext RemoteCodeLookupResult(false, null)
        }
        for (sec in outcome.data) {
            if (!sec.isPublished) continue
            val match = sec.rows.firstOrNull { TeacherAuthHelper.normalizeCode(it.studentCode) == targetCode }
            if (match != null) {
                return@withContext RemoteCodeLookupResult(true, match)
            }
        }
        RemoteCodeLookupResult(true, null)
    }

    // 8.5 Homeroom Teacher Access Codes Cloud Sync (TEACHER_AUTH)
    suspend fun pushTeacherSectionCode(codeEntity: TeacherSectionCodeEntity): Boolean = withContext(Dispatchers.IO) {
        val cleanGrade = codeEntity.grade.trim()
        val cleanSection = codeEntity.section.trim().uppercase()
        val payload = JSONObject().apply {
            put("grade", cleanGrade)
            put("section", cleanSection)
            put("code", codeEntity.accessCode.trim())
            put("updatedAt", codeEntity.updatedAt)
        }
        val encodedText = android.util.Base64.encodeToString(
            payload.toString().toByteArray(Charsets.UTF_8),
            android.util.Base64.NO_WRAP
        )
        val json = JSONObject().apply {
            put("id", "teacher_code_${cleanGrade}_${cleanSection}")
            put("title", "[TEACHER_AUTH] ${cleanGrade}_${cleanSection}")
            put("text", encodedText)
            put("target", "${cleanGrade}_${cleanSection}")
            put("section", "TEACHER_AUTH")
        }
        val request = Request.Builder()
            .url(apiUrl("/announcements"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .header("Prefer", "resolution=merge-duplicates")
            .post(json.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error pushing teacher auth code", e)
            false
        }
    }

    suspend fun fetchRemoteTeacherCodes(): List<TeacherSectionCodeEntity> =
        fetchRemoteTeacherCodesInternal().data

    private suspend fun fetchRemoteTeacherCodesInternal(): RemoteFetchOutcome<List<TeacherSectionCodeEntity>> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(apiUrl("/announcements?section=eq.TEACHER_AUTH&select=*"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .get()
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val body = response.body?.string()?.trimStart() ?: return@withContext RemoteFetchOutcome(emptyList(), false)
                    if (!body.startsWith("[")) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val arr = JSONArray(body)
                    val list = mutableListOf<TeacherSectionCodeEntity>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val rawText = obj.optString("text")
                        try {
                            val decoded = if (rawText.trimStart().startsWith("{")) {
                                rawText
                            } else {
                                String(android.util.Base64.decode(rawText, android.util.Base64.DEFAULT), Charsets.UTF_8)
                            }
                            val payload = JSONObject(decoded)
                            val grade = payload.optString("grade").trim()
                            val section = payload.optString("section").trim().uppercase()
                            val code = payload.optString("code").trim()
                            val updatedAt = payload.optLong("updatedAt", System.currentTimeMillis())
                            if (grade.isNotBlank() && section.isNotBlank() && code.isNotBlank()) {
                                list.add(
                                    TeacherSectionCodeEntity(
                                        id = TeacherAuthHelper.sectionKey(grade, section),
                                        grade = grade,
                                        section = section,
                                        accessCode = code,
                                        updatedAt = updatedAt
                                    )
                                )
                            }
                        } catch (_: Exception) {}
                    }
                    RemoteFetchOutcome(list, true)
                }
            } catch (e: Exception) {
                logTransientIssue("Error fetching teacher auth codes", e)
                RemoteFetchOutcome(emptyList(), false)
            }
        }

    // 8.6 Subject Teachers Roster Cloud Sync (SUBJECT_TEACHER_AUTH)
    suspend fun pushSubjectTeacher(teacher: SubjectTeacherEntity): Boolean = withContext(Dispatchers.IO) {
        val cleanName = teacher.teacherName.trim()
        val cleanCode = AcademicArchiveHelper.normalizeTeacherCode(teacher.accessCode)
        val payload = JSONObject().apply {
            put("id", teacher.id)
            put("name", cleanName)
            put("code", cleanCode)
            put("updatedAt", teacher.updatedAt)
        }
        val encodedText = android.util.Base64.encodeToString(
            payload.toString().toByteArray(Charsets.UTF_8),
            android.util.Base64.NO_WRAP
        )
        val json = JSONObject().apply {
            put("id", "sub_teacher_${teacher.id}")
            put("title", "[SUBJECT_TEACHER_AUTH] $cleanName")
            put("text", encodedText)
            put("target", teacher.id)
            put("section", "SUBJECT_TEACHER_AUTH")
        }
        val request = Request.Builder()
            .url(apiUrl("/announcements"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .header("Prefer", "resolution=merge-duplicates")
            .post(json.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error pushing subject teacher ${teacher.id}", e)
            false
        }
    }

    suspend fun deleteRemoteSubjectTeacher(teacherId: String): Boolean = withContext(Dispatchers.IO) {
        val recordId = "sub_teacher_$teacherId"
        val request = Request.Builder()
            .url(apiUrl("/announcements?id=eq.$recordId"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .delete()
            .build()
        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error deleting subject teacher $teacherId", e)
            false
        }
    }

    suspend fun fetchRemoteSubjectTeachers(): List<SubjectTeacherEntity> =
        fetchRemoteSubjectTeachersInternal().data

    private suspend fun fetchRemoteSubjectTeachersInternal(): RemoteFetchOutcome<List<SubjectTeacherEntity>> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(apiUrl("/announcements?section=eq.SUBJECT_TEACHER_AUTH&select=*"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .get()
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val body = response.body?.string()?.trimStart() ?: return@withContext RemoteFetchOutcome(emptyList(), false)
                    if (!body.startsWith("[")) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val arr = JSONArray(body)
                    val list = mutableListOf<SubjectTeacherEntity>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val rawText = obj.optString("text")
                        try {
                            val decoded = if (rawText.trimStart().startsWith("{")) {
                                rawText
                            } else {
                                String(android.util.Base64.decode(rawText, android.util.Base64.DEFAULT), Charsets.UTF_8)
                            }
                            val payload = JSONObject(decoded)
                            val id = payload.optString("id").trim()
                            val name = payload.optString("name").trim()
                            val code = AcademicArchiveHelper.normalizeTeacherCode(payload.optString("code"))
                            val updatedAt = payload.optLong("updatedAt", System.currentTimeMillis())
                            if (id.isNotBlank() && name.isNotBlank() && code.isNotBlank()) {
                                list.add(
                                    SubjectTeacherEntity(
                                        id = id,
                                        teacherName = name,
                                        accessCode = code,
                                        updatedAt = updatedAt
                                    )
                                )
                            }
                        } catch (_: Exception) {}
                    }
                    RemoteFetchOutcome(list, true)
                }
            } catch (e: Exception) {
                logTransientIssue("Error fetching subject teachers", e)
                RemoteFetchOutcome(emptyList(), false)
            }
        }

    // 8.7 Permanent Subject Teacher Grade Sheets Cloud Sync (ARCHIVE_SUBJECT_SHEET)
    suspend fun pushSubjectGradeSheet(sheet: SubjectGradeSheetEntity): Boolean = withContext(Dispatchers.IO) {
        val cleanSemester = AcademicArchiveHelper.normalizeSemester(sheet.semester)
        val payload = JSONObject().apply {
            put("id", sheet.id)
            put("year", sheet.academicYear.trim())
            put("semester", cleanSemester)
            put("grade", sheet.grade.trim())
            put("section", sheet.section.trim().uppercase())
            put("subject", sheet.subjectName.trim())
            put("teacherId", sheet.teacherId)
            put("teacherName", sheet.teacherName.trim())
            put("teacherCode", AcademicArchiveHelper.normalizeTeacherCode(sheet.teacherCode))
            put("rows", JSONArray(sheet.rowsJson.ifBlank { "[]" }))
            put("isPublished", sheet.isPublished)
            put("isLocked", sheet.isLocked)
            put("updatedAt", sheet.updatedAt)
        }
        val json = JSONObject().apply {
            put("id", "arch_sub_${sheet.id}")
            put("title", "[ARCHIVE_SUBJECT_SHEET] ${sheet.academicYear} Sem$cleanSemester Gr${sheet.grade}-${sheet.section} ${sheet.subjectName}")
            put("text", payload.toString())
            put("target", "${sheet.academicYear}_sem${cleanSemester}_${sheet.grade}_${sheet.section}")
            put("section", "ARCHIVE_SUBJECT_SHEET")
        }
        val request = Request.Builder()
            .url(apiUrl("/announcements"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .header("Prefer", "resolution=merge-duplicates")
            .post(json.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        try {
            downloadClient.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error pushing subject grade sheet ${sheet.id}", e)
            false
        }
    }

    suspend fun deleteRemoteSubjectGradeSheet(sheetId: String): Boolean = withContext(Dispatchers.IO) {
        val recordId = "arch_sub_$sheetId"
        val request = Request.Builder()
            .url(apiUrl("/announcements?id=eq.$recordId"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .delete()
            .build()
        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error deleting remote subject sheet $sheetId", e)
            false
        }
    }

    private suspend fun fetchRemoteSubjectGradeSheetsInternal(): RemoteFetchOutcome<List<SubjectGradeSheetEntity>> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(apiUrl("/announcements?section=eq.ARCHIVE_SUBJECT_SHEET&select=*"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .get()
                .build()
            try {
                downloadClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val body = response.body?.string()?.trimStart() ?: return@withContext RemoteFetchOutcome(emptyList(), false)
                    if (!body.startsWith("[")) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val arr = JSONArray(body)
                    val list = mutableListOf<SubjectGradeSheetEntity>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val rawText = obj.optString("text")
                        try {
                            val payload = JSONObject(rawText)
                            val id = payload.optString("id").trim()
                            val year = payload.optString("year").trim()
                            val semester = AcademicArchiveHelper.normalizeSemester(payload.optString("semester", "1"))
                            val grade = payload.optString("grade").trim()
                            val section = payload.optString("section").trim().uppercase()
                            val subject = payload.optString("subject").trim()
                            val rowsStr = payload.optJSONArray("rows")?.toString() ?: "[]"
                            if (id.isNotBlank() && year.isNotBlank() && grade.isNotBlank() && section.isNotBlank() && subject.isNotBlank()) {
                                list.add(
                                    SubjectGradeSheetEntity(
                                        id = id,
                                        academicYear = year,
                                        semester = semester,
                                        grade = grade,
                                        section = section,
                                        subjectName = subject,
                                        teacherId = payload.optString("teacherId", ""),
                                        teacherName = payload.optString("teacherName", ""),
                                        teacherCode = payload.optString("teacherCode", ""),
                                        rowsJson = rowsStr,
                                        isPublished = payload.optBoolean("isPublished", true),
                                        isLocked = payload.optBoolean("isLocked", true),
                                        updatedAt = payload.optLong("updatedAt", System.currentTimeMillis())
                                    )
                                )
                            }
                        } catch (_: Exception) {}
                    }
                    RemoteFetchOutcome(list, true)
                }
            } catch (e: Exception) {
                logTransientIssue("Error fetching subject archive sheets", e)
                RemoteFetchOutcome(emptyList(), false)
            }
        }

    // 8.8 Permanent Homeroom Archive Summary Sheets Cloud Sync (ARCHIVE_HOMEROOM_SHEET)
    suspend fun pushHomeroomArchiveSheet(sheet: HomeroomArchiveSheetEntity): Boolean = withContext(Dispatchers.IO) {
        val cleanSemester = AcademicArchiveHelper.normalizeSemester(sheet.semester)
        val payload = JSONObject().apply {
            put("id", sheet.id)
            put("year", sheet.academicYear.trim())
            put("semester", cleanSemester)
            put("grade", sheet.grade.trim())
            put("section", sheet.section.trim().uppercase())
            put("subjects", JSONArray(sheet.subjectsJson.ifBlank { "[]" }))
            put("rows", JSONArray(sheet.rowsJson.ifBlank { "[]" }))
            put("isPublished", sheet.isPublished)
            put("isLocked", sheet.isLocked)
            put("updatedAt", sheet.updatedAt)
        }
        val json = JSONObject().apply {
            put("id", "arch_hr_${sheet.id}")
            put("title", "[ARCHIVE_HOMEROOM_SHEET] ${sheet.academicYear} Sem$cleanSemester Gr${sheet.grade}-${sheet.section}")
            put("text", payload.toString())
            put("target", "${sheet.academicYear}_sem${cleanSemester}_${sheet.grade}_${sheet.section}")
            put("section", "ARCHIVE_HOMEROOM_SHEET")
        }
        val request = Request.Builder()
            .url(apiUrl("/announcements"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .header("Prefer", "resolution=merge-duplicates")
            .post(json.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        try {
            downloadClient.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error pushing homeroom archive sheet ${sheet.id}", e)
            false
        }
    }

    suspend fun deleteRemoteHomeroomArchiveSheet(sheetId: String): Boolean = withContext(Dispatchers.IO) {
        val recordId = "arch_hr_$sheetId"
        val request = Request.Builder()
            .url(apiUrl("/announcements?id=eq.$recordId"))
            .header("apikey", API_KEY)
            .header("Authorization", "Bearer $API_KEY")
            .delete()
            .build()
        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            logTransientIssue("Error deleting remote homeroom archive sheet $sheetId", e)
            false
        }
    }

    private suspend fun fetchRemoteHomeroomArchiveSheetsInternal(): RemoteFetchOutcome<List<HomeroomArchiveSheetEntity>> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(apiUrl("/announcements?section=eq.ARCHIVE_HOMEROOM_SHEET&select=*"))
                .header("apikey", API_KEY)
                .header("Authorization", "Bearer $API_KEY")
                .get()
                .build()
            try {
                downloadClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val body = response.body?.string()?.trimStart() ?: return@withContext RemoteFetchOutcome(emptyList(), false)
                    if (!body.startsWith("[")) return@withContext RemoteFetchOutcome(emptyList(), false)
                    val arr = JSONArray(body)
                    val list = mutableListOf<HomeroomArchiveSheetEntity>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val rawText = obj.optString("text")
                        try {
                            val payload = JSONObject(rawText)
                            val id = payload.optString("id").trim()
                            val year = payload.optString("year").trim()
                            val semester = AcademicArchiveHelper.normalizeSemester(payload.optString("semester", "1"))
                            val grade = payload.optString("grade").trim()
                            val section = payload.optString("section").trim().uppercase()
                            val subjectsStr = payload.optJSONArray("subjects")?.toString() ?: "[]"
                            val rowsStr = payload.optJSONArray("rows")?.toString() ?: "[]"
                            if (id.isNotBlank() && year.isNotBlank() && grade.isNotBlank() && section.isNotBlank()) {
                                list.add(
                                    HomeroomArchiveSheetEntity(
                                        id = id,
                                        academicYear = year,
                                        semester = semester,
                                        grade = grade,
                                        section = section,
                                        subjectsJson = subjectsStr,
                                        rowsJson = rowsStr,
                                        isPublished = payload.optBoolean("isPublished", true),
                                        isLocked = payload.optBoolean("isLocked", true),
                                        updatedAt = payload.optLong("updatedAt", System.currentTimeMillis())
                                    )
                                )
                            }
                        } catch (_: Exception) {}
                    }
                    RemoteFetchOutcome(list, true)
                }
            } catch (e: Exception) {
                logTransientIssue("Error fetching homeroom archive sheets", e)
                RemoteFetchOutcome(emptyList(), false)
            }
        }

    // 9. Full Sync: merges cloud data in parallel for instantaneous refresh
    suspend fun syncWithRemote(
        dao: SchoolDao,
        context: Context? = null,
        syncStudents: Boolean = true
    ): SyncResult = withContext(Dispatchers.IO) {
        if (context != null && !isNetworkAvailable(context)) {
            return@withContext SyncResult(
                success = false,
                message = "ኢንተርኔት አልተገናኘም፡ በስልክ የተቀመጠው ዳታ ይታያል።"
            )
        }

        try {
            var studentOutcomesByGrade: Map<String, RemoteFetchOutcome<List<StudentEntity>>> = emptyMap()
            lateinit var annOutcome: RemoteFetchOutcome<List<AnnouncementEntity>>
            lateinit var rulesOutcome: RemoteFetchOutcome<List<SchoolRuleEntity>>
            lateinit var booksOutcome: RemoteFetchOutcome<List<RemoteTextbook>>
            lateinit var linksOutcome: RemoteFetchOutcome<List<UsefulLinkEntity>>
            lateinit var resultsOutcome: RemoteFetchOutcome<List<RemoteClassResultsSection>>
            lateinit var teacherCodesOutcome: RemoteFetchOutcome<List<TeacherSectionCodeEntity>>
            lateinit var subjectTeachersOutcome: RemoteFetchOutcome<List<SubjectTeacherEntity>>
            lateinit var subjectSheetsOutcome: RemoteFetchOutcome<List<SubjectGradeSheetEntity>>
            lateinit var homeroomArchiveOutcome: RemoteFetchOutcome<List<HomeroomArchiveSheetEntity>>

            // Parallel execution: all requests fire concurrently!
            coroutineScope {
                val s = if (syncStudents) async { fetchRemoteStudentsByGradesInternal() } else null
                val a = async { fetchRemoteAnnouncementsInternal() }
                val r = async { fetchRemoteRulesInternal() }
                val t = async { fetchRemoteTextbooksInternal() }
                val u = async { fetchRemoteUsefulLinksInternal() }
                val cr = async { fetchRemoteClassResultsInternal() }
                val tc = async { fetchRemoteTeacherCodesInternal() }
                val st = async { fetchRemoteSubjectTeachersInternal() }
                val ss = async { fetchRemoteSubjectGradeSheetsInternal() }
                val ha = async { fetchRemoteHomeroomArchiveSheetsInternal() }

                studentOutcomesByGrade = s?.await() ?: emptyMap()
                annOutcome = a.await()
                rulesOutcome = r.await()
                booksOutcome = t.await()
                linksOutcome = u.await()
                resultsOutcome = cr.await()
                teacherCodesOutcome = tc.await()
                subjectTeachersOutcome = st.await()
                subjectSheetsOutcome = ss.await()
                homeroomArchiveOutcome = ha.await()
            }

            val anyStudentServerReachable = studentOutcomesByGrade.values.any { it.reachedServer }
            val anyServerReachable = anyStudentServerReachable ||
                annOutcome.reachedServer ||
                rulesOutcome.reachedServer ||
                booksOutcome.reachedServer ||
                linksOutcome.reachedServer ||
                resultsOutcome.reachedServer ||
                teacherCodesOutcome.reachedServer ||
                subjectTeachersOutcome.reachedServer ||
                subjectSheetsOutcome.reachedServer ||
                homeroomArchiveOutcome.reachedServer

            if (!anyServerReachable) {
                return@withContext SyncResult(
                    success = false,
                    message = "ከክላውድ ጋር ማመሳሰል አልተቻለም፡ በስልክ የተቀመጠው ዳታ ይታያል።"
                )
            }

            val remoteAnnouncements = annOutcome.data
            var remoteRules = rulesOutcome.data
            val remoteTextbooks = booksOutcome.data
            val remoteUsefulLinks = linksOutcome.data
            val remoteClassResults = resultsOutcome.data
            val remoteTeacherCodes = teacherCodesOutcome.data
            val remoteSubjectTeachers = subjectTeachersOutcome.data
            val remoteSubjectSheets = subjectSheetsOutcome.data
            val remoteHomeroomArchives = homeroomArchiveOutcome.data

            // Capture existing state before merging so we know what is brand new and avoid redundant SQLite writes
            val existingStudentsById = if (syncStudents) {
                dao.getAllStudentsDirect().associateBy { it.id }
            } else emptyMap()
            val existingById = dao.getAllAnnouncementsDirect().associateBy { it.id }
            val existingAnnIds = existingById.keys
            val existingRulesById = dao.getAllRulesDirect().associateBy { it.id }
            val existingRuleIds = existingRulesById.keys
            val existingLinksById = dao.getAllUsefulLinksDirect().associateBy { it.id }
            val existingLinkIds = existingLinksById.keys
            val existingBooksById = dao.getAllTextbooksDirect().associateBy { it.id }
            val existingResults = dao.getAllResultsDirect()
            val existingTeacherCodesById = dao.getAllTeacherSectionCodesDirect().associateBy { it.id }
            val existingSubjectTeachersById = dao.getAllSubjectTeachersDirect().associateBy { it.id }
            val existingSubjectSheetsById = dao.getAllSubjectGradeSheetsDirect().associateBy { it.id }
            val existingHomeroomArchivesById = dao.getAllHomeroomArchiveSheetsDirect().associateBy { it.id }

            val syncPrefs = context?.getSharedPreferences("wag_sync_state", Context.MODE_PRIVATE)
            val hasCompletedInitialSync = syncPrefs?.getBoolean("has_completed_initial_sync", false) ?: false

            var mergedStudents = 0
            var mergedAnnouncements = 0
            val newAnnouncements = mutableListOf<AnnouncementEntity>()
            var mergedRules = 0
            val newRules = mutableListOf<SchoolRuleEntity>()
            var mergedUsefulLinks = 0
            val newLinks = mutableListOf<UsefulLinkEntity>()
            var mergedTextbooks = 0
            val newTextbooks = mutableListOf<RemoteTextbook>()
            val newlyPublishedResultSections = mutableListOf<RemoteClassResultsSection>()

            // Prepare diffed student writes + safe per-grade deletion propagation (zero SQLite writes when unchanged)
            val studentsToUpsert = mutableListOf<StudentEntity>()
            val studentIdsToDelete = mutableListOf<String>()
            if (syncStudents) {
                val anyGradeHasRemoteStudents = studentOutcomesByGrade.values.any { it.data.isNotEmpty() }
                for ((grade, outcome) in studentOutcomesByGrade) {
                    if (!outcome.reachedServer) continue
                    val remoteGradeList = outcome.data
                    mergedStudents += remoteGradeList.size

                    if (remoteGradeList.isNotEmpty()) {
                        for (remote in remoteGradeList) {
                            val existing = existingStudentsById[remote.id]
                            val normalizedGrade = remote.grade.trim()
                            val normalizedSection = remote.section.trim().uppercase()
                            val normalizedName = remote.name.trim()
                            if (existing == null ||
                                existing.name != normalizedName ||
                                existing.grade != normalizedGrade ||
                                existing.section != normalizedSection
                            ) {
                                studentsToUpsert.add(
                                    remote.copy(
                                        name = normalizedName,
                                        grade = normalizedGrade,
                                        section = normalizedSection,
                                        createdAt = existing?.createdAt ?: remote.createdAt
                                    )
                                )
                            }
                        }
                        val remoteGradeIdSet = remoteGradeList.mapTo(HashSet()) { it.id }
                        for (existing in existingStudentsById.values) {
                            if (existing.grade.trim() == grade && existing.id !in remoteGradeIdSet) {
                                studentIdsToDelete.add(existing.id)
                            }
                        }
                    } else if (hasCompletedInitialSync && anyGradeHasRemoteStudents) {
                        for (existing in existingStudentsById.values) {
                            if (existing.grade.trim() == grade) {
                                studentIdsToDelete.add(existing.id)
                            }
                        }
                    }
                }
            }

            // Prepare diffed announcement writes (zero SQLite writes when unchanged)
            val annToUpsert = mutableListOf<AnnouncementEntity>()
            var annValidIds: List<String>? = null
            var clearAllAnnouncements = false
            if (remoteAnnouncements.isNotEmpty()) {
                if (hasCompletedInitialSync || existingAnnIds.isNotEmpty()) {
                    newAnnouncements.addAll(remoteAnnouncements.filter { it.id !in existingAnnIds })
                }
                val mergedList = remoteAnnouncements.map { remote ->
                    val existing = existingById[remote.id]
                    val preservedImg = existing?.localImagePath?.takeIf { File(it).exists() }
                    val preservedVoice = existing?.localVoicePath?.takeIf { File(it).exists() }
                    val preservedWord = existing?.localWordPath?.takeIf { File(it).exists() }
                    val effectiveImageUrl = remote.imageUrl ?: existing?.imageUrl
                    val effectiveVoiceUrl = remote.voiceUrl ?: existing?.voiceUrl
                    val effectiveVoiceDur = if (remote.voiceDurationSec > 0) remote.voiceDurationSec else (existing?.voiceDurationSec ?: 0)
                    val effectiveWordUrl = remote.wordDocUrl ?: existing?.wordDocUrl
                    val effectiveWordName = remote.wordFileName ?: existing?.wordFileName
                    val effectiveWordSize = remote.wordFileSize ?: existing?.wordFileSize
                    val contentUnchanged = existing != null &&
                        existing.title == remote.title &&
                        existing.text == remote.text &&
                        existing.imageUrl == effectiveImageUrl &&
                        existing.voiceUrl == effectiveVoiceUrl &&
                        existing.voiceDurationSec == effectiveVoiceDur &&
                        existing.wordDocUrl == effectiveWordUrl &&
                        existing.wordFileName == effectiveWordName &&
                        existing.wordFileSize == effectiveWordSize &&
                        existing.targetGrade == remote.targetGrade &&
                        existing.targetSection == remote.targetSection
                    remote.copy(
                        localImagePath = preservedImg,
                        localVoicePath = preservedVoice,
                        localWordPath = preservedWord,
                        imageUrl = effectiveImageUrl,
                        voiceUrl = effectiveVoiceUrl,
                        voiceDurationSec = effectiveVoiceDur,
                        wordDocUrl = effectiveWordUrl,
                        wordFileName = effectiveWordName,
                        wordFileSize = effectiveWordSize,
                        createdAt = existing?.createdAt ?: remote.createdAt,
                        updatedAt = if (contentUnchanged) existing!!.updatedAt else remote.updatedAt
                    )
                }
                for (item in mergedList) {
                    if (existingById[item.id] != item) {
                        annToUpsert.add(item)
                    }
                }
                val remoteIds = mergedList.map { it.id }
                val remoteIdSet = remoteIds.toSet()
                if (existingAnnIds.any { it !in remoteIdSet }) {
                    annValidIds = remoteIds
                }
                mergedAnnouncements = mergedList.size
            } else if (annOutcome.reachedServer && hasCompletedInitialSync && existingAnnIds.isNotEmpty()) {
                clearAllAnnouncements = true
            }

            // Ensure the 21 official rules are pushed to cloud and never overwritten/deleted by older remote rules
            if (rulesOutcome.reachedServer) {
                val localOfficialRules = existingRulesById.values
                    .filter { it.id.startsWith("wag-rule-") }
                    .sortedBy { it.createdAt }
                val hasAnyOfficialRemote = remoteRules.any { it.id.startsWith("wag-rule-") }
                val alreadyPushedV12Rules = syncPrefs?.getBoolean("rules_v12_cloud_pushed", false) ?: false

                if (localOfficialRules.isNotEmpty() && !hasAnyOfficialRemote && !alreadyPushedV12Rules) {
                    for (legacyId in OfficialRulesData.LEGACY_DEFAULT_RULE_IDS) {
                        if (remoteRules.any { it.id == legacyId }) {
                            deleteRemoteRule(legacyId)
                        }
                    }
                    var pushedAll = true
                    for (officialRule in localOfficialRules) {
                        if (!pushRule(officialRule)) {
                            pushedAll = false
                        }
                    }
                    if (pushedAll) {
                        syncPrefs?.edit()?.putBoolean("rules_v12_cloud_pushed", true)?.apply()
                    }
                    val customRemoteRules = remoteRules.filter { it.id !in OfficialRulesData.LEGACY_DEFAULT_RULE_IDS }
                    remoteRules = localOfficialRules + customRemoteRules
                }
            }

            // Prepare diffed rules writes
            val rulesToUpsert = mutableListOf<SchoolRuleEntity>()
            var ruleValidIds: List<String>? = null
            var clearAllRules = false
            if (remoteRules.isNotEmpty()) {
                if (hasCompletedInitialSync || existingRuleIds.isNotEmpty()) {
                    newRules.addAll(remoteRules.filter { it.id !in existingRuleIds })
                }
                for (r in remoteRules) {
                    val existing = existingRulesById[r.id]
                    if (existing == null || existing.title != r.title || existing.text != r.text || existing.createdAt != r.createdAt) {
                        rulesToUpsert.add(
                            r.copy(createdAt = if (existing != null && existing.title == r.title && existing.text == r.text) existing.createdAt else r.createdAt)
                        )
                    }
                }
                val remoteIds = remoteRules.map { it.id }
                val remoteIdSet = remoteIds.toSet()
                if (existingRuleIds.any { it !in remoteIdSet }) {
                    ruleValidIds = remoteIds
                }
                mergedRules = remoteRules.size
            } else if (rulesOutcome.reachedServer && hasCompletedInitialSync && existingRuleIds.isNotEmpty()) {
                clearAllRules = true
            }

            // Prepare diffed useful links writes
            val linksToUpsert = mutableListOf<UsefulLinkEntity>()
            var linkValidIds: List<String>? = null
            var clearAllLinks = false
            if (remoteUsefulLinks.isNotEmpty()) {
                if (hasCompletedInitialSync || existingLinkIds.isNotEmpty()) {
                    newLinks.addAll(remoteUsefulLinks.filter { it.id !in existingLinkIds })
                }
                for (l in remoteUsefulLinks) {
                    val existing = existingLinksById[l.id]
                    if (existing == null || existing.title != l.title || existing.url != l.url ||
                        existing.description != l.description || existing.category != l.category
                    ) {
                        linksToUpsert.add(
                            l.copy(createdAt = existing?.createdAt ?: l.createdAt)
                        )
                    }
                }
                val remoteIds = remoteUsefulLinks.map { it.id }
                val remoteIdSet = remoteIds.toSet()
                if (existingLinkIds.any { it !in remoteIdSet }) {
                    linkValidIds = remoteIds
                }
                mergedUsefulLinks = remoteUsefulLinks.size
            } else if (linksOutcome.reachedServer && hasCompletedInitialSync && existingLinkIds.isNotEmpty()) {
                clearAllLinks = true
            }

            // Prepare diffed textbook writes + deletion propagation
            val booksToUpsert = mutableListOf<TextbookEntity>()
            var bookValidIds: List<String>? = null
            var clearAllBooks = false
            val existingBookIds = existingBooksById.keys
            if (remoteTextbooks.isNotEmpty()) {
                for (remote in remoteTextbooks) {
                    val existing = existingBooksById[remote.id]
                    if (existing == null && (hasCompletedInitialSync || existingBooksById.isNotEmpty())) {
                        newTextbooks.add(remote)
                    }
                    var localPath: String? = null
                    var isDownloaded = false
                    if (existing?.localFilePath != null && File(existing.localFilePath).exists()) {
                        localPath = existing.localFilePath
                        isDownloaded = existing.isDownloaded
                    }
                    val bookEntity = TextbookEntity(
                        id = remote.id,
                        title = remote.title,
                        subject = remote.subject,
                        grade = remote.grade,
                        fileName = remote.fileName,
                        fileSizeFormatted = remote.fileSizeFormatted,
                        localFilePath = localPath,
                        isDownloaded = isDownloaded,
                        createdAt = existing?.createdAt ?: remote.createdAt
                    )
                    if (existing != bookEntity) {
                        booksToUpsert.add(bookEntity)
                    }
                }
                val remoteIds = remoteTextbooks.map { it.id }
                val remoteIdSet = remoteIds.toSet()
                if (hasCompletedInitialSync && existingBookIds.any { it !in remoteIdSet }) {
                    bookValidIds = remoteIds
                }
                mergedTextbooks = remoteTextbooks.size
            } else if (booksOutcome.reachedServer && hasCompletedInitialSync && existingBookIds.isNotEmpty()) {
                clearAllBooks = true
            }

            // Prepare diffed Class Results writes & server-deletion cleanup
            val existingResultsBySection = existingResults.groupBy {
                TeacherAuthHelper.sectionKey(it.grade, it.section)
            }
            val resultSectionsToReplace = mutableListOf<RemoteClassResultsSection>()
            val draftPrefs = context?.getSharedPreferences("wag_result_draft_prefs", Context.MODE_PRIVATE)
            val preservedLocalDraftKeys = existingResultsBySection.keys.filter { secKey ->
                draftPrefs?.getBoolean("local_draft_$secKey", false) == true &&
                    existingResultsBySection[secKey]?.none { it.isPublished } == true
            }.toSet()

            val activeRemoteSectionKeys = mutableListOf<String>()
            var clearAllResults = false
            var resultKeysToRetain: List<String>? = null

            if (resultsOutcome.reachedServer) {
                for (remoteSec in remoteClassResults) {
                    val secKey = TeacherAuthHelper.sectionKey(remoteSec.grade, remoteSec.section)
                    activeRemoteSectionKeys.add(secKey)
                    val existingSecRows = existingResultsBySection[secKey].orEmpty()
                    val wasPublished = existingSecRows.any { it.isPublished }
                    val existingMaxUpdatedAt = existingSecRows.maxOfOrNull { it.updatedAt } ?: 0L
                    val existingComparable = existingSecRows.sortedBy { it.id }
                    val remoteComparable = remoteSec.rows.sortedBy { it.id }
                    val rowsChanged = existingComparable != remoteComparable
                    if (remoteSec.isPublished &&
                        (!wasPublished || (rowsChanged && remoteSec.updatedAt > existingMaxUpdatedAt)) &&
                        (hasCompletedInitialSync || existingResults.isNotEmpty())
                    ) {
                        newlyPublishedResultSections.add(remoteSec)
                    }
                    // Skip overwriting if local device has newer unpushed local edits
                    val hasNewerLocalDraft = secKey in preservedLocalDraftKeys &&
                        existingMaxUpdatedAt > remoteSec.updatedAt
                    if (!hasNewerLocalDraft && rowsChanged) {
                        resultSectionsToReplace.add(remoteSec)
                    }
                }
                val retainKeys = (activeRemoteSectionKeys + preservedLocalDraftKeys).distinct()
                val staleKeysExist = existingResultsBySection.keys.any { it !in retainKeys }
                if (staleKeysExist) {
                    if (retainKeys.isEmpty()) {
                        clearAllResults = true
                    } else {
                        resultKeysToRetain = retainKeys
                    }
                }
            }

            // Prepare diffed Teacher Access Codes writes
            val teacherCodesToUpsert = mutableListOf<TeacherSectionCodeEntity>()
            if (teacherCodesOutcome.reachedServer && remoteTeacherCodes.isNotEmpty()) {
                for (remoteCode in remoteTeacherCodes) {
                    val existing = existingTeacherCodesById[remoteCode.id]
                    if (existing == null ||
                        (remoteCode.updatedAt >= existing.updatedAt && remoteCode.accessCode != existing.accessCode)
                    ) {
                        teacherCodesToUpsert.add(remoteCode)
                    }
                }
            }

            // Prepare diffed Subject Teachers Roster writes
            val subjectTeachersToUpsert = mutableListOf<SubjectTeacherEntity>()
            var subjectTeacherValidIds: List<String>? = null
            var clearAllSubjectTeachers = false
            if (subjectTeachersOutcome.reachedServer) {
                if (remoteSubjectTeachers.isNotEmpty()) {
                    for (rt in remoteSubjectTeachers) {
                        val existing = existingSubjectTeachersById[rt.id]
                        if (existing == null || rt.updatedAt > existing.updatedAt ||
                            (rt.updatedAt == existing.updatedAt && (rt.teacherName != existing.teacherName || rt.accessCode != existing.accessCode))
                        ) {
                            subjectTeachersToUpsert.add(rt)
                        }
                    }
                    val remoteIds = remoteSubjectTeachers.map { it.id }
                    val remoteIdSet = remoteIds.toSet()
                    if (existingSubjectTeachersById.keys.any { it !in remoteIdSet }) {
                        subjectTeacherValidIds = remoteIds
                    }
                } else if (hasCompletedInitialSync && existingSubjectTeachersById.isNotEmpty()) {
                    clearAllSubjectTeachers = true
                }
            }

            // Prepare diffed Subject Grade Sheets Archive writes (published sheets only; local unpublished drafts stay safe!)
            val subjectSheetsToUpsert = mutableListOf<SubjectGradeSheetEntity>()
            var subjectSheetValidIds: List<String>? = null
            var clearAllPublishedSubjectSheets = false
            if (subjectSheetsOutcome.reachedServer) {
                if (remoteSubjectSheets.isNotEmpty()) {
                    for (rs in remoteSubjectSheets) {
                        val existing = existingSubjectSheetsById[rs.id]
                        if (existing == null || rs != existing) {
                            subjectSheetsToUpsert.add(rs)
                        }
                    }
                    val remoteIds = remoteSubjectSheets.map { it.id }
                    val remoteIdSet = remoteIds.toSet()
                    if (existingSubjectSheetsById.values.any { it.isPublished && it.id !in remoteIdSet }) {
                        subjectSheetValidIds = remoteIds
                    }
                } else if (hasCompletedInitialSync && existingSubjectSheetsById.values.any { it.isPublished }) {
                    clearAllPublishedSubjectSheets = true
                }
            }

            // Prepare diffed Homeroom Archive Summary Sheets writes (published sheets only; local unpublished drafts stay safe!)
            val homeroomArchivesToUpsert = mutableListOf<HomeroomArchiveSheetEntity>()
            var homeroomArchiveValidIds: List<String>? = null
            var clearAllPublishedHomeroomArchives = false
            if (homeroomArchiveOutcome.reachedServer) {
                if (remoteHomeroomArchives.isNotEmpty()) {
                    for (rh in remoteHomeroomArchives) {
                        val existing = existingHomeroomArchivesById[rh.id]
                        if (existing == null || rh != existing) {
                            homeroomArchivesToUpsert.add(rh)
                        }
                    }
                    val remoteIds = remoteHomeroomArchives.map { it.id }
                    val remoteIdSet = remoteIds.toSet()
                    if (existingHomeroomArchivesById.values.any { it.isPublished && it.id !in remoteIdSet }) {
                        homeroomArchiveValidIds = remoteIds
                    }
                } else if (hasCompletedInitialSync && existingHomeroomArchivesById.values.any { it.isPublished }) {
                    clearAllPublishedHomeroomArchives = true
                }
            }

            val hasAnyDbWrites = studentsToUpsert.isNotEmpty() || studentIdsToDelete.isNotEmpty() ||
                annToUpsert.isNotEmpty() || annValidIds != null || clearAllAnnouncements ||
                rulesToUpsert.isNotEmpty() || ruleValidIds != null || clearAllRules ||
                linksToUpsert.isNotEmpty() || linkValidIds != null || clearAllLinks ||
                booksToUpsert.isNotEmpty() || bookValidIds != null || clearAllBooks ||
                resultSectionsToReplace.isNotEmpty() || clearAllResults || resultKeysToRetain != null ||
                teacherCodesToUpsert.isNotEmpty() ||
                subjectTeachersToUpsert.isNotEmpty() || subjectTeacherValidIds != null || clearAllSubjectTeachers ||
                subjectSheetsToUpsert.isNotEmpty() || subjectSheetValidIds != null || clearAllPublishedSubjectSheets ||
                homeroomArchivesToUpsert.isNotEmpty() || homeroomArchiveValidIds != null || clearAllPublishedHomeroomArchives

            if (hasAnyDbWrites) {
                val applyWrites: suspend () -> Unit = {
                    if (studentsToUpsert.isNotEmpty()) {
                        studentsToUpsert.chunked(200).forEach { batch ->
                            dao.insertStudents(batch)
                        }
                    }
                    if (studentIdsToDelete.isNotEmpty()) {
                        studentIdsToDelete.chunked(500).forEach { batch ->
                            dao.deleteStudentsByIds(batch)
                        }
                    }
                    if (annToUpsert.isNotEmpty()) dao.insertAnnouncements(annToUpsert)
                    if (clearAllAnnouncements) dao.deleteAllAnnouncements() else annValidIds?.let { dao.deleteAnnouncementsNotIn(it) }
                    if (rulesToUpsert.isNotEmpty()) dao.insertRules(rulesToUpsert)
                    if (clearAllRules) dao.deleteAllRules() else ruleValidIds?.let { dao.deleteRulesNotIn(it) }
                    if (linksToUpsert.isNotEmpty()) dao.insertUsefulLinks(linksToUpsert)
                    if (clearAllLinks) dao.deleteAllUsefulLinks() else linkValidIds?.let { dao.deleteUsefulLinksNotIn(it) }
                    if (booksToUpsert.isNotEmpty()) dao.insertTextbooks(booksToUpsert)
                    if (clearAllBooks) dao.deleteAllTextbooks() else bookValidIds?.let { dao.deleteTextbooksNotIn(it) }
                    for (sec in resultSectionsToReplace) {
                        dao.deleteResultsForSection(sec.grade, sec.section)
                        if (sec.rows.isNotEmpty()) {
                            dao.insertStudentResults(sec.rows)
                        }
                    }
                    if (clearAllResults) {
                        dao.deleteAllStudentResults()
                    } else if (resultKeysToRetain != null) {
                        dao.deleteResultsNotInSectionKeys(resultKeysToRetain)
                    }
                    if (teacherCodesToUpsert.isNotEmpty()) {
                        dao.insertTeacherSectionCodes(teacherCodesToUpsert)
                    }
                    if (subjectTeachersToUpsert.isNotEmpty()) {
                        dao.insertSubjectTeachers(subjectTeachersToUpsert)
                    }
                    if (clearAllSubjectTeachers) {
                        dao.deleteAllSubjectTeachers()
                    } else {
                        subjectTeacherValidIds?.let { dao.deleteSubjectTeachersNotIn(it) }
                    }
                    if (subjectSheetsToUpsert.isNotEmpty()) {
                        dao.insertSubjectGradeSheets(subjectSheetsToUpsert)
                    }
                    if (clearAllPublishedSubjectSheets) {
                        dao.deleteAllPublishedSubjectSheets()
                    } else {
                        subjectSheetValidIds?.let { dao.deletePublishedSubjectSheetsNotIn(it) }
                    }
                    if (homeroomArchivesToUpsert.isNotEmpty()) {
                        dao.insertHomeroomArchiveSheets(homeroomArchivesToUpsert)
                    }
                    if (clearAllPublishedHomeroomArchives) {
                        dao.deleteAllPublishedHomeroomSheets()
                    } else {
                        homeroomArchiveValidIds?.let { dao.deletePublishedHomeroomSheetsNotIn(it) }
                    }
                }

                val db = context?.let { SchoolDatabase.getInstance(it) }
                if (db != null) {
                    db.withTransaction { applyWrites() }
                } else {
                    applyWrites()
                }
            }

            if (!hasCompletedInitialSync) {
                syncPrefs?.edit()?.putBoolean("has_completed_initial_sync", true)?.apply()
            }

            // Trigger Push Notifications on the student's phone for ALL newly published items from Admin / Teachers:
            if (context != null) {
                // 1. New PDF Textbook notifications
                val newBookTitles = newTextbooks.map { it.title }.toSet()
                for (newBook in newTextbooks.take(2)) {
                    NotificationHelper.sendTextbookNotification(
                        context = context,
                        title = newBook.title,
                        subject = newBook.subject,
                        grade = newBook.grade
                    )
                }

                // 2. New Announcement notifications (text, photo, voice, or combined)
                val regularAnnouncements = newAnnouncements.filter { ann ->
                    newBookTitles.isEmpty() || !ann.title.contains("መጽሐፍ ተለቋል")
                }
                for (ann in regularAnnouncements.take(3)) {
                    val hasVoice = !ann.voiceUrl.isNullOrBlank()
                    val hasImg = !ann.imageUrl.isNullOrBlank()
                    val hasWord = !ann.wordDocUrl.isNullOrBlank()
                    val wordLabel = ann.wordFileName?.takeIf { it.isNotBlank() } ?: "Word ፋይል"
                    val notifMessage = when {
                        hasWord && ann.text.isNotBlank() -> "📄 $wordLabel — ${ann.text}"
                        hasWord -> "📄 $wordLabel አዲስ የWord ፋይል ተልኳል! አውርደው ይክፈቱ።"
                        hasVoice && hasImg && ann.text.isNotBlank() -> "🎙️📷 ${ann.text}"
                        hasVoice && ann.text.isNotBlank() -> "🎙️ የድምፅ መልዕክት፦ ${ann.text}"
                        hasImg && ann.text.isNotBlank() -> "📷 ፎቶ፦ ${ann.text}"
                        ann.text.isNotBlank() -> ann.text
                        hasVoice && hasImg -> "🎙️📷 አዲስ የድምፅና የፎቶ ማስታወቂያ ተለጥፏል!"
                        hasVoice -> "🎙️ አዲስ የድምፅ ማስታወቂያ ተለቋል! ገብተው ያዳምጡ።"
                        else -> "📷 አዲስ ፎቶ ያለበት ማስታወቂያ ተለጥፏል!"
                    }
                    NotificationHelper.sendAnnouncementNotification(
                        context = context,
                        title = ann.title,
                        message = notifMessage,
                        targetGrade = ann.targetGrade,
                        targetSection = ann.targetSection
                    )
                }

                // 3. New Useful / Other Link notifications
                for (link in newLinks.take(2)) {
                    NotificationHelper.sendUsefulLinkNotification(
                        context = context,
                        title = link.title,
                        url = link.url,
                        category = link.category
                    )
                }

                // 4. New School Rule notifications
                for (rule in newRules.take(2)) {
                    NotificationHelper.sendRuleNotification(
                        context = context,
                        title = rule.title,
                        text = rule.getCleanRuleText()
                    )
                }

                // 5. Newly Published Class Results notifications
                for (resSec in newlyPublishedResultSections.take(2)) {
                    NotificationHelper.sendResultPublishedNotification(
                        context = context,
                        grade = resSec.grade,
                        section = resSec.section
                    )
                }
            }

            SyncResult(
                success = true,
                studentCount = mergedStudents,
                announcementCount = mergedAnnouncements,
                ruleCount = mergedRules,
                textbookCount = mergedTextbooks,
                usefulLinkCount = mergedUsefulLinks,
                message = "መረጃው ከክላውድ ጋር በተሳካ ሁኔታ ተመሳስሏል!"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logTransientIssue("Sync failed", e)
            SyncResult(
                success = false,
                message = "ከክላውድ ጋር ማመሳሰል አልተቻለም፡ በስልክ የተቀመጠው ዳታ ይታያል።"
            )
        }
    }

    // Push all initial/local data to Supabase (so fresh installs receive all historical items)
    suspend fun uploadAllLocalDataToCloud(
        students: List<StudentEntity>,
        announcements: List<AnnouncementEntity>,
        rules: List<SchoolRuleEntity>,
        textbooks: List<TextbookEntity> = emptyList(),
        usefulLinks: List<UsefulLinkEntity> = emptyList()
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            for (s in students) {
                pushStudent(s)
            }
            for (a in announcements) {
                pushAnnouncement(a)
            }
            if (rules.none { it.id in OfficialRulesData.LEGACY_DEFAULT_RULE_IDS }) {
                for (legacyId in OfficialRulesData.LEGACY_DEFAULT_RULE_IDS) {
                    deleteRemoteRule(legacyId)
                }
            }
            for (r in rules) {
                pushRule(r)
            }
            for (l in usefulLinks) {
                pushUsefulLink(l)
            }
            for (t in textbooks) {
                if (isSampleBookId(t.id)) continue
                var base64: String? = null
                if (t.localFilePath != null && File(t.localFilePath).exists()) {
                    val file = File(t.localFilePath)
                    if (file.length() < 15 * 1024 * 1024) {
                        try {
                            base64 = android.util.Base64.encodeToString(file.readBytes(), android.util.Base64.NO_WRAP)
                        } catch (_: Exception) {}
                    }
                }
                pushTextbook(t, base64)
            }
            true
        } catch (e: Exception) {
            logTransientIssue("Error uploading all data", e)
            false
        }
    }
}
