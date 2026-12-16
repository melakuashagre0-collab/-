package com.example.data.local

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

@Immutable
data class SubjectStudentRow(
    val id: String = UUID.randomUUID().toString(),
    val rowNo: Int,
    val studentName: String = "",
    val sex: String = "",
    val age: String = "",
    val test1: String = "",        // /5
    val test2: String = "",        // /5
    val groupAssign: String = "",  // /10
    val test3: String = "",        // /10
    val test4: String = "",        // /10
    val total40: String = "",      // /40
    val final60: String = "",      // /60
    val total100: String = ""      // /100
)

@Immutable
data class HomeroomArchiveRow(
    val id: String = UUID.randomUUID().toString(),
    val rowNo: Int,
    val studentName: String = "",
    val scores: Map<String, String> = emptyMap(), // subject -> score
    val totalScore: String = "",
    val averageScore: String = "",
    val rank: String = ""
)

object AcademicArchiveHelper {

    val ACADEMIC_YEARS = (2019..2030).map { it.toString() }

    val SEMESTERS = listOf("1", "2")

    fun normalizeSemester(raw: String): String =
        if (raw.trim() == "2") "2" else "1"

    fun semesterLabel(semester: String, amharic: Boolean = true): String {
        val norm = normalizeSemester(semester)
        return if (amharic) {
            if (norm == "2") "2ኛ ሴሚስተር" else "1ኛ ሴሚስተር"
        } else {
            if (norm == "2") "2nd Semester" else "1st Semester"
        }
    }

    val DEFAULT_SUBJECTS = listOf(
        "Physics",
        "Mathematics",
        "Chemistry",
        "Biology",
        "English",
        "Amharic",
        "History",
        "Geography",
        "Citizenship",
        "Economics",
        "ICT",
        "HPE",
        "Agriculture",
        "Business"
    )

    fun normalizeTeacherCode(raw: String): String = raw.trim().uppercase()

