package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AcademicArchiveHelper
import com.example.data.local.HomeroomArchiveRow
import com.example.data.local.SchoolDatabase
import com.example.data.local.SubjectStudentRow
import com.example.data.local.TeacherAuthHelper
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
import com.example.data.remote.SupabaseSyncService
import com.example.notification.FcmHelper
import com.example.notification.NotificationHelper
import android.util.Log
import android.net.Uri
import com.example.util.AppUpdateStatus
import com.example.util.AppUpdateUiState
import com.example.util.AppUpdater
import com.example.util.ImageHelper
import com.example.util.NetworkMonitor
import com.example.util.PdfHelper
import com.example.util.UiPerformanceUtils
import com.example.util.UpdateCheckOutcome
import com.example.util.VoiceHelper
import com.example.util.WordDocHelper
import kotlinx.coroutines.Job
import java.io.File
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed class Screen {
    data object Welcome : Screen()
    data object Home : Screen()
    data object Grades : Screen()
    data class Sections(val grade: String) : Screen()
    data class Students(val grade: String, val section: String) : Screen()
    data object Announcements : Screen()
    data object Rules : Screen()
    data object UsefulLinks : Screen()
    data object Notes : Screen()
    data object StudentResults : Screen()
    data object PortalChooser : Screen()
    data object AdminLogin : Screen()
    data object AdminDashboard : Screen()
    data object TeacherSelectClass : Screen()
    data class TeacherResultsDashboard(val grade: String, val section: String) : Screen()
    data object SubjectTeacherAuth : Screen()
    data class SubjectTeacherDashboard(
        val teacherId: String,
        val teacherName: String,
        val teacherCode: String
    ) : Screen()
    data object BooksGrades : Screen()
    data class BooksList(val grade: String) : Screen()
    data class PdfReader(
        val bookId: String,
        val title: String,
        val filePath: String,
        val returnGrade: String,
        val returnToRules: Boolean = false
    ) : Screen()
}

sealed interface StudentResultLookupState {
    data object Idle : StudentResultLookupState
    data object Loading : StudentResultLookupState
    data class Found(val result: StudentResultEntity) : StudentResultLookupState
    data class NotFound(val searchedCode: String, val offlineHint: Boolean = false) : StudentResultLookupState
}

@Immutable
data class UploadProgressState(
    val isUploading: Boolean = false,
    val bookTitle: String = "",
    val progressPercent: Int = 0, // 1 to 100
    val uploadedMbFormatted: String = "",
    val totalMbFormatted: String = "",
    val statusMessage: String = "",
    val isCompleted: Boolean = false,
    val errorMessage: String? = null
)

@Immutable
data class AnnouncementUploadProgressState(
    val isUploading: Boolean = false,
    val progressPercent: Int = 0, // 1 to 100
    val statusMessage: String = "",
    val isCompleted: Boolean = false,
    val errorMessage: String? = null
)

@Immutable
data class AnnouncementMediaDownloadState(
    val announcementId: String = "",
    val isDownloading: Boolean = false,
    val progressPercent: Int = 0, // 1 to 100
    val isCompleted: Boolean = false,
    val errorMessage: String? = null
)

@Immutable
data class DownloadProgressState(
    val bookId: String = "",
    val isDownloading: Boolean = false,
    val progressPercent: Int = 0, // 1 to 100
    val downloadedMbFormatted: String = "",
    val totalMbFormatted: String = "",
    val statusMessage: String = "",
    val isCompleted: Boolean = false,
    val errorMessage: String? = null
)

class SchoolViewModel(application: Application) : AndroidViewModel(application) {

    private val db = SchoolDatabase.getInstance(application)
    private val dao = db.schoolDao()

    private val networkMonitor = NetworkMonitor(application)

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _currentScreen = MutableStateFlow<Screen>(Screen.Welcome)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _isAdminLoggedIn = MutableStateFlow(false)
    val isAdminLoggedIn: StateFlow<Boolean> = _isAdminLoggedIn.asStateFlow()

    private val _loggedInTeacherClass = MutableStateFlow<String?>(null) // e.g. "9_A"
    val loggedInTeacherClass: StateFlow<String?> = _loggedInTeacherClass.asStateFlow()

    private val _isTeacherAuthBusy = MutableStateFlow(false)
    val isTeacherAuthBusy: StateFlow<Boolean> = _isTeacherAuthBusy.asStateFlow()

    private val _isResultsCloudBusy = MutableStateFlow(false)
    val isResultsCloudBusy: StateFlow<Boolean> = _isResultsCloudBusy.asStateFlow()

    private val _loggedInSubjectTeacher = MutableStateFlow<SubjectTeacherEntity?>(null)
    val loggedInSubjectTeacher: StateFlow<SubjectTeacherEntity?> = _loggedInSubjectTeacher.asStateFlow()

    private val _matchedSubjectTeacherPreview = MutableStateFlow<SubjectTeacherEntity?>(null)
    val matchedSubjectTeacherPreview: StateFlow<SubjectTeacherEntity?> = _matchedSubjectTeacherPreview.asStateFlow()

    private val _isSubjectTeacherAuthBusy = MutableStateFlow(false)
    val isSubjectTeacherAuthBusy: StateFlow<Boolean> = _isSubjectTeacherAuthBusy.asStateFlow()

    private val _isArchiveCloudBusy = MutableStateFlow(false)
    val isArchiveCloudBusy: StateFlow<Boolean> = _isArchiveCloudBusy.asStateFlow()

    private val _studentResultLookupState = MutableStateFlow<StudentResultLookupState>(StudentResultLookupState.Idle)
    val studentResultLookupState: StateFlow<StudentResultLookupState> = _studentResultLookupState.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    // Upload & Download Progress states
    private val _uploadProgress = MutableStateFlow(UploadProgressState())
    val uploadProgress: StateFlow<UploadProgressState> = _uploadProgress.asStateFlow()

    private val _announcementUploadProgress = MutableStateFlow(AnnouncementUploadProgressState())
    val announcementUploadProgress: StateFlow<AnnouncementUploadProgressState> = _announcementUploadProgress.asStateFlow()

    private val _photoDownloadProgressMap = MutableStateFlow<Map<String, AnnouncementMediaDownloadState>>(emptyMap())
    val photoDownloadProgressMap: StateFlow<Map<String, AnnouncementMediaDownloadState>> = _photoDownloadProgressMap.asStateFlow()

    private val _voiceDownloadProgressMap = MutableStateFlow<Map<String, AnnouncementMediaDownloadState>>(emptyMap())
    val voiceDownloadProgressMap: StateFlow<Map<String, AnnouncementMediaDownloadState>> = _voiceDownloadProgressMap.asStateFlow()

    private val _wordDownloadProgressMap = MutableStateFlow<Map<String, AnnouncementMediaDownloadState>>(emptyMap())
    val wordDownloadProgressMap: StateFlow<Map<String, AnnouncementMediaDownloadState>> = _wordDownloadProgressMap.asStateFlow()

    private val _downloadProgressMap = MutableStateFlow<Map<String, DownloadProgressState>>(emptyMap())
    val downloadProgressMap: StateFlow<Map<String, DownloadProgressState>> = _downloadProgressMap.asStateFlow()

    private val initialAppVersion = AppUpdater.getCurrentVersionInfo(application)
    private val _appUpdateState = MutableStateFlow(
        AppUpdateUiState(
            status = AppUpdateStatus.Idle(
                currentVersionName = initialAppVersion.second,
                currentVersionCode = initialAppVersion.first
            ),
            showDialog = false
        )
    )
    val appUpdateState: StateFlow<AppUpdateUiState> = _appUpdateState.asStateFlow()

    private var appUpdateJob: Job? = null

    private val themePrefs = application.getSharedPreferences("school_theme_prefs", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        try {
            val saved = themePrefs.getString("theme_mode", com.example.ui.theme.ThemeMode.SYSTEM.name)
            com.example.ui.theme.ThemeMode.valueOf(saved ?: com.example.ui.theme.ThemeMode.SYSTEM.name)
        } catch (_: Exception) {
            com.example.ui.theme.ThemeMode.SYSTEM
        }
    )
    val themeMode: StateFlow<com.example.ui.theme.ThemeMode> = _themeMode.asStateFlow()

    private val _appLanguage = MutableStateFlow(
        try {
            val saved = themePrefs.getString("app_language", com.example.ui.theme.AppLanguage.AMHARIC.name)
            com.example.ui.theme.AppLanguage.valueOf(saved ?: com.example.ui.theme.AppLanguage.AMHARIC.name)
        } catch (_: Exception) {
            com.example.ui.theme.AppLanguage.AMHARIC
        }
    )
    val appLanguage: StateFlow<com.example.ui.theme.AppLanguage> = _appLanguage.asStateFlow()

    fun setAppLanguage(language: com.example.ui.theme.AppLanguage) {
        if (_appLanguage.value == language) return
        _appLanguage.value = language
        themePrefs.edit().putString("app_language", language.name).apply()
        val msg = when (language) {
            com.example.ui.theme.AppLanguage.AMHARIC -> "🌐 ቋንቋ ወደ አማርኛ ተቀይሯል"
            com.example.ui.theme.AppLanguage.ENGLISH -> "🌐 Language switched to English"
        }
        viewModelScope.launch {
            _toastEvent.emit(msg)
        }
    }

    fun setThemeMode(mode: com.example.ui.theme.ThemeMode) {
        _themeMode.value = mode
        themePrefs.edit().putString("theme_mode", mode.name).apply()
        val isEn = _appLanguage.value == com.example.ui.theme.AppLanguage.ENGLISH
        val msg = when (mode) {
            com.example.ui.theme.ThemeMode.SYSTEM -> if (isEn) "🌓 System Auto theme selected" else "🌓 የስልኩ ምርጫ ተመርጧል (System Auto)"
            com.example.ui.theme.ThemeMode.LIGHT -> if (isEn) "🌕 Light Mode enabled" else "🌕 የብርሃን ሞድ በርቷል (Light Mode)"
            com.example.ui.theme.ThemeMode.DARK -> if (isEn) "🌑 Dark Mode enabled" else "🌑 የጨለማ ሞድ በርቷል (Dark Mode)"
        }
        viewModelScope.launch {
            _toastEvent.emit(msg)
        }
    }

    fun toggleThemeMode() {
        val nextMode = when (_themeMode.value) {
            com.example.ui.theme.ThemeMode.SYSTEM -> com.example.ui.theme.ThemeMode.DARK
            com.example.ui.theme.ThemeMode.DARK -> com.example.ui.theme.ThemeMode.LIGHT
            com.example.ui.theme.ThemeMode.LIGHT -> com.example.ui.theme.ThemeMode.SYSTEM
        }
        setThemeMode(nextMode)
    }

    fun dismissUploadProgress() {
        _uploadProgress.value = UploadProgressState()
    }

    fun clearAnnouncementUploadProgress() {
        _announcementUploadProgress.value = AnnouncementUploadProgressState()
    }

    // Lightweight count projections (avoid loading 1,761 StudentEntity rows into heap unless needed)
    val gradeCounts: StateFlow<Map<String, Int>> = dao.getGradeCountsFlow()
        .map { list -> list.associate { it.grade to it.count } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun sectionCountsFlow(grade: String): Flow<Map<String, Int>> =
        dao.getSectionCountsForGradeFlow(grade.trim()).map { list ->
            list.associate { it.section to it.count }
        }

    fun studentsForSectionFlow(grade: String, section: String): Flow<List<StudentEntity>> =
        dao.getStudentsByGradeAndSectionFlow(grade.trim(), section.trim())

    val studentCount: StateFlow<Int> = dao.getStudentCountFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val announcementCount: StateFlow<Int> = dao.getAnnouncementCountFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val ruleCount: StateFlow<Int> = dao.getRuleCountFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val textbookCount: StateFlow<Int> = dao.getTextbookCountFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val usefulLinkCount: StateFlow<Int> = dao.getUsefulLinkCountFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Data streams
    val allStudents: StateFlow<List<StudentEntity>> = dao.getAllStudentsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAnnouncements: StateFlow<List<AnnouncementEntity>> = dao.getAllAnnouncementsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRules: StateFlow<List<SchoolRuleEntity>> = dao.getAllRulesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminCredentials: StateFlow<AdminUserEntity?> = dao.getAdminCredentialsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allTextbooks: StateFlow<List<TextbookEntity>> = dao.getAllTextbooksFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsefulLinks: StateFlow<List<UsefulLinkEntity>> = dao.getAllUsefulLinksFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotes: StateFlow<List<StudentNoteEntity>> = dao.getAllNotesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTeacherSectionCodes: StateFlow<List<TeacherSectionCodeEntity>> = dao.getAllTeacherSectionCodesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSubjectTeachers: StateFlow<List<SubjectTeacherEntity>> = dao.getAllSubjectTeachersFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSubjectGradeSheets: StateFlow<List<SubjectGradeSheetEntity>> = dao.getAllSubjectGradeSheetsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHomeroomArchiveSheets: StateFlow<List<HomeroomArchiveSheetEntity>> = dao.getAllHomeroomArchiveSheetsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun subjectGradeSheetsForTeacherFlow(teacherId: String, teacherCode: String): Flow<List<SubjectGradeSheetEntity>> =
        dao.getSubjectGradeSheetsForTeacherFlow(teacherId, teacherCode)

    fun homeroomArchiveSheetsForSectionFlow(grade: String, section: String): Flow<List<HomeroomArchiveSheetEntity>> =
        dao.getHomeroomArchiveSheetsForSectionFlow(grade.trim(), section.trim().uppercase())

    fun resultsForSectionFlow(grade: String, section: String): Flow<List<StudentResultEntity>> =
        dao.getResultsForSectionFlow(grade.trim(), section.trim().uppercase())

    // Search queries
    val studentSearchQuery = MutableStateFlow("")
    val adminStudentSearchQuery = MutableStateFlow("")

    init {
        // Restore any 100%-downloaded APK waiting for install after Settings permission toggle (even if OS killed process)
        restorePendingUpdateOnStartup()

        // Fast, non-blocking startup: let initial UI render & touch settle on 2-4GB phones before network sync
        viewModelScope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(1400L)

            try {
                db.populateInitialData(getApplication())
            } catch (_: Exception) {}

            // Only purge sample books if any exist locally
            try {
                if (dao.deleteSampleTextbooks() > 0) {
                    purgeSampleBooksInternal()
                }
            } catch (_: Exception) {}

            // Silent background sync on startup if online (no blocking spinner or startup toast)
            if (isOnline.value) {
                try {
                    val localCount = dao.getStudentCountDirect()
                    SupabaseSyncService.syncWithRemote(
                        dao = dao,
                        context = getApplication(),
                        syncStudents = localCount < 1761
                    )
                } catch (_: Exception) {}

                // Silent non-blocking check for newer GitHub APK release
                try {
                    if (_appUpdateState.value.status !is AppUpdateStatus.ReadyToInstall) {
                        checkForAppUpdateInternal(silent = true)
                    }
                } catch (_: Exception) {}
            }

            // Silent background check every 60s when online so student phones get push notifications for new admin posts
            while (true) {
                kotlinx.coroutines.delay(60_000L)
                if (isOnline.value && !_isSyncing.value) {
                    try {
                        SupabaseSyncService.syncWithRemote(
                            dao = dao,
                            context = getApplication(),
                            syncStudents = false
                        )
                    } catch (_: Exception) {}
                }
            }
        }
    }

    override fun onCleared() {
        appUpdateJob?.cancel()
        networkMonitor.unregister()
        super.onCleared()
    }

