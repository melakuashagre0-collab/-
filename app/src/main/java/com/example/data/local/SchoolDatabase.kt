package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import com.example.data.model.AdminUserEntity
import com.example.data.model.AnnouncementEntity
import com.example.data.model.HomeroomArchiveSheetEntity
import com.example.data.model.SchoolRuleEntity
import com.example.data.model.StudentEntity
import com.example.data.model.StudentNoteEntity
import com.example.data.model.StudentResultEntity
import com.example.data.model.SubjectGradeSheetEntity
import com.example.data.model.SubjectTeacherEntity
import com.example.data.model.TeacherSectionCodeEntity
import com.example.data.model.TextbookEntity
import com.example.data.model.UsefulLinkEntity
import com.example.util.PdfHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

@Database(
    entities = [
        StudentEntity::class,
        AnnouncementEntity::class,
        SchoolRuleEntity::class,
        AdminUserEntity::class,
        TextbookEntity::class,
        UsefulLinkEntity::class,
        StudentNoteEntity::class,
        StudentResultEntity::class,
        TeacherSectionCodeEntity::class,
        SubjectTeacherEntity::class,
        SubjectGradeSheetEntity::class,
        HomeroomArchiveSheetEntity::class
    ],
    version = 15,
    exportSchema = false
)
abstract class SchoolDatabase : RoomDatabase() {

    abstract fun schoolDao(): SchoolDao