    fun subjectSlug(subject: String): String {
        val cleaned = subject.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\u1200-\\u137f]+"), "_")
            .trim('_')
        return cleaned.ifBlank { "subject" }
    }

    fun buildSubjectSheetId(
        academicYear: String,
        grade: String,
        section: String,
        subjectName: String,
        teacherId: String,
        semester: String = "1"
    ): String {
        val y = academicYear.trim()
        val sem = normalizeSemester(semester)
        val g = grade.trim()
        val s = section.trim().uppercase()
        val sub = subjectSlug(subjectName)
        val tid = teacherId.trim().take(12).ifBlank { "t" }
        return "sub_${y}_sem${sem}_${g}_${s}_${sub}_${tid}"
    }

    fun buildHomeroomArchiveId(
        academicYear: String,
        grade: String,
        section: String,
        semester: String = "1"
    ): String {
        val y = academicYear.trim()
        val sem = normalizeSemester(semester)
        val g = grade.trim()
        val s = section.trim().uppercase()
        return "hr_${y}_sem${sem}_${g}_${s}"
    }

    fun formatScoreNumber(value: Double): String {
        val roundedInt = value.toLong()
        return if (kotlin.math.abs(value - roundedInt) < 0.001) {
            roundedInt.toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    fun parseNumericOrNull(raw: String): Double? {
        return raw.trim().replace(",", ".").toDoubleOrNull()
    }

    /**
     * Test 1 (/5) + Test 2 (/5) + Group Assignment (/10) + Test 3 (/10) + Test 4 (/10) = /40
     */
    fun calculateContinuous40(
        test1: String,
        test2: String,
        groupAssign: String,
        test3: String,
        test4: String
    ): String {
        val parts = listOf(test1, test2, groupAssign, test3, test4)
        val parsed = parts.mapNotNull { parseNumericOrNull(it) }
        if (parsed.isEmpty()) return ""
        return formatScoreNumber(parsed.sum())
    }

    /**
     * 40% + 60% = 100%
     */
    fun calculateTotal100(total40: String, final60: String): String {
        val v40 = parseNumericOrNull(total40)
        val v60 = parseNumericOrNull(final60)
        if (v40 == null && v60 == null) return ""
        return formatScoreNumber((v40 ?: 0.0) + (v60 ?: 0.0))
    }

    fun recalculateSubjectRow(row: SubjectStudentRow): SubjectStudentRow {
        val hasAnyContinuous = listOf(row.test1, row.test2, row.groupAssign, row.test3, row.test4)
            .any { parseNumericOrNull(it) != null }
        val resolved40 = if (hasAnyContinuous) {
            calculateContinuous40(row.test1, row.test2, row.groupAssign, row.test3, row.test4)
        } else {
            row.total40
        }
        val resolved100 = calculateTotal100(resolved40, row.final60)
        return row.copy(
            total40 = resolved40,
            total100 = resolved100
        )
    }

    fun createEmptySubjectRows(count: Int = 5): List<SubjectStudentRow> {
        return (1..count).map { idx ->
            SubjectStudentRow(rowNo = idx)
        }
    }

    fun serializeSubjectRows(rows: List<SubjectStudentRow>): String {
        val arr = JSONArray()
        rows.forEachIndexed { index, r ->
            val obj = JSONObject().apply {
                put("id", r.id)
                put("rowNo", index + 1)
                put("name", r.studentName)
                put("sex", r.sex)
                put("age", r.age)
                put("t1", r.test1)
                put("t2", r.test2)
                put("ga", r.groupAssign)
                put("t3", r.test3)
                put("t4", r.test4)
                put("p40", r.total40)
                put("p60", r.final60)
                put("p100", r.total100)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun deserializeSubjectRows(json: String): List<SubjectStudentRow> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val list = ArrayList<SubjectStudentRow>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    SubjectStudentRow(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        rowNo = obj.optInt("rowNo", i + 1),
                        studentName = obj.optString("name", ""),
                        sex = obj.optString("sex", ""),
                        age = obj.optString("age", ""),
                        test1 = obj.optString("t1", ""),
                        test2 = obj.optString("t2", ""),
                        groupAssign = obj.optString("ga", ""),
                        test3 = obj.optString("t3", ""),
                        test4 = obj.optString("t4", ""),
                        total40 = obj.optString("p40", ""),
                        final60 = obj.optString("p60", ""),
                        total100 = obj.optString("p100", "")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeSubjects(subjects: List<String>): String {
        val arr = JSONArray()
        subjects.forEach { arr.put(it) }
        return arr.toString()
    }

    fun deserializeSubjects(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val list = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotEmpty()) list.add(s)
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun recalculateHomeroomRow(row: HomeroomArchiveRow, subjects: List<String>): HomeroomArchiveRow {
        val numericScores = subjects.mapNotNull { sub ->
            parseNumericOrNull(row.scores[sub].orEmpty())
        }
        if (numericScores.isEmpty()) {
            return row.copy(totalScore = "", averageScore = "")
        }
        val total = numericScores.sum()
        val avg = total / numericScores.size
        return row.copy(
            totalScore = formatScoreNumber(total),
            averageScore = formatScoreNumber(avg)
        )
    }

    fun recomputeHomeroomRanks(rows: List<HomeroomArchiveRow>): List<HomeroomArchiveRow> {
        val rankedPairs = rows.mapIndexed { idx, r ->
            idx to (parseNumericOrNull(r.totalScore) ?: -1.0)
        }.filter { it.second >= 0.0 }
            .sortedByDescending { it.second }

        val rankByIndex = mutableMapOf<Int, String>()
        var currentRank = 0
        var lastScore: Double? = null
        rankedPairs.forEachIndexed { orderIdx, (rowIdx, score) ->
            if (lastScore == null || kotlin.math.abs(score - lastScore!!) > 0.001) {
                currentRank = orderIdx + 1
                lastScore = score
            }
            rankByIndex[rowIdx] = currentRank.toString()
        }

        return rows.mapIndexed { idx, row ->
            row.copy(
                rowNo = idx + 1,
                rank = rankByIndex[idx] ?: row.rank
            )
        }
    }

    fun serializeHomeroomRows(rows: List<HomeroomArchiveRow>): String {
        val arr = JSONArray()
        rows.forEachIndexed { idx, r ->
            val scoresObj = JSONObject()
            r.scores.forEach { (k, v) -> scoresObj.put(k, v) }
            val obj = JSONObject().apply {
                put("id", r.id)
                put("rowNo", idx + 1)
                put("name", r.studentName)
                put("scores", scoresObj)
                put("total", r.totalScore)
                put("avg", r.averageScore)
                put("rank", r.rank)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun deserializeHomeroomRows(json: String): List<HomeroomArchiveRow> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val list = ArrayList<HomeroomArchiveRow>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val scoresObj = obj.optJSONObject("scores")
                val scoresMap = linkedMapOf<String, String>()
                if (scoresObj != null) {
                    val keys = scoresObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        scoresMap[k] = scoresObj.optString(k, "")
                    }
                }
                list.add(
                    HomeroomArchiveRow(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        rowNo = obj.optInt("rowNo", i + 1),
                        studentName = obj.optString("name", ""),
                        scores = scoresMap,
                        totalScore = obj.optString("total", ""),
                        averageScore = obj.optString("avg", ""),
                        rank = obj.optString("rank", "")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}
