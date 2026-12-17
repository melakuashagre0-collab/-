package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AdminUserEntity
import com.example.data.model.AnnouncementEntity
import com.example.data.model.GradeCount
import com.example.data.model.HomeroomArchiveSheetEntity
import com.example.data.model.SchoolRuleEntity
import com.example.data.model.SectionCount
import com.example.data.model.StudentEntity
import com.example.data.model.StudentResultEntity
import com.example.data.model.SubjectGradeSheetEntity
import com.example.data.model.SubjectTeacherEntity
import com.example.data.model.TeacherSectionCodeEntity
import com.example.data.model.TextbookEntity
import com.example.data.model.UsefulLinkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SchoolDao {

    // Students
    @Query("SELECT * FROM students ORDER BY grade ASC, section ASC, name ASC")
    fun getAllStudentsFlow(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY grade ASC, section ASC, name ASC")
    suspend fun getAllStudentsDirect(): List<StudentEntity>

    @Query("SELECT * FROM students WHERE TRIM(grade) = TRIM(:grade) AND UPPER(TRIM(section)) = UPPER(TRIM(:section)) ORDER BY name ASC")
    fun getStudentsByGradeAndSectionFlow(grade: String, section: String): Flow<List<StudentEntity>>

    @Query("SELECT TRIM(grade) AS grade, COUNT(*) AS count FROM students GROUP BY TRIM(grade)")
    fun getGradeCountsFlow(): Flow<List<GradeCount>>

    @Query("SELECT UPPER(TRIM(section)) AS section, COUNT(*) AS count FROM students WHERE TRIM(grade) = TRIM(:grade) GROUP BY UPPER(TRIM(section))")
    fun getSectionCountsForGradeFlow(grade: String): Flow<List<SectionCount>>

    @Query("SELECT COUNT(*) FROM students")
    fun getStudentCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM students")
    suspend fun getStudentCountDirect(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: StudentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(students: List<StudentEntity>)

    @Update
    suspend fun updateStudent(student: StudentEntity)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteStudentById(id: String)

    @Query("DELETE FROM students WHERE id IN (:ids)")
    suspend fun deleteStudentsByIds(ids: List<String>)

    @Query("DELETE FROM students WHERE id NOT IN (:validIds)")
    suspend fun deleteStudentsNotIn(validIds: List<String>)

    @Query("DELETE FROM students WHERE grade = :grade AND id NOT IN (:validIds)")
    suspend fun deleteStudentsByGradeNotIn(grade: String, validIds: List<String>)

    @Query("DELETE FROM students WHERE grade = :grade")
    suspend fun deleteStudentsByGrade(grade: String)

    @Query("SELECT COUNT(*) FROM students WHERE grade = :grade")
    suspend fun getStudentCountForGrade(grade: String): Int

    @Query("DELETE FROM students")
    suspend fun deleteAllStudents()

    // Announcements
    @Query("SELECT * FROM announcements ORDER BY createdAt DESC")
    fun getAllAnnouncementsFlow(): Flow<List<AnnouncementEntity>>

    @Query("SELECT COUNT(*) FROM announcements")
    fun getAnnouncementCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM announcements")
    suspend fun getAnnouncementCountDirect(): Int

    @Query("SELECT id FROM announcements")
    suspend fun getAnnouncementIdsDirect(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: AnnouncementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncements(announcements: List<AnnouncementEntity>)

    @Update
    suspend fun updateAnnouncement(announcement: AnnouncementEntity)

    @Query("SELECT * FROM announcements")
    suspend fun getAllAnnouncementsDirect(): List<AnnouncementEntity>

    @Query("UPDATE announcements SET localImagePath = :localPath WHERE id = :id")
    suspend fun updateAnnouncementLocalImage(id: String, localPath: String?)

    @Query("UPDATE announcements SET localVoicePath = :localPath WHERE id = :id")
    suspend fun updateAnnouncementLocalVoice(id: String, localPath: String?)

    @Query("UPDATE announcements SET localWordPath = :localPath WHERE id = :id")
    suspend fun updateAnnouncementLocalWord(id: String, localPath: String?)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteAnnouncementById(id: String)

    @Query("DELETE FROM announcements WHERE id NOT IN (:validIds)")
    suspend fun deleteAnnouncementsNotIn(validIds: List<String>)

    @Query("DELETE FROM announcements")
    suspend fun deleteAllAnnouncements()

    // Rules
    @Query("SELECT * FROM school_rules ORDER BY createdAt ASC")
    fun getAllRulesFlow(): Flow<List<SchoolRuleEntity>>

    @Query("SELECT * FROM school_rules ORDER BY createdAt ASC")
    suspend fun getAllRulesDirect(): List<SchoolRuleEntity>

    @Query("SELECT COUNT(*) FROM school_rules")
    fun getRuleCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM school_rules")
    suspend fun getRuleCountDirect(): Int

    @Query("SELECT id FROM school_rules")
    suspend fun getRuleIdsDirect(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: SchoolRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRules(rules: List<SchoolRuleEntity>)

    @Update
    suspend fun updateRule(rule: SchoolRuleEntity)

    @Query("DELETE FROM school_rules WHERE id = :id")
    suspend fun deleteRuleById(id: String)

    @Query("DELETE FROM school_rules WHERE id NOT IN (:validIds)")
    suspend fun deleteRulesNotIn(validIds: List<String>)

    @Query("DELETE FROM school_rules")
    suspend fun deleteAllRules()

    // Admin Credentials
    @Query("SELECT * FROM admin_user WHERE id = 1 LIMIT 1")
    fun getAdminCredentialsFlow(): Flow<AdminUserEntity?>

    @Query("SELECT * FROM admin_user WHERE id = 1 LIMIT 1")
    suspend fun getAdminCredentialsDirect(): AdminUserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdmin(admin: AdminUserEntity)

    @Update
    suspend fun updateAdmin(admin: AdminUserEntity)

    @Query("SELECT COUNT(*) FROM admin_user")
    suspend fun countAdmin(): Int

    // Textbooks (PDF Books for Grade 9, 10, 11, 12)
    @Query("SELECT * FROM textbooks ORDER BY grade ASC, subject ASC, title ASC")
    fun getAllTextbooksFlow(): Flow<List<TextbookEntity>>

    @Query("SELECT * FROM textbooks WHERE grade = :grade ORDER BY subject ASC, title ASC")
    fun getTextbooksByGradeFlow(grade: String): Flow<List<TextbookEntity>>

    @Query("SELECT * FROM textbooks WHERE id = :id LIMIT 1")
    suspend fun getTextbookById(id: String): TextbookEntity?

    @Query("SELECT COUNT(*) FROM textbooks")
    fun getTextbookCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM textbooks")
    suspend fun getTextbookCountDirect(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTextbook(textbook: TextbookEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTextbooks(textbooks: List<TextbookEntity>)

    @Update
    suspend fun updateTextbook(textbook: TextbookEntity)

    @Query("UPDATE textbooks SET isDownloaded = :isDownloaded, localFilePath = :localPath WHERE id = :id")
    suspend fun updateTextbookDownloaded(id: String, isDownloaded: Boolean, localPath: String?)

    @Query("SELECT * FROM textbooks")
    suspend fun getAllTextbooksDirect(): List<TextbookEntity>

    @Query("DELETE FROM textbooks WHERE id = :id")
    suspend fun deleteTextbookById(id: String)

    @Query("DELETE FROM textbooks WHERE id IN ('book-9-math', 'book-9-phys', 'book-9-bio', 'book-9-eng', 'book-10-chem', 'book-10-math', 'book-10-phys', 'book-11-phys', 'book-11-chem', 'book-11-math', 'book-12-math', 'book-12-phys', 'book-12-eng') OR id LIKE '%sample%'")
    suspend fun deleteSampleTextbooks(): Int

    @Query("DELETE FROM textbooks WHERE id NOT IN (:validIds)")
    suspend fun deleteTextbooksNotIn(validIds: List<String>)

    @Query("DELETE FROM textbooks")
    suspend fun deleteAllTextbooks(): Int

    // Useful Links
    @Query("SELECT * FROM useful_links ORDER BY createdAt DESC")
    fun getAllUsefulLinksFlow(): Flow<List<UsefulLinkEntity>>

    @Query("SELECT * FROM useful_links ORDER BY createdAt DESC")
    suspend fun getAllUsefulLinksDirect(): List<UsefulLinkEntity>

    @Query("SELECT COUNT(*) FROM useful_links")
    fun getUsefulLinkCountFlow(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsefulLink(link: UsefulLinkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsefulLinks(links: List<UsefulLinkEntity>)

    @Update
    suspend fun updateUsefulLink(link: UsefulLinkEntity)

    @Query("DELETE FROM useful_links WHERE id = :id")
    suspend fun deleteUsefulLinkById(id: String)

    @Query("DELETE FROM useful_links WHERE id NOT IN (:validIds)")
    suspend fun deleteUsefulLinksNotIn(validIds: List<String>)

    @Query("DELETE FROM useful_links")
    suspend fun deleteAllUsefulLinks()

    @Query("SELECT COUNT(*) FROM useful_links")
    suspend fun countUsefulLinks(): Int

    @Query("SELECT id FROM useful_links")
    suspend fun getUsefulLinkIdsDirect(): List<String>

    // Student Notes (Note Book)
    @Query("SELECT * FROM student_notes ORDER BY updatedAt DESC")
    fun getAllNotesFlow(): Flow<List<com.example.data.model.StudentNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: com.example.data.model.StudentNoteEntity): Long

    @Update
    suspend fun updateNote(note: com.example.data.model.StudentNoteEntity)

    @Query("DELETE FROM student_notes WHERE id = :id")
    suspend fun deleteNoteById(id: String)

    // Student Results (Homeroom Teacher Publishing & Code-Only Lookup)
    @Query("SELECT * FROM student_results WHERE TRIM(grade) = TRIM(:grade) AND UPPER(TRIM(section)) = UPPER(TRIM(:section)) ORDER BY CAST(rank AS INTEGER) ASC, studentName ASC")
    fun getResultsForSectionFlow(grade: String, section: String): Flow<List<StudentResultEntity>>

    @Query("SELECT * FROM student_results WHERE TRIM(grade) = TRIM(:grade) AND UPPER(TRIM(section)) = UPPER(TRIM(:section)) ORDER BY CAST(rank AS INTEGER) ASC, studentName ASC")
    suspend fun getResultsForSectionDirect(grade: String, section: String): List<StudentResultEntity>

    @Query("SELECT * FROM student_results")
    suspend fun getAllResultsDirect(): List<StudentResultEntity>

    @Query("SELECT studentCode FROM student_results")
    suspend fun getAllStudentResultCodesDirect(): List<String>

    @Query("SELECT * FROM student_results WHERE UPPER(TRIM(studentCode)) = UPPER(TRIM(:code)) AND isPublished = 1 LIMIT 1")
    suspend fun getPublishedResultByCode(code: String): StudentResultEntity?

    @Query("SELECT * FROM student_results WHERE UPPER(TRIM(studentCode)) = UPPER(TRIM(:code)) LIMIT 1")
    suspend fun getAnyResultByCode(code: String): StudentResultEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentResult(result: StudentResultEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentResults(results: List<StudentResultEntity>)

    @Query("DELETE FROM student_results WHERE id = :id")
    suspend fun deleteStudentResultById(id: String)

    @Query("DELETE FROM student_results WHERE TRIM(grade) = TRIM(:grade) AND UPPER(TRIM(section)) = UPPER(TRIM(:section))")
    suspend fun deleteResultsForSection(grade: String, section: String)

    @Query("UPDATE student_results SET isPublished = :isPublished, updatedAt = :updatedAt WHERE TRIM(grade) = TRIM(:grade) AND UPPER(TRIM(section)) = UPPER(TRIM(:section))")
    suspend fun setSectionResultsPublished(grade: String, section: String, isPublished: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM student_results WHERE (TRIM(grade) || '_' || UPPER(TRIM(section))) NOT IN (:activeSectionKeys)")
    suspend fun deleteResultsNotInSectionKeys(activeSectionKeys: List<String>)

    @Query("DELETE FROM student_results")
    suspend fun deleteAllStudentResults()

    // Teacher Section Access Codes (Per Grade & Section)
    @Query("SELECT * FROM teacher_section_codes ORDER BY CAST(grade AS INTEGER) ASC, section ASC")
    fun getAllTeacherSectionCodesFlow(): Flow<List<TeacherSectionCodeEntity>>

    @Query("SELECT * FROM teacher_section_codes ORDER BY CAST(grade AS INTEGER) ASC, section ASC")
    suspend fun getAllTeacherSectionCodesDirect(): List<TeacherSectionCodeEntity>

    @Query("SELECT * FROM teacher_section_codes WHERE id = :id LIMIT 1")
    suspend fun getTeacherSectionCodeById(id: String): TeacherSectionCodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeacherSectionCode(code: TeacherSectionCodeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeacherSectionCodes(codes: List<TeacherSectionCodeEntity>)

    @Query("SELECT COUNT(*) FROM teacher_section_codes")
    suspend fun countTeacherSectionCodes(): Int

    // Subject Teachers Roster (Admin-managed ~200 teachers with name + code)
    @Query("SELECT * FROM subject_teachers ORDER BY teacherName ASC")
    fun getAllSubjectTeachersFlow(): Flow<List<SubjectTeacherEntity>>

    @Query("SELECT * FROM subject_teachers ORDER BY teacherName ASC")
    suspend fun getAllSubjectTeachersDirect(): List<SubjectTeacherEntity>

    @Query("SELECT * FROM subject_teachers WHERE UPPER(TRIM(accessCode)) = UPPER(TRIM(:code)) LIMIT 1")
    suspend fun getSubjectTeacherByCode(code: String): SubjectTeacherEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjectTeacher(teacher: SubjectTeacherEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjectTeachers(teachers: List<SubjectTeacherEntity>)

    @Query("DELETE FROM subject_teachers WHERE id = :id")
    suspend fun deleteSubjectTeacherById(id: String)

    @Query("DELETE FROM subject_teachers WHERE id NOT IN (:validIds)")
    suspend fun deleteSubjectTeachersNotIn(validIds: List<String>)

    @Query("DELETE FROM subject_teachers")
    suspend fun deleteAllSubjectTeachers()

    // Subject Teacher Grade Sheets (Permanent per Year + Semester + Grade + Section + Subject + Teacher)
    @Query("SELECT * FROM subject_grade_sheets ORDER BY academicYear DESC, semester ASC, CAST(grade AS INTEGER) ASC, section ASC, subjectName ASC")
    fun getAllSubjectGradeSheetsFlow(): Flow<List<SubjectGradeSheetEntity>>

    @Query("SELECT * FROM subject_grade_sheets ORDER BY updatedAt DESC")
    suspend fun getAllSubjectGradeSheetsDirect(): List<SubjectGradeSheetEntity>

    @Query("SELECT * FROM subject_grade_sheets WHERE teacherId = :teacherId OR UPPER(TRIM(teacherCode)) = UPPER(TRIM(:teacherCode)) ORDER BY updatedAt DESC")
    fun getSubjectGradeSheetsForTeacherFlow(teacherId: String, teacherCode: String): Flow<List<SubjectGradeSheetEntity>>

    @Query("SELECT * FROM subject_grade_sheets WHERE id = :id LIMIT 1")
    suspend fun getSubjectGradeSheetById(id: String): SubjectGradeSheetEntity?

    @Query("SELECT * FROM subject_grade_sheets WHERE academicYear = :year AND semester = :semester AND TRIM(grade) = TRIM(:grade) AND UPPER(TRIM(section)) = UPPER(TRIM(:section)) AND isPublished = 1 ORDER BY subjectName ASC, updatedAt DESC")
    fun getPublishedSubjectSheetsForArchiveFlow(year: String, grade: String, section: String, semester: String): Flow<List<SubjectGradeSheetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjectGradeSheet(sheet: SubjectGradeSheetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjectGradeSheets(sheets: List<SubjectGradeSheetEntity>)

    @Query("DELETE FROM subject_grade_sheets WHERE id = :id")
    suspend fun deleteSubjectGradeSheetById(id: String)

    @Query("DELETE FROM subject_grade_sheets WHERE isPublished = 1 AND id NOT IN (:validIds)")
    suspend fun deletePublishedSubjectSheetsNotIn(validIds: List<String>)

    @Query("DELETE FROM subject_grade_sheets WHERE isPublished = 1")
    suspend fun deleteAllPublishedSubjectSheets()

    // Homeroom Archive Summary Sheets (Permanent per Year + Semester + Grade + Section)
    @Query("SELECT * FROM homeroom_archive_sheets ORDER BY academicYear DESC, semester ASC, CAST(grade AS INTEGER) ASC, section ASC")
    fun getAllHomeroomArchiveSheetsFlow(): Flow<List<HomeroomArchiveSheetEntity>>

    @Query("SELECT * FROM homeroom_archive_sheets ORDER BY updatedAt DESC")
    suspend fun getAllHomeroomArchiveSheetsDirect(): List<HomeroomArchiveSheetEntity>

    @Query("SELECT * FROM homeroom_archive_sheets WHERE academicYear = :year AND semester = :semester AND TRIM(grade) = TRIM(:grade) AND UPPER(TRIM(section)) = UPPER(TRIM(:section)) LIMIT 1")
    suspend fun getHomeroomArchiveSheetDirect(year: String, grade: String, section: String, semester: String): HomeroomArchiveSheetEntity?

    suspend fun getHomeroomArchiveSheetDirect(year: String, grade: String, section: String): HomeroomArchiveSheetEntity? =
        getHomeroomArchiveSheetDirect(year, grade, section, "1")

    @Query("SELECT * FROM homeroom_archive_sheets WHERE TRIM(grade) = TRIM(:grade) AND UPPER(TRIM(section)) = UPPER(TRIM(:section)) ORDER BY academicYear DESC, semester ASC")
    fun getHomeroomArchiveSheetsForSectionFlow(grade: String, section: String): Flow<List<HomeroomArchiveSheetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeroomArchiveSheet(sheet: HomeroomArchiveSheetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeroomArchiveSheets(sheets: List<HomeroomArchiveSheetEntity>)

    @Query("DELETE FROM homeroom_archive_sheets WHERE id = :id")
    suspend fun deleteHomeroomArchiveSheetById(id: String)

    @Query("DELETE FROM homeroom_archive_sheets WHERE isPublished = 1 AND id NOT IN (:validIds)")
    suspend fun deletePublishedHomeroomSheetsNotIn(validIds: List<String>)

    @Query("DELETE FROM homeroom_archive_sheets WHERE isPublished = 1")
    suspend fun deleteAllPublishedHomeroomSheets()
}

