package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notification.NotificationHelper
import com.example.ui.SchoolViewModel
import com.example.ui.Screen
import com.example.ui.components.SchoolTopBar
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.AdminPortalChooserScreen
import com.example.ui.screens.AnnouncementsScreen
import com.example.ui.screens.BooksGradesScreen
import com.example.ui.screens.BooksListScreen
import com.example.ui.screens.GradesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.SectionsScreen
import com.example.ui.screens.StudentResultsScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.SubjectTeacherAuthScreen
import com.example.ui.screens.SubjectTeacherDashboardScreen
import com.example.ui.screens.TeacherClassAuthScreen
import com.example.ui.screens.TeacherResultsScreen
import com.example.ui.screens.UsefulLinksScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SchoolViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleNotificationIntent(intent)

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
            val isSystemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                com.example.ui.theme.ThemeMode.SYSTEM -> isSystemDark
                com.example.ui.theme.ThemeMode.LIGHT -> false
                com.example.ui.theme.ThemeMode.DARK -> true
            }

            var isFullScreenSpreadsheet by rememberSaveable { mutableStateOf(false) }

            // Ensure status bar icons remain legible in both normal TopBar mode and Full-Screen Spreadsheet mode
            androidx.compose.runtime.DisposableEffect(isDarkTheme, isFullScreenSpreadsheet) {
                val window = this@MainActivity.window
                val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                insetsController.isAppearanceLightStatusBars = isFullScreenSpreadsheet && !isDarkTheme
                onDispose {}
            }

            MyApplicationTheme(darkTheme = isDarkTheme, appLanguage = appLanguage) {
                MainAppContent(
                    viewModel = viewModel,
                    themeMode = themeMode,
                    appLanguage = appLanguage,
                    isDarkTheme = isDarkTheme,
                    isFullScreenSpreadsheet = isFullScreenSpreadsheet,
                    onFullScreenSpreadsheetChange = { isFullScreenSpreadsheet = it }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val destination = intent?.getStringExtra("navigate_to") ?: return
        val grade = intent.getStringExtra("grade")
        val section = intent.getStringExtra("section")
        // Clear consumed extras so configuration changes or activity restarts never jump unexpectedly
        intent.removeExtra("navigate_to")
        intent.removeExtra("grade")
        intent.removeExtra("section")
        setIntent(intent)
        when (destination) {
            "announcements" -> viewModel.navigateTo(Screen.Announcements)
            "rules" -> viewModel.navigateTo(Screen.Rules)
            "links" -> viewModel.navigateTo(Screen.UsefulLinks)
            "notes" -> viewModel.navigateTo(Screen.Notes)
            "results" -> viewModel.navigateTo(Screen.StudentResults)
            "books" -> {
                if (!grade.isNullOrBlank()) {
                    viewModel.navigateTo(Screen.BooksList(grade))
                } else {
                    viewModel.navigateTo(Screen.BooksGrades)
                }
            }
            "students" -> {
                val safeGrade = grade?.takeIf { it.isNotBlank() } ?: "9"
                val safeSection = section?.takeIf { it.isNotBlank() } ?: "A"
                viewModel.navigateTo(Screen.Students(safeGrade, safeSection))
            }
        }
    }
}

