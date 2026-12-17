package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Immutable
data class GradeCount(
    val grade: String,
    val count: Int
)

@Immutable
data class SectionCount(
    val section: String,
    val count: Int
)

@Immutable
@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val grade: String,
    val section: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val text: String,
    val imageUrl: String? = null,
    val localImagePath: String? = null,
    val voiceUrl: String? = null,
    val localVoicePath: String? = null,
    val voiceDurationSec: Int = 0,
    val wordDocUrl: String? = null,
    val wordFileName: String? = null,
    val wordFileSize: String? = null,
    val localWordPath: String? = null,
    val targetGrade: String = "all", // "all", "9", "10", "11", "12"
    val targetSection: String = "all", // "all", "A"-"I"
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "school_rules")
data class SchoolRuleEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /**
     * Extracts the rule text content (excluding explicit penalty markers).
     */
    fun getCleanRuleText(): String {
        return if (text.contains("\n[PENALTY]")) {
            text.split("\n[PENALTY]", limit = 2)[0].trim()
        } else if (text.contains("[PENALTY]")) {
            text.split("[PENALTY]", limit = 2)[0].trim()
        } else {
            text.trim()
        }
    }

    /**
     * Extracts the penalty details (የቅጣት መጠንና እርምጃ).
     * If not explicitly specified by admin, provides intelligent standard disciplinary guidelines.
     */
    fun getPenaltyText(): String {
        if (text.contains("\n[PENALTY]")) {
            val extracted = text.split("\n[PENALTY]", limit = 2).getOrNull(1)?.trim()
            if (!extracted.isNullOrBlank()) return extracted
        }
        if (text.contains("[PENALTY]")) {
            val extracted = text.split("[PENALTY]", limit = 2).getOrNull(1)?.trim()
            if (!extracted.isNullOrBlank()) return extracted
        }

        // Standard smart defaults based on the rule title/content if no custom penalty set
        val lower = (title + " " + text).lowercase()
        return when {
            lower.contains("ሰዓት") || lower.contains("ማርፈድ") || lower.contains("time") ->
                "• ደረጃ 1፦ የመጀመሪያ የቃል ማስጠንቀቂያና በስነ-ስርዓት መዝገብ መመዝገብ\n• ደረጃ 2፦ ለ3 ተከታታይ ቀናት ካረፈደ ወላጅ ተጠርቶ ማስፈረም\n• ደረጃ 3፦ ከትምህርት ቤት ቅጥር ግቢ ለ1 ሳምንት መታገድ"

            lower.contains("ዩኒፎርም") || lower.contains("ልብስ") || lower.contains("uniform") ->
                "• ደረጃ 1፦ ያለ ዩኒፎርም ወደ ክፍል አለመግባት እና ወዲያውኑ እንዲያስተካክል ማድረግ\n• ደረጃ 2፦ ድጋሚ ከተደጋገመ የጽሑፍ ማስጠንቀቂያ በግል ማህደሩ ላይ ማስቀመጥ\n• ደረጃ 3፦ ወላጅ ጠርቶ ቃል ማስገባት"

            lower.contains("ስልክ") || lower.contains("ሞባይል") || lower.contains("phone") ->
                "• ደረጃ 1፦ ስልኩ በዲሲፕሊን ኮሚቴው ወዲያውኑ ይወረሳል\n• ደረጃ 2፦ ስልኩ የሚመለሰው ለተማሪው ወላጅ ብቻ ሲሆን ተማሪው የጽሁፍ ቃል ይገባል\n• ደረጃ 3፦ ለሁለተኛ ጊዜ ከተደገመ ስልኩ እስከ ሴሚስተሩ መጨረሻ ይታገዳል"

            lower.contains("ንብረት") || lower.contains("መስበር") || lower.contains("መጉዳት") ->
                "• ደረጃ 1፦ የወደመውን ንብረት ወጪ ሙሉ በሙሉ በተማሪው ወላጅ መተካት\n• ደረጃ 2፦ የጽዳትና የህብረተሰብ አገልግሎት ስራ ለ3 ቀናት መስራት\n• ደረጃ 3፦ ተደጋጋሚ ከሆነ የዲሲፕሊን ቅጣት እና ከትምህርት ቤት ማገድ"

            lower.contains("ፈተና") || lower.contains("ኩረጃ") || lower.contains("ማጭበርበር") ->
                "• ደረጃ 1፦ የፈተና ውጤቱ ወዲያውኑ ዜሮ (0) ይደረጋል\n• ደረጃ 2፦ በዲሲፕሊን ኮሚቴ መዝገብ ላይ ጥቁር ምልክት ይቀመጣል\n• ደረጃ 3፦ ተማሪው ከትምህርት ቤት እስከ 1 ዓመት ሊታገድ ይችላል"

            lower.contains("ፀብ") || lower.contains("ድብድብ") || lower.contains("ስድብ") ->
                "• ደረጃ 1፦ ለ2 ሳምንት ከትምህርት ቤት መታገድ እና ወላጅ መጥራት\n• ደረጃ 2፦ የመጨረሻ የጽሑፍ ማስጠንቀቂያ መሰጠት\n• ደረጃ 3፦ ከትምህርት ቤቱ ሙሉ በሙሉ መሰናበት (Dismissal)"

            else ->
                "• ደረጃ 1፦ የቃል ምክር እና ማስጠንቀቂያ መስጠት\n• ደረጃ 2፦ ወላጅ አስጠርቶ ውይይት ማድረግና በጽሑፍ ማስፈረም\n• ደረጃ 3፦ በዲሲፕሊን ኮሚቴው ውሳኔ መሰረት ተገቢውን እርምጃ መውሰድ"
        }
    }
}