    // Thorough Full Refresh & Sync from remote cloud (students, announcements, rules, books, links, caches, FCM)
    fun syncData(context: Context? = null, forceSyncStudents: Boolean = true) {
        if (_isSyncing.value) return
        _isSyncing.value = true

        viewModelScope.launch {
            try {
                // 1. Clear stale file existence cache and transient failed download states so media/PDFs re-verify cleanly
                UiPerformanceUtils.clearFileExistsCache()
                _photoDownloadProgressMap.value = _photoDownloadProgressMap.value.filterValues {
                    it.isDownloading || it.errorMessage == null
                }
                _voiceDownloadProgressMap.value = _voiceDownloadProgressMap.value.filterValues {
                    it.isDownloading || it.errorMessage == null
                }
                _wordDownloadProgressMap.value = _wordDownloadProgressMap.value.filterValues {
                    it.isDownloading || it.errorMessage == null
                }
                _downloadProgressMap.value = _downloadProgressMap.value.filterValues {
                    it.isDownloading || it.errorMessage == null
                }

                // 2. Ensure local initial data exists and purge any sample books
                try {
                    db.populateInitialData(getApplication())
                    if (withContext(Dispatchers.IO) { dao.deleteSampleTextbooks() } > 0) {
                        purgeSampleBooksInternal()
                    }
                } catch (_: Exception) {}

                // 3. Reconcile local downloaded book states if files were removed from storage
                withContext(Dispatchers.IO) {
                    try {
                        for (book in dao.getAllTextbooksDirect()) {
                            if (book.isDownloaded && (book.localFilePath.isNullOrBlank() || !File(book.localFilePath).exists())) {
                                dao.updateTextbookDownloaded(book.id, false, null)
                            }
                        }
                    } catch (_: Exception) {}
                }

                val localCount = withContext(Dispatchers.IO) { dao.getStudentCountDirect() }
                val shouldSyncStudents = forceSyncStudents || localCount < 1761

                val effectiveContext = context ?: getApplication<Application>()
                // Ensure FCM push notification topic subscriptions are active
                try {
                    FcmHelper.subscribeToTopics(effectiveContext)
                } catch (_: Exception) {}

                val syncResult = SupabaseSyncService.syncWithRemote(
                    dao = dao,
                    context = effectiveContext,
                    syncStudents = shouldSyncStudents
                )

                // If remote was empty, populate remote from local so other devices get it
                if (syncResult.success && syncResult.studentCount == 0 && shouldSyncStudents) {
                    val snapshot = withContext(Dispatchers.IO) {
                        Tuple5Data(
                            dao.getAllStudentsDirect(),
                            dao.getAllAnnouncementsDirect(),
                            dao.getAllRulesDirect(),
                            dao.getAllTextbooksDirect(),
                            dao.getAllUsefulLinksDirect()
                        )
                    }
                    if (snapshot.students.isNotEmpty()) {
                        SupabaseSyncService.uploadAllLocalDataToCloud(
                            snapshot.students,
                            snapshot.announcements,
                            snapshot.rules,
                            snapshot.textbooks,
                            snapshot.usefulLinks
                        )
                    }
                }

                if (syncResult.success) {
                    val hasAny = syncResult.studentCount > 0 ||
                        syncResult.announcementCount > 0 ||
                        syncResult.textbookCount > 0 ||
                        syncResult.ruleCount > 0 ||
                        syncResult.usefulLinkCount > 0
                    val countMsg = if (hasAny) {
                        "🔄 ሙሉ በሙሉ ታድሷል! ${syncResult.studentCount} ተማሪዎች፣ ${syncResult.announcementCount} ማስታወቂያዎች፣ ${syncResult.textbookCount} መጽሐፍት፣ ${syncResult.ruleCount} ህጎች እና ${syncResult.usefulLinkCount} ሊንኮች ተመሳስለዋል!"
                    } else {
                        "🔄 ዳታው ሙሉ በሙሉ ወቅታዊ ነው (Up to date)!"
                    }
                    emitToast(countMsg)
                } else {
                    emitToast(syncResult.message)
                }
            } catch (e: Exception) {
                emitToast("የማመሳሰል ችግር አጋጥሟል፡ የተቀመጠው ዳታ ይታያል።")
            } finally {
                _isSyncing.value = false
            }
        }
    }

    private data class Tuple5Data(
        val students: List<StudentEntity>,
        val announcements: List<AnnouncementEntity>,
        val rules: List<SchoolRuleEntity>,
        val textbooks: List<TextbookEntity>,
        val usefulLinks: List<UsefulLinkEntity>
    )