@Composable
fun MainAppContent(
    viewModel: SchoolViewModel,
    themeMode: com.example.ui.theme.ThemeMode,
    appLanguage: com.example.ui.theme.AppLanguage,
    isDarkTheme: Boolean,
    isFullScreenSpreadsheet: Boolean = false,
    onFullScreenSpreadsheetChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val isAdminLoggedIn by viewModel.isAdminLoggedIn.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()

    val currentRouteKey = currentScreen::class.qualifiedName ?: ""
    var lastRouteKey by rememberSaveable { mutableStateOf(currentRouteKey) }
    if (lastRouteKey != currentRouteKey) {
        lastRouteKey = currentRouteKey
        if (isFullScreenSpreadsheet) {
            onFullScreenSpreadsheetChange(false)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var isTransitionSettling by remember { mutableStateOf(false) }
    var hasRenderedFirstScreen by remember { mutableStateOf(false) }

    LaunchedEffect(currentScreen) {
        if (!hasRenderedFirstScreen) {
            hasRenderedFirstScreen = true
        } else {
            isTransitionSettling = true
            kotlinx.coroutines.delay(280L)
            isTransitionSettling = false
        }
    }

    // Request Notification permission for Android 13+ (API 33+) without blocking Frame 1
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Toast.makeText(context, "የኖቲፊኬሽን ፈቃድ ተፈቅዷል!", Toast.LENGTH_SHORT).show()
            com.example.notification.FcmHelper.subscribeToTopics(context)
            viewModel.sendWelcomeNotification(context)
        }
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1200L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!NotificationHelper.hasNotificationPermission(context)) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    viewModel.sendWelcomeNotification(context)
                }
            }
        } else {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                viewModel.sendWelcomeNotification(context)
            }
        }
    }

    // Handle Toast Events
    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    // Resume observer at top-level so returning from Settings ("Allow from this source") works from any state/device
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeTriggerCount by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onResumeCheckPendingInstall(context)
                resumeTriggerCount += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    LaunchedEffect(resumeTriggerCount) {
        if (resumeTriggerCount > 0) {
            kotlinx.coroutines.delay(220L)
            viewModel.onResumeCheckPendingInstall(context)
        }
    }

    val topBarTitle = when (currentScreen) {
        is Screen.Welcome -> "Wag Seyum Admasu Wosen"
        is Screen.Home -> "Wag Seyum Admasu Wosen"
        is Screen.Grades -> appLanguage.pick("ክፍል ምረጡ (Grades)", "Select Grade (Grades 9–12)")
        is Screen.Sections -> appLanguage.pick("Section ይምረጡ", "Select Section")
        is Screen.Students -> appLanguage.pick("የተማሪዎች ዝርዝር", "Students List")
        is Screen.Announcements -> appLanguage.pick("የትምህርት ቤት ማስታወቂያዎች", "School Announcements")
        is Screen.Rules -> appLanguage.pick("የትምህርት ቤት ህጎች", "School Rules")
        is Screen.UsefulLinks -> appLanguage.pick("ጠቃሚ ሊንኮች (Useful Links)", "Useful Links")
        is Screen.Notes -> appLanguage.pick("Notes / ኖት ቡክ", "Student Notebook")
        is Screen.StudentResults -> appLanguage.pick("የተማሪ ውጤት (Results)", "Student Results")
        is Screen.PortalChooser -> appLanguage.pick("የአስተዳደር እና መምህራን መግቢያ", "Admin & Teacher Portal")
        is Screen.AdminLogin -> "Admin Login"
        is Screen.AdminDashboard -> "Admin Dashboard"
        is Screen.TeacherSelectClass -> appLanguage.pick("የመምህራን / ስም ጠሪ መግቢያ", "Homeroom Teacher Sign-In")
        is Screen.TeacherResultsDashboard -> appLanguage.pick(
            "የ${(currentScreen as Screen.TeacherResultsDashboard).grade}ኛ-${(currentScreen as Screen.TeacherResultsDashboard).section} ውጤት",
            "Grade ${(currentScreen as Screen.TeacherResultsDashboard).grade}-${(currentScreen as Screen.TeacherResultsDashboard).section} Results"
        )
        is Screen.SubjectTeacherAuth -> appLanguage.pick("የመምህራን ውጤት ማስገቢያ", "Subject Teacher Sign-In")
        is Screen.SubjectTeacherDashboard -> (currentScreen as Screen.SubjectTeacherDashboard).teacherName
        is Screen.BooksGrades -> appLanguage.pick("የተማሪዎች መጽሐፍት", "Student Textbooks")
        is Screen.BooksList -> appLanguage.pick("${(currentScreen as Screen.BooksList).grade}ኛ ክፍል መጽሐፍት", "Grade ${(currentScreen as Screen.BooksList).grade} Textbooks")
        is Screen.PdfReader -> (currentScreen as Screen.PdfReader).title
    }

    val topBarSubtitle = when (currentScreen) {
        is Screen.Welcome -> appLanguage.pick("ዋግ ሰዩም አድማሱ ወሰን ት/ቤት", "General Secondary & Preparatory School")
        is Screen.Home -> appLanguage.pick("ዋና ማውጫ • ዋግ ሰዩም አድማሱ ወሰን ት/ቤት", "Main Menu • Wag Seyum Admasu Wosen School")
        is Screen.Grades -> appLanguage.pick("ከ9ኛ እስከ 12ኛ ክፍል", "Grades 9 through 12")
        is Screen.Sections -> appLanguage.pick("ክፍል ይምረጡ", "Choose a section")
        is Screen.Students -> appLanguage.pick("ተማሪዎችን ይፈልጉ", "Search students")
        is Screen.Announcements -> appLanguage.pick("አዳዲስ መረጃዎች", "Latest school updates")
        is Screen.Rules -> appLanguage.pick("ደንቦችና መመሪያዎች", "Regulations & guidelines")
        is Screen.UsefulLinks -> appLanguage.pick("ይፋዊ ድረ-ገጾችና መረጃዎች", "Official websites & resources")
        is Screen.Notes -> appLanguage.pick("የግል ማስታወሻ ደብተር", "Personal study notes")
        is Screen.StudentResults -> appLanguage.pick("በተማሪ ኮድ ብቻ ውጤትዎን ይመልከቱ", "Lookup result by student code")
        is Screen.PortalChooser -> appLanguage.pick("ስም ጠሪ፣ መምህራን ወይም ት/ቤት አስተዳደር ይምረጡ", "Choose Homeroom, Subject Teacher, or School Admin")
        is Screen.AdminLogin -> appLanguage.pick("የአስተዳደር መግቢያ", "Administration sign-in")
        is Screen.AdminDashboard -> appLanguage.pick("መረጃዎችን አስተዳድር", "Manage school records")
        is Screen.TeacherSelectClass -> appLanguage.pick("ክፍል (9-12)፣ ሴክሽን እና ኮድ ያስገቡ", "Select Grade, Section & Secret Code")
        is Screen.TeacherResultsDashboard -> appLanguage.pick("ውጤት መመዝገቢያ እና መልቀቂያ", "Enter, publish & archive results")
        is Screen.SubjectTeacherAuth -> appLanguage.pick("የመምህር ኮድዎን አስገብተው ስምዎን ያረጋግጡ", "Enter your teacher code to confirm name")
        is Screen.SubjectTeacherDashboard -> appLanguage.pick("የ40%፣ 60% እና 100% ውጤት ማስገቢያ", "40%, 60% & 100% Subject Grade Sheet")
        is Screen.BooksGrades -> appLanguage.pick("የመማሪያ መጽሐፍትን ያውርዱ", "Download offline PDF textbooks")
        is Screen.BooksList -> appLanguage.pick("መጽሐፍትን በኦፍላይን ያንብቡ", "Read textbooks offline")
        is Screen.PdfReader -> "PDF Reader"
    }

    val showBackButton = currentScreen !is Screen.Welcome

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (!isFullScreenSpreadsheet) {
                SchoolTopBar(
                    title = topBarTitle,
                    subtitle = topBarSubtitle,
                    isOnline = isOnline,
                    isSyncing = isSyncing,
                    showBackButton = showBackButton,
                    isAdmin = isAdminLoggedIn,
                    isDarkTheme = isDarkTheme,
                    themeMode = themeMode,
                    appLanguage = appLanguage,
                    onBackClick = { viewModel.goBackFromUi() },
                    onRefreshClick = { viewModel.syncData(context, forceSyncStudents = true) },
                    onNotificationClick = { viewModel.testInstantNotification(context) },
                    onThemeSelect = { viewModel.setThemeMode(it) },
                    onLanguageSelect = { viewModel.setAppLanguage(it) }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isFullScreenSpreadsheet) Modifier
                    else Modifier
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                )
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (val screen = currentScreen) {
                is Screen.Welcome -> {
                    WelcomeScreen(
                        appLanguage = appLanguage,
                        onLanguageChange = { viewModel.setAppLanguage(it) },
                        onEnterApp = { viewModel.navigateFromUi(Screen.Home) }
                    )
                }

                is Screen.Home -> {
                    val announcements by viewModel.allAnnouncements.collectAsStateWithLifecycle()
                    val photoDownloadMap by viewModel.photoDownloadProgressMap.collectAsStateWithLifecycle()
                    val voiceDownloadMap by viewModel.voiceDownloadProgressMap.collectAsStateWithLifecycle()
                    val wordDownloadMap by viewModel.wordDownloadProgressMap.collectAsStateWithLifecycle()
                    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()

                    HomeScreen(
                        announcements = announcements,
                        photoDownloadProgressMap = photoDownloadMap,
                        voiceDownloadProgressMap = voiceDownloadMap,
                        wordDownloadProgressMap = wordDownloadMap,
                        onDownloadPhoto = { ann, ctx, onDone ->
                            viewModel.downloadAnnouncementPhoto(ann, ctx, onDone)
                        },
                        onDownloadVoice = { ann, ctx, onReady ->
                            viewModel.downloadAnnouncementVoice(ann, ctx, onReady)
                        },
                        onDownloadWord = { ann, ctx, onDone ->
                            viewModel.downloadAnnouncementWord(ann, ctx, onDone)
                        },
                        themeMode = themeMode,
                        onThemeChange = { viewModel.setThemeMode(it) },
                        appLanguage = appLanguage,
                        onLanguageChange = { viewModel.setAppLanguage(it) },
                        isSyncing = isSyncing,
                        onNavigateToGrades = { viewModel.navigateFromUi(Screen.Grades) },
                        onNavigateToAnnouncements = { viewModel.navigateFromUi(Screen.Announcements) },
                        onNavigateToRules = { viewModel.navigateFromUi(Screen.Rules) },
                        onNavigateToBooks = { viewModel.navigateFromUi(Screen.BooksGrades) },
                        onNavigateToBooksForGrade = { grade -> viewModel.navigateFromUi(Screen.BooksList(grade)) },
                        onNavigateToUsefulLinks = { viewModel.navigateFromUi(Screen.UsefulLinks) },
                        onNavigateToNotes = { viewModel.navigateFromUi(Screen.Notes) },
                        onNavigateToResults = {
                            viewModel.clearStudentResultLookup()
                            viewModel.navigateFromUi(Screen.StudentResults)
                        },
                        onNavigateToAdmin = { viewModel.navigateFromUi(Screen.AdminDashboard) },
                        onTestNotification = { viewModel.testInstantNotification(context) },
                        appUpdateState = appUpdateState,
                        onCheckAppUpdate = { viewModel.checkForAppUpdate(silent = false) },
                        onStartAppUpdateDownload = { viewModel.startAppUpdateDownload(context) },
                        onInstallAppUpdate = { viewModel.installDownloadedUpdate(context) },
                        onOpenInstallPermissionSettings = {
                            com.example.util.AppUpdater.openUnknownSourcesSettings(context)
                        },
                        onOpenAppDetailsSettings = {
                            com.example.util.AppUpdater.openAppDetailsSettings(context)
                        },
                        onOpenReleaseInBrowser = { url ->
                            com.example.util.AppUpdater.openReleaseInBrowser(context, url)
                        },
                        onDismissAppUpdateDialog = { viewModel.dismissAppUpdateDialog() },
                        onRefresh = { viewModel.syncData(context, forceSyncStudents = true) },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.Grades -> {
                    val gradeCounts by viewModel.gradeCounts.collectAsStateWithLifecycle()
                    GradesScreen(
                        gradeCounts = gradeCounts,
                        isSyncing = isSyncing,
                        onRefresh = { viewModel.syncData(context, forceSyncStudents = true) },
                        onGradeSelected = { grade ->
                            viewModel.navigateFromUi(Screen.Sections(grade))
                        },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.Sections -> {
                    val sectionCounts by remember(screen.grade) {
                        viewModel.sectionCountsFlow(screen.grade)
                    }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    SectionsScreen(
                        grade = screen.grade,
                        sectionCounts = sectionCounts,
                        isSyncing = isSyncing,
                        onRefresh = { viewModel.syncData(context, forceSyncStudents = true) },
                        onSectionSelected = { section ->
                            viewModel.navigateFromUi(Screen.Students(screen.grade, section))
                        },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.Students -> {
                    val students by remember(screen.grade, screen.section) {
                        viewModel.studentsForSectionFlow(screen.grade, screen.section)
                    }.collectAsStateWithLifecycle(initialValue = emptyList())
                    StudentsScreen(
                        grade = screen.grade,
                        section = screen.section,
                        students = students,
                        isSyncing = isSyncing,
                        onRefresh = { viewModel.syncData(context, forceSyncStudents = true) },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.Announcements -> {
                    val announcements by viewModel.allAnnouncements.collectAsStateWithLifecycle()
                    val photoDownloadMap by viewModel.photoDownloadProgressMap.collectAsStateWithLifecycle()
                    val voiceDownloadMap by viewModel.voiceDownloadProgressMap.collectAsStateWithLifecycle()
                    val wordDownloadMap by viewModel.wordDownloadProgressMap.collectAsStateWithLifecycle()
                    AnnouncementsScreen(
                        announcements = announcements,
                        photoDownloadProgressMap = photoDownloadMap,
                        voiceDownloadProgressMap = voiceDownloadMap,
                        wordDownloadProgressMap = wordDownloadMap,
                        onDownloadPhoto = { ann, ctx, onDone ->
                            viewModel.downloadAnnouncementPhoto(ann, ctx, onDone)
                        },
                        onDownloadVoice = { ann, ctx, onReady ->
                            viewModel.downloadAnnouncementVoice(ann, ctx, onReady)
                        },
                        onDownloadWord = { ann, ctx, onDone ->
                            viewModel.downloadAnnouncementWord(ann, ctx, onDone)
                        },
                        isSyncing = isSyncing,
                        onTestNotification = { viewModel.testInstantNotification(context) },
                        onRefresh = { viewModel.syncData(context, forceSyncStudents = true) },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.Rules -> {
                    val rules by viewModel.allRules.collectAsStateWithLifecycle()
                    RulesScreen(
                        rules = rules,
                        isSyncing = isSyncing,
                        onRefresh = { viewModel.syncData(context, forceSyncStudents = true) },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.UsefulLinks -> {
                    val usefulLinks by viewModel.allUsefulLinks.collectAsStateWithLifecycle()
                    UsefulLinksScreen(
                        links = usefulLinks,
                        isSyncing = isSyncing,
                        onRefresh = { viewModel.syncData(context, forceSyncStudents = true) },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.Notes -> {
                    val notes by viewModel.allNotes.collectAsStateWithLifecycle()
                    NotesScreen(
                        notes = notes,
                        onSaveNote = { id, title, content, subject, colorIndex ->
                            viewModel.saveNote(id, title, content, subject, colorIndex)
                        },
                        onDeleteNote = { id -> viewModel.deleteNote(id) },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.BooksGrades -> {
                    val textbooks by viewModel.allTextbooks.collectAsStateWithLifecycle()
                    BooksGradesScreen(
                        textbooks = textbooks,
                        isSyncing = isSyncing,
                        onRefresh = { viewModel.syncData(context, forceSyncStudents = true) },
                        onGradeSelected = { grade ->
                            viewModel.navigateFromUi(Screen.BooksList(grade))
                        },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.BooksList -> {
                    val textbooks by viewModel.allTextbooks.collectAsStateWithLifecycle()
                    val downloadProgressMap by viewModel.downloadProgressMap.collectAsStateWithLifecycle()
                    BooksListScreen(
                        grade = screen.grade,
                        textbooks = textbooks,
                        downloadProgressMap = downloadProgressMap,
                        isSyncing = isSyncing,
                        onDownloadBook = { book, ctx ->
                            viewModel.downloadOrInstallTextbook(book, ctx)
                        },
                        onOpenBook = { book ->
                            val path = book.localFilePath ?: ""
                            viewModel.navigateFromUi(Screen.PdfReader(book.id, book.title, path, screen.grade))
                        },
                        onRefresh = { viewModel.syncData(context, forceSyncStudents = true) },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.PdfReader -> {
                    PdfReaderScreen(
                        title = screen.title,
                        filePath = screen.filePath,
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.StudentResults -> {
                    val lookupState by viewModel.studentResultLookupState.collectAsStateWithLifecycle()
                    StudentResultsScreen(
                        lookupState = lookupState,
                        onLookupByCode = { code -> viewModel.lookupStudentResultByCode(code) },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.PortalChooser -> {
                    val loggedInTeacherClass by viewModel.loggedInTeacherClass.collectAsStateWithLifecycle()
                    val loggedInSubjectTeacher by viewModel.loggedInSubjectTeacher.collectAsStateWithLifecycle()
                    AdminPortalChooserScreen(
                        loggedInTeacherClass = loggedInTeacherClass,
                        loggedInSubjectTeacherName = loggedInSubjectTeacher?.teacherName,
                        onChooseSchoolAdmin = {
                            if (isAdminLoggedIn) {
                                viewModel.navigateFromUi(Screen.AdminDashboard)
                            } else {
                                viewModel.navigateFromUi(Screen.AdminLogin)
                            }
                        },
                        onChooseHomeroomTeacher = {
                            val active = loggedInTeacherClass
                            val parts = active?.split("_")
                            if (parts != null && parts.size == 2) {
                                viewModel.navigateFromUi(Screen.TeacherResultsDashboard(parts[0], parts[1]))
                            } else {
                                viewModel.navigateFromUi(Screen.TeacherSelectClass)
                            }
                        },
                        onChooseSubjectTeacher = {
                            val active = loggedInSubjectTeacher
                            if (active != null) {
                                viewModel.navigateFromUi(
                                    Screen.SubjectTeacherDashboard(
                                        teacherId = active.id,
                                        teacherName = active.teacherName,
                                        teacherCode = active.accessCode
                                    )
                                )
                            } else {
                                viewModel.navigateFromUi(Screen.SubjectTeacherAuth)
                            }
                        },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.TeacherSelectClass -> {
                    val isTeacherAuthBusy by viewModel.isTeacherAuthBusy.collectAsStateWithLifecycle()
                    val g9Sections by remember { viewModel.sectionCountsFlow("9") }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    val g10Sections by remember { viewModel.sectionCountsFlow("10") }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    val g11Sections by remember { viewModel.sectionCountsFlow("11") }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    val g12Sections by remember { viewModel.sectionCountsFlow("12") }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    val dynamicSectionsByGrade = remember(g9Sections, g10Sections, g11Sections, g12Sections) {
                        mapOf(
                            "9" to g9Sections.keys.toList(),
                            "10" to g10Sections.keys.toList(),
                            "11" to g11Sections.keys.toList(),
                            "12" to g12Sections.keys.toList()
                        )
                    }
                    TeacherClassAuthScreen(
                        dynamicSectionsByGrade = dynamicSectionsByGrade,
                        isAuthBusy = isTeacherAuthBusy,
                        onLoginTeacher = { grade, section, code ->
                            viewModel.loginTeacher(grade, section, code)
                        },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.TeacherResultsDashboard -> {
                    val classStudents by remember(screen.grade, screen.section) {
                        viewModel.studentsForSectionFlow(screen.grade, screen.section)
                    }.collectAsStateWithLifecycle(initialValue = emptyList())
                    val sectionResults by remember(screen.grade, screen.section) {
                        viewModel.resultsForSectionFlow(screen.grade, screen.section)
                    }.collectAsStateWithLifecycle(initialValue = emptyList())
                    val archiveSheets by remember(screen.grade, screen.section) {
                        viewModel.homeroomArchiveSheetsForSectionFlow(screen.grade, screen.section)
                    }.collectAsStateWithLifecycle(initialValue = emptyList())
                    val isResultsCloudBusy by viewModel.isResultsCloudBusy.collectAsStateWithLifecycle()
                    val isArchiveCloudBusy by viewModel.isArchiveCloudBusy.collectAsStateWithLifecycle()

                    TeacherResultsScreen(
                        grade = screen.grade,
                        section = screen.section,
                        classStudents = classStudents,
                        sectionResults = sectionResults,
                        isCloudBusy = isResultsCloudBusy,
                        archiveSheets = archiveSheets,
                        isArchiveCloudBusy = isArchiveCloudBusy,
                        onSaveArchiveDraft = { year, semester, subjects, rows ->
                            viewModel.saveHomeroomArchiveDraft(
                                academicYear = year,
                                grade = screen.grade,
                                section = screen.section,
                                subjects = subjects,
                                rows = rows,
                                semester = semester
                            )
                        },
                        onPublishArchiveSheet = { year, semester, subjects, rows ->
                            viewModel.publishHomeroomArchiveSheet(
                                academicYear = year,
                                grade = screen.grade,
                                section = screen.section,
                                subjects = subjects,
                                rows = rows,
                                semester = semester
                            )
                        },
                        onGenerateNextCode = { viewModel.generateNextUniqueStudentCode(screen.grade, screen.section) },
                        onAddOrUpdateResult = { existingId, name, code, total, avg, rank, passed, onSaved ->
                            viewModel.addOrUpdateSectionResult(
                                existingId = existingId,
                                grade = screen.grade,
                                section = screen.section,
                                studentName = name,
                                studentCode = code,
                                totalScore = total,
                                averageScore = avg,
                                rank = rank,
                                passed = passed,
                                onSaved = onSaved
                            )
                        },
                        onDeleteSingleRow = { row -> viewModel.deleteSingleSectionResultRow(row) },
                        onPublishSection = { viewModel.publishSectionResults(screen.grade, screen.section) },
                        onUnpublishSection = { viewModel.unpublishSectionResults(screen.grade, screen.section) },
                        onDeleteAllFromServer = { viewModel.deleteAllSectionResultsFromServer(screen.grade, screen.section) },
                        onChangeTeacherCode = { newCode, onDone ->
                            viewModel.changeTeacherSectionCode(screen.grade, screen.section, newCode, onDone)
                        },
                        onLogoutTeacher = { viewModel.logoutTeacher() },
                        onFullScreenChange = onFullScreenSpreadsheetChange,
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.SubjectTeacherAuth -> {
                    val matchedTeacher by viewModel.matchedSubjectTeacherPreview.collectAsStateWithLifecycle()
                    val isAuthBusy by viewModel.isSubjectTeacherAuthBusy.collectAsStateWithLifecycle()
                    SubjectTeacherAuthScreen(
                        matchedTeacher = matchedTeacher,
                        isBusy = isAuthBusy,
                        onLookupByCode = { code -> viewModel.lookupSubjectTeacherByCode(code) },
                        onClearMatchedTeacher = { viewModel.clearSubjectTeacherPreview() },
                        onConfirmEnter = { teacher -> viewModel.confirmEnterSubjectTeacher(teacher) },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.SubjectTeacherDashboard -> {
                    val loggedInTeacher by viewModel.loggedInSubjectTeacher.collectAsStateWithLifecycle()
                    val activeTeacher = loggedInTeacher ?: com.example.data.model.SubjectTeacherEntity(
                        id = screen.teacherId,
                        teacherName = screen.teacherName,
                        accessCode = screen.teacherCode
                    )
                    val teacherSheets by remember(activeTeacher.id, activeTeacher.accessCode) {
                        viewModel.subjectGradeSheetsForTeacherFlow(activeTeacher.id, activeTeacher.accessCode)
                    }.collectAsStateWithLifecycle(initialValue = emptyList())
                    val isArchiveCloudBusy by viewModel.isArchiveCloudBusy.collectAsStateWithLifecycle()
                    val g9Sections by remember { viewModel.sectionCountsFlow("9") }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    val g10Sections by remember { viewModel.sectionCountsFlow("10") }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    val g11Sections by remember { viewModel.sectionCountsFlow("11") }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    val g12Sections by remember { viewModel.sectionCountsFlow("12") }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    val dynamicSectionsByGrade = remember(g9Sections, g10Sections, g11Sections, g12Sections) {
                        mapOf(
                            "9" to g9Sections.keys.toList(),
                            "10" to g10Sections.keys.toList(),
                            "11" to g11Sections.keys.toList(),
                            "12" to g12Sections.keys.toList()
                        )
                    }

                    SubjectTeacherDashboardScreen(
                        teacher = activeTeacher,
                        teacherSheets = teacherSheets,
                        dynamicSectionsByGrade = dynamicSectionsByGrade,
                        studentsForSectionFlow = { g, s -> viewModel.studentsForSectionFlow(g, s) },
                        isCloudBusy = isArchiveCloudBusy,
                        onSaveDraft = { year, semester, grade, section, subject, rows ->
                            viewModel.saveSubjectGradeSheetDraft(
                                academicYear = year,
                                grade = grade,
                                section = section,
                                subjectName = subject,
                                teacher = activeTeacher,
                                rows = rows,
                                semester = semester
                            )
                        },
                        onPublishSheet = { year, semester, grade, section, subject, rows, onPublished ->
                            viewModel.publishSubjectGradeSheet(
                                academicYear = year,
                                grade = grade,
                                section = section,
                                subjectName = subject,
                                teacher = activeTeacher,
                                rows = rows,
                                semester = semester,
                                onPublished = onPublished
                            )
                        },
                        onLogout = { viewModel.logoutSubjectTeacher() },
                        onFullScreenChange = onFullScreenSpreadsheetChange,
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.AdminLogin -> {
                    AdminLoginScreen(
                        onLogin = { u, p -> viewModel.login(u, p) },
                        onBack = { viewModel.goBackFromUi() }
                    )
                }

                is Screen.AdminDashboard -> {
                    val studentCount by viewModel.studentCount.collectAsStateWithLifecycle()
                    val announcements by viewModel.allAnnouncements.collectAsStateWithLifecycle()
                    val rules by viewModel.allRules.collectAsStateWithLifecycle()
                    val textbooks by viewModel.allTextbooks.collectAsStateWithLifecycle()
                    val usefulLinks by viewModel.allUsefulLinks.collectAsStateWithLifecycle()
                    val adminCredentials by viewModel.adminCredentials.collectAsStateWithLifecycle()
                    val teacherSectionCodes by viewModel.allTeacherSectionCodes.collectAsStateWithLifecycle()
                    val subjectTeachers by viewModel.allSubjectTeachers.collectAsStateWithLifecycle()
                    val subjectArchiveSheets by viewModel.allSubjectGradeSheets.collectAsStateWithLifecycle()
                    val homeroomArchiveSheets by viewModel.allHomeroomArchiveSheets.collectAsStateWithLifecycle()
                    val g9Sections by remember { viewModel.sectionCountsFlow("9") }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    val g10Sections by remember { viewModel.sectionCountsFlow("10") }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    val g11Sections by remember { viewModel.sectionCountsFlow("11") }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    val g12Sections by remember { viewModel.sectionCountsFlow("12") }.collectAsStateWithLifecycle(initialValue = emptyMap())
                    val dynamicSectionsByGrade = remember(g9Sections, g10Sections, g11Sections, g12Sections) {
                        mapOf(
                            "9" to g9Sections.keys.toList(),
                            "10" to g10Sections.keys.toList(),
                            "11" to g11Sections.keys.toList(),
                            "12" to g12Sections.keys.toList()
                        )
                    }
                    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()
                    val announcementUploadProgress by viewModel.announcementUploadProgress.collectAsStateWithLifecycle()
                    AdminDashboardScreen(
                        studentsFlow = viewModel.allStudents,
                        studentCount = studentCount,
                        announcements = announcements,
                        rules = rules,
                        textbooks = textbooks,
                        usefulLinks = usefulLinks,
                        adminCredentials = adminCredentials,
                        themeMode = themeMode,
                        onThemeChange = { viewModel.setThemeMode(it) },
                        onAddStudent = { n, g, s, ctx -> viewModel.addStudent(n, g, s, ctx) },
                        onUpdateStudent = { id, n, g, s -> viewModel.updateStudent(id, n, g, s) },
                        onDeleteStudent = { s -> viewModel.deleteStudent(s) },
                        onAddAnnouncement = { t, m, g, s, n, img, voicePath, voiceDur, ctx ->
                            viewModel.addAnnouncement(t, m, g, s, n, img, voicePath, voiceDur, ctx)
                        },
                        onUpdateAnnouncement = { id, t, m, g, s, img -> viewModel.updateAnnouncement(id, t, m, g, s, img, context) },
                        onAddAnnouncementWithWord = { t, m, g, s, n, img, voicePath, voiceDur, wordUri, ctx ->
                            viewModel.addAnnouncement(t, m, g, s, n, img, voicePath, voiceDur, ctx, wordUri)
                        },
                        onUpdateAnnouncementWithWord = { id, t, m, g, s, img, wordUri ->
                            viewModel.updateAnnouncement(id, t, m, g, s, img, context, wordUri)
                        },
                        onDeleteAnnouncement = { id -> viewModel.deleteAnnouncement(id) },
                        onAddRule = { t, m, ctx -> viewModel.addRule(t, m, ctx) },
                        onUpdateRule = { id, t, m, ctx -> viewModel.updateRule(id, t, m, ctx) },
                        onDeleteRule = { id -> viewModel.deleteRule(id) },
                        onUploadTextbook = { t, s, g, u, ctx -> viewModel.uploadTextbook(t, s, g, u, ctx) },
                        onDeleteTextbook = { id, path -> viewModel.deleteTextbook(id, path) },
                        onAddUsefulLink = { t, u, d, c, ctx -> viewModel.addUsefulLink(t, u, d, c, ctx) },
                        onUpdateUsefulLink = { id, t, u, d, c -> viewModel.updateUsefulLink(id, t, u, d, c) },
                        onDeleteUsefulLink = { id -> viewModel.deleteUsefulLink(id) },
                        uploadProgress = uploadProgress,
                        onDismissUploadProgress = { viewModel.clearUploadProgress() },
                        announcementUploadProgress = announcementUploadProgress,
                        onDismissAnnouncementUploadProgress = { viewModel.clearAnnouncementUploadProgress() },
                        onDeleteSampleBooks = { viewModel.deleteSampleBooks(context) },
                        onClearAllBooks = { viewModel.clearAllBooks(context) },
                        onChangeCredentials = { u, p -> viewModel.changeCredentials(u, p) },
                        onRestoreDefaultCredentials = { viewModel.restoreDefaultCredentials() },
                        teacherSectionCodes = teacherSectionCodes,
                        onAdminUpdateTeacherCode = { g, sec, code ->
                            viewModel.adminUpdateTeacherSectionCode(g, sec, code)
                        },
                        onAdminResetTeacherCode = { g, sec ->
                            viewModel.adminResetTeacherSectionCodeToDefault(g, sec)
                        },
                        subjectTeachers = subjectTeachers,
                        subjectArchiveSheets = subjectArchiveSheets,
                        homeroomArchiveSheets = homeroomArchiveSheets,
                        dynamicSectionsByGrade = dynamicSectionsByGrade,
                        onSaveSubjectTeacher = { existingId, name, code, onDone ->
                            viewModel.saveSubjectTeacher(existingId, name, code, onDone)
                        },
                        onDeleteSubjectTeacher = { teacher ->
                            viewModel.deleteSubjectTeacher(teacher)
                        },
                        onDeleteSubjectArchiveSheet = { sheet ->
                            viewModel.adminDeleteSubjectArchiveSheet(sheet)
                        },
                        onDeleteHomeroomArchiveSheet = { sheet ->
                            viewModel.adminDeleteHomeroomArchiveSheet(sheet)
                        },
                        onRefreshData = { viewModel.syncData(context, forceSyncStudents = true) },
                        onUploadAllToCloud = { viewModel.uploadAllToCloud() },
                        onTestNotification = { viewModel.testInstantNotification(context) },
                        onLogout = { viewModel.logout() },
                        onFullScreenChange = onFullScreenSpreadsheetChange,
                        onBack = { viewModel.goBackFromUi() }
                    )
                }
            }

            if (isTransitionSettling) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(currentScreen) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                )
            }
        }

    }
}