@Immutable
@Entity(tableName = "admin_user")
data class AdminUserEntity(
    @PrimaryKey
    val id: Int = 1,
    val username: String = "wag@siyum",
    val password: String = "wag@123",
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "textbooks")
data class TextbookEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subject: String,
    val grade: String, // "9", "10", "11", "12"
    val fileName: String,
    val fileSizeFormatted: String = "3.5 MB",
    val localFilePath: String? = null,
    val isDownloaded: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "useful_links")
data class UsefulLinkEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val description: String = "",
    val category: String = "አጠቃላይ", // "ትምህርት", "ፈተና", "Telegram", "YouTube", "ድህረ-ገጽ"
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "student_notes")
data class StudentNoteEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val subject: String = "አጠቃላይ",
    val colorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "student_results")
data class StudentResultEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val studentCode: String,
    val studentName: String,
    val grade: String,
    val section: String,
    val totalScore: String,
    val averageScore: String,
    val rank: String,
    val passed: Boolean,
    val isPublished: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "teacher_section_codes")
data class TeacherSectionCodeEntity(
    @PrimaryKey
    val id: String, // e.g. "9_A"
    val grade: String,
    val section: String,
    val accessCode: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "subject_teachers")
data class SubjectTeacherEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val teacherName: String,
    val accessCode: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "subject_grade_sheets")
data class SubjectGradeSheetEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val academicYear: String, // e.g. "2019", "2020", ...
    val semester: String = "1", // "1" = 1st Semester, "2" = 2nd Semester
    val grade: String,        // "9".."12"
    val section: String,      // "A".."I"
    val subjectName: String,
    val teacherId: String,
    val teacherName: String,
    val teacherCode: String,
    val rowsJson: String,
    val isPublished: Boolean = false,
    val isLocked: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "homeroom_archive_sheets")
data class HomeroomArchiveSheetEntity(
    @PrimaryKey
    val id: String, // e.g. "hr_2019_sem1_9_A"
    val academicYear: String,
    val semester: String = "1", // "1" = 1st Semester, "2" = 2nd Semester
    val grade: String,
    val section: String,
    val subjectsJson: String,
    val rowsJson: String,
    val isPublished: Boolean = false,
    val isLocked: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