    // Push local database to cloud (for Admin)
    fun uploadAllToCloud() {
        if (_isSyncing.value) return
        _isSyncing.value = true

        viewModelScope.launch {
            try {
                val snapshot = withContext(Dispatchers.IO) {
                    Tuple5Data(
                        dao.getAllStudentsDirect(),
                        dao.getAllAnnouncementsDirect(),
                        dao.getAllRulesDirect(),
                        dao.getAllTextbooksDirect(),
                        dao.getAllUsefulLinksDirect()
                    )
                }
                val success = SupabaseSyncService.uploadAllLocalDataToCloud(
                    students = snapshot.students,
                    announcements = snapshot.announcements,
                    rules = snapshot.rules,
                    textbooks = snapshot.textbooks,
                    usefulLinks = snapshot.usefulLinks
                )
                if (success) {
                    emitToast("✅ ሙሉ የትምህርት ቤቱ መረጃ (መጽሐፍትና ሊንኮችን ጨምሮ) ወደ ክላውድ ተልኳል፤ አሁን ማንኛውም አዲስ ተማሪ ያገኘዋል!")
                } else {
                    emitToast("ወደ ክላውድ መላክ አልተቻለም።")
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    private var lastUiNavUptimeMs: Long = -1000L

    fun navigateFromUi(screen: Screen): Boolean {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastUiNavUptimeMs < 400L) return false
        lastUiNavUptimeMs = now
        navigateTo(screen)
        return true
    }

    fun goBackFromUi(): Boolean {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastUiNavUptimeMs < 400L) return false
        val navigated = goBack()
        if (navigated) {
            lastUiNavUptimeMs = now
        }
        return navigated
    }

    fun navigateTo(screen: Screen) {
        when (screen) {
            is Screen.AdminDashboard -> {
                _currentScreen.value = if (_isAdminLoggedIn.value) {
                    Screen.AdminDashboard
                } else {
                    Screen.PortalChooser
                }
            }
            is Screen.TeacherResultsDashboard -> {
                val requiredKey = TeacherAuthHelper.sectionKey(screen.grade, screen.section)
                _currentScreen.value = if (_loggedInTeacherClass.value == requiredKey) {
                    Screen.TeacherResultsDashboard(screen.grade.trim(), screen.section.trim().uppercase())
                } else {
                    Screen.TeacherSelectClass
                }
            }
            is Screen.SubjectTeacherDashboard -> {
                val activeTeacher = _loggedInSubjectTeacher.value
                _currentScreen.value = if (activeTeacher != null) {
                    Screen.SubjectTeacherDashboard(
                        teacherId = activeTeacher.id,
                        teacherName = activeTeacher.teacherName,
                        teacherCode = activeTeacher.accessCode
                    )
                } else {
                    Screen.SubjectTeacherAuth
                }
            }
            else -> _currentScreen.value = screen
        }
    }

    fun goBack(): Boolean {
        return when (val current = _currentScreen.value) {
            is Screen.Welcome -> false
            is Screen.Home -> {
                _currentScreen.value = Screen.Welcome
                true
            }
            is Screen.Grades -> {
                _currentScreen.value = Screen.Home
                true
            }
            is Screen.Sections -> {
                _currentScreen.value = Screen.Grades
                true
            }
            is Screen.Students -> {
                _currentScreen.value = Screen.Sections(current.grade)
                true
            }
            is Screen.Announcements, is Screen.Rules, is Screen.UsefulLinks, is Screen.Notes, is Screen.StudentResults, is Screen.PortalChooser -> {
                _currentScreen.value = Screen.Home
                true
            }
            is Screen.AdminLogin, is Screen.TeacherSelectClass, is Screen.SubjectTeacherAuth -> {
                _matchedSubjectTeacherPreview.value = null
                _currentScreen.value = Screen.PortalChooser
                true
            }
            is Screen.AdminDashboard, is Screen.TeacherResultsDashboard, is Screen.SubjectTeacherDashboard -> {
                _currentScreen.value = Screen.Home
                true
            }
            is Screen.BooksGrades -> {
                _currentScreen.value = Screen.Home
                true
            }
            is Screen.BooksList -> {
                _currentScreen.value = Screen.BooksGrades
                true
            }
            is Screen.PdfReader -> {
                _currentScreen.value = if (current.returnToRules) {
                    Screen.Rules
                } else {
                    Screen.BooksList(current.returnGrade)
                }
                true
            }
        }
    }


    fun login(username: String, password: String): Boolean {
        val trimmedUser = username.trim()
        val currentAdmin = adminCredentials.value

        val validUser = currentAdmin?.username ?: "wag@siyum"
        val validPass = currentAdmin?.password ?: "wag@123"

        if (trimmedUser == validUser && password == validPass) {
            _isAdminLoggedIn.value = true
            _currentScreen.value = Screen.AdminDashboard
            emitToast("በተሳካ ሁኔታ ገብተዋል!")
            // Automatically sync full dataset when admin logs in
            syncData(getApplication(), forceSyncStudents = true)
            return true
        } else {
            emitToast("የተሳሳተ የመግቢያ መረጃ! እባክዎ እንደገና ይሞክሩ።")
            return false
        }
    }

    fun logout() {
        _isAdminLoggedIn.value = false
        _currentScreen.value = Screen.Home
        emitToast("ከአስተዳደር መለያ ወጥተዋል።")
    }

    fun changeCredentials(newUsername: String, newPassword: String) {
        val trimmedUser = newUsername.trim()
        if (trimmedUser.isEmpty() || newPassword.length < 6) {
            emitToast("እባክዎ ትክክለኛ Username እና ቢያንስ 6 ቁምፊ Password ያስገቡ።")
            return
        }

        viewModelScope.launch {
            val updated = AdminUserEntity(
                id = 1,
                username = trimmedUser,
                password = newPassword,
                updatedAt = System.currentTimeMillis()
            )
            dao.updateAdmin(updated)
            emitToast("የአስተዳደር መለያ መረጃ ተቀይሯል።")
        }
    }

    fun restoreDefaultCredentials() {
        viewModelScope.launch {
            val defaultAdmin = AdminUserEntity(
                id = 1,
                username = "wag@siyum",
                password = "wag@123",
                updatedAt = System.currentTimeMillis()
            )
            dao.updateAdmin(defaultAdmin)
            emitToast("የመጀመሪያው መለያ ተመልሷል!")
        }
    }

    // ================= HOMEROOM TEACHER AUTH & CLASS RESULTS =================

    private fun setLocalResultDraftFlag(grade: String, section: String, isDraft: Boolean) {
        val secKey = TeacherAuthHelper.sectionKey(grade, section)
        val draftPrefs = getApplication<Application>().getSharedPreferences("wag_result_draft_prefs", Context.MODE_PRIVATE)
        draftPrefs.edit().putBoolean("local_draft_$secKey", isDraft).apply()
    }

    fun loginTeacher(
        grade: String,
        section: String,
        enteredCode: String,
        onResult: (Boolean) -> Unit = {}
    ) {
        val cleanGrade = grade.trim()
        val cleanSection = section.trim().uppercase()
        val cleanCode = enteredCode.trim()
        if (cleanGrade.isEmpty() || cleanSection.isEmpty() || cleanCode.isEmpty()) {
            emitToast("እባክዎ ክፍል (Grade)፣ ሴክሽን (Section) እና የመምህሩን ኮድ ያስገቡ።")
            onResult(false)
            return
        }
        if (_isTeacherAuthBusy.value) return
        _isTeacherAuthBusy.value = true

        viewModelScope.launch {
            try {
                val secKey = TeacherAuthHelper.sectionKey(cleanGrade, cleanSection)
                var storedEntity = withContext(Dispatchers.IO) {
                    dao.getTeacherSectionCodeById(secKey)
                }
                var expectedCode = storedEntity?.accessCode ?: TeacherAuthHelper.defaultAccessCode(cleanGrade, cleanSection)

                var matched = cleanCode == expectedCode.trim()
                if (!matched && isOnline.value) {
                    val remoteCodes = SupabaseSyncService.fetchRemoteTeacherCodes()
                    if (remoteCodes.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            dao.insertTeacherSectionCodes(remoteCodes)
                        }
                        storedEntity = remoteCodes.find { it.id == secKey } ?: storedEntity
                        expectedCode = storedEntity?.accessCode ?: expectedCode
                        matched = cleanCode == expectedCode.trim()
                    }
                }

                if (matched) {
                    _loggedInTeacherClass.value = secKey
                    _currentScreen.value = Screen.TeacherResultsDashboard(cleanGrade, cleanSection)
                    emitToast("✅ በተሳካ ሁኔታ ወደ Grade $cleanGrade - Section $cleanSection ገብተዋል!")

                    // Silently pull any existing cloud results for this section if online
                    if (isOnline.value) {
                        viewModelScope.launch(Dispatchers.IO) {
                            try {
                                val remoteSections = SupabaseSyncService.fetchRemoteClassResults()
                                val remoteSec = remoteSections.find {
                                    TeacherAuthHelper.sectionKey(it.grade, it.section) == secKey
                                }
                                if (remoteSec != null) {
                                    val draftPrefs = getApplication<Application>()
                                        .getSharedPreferences("wag_result_draft_prefs", Context.MODE_PRIVATE)
                                    val hasDraft = draftPrefs.getBoolean("local_draft_$secKey", false)
                                    val localRows = dao.getResultsForSectionDirect(cleanGrade, cleanSection)
                                    val localLatest = localRows.maxOfOrNull { it.updatedAt } ?: 0L
                                    if (!hasDraft || remoteSec.updatedAt > localLatest) {
                                        dao.deleteResultsForSection(cleanGrade, cleanSection)
                                        if (remoteSec.rows.isNotEmpty()) {
                                            dao.insertStudentResults(remoteSec.rows)
                                        }
                                        setLocalResultDraftFlag(cleanGrade, cleanSection, false)
                                    }
                                }
                            } catch (_: Exception) {}
                        }
                    }
                    onResult(true)
                } else {
                    emitToast("❌ የገባው የመምህር ኮድ ለGrade $cleanGrade - $cleanSection ትክክል አይደለም።")
                    onResult(false)
                }
            } finally {
                _isTeacherAuthBusy.value = false
            }
        }
    }

    fun logoutTeacher() {
        _loggedInTeacherClass.value = null
        _currentScreen.value = Screen.Home
        emitToast("ከመምህር መለያ ወጥተዋል።")
    }

    fun changeTeacherSectionCode(grade: String, section: String, newCode: String, onDone: () -> Unit = {}) {
        val cleanCode = newCode.trim()
        if (cleanCode.length < 4) {
            emitToast("እባክዎ ቢያንስ 4 ቁምፊ ያለው አዲስ ኮድ ያስገቡ።")
            return
        }
        val cleanGrade = grade.trim()
        val cleanSection = section.trim().uppercase()
        val secKey = TeacherAuthHelper.sectionKey(cleanGrade, cleanSection)

        viewModelScope.launch {
            val entity = TeacherSectionCodeEntity(
                id = secKey,
                grade = cleanGrade,
                section = cleanSection,
                accessCode = cleanCode,
                updatedAt = System.currentTimeMillis()
            )
            dao.insertTeacherSectionCode(entity)
            val synced = SupabaseSyncService.pushTeacherSectionCode(entity)
            emitToast(
                if (synced) "🔑 የGrade $cleanGrade - $cleanSection የመምህር ኮድ ተቀይሮ ወደ ሰርቨር ተልኳል!"
                else "🔑 የGrade $cleanGrade - $cleanSection ኮድ በስልክ ተቀይሯል (ኢንተርኔት ሲኖር ይመሳሰላል)።"
            )
            onDone()
        }
    }

    fun adminUpdateTeacherSectionCode(grade: String, section: String, newCode: String) {
        changeTeacherSectionCode(grade, section, newCode)
    }

    fun adminResetTeacherSectionCodeToDefault(grade: String, section: String) {
        val cleanGrade = grade.trim()
        val cleanSection = section.trim().uppercase()
        val defaultCode = TeacherAuthHelper.defaultAccessCode(cleanGrade, cleanSection)
        changeTeacherSectionCode(cleanGrade, cleanSection, defaultCode)
    }

    suspend fun generateNextUniqueStudentCode(grade: String, section: String): String {
        val existing = withContext(Dispatchers.IO) {
            dao.getAllStudentResultCodesDirect().toSet()
        }
        return TeacherAuthHelper.generateNextStudentCode(grade, section, existing)
    }

    fun addOrUpdateSectionResult(
        existingId: String?,
        grade: String,
        section: String,
        studentName: String,
        studentCode: String,
        totalScore: String,
        averageScore: String,
        rank: String,
        passed: Boolean,
        onSaved: () -> Unit = {}
    ) {
        val cleanGrade = grade.trim()
        val cleanSection = section.trim().uppercase()
        val cleanName = studentName.trim()
        val cleanCode = TeacherAuthHelper.normalizeCode(studentCode)
        val cleanTotal = totalScore.trim()
        val cleanAvg = averageScore.trim()
        val cleanRank = rank.trim()

        if (cleanName.isEmpty() || cleanCode.isEmpty() || cleanTotal.isEmpty() || cleanAvg.isEmpty() || cleanRank.isEmpty()) {
            emitToast("እባክዎ ስም፣ ድምር፣ አማካኝ፣ ደረጃ እና የተማሪ ኮድ በሙሉ ይሙሉ።")
            return
        }

        viewModelScope.launch {
            val duplicate = withContext(Dispatchers.IO) {
                dao.getAnyResultByCode(cleanCode)
            }
            if (duplicate != null && duplicate.id != existingId) {
                emitToast("⚠️ ይህ የተማሪ ኮድ ($cleanCode) ለ'${duplicate.studentName}' (Grade ${duplicate.grade}-${duplicate.section}) ቀድሞ ተሰጥቷል። ሌላ ኮድ ይጠቀሙ!")
                return@launch
            }

            val currentSectionRows = withContext(Dispatchers.IO) {
                dao.getResultsForSectionDirect(cleanGrade, cleanSection)
            }
            val sectionCurrentlyPublished = currentSectionRows.any { it.isPublished }
            val recordId = existingId ?: "${cleanGrade}_${cleanSection}_${UUID.randomUUID().toString().take(8)}"

            val entity = StudentResultEntity(
                id = recordId,
                studentCode = cleanCode,
                studentName = cleanName,
                grade = cleanGrade,
                section = cleanSection,
                totalScore = cleanTotal,
                averageScore = cleanAvg,
                rank = cleanRank,
                passed = passed,
                isPublished = sectionCurrentlyPublished,
                updatedAt = System.currentTimeMillis()
            )

            withContext(Dispatchers.IO) {
                dao.insertStudentResult(entity)
            }
            if (!sectionCurrentlyPublished) {
                setLocalResultDraftFlag(cleanGrade, cleanSection, true)
            }
            emitToast("✅ $cleanName (ኮድ: $cleanCode) ተመዝግቧል! ሲጨርሱ 'ፖስት / አዘምን (Publish)' ይጫኑ።")
            onSaved()
        }
    }

    fun deleteSingleSectionResultRow(result: StudentResultEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dao.deleteStudentResultById(result.id)
            }
            emitToast("🗑️ '${result.studentName}' ከዝርዝሩ ተወግዷል።")
        }
    }

    fun publishSectionResults(grade: String, section: String) {
        if (_isResultsCloudBusy.value) return
        val cleanGrade = grade.trim()
        val cleanSection = section.trim().uppercase()

        viewModelScope.launch {
            _isResultsCloudBusy.value = true
            try {
                val now = System.currentTimeMillis()
                val existingRows = withContext(Dispatchers.IO) {
                    dao.getResultsForSectionDirect(cleanGrade, cleanSection)
                }
                if (existingRows.isEmpty()) {
                    emitToast("መጀመሪያ ቢያንስ አንድ ተማሪ (+ Add) ብለው ያስገቡ።")
                    return@launch
                }
                val publishedRows = existingRows.map { it.copy(isPublished = true, updatedAt = now) }
                withContext(Dispatchers.IO) {
                    dao.insertStudentResults(publishedRows)
                }
                setLocalResultDraftFlag(cleanGrade, cleanSection, false)

                val pushed = SupabaseSyncService.pushSectionResults(
                    grade = cleanGrade,
                    section = cleanSection,
                    results = publishedRows,
                    isPublished = true
                )
                if (pushed) {
                    NotificationHelper.sendResultPublishedNotification(
                        context = getApplication(),
                        grade = cleanGrade,
                        section = cleanSection
                    )
                    emitToast("🚀 የGrade $cleanGrade - $cleanSection (${publishedRows.size} ተማሪዎች) ውጤት ተለቋል! ተማሪዎች በኮዳቸው ማየት ይችላሉ።")
                } else {
                    emitToast("⚠️ ውጤቱ በስልክ ተቀምጧል፤ ወደ ሰርቨር መላክ ግን አልተሳካም (ኢንተርኔት ያረጋግጡ)።")
                }
            } finally {
                _isResultsCloudBusy.value = false
            }
        }
    }

    fun unpublishSectionResults(grade: String, section: String) {
        if (_isResultsCloudBusy.value) return
        val cleanGrade = grade.trim()
        val cleanSection = section.trim().uppercase()

        viewModelScope.launch {
            _isResultsCloudBusy.value = true
            try {
                val now = System.currentTimeMillis()
                val existingRows = withContext(Dispatchers.IO) {
                    dao.getResultsForSectionDirect(cleanGrade, cleanSection)
                }
                if (existingRows.isEmpty()) {
                    emitToast("ምንም የተመዘገበ ውጤት የለም።")
                    return@launch
                }
                val draftRows = existingRows.map { it.copy(isPublished = false, updatedAt = now) }
                withContext(Dispatchers.IO) {
                    dao.insertStudentResults(draftRows)
                }

                val pushed = SupabaseSyncService.pushSectionResults(
                    grade = cleanGrade,
                    section = cleanSection,
                    results = draftRows,
                    isPublished = false
                )
                if (pushed) {
                    setLocalResultDraftFlag(cleanGrade, cleanSection, false)
                    emitToast("⏸️ የGrade $cleanGrade - $cleanSection ውጤት ተደብቋል (Unpublished)። ጽሑፉ አልጠፋም።")
                } else {
                    setLocalResultDraftFlag(cleanGrade, cleanSection, true)
                    emitToast("⏸️ በስልክ ተደብቋል፤ ከሰርቨር ጋር ለማመሳሰል ኢንተርኔት ያስፈልጋል።")
                }
            } finally {
                _isResultsCloudBusy.value = false
            }
        }
    }

    fun deleteAllSectionResultsFromServer(grade: String, section: String) {
        if (_isResultsCloudBusy.value) return
        val cleanGrade = grade.trim()
        val cleanSection = section.trim().uppercase()

        viewModelScope.launch {
            _isResultsCloudBusy.value = true
            try {
                val remoteDeleted = SupabaseSyncService.deleteRemoteSectionResults(cleanGrade, cleanSection)
                withContext(Dispatchers.IO) {
                    dao.deleteResultsForSection(cleanGrade, cleanSection)
                }
                setLocalResultDraftFlag(cleanGrade, cleanSection, false)
                if (remoteDeleted) {
                    emitToast("🗑️ የGrade $cleanGrade - $cleanSection ውጤት ከሰርቨር እና ከዳታቤዝ ሙሉ በሙሉ ጠፍቷል (Storage Cleared)!")
                } else {
                    emitToast("🗑️ ከስልክ ጠፍቷል፤ ከሰርቨር ሙሉ በሙሉ ለማጥፋት ኢንተርኔት ሲኖር እንደገና Delete ይጫኑ።")
                }
            } finally {
                _isResultsCloudBusy.value = false
            }
        }
    }

    // ================= SUBJECT TEACHERS ROSTER, GRADE ENTRY & PERMANENT ARCHIVE =================

    fun saveSubjectTeacher(
        existingId: String?,
        teacherName: String,
        accessCode: String,
        onDone: () -> Unit = {}
    ) {
        val cleanName = teacherName.trim()
        val cleanCode = AcademicArchiveHelper.normalizeTeacherCode(accessCode)
        if (cleanName.isEmpty() || cleanCode.length < 3) {
            emitToast("እባክዎ የመምህሩን ሙሉ ስም እና ቢያንስ 3 ቁምፊ ያለው ኮድ ያስገቡ።")
            return
        }

        viewModelScope.launch {
            val duplicate = withContext(Dispatchers.IO) {
                dao.getSubjectTeacherByCode(cleanCode)
            }
            if (duplicate != null && duplicate.id != existingId) {
                emitToast("⚠️ ይህ ኮድ ($cleanCode) ለመምህር '${duplicate.teacherName}' ቀድሞ ተሰጥቷል። ሌላ ኮድ ይጠቀሙ!")
                return@launch
            }

            val entity = SubjectTeacherEntity(
                id = existingId ?: UUID.randomUUID().toString(),
                teacherName = cleanName,
                accessCode = cleanCode,
                updatedAt = System.currentTimeMillis()
            )
            withContext(Dispatchers.IO) {
                dao.insertSubjectTeacher(entity)
            }
            val synced = SupabaseSyncService.pushSubjectTeacher(entity)
            emitToast(
                if (synced) "✅ መምህር $cleanName ($cleanCode) ተመዝግቦ ወደ ሰርቨር ተልኳል!"
                else "✅ መምህር $cleanName ($cleanCode) በስልክ ተቀምጧል (ኢንተርኔት ሲኖር ይመሳሰላል)።"
            )
            onDone()
        }
    }

    fun deleteSubjectTeacher(teacher: SubjectTeacherEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dao.deleteSubjectTeacherById(teacher.id)
            }
            val remoteOk = SupabaseSyncService.deleteRemoteSubjectTeacher(teacher.id)
            emitToast(
                if (remoteOk) "🗑️ መምህር '${teacher.teacherName}' ተሰርዟል።"
                else "🗑️ '${teacher.teacherName}' ከስልክ ተሰርዟል።"
            )
        }
    }

    fun clearSubjectTeacherPreview() {
        _matchedSubjectTeacherPreview.value = null
    }

    fun lookupSubjectTeacherByCode(enteredCode: String) {
        val cleanCode = AcademicArchiveHelper.normalizeTeacherCode(enteredCode)
        if (cleanCode.isEmpty()) {
            emitToast("እባክዎ የተሰጥዎትን የመምህር ኮድ ያስገቡ።")
            return
        }
        if (_isSubjectTeacherAuthBusy.value) return
        _isSubjectTeacherAuthBusy.value = true

        viewModelScope.launch {
            try {
                var matched = withContext(Dispatchers.IO) {
                    dao.getSubjectTeacherByCode(cleanCode)
                }
                if (matched == null && isOnline.value) {
                    val remoteList = SupabaseSyncService.fetchRemoteSubjectTeachers()
                    if (remoteList.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            dao.insertSubjectTeachers(remoteList)
                        }
                        matched = remoteList.firstOrNull {
                            AcademicArchiveHelper.normalizeTeacherCode(it.accessCode) == cleanCode
                        }
                    }
                }
                if (matched != null) {
                    _matchedSubjectTeacherPreview.value = matched
                    emitToast("✅ ስምዎ ተገኝቷል፦ ${matched.teacherName} — ከታች 'አረጋግጥና ግባ' ይጫኑ!")
                } else {
                    _matchedSubjectTeacherPreview.value = null
                    emitToast("❌ የገባው ኮድ ($cleanCode) አልተገኘም። ከት/ቤት አስተዳዳሪ ትክክለኛ ኮድ ይጠይቁ።")
                }
            } finally {
                _isSubjectTeacherAuthBusy.value = false
            }
        }
    }

    fun confirmEnterSubjectTeacher(teacher: SubjectTeacherEntity) {
        _loggedInSubjectTeacher.value = teacher
        _matchedSubjectTeacherPreview.value = null
        _currentScreen.value = Screen.SubjectTeacherDashboard(
            teacherId = teacher.id,
            teacherName = teacher.teacherName,
            teacherCode = teacher.accessCode
        )
        emitToast("👋 እንኳን ደህና መጡ፣ መምህር ${teacher.teacherName}!")
        if (isOnline.value) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    SupabaseSyncService.syncWithRemote(dao = dao, context = getApplication(), syncStudents = false)
                } catch (_: Exception) {}
            }
        }
    }

    fun logoutSubjectTeacher() {
        _loggedInSubjectTeacher.value = null
        _matchedSubjectTeacherPreview.value = null
        _currentScreen.value = Screen.Home
        emitToast("ከመምህር ውጤት ማስገቢያ ወጥተዋል።")
    }

    fun saveSubjectGradeSheetDraft(
        academicYear: String,
        grade: String,
        section: String,
        subjectName: String,
        teacher: SubjectTeacherEntity,
        rows: List<SubjectStudentRow>,
        semester: String = "1",
        onDone: (Boolean) -> Unit = {}
    ) {
        val cleanYear = academicYear.trim()
        val cleanSemester = AcademicArchiveHelper.normalizeSemester(semester)
        val semLabel = AcademicArchiveHelper.semesterLabel(cleanSemester)
        val cleanGrade = grade.trim()
        val cleanSection = section.trim().uppercase()
        val cleanSubject = subjectName.trim()
        if (cleanSubject.isEmpty()) {
            emitToast("እባክዎ የሚያስተምሩትን የትምህርት ዓይነት (Subject) ይምረጡ ወይም ይጻፉ።")
            onDone(false)
            return
        }
        val nonEmptyRows = rows.filter {
            it.studentName.isNotBlank() || it.test1.isNotBlank() || it.test2.isNotBlank() ||
                it.groupAssign.isNotBlank() || it.test3.isNotBlank() || it.test4.isNotBlank() ||
                it.total40.isNotBlank() || it.final60.isNotBlank()
        }
        if (nonEmptyRows.isEmpty()) {
            emitToast("እባክዎ ቢያንስ የአንድ ተማሪ ስም እና ውጤት ያስገቡ።")
            onDone(false)
            return
        }

        val sheetId = AcademicArchiveHelper.buildSubjectSheetId(
            academicYear = cleanYear,
            grade = cleanGrade,
            section = cleanSection,
            subjectName = cleanSubject,
            teacherId = teacher.id,
            semester = cleanSemester
        )

        viewModelScope.launch {
            val existing = withContext(Dispatchers.IO) {
                dao.getSubjectGradeSheetById(sheetId)
            }
            if (existing?.isLocked == true) {
                emitToast("🔒 ይህ የ$cleanYear ዓ.ም • $semLabel ($cleanGrade-$cleanSection $cleanSubject) ውጤት ቀድሞ ተልኳል፤ ማስተካከል አይቻልም።")
                onDone(false)
                return@launch
            }
            val recalculated = nonEmptyRows.mapIndexed { idx, row ->
                AcademicArchiveHelper.recalculateSubjectRow(row.copy(rowNo = idx + 1))
            }
            val entity = SubjectGradeSheetEntity(
                id = sheetId,
                academicYear = cleanYear,
                semester = cleanSemester,
                grade = cleanGrade,
                section = cleanSection,
                subjectName = cleanSubject,
                teacherId = teacher.id,
                teacherName = teacher.teacherName,
                teacherCode = teacher.accessCode,
                rowsJson = AcademicArchiveHelper.serializeSubjectRows(recalculated),
                isPublished = false,
                isLocked = false,
                updatedAt = System.currentTimeMillis()
            )
            withContext(Dispatchers.IO) {
                dao.insertSubjectGradeSheet(entity)
            }
            emitToast("💾 ረቂቁ ($cleanSubject - $semLabel - $cleanGrade$cleanSection) በስልክ ተቀምጧል። ሲጨርሱ Publish ይጫኑ!")
            onDone(true)
        }
    }

    fun publishSubjectGradeSheet(
        academicYear: String,
        grade: String,
        section: String,
        subjectName: String,
        teacher: SubjectTeacherEntity,
        rows: List<SubjectStudentRow>,
        semester: String = "1",
        onPublished: () -> Unit = {}
    ) {
        if (_isArchiveCloudBusy.value) return
        val cleanYear = academicYear.trim()
        val cleanSemester = AcademicArchiveHelper.normalizeSemester(semester)
        val semLabel = AcademicArchiveHelper.semesterLabel(cleanSemester)
        val cleanGrade = grade.trim()
        val cleanSection = section.trim().uppercase()
        val cleanSubject = subjectName.trim()
        if (cleanYear.isEmpty() || cleanGrade.isEmpty() || cleanSection.isEmpty() || cleanSubject.isEmpty()) {
            emitToast("እባክዎ ዓመተ ምህረት፣ ሴሚስተር፣ ክፍል፣ ሴክሽን እና የትምህርት ዓይነት ይምረጡ።")
            return
        }
        val validRows = rows
            .map { AcademicArchiveHelper.recalculateSubjectRow(it) }
            .filter { it.studentName.isNotBlank() }
        if (validRows.isEmpty()) {
            emitToast("እባክዎ ቢያንስ የአንድ ተማሪ ስም እና ውጤት ያስገቡ።")
            return
        }

        val sheetId = AcademicArchiveHelper.buildSubjectSheetId(
            academicYear = cleanYear,
            grade = cleanGrade,
            section = cleanSection,
            subjectName = cleanSubject,
            teacherId = teacher.id,
            semester = cleanSemester
        )

        viewModelScope.launch {
            _isArchiveCloudBusy.value = true
            try {
                val existing = withContext(Dispatchers.IO) {
                    dao.getSubjectGradeSheetById(sheetId)
                }
                if (existing?.isLocked == true) {
                    emitToast("🔒 ይህ ፋይል ቀድሞ ወደ አስተዳዳሪው ተልኳል፤ ድጋሚ ማስተካከል አይቻልም!")
                    return@launch
                }

                val numberedRows = validRows.mapIndexed { idx, r -> r.copy(rowNo = idx + 1) }
                val entity = SubjectGradeSheetEntity(
                    id = sheetId,
                    academicYear = cleanYear,
                    semester = cleanSemester,
                    grade = cleanGrade,
                    section = cleanSection,
                    subjectName = cleanSubject,
                    teacherId = teacher.id,
                    teacherName = teacher.teacherName,
                    teacherCode = teacher.accessCode,
                    rowsJson = AcademicArchiveHelper.serializeSubjectRows(numberedRows),
                    isPublished = true,
                    isLocked = true,
                    updatedAt = System.currentTimeMillis()
                )
                val pushed = SupabaseSyncService.pushSubjectGradeSheet(entity)
                if (pushed) {
                    withContext(Dispatchers.IO) {
                        dao.insertSubjectGradeSheet(entity)
                    }
                    emitToast("🚀 የ$cleanYear ዓ.ም • $semLabel • $cleanGrade-$cleanSection ($cleanSubject) ውጤት በቋሚነት ለት/ቤት አስተዳዳሪ ተልኳል!")
                    onPublished()
                } else {
                    val draftFallback = entity.copy(isPublished = false, isLocked = false)
                    withContext(Dispatchers.IO) {
                        dao.insertSubjectGradeSheet(draftFallback)
                    }
                    emitToast("⚠️ ኢንተርኔት ስላልተገኘ ረቂቁ በስልክ ተቀምጧል፤ ኢንተርኔት ሲኖር Publish ይጫኑ።")
                }
            } finally {
                _isArchiveCloudBusy.value = false
            }
        }
    }

    fun saveHomeroomArchiveDraft(
        academicYear: String,
        grade: String,
        section: String,
        subjects: List<String>,
        rows: List<HomeroomArchiveRow>,
        semester: String = "1",
        onDone: (Boolean) -> Unit = {}
    ) {
        val cleanYear = academicYear.trim()
        val cleanSemester = AcademicArchiveHelper.normalizeSemester(semester)
        val semLabel = AcademicArchiveHelper.semesterLabel(cleanSemester)
        val cleanGrade = grade.trim()
        val cleanSection = section.trim().uppercase()
        val cleanSubjects = subjects.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanSubjects.isEmpty()) {
            emitToast("እባክዎ መጀመሪያ '+ Add Subject' በመጫን ቢያንስ አንድ ትምህርት ይጨምሩ።")
            onDone(false)
            return
        }
        val nonEmptyRows = rows.filter {
            it.studentName.isNotBlank() || it.scores.values.any { v -> v.isNotBlank() }
        }
        if (nonEmptyRows.isEmpty()) {
            emitToast("እባክዎ ቢያንስ የአንድ ተማሪ ስም እና ውጤት ያስገቡ።")
            onDone(false)
            return
        }

        val archiveId = AcademicArchiveHelper.buildHomeroomArchiveId(cleanYear, cleanGrade, cleanSection, cleanSemester)
        viewModelScope.launch {
            val existing = withContext(Dispatchers.IO) {
                dao.getHomeroomArchiveSheetDirect(cleanYear, cleanGrade, cleanSection, cleanSemester)
            }
            if (existing?.isLocked == true) {
                emitToast("🔒 የ$cleanYear ዓ.ም • $semLabel ($cleanGrade-$cleanSection) ማጠቃለያ ቀድሞ ተልኳል፤ ማስተካከል አይቻልም።")
                onDone(false)
                return@launch
            }

            val calculatedRows = AcademicArchiveHelper.recomputeHomeroomRanks(
                nonEmptyRows.map { AcademicArchiveHelper.recalculateHomeroomRow(it, cleanSubjects) }
            )
            val entity = HomeroomArchiveSheetEntity(
                id = archiveId,
                academicYear = cleanYear,
                semester = cleanSemester,
                grade = cleanGrade,
                section = cleanSection,
                subjectsJson = AcademicArchiveHelper.serializeSubjects(cleanSubjects),
                rowsJson = AcademicArchiveHelper.serializeHomeroomRows(calculatedRows),
                isPublished = false,
                isLocked = false,
                updatedAt = System.currentTimeMillis()
            )
            withContext(Dispatchers.IO) {
                dao.insertHomeroomArchiveSheet(entity)
            }
            emitToast("💾 የ$cleanYear ዓ.ም • $semLabel ማጠቃለያ ረቂቅ ተቀምጧል። ሲጨርሱ ወደ አስተዳዳሪው Publish ይጫኑ!")
            onDone(true)
        }
    }

    fun publishHomeroomArchiveSheet(
        academicYear: String,
        grade: String,
        section: String,
        subjects: List<String>,
        rows: List<HomeroomArchiveRow>,
        semester: String = "1",
        onPublished: () -> Unit = {}
    ) {
        if (_isArchiveCloudBusy.value) return
        val cleanYear = academicYear.trim()
        val cleanSemester = AcademicArchiveHelper.normalizeSemester(semester)
        val semLabel = AcademicArchiveHelper.semesterLabel(cleanSemester)
        val cleanGrade = grade.trim()
        val cleanSection = section.trim().uppercase()
        val cleanSubjects = subjects.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanSubjects.isEmpty()) {
            emitToast("እባክዎ '+ Add Subject' በመጫን ትምህርቶችን ይጨምሩ።")
            return
        }
        val validRows = rows
            .filter { it.studentName.isNotBlank() }
            .map { AcademicArchiveHelper.recalculateHomeroomRow(it, cleanSubjects) }
        if (validRows.isEmpty()) {
            emitToast("እባክዎ ቢያንስ የአንድ ተማሪ ስም እና ውጤት ያስገቡ።")
            return
        }

        val archiveId = AcademicArchiveHelper.buildHomeroomArchiveId(cleanYear, cleanGrade, cleanSection, cleanSemester)
        viewModelScope.launch {
            _isArchiveCloudBusy.value = true
            try {
                val existing = withContext(Dispatchers.IO) {
                    dao.getHomeroomArchiveSheetDirect(cleanYear, cleanGrade, cleanSection, cleanSemester)
                }
                if (existing?.isLocked == true) {
                    emitToast("🔒 ይህ የ$cleanYear ዓ.ም • $semLabel የስም ጠሪ ማጠቃለያ ቀድሞ ተልኳል፤ ድጋሚ ማስተካከል አይቻልም።")
                    return@launch
                }
                val rankedRows = AcademicArchiveHelper.recomputeHomeroomRanks(validRows)
                val entity = HomeroomArchiveSheetEntity(
                    id = archiveId,
                    academicYear = cleanYear,
                    semester = cleanSemester,
                    grade = cleanGrade,
                    section = cleanSection,
                    subjectsJson = AcademicArchiveHelper.serializeSubjects(cleanSubjects),
                    rowsJson = AcademicArchiveHelper.serializeHomeroomRows(rankedRows),
                    isPublished = true,
                    isLocked = true,
                    updatedAt = System.currentTimeMillis()
                )
                val pushed = SupabaseSyncService.pushHomeroomArchiveSheet(entity)
                if (pushed) {
                    withContext(Dispatchers.IO) {
                        dao.insertHomeroomArchiveSheet(entity)
                    }
                    emitToast("🚀 የ$cleanYear ዓ.ም • $semLabel የ$cleanGrade-$cleanSection ስም ጠሪ ማጠቃለያ በቋሚነት ለአስተዳዳሪው ተልኳል!")
                    onPublished()
                } else {
                    val draftFallback = entity.copy(isPublished = false, isLocked = false)
                    withContext(Dispatchers.IO) {
                        dao.insertHomeroomArchiveSheet(draftFallback)
                    }
                    emitToast("⚠️ ኢንተርኔት ስላልተገኘ ረቂቁ በስልክ ተቀምጧል፤ ኢንተርኔት ሲኖር Publish ይጫኑ።")
                }
            } finally {
                _isArchiveCloudBusy.value = false
            }
        }
    }

    fun adminDeleteSubjectArchiveSheet(sheet: SubjectGradeSheetEntity) {
        if (!_isAdminLoggedIn.value) {
            emitToast("🔒 ይህን ፋይል መሰረዝ የሚችለው የት/ቤት አስተዳዳሪ ብቻ ነው!")
            return
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dao.deleteSubjectGradeSheetById(sheet.id)
            }
            val remoteOk = SupabaseSyncService.deleteRemoteSubjectGradeSheet(sheet.id)
            val semLabel = AcademicArchiveHelper.semesterLabel(sheet.semester)
            emitToast(
                if (remoteOk) "🗑️ '${sheet.subjectName}' (${sheet.academicYear} • $semLabel • ${sheet.grade}-${sheet.section}) ከቋሚ መዝገብ ተሰርዟል።"
                else "🗑️ ከስልክ ተሰርዟል (ከሰርቨር ለማጥፋት ኢንተርኔት ያረጋግጡ)።"
            )
        }
    }

    fun adminDeleteHomeroomArchiveSheet(sheet: HomeroomArchiveSheetEntity) {
        if (!_isAdminLoggedIn.value) {
            emitToast("🔒 ይህን ፋይል መሰረዝ የሚችለው የት/ቤት አስተዳዳሪ ብቻ ነው!")
            return
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dao.deleteHomeroomArchiveSheetById(sheet.id)
            }
            val remoteOk = SupabaseSyncService.deleteRemoteHomeroomArchiveSheet(sheet.id)
            val semLabel = AcademicArchiveHelper.semesterLabel(sheet.semester)
            emitToast(
                if (remoteOk) "🗑️ የስም ጠሪ ማጠቃለያ (${sheet.academicYear} • $semLabel • ${sheet.grade}-${sheet.section}) ከቋሚ መዝገብ ተሰርዟል።"
                else "🗑️ ከስልክ ተሰርዟል (ከሰርቨር ለማጥፋት ኢንተርኔት ያረጋግጡ)።"
            )
        }
    }

    // ================= STUDENT CODE-ONLY RESULT LOOKUP =================

    fun clearStudentResultLookup() {
        _studentResultLookupState.value = StudentResultLookupState.Idle
    }

    fun lookupStudentResultByCode(rawCode: String) {
        val code = TeacherAuthHelper.normalizeCode(rawCode)
        if (code.isEmpty()) {
            emitToast("እባክዎ የተሰጥዎትን የተማሪ ኮድ ያስገቡ።")
            return
        }

        viewModelScope.launch {
            _studentResultLookupState.value = StudentResultLookupState.Loading

            val online = isOnline.value
            if (online) {
                val remoteLookup = SupabaseSyncService.lookupRemotePublishedResultByCode(code)
                if (remoteLookup.reachedServer) {
                    if (remoteLookup.result != null) {
                        withContext(Dispatchers.IO) {
                            dao.insertStudentResult(remoteLookup.result)
                        }
                        _studentResultLookupState.value = StudentResultLookupState.Found(remoteLookup.result)
                    } else {
                        // Server says this code has no active published result right now
                        withContext(Dispatchers.IO) {
                            val localAny = dao.getAnyResultByCode(code)
                            if (localAny != null && localAny.isPublished) {
                                dao.deleteStudentResultById(localAny.id)
                            }
                        }
                        _studentResultLookupState.value = StudentResultLookupState.NotFound(
                            searchedCode = code,
                            offlineHint = false
                        )
                    }
                    return@launch
                }
            }

            // Offline fallback: check cached published results in Room
            val cached = withContext(Dispatchers.IO) {
                dao.getPublishedResultByCode(code)
            }
            if (cached != null) {
                _studentResultLookupState.value = StudentResultLookupState.Found(cached)
            } else {
                _studentResultLookupState.value = StudentResultLookupState.NotFound(
                    searchedCode = code,
                    offlineHint = !online
                )
            }
        }
    }

    // Student operations: notifies phone and syncs with cloud!
    fun addStudent(name: String, grade: String, section: String, context: Context? = null) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty() || grade.isEmpty() || section.isEmpty()) {
            emitToast("እባክዎ የተማሪውን ሙሉ ስም፣ Grade እና Section ያስገቡ።")
            return
        }

        viewModelScope.launch {
            val student = StudentEntity(
                id = UUID.randomUUID().toString(),
                name = trimmedName,
                grade = grade,
                section = section.uppercase()
            )
            dao.insertStudent(student)

            // Push to Supabase cloud
            SupabaseSyncService.pushStudent(student)

            context?.let {
                NotificationHelper.sendStudentAddedNotification(
                    context = it,
                    studentName = trimmedName,
                    grade = grade,
                    section = section.uppercase()
                )
            }

            emitToast("ተማሪ $trimmedName ተመዝግቧል፤ ወደ ክላውድ ተልኳል!")
        }
    }

    fun updateStudent(id: String, name: String, grade: String, section: String) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            emitToast("የተማሪው ስም ባዶ መሆን የለበትም።")
            return
        }

        viewModelScope.launch {
            val student = StudentEntity(
                id = id,
                name = trimmedName,
                grade = grade,
                section = section.uppercase()
            )
            dao.updateStudent(student)
            SupabaseSyncService.pushStudent(student)
            emitToast("የተማሪው መረጃ ተስተካክሏል።")
        }
    }

    fun deleteStudent(student: StudentEntity) {
        viewModelScope.launch {
            dao.deleteStudentById(student.id)
            SupabaseSyncService.deleteRemoteStudent(student.id)
            emitToast("${student.name} ተሰርዟል።")
        }
    }

    // Announcement operations: notifies phone and syncs with cloud!
    fun addAnnouncement(
        title: String,
        text: String,
        targetGrade: String,
        targetSection: String,
        sendNotification: Boolean,
        imageUri: Uri? = null,
        voiceFilePath: String? = null,
        voiceDurationSec: Int = 0,
        context: Context,
        wordUri: Uri? = null
    ) {
        val trimmedTitle = title.trim()
        val trimmedText = text.trim()
        val hasVoiceParam = !voiceFilePath.isNullOrBlank()
        val clampedDurationSec = voiceDurationSec.coerceIn(0, VoiceHelper.MAX_VOICE_DURATION_SEC)

        if (trimmedTitle.isEmpty() || (trimmedText.isEmpty() && imageUri == null && !hasVoiceParam && wordUri == null)) {
            emitToast("እባክዎ የማስታወቂያውን ርዕስ እና መልዕክት፣ ፎቶ፣ ድምጽ ወይም Word ፋይል ያስገቡ።")
            return
        }

        if (wordUri != null && !WordDocHelper.isWordDocument(context, wordUri)) {
            emitToast("እባክዎ .doc ወይም .docx የWord ፋይል ብቻ ይምረጡ።")
            return
        }

        viewModelScope.launch {
            val hasVoice = if (!voiceFilePath.isNullOrBlank()) {
                withContext(Dispatchers.IO) { File(voiceFilePath).exists() }
            } else false
            if (trimmedText.isEmpty() && imageUri == null && !hasVoice && wordUri == null) {
                emitToast("እባክዎ የማስታወቂያውን ርዕስ እና መልዕክት፣ ፎቶ፣ ድምጽ ወይም Word ፋይል ያስገቡ።")
                return@launch
            }
            val hasMedia = imageUri != null || hasVoice || wordUri != null
            try {
                val annId = UUID.randomUUID().toString()
                val now = System.currentTimeMillis()

                if (hasMedia) {
                    _announcementUploadProgress.value = AnnouncementUploadProgressState(
                        isUploading = true,
                        progressPercent = 1,
                        statusMessage = "ፋይሎችን በማዘጋጀት ላይ... 1%"
                    )
                }

                var processedImageUrl: String? = null
                if (imageUri != null) {
                    val processed = withContext(Dispatchers.IO) {
                        ImageHelper.processAndSaveImage(context, imageUri)
                    }
                    if (processed != null) {
                        processedImageUrl = processed.second
                        // Keep a local backup copy outside student localImagePath so student view still counts 1-100% on Download
                        withContext(Dispatchers.IO) {
                            try {
                                val src = File(processed.first)
                                val backup = File(ImageHelper.getAnnouncementImagesDir(context), "ann_img_backup_${annId}.jpg")
                                if (src.exists()) {
                                    src.copyTo(backup, overwrite = true)
                                    src.delete()
                                }
                            } catch (_: Exception) {}
                        }
                    }
                    _announcementUploadProgress.value = AnnouncementUploadProgressState(
                        isUploading = true,
                        progressPercent = 10,
                        statusMessage = "ፎቶ ተዘጋጅቷል... 10%"
                    )
                }

                var processedVoiceUrl: String? = null
                if (hasVoice && voiceFilePath != null) {
                    processedVoiceUrl = withContext(Dispatchers.IO) {
                        val src = File(voiceFilePath)
                        val backup = File(VoiceHelper.getAnnouncementVoicesDir(context), "ann_voc_backup_${annId}.m4a")
                        if (src.absolutePath != backup.absolutePath) {
                            src.copyTo(backup, overwrite = true)
                            try { src.delete() } catch (_: Exception) {}
                        }
                        VoiceHelper.encodeAudioFileToBase64DataUri(backup.absolutePath)
                    }
                    _announcementUploadProgress.value = AnnouncementUploadProgressState(
                        isUploading = true,
                        progressPercent = if (imageUri != null) 15 else 10,
                        statusMessage = "የድምፅ መልዕክት በመላክ ላይ... ${if (imageUri != null) 15 else 10}%"
                    )
                }

                var processedWordUrl: String? = null
                var processedWordName: String? = null
                var processedWordSize: String? = null
                if (wordUri != null) {
                    val wordDoc = withContext(Dispatchers.IO) {
                        WordDocHelper.processAndSaveWordDoc(context, wordUri, annId)
                    }
                    if (wordDoc == null) {
                        _announcementUploadProgress.value = AnnouncementUploadProgressState(
                            isUploading = false,
                            errorMessage = "የWord ፋይሉ ከ15MB በላይ ነው ወይም ሊነበብ አልቻለም"
                        )
                        emitToast("የWord ፋይሉን ማዘጋጀት አልተቻለም (ከ15MB በታች .doc/.docx መሆኑን ያረጋግጡ)።")
                        return@launch
                    }
                    processedWordUrl = wordDoc.base64Payload
                    processedWordName = wordDoc.fileName
                    processedWordSize = wordDoc.fileSizeFormatted
                    val pct = if (imageUri != null || hasVoice) 18 else 10
                    _announcementUploadProgress.value = AnnouncementUploadProgressState(
                        isUploading = true,
                        progressPercent = pct,
                        statusMessage = "📄 ${wordDoc.fileName} ተዘጋጅቷል... $pct%"
                    )
                }

                val announcement = AnnouncementEntity(
                    id = annId,
                    title = trimmedTitle,
                    text = trimmedText,
                    imageUrl = processedImageUrl,
                    localImagePath = null,
                    voiceUrl = processedVoiceUrl,
                    localVoicePath = null,
                    voiceDurationSec = clampedDurationSec,
                    wordDocUrl = processedWordUrl,
                    wordFileName = processedWordName,
                    wordFileSize = processedWordSize,
                    localWordPath = null,
                    targetGrade = targetGrade,
                    targetSection = targetSection,
                    createdAt = now,
                    updatedAt = now
                )
                dao.insertAnnouncement(announcement)

                // Push to Supabase cloud with live 1%-100% chunk progress
                val pushed = SupabaseSyncService.pushAnnouncement(announcement) { percent ->
                    if (hasMedia) {
                        val bounded = percent.coerceIn(1, 99)
                        _announcementUploadProgress.value = AnnouncementUploadProgressState(
                            isUploading = true,
                            progressPercent = bounded,
                            statusMessage = "ለተማሪዎች በመላክ ላይ... $bounded%"
                        )
                    }
                }

                // Store compact reference markers locally once synced
                if (pushed && (processedImageUrl != null || processedVoiceUrl != null || processedWordUrl != null)) {
                    dao.updateAnnouncement(
                        announcement.copy(
                            imageUrl = if (processedImageUrl != null) "CHUNKED_IMG:$annId" else null,
                            voiceUrl = if (processedVoiceUrl != null) "CHUNKED_VOICE:$annId" else null,
                            wordDocUrl = if (processedWordUrl != null) "CHUNKED_WORD:$annId" else null
                        )
                    )
                }

                if (sendNotification) {
                    val hasImg = imageUri != null
                    val hasWord = processedWordUrl != null
                    val wordLabel = processedWordName ?: "Word ፋይል"
                    val notifMessage = when {
                        hasWord && trimmedText.isNotBlank() -> "📄 $wordLabel — $trimmedText"
                        hasWord -> "📄 $wordLabel አዲስ የWord ፋይል ተልኳል! አውርደው ይክፈቱ።"
                        hasVoice && hasImg && trimmedText.isNotBlank() -> "🎙️📷 $trimmedText"
                        hasVoice && trimmedText.isNotBlank() -> "🎙️ የድምፅ መልዕክት፦ $trimmedText"
                        hasImg && trimmedText.isNotBlank() -> "📷 ፎቶ፦ $trimmedText"
                        trimmedText.isNotBlank() -> trimmedText
                        hasVoice && hasImg -> "🎙️📷 አዲስ የድምፅና የፎቶ ማስታወቂያ ተለጥፏል!"
                        hasVoice -> "🎙️ አዲስ የድምፅ ማስታወቂያ ተለቋል! ገብተው ያዳምጡ።"
                        else -> "📷 አዲስ ፎቶ ያለበት ማስታወቂያ ተለጥፏል!"
                    }
                    NotificationHelper.sendAnnouncementNotification(
                        context = context,
                        title = trimmedTitle,
                        message = notifMessage,
                        targetGrade = targetGrade,
                        targetSection = targetSection
                    )
                }

                if (hasMedia) {
                    if (pushed) {
                        _announcementUploadProgress.value = AnnouncementUploadProgressState(
                            isUploading = false,
                            isCompleted = true,
                            progressPercent = 100,
                            statusMessage = "✅ 100% - ለተማሪዎች ሙሉ በሙሉ ተለቋል!"
                        )
                    } else {
                        _announcementUploadProgress.value = AnnouncementUploadProgressState(
                            isUploading = false,
                            isCompleted = false,
                            errorMessage = "ወደ ክላውድ መላክ አልተቻለም (ኢንተርኔት ያረጋግጡ)"
                        )
                    }
                }

                val mediaTag = when {
                    processedWordUrl != null -> " ከWord ፋይል (${processedWordName ?: ""}) ጋር"
                    processedVoiceUrl != null && processedImageUrl != null -> " ከድምፅና ፎቶ ጋር"
                    processedVoiceUrl != null -> " ከድምፅ መልዕክት ጋር"
                    processedImageUrl != null -> " ከፎቶ ጋር"
                    else -> ""
                }
                if (pushed) {
                    emitToast("ማስታወቂያው$mediaTag ተለጥፏል፤ ወደ ክላውድ ተልኳል!")
                } else {
                    emitToast("ማስታወቂያው$mediaTag በስልክ ተቀምጧል፤ ወደ ክላውድ መላክ ግን አልተሳካም።")
                }
            } catch (oom: OutOfMemoryError) {
                if (hasMedia) {
                    _announcementUploadProgress.value = AnnouncementUploadProgressState(
                        isUploading = false,
                        errorMessage = "ፋይሉ ለስልኩ ሚሞሪ በጣም ትልቅ ነው"
                    )
                }
                emitToast("የተመረጠው ሚዲያ በጣም ትልቅ ስለሆነ ማስተናገድ አልተቻለም")
            } catch (e: Exception) {
                if (hasMedia) {
                    _announcementUploadProgress.value = AnnouncementUploadProgressState(
                        isUploading = false,
                        errorMessage = "ማስታወቂያውን በመላክ ላይ ችግር አጋጥሟል"
                    )
                }
                emitToast("ማስታወቂያውን በመጫን ላይ ችግር አጋጥሟል")
            }
        }
    }

    fun updateAnnouncement(
        id: String,
        title: String,
        text: String,
        targetGrade: String,
        targetSection: String,
        newImageUri: Uri? = null,
        context: Context? = null,
        newWordUri: Uri? = null
    ) {
        val trimmedTitle = title.trim()
        val trimmedText = text.trim()

        if (trimmedTitle.isEmpty()) {
            emitToast("እባክዎ የማስታወቂያውን ርዕስ ያስገቡ።")
            return
        }
        if (newWordUri != null && context != null && !WordDocHelper.isWordDocument(context, newWordUri)) {
            emitToast("እባክዎ .doc ወይም .docx የWord ፋይል ብቻ ይምረጡ።")
            return
        }

        viewModelScope.launch {
            val existing = allAnnouncements.value.find { it.id == id }
            var imageUrl = existing?.imageUrl
            var localImagePath = existing?.localImagePath
            var wordDocUrl = existing?.wordDocUrl
            var wordFileName = existing?.wordFileName
            var wordFileSize = existing?.wordFileSize
            var localWordPath = existing?.localWordPath

            if (newImageUri != null && context != null) {
                val processed = withContext(Dispatchers.IO) {
                    ImageHelper.processAndSaveImage(context, newImageUri)
                }
                if (processed != null) {
                    imageUrl = processed.second
                    withContext(Dispatchers.IO) {
                        try {
                            val src = File(processed.first)
                            val backup = File(ImageHelper.getAnnouncementImagesDir(context), "ann_img_backup_${id}.jpg")
                            if (src.exists()) {
                                src.copyTo(backup, overwrite = true)
                                val dlFile = File(ImageHelper.getAnnouncementImagesDir(context), "ann_dl_${id}.jpg")
                                src.copyTo(dlFile, overwrite = true)
                                src.delete()
                                localImagePath = dlFile.absolutePath
                                com.example.util.UiPerformanceUtils.markFileExists(dlFile.absolutePath, true)
                            }
                        } catch (_: Exception) {
                            localImagePath = processed.first
                        }
                    }
                }
            }

            if (newWordUri != null && context != null) {
                val wordDoc = withContext(Dispatchers.IO) {
                    WordDocHelper.processAndSaveWordDoc(context, newWordUri, id)
                }
                if (wordDoc == null) {
                    emitToast("የWord ፋይሉን ማዘጋጀት አልተቻለም (ከ15MB በታች .doc/.docx መሆኑን ያረጋግጡ)።")
                    return@launch
                }
                wordDocUrl = wordDoc.base64Payload
                wordFileName = wordDoc.fileName
                wordFileSize = wordDoc.fileSizeFormatted
                withContext(Dispatchers.IO) {
                    try {
                        val src = File(wordDoc.backupFilePath)
                        val dest = File(
                            WordDocHelper.getAnnouncementDocsDir(context),
                            WordDocHelper.buildSafeDownloadFileName(id, wordDoc.fileName)
                        )
                        if (src.exists()) {
                            src.copyTo(dest, overwrite = true)
                            localWordPath = dest.absolutePath
                            UiPerformanceUtils.markFileExists(dest.absolutePath, true)
                        }
                    } catch (_: Exception) {
                        localWordPath = wordDoc.backupFilePath
                    }
                }
            }

            val announcement = AnnouncementEntity(
                id = id,
                title = trimmedTitle,
                text = trimmedText,
                imageUrl = imageUrl,
                localImagePath = localImagePath,
                voiceUrl = existing?.voiceUrl,
                localVoicePath = existing?.localVoicePath,
                voiceDurationSec = existing?.voiceDurationSec ?: 0,
                wordDocUrl = wordDocUrl,
                wordFileName = wordFileName,
                wordFileSize = wordFileSize,
                localWordPath = localWordPath,
                targetGrade = targetGrade,
                targetSection = targetSection,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            dao.updateAnnouncement(announcement)
            val pushed = SupabaseSyncService.pushAnnouncement(announcement)
            if (pushed && (imageUrl != null || announcement.voiceUrl != null || wordDocUrl != null)) {
                dao.updateAnnouncement(
                    announcement.copy(
                        imageUrl = if (imageUrl != null) "CHUNKED_IMG:$id" else null,
                        voiceUrl = if (announcement.voiceUrl != null) "CHUNKED_VOICE:$id" else null,
                        wordDocUrl = if (wordDocUrl != null) "CHUNKED_WORD:$id" else null
                    )
                )
            }
            emitToast("ማስታወቂያው ተስተካክሏል።")
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            val existing = allAnnouncements.value.find { it.id == id }
            val appCtx = getApplication<Application>()
            withContext(Dispatchers.IO) {
                existing?.localImagePath?.let {
                    com.example.util.UiPerformanceUtils.invalidateFileCache(it)
                    try { File(it).delete() } catch (_: Exception) {}
                }
                existing?.localVoicePath?.let {
                    com.example.util.UiPerformanceUtils.invalidateFileCache(it)
                    try { File(it).delete() } catch (_: Exception) {}
                }
                existing?.localWordPath?.let {
                    com.example.util.UiPerformanceUtils.invalidateFileCache(it)
                    try { File(it).delete() } catch (_: Exception) {}
                }
                try { File(ImageHelper.getAnnouncementImagesDir(appCtx), "ann_img_backup_${id}.jpg").delete() } catch (_: Exception) {}
                try { File(VoiceHelper.getAnnouncementVoicesDir(appCtx), "ann_voc_backup_${id}.m4a").delete() } catch (_: Exception) {}
                try { File(WordDocHelper.getAnnouncementDocsDir(appCtx), "ann_doc_backup_${id}.doc").delete() } catch (_: Exception) {}
                try { File(WordDocHelper.getAnnouncementDocsDir(appCtx), "ann_doc_backup_${id}.docx").delete() } catch (_: Exception) {}
            }
            dao.deleteAnnouncementById(id)
            SupabaseSyncService.deleteRemoteAnnouncement(id)
            emitToast("ማስታወቂያው ተሰርዟል።")
        }
    }

    /**
     * Student photo download with visible 1% - 100% progress tracking,
     * streaming from cloud (or local backup if offline) and saving a local File.
     */
    fun downloadAnnouncementPhoto(
        announcement: AnnouncementEntity,
        context: Context,
        onDownloaded: (String) -> Unit = {}
    ) {
        if (_photoDownloadProgressMap.value[announcement.id]?.isDownloading == true) return

        viewModelScope.launch {
            try {
                val existingPath = announcement.localImagePath
                val alreadyReady = withContext(Dispatchers.IO) {
                    !existingPath.isNullOrBlank() && File(existingPath).exists() && File(existingPath).length() > 100L
                }
                if (alreadyReady && existingPath != null) {
                    com.example.util.UiPerformanceUtils.markFileExists(existingPath, true)
                    onDownloaded(existingPath)
                    return@launch
                }

                val destFile = withContext(Dispatchers.IO) {
                    File(ImageHelper.getAnnouncementImagesDir(context), "ann_dl_${announcement.id}.jpg")
                }
                val backupFile = withContext(Dispatchers.IO) {
                    File(ImageHelper.getAnnouncementImagesDir(context), "ann_img_backup_${announcement.id}.jpg")
                }

                _photoDownloadProgressMap.value = _photoDownloadProgressMap.value + (
                    announcement.id to AnnouncementMediaDownloadState(
                        announcementId = announcement.id,
                        isDownloading = true,
                        progressPercent = 1
                    )
                )

                var latestNetworkPct = 1
                var networkFinished = false

                // Smooth progress stepper so user always sees 1% -> 100% counting clearly
                val tickerJob = launch {
                    var displayed = 1
                    while (!networkFinished) {
                        val ceiling = maxOf(displayed, latestNetworkPct).coerceAtMost(85)
                        if (displayed < ceiling) {
                            displayed = (displayed + 2).coerceAtMost(ceiling)
                            _photoDownloadProgressMap.value = _photoDownloadProgressMap.value + (
                                announcement.id to AnnouncementMediaDownloadState(
                                    announcementId = announcement.id,
                                    isDownloading = true,
                                    progressPercent = displayed
                                )
                            )
                        } else if (displayed < 65) {
                            displayed += 1
                            _photoDownloadProgressMap.value = _photoDownloadProgressMap.value + (
                                announcement.id to AnnouncementMediaDownloadState(
                                    announcementId = announcement.id,
                                    isDownloading = true,
                                    progressPercent = displayed
                                )
                            )
                        }
                        kotlinx.coroutines.delay(25L)
                    }
                }

                val savedPath = withContext(Dispatchers.IO) {
                    if (destFile.exists() && destFile.length() > 50L) {
                        latestNetworkPct = 85
                        return@withContext destFile.absolutePath
                    }

                    val rawImagePayload: String? = if (announcement.imageUrl?.startsWith("CHUNKED_IMG:") == true) {
                        SupabaseSyncService.fetchRemoteAnnouncementMedia("IMG_${announcement.id}") { cur, total ->
                            val pct = ((cur.toFloat() / total.coerceAtLeast(1)) * 80f + 5f).toInt().coerceIn(5, 85)
                            if (pct > latestNetworkPct) latestNetworkPct = pct
                        }
                    } else {
                        announcement.imageUrl
                    }

                    val bytes = ImageHelper.decodeBase64ToBytes(rawImagePayload)
                    if (bytes != null && bytes.size > 50) {
                        destFile.writeBytes(bytes)
                        destFile.absolutePath
                    } else if (backupFile.exists() && backupFile.length() > 50L) {
                        backupFile.copyTo(destFile, overwrite = true)
                        destFile.absolutePath
                    } else {
                        null
                    }
                }

                networkFinished = true
                tickerJob.join()

                if (savedPath != null) {
                    val startPct = (_photoDownloadProgressMap.value[announcement.id]?.progressPercent ?: 70).coerceIn(10, 96)
                    for (p in startPct..100 step 4) {
                        _photoDownloadProgressMap.value = _photoDownloadProgressMap.value + (
                            announcement.id to AnnouncementMediaDownloadState(
                                announcementId = announcement.id,
                                isDownloading = true,
                                progressPercent = p.coerceAtMost(99)
                            )
                        )
                        kotlinx.coroutines.delay(20L)
                    }

                    com.example.util.UiPerformanceUtils.markFileExists(savedPath, true)
                    dao.updateAnnouncementLocalImage(announcement.id, savedPath)
                    _photoDownloadProgressMap.value = _photoDownloadProgressMap.value + (
                        announcement.id to AnnouncementMediaDownloadState(
                            announcementId = announcement.id,
                            isDownloading = false,
                            progressPercent = 100,
                            isCompleted = true
                        )
                    )
                    onDownloaded(savedPath)
                } else {
                    _photoDownloadProgressMap.value = _photoDownloadProgressMap.value + (
                        announcement.id to AnnouncementMediaDownloadState(
                            announcementId = announcement.id,
                            isDownloading = false,
                            progressPercent = 0,
                            errorMessage = "ፎቶውን ማውረድ አልተቻለም"
                        )
                    )
                    emitToast("❌ ፎቶውን ከሰርቨር ማውረድ አልተቻለም። እባክዎ ኢንተርኔትዎን ያረጋግጡ።")
                }
            } catch (e: Exception) {
                _photoDownloadProgressMap.value = _photoDownloadProgressMap.value + (
                    announcement.id to AnnouncementMediaDownloadState(
                        announcementId = announcement.id,
                        isDownloading = false,
                        progressPercent = 0,
                        errorMessage = e.localizedMessage
                    )
                )
                emitToast("❌ ፎቶውን በማውረድ ላይ ችግር አጋጥሟል።")
            }
        }
    }

    /**
     * Student voice message download with smooth visible 1% - 100% progress tracking.
     * Immediately triggers playback (switches ▶ to ⏸) when 100% completes.
     */
    fun downloadAnnouncementVoice(
        announcement: AnnouncementEntity,
        context: Context,
        onReadyToPlay: (String) -> Unit
    ) {
        if (_voiceDownloadProgressMap.value[announcement.id]?.isDownloading == true) return

        viewModelScope.launch {
            try {
                val existingPath = announcement.localVoicePath
                val alreadyReady = withContext(Dispatchers.IO) {
                    !existingPath.isNullOrBlank() && File(existingPath).exists() && File(existingPath).length() > 100L
                }
                if (alreadyReady && existingPath != null) {
                    com.example.util.UiPerformanceUtils.markFileExists(existingPath, true)
                    onReadyToPlay(existingPath)
                    return@launch
                }

                val destFile = withContext(Dispatchers.IO) {
                    File(VoiceHelper.getAnnouncementVoicesDir(context), "ann_voc_${announcement.id}.m4a")
                }
                val backupFile = withContext(Dispatchers.IO) {
                    File(VoiceHelper.getAnnouncementVoicesDir(context), "ann_voc_backup_${announcement.id}.m4a")
                }

                _voiceDownloadProgressMap.value = _voiceDownloadProgressMap.value + (
                    announcement.id to AnnouncementMediaDownloadState(
                        announcementId = announcement.id,
                        isDownloading = true,
                        progressPercent = 1
                    )
                )

                var latestNetworkPct = 1
                var networkFinished = false

                // Smooth visible 1..100 ticker synced with real network streaming
                val tickerJob = launch {
                    var displayed = 1
                    while (!networkFinished) {
                        val ceiling = maxOf(displayed, latestNetworkPct).coerceAtMost(85)
                        if (displayed < ceiling) {
                            displayed = (displayed + 2).coerceAtMost(ceiling)
                            _voiceDownloadProgressMap.value = _voiceDownloadProgressMap.value + (
                                announcement.id to AnnouncementMediaDownloadState(
                                    announcementId = announcement.id,
                                    isDownloading = true,
                                    progressPercent = displayed
                                )
                            )
                        } else if (displayed < 65) {
                            displayed += 1
                            _voiceDownloadProgressMap.value = _voiceDownloadProgressMap.value + (
                                announcement.id to AnnouncementMediaDownloadState(
                                    announcementId = announcement.id,
                                    isDownloading = true,
                                    progressPercent = displayed
                                )
                            )
                        }
                        kotlinx.coroutines.delay(22L)
                    }
                }

                val savedPath = withContext(Dispatchers.IO) {
                    if (destFile.exists() && destFile.length() > 50L) {
                        latestNetworkPct = 85
                        return@withContext destFile.absolutePath
                    }

                    val rawVoicePayload: String? = if (announcement.voiceUrl?.startsWith("CHUNKED_VOICE:") == true) {
                        SupabaseSyncService.fetchRemoteAnnouncementMedia("VOICE_${announcement.id}") { cur, total ->
                            val pct = ((cur.toFloat() / total.coerceAtLeast(1)) * 80f + 5f).toInt().coerceIn(5, 85)
                            if (pct > latestNetworkPct) latestNetworkPct = pct
                        }
                    } else {
                        announcement.voiceUrl
                    }

                    val bytes = VoiceHelper.decodeAudioDataUriToBytes(rawVoicePayload)
                    if (bytes != null && bytes.size > 50) {
                        destFile.writeBytes(bytes)
                        destFile.absolutePath
                    } else if (backupFile.exists() && backupFile.length() > 50L) {
                        backupFile.copyTo(destFile, overwrite = true)
                        destFile.absolutePath
                    } else {
                        null
                    }
                }

                networkFinished = true
                tickerJob.join()

                if (savedPath != null) {
                    val startPct = (_voiceDownloadProgressMap.value[announcement.id]?.progressPercent ?: 60).coerceIn(10, 96)
                    for (p in startPct..100 step 3) {
                        _voiceDownloadProgressMap.value = _voiceDownloadProgressMap.value + (
                            announcement.id to AnnouncementMediaDownloadState(
                                announcementId = announcement.id,
                                isDownloading = true,
                                progressPercent = p.coerceAtMost(99)
                            )
                        )
                        kotlinx.coroutines.delay(18L)
                    }

                    com.example.util.UiPerformanceUtils.markFileExists(savedPath, true)
                    dao.updateAnnouncementLocalVoice(announcement.id, savedPath)
                    _voiceDownloadProgressMap.value = _voiceDownloadProgressMap.value + (
                        announcement.id to AnnouncementMediaDownloadState(
                            announcementId = announcement.id,
                            isDownloading = false,
                            progressPercent = 100,
                            isCompleted = true
                        )
                    )
                    onReadyToPlay(savedPath)
                } else {
                    _voiceDownloadProgressMap.value = _voiceDownloadProgressMap.value + (
                        announcement.id to AnnouncementMediaDownloadState(
                            announcementId = announcement.id,
                            isDownloading = false,
                            progressPercent = 0,
                            errorMessage = "ድምጹን ማውረድ አልተቻለም"
                        )
                    )
                    emitToast("❌ የድምፅ መልዕክቱን ከሰርቨር ማውረድ አልተቻለም። እባክዎ ኢንተርኔትዎን ያረጋግጡ።")
                }
            } catch (e: Exception) {
                _voiceDownloadProgressMap.value = _voiceDownloadProgressMap.value + (
                    announcement.id to AnnouncementMediaDownloadState(
                        announcementId = announcement.id,
                        isDownloading = false,
                        progressPercent = 0,
                        errorMessage = e.localizedMessage
                    )
                )
                emitToast("❌ ድምጹን በማውረድ ላይ ችግር አጋጥሟል።")
            }
        }
    }

    /**
     * Student Word document (.doc / .docx) download with smooth visible 1% - 100% progress tracking.
     * Saves cleanly inside app filesDir/announcement_docs so students can immediately tap "Open with".
     */
    fun downloadAnnouncementWord(
        announcement: AnnouncementEntity,
        context: Context,
        onDownloaded: (String) -> Unit = {}
    ) {
        if (_wordDownloadProgressMap.value[announcement.id]?.isDownloading == true) return

        viewModelScope.launch {
            try {
                val existingPath = announcement.localWordPath
                val alreadyReady = withContext(Dispatchers.IO) {
                    !existingPath.isNullOrBlank() && File(existingPath).exists() && File(existingPath).length() > 0L
                }
                if (alreadyReady && existingPath != null) {
                    UiPerformanceUtils.markFileExists(existingPath, true)
                    onDownloaded(existingPath)
                    return@launch
                }

                val ext = WordDocHelper.getExtension(announcement.wordFileName)
                val destFile = withContext(Dispatchers.IO) {
                    File(
                        WordDocHelper.getAnnouncementDocsDir(context),
                        WordDocHelper.buildSafeDownloadFileName(announcement.id, announcement.wordFileName)
                    )
                }
                val backupFile = withContext(Dispatchers.IO) {
                    File(
                        WordDocHelper.getAnnouncementDocsDir(context),
                        "ann_doc_backup_${announcement.id}.$ext"
                    )
                }

                _wordDownloadProgressMap.value = _wordDownloadProgressMap.value + (
                    announcement.id to AnnouncementMediaDownloadState(
                        announcementId = announcement.id,
                        isDownloading = true,
                        progressPercent = 1
                    )
                )

                var latestNetworkPct = 1
                var networkFinished = false

                val tickerJob = launch {
                    var displayed = 1
                    while (!networkFinished) {
                        val ceiling = maxOf(displayed, latestNetworkPct).coerceAtMost(85)
                        if (displayed < ceiling) {
                            displayed = (displayed + 2).coerceAtMost(ceiling)
                            _wordDownloadProgressMap.value = _wordDownloadProgressMap.value + (
                                announcement.id to AnnouncementMediaDownloadState(
                                    announcementId = announcement.id,
                                    isDownloading = true,
                                    progressPercent = displayed
                                )
                            )
                        } else if (displayed < 65) {
                            displayed += 1
                            _wordDownloadProgressMap.value = _wordDownloadProgressMap.value + (
                                announcement.id to AnnouncementMediaDownloadState(
                                    announcementId = announcement.id,
                                    isDownloading = true,
                                    progressPercent = displayed
                                )
                            )
                        }
                        kotlinx.coroutines.delay(24L)
                    }
                }

                val savedPath = withContext(Dispatchers.IO) {
                    if (destFile.exists() && destFile.length() > 0L) {
                        latestNetworkPct = 85
                        return@withContext destFile.absolutePath
                    }

                    val rawWordPayload: String? = if (announcement.wordDocUrl?.startsWith("CHUNKED_WORD:") == true) {
                        SupabaseSyncService.fetchRemoteAnnouncementMedia("WORD_${announcement.id}") { cur, total ->
                            val pct = ((cur.toFloat() / total.coerceAtLeast(1)) * 80f + 5f).toInt().coerceIn(5, 85)
                            if (pct > latestNetworkPct) latestNetworkPct = pct
                        }
                    } else {
                        announcement.wordDocUrl
                    }

                    val bytes = WordDocHelper.decodeBase64ToBytes(rawWordPayload)
                    if (bytes != null && bytes.isNotEmpty()) {
                        destFile.writeBytes(bytes)
                        destFile.absolutePath
                    } else if (backupFile.exists() && backupFile.length() > 0L) {
                        backupFile.copyTo(destFile, overwrite = true)
                        destFile.absolutePath
                    } else {
                        null
                    }
                }

                networkFinished = true
                tickerJob.join()

                if (savedPath != null) {
                    val startPct = (_wordDownloadProgressMap.value[announcement.id]?.progressPercent ?: 70).coerceIn(10, 96)
                    for (p in startPct..100 step 4) {
                        _wordDownloadProgressMap.value = _wordDownloadProgressMap.value + (
                            announcement.id to AnnouncementMediaDownloadState(
                                announcementId = announcement.id,
                                isDownloading = true,
                                progressPercent = p.coerceAtMost(99)
                            )
                        )
                        kotlinx.coroutines.delay(20L)
                    }

                    UiPerformanceUtils.markFileExists(savedPath, true)
                    dao.updateAnnouncementLocalWord(announcement.id, savedPath)
                    _wordDownloadProgressMap.value = _wordDownloadProgressMap.value + (
                        announcement.id to AnnouncementMediaDownloadState(
                            announcementId = announcement.id,
                            isDownloading = false,
                            progressPercent = 100,
                            isCompleted = true
                        )
                    )
                    emitToast("✅ ${announcement.wordFileName ?: "Word ፋይል"} ወርዷል — Open with ይንኩ!")
                    onDownloaded(savedPath)
                } else {
                    _wordDownloadProgressMap.value = _wordDownloadProgressMap.value + (
                        announcement.id to AnnouncementMediaDownloadState(
                            announcementId = announcement.id,
                            isDownloading = false,
                            progressPercent = 0,
                            errorMessage = "Word ፋይሉን ማውረድ አልተቻለም"
                        )
                    )
                    emitToast("❌ Word ፋይሉን ከሰርቨር ማውረድ አልተቻለም። እባክዎ ኢንተርኔትዎን ያረጋግጡ።")
                }
            } catch (e: Exception) {
                _wordDownloadProgressMap.value = _wordDownloadProgressMap.value + (
                    announcement.id to AnnouncementMediaDownloadState(
                        announcementId = announcement.id,
                        isDownloading = false,
                        progressPercent = 0,
                        errorMessage = e.localizedMessage
                    )
                )
                emitToast("❌ Word ፋይሉን በማውረድ ላይ ችግር አጋጥሟል።")
            }
        }
    }

    // ================= USEFUL LINKS =================
    fun addUsefulLink(
        title: String,
        url: String,
        description: String = "",
        category: String = "አጠቃላይ",
        context: Context? = null
    ) {
        val trimmedTitle = title.trim()
        var trimmedUrl = url.trim()

        if (trimmedTitle.isEmpty() || trimmedUrl.isEmpty()) {
            emitToast("እባክዎ የሊንኩን ርዕስ እና የድረ-ገጽ አድራሻ (URL) ያስገቡ!")
            return
        }

        if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
            trimmedUrl = "https://$trimmedUrl"
        }

        viewModelScope.launch {
            val link = UsefulLinkEntity(
                id = "link-${UUID.randomUUID().toString().take(8)}",
                title = trimmedTitle,
                url = trimmedUrl,
                description = description.trim(),
                category = category.trim().ifEmpty { "አጠቃላይ" },
                createdAt = System.currentTimeMillis()
            )

            dao.insertUsefulLink(link)
            SupabaseSyncService.pushUsefulLink(link)

            context?.let {
                NotificationHelper.sendUsefulLinkNotification(
                    context = it,
                    title = trimmedTitle,
                    url = trimmedUrl,
                    category = category.trim().ifEmpty { "አጠቃላይ" }
                )
            }

            emitToast("✅ ጠቃሚ ሊንክ '$trimmedTitle' ተለቋል፤ ወደ ክላውድ ተልኳል!")
        }
    }

    fun updateUsefulLink(
        id: String,
        title: String,
        url: String,
        description: String,
        category: String
    ) {
        val trimmedTitle = title.trim()
        var trimmedUrl = url.trim()

        if (trimmedTitle.isEmpty() || trimmedUrl.isEmpty()) {
            emitToast("እባክዎ የሊንኩን ርዕስ እና URL ያስገቡ!")
            return
        }

        if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
            trimmedUrl = "https://$trimmedUrl"
        }

        viewModelScope.launch {
            val link = UsefulLinkEntity(
                id = id,
                title = trimmedTitle,
                url = trimmedUrl,
                description = description.trim(),
                category = category.trim().ifEmpty { "አጠቃላይ" },
                createdAt = System.currentTimeMillis()
            )

            dao.updateUsefulLink(link)
            SupabaseSyncService.pushUsefulLink(link)
            emitToast("ሊንኩ ተስተካክሏል!")
        }
    }

    fun deleteUsefulLink(id: String) {
        viewModelScope.launch {
            dao.deleteUsefulLinkById(id)
            SupabaseSyncService.deleteRemoteUsefulLink(id)
            emitToast("ሊንኩ ተሰርዟል!")
        }
    }

    // Rules operations: notifies phone and syncs with cloud!
    fun addRule(title: String, text: String, context: Context? = null) {
        val trimmedTitle = title.trim()
        val trimmedText = text.trim()

        if (trimmedTitle.isEmpty() || trimmedText.isEmpty()) {
            emitToast("እባክዎ የህጉን ርዕስና ዝርዝር ያስገቡ።")
            return
        }

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val rule = SchoolRuleEntity(
                id = UUID.randomUUID().toString(),
                title = trimmedTitle,
                text = trimmedText,
                createdAt = now,
                updatedAt = now
            )
            dao.insertRule(rule)
            SupabaseSyncService.pushRule(rule)

            context?.let {
                NotificationHelper.sendRuleNotification(it, trimmedTitle, trimmedText)
            }

            emitToast("የትምህርት ቤት ህጉ ተቀምጧል፤ ወደ ክላውድ ተልኳል!")
        }
    }

    fun updateRule(id: String, title: String, text: String, context: Context? = null) {
        val trimmedTitle = title.trim()
        val trimmedText = text.trim()

        if (trimmedTitle.isEmpty() || trimmedText.isEmpty()) {
            emitToast("እባክዎ የህጉን ርዕስና ዝርዝር ያስገቡ።")
            return
        }

        viewModelScope.launch {
            val existing = allRules.value.find { it.id == id }
            val rule = SchoolRuleEntity(
                id = id,
                title = trimmedTitle,
                text = trimmedText,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            dao.updateRule(rule)
            SupabaseSyncService.pushRule(rule)

            context?.let {
                NotificationHelper.sendRuleNotification(it, trimmedTitle, trimmedText)
            }

            emitToast("ህጉ ተስተካክሏል!")
        }
    }

    fun deleteRule(id: String) {
        viewModelScope.launch {
            dao.deleteRuleById(id)
            SupabaseSyncService.deleteRemoteRule(id)
            emitToast("ህጉ ተሰርዟል።")
        }
    }

    fun testInstantNotification(context: Context) {
        val success = NotificationHelper.sendTestNotification(context)
        if (success) {
            emitToast("የሙከራ ኖቲፊኬሽን ተልኳል! ስልክዎ ላይ ይመልከቱ።")
        } else {
            emitToast("እባክዎ የኖቲፊኬሽን ፈቃድ (Permission) ይፍቀዱ።")
        }
    }

    fun sendWelcomeNotification(context: Context) {
        NotificationHelper.sendWelcomeNotification(context)
    }

    fun emitToast(message: String) {
        viewModelScope.launch {
            _toastEvent.emit(message)
        }
    }

    // ================= TEXTBOOKS (PDF BOOKS) =================
    fun uploadTextbook(
        title: String,
        subject: String,
        grade: String,
        fileUri: android.net.Uri?,
        context: Context
    ) {
        val trimmedTitle = title.trim()
        val trimmedSubject = subject.trim()
        if (trimmedTitle.isEmpty() || trimmedSubject.isEmpty()) {
            emitToast("እባክዎ የመጽሐፉን ርዕስ እና የትምህርት ዓይነት ያስገቡ!")
            return
        }

        if (fileUri == null) {
            emitToast("እባክዎ መጀመሪያ ከስልክዎ ትክክለኛውን የPDF መጽሐፍ ፋይል ይምረጡ!")
            return
        }

        viewModelScope.launch {
            try {
                _uploadProgress.value = UploadProgressState(
                    isUploading = true,
                    bookTitle = trimmedTitle,
                    progressPercent = 5,
                    statusMessage = "የPDF ፋይሉን በማዘጋጀት ላይ..."
                )

                val preCheckBytes = withContext(Dispatchers.IO) {
                    PdfHelper.getFileSizeBytes(context, fileUri)
                }
                if (preCheckBytes > 25L * 1024L * 1024L) {
                    val preSizeFormatted = PdfHelper.formatFileSize(preCheckBytes)
                    _uploadProgress.value = UploadProgressState(
                        isUploading = false,
                        bookTitle = trimmedTitle,
                        errorMessage = "PDF ፋይሉ ከ25 MB በላይ መሆን የለበትም ($preSizeFormatted)"
                    )
                    emitToast("እባክዎ ከ25 MB ያነሰ የPDF መጽሐፍ ይምረጡ ($preSizeFormatted)")
                    return@launch
                }

                val bookId = "book-$grade-${UUID.randomUUID().toString().take(8)}"
                val targetFileName = "${trimmedSubject}_Grade${grade}_${System.currentTimeMillis()}.pdf"

                val (filePath, sizeFormatted) = withContext(Dispatchers.IO) {
                    PdfHelper.copyUriToAppStorage(context, fileUri, targetFileName)
                }
                val file = java.io.File(filePath)
                val totalBytes = withContext(Dispatchers.IO) { file.length() }
                if (totalBytes <= 0L) {
                    throw java.io.IOException("የተመረጠው የPDF ፋይል ባዶ ነው")
                }
                if (totalBytes > 25L * 1024L * 1024L) {
                    withContext(Dispatchers.IO) { file.delete() }
                    _uploadProgress.value = UploadProgressState(
                        isUploading = false,
                        bookTitle = trimmedTitle,
                        errorMessage = "PDF ፋይሉ ከ25 MB በላይ መሆን የለበትም ($sizeFormatted)"
                    )
                    emitToast("እባክዎ ከ25 MB ያነሰ የPDF መጽሐፍ ይምረጡ ($sizeFormatted)")
                    return@launch
                }

                _uploadProgress.value = UploadProgressState(
                    isUploading = true,
                    bookTitle = trimmedTitle,
                    progressPercent = 10,
                    uploadedMbFormatted = "0.1 MB",
                    totalMbFormatted = sizeFormatted,
                    statusMessage = "ፋይሉን ወደ ሰርቨር በማስተላለፍ ላይ..."
                )

                val pdfBase64 = withContext(Dispatchers.IO) {
                    val fileBytes = file.readBytes()
                    android.util.Base64.encodeToString(fileBytes, android.util.Base64.NO_WRAP)
                }

                val book = TextbookEntity(
                    id = bookId,
                    title = trimmedTitle,
                    subject = trimmedSubject,
                    grade = grade,
                    fileName = targetFileName,
                    fileSizeFormatted = sizeFormatted,
                    localFilePath = filePath,
                    isDownloaded = true
                )

                // 1. Save locally
                dao.insertTextbook(book)

                // 2. Push to Supabase Cloud in chunks with 1% - 100% progress counter
                val cloudSuccess = SupabaseSyncService.pushTextbook(book, pdfBase64) { current, total ->
                    val percent = ((current.toFloat() / total) * 90f + 10f).toInt().coerceIn(10, 99)
                    val uploadedBytes = (totalBytes * current / total)
                    val uploadedFormatted = PdfHelper.formatFileSize(uploadedBytes)
                    _uploadProgress.value = UploadProgressState(
                        isUploading = true,
                        bookTitle = trimmedTitle,
                        progressPercent = percent,
                        uploadedMbFormatted = uploadedFormatted,
                        totalMbFormatted = sizeFormatted,
                        statusMessage = "በመጫን ላይ... $percent%"
                    )
                }

                if (cloudSuccess) {
                    // 3. Push announcement to notify students
                    val announcement = AnnouncementEntity(
                        id = UUID.randomUUID().toString(),
                        title = "📚 አዲስ የመማሪያ መጽሐፍ ተለቋል!",
                        text = "ለ${grade}ኛ ክፍል: '$trimmedTitle' ($trimmedSubject) መጽሐፍ አሁን ተለቋል! በ'የተማሪዎች መጽሐፍት' ገጽ ገብተው አውርደው ያንብቡ።",
                        targetGrade = grade,
                        targetSection = "all"
                    )
                    dao.insertAnnouncement(announcement)
                    SupabaseSyncService.pushAnnouncement(announcement)

                    NotificationHelper.sendTextbookNotification(
                        context = context,
                        title = trimmedTitle,
                        subject = trimmedSubject,
                        grade = grade
                    )

                    _uploadProgress.value = UploadProgressState(
                        isUploading = false,
                        isCompleted = true,
                        bookTitle = trimmedTitle,
                        progressPercent = 100,
                        uploadedMbFormatted = sizeFormatted,
                        totalMbFormatted = sizeFormatted,
                        statusMessage = "✅ 100% - መጽሐፉ ሙሉ በሙሉ ተጭኗል!"
                    )
                    emitToast("✅ '$trimmedTitle' ($sizeFormatted) ለተማሪዎች በስኬት ተለቋል!")
                } else {
                    _uploadProgress.value = UploadProgressState(
                        isUploading = false,
                        errorMessage = "መጽሐፉን ወደ ሰርቨር መላክ አልተቻለም"
                    )
                    emitToast("መጽሐፉ በስልክ ተቀምጧል፤ ወደ ሰርቨር መጫን አልተሳካም።")
                }
            } catch (oom: OutOfMemoryError) {
                _uploadProgress.value = UploadProgressState(
                    isUploading = false,
                    errorMessage = "ፋይሉ ለስልኩ ሚሞሪ በጣም ትልቅ ነው"
                )
                emitToast("የPDF ፋይሉ በጣም ትልቅ ስለሆነ መጫን አልተቻለም። እባክዎ አነስ ያለ PDF ይጠቀሙ።")
            } catch (e: Exception) {
                _uploadProgress.value = UploadProgressState(
                    isUploading = false,
                    errorMessage = e.localizedMessage ?: "ያልታወቀ ስህተት አጋጥሟል"
                )
                emitToast("መጽሐፉን በመጫን ላይ ችግር አጋጥሟል፡ ${e.localizedMessage}")
            }
        }
    }

    fun clearUploadProgress() {
        _uploadProgress.value = UploadProgressState()
    }

    fun downloadOrInstallTextbook(book: TextbookEntity, context: Context) {
        viewModelScope.launch {
            try {
                val (destinationFile, existingReadyPath) = withContext(Dispatchers.IO) {
                    val booksDir = PdfHelper.getBooksDir(context)
                    val dest = java.io.File(booksDir, book.fileName)
                    val readyPath = when {
                        !book.localFilePath.isNullOrEmpty() &&
                            java.io.File(book.localFilePath).exists() &&
                            java.io.File(book.localFilePath).length() > 100 -> book.localFilePath
                        dest.exists() && dest.length() > 100 -> dest.absolutePath
                        else -> null
                    }
                    dest to readyPath
                }

                // If already downloaded locally and valid
                if (existingReadyPath != null) {
                    com.example.util.UiPerformanceUtils.markFileExists(existingReadyPath, true)
                    dao.updateTextbookDownloaded(book.id, true, existingReadyPath)
                    emitToast("መጽሐፉ አስቀድሞ በስልክዎ ላይ ይገኛል።")
                    return@launch
                }

                // Initial download state
                _downloadProgressMap.value = _downloadProgressMap.value + (book.id to DownloadProgressState(
                    bookId = book.id,
                    isDownloading = true,
                    progressPercent = 5,
                    downloadedMbFormatted = "0.1 MB",
                    totalMbFormatted = book.fileSizeFormatted,
                    statusMessage = "ማውረድ በመጀመር ላይ..."
                ))

                // Fetch remote PDF chunks from Supabase with live progress callback
                val remotePdfBase64 = SupabaseSyncService.fetchRemoteTextbookPdf(book.id) { current, total ->
                    val percent = ((current.toFloat() / total) * 95f + 5f).toInt().coerceIn(5, 99)
                    _downloadProgressMap.value = _downloadProgressMap.value + (book.id to DownloadProgressState(
                        bookId = book.id,
                        isDownloading = true,
                        progressPercent = percent,
                        totalMbFormatted = book.fileSizeFormatted,
                        statusMessage = "በማውረድ ላይ... $percent%"
                    ))
                }

                if (!remotePdfBase64.isNullOrEmpty()) {
                    val sizeFormatted = withContext(Dispatchers.IO) {
                        val bytes = android.util.Base64.decode(remotePdfBase64, android.util.Base64.DEFAULT)
                        if (bytes.size > 100) {
                            destinationFile.writeBytes(bytes)
                            PdfHelper.formatFileSize(destinationFile.length())
                        } else {
                            null
                        }
                    }
                    if (sizeFormatted != null) {
                        com.example.util.UiPerformanceUtils.markFileExists(destinationFile.absolutePath, true)
                        dao.updateTextbookDownloaded(book.id, true, destinationFile.absolutePath)

                        _downloadProgressMap.value = _downloadProgressMap.value + (book.id to DownloadProgressState(
                            bookId = book.id,
                            isDownloading = false,
                            isCompleted = true,
                            progressPercent = 100,
                            downloadedMbFormatted = sizeFormatted,
                            totalMbFormatted = sizeFormatted,
                            statusMessage = "✅ 100% - ሙሉ በሙሉ ወርዷል!"
                        ))
                        emitToast("✅ '${book.title}' መጽሐፍ ($sizeFormatted) በስኬት ተጭኗል! አሁን በኦፍላይን ማንበብ ይችላሉ።")
                        return@launch
                    }
                }

                // If remote fetch failed or returned empty: DO NOT CREATE FAKE SAMPLE!
                _downloadProgressMap.value = _downloadProgressMap.value + (book.id to DownloadProgressState(
                    bookId = book.id,
                    isDownloading = false,
                    errorMessage = "መጽሐፉን ከሰርቨር ማውረድ አልተቻለም"
                ))
                emitToast("❌ መጽሐፉን ከሰርቨር ማውረድ አልተቻለም። እባክዎ ኢንተርኔትዎን ያረጋግጡ።")
            } catch (oom: OutOfMemoryError) {
                _downloadProgressMap.value = _downloadProgressMap.value + (book.id to DownloadProgressState(
                    bookId = book.id,
                    isDownloading = false,
                    errorMessage = "መጽሐፉ ለስልኩ ሚሞሪ በጣም ትልቅ ነው"
                ))
                emitToast("መጽሐፉ ለስልኩ RAM በጣም ትልቅ ስለሆነ ማውረድ አልተቻለም።")
            } catch (e: Exception) {
                _downloadProgressMap.value = _downloadProgressMap.value + (book.id to DownloadProgressState(
                    bookId = book.id,
                    isDownloading = false,
                    errorMessage = e.localizedMessage
                ))
                emitToast("መጽሐፉን በማውረድ ላይ ችግር አጋጥሟል፡ ${e.localizedMessage}")
            }
        }
    }

    fun deleteTextbook(id: String, filePath: String?) {
        viewModelScope.launch {
            if (!filePath.isNullOrEmpty()) {
                try {
                    val file = java.io.File(filePath)
                    if (file.exists()) file.delete()
                } catch (_: Exception) {}
            }
            dao.deleteTextbookById(id)
            SupabaseSyncService.deleteRemoteTextbook(id)
            emitToast("መጽሐፉ ከስልክና ከክላውድ ተሰርዟል!")
        }
    }

    private suspend fun purgeSampleBooksInternal() {
        withContext(Dispatchers.IO) {
            try {
                // 1. Delete from local Room database
                dao.deleteSampleTextbooks()

                // 2. Delete sample files from app storage
                val booksDir = PdfHelper.getBooksDir(getApplication())
                if (booksDir.exists()) {
                    booksDir.listFiles()?.forEach { file ->
                        val name = file.name
                        if (name.contains("sample", ignoreCase = true) ||
                            name.startsWith("Grade9_") ||
                            name.startsWith("Grade10_") ||
                            name.startsWith("Grade11_") ||
                            name.startsWith("Grade12_")
                        ) {
                            file.delete()
                        }
                    }
                }

                // 3. Purge from Supabase Cloud
                SupabaseSyncService.purgeSampleTextbooksFromCloud()
            } catch (e: Exception) {
                Log.e("SchoolViewModel", "Error purging sample books", e)
            }
        }
    }

    fun deleteSampleBooks(context: Context? = null) {
        viewModelScope.launch {
            emitToast("የናሙና መጽሐፍትን በማጥፋት ላይ...")
            purgeSampleBooksInternal()
            emitToast("🗑️ ሁሉም ናሙና መጽሐፍት ከስልክ እና ከክላውድ ተሰርዘዋል! አሁን እራስዎ እውነተኛ መጽሐፍትን መጫን ይችላሉ።")
        }
    }

    fun clearAllBooks(context: Context? = null) {
        viewModelScope.launch {
            emitToast("ሁሉንም መጽሐፍት በማጥፋት ላይ...")
            withContext(Dispatchers.IO) {
                try {
                    val books = dao.getAllTextbooksDirect()
                    for (b in books) {
                        if (!b.localFilePath.isNullOrEmpty()) {
                            try {
                                java.io.File(b.localFilePath).delete()
                            } catch (_: Exception) {}
                        }
                        SupabaseSyncService.deleteRemoteTextbook(b.id)
                    }
                    dao.deleteAllTextbooks()
                    val booksDir = PdfHelper.getBooksDir(getApplication())
                    if (booksDir.exists()) {
                        booksDir.listFiles()?.forEach { it.delete() }
                    }
                } catch (e: Exception) {
                    Log.e("SchoolViewModel", "Error clearing all books", e)
                }
            }
            emitToast("🧹 ሁሉም መጽሐፍት በሙሉ ተሰርዘዋል! አዲስ መጽሐፍትን መጫን ይችላሉ።")
        }
    }

    // ================= STUDENT NOTES (NOTE BOOK) =================
    fun saveNote(
        id: String?,
        title: String,
        content: String,
        subject: String = "አጠቃላይ",
        colorIndex: Int = 0
    ) {
        val trimmedTitle = title.trim()
        val trimmedContent = content.trim()
        if (trimmedTitle.isEmpty() && trimmedContent.isEmpty()) {
            emitToast("እባክዎ ቢያንስ ርዕስ ወይም ማስታወሻ ይጻፉ!")
            return
        }

        val finalTitle = if (trimmedTitle.isNotEmpty()) trimmedTitle else "ያለ ርዕስ ማስታወሻ"

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existing = if (id != null) allNotes.value.find { it.id == id } else null
            val note = StudentNoteEntity(
                id = id ?: "note-${UUID.randomUUID().toString().take(8)}",
                title = finalTitle,
                content = trimmedContent,
                subject = subject.ifBlank { "አጠቃላይ" },
                colorIndex = colorIndex,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            dao.insertNote(note)
            emitToast("✅ '$finalTitle' በራሱ ሴቭ ሆኖ ተቀምጧል!")
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch {
            dao.deleteNoteById(id)
            emitToast("🗑️ ማስታወሻው ተሰርዟል።")
        }
    }

    // ================= IN-APP GITHUB APK UPDATER =================
    private fun restorePendingUpdateOnStartup() {
        val appContext = getApplication<Application>()
        val pending = AppUpdater.loadPendingDownloadedRelease(appContext) ?: return
        val canInstall = AppUpdater.canInstallPackages(appContext)
        val mismatch = AppUpdater.hasSignatureMismatch(appContext, pending.release)

        _appUpdateState.value = AppUpdateUiState(
            status = AppUpdateStatus.ReadyToInstall(
                release = pending.release,
                apkFilePath = pending.apkFile.absolutePath,
                needsUnknownSourcePermission = !canInstall,
                signatureMismatch = mismatch
            ),
            showDialog = pending.awaitingPermissionReturn,
            badgeRelease = pending.release
        )

        if (pending.awaitingPermissionReturn) {
            _currentScreen.value = Screen.Home
        }
    }

    fun checkForAppUpdate(silent: Boolean = false) {
        val appContext = getApplication<Application>()
        val currentStatus = _appUpdateState.value.status
        if (currentStatus is AppUpdateStatus.Downloading) {
            if (!silent) {
                _appUpdateState.value = _appUpdateState.value.copy(showDialog = true)
            }
            return
        }
        val cachedPending = AppUpdater.loadPendingDownloadedRelease(appContext)
        if (cachedPending != null) {
            val canInstall = AppUpdater.canInstallPackages(appContext)
            val mismatch = AppUpdater.hasSignatureMismatch(appContext, cachedPending.release)
            _appUpdateState.value = _appUpdateState.value.copy(
                status = AppUpdateStatus.ReadyToInstall(
                    release = cachedPending.release,
                    apkFilePath = cachedPending.apkFile.absolutePath,
                    needsUnknownSourcePermission = !canInstall,
                    signatureMismatch = mismatch
                ),
                showDialog = !silent || cachedPending.awaitingPermissionReturn,
                badgeRelease = cachedPending.release
            )
            // If returning from Settings permission, keep ReadyToInstall focused without network check
            if (cachedPending.awaitingPermissionReturn || !isOnline.value) {
                return
            }
            // Otherwise also silently check if an even newer release was published beyond cachedPending
            appUpdateJob?.cancel()
            appUpdateJob = viewModelScope.launch {
                val outcome = AppUpdater.checkForUpdate(appContext)
                if (outcome is UpdateCheckOutcome.Available &&
                    outcome.release.versionCode > cachedPending.release.versionCode
                ) {
                    _appUpdateState.value = _appUpdateState.value.copy(
                        status = AppUpdateStatus.UpdateAvailable(
                            release = outcome.release,
                            currentVersionName = outcome.currentVersionName,
                            currentVersionCode = outcome.currentVersionCode
                        ),
                        showDialog = !silent || _appUpdateState.value.showDialog,
                        badgeRelease = outcome.release
                    )
                }
            }
            return
        }

        appUpdateJob?.cancel()
        appUpdateJob = viewModelScope.launch {
            checkForAppUpdateInternal(silent = silent)
        }
    }

    private suspend fun checkForAppUpdateInternal(silent: Boolean) {
        val appContext = getApplication<Application>()
        if (!silent) {
            _appUpdateState.value = _appUpdateState.value.copy(
                status = AppUpdateStatus.Checking,
                showDialog = true
            )
        }

        when (val outcome = AppUpdater.checkForUpdate(appContext)) {
            is UpdateCheckOutcome.Available -> {
                _appUpdateState.value = _appUpdateState.value.copy(
                    status = if (!silent || _appUpdateState.value.showDialog) {
                        AppUpdateStatus.UpdateAvailable(
                            release = outcome.release,
                            currentVersionName = outcome.currentVersionName,
                            currentVersionCode = outcome.currentVersionCode
                        )
                    } else {
                        AppUpdateStatus.Idle(
                            currentVersionName = outcome.currentVersionName,
                            currentVersionCode = outcome.currentVersionCode,
                            availableRelease = outcome.release
                        )
                    },
                    showDialog = !silent || _appUpdateState.value.showDialog,
                    badgeRelease = outcome.release
                )
            }

            is UpdateCheckOutcome.UpToDate -> {
                _appUpdateState.value = _appUpdateState.value.copy(
                    status = if (!silent) {
                        AppUpdateStatus.UpToDate(
                            currentVersionName = outcome.currentVersionName,
                            currentVersionCode = outcome.currentVersionCode
                        )
                    } else {
                        AppUpdateStatus.Idle(
                            currentVersionName = outcome.currentVersionName,
                            currentVersionCode = outcome.currentVersionCode,
                            availableRelease = null
                        )
                    },
                    showDialog = !silent,
                    badgeRelease = null
                )
            }

            is UpdateCheckOutcome.Failure -> {
                if (!silent) {
                    _appUpdateState.value = _appUpdateState.value.copy(
                        status = AppUpdateStatus.Error(
                            messageAm = outcome.messageAm,
                            messageEn = outcome.messageEn
                        ),
                        showDialog = true
                    )
                }
            }
        }
    }

    fun startAppUpdateDownload(context: Context) {
        val current = _appUpdateState.value
        val release = when (val s = current.status) {
            is AppUpdateStatus.UpdateAvailable -> s.release
            is AppUpdateStatus.Idle -> s.availableRelease ?: current.badgeRelease
            else -> current.badgeRelease
        } ?: run {
            checkForAppUpdate(silent = false)
            return
        }

        // If already downloaded & valid, immediately proceed to install without re-downloading 1-100%
        AppUpdater.findCachedApkForRelease(context, release)?.let { cachedFile ->
            val canInstall = AppUpdater.canInstallPackages(context)
            val mismatch = AppUpdater.hasSignatureMismatch(context, release)
            AppUpdater.saveDownloadedRelease(context, release, cachedFile, awaitingPermission = false)
            _appUpdateState.value = _appUpdateState.value.copy(
                status = AppUpdateStatus.ReadyToInstall(
                    release = release,
                    apkFilePath = cachedFile.absolutePath,
                    needsUnknownSourcePermission = !canInstall,
                    signatureMismatch = mismatch
                ),
                showDialog = true,
                badgeRelease = release
            )
            if (canInstall && !mismatch) {
                AppUpdater.launchApkInstaller(context, cachedFile)
            }
            return
        }

        if (!SupabaseSyncService.isNetworkAvailable(context)) {
            _appUpdateState.value = current.copy(
                status = AppUpdateStatus.Error(
                    messageAm = "ኢንተርኔት የለም። እባክዎ ዳታ ወይም Wi‑Fi ያብሩና እንደገና ይሞክሩ።",
                    messageEn = "No internet connection. Please turn on mobile data or Wi-Fi and retry."
                ),
                showDialog = true
            )
            return
        }

        appUpdateJob?.cancel()
        appUpdateJob = viewModelScope.launch {
            val totalFormatted = AppUpdater.formatSizeMb(release.apkSizeBytes)
            _appUpdateState.value = _appUpdateState.value.copy(
                status = AppUpdateStatus.Downloading(
                    release = release,
                    progressPercent = 1,
                    downloadedMb = "0.0 MB",
                    totalMb = totalFormatted
                ),
                showDialog = true
            )

            val result = AppUpdater.downloadApk(context, release) { percent, downloaded, total ->
                _appUpdateState.value = _appUpdateState.value.copy(
                    status = AppUpdateStatus.Downloading(
                        release = release,
                        progressPercent = percent,
                        downloadedMb = AppUpdater.formatSizeMb(downloaded),
                        totalMb = AppUpdater.formatSizeMb(total)
                    ),
                    showDialog = true
                )
            }

            result.onSuccess { apkFile ->
                val canInstall = AppUpdater.canInstallPackages(context)
                val mismatch = AppUpdater.hasSignatureMismatch(context, release)
                AppUpdater.saveDownloadedRelease(
                    context = context,
                    release = release,
                    apkFile = apkFile,
                    awaitingPermission = false
                )
                _appUpdateState.value = _appUpdateState.value.copy(
                    status = AppUpdateStatus.ReadyToInstall(
                        release = release,
                        apkFilePath = apkFile.absolutePath,
                        needsUnknownSourcePermission = !canInstall,
                        signatureMismatch = mismatch
                    ),
                    showDialog = true,
                    badgeRelease = release
                )
                if (canInstall && !mismatch) {
                    AppUpdater.launchApkInstaller(context, apkFile)
                }
            }.onFailure { err ->
                Log.e("SchoolViewModel", "App update download failed: ${err.message}", err)
                _appUpdateState.value = _appUpdateState.value.copy(
                    status = AppUpdateStatus.Error(
                        messageAm = "አፑን ማውረድ አልተቻለም። እባክዎ ኢንተርኔትዎን አረጋግጠው እንደገና ይሞክሩ።",
                        messageEn = "Could not download the update. Please check your connection and try again."
                    ),
                    showDialog = true
                )
            }
        }
    }

    fun installDownloadedUpdate(context: Context) {
        val status = _appUpdateState.value.status
        if (status !is AppUpdateStatus.ReadyToInstall) return
        val apkFile = File(status.apkFilePath)
        if (!AppUpdater.isValidApkFile(apkFile)) {
            AppUpdater.clearPendingUpdate(context)
            _appUpdateState.value = _appUpdateState.value.copy(
                status = AppUpdateStatus.Error(
                    messageAm = "የወረደው ፋይል አልተገኘም። እባክዎ እንደገና ያውርዱ።",
                    messageEn = "Downloaded APK file is missing. Please download again."
                ),
                showDialog = true
            )
            return
        }

        if (!AppUpdater.canInstallPackages(context)) {
            AppUpdater.saveDownloadedRelease(
                context = context,
                release = status.release,
                apkFile = apkFile,
                awaitingPermission = true
            )
            _appUpdateState.value = _appUpdateState.value.copy(
                status = status.copy(needsUnknownSourcePermission = true),
                showDialog = true
            )
            AppUpdater.openUnknownSourcesSettings(context)
        } else {
            AppUpdater.setAwaitingInstallPermission(context, false)
            _appUpdateState.value = _appUpdateState.value.copy(
                status = status.copy(needsUnknownSourcePermission = false),
                showDialog = true
            )
            if (!AppUpdater.launchApkInstaller(context, apkFile)) {
                emitToast("የስልኩን መጫኛ መክፈት አልተቻለም።")
            }
        }
    }

    fun onResumeCheckPendingInstall(context: Context) {
        val current = _appUpdateState.value
        val status = current.status

        if (status is AppUpdateStatus.ReadyToInstall) {
            val apkFile = File(status.apkFilePath)
            if (!AppUpdater.isValidApkFile(apkFile)) {
                AppUpdater.clearPendingUpdate(context)
                return
            }
            val pending = AppUpdater.loadPendingDownloadedRelease(context)
            val wasAwaitingPermission = status.needsUnknownSourcePermission || (pending?.awaitingPermissionReturn == true)
            val canInstallNow = AppUpdater.canInstallPackages(context)

            if (wasAwaitingPermission && canInstallNow) {
                AppUpdater.setAwaitingInstallPermission(context, false)
                _appUpdateState.value = current.copy(
                    status = status.copy(needsUnknownSourcePermission = false),
                    showDialog = true
                )
                if (!status.signatureMismatch) {
                    AppUpdater.launchApkInstaller(context, apkFile)
                }
            }
        } else {
            val pending = AppUpdater.loadPendingDownloadedRelease(context)
            if (pending != null && pending.awaitingPermissionReturn && AppUpdater.canInstallPackages(context)) {
                val mismatch = AppUpdater.hasSignatureMismatch(context, pending.release)
                AppUpdater.setAwaitingInstallPermission(context, false)
                _appUpdateState.value = current.copy(
                    status = AppUpdateStatus.ReadyToInstall(
                        release = pending.release,
                        apkFilePath = pending.apkFile.absolutePath,
                        needsUnknownSourcePermission = false,
                        signatureMismatch = mismatch
                    ),
                    showDialog = true,
                    badgeRelease = pending.release
                )
                if (!mismatch) {
                    AppUpdater.launchApkInstaller(context, pending.apkFile)
                }
            }
        }
    }

    fun dismissAppUpdateDialog() {
        val current = _appUpdateState.value
        if (current.status is AppUpdateStatus.Downloading) return
        AppUpdater.setAwaitingInstallPermission(getApplication(), false)
        val (code, name) = AppUpdater.getCurrentVersionInfo(getApplication())
        _appUpdateState.value = current.copy(
            status = if (current.status is AppUpdateStatus.ReadyToInstall) {
                current.status
            } else {
                AppUpdateStatus.Idle(
                    currentVersionName = name,
                    currentVersionCode = code,
                    availableRelease = current.badgeRelease
                )
            },
            showDialog = false
        )
    }
}


