package com.example.data.local

import com.example.data.model.TeacherSectionCodeEntity
import java.security.MessageDigest

object TeacherAuthHelper {

    val GRADES = listOf("9", "10", "11", "12")

    private val DEFAULT_SECTIONS_BY_GRADE: Map<String, List<String>> = mapOf(
        "9" to listOf("A", "B", "C", "D", "E", "F", "G", "H", "I"),
        "10" to listOf("A", "B", "C", "D", "E", "F", "G"),
        "11" to listOf("A", "B", "C", "D", "E", "F", "G", "H", "I"),
        "12" to listOf("A", "B", "C", "D", "E", "F")
    )

    fun sectionsForGrade(grade: String, dynamicSections: Collection<String> = emptyList()): List<String> {
        val cleanGrade = grade.trim()
        val defaults = DEFAULT_SECTIONS_BY_GRADE[cleanGrade] ?: listOf("A", "B", "C", "D", "E", "F")
        val merged = linkedSetOf<String>()
        merged.addAll(defaults)
        dynamicSections
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .sorted()
            .forEach { merged.add(it) }
        return merged.toList()
    }

    fun sectionKey(grade: String, section: String): String {
        return "${grade.trim()}_${section.trim().uppercase()}"
    }

    /**
     * Deterministic, non-trivial unique secret teacher access code per Grade+Section.
     * Format: e.g. "WT9A482" (unique per class, no ambiguous 0/O characters).
     */
    fun defaultAccessCode(grade: String, section: String): String {
        val g = grade.trim()
        val s = section.trim().uppercase()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("wag_seyum_homeroom_${g}_${s}_2025".toByteArray(Charsets.UTF_8))
        val num = (((digest[0].toInt() and 0xFF) shl 8) or (digest[1].toInt() and 0xFF)) % 900 + 100
        return "WT${g}${s}${num}"
    }

    fun getAllDefaultTeacherCodes(): List<TeacherSectionCodeEntity> {
        val now = System.currentTimeMillis()
        val list = mutableListOf<TeacherSectionCodeEntity>()
        for (grade in GRADES) {
            for (section in sectionsForGrade(grade)) {
                list.add(
                    TeacherSectionCodeEntity(
                        id = sectionKey(grade, section),
                        grade = grade,
                        section = section,
                        accessCode = defaultAccessCode(grade, section),
                        updatedAt = now
                    )
                )
            }
        }
        return list
    }

    fun normalizeCode(code: String): String {
        return code.trim().uppercase()
    }

    fun generateNextStudentCode(
        grade: String,
        section: String,
        existingCodes: Set<String>
    ): String {
        val g = grade.trim()
        val s = section.trim().uppercase()
        val normalizedExisting = existingCodes.map { normalizeCode(it) }.toHashSet()
        var index = 1
        while (true) {
            val candidate = "$g$s-${index.toString().padStart(2, '0')}"
            if (normalizeCode(candidate) !in normalizedExisting) {
                return candidate
            }
            index++
        }
    }
}