    companion object {
        @Volatile
        private var INSTANCE: SchoolDatabase? = null

        private val populateMutex = Mutex()

        @Volatile
        private var hasPopulatedOnce = false

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `student_notes` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `colorIndex` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE announcements ADD COLUMN localImagePath TEXT")
                db.execSQL("ALTER TABLE announcements ADD COLUMN voiceUrl TEXT")
                db.execSQL("ALTER TABLE announcements ADD COLUMN localVoicePath TEXT")
                db.execSQL("ALTER TABLE announcements ADD COLUMN voiceDurationSec INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_11_12: Migration = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `student_results` (
                        `id` TEXT NOT NULL,
                        `studentCode` TEXT NOT NULL,
                        `studentName` TEXT NOT NULL,
                        `grade` TEXT NOT NULL,
                        `section` TEXT NOT NULL,
                        `totalScore` TEXT NOT NULL,
                        `averageScore` TEXT NOT NULL,
                        `rank` TEXT NOT NULL,
                        `passed` INTEGER NOT NULL,
                        `isPublished` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `teacher_section_codes` (
                        `id` TEXT NOT NULL,
                        `grade` TEXT NOT NULL,
                        `section` TEXT NOT NULL,
                        `accessCode` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_12_13: Migration = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subject_teachers` (
                        `id` TEXT NOT NULL,
                        `teacherName` TEXT NOT NULL,
                        `accessCode` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subject_grade_sheets` (
                        `id` TEXT NOT NULL,
                        `academicYear` TEXT NOT NULL,
                        `grade` TEXT NOT NULL,
                        `section` TEXT NOT NULL,
                        `subjectName` TEXT NOT NULL,
                        `teacherId` TEXT NOT NULL,
                        `teacherName` TEXT NOT NULL,
                        `teacherCode` TEXT NOT NULL,
                        `rowsJson` TEXT NOT NULL,
                        `isPublished` INTEGER NOT NULL,
                        `isLocked` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `homeroom_archive_sheets` (
                        `id` TEXT NOT NULL,
                        `academicYear` TEXT NOT NULL,
                        `grade` TEXT NOT NULL,
                        `section` TEXT NOT NULL,
                        `subjectsJson` TEXT NOT NULL,
                        `rowsJson` TEXT NOT NULL,
                        `isPublished` INTEGER NOT NULL,
                        `isLocked` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_13_14: Migration = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subject_grade_sheets ADD COLUMN semester TEXT NOT NULL DEFAULT '1'")
                db.execSQL("ALTER TABLE homeroom_archive_sheets ADD COLUMN semester TEXT NOT NULL DEFAULT '1'")
            }
        }

        val MIGRATION_14_15: Migration = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE announcements ADD COLUMN wordDocUrl TEXT")
                db.execSQL("ALTER TABLE announcements ADD COLUMN wordFileName TEXT")
                db.execSQL("ALTER TABLE announcements ADD COLUMN wordFileSize TEXT")
                db.execSQL("ALTER TABLE announcements ADD COLUMN localWordPath TEXT")
            }
        }

        fun getInstance(context: Context): SchoolDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SchoolDatabase::class.java,
                    "wag_sium_school.db"
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15)
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                getInstance(context).populateInitialData(context)
                            }
                        }

                        override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
                            super.onDestructiveMigration(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                getInstance(context).populateInitialData(context)
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    suspend fun populateInitialData(context: Context) = populateMutex.withLock {
        if (hasPopulatedOnce) return@withLock

        val prefs = context.applicationContext.getSharedPreferences("school_seed_prefs", Context.MODE_PRIVATE)
        val dao = schoolDao()

        val seedVersion = prefs.getInt("seed_version", 0)

        // Fast-path on subsequent cold starts: a single COUNT query (~1ms)
        if (seedVersion == 12 && dao.getStudentCountDirect() >= 1761) {
            if (dao.countTeacherSectionCodes() == 0) {
                dao.insertTeacherSectionCodes(TeacherAuthHelper.getAllDefaultTeacherCodes())
            }
            hasPopulatedOnce = true
            return@withLock
        }

        // Batch ALL initial seeding into ONE atomic SQLite transaction
        // (1 disk fsync + 1 Flow emission instead of 20+ separate writes!)
        this.withTransaction {
            // 1. Ensure default Admin: user=wag@siyum password=wag@123
            if (dao.countAdmin() == 0) {
                dao.insertAdmin(
                    AdminUserEntity(
                        id = 1,
                        username = "wag@siyum",
                        password = "wag@123"
                    )
                )
            }

            // 2. Populate Grade 9 Official Students (506 students across sections A-I)
            if (dao.getStudentCountForGrade("9") < 506) {
                dao.deleteStudentsByGrade("9")
                dao.insertStudents(Grade9StudentsData.getGrade9Students())
            }

            // 3. Populate Grade 10 Official Students (400 students across sections A-G)
            if (dao.getStudentCountForGrade("10") < 400) {
                dao.deleteStudentsByGrade("10")
                dao.insertStudents(Grade10StudentsData.getGrade10Students())
            }

            // 4. Populate Grade 11 Official Students (492 students across sections A-I)
            if (dao.getStudentCountForGrade("11") < 492) {
                dao.deleteStudentsByGrade("11")
                dao.insertStudents(Grade11StudentsData.getGrade11Students())
            }

            // 5. Populate Grade 12 Official Students (363 students across sections A-F)
            if (dao.getStudentCountForGrade("12") < 363) {
                dao.deleteStudentsByGrade("12")
                dao.insertStudents(Grade12StudentsData.getGrade12Students())
            }

        // 3. Populate Initial Announcements if empty
        if (dao.getAnnouncementCountDirect() == 0) {
            val now = System.currentTimeMillis()
            val initialAnnouncements = listOf(
                AnnouncementEntity(
                    id = "ann-1",
                    title = "የ2017 ዓ.ም ትምህርት ምዝገባና መጀመሪያ ቀን",
                    text = "ውድ የዋግ ስዩም አድማሱ ትምህርት ቤት ተማሪዎችና ወላጆች በሙሉ፡ የ2017 ዓ.ም የትምህርት ዘመን ምዝገባ ተጠናቆ መደበኛ ትምህርት የሚጀመር መሆኑን አውቃችሁ ከወዲሁ አስፈላጊውን የትምህርት ቁሳቁስና ዩኒፎርም እንድታሟሉ እናሳውቃለን።",
                    targetGrade = "all",
                    targetSection = "all",
                    createdAt = now,
                    updatedAt = now
                ),
                AnnouncementEntity(
                    id = "ann-2",
                    title = "የ12ኛ ክፍል ተማሪዎች የማጠናከሪያ ትምህርት ፕሮግራም",
                    text = "ለ12ኛ ክፍል ተማሪዎች በሙሉ፡ ለብሔራዊ ፈተና ዝግጅት የሚረዳ ቅዳሜ እና እሁድ የሚሰጠው ልዩ የማጠናከሪያ ትምህርት (Tutorial) ከጠዋቱ 2:30 ጀምሮ ይሰጣል። ሁሉም ተማሪ በሰዓቱ እንዲገኝ።",
                    targetGrade = "12",
                    targetSection = "all",
                    createdAt = now - 3600_000 * 24,
                    updatedAt = now - 3600_000 * 24
                ),
                AnnouncementEntity(
                    id = "ann-3",
                    title = "የትምህርት ቤት ጽዳትና የተፈጥሮ ልማት ቀን",
                    text = "ለሁሉም ተማሪዎች፡ አርብ ከሰዓት በኋላ የትምህርት ቤታችን ቅጥር ግቢ ጽዳትና የችግኝ እንክብካቤ ስለሚካሄድ ሁሉም ተማሪ በንቃት እንዲሳተፍ ጥሪ ቀርቧል።",
                    targetGrade = "all",
                    targetSection = "all",
                    createdAt = now - 3600_000 * 48,
                    updatedAt = now - 3600_000 * 48
                )
            )
            dao.insertAnnouncements(initialAnnouncements)
        }

        // 4. Populate or upgrade Official 21 School Rules (preserving any custom admin rules)
        val existingRuleIds = dao.getRuleIdsDirect().toSet()
        val shouldSeedOfficialRules = dao.getRuleCountDirect() == 0 ||
            seedVersion < 12 ||
            OfficialRulesData.LEGACY_DEFAULT_RULE_IDS.any { it in existingRuleIds }

        if (shouldSeedOfficialRules) {
            OfficialRulesData.LEGACY_DEFAULT_RULE_IDS.forEach { legacyId ->
                if (legacyId in existingRuleIds) {
                    dao.deleteRuleById(legacyId)
                }
            }
            dao.insertRules(OfficialRulesData.getOfficialRules())
        }

        // 5. Purge any sample textbooks (real textbooks will be uploaded by school admin)
        dao.deleteSampleTextbooks()

        // 6. Populate Initial Useful Links if empty
        if (dao.countUsefulLinks() == 0) {
            val now = System.currentTimeMillis()
            val initialLinks = listOf(
                UsefulLinkEntity(
                    id = "link-1",
                    title = "የትምህርት ሚኒስቴር (Ministry of Education)",
                    url = "https://moe.gov.et",
                    description = "የኢትዮጵያ የትምህርት ሚኒስቴር ይፋዊ ድረ-ገጽ እና የትምህርት መመሪያዎች",
                    category = "ትምህርት ሚኒስቴር",
                    createdAt = now
                ),
                UsefulLinkEntity(
                    id = "link-2",
                    title = "የፈተናዎችና ምዘና አገልግሎት (EAES Results)",
                    url = "https://eaes.et",
                    description = "የ12ኛ ክፍል እና የ10ኛ ክፍል የብሔራዊ ፈተና ውጤት መመልከቻ ይፋዊ ፖርታል",
                    category = "ፈተና ውጤት",
                    createdAt = now - 1000
                ),
                UsefulLinkEntity(
                    id = "link-3",
                    title = "የትምህርት ፖርታል (e-Learning Portal)",
                    url = "https://app.eaes.et",
                    description = "የኦንላይን ምዘና እና የተማሪዎች መረጃ ፖርታል",
                    category = "ፈተና ውጤት",
                    createdAt = now - 2000
                ),
                UsefulLinkEntity(
                    id = "link-4",
                    title = "የትምህርት ቤት ቴሌግራም ቻናል (Telegram Channel)",
                    url = "https://t.me",
                    description = "የትምህርት ቤታችን ይፋዊ የቴሌግራም ቻናል ለፈጣን ማሳወቂያዎችና መረጃዎች",
                    category = "ማህበራዊ ሚዲያ",
                    createdAt = now - 3000
                ),
                UsefulLinkEntity(
                    id = "link-5",
                    title = "የትምህርት ቪዲዮዎች (Khan Academy & YouTube)",
                    url = "https://www.khanacademy.org",
                    description = "የሂሳብ፣ የሳይንስ እና የፊዚክስ ትምህርታዊ ቪዲዮዎች እና መልመጃዎች",
                    category = "ትምህርታዊ ግብዓቶች",
                    createdAt = now - 4000
                )
            )
            dao.insertUsefulLinks(initialLinks)
            }

            // 7. Ensure per-section homeroom teacher secret codes exist
            if (dao.countTeacherSectionCodes() == 0) {
                dao.insertTeacherSectionCodes(TeacherAuthHelper.getAllDefaultTeacherCodes())
            }
        }
        prefs.edit().putInt("seed_version", 12).apply()
        hasPopulatedOnce = true
    }
}

