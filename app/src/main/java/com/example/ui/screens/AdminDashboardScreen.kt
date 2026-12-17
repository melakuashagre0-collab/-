package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Stop
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.data.model.UsefulLinkEntity
import com.example.ui.components.VoiceWaveformSeekBar
import com.example.util.ImageHelper
import com.example.util.VoiceHelper
import com.example.util.VoicePlayerManager
import com.example.util.VoiceRecorderManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.UploadProgressState
import com.example.ui.AnnouncementUploadProgressState
import com.example.util.PdfHelper
import com.example.util.WordDocHelper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AcademicArchiveHelper
import com.example.data.local.TeacherAuthHelper
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import com.example.data.model.AdminUserEntity
import com.example.data.model.AnnouncementEntity
import com.example.data.model.HomeroomArchiveSheetEntity
import com.example.data.model.SchoolRuleEntity
import com.example.data.model.StudentEntity
import com.example.data.model.SubjectGradeSheetEntity
import com.example.data.model.SubjectTeacherEntity
import com.example.data.model.TeacherSectionCodeEntity
import com.example.data.model.TextbookEntity
import com.example.notification.FcmHelper
import com.example.ui.components.FullScreenHomeroomSpreadsheet
import com.example.ui.components.FullScreenSubjectSpreadsheet
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolError
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.util.UiPerformanceUtils
import java.io.File

import com.example.ui.theme.ThemeMode

enum class AdminSection {
    MENU,
    STUDENTS,
    ANNOUNCEMENTS,
    RULES,
    BOOKS,
    LINKS,
    TEACHER_CODES,
    SUBJECT_TEACHERS,
    ACADEMIC_ARCHIVE,
    CREDENTIALS,
    SYNC
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    studentsFlow: StateFlow<List<StudentEntity>>,
    studentCount: Int,
    announcements: List<AnnouncementEntity>,
    rules: List<SchoolRuleEntity>,
    textbooks: List<TextbookEntity>,
    usefulLinks: List<UsefulLinkEntity> = emptyList(),
    adminCredentials: AdminUserEntity?,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeChange: (ThemeMode) -> Unit = {},
    onAddStudent: (String, String, String, Context) -> Unit,
    onUpdateStudent: (String, String, String, String) -> Unit,
    onDeleteStudent: (StudentEntity) -> Unit,
    onAddAnnouncement: (String, String, String, String, Boolean, Uri?, String?, Int, Context) -> Unit,
    onUpdateAnnouncement: (String, String, String, String, String, Uri?) -> Unit,
    onAddAnnouncementWithWord: ((String, String, String, String, Boolean, Uri?, String?, Int, Uri?, Context) -> Unit)? = null,
    onUpdateAnnouncementWithWord: ((String, String, String, String, String, Uri?, Uri?) -> Unit)? = null,
    onDeleteAnnouncement: (String) -> Unit,
    onAddRule: (String, String, Context) -> Unit,
    onUpdateRule: (String, String, String, Context) -> Unit,
    onDeleteRule: (String) -> Unit,
    onUploadTextbook: (String, String, String, Uri?, Context) -> Unit,
    onDeleteTextbook: (String, String?) -> Unit,
    onAddUsefulLink: (String, String, String, String, Context) -> Unit = { _, _, _, _, _ -> },
    onUpdateUsefulLink: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onDeleteUsefulLink: (String) -> Unit = {},
    uploadProgress: UploadProgressState = UploadProgressState(),
    onDismissUploadProgress: () -> Unit = {},
    announcementUploadProgress: AnnouncementUploadProgressState = AnnouncementUploadProgressState(),
    onDismissAnnouncementUploadProgress: () -> Unit = {},
    onDeleteSampleBooks: () -> Unit = {},
    onClearAllBooks: () -> Unit = {},
    onChangeCredentials: (String, String) -> Unit,
    onRestoreDefaultCredentials: () -> Unit,
    teacherSectionCodes: List<TeacherSectionCodeEntity> = emptyList(),
    onAdminUpdateTeacherCode: (grade: String, section: String, newCode: String) -> Unit = { _, _, _ -> },
    onAdminResetTeacherCode: (grade: String, section: String) -> Unit = { _, _ -> },
    subjectTeachers: List<SubjectTeacherEntity> = emptyList(),
    subjectArchiveSheets: List<SubjectGradeSheetEntity> = emptyList(),
    homeroomArchiveSheets: List<HomeroomArchiveSheetEntity> = emptyList(),
    dynamicSectionsByGrade: Map<String, List<String>> = emptyMap(),
    onSaveSubjectTeacher: (existingId: String?, name: String, code: String, onDone: () -> Unit) -> Unit = { _, _, _, _ -> },
    onDeleteSubjectTeacher: (SubjectTeacherEntity) -> Unit = {},
    onDeleteSubjectArchiveSheet: (SubjectGradeSheetEntity) -> Unit = {},
    onDeleteHomeroomArchiveSheet: (HomeroomArchiveSheetEntity) -> Unit = {},
    onRefreshData: () -> Unit,
    onUploadAllToCloud: () -> Unit,
    onTestNotification: () -> Unit,
    onLogout: () -> Unit,
    onFullScreenChange: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    var activeSection by rememberSaveable { mutableStateOf(AdminSection.MENU) }
    var fullScreenSubjectSheetId by rememberSaveable { mutableStateOf<String?>(null) }
    var fullScreenHomeroomSheetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showDeleteSampleDialog by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val fullScreenSubSheet = remember(subjectArchiveSheets, fullScreenSubjectSheetId) {
        fullScreenSubjectSheetId?.let { id -> subjectArchiveSheets.firstOrNull { it.id == id } }
    }
    val fullScreenHrSheet = remember(homeroomArchiveSheets, fullScreenHomeroomSheetId) {
        fullScreenHomeroomSheetId?.let { id -> homeroomArchiveSheets.firstOrNull { it.id == id } }
    }

    LaunchedEffect(fullScreenSubSheet, fullScreenHrSheet) {
        onFullScreenChange(fullScreenSubSheet != null || fullScreenHrSheet != null)
    }

    BackHandler {
        when {
            fullScreenSubjectSheetId != null -> fullScreenSubjectSheetId = null
            fullScreenHomeroomSheetId != null -> fullScreenHomeroomSheetId = null
            activeSection != AdminSection.MENU -> activeSection = AdminSection.MENU
            else -> onBack()
        }
    }

    val context = LocalContext.current

    // Add Student state
    var studentName by remember { mutableStateOf("") }
    var studentGrade by remember { mutableStateOf("9") }
    var studentSection by remember { mutableStateOf("A") }
    var gradeMenuExpanded by remember { mutableStateOf(false) }
    var sectionMenuExpanded by remember { mutableStateOf(false) }

    // Search students state
    var adminStudentSearch by remember { mutableStateOf("") }

    // Add announcement state
    var annTitle by remember { mutableStateOf("") }
    var annText by remember { mutableStateOf("") }
    var annGrade by remember { mutableStateOf("all") }
    var annSection by remember { mutableStateOf("all") }
    var annSendNotif by remember { mutableStateOf(true) }
    var editingAnnId by remember { mutableStateOf<String?>(null) }
    var selectedAnnImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedAnnImageName by remember { mutableStateOf<String?>(null) }
    var selectedAnnWordUri by remember { mutableStateOf<Uri?>(null) }
    var selectedAnnWordName by remember { mutableStateOf<String?>(null) }
    var selectedAnnWordSize by remember { mutableStateOf<String?>(null) }

    // Voice announcement recording & preview state
    val uiScope = rememberCoroutineScope()
    val voiceRecorder = remember { VoiceRecorderManager(context) }
    val voicePlayer = remember { VoicePlayerManager() }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingElapsedSec by remember { mutableIntStateOf(0) }
    var recordedVoiceFilePath by remember { mutableStateOf<String?>(null) }
    var recordedVoiceDurationSec by remember { mutableIntStateOf(0) }
    var isVoicePreviewPlaying by remember { mutableStateOf(false) }
    var hitMaxRecordingLimit by remember { mutableStateOf(false) }
    var recordingWaveAmps by remember { mutableStateOf<List<Float>>(emptyList()) }
    var previewCurrentPosMs by remember { mutableIntStateOf(0) }
    var previewTotalDurMs by remember { mutableIntStateOf(0) }

    val stopRecordingAndSave: (Boolean) -> Unit = { reachedLimit ->
        if (isRecordingVoice) {
            isRecordingVoice = false
            val result = voiceRecorder.stopRecording()
            if (result != null) {
                recordedVoiceFilePath = result.first
                recordedVoiceDurationSec = result.second.coerceAtMost(VoiceHelper.MAX_VOICE_DURATION_SEC)
                hitMaxRecordingLimit = reachedLimit || recordedVoiceDurationSec >= VoiceHelper.MAX_VOICE_DURATION_SEC
                if (reachedLimit) {
                    Toast.makeText(
                        context,
                        "⏱️ 3 ደቂቃ (03:00) ስለሞላ ቀረጻው በራሱ ቆሟል! ከ3 ደቂቃ በላይ መቅዳት አይቻልም።",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } else if (!reachedLimit) {
                Toast.makeText(context, "የተቀዳው ድምጽ በጣም አጭር ነው።", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val startVoiceRecording: () -> Unit = {
        voicePlayer.release()
        isVoicePreviewPlaying = false
        hitMaxRecordingLimit = false
        previewCurrentPosMs = 0
        previewTotalDurMs = 0
        val started = voiceRecorder.startRecording(
            onMaxDurationReached = {
                uiScope.launch {
                    stopRecordingAndSave(true)
                }
            }
        )
        if (started != null) {
            isRecordingVoice = true
        } else {
            Toast.makeText(context, "ድምጽ መቅዳት አልተቻለም፤ እባክዎ እንደገና ይሞክሩ።", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordingElapsedSec = 0
            recordingWaveAmps = emptyList()
            var ticks = 0
            while (isRecordingVoice) {
                kotlinx.coroutines.delay(200L)
                ticks += 1
                recordingWaveAmps = (recordingWaveAmps + voiceRecorder.getNormalizedAmplitude()).takeLast(36)
                if (ticks % 5 == 0) {
                    val nextSec = recordingElapsedSec + 1
                    recordingElapsedSec = nextSec
                    if (nextSec >= VoiceHelper.MAX_VOICE_DURATION_SEC) {
                        stopRecordingAndSave(true)
                        break
                    }
                }
            }
        }
    }

    LaunchedEffect(isVoicePreviewPlaying, recordedVoiceFilePath) {
        if (recordedVoiceFilePath == null) {
            previewCurrentPosMs = 0
            previewTotalDurMs = 0
        } else if (isVoicePreviewPlaying) {
            val initDur = voicePlayer.totalDurationMs()
            if (initDur > 0) previewTotalDurMs = initDur
            while (isVoicePreviewPlaying && recordedVoiceFilePath != null) {
                previewCurrentPosMs = voicePlayer.currentPositionMs()
                val dur = voicePlayer.totalDurationMs()
                if (dur > 0) previewTotalDurMs = dur
                kotlinx.coroutines.delay(120L)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.cancelAndDelete(null)
            voicePlayer.release()
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startVoiceRecording()
        } else {
            Toast.makeText(context, "ድምጽ ለመቅዳት የማይክሮፎን ፈቃድ (Permission) ያስፈልጋል!", Toast.LENGTH_LONG).show()
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedAnnImageUri = uri
            selectedAnnImageName = PdfHelper.getFileName(context, uri)
        }
    }

    val wordDocPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            if (WordDocHelper.isWordDocument(context, uri)) {
                selectedAnnWordUri = uri
                selectedAnnWordName = WordDocHelper.getFileName(context, uri)
                selectedAnnWordSize = WordDocHelper.getFileSizeFormatted(context, uri)
            } else {
                Toast.makeText(
                    context,
                    "እባክዎ .doc ወይም .docx የWord ፋይል ብቻ ይምረጡ!",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Useful Links state
    var linkTitle by remember { mutableStateOf("") }
    var linkUrl by remember { mutableStateOf("") }
    var linkDescription by remember { mutableStateOf("") }
    var linkCategory by remember { mutableStateOf("ፈተና ውጤት") }
    var editingLinkId by remember { mutableStateOf<String?>(null) }

    // Add rule state
    var ruleTitle by remember { mutableStateOf("") }
    var ruleText by remember { mutableStateOf("") }
    var rulePenalty by remember { mutableStateOf("") }
    var editingRuleId by remember { mutableStateOf<String?>(null) }

    // Books management state
    var selectedBookGrade by remember { mutableStateOf("9") }
    var newBookTitle by remember { mutableStateOf("") }
    var newBookSubject by remember { mutableStateOf("ሒሳብ") }
    var selectedPdfUri by remember { mutableStateOf<Uri?>(null) }
    var selectedPdfFileName by remember { mutableStateOf<String?>(null) }
    var selectedPdfFileSize by remember { mutableStateOf<String?>(null) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPdfUri = uri
            selectedPdfFileName = PdfHelper.getFileName(context, uri)
            selectedPdfFileSize = PdfHelper.getFileSizeFormatted(context, uri)
        }
    }

    // Edit Student Dialog state
    var studentToEdit by remember { mutableStateOf<StudentEntity?>(null) }
    var editName by remember { mutableStateOf("") }
    var editGrade by remember { mutableStateOf("") }
    var editSection by remember { mutableStateOf("") }

    // Delete Student Dialog state
    var studentToDelete by remember { mutableStateOf<StudentEntity?>(null) }

    // Change Credentials state
    var newUsername by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var newPasswordVisible by remember { mutableStateOf(false) }

    // Homeroom Teacher Codes manager state
    var selectedTeacherCodeGrade by remember { mutableStateOf("9") }
    var revealAllTeacherCodes by remember { mutableStateOf(true) }
    var editingTeacherCodeSection by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editingTeacherCodeDraft by remember { mutableStateOf("") }

    val currentGradeBooks = remember(textbooks, selectedBookGrade) {
        textbooks.filter { it.grade == selectedBookGrade }
    }

    // Only keep 1,761 StudentEntity rows in memory when AdminSection.STUDENTS is open
    val studentsState = remember { mutableStateOf<List<StudentEntity>>(emptyList()) }
    LaunchedEffect(activeSection, studentsFlow) {
        if (activeSection == AdminSection.STUDENTS) {
            studentsFlow.collect { list ->
                studentsState.value = list
            }
        } else {
            studentsState.value = emptyList()
        }
    }

    val filteredStudents by produceState<List<StudentEntity>>(
        initialValue = emptyList(),
        activeSection,
        studentsState.value,
        adminStudentSearch
    ) {
        if (activeSection != AdminSection.STUDENTS) {
            value = emptyList()
        } else {
            val currentStudents = studentsState.value
            if (adminStudentSearch.isBlank()) {
                value = currentStudents
            } else {
                kotlinx.coroutines.delay(60L)
                val q = adminStudentSearch.trim()
                value = withContext(Dispatchers.Default) {
                    currentStudents.filter { it.name.contains(q, ignoreCase = true) }
                }
            }
        }
    }

    val dashboardListState = rememberLazyListState()
    val mainContentStateHolder = rememberSaveableStateHolder()

    if (fullScreenSubSheet != null) {
        val parsedRows = remember(fullScreenSubSheet.rowsJson) {
            AcademicArchiveHelper.deserializeSubjectRows(fullScreenSubSheet.rowsJson)
        }
        FullScreenSubjectSpreadsheet(
            title = "${fullScreenSubSheet.academicYear} (${AcademicArchiveHelper.semesterLabel(fullScreenSubSheet.semester)}) • ${fullScreenSubSheet.grade}ኛ-${fullScreenSubSheet.section} • ${fullScreenSubSheet.subjectName}",
            subtitle = "መምህር፦ ${fullScreenSubSheet.teacherName} (${fullScreenSubSheet.teacherCode})",
            rows = parsedRows,
            editable = false,
            isLocked = true,
            onClose = { fullScreenSubjectSheetId = null }
        )
    } else if (fullScreenHrSheet != null) {
        val subjects = remember(fullScreenHrSheet.subjectsJson) {
            AcademicArchiveHelper.deserializeSubjects(fullScreenHrSheet.subjectsJson)
        }
        val rows = remember(fullScreenHrSheet.rowsJson) {
            AcademicArchiveHelper.deserializeHomeroomRows(fullScreenHrSheet.rowsJson)
        }
        FullScreenHomeroomSpreadsheet(
            title = "${fullScreenHrSheet.academicYear} (${AcademicArchiveHelper.semesterLabel(fullScreenHrSheet.semester)}) • ${fullScreenHrSheet.grade}ኛ-${fullScreenHrSheet.section} የስም ጠሪ ማጠቃለያ",
            subtitle = "ቋሚ የት/ቤት መዝገብ",
            subjects = subjects,
            rows = rows,
            editable = false,
            isLocked = true,
            onClose = { fullScreenHomeroomSheetId = null }
        )
    } else {
        mainContentStateHolder.SaveableStateProvider("admin_main_content") {
    LazyColumn(
        state = dashboardListState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.Transparent
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFEDE9FE), Color(0xFFF5F3FF))
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF7C3AED).copy(alpha = 0.15f),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = Color(0xFF7C3AED),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = "የአስተዳደር መቆጣጠሪያ (Admin)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = Color(0xFF5B21B6)
                                )
                                Text(
                                    text = if (activeSection == AdminSection.MENU) "ዋናው የመቆጣጠሪያ ሜኑ" else "ዝርዝር የስራ ክፍል",
                                    fontSize = 12.sp,
                                    color = SchoolMuted
                                )
                            }
                        }

                        Button(
                            onClick = onLogout,
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolError),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("admin_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ውጣ (Logout)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Section Breadcrumb navigation if not in MENU
        if (activeSection != AdminSection.MENU) {
            item {
                OutlinedButton(
                    onClick = { activeSection = AdminSection.MENU },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF7C3AED)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "ተመለስ",
                        tint = Color(0xFF7C3AED),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "◀ ወደ ዋናው የአስተዳዳሪ ሜኑ ተመለስ (Back to Menu)",
                        color = Color(0xFF7C3AED),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // ================= SECTION 1: MAIN MENU OF ICONS =================
        if (activeSection == AdminSection.MENU) {
            // Stats summary row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminStatItem(
                        modifier = Modifier.weight(1f),
                        count = "$studentCount",
                        label = "ተማሪዎች",
                        color = SchoolPrimary
                    )
                    AdminStatItem(
                        modifier = Modifier.weight(1f),
                        count = "${announcements.size}",
                        label = "ማስታወቂያዎች",
                        color = Color(0xFFE58A00)
                    )
                    AdminStatItem(
                        modifier = Modifier.weight(1f),
                        count = "${rules.size}",
                        label = "ህጎች",
                        color = Color(0xFF16865B)
                    )
                    AdminStatItem(
                        modifier = Modifier.weight(1f),
                        count = "${textbooks.size}",
                        label = "መጽሐፍት",
                        color = Color(0xFF0284C7)
                    )
                    AdminStatItem(
                        modifier = Modifier.weight(1f),
                        count = "${usefulLinks.size}",
                        label = "ሊንኮች",
                        color = Color(0xFF0D9488)
                    )
                }
            }

            item {
                Text(
                    text = "የሚሰሩትን ስራ ከታች ይምረጡ (Select Action)፦",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = SchoolPrimary,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            // Dedicated Action Icon Cards (Each dedicated action has its own icon!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // 1. Manage Students
                    AdminActionCard(
                        icon = Icons.Default.School,
                        iconTint = SchoolPrimary,
                        bgColor = Color(0xFFEFF6FF),
                        title = "1. ተማሪዎችን ማስተዳደር (Students)",
                        subtitle = "አዲስ ተማሪ ለመጨመር፣ ለመቀነስ ወይም ለማስተካከል",
                        badge = "$studentCount ተማሪዎች",
                        onClick = { activeSection = AdminSection.STUDENTS },
                        testTag = "admin_action_students"
                    )

                    // 2. Post Announcements
                    AdminActionCard(
                        icon = Icons.Default.Campaign,
                        iconTint = Color(0xFFD97706),
                        bgColor = Color(0xFFFEF3C7),
                        title = "2. ማስታወቂያ መልቀቅ (Announcements)",
                        subtitle = "አዳዲስ ማስታወቂያዎችን በፅሁፍና በፎቶ (.JPG, .PNG, ወዘተ) ለተማሪዎች ለማሰራጨት",
                        badge = "${announcements.size} ማስታወቂያዎች",
                        onClick = { activeSection = AdminSection.ANNOUNCEMENTS },
                        testTag = "admin_action_announcements"
                    )

                    // 3. School Rules
                    AdminActionCard(
                        icon = Icons.Default.Gavel,
                        iconTint = Color(0xFF059669),
                        bgColor = Color(0xFFD1FAE5),
                        title = "3. የትምህርት ቤት ህጎች (School Rules)",
                        subtitle = "የትምህርት ቤቱን ደንቦች ለመጨመር፣ ለማስተካከል ወይም ለመሰረዝ",
                        badge = "${rules.size} ህጎች",
                        onClick = { activeSection = AdminSection.RULES },
                        testTag = "admin_action_rules"
                    )

                    // 4. Upload Textbooks (PDF)
                    AdminActionCard(
                        icon = Icons.Default.MenuBook,
                        iconTint = Color(0xFF0284C7),
                        bgColor = Color(0xFFE0F2FE),
                        title = "4. የተማሪዎች መጽሐፍት (PDF) መልቀቅ",
                        subtitle = "ለ9-12ኛ ክፍል ከስልክዎ PDF መጽሐፍትን ለመጫንና ለማስተዳደር",
                        badge = "${textbooks.size} መጽሐፍት",
                        onClick = { activeSection = AdminSection.BOOKS },
                        testTag = "admin_action_books"
                    )

                    // 5. Useful Links
                    AdminActionCard(
                        icon = Icons.Default.Language,
                        iconTint = Color(0xFF0D9488),
                        bgColor = Color(0xFFCCFBF1),
                        title = "5. ጠቃሚ ሊንኮችን መልቀቅ (Useful Links)",
                        subtitle = "የትምህርት ሚኒስቴር፣ የፈተና ውጤት፣ ቴሌግራም እና ትምህርታዊ ድረ-ገጾችን ለተማሪዎች ለማጋራት",
                        badge = "${usefulLinks.size} ሊንኮች",
                        onClick = { activeSection = AdminSection.LINKS },
                        testTag = "admin_action_links"
                    )

                    // 6. Homeroom Teacher Class Codes
                    AdminActionCard(
                        icon = Icons.Default.AssignmentInd,
                        iconTint = Color(0xFF059669),
                        bgColor = Color(0xFFD1FAE5),
                        title = "6. የመምህራን (ስም ጠሪ) ኮዶች (Teacher Codes)",
                        subtitle = "ለ9ኛ–12ኛ ክፍል (A–I) የየክፍሉ ስም ጠሪ መምህራን ኮድ ለማየት፣ ለመቀየር ወይም ወደ ነባሪ ለመመለስ",
                        badge = "${teacherSectionCodes.size.coerceAtLeast(31)} ክፍሎች",
                        onClick = { activeSection = AdminSection.TEACHER_CODES },
                        testTag = "admin_action_teacher_codes"
                    )

                    // 7. Permanent Academic Archive (የተማሪዎች መረጃ 2019-2030)
                    val totalArchiveCount = subjectArchiveSheets.count { it.isPublished } + homeroomArchiveSheets.count { it.isPublished }
                    AdminActionCard(
                        icon = Icons.Default.FolderOpen,
                        iconTint = Color(0xFF7C3AED),
                        bgColor = Color(0xFFF3E8FF),
                        title = "7. የተማሪዎች መረጃ እና ውጤት ፋይል (2019–2030)",
                        subtitle = "በዓመተ ምህረት (2019–2030)፣ በክፍልና ሴክሽን በመምህራን እና በስም ጠሪዎች የተለቀቁ ቋሚ ውጤቶችን ለማየት",
                        badge = "$totalArchiveCount ቋሚ ፋይሎች",
                        onClick = { activeSection = AdminSection.ACADEMIC_ARCHIVE },
                        testTag = "admin_action_academic_archive"
                    )

                    // 8. Subject Teachers Codes (~200 Teachers)
                    AdminActionCard(
                        icon = Icons.Default.EditNote,
                        iconTint = Color(0xFF0284C7),
                        bgColor = Color(0xFFE0F2FE),
                        title = "8. ለትምህርት ቤቱ ውጤት ማስገቢያ (የመምህራን ኮዶች)",
                        subtitle = "ለ~200 መምህራን ስም እና ኮድ ለመስጠት፣ ለማስተካከል እና ሴቭ በማድረግ ወደ Cloud ለመላክ",
                        badge = "${subjectTeachers.size} መምህራን",
                        onClick = { activeSection = AdminSection.SUBJECT_TEACHERS },
                        testTag = "admin_action_subject_teachers"
                    )

                    // 9. Change Password
                    AdminActionCard(
                        icon = Icons.Default.Lock,
                        iconTint = Color(0xFF7C3AED),
                        bgColor = Color(0xFFF3E8FF),
                        title = "9. የይለፍ ቃል መቀየሪያ (Change Password)",
                        subtitle = "የአስተዳዳሪውን የተጠቃሚ ስም እና ሚስጥር ቃል ለመቀየር",
                        badge = "Admin Security",
                        onClick = { activeSection = AdminSection.CREDENTIALS },
                        testTag = "admin_action_credentials"
                    )

                    // 10. Cloud Sync & Backup
                    AdminActionCard(
                        icon = Icons.Default.CloudSync,
                        iconTint = Color(0xFF4338CA),
                        bgColor = Color(0xFFE0E7FF),
                        title = "10. ዳታ ማመሳከር እና ባክአፕ (Cloud Sync)",
                        subtitle = "መረጃዎችን ከክላውድ ጋር ለማመሳከር እና Notification ለመሞከር",
                        badge = "Supabase & FCM",
                        onClick = { activeSection = AdminSection.SYNC },
                        testTag = "admin_action_sync"
                    )
                }
            }
        }

        // ================= SECTION 2: TEXTBOOKS (PDF BOOKS) UPLOAD =================
        if (activeSection == AdminSection.BOOKS) {
            item {
                Text(
                    text = "📚 ለተማሪዎች PDF መጽሐፍ መልቀቂያ (Upload Textbooks)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color(0xFF0369A1)
                )
            }

            // Grade Selector for Books
            item {
                Text(
                    text = "መጽሐፉ የሚለቀቅበትን ክፍል ይምረጡ፦",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = SchoolMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("9", "10", "11", "12").forEach { g ->
                        val isSelected = selectedBookGrade == g
                        Button(
                            onClick = { selectedBookGrade = g },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) Color(0xFF0284C7) else Color(0xFFE2E8F0),
                                contentColor = if (isSelected) Color.White else Color(0xFF334155)
                            )
                        ) {
                            Text("${g}ኛ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            // Quick Book Management Tools (Clean Slate)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDeleteSampleDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SchoolError),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SchoolError)
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("የናሙና መጽሐፍት አጥፋ", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { showClearAllDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFB91C1C)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB91C1C))
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ሁሉንም መጽሐፍት አጽዳ", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }

            // Upload PDF Form Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "➕ አዲስ የ${selectedBookGrade}ኛ ክፍል መጽሐፍ ጫን (Upload PDF)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color(0xFF0369A1)
                        )

                        OutlinedTextField(
                            value = newBookTitle,
                            onValueChange = { newBookTitle = it },
                            label = { Text("የመጽሐፉ ርዕስ (ምሳሌ፦ የ${selectedBookGrade}ኛ ክፍል ኬሚስትሪ)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = newBookSubject,
                            onValueChange = { newBookSubject = it },
                            label = { Text("የትምህርት ዓይነት (ምሳሌ፦ Mathematics, Chemistry, ሒሳብ)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        // File Picker Button
                        OutlinedButton(
                            onClick = { pdfPickerLauncher.launch("application/pdf") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selectedPdfUri != null) Color(0xFF16A34A) else Color(0xFF0284C7)),
                            enabled = !uploadProgress.isUploading
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = if (selectedPdfUri != null) Color(0xFF16A34A) else Color(0xFF0284C7)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedPdfFileName != null) "📁 ሌላ ፋይል ቀይር" else "📁 ከስልክዎ ትክክለኛውን PDF ፋይል ይምረጡ",
                                color = if (selectedPdfUri != null) Color(0xFF16A34A) else Color(0xFF0284C7),
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (selectedPdfFileName != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFDCFCE7),
                                border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF16A34A),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "የተመረጠ ፋይል፦ $selectedPdfFileName",
                                            fontSize = 12.sp,
                                            color = Color(0xFF15803D),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "የፋይሉ መጠን፦ ${selectedPdfFileSize ?: "በማስላት ላይ..."}",
                                            fontSize = 11.sp,
                                            color = Color(0xFF166534)
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFFFBEB),
                                border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = null,
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "⚠️ ማሳሰቢያ፦ መጽሐፉን ለመልቀቅ መጀመሪያ ከስልክዎ ትክክለኛ PDF ይምረጡ (ባዶ ወይም የናሙና ፋይል አይፈቀድም)።",
                                        fontSize = 11.sp,
                                        color = Color(0xFF92400E),
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }

                        // Live Upload Progress Bar (1% - 100% Counter & MB Indicator)
                        if (uploadProgress.isUploading || uploadProgress.statusMessage.isNotBlank() || uploadProgress.errorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (uploadProgress.errorMessage != null) Color(0xFFFEF2F2)
                                else if (uploadProgress.isCompleted) Color(0xFFF0FDF4)
                                else Color(0xFFF0F9FF),
                                border = BorderStroke(
                                    1.dp,
                                    if (uploadProgress.errorMessage != null) Color(0xFFFCA5A5)
                                    else if (uploadProgress.isCompleted) Color(0xFF86EFAC)
                                    else Color(0xFFBAE6FD)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (uploadProgress.isUploading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = Color(0xFF0284C7)
                                                )
                                            } else if (uploadProgress.isCompleted) {
                                                Icon(
                                                    Icons.Default.CloudDone,
                                                    contentDescription = null,
                                                    tint = Color(0xFF16A34A),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else if (uploadProgress.errorMessage != null) {
                                                Icon(
                                                    Icons.Default.Error,
                                                    contentDescription = null,
                                                    tint = SchoolError,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Text(
                                                text = if (uploadProgress.isUploading) "መጽሐፍ በመጫን ላይ (Uploading)..."
                                                else if (uploadProgress.isCompleted) "መጽሐፉ በተሳካ ሁኔታ ተጭኗል!"
                                                else "የመጫን ችግር አጋጥሟል",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (uploadProgress.errorMessage != null) SchoolError
                                                else if (uploadProgress.isCompleted) Color(0xFF15803D)
                                                else Color(0xFF0369A1)
                                            )
                                        }

                                        if (!uploadProgress.isUploading) {
                                            IconButton(
                                                onClick = onDismissUploadProgress,
                                                modifier = Modifier.size(22.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = "ዝጋ",
                                                    tint = SchoolMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    // 1% to 100% Progress Bar & Size in MB
                                    if (uploadProgress.isUploading || uploadProgress.progressPercent > 0) {
                                        LinearProgressIndicator(
                                            progress = { (uploadProgress.progressPercent.coerceIn(0, 100)) / 100f },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp),
                                            color = Color(0xFF0284C7),
                                            trackColor = Color(0xFFE2E8F0)
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${uploadProgress.progressPercent}% ተጠናቋል",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0284C7)
                                            )
                                            if (uploadProgress.totalMbFormatted.isNotBlank()) {
                                                Text(
                                                    text = "${uploadProgress.uploadedMbFormatted} / ${uploadProgress.totalMbFormatted}",
                                                    fontSize = 11.sp,
                                                    color = SchoolMuted
                                                )
                                            }
                                        }
                                    }

                                    val msg = uploadProgress.errorMessage ?: uploadProgress.statusMessage
                                    if (msg.isNotBlank()) {
                                        Text(
                                            text = msg,
                                            fontSize = 11.sp,
                                            color = if (uploadProgress.errorMessage != null) SchoolError else Color(0xFF334155),
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Submit Button
                        Button(
                            onClick = {
                                if (newBookTitle.isNotBlank() && selectedPdfUri != null) {
                                    onUploadTextbook(
                                        newBookTitle,
                                        newBookSubject,
                                        selectedBookGrade,
                                        selectedPdfUri,
                                        context
                                    )
                                    newBookTitle = ""
                                    selectedPdfUri = null
                                    selectedPdfFileName = null
                                    selectedPdfFileSize = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                            enabled = newBookTitle.isNotBlank() && selectedPdfUri != null && !uploadProgress.isUploading
                        ) {
                            if (uploadProgress.isUploading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("በመጫን ላይ... (${uploadProgress.progressPercent}%)", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(imageVector = Icons.Default.UploadFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (selectedPdfUri != null) "መጽሐፉን ለ${selectedBookGrade}ኛ ክፍል ተማሪዎች ልቀቅ (Publish)" else "እባክዎ መጀመሪያ PDF ፋይል ይምረጡ",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Current Books for this Grade
            item {
                Text(
                    text = "ለ${selectedBookGrade}ኛ ክፍል የተለቀቁ መጽሐፍት (${currentGradeBooks.size})፦",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = SchoolPrimary
                )
            }

            if (currentGradeBooks.isEmpty()) {
                item {
                    Text(
                        text = "ለ${selectedBookGrade}ኛ ክፍል ምንም የተለቀቀ መጽሐፍ የለም።",
                        color = SchoolMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            } else {
                items(
                    items = currentGradeBooks,
                    key = { it.id },
                    contentType = { "admin_book_card" }
                ) { book ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SchoolCardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFEE2E2),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.PictureAsPdf,
                                            contentDescription = null,
                                            tint = Color(0xFFDC2626),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Column {
                                    Text(
                                        text = book.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${book.subject} | ${book.fileSizeFormatted}",
                                        fontSize = 11.sp,
                                        color = SchoolMuted
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onDeleteTextbook(book.id, book.localFilePath) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "ሰርዝ",
                                    tint = SchoolError
                                )
                            }
                        }
                    }
                }
            }
        }

        // ================= SECTION 3: STUDENTS MANAGEMENT =================
        if (activeSection == AdminSection.STUDENTS) {
            item {
                Text(
                    text = "🎓 ተማሪዎችን ማስተዳደር (Student Management)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = SchoolPrimary
                )
            }

            // Add student card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "➕ አዲስ ተማሪ መመዝገቢያ",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = SchoolPrimary
                        )

                        OutlinedTextField(
                            value = studentName,
                            onValueChange = { studentName = it },
                            label = { Text("የተማሪው ሙሉ ስም (Full Name)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_student_name_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Grade selector
                            ExposedDropdownMenuBox(
                                expanded = gradeMenuExpanded,
                                onExpandedChange = { gradeMenuExpanded = it },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = "Grade $studentGrade",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("ክፍል (Grade)") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = gradeMenuExpanded) },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                ExposedDropdownMenu(
                                    expanded = gradeMenuExpanded,
                                    onDismissRequest = { gradeMenuExpanded = false }
                                ) {
                                    listOf("9", "10", "11", "12").forEach { g ->
                                        DropdownMenuItem(
                                            text = { Text("Grade $g") },
                                            onClick = {
                                                studentGrade = g
                                                gradeMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Section selector
                            ExposedDropdownMenuBox(
                                expanded = sectionMenuExpanded,
                                onExpandedChange = { sectionMenuExpanded = it },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = "Sec $studentSection",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("ሴክሽን (Section)") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sectionMenuExpanded) },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                ExposedDropdownMenu(
                                    expanded = sectionMenuExpanded,
                                    onDismissRequest = { sectionMenuExpanded = false }
                                ) {
                                    listOf("A", "B", "C", "D", "E", "F", "G", "H", "I").forEach { s ->
                                        DropdownMenuItem(
                                            text = { Text("Section $s") },
                                            onClick = {
                                                studentSection = s
                                                sectionMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (studentName.isNotBlank()) {
                                    onAddStudent(studentName, studentGrade, studentSection, context)
                                    studentName = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_add_student_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolPrimary),
                            enabled = studentName.isNotBlank()
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ተማሪውን መዝግብ (Save Student)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Students Search & List
            item {
                OutlinedTextField(
                    value = adminStudentSearch,
                    onValueChange = { adminStudentSearch = it },
                    placeholder = { Text("የተማሪ ስም ይፈልጉ...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SchoolMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
            }

            items(
                items = filteredStudents,
                key = { it.id },
                contentType = { "admin_student_card" }
            ) { student ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = student.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Grade ${student.grade} - Section ${student.section}",
                                fontSize = 12.sp,
                                color = SchoolPrimary
                            )
                        }

                        Row {
                            IconButton(
                                onClick = {
                                    studentToEdit = student
                                    editName = student.name
                                    editGrade = student.grade
                                    editSection = student.section
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "አስተካክል", tint = SchoolPrimary)
                            }
                            IconButton(
                                onClick = { studentToDelete = student }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "ሰርዝ", tint = SchoolError)
                            }
                        }
                    }
                }
            }
        }

        // ================= SECTION 4: ANNOUNCEMENTS =================
        if (activeSection == AdminSection.ANNOUNCEMENTS) {
            item {
                Text(
                    text = "📢 ማስታወቂያዎችን ማስተዳደር (Announcements)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color(0xFFD97706)
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (editingAnnId == null) "📢 አዲስ ማስታወቂያ መልቀቂያ" else "✏️ ማስታወቂያ ማስተካከያ",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color(0xFFD97706)
                        )

                        // Target Audience Grade Selector (All, Grade 9, 10, 11, 12)
                        @OptIn(ExperimentalLayoutApi::class)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "🎯 ማስታወቂያው ለማን ይላክ? (Target Class)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val targetOptions = remember {
                                listOf(
                                    "all" to "🌐 ለሁሉም",
                                    "9" to "9ኛ ክፍል",
                                    "10" to "10ኛ ክፍል",
                                    "11" to "11ኛ ክፍል",
                                    "12" to "12ኛ ክፍል"
                                )
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                targetOptions.forEach { (gradeKey, label) ->
                                    val isSelected = annGrade == gradeKey
                                    Surface(
                                        onClick = {
                                            annGrade = gradeKey
                                            annSection = "all"
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("admin_ann_target_$gradeKey"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) Color(0xFFD97706) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.5.dp,
                                            if (isSelected) Color(0xFFB45309) else SchoolCardBorder
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = label,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = annTitle,
                            onValueChange = { annTitle = it },
                            label = { Text("የማስታወቂያው ርዕስ (Title)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_ann_title_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = annText,
                            onValueChange = { annText = it },
                            label = { Text("የማስታወቂያው ዝርዝር መልዕክት (Message)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_ann_message_input"),
                            minLines = 3,
                            shape = RoundedCornerShape(10.dp)
                        )

                        // Image Picker for Announcement (.JPG, .JPEG, .PNG, .GIF, .WEBP)
                        OutlinedButton(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selectedAnnImageUri != null) Color(0xFF16A34A) else Color(0xFFD97706))
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                tint = if (selectedAnnImageUri != null) Color(0xFF16A34A) else Color(0xFFD97706)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedAnnImageUri != null) "📷 ፎቶ ተመርጧል (ቀይር)" else "📷 ፎቶ አያይዝ (.JPG, .JPEG, .PNG, .GIF, .WEBP)",
                                color = if (selectedAnnImageUri != null) Color(0xFF16A34A) else Color(0xFFD97706),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }

                        // Word Document Picker for Announcement (.doc, .docx)
                        OutlinedButton(
                            onClick = { wordDocPickerLauncher.launch(WordDocHelper.WORD_MIME_TYPES) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("admin_ann_word_picker_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selectedAnnWordUri != null) Color(0xFF16A34A) else Color(0xFF1D4ED8)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = "የWord ፋይል ምረጥ",
                                tint = if (selectedAnnWordUri != null) Color(0xFF16A34A) else Color(0xFF1D4ED8)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedAnnWordUri != null) {
                                    "📄 የWord ፋይል ተመርጧል (ቀይር)"
                                } else {
                                    "📄 የWord ፋይል አያይዝ (.doc, .docx)"
                                },
                                color = if (selectedAnnWordUri != null) Color(0xFF16A34A) else Color(0xFF1D4ED8),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }

                        if (selectedAnnWordUri != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFEFF6FF),
                                border = BorderStroke(1.dp, Color(0xFF93C5FD)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_ann_word_preview")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF1D4ED8),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = WordDocHelper.getExtensionLabel(selectedAnnWordName),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = selectedAnnWordName ?: "document.docx",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = Color(0xFF1E3A8A),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${selectedAnnWordSize ?: "Word ፋይል"} • ለተማሪዎች የሚላክ",
                                                fontSize = 11.sp,
                                                color = Color(0xFF1D4ED8)
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            selectedAnnWordUri = null
                                            selectedAnnWordName = null
                                            selectedAnnWordSize = null
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("admin_ann_word_remove_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "የWord ፋይሉን አጥፋ",
                                            tint = SchoolError,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedAnnImageUri != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFDCFCE7),
                                border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        AsyncImage(
                                            model = selectedAnnImageUri,
                                            contentDescription = "የተመረጠ ፎቶ",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Column {
                                            Text(
                                                text = selectedAnnImageName ?: "የተመረጠ ምስል",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = Color(0xFF15803D),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "ለማስታወቂያው የሚለጠፍ ፎቶ",
                                                fontSize = 11.sp,
                                                color = Color(0xFF166534)
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            selectedAnnImageUri = null
                                            selectedAnnImageName = null
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "ፎቶውን አጥፋ",
                                            tint = SchoolError,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Voice Message Recorder (3 min max auto-stop + Waveform check -> Delete or Publish 1-100%)
                        if (editingAnnId == null) {
                            when {
                                isRecordingVoice -> {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFFEF2F2),
                                        border = BorderStroke(1.5.dp, Color(0xFFEF4444)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = Color(0xFFEF4444),
                                                        modifier = Modifier.size(36.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Default.Mic,
                                                                contentDescription = null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                    Column {
                                                        Text(
                                                            text = "🔴 ድምጽ በመቅዳት ላይ...",
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp,
                                                            color = Color(0xFFB91C1C)
                                                        )
                                                        Text(
                                                            text = "${VoiceHelper.formatDuration(recordingElapsedSec)} / ${VoiceHelper.formatDuration(VoiceHelper.MAX_VOICE_DURATION_SEC)}",
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 15.sp,
                                                            color = Color(0xFF991B1B)
                                                        )
                                                    }
                                                }

                                                Button(
                                                    onClick = { stopRecordingAndSave(false) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.testTag("admin_voice_stop_btn")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Stop,
                                                        contentDescription = "አቁም",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("አቁም", color = Color.White, fontWeight = FontWeight.Bold)
                                                }
                                            }

                                            // Live recording audio wave bars
                                            Canvas(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(28.dp)
                                            ) {
                                                val totalBars = 36
                                                val slotW = size.width / totalBars
                                                val barW = (slotW * 0.58f).coerceIn(3f, 8f)
                                                val centerY = size.height / 2f
                                                val offset = totalBars - recordingWaveAmps.size
                                                for (i in 0 until totalBars) {
                                                    val amp = if (i >= offset && recordingWaveAmps.isNotEmpty()) {
                                                        recordingWaveAmps[i - offset]
                                                    } else {
                                                        0.18f
                                                    }
                                                    val h = (size.height * 0.85f * amp).coerceAtLeast(5f)
                                                    val left = i * slotW + (slotW - barW) / 2f
                                                    drawRoundRect(
                                                        color = if (i >= offset) Color(0xFFEF4444) else Color(0xFFFCA5A5),
                                                        topLeft = Offset(left, centerY - h / 2f),
                                                        size = Size(barW, h),
                                                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                                    )
                                                }
                                            }

                                            Text(
                                                text = "⏱️ እስከ 3 ደቂቃ (03:00) ብቻ — 3 ደቂቃ ሲሞላ በራሱ ይቆማል",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFB91C1C)
                                            )
                                        }
                                    }
                                }

                                recordedVoiceFilePath != null -> {
                                    val draftPath = recordedVoiceFilePath!!
                                    val draftWaveBars by produceState(
                                        initialValue = VoiceHelper.defaultPlaceholderWave(42),
                                        key1 = draftPath
                                    ) {
                                        value = withContext(Dispatchers.IO) {
                                            VoiceHelper.extractWaveformBars(draftPath, 42)
                                        }
                                    }
                                    val effTotalSec = previewTotalDurMs.takeIf { it > 0 }?.let { (it + 500) / 1000 }
                                        ?: recordedVoiceDurationSec.coerceAtLeast(1)
                                    val effCurSec = (previewCurrentPosMs / 1000).coerceIn(0, effTotalSec)
                                    val draftProgressFrac = if (previewTotalDurMs > 0) {
                                        (previewCurrentPosMs.toFloat() / previewTotalDurMs.toFloat()).coerceIn(0f, 1f)
                                    } else if (effTotalSec > 0) {
                                        (effCurSec.toFloat() / effTotalSec.toFloat()).coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFEFF6FF),
                                        border = BorderStroke(1.2.dp, SchoolPrimary.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "🎙️ የድምፅ መልዕክት ተቀድቷል (${VoiceHelper.formatDuration(recordedVoiceDurationSec)}) — መጀመሪያ ቸክ ያድርጉ",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = SchoolPrimary
                                            )

                                            if (hitMaxRecordingLimit || recordedVoiceDurationSec >= VoiceHelper.MAX_VOICE_DURATION_SEC) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = Color(0xFFFEF2F2),
                                                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = "⏱️ 3 ደቂቃ (03:00) ስለሞላ ቀረጻው በራሱ ቆሟል — ከ3 ደቂቃ በላይ መቅዳት አይቻልም።",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFB91C1C),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }

                                            VoiceWaveformSeekBar(
                                                bars = draftWaveBars,
                                                progressFraction = draftProgressFrac,
                                                currentSeconds = effCurSec,
                                                totalSeconds = effTotalSec,
                                                onSeekFraction = { frac ->
                                                    voicePlayer.seekToFraction(
                                                        id = "admin_draft_preview",
                                                        filePath = draftPath,
                                                        fraction = frac,
                                                        fallbackDurationSec = recordedVoiceDurationSec,
                                                        onStateChanged = { _, playing ->
                                                            isVoicePreviewPlaying = playing
                                                        },
                                                        onError = { err ->
                                                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                        }
                                                    )
                                                    val estTotal = voicePlayer.totalDurationMs().takeIf { it > 0 }
                                                        ?: (recordedVoiceDurationSec.coerceAtLeast(1) * 1000)
                                                    previewTotalDurMs = estTotal
                                                    previewCurrentPosMs = (estTotal * frac.coerceIn(0f, 0.99f)).toInt()
                                                }
                                            )

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        voicePlayer.playOrToggle(
                                                            id = "admin_draft_preview",
                                                            filePath = draftPath,
                                                            onStateChanged = { _, playing ->
                                                                isVoicePreviewPlaying = playing
                                                            },
                                                            onError = { err ->
                                                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                            }
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = SchoolPrimary),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("admin_voice_preview_btn")
                                                ) {
                                                    Icon(
                                                        imageVector = if (isVoicePreviewPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                        contentDescription = if (isVoicePreviewPlaying) "አቁም" else "አዳምጥ",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isVoicePreviewPlaying) "አቁም (Pause)" else "ቸክ አድርግ (▶)",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp
                                                    )
                                                }

                                                OutlinedButton(
                                                    onClick = {
                                                        voicePlayer.release()
                                                        isVoicePreviewPlaying = false
                                                        hitMaxRecordingLimit = false
                                                        previewCurrentPosMs = 0
                                                        previewTotalDurMs = 0
                                                        voiceRecorder.cancelAndDelete(recordedVoiceFilePath)
                                                        recordedVoiceFilePath = null
                                                        recordedVoiceDurationSec = 0
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, SchoolError),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SchoolError),
                                                    modifier = Modifier.testTag("admin_voice_delete_btn")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Delete",
                                                        tint = SchoolError,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Delete", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    OutlinedButton(
                                        onClick = {
                                            val hasPerm = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (hasPerm) {
                                                startVoiceRecording()
                                            } else {
                                                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_voice_record_btn"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, SchoolPrimary)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Mic,
                                            contentDescription = "ድምጽ Record",
                                            tint = SchoolPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "🎙️ ድምጽ Record (እስከ 3 ደቂቃ ብቻ)",
                                            color = SchoolPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = annSendNotif,
                                onCheckedChange = { annSendNotif = it },
                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFFD97706))
                            )
                            Text(
                                text = "ለተማሪዎች የስልክ ማሳሰቢያ (Notification) ይላክ",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        // Upload progress 1% to 100% (photo and/or voice)
                        if (announcementUploadProgress.isUploading || announcementUploadProgress.progressPercent > 0 || announcementUploadProgress.errorMessage != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (announcementUploadProgress.errorMessage != null) Color(0xFFFEF2F2)
                                    else if (announcementUploadProgress.isCompleted) Color(0xFFF0FDF4)
                                    else Color(0xFFFEF3C7)
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (announcementUploadProgress.errorMessage != null) SchoolError
                                    else if (announcementUploadProgress.isCompleted) Color(0xFF16A34A)
                                    else Color(0xFFD97706)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (announcementUploadProgress.isUploading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = Color(0xFFD97706)
                                                )
                                            } else if (announcementUploadProgress.isCompleted) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color(0xFF16A34A),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Text(
                                                text = if (announcementUploadProgress.isUploading) "ለተማሪዎች በመልቀቅ ላይ..."
                                                else if (announcementUploadProgress.isCompleted) "በ100% ሙሉ በሙሉ ለተማሪዎች ተለቋል!"
                                                else "የመጫን ችግር አጋጥሟል",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (announcementUploadProgress.errorMessage != null) SchoolError
                                                else if (announcementUploadProgress.isCompleted) Color(0xFF15803D)
                                                else Color(0xFFB45309)
                                            )
                                        }

                                        if (!announcementUploadProgress.isUploading) {
                                            IconButton(
                                                onClick = onDismissAnnouncementUploadProgress,
                                                modifier = Modifier.size(22.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "ዝጋ",
                                                    tint = SchoolMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (announcementUploadProgress.isUploading || announcementUploadProgress.progressPercent > 0) {
                                        LinearProgressIndicator(
                                            progress = { (announcementUploadProgress.progressPercent.coerceIn(0, 100)) / 100f },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            color = Color(0xFFD97706),
                                            trackColor = Color(0xFFFDE68A)
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${announcementUploadProgress.progressPercent}% ተጠናቋል",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFB45309)
                                            )
                                            Text(
                                                text = announcementUploadProgress.statusMessage,
                                                fontSize = 11.sp,
                                                color = SchoolMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val canSubmitAnnouncement = !announcementUploadProgress.isUploading &&
                                !isRecordingVoice &&
                                annTitle.isNotBlank() &&
                                (editingAnnId != null ||
                                    annText.isNotBlank() ||
                                    selectedAnnImageUri != null ||
                                    recordedVoiceFilePath != null ||
                                    selectedAnnWordUri != null)
                            Button(
                                onClick = {
                                    if (canSubmitAnnouncement) {
                                        voicePlayer.release()
                                        isVoicePreviewPlaying = false
                                        if (editingAnnId != null) {
                                            if (onUpdateAnnouncementWithWord != null) {
                                                onUpdateAnnouncementWithWord(
                                                    editingAnnId!!,
                                                    annTitle,
                                                    annText,
                                                    annGrade,
                                                    annSection,
                                                    selectedAnnImageUri,
                                                    selectedAnnWordUri
                                                )
                                            } else {
                                                onUpdateAnnouncement(
                                                    editingAnnId!!,
                                                    annTitle,
                                                    annText,
                                                    annGrade,
                                                    annSection,
                                                    selectedAnnImageUri
                                                )
                                            }
                                            editingAnnId = null
                                        } else {
                                            if (onAddAnnouncementWithWord != null) {
                                                onAddAnnouncementWithWord(
                                                    annTitle,
                                                    annText,
                                                    annGrade,
                                                    annSection,
                                                    annSendNotif,
                                                    selectedAnnImageUri,
                                                    recordedVoiceFilePath,
                                                    recordedVoiceDurationSec,
                                                    selectedAnnWordUri,
                                                    context
                                                )
                                            } else {
                                                onAddAnnouncement(
                                                    annTitle,
                                                    annText,
                                                    annGrade,
                                                    annSection,
                                                    annSendNotif,
                                                    selectedAnnImageUri,
                                                    recordedVoiceFilePath,
                                                    recordedVoiceDurationSec,
                                                    context
                                                )
                                            }
                                        }
                                        annTitle = ""
                                        annText = ""
                                        annGrade = "all"
                                        annSection = "all"
                                        selectedAnnImageUri = null
                                        selectedAnnImageName = null
                                        selectedAnnWordUri = null
                                        selectedAnnWordName = null
                                        selectedAnnWordSize = null
                                        recordedVoiceFilePath = null
                                        recordedVoiceDurationSec = 0
                                        hitMaxRecordingLimit = false
                                        previewCurrentPosMs = 0
                                        previewTotalDurMs = 0
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("admin_publish_announcement_btn"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                enabled = canSubmitAnnouncement
                            ) {
                                Text(if (editingAnnId == null) "📤 ተማሪዎች ልቀቅ (Post)" else "አስተካክለው አስቀምጥ", fontWeight = FontWeight.Bold)
                            }

                            if (editingAnnId != null) {
                                OutlinedButton(
                                    onClick = {
                                        editingAnnId = null
                                        annTitle = ""
                                        annText = ""
                                        annGrade = "all"
                                        annSection = "all"
                                        selectedAnnImageUri = null
                                        selectedAnnImageName = null
                                        selectedAnnWordUri = null
                                        selectedAnnWordName = null
                                        selectedAnnWordSize = null
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("ይቅር")
                                }
                            }
                        }
                    }
                }
            }

            items(
                items = announcements,
                key = { it.id },
                contentType = { "admin_announcement_card" }
            ) { ann ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "📢 " + ann.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFEF3C7),
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.4f))
                                ) {
                                    val badgeLabel = when {
                                        ann.targetGrade == "all" -> "ለሁሉም"
                                        ann.targetSection == "all" -> "ለ${ann.targetGrade}ኛ ክፍል"
                                        else -> "${ann.targetGrade}-${ann.targetSection}"
                                    }
                                    Text(
                                        text = badgeLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFB45309),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        editingAnnId = ann.id
                                        annTitle = ann.title
                                        annText = ann.text
                                        annGrade = ann.targetGrade.ifBlank { "all" }
                                        annSection = ann.targetSection.ifBlank { "all" }
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "አስተካክል", tint = Color(0xFFD97706))
                                }
                                IconButton(
                                    onClick = { onDeleteAnnouncement(ann.id) }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "ሰርዝ", tint = SchoolError)
                                }
                            }
                        }
                        if (ann.text.isNotBlank()) {
                            Text(text = ann.text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!ann.imageUrl.isNullOrBlank() || !ann.localImagePath.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            val thumbModel by produceState<Any?>(
                                initialValue = null,
                                key1 = ann.id,
                                key2 = ann.localImagePath,
                                key3 = ann.imageUrl
                            ) {
                                value = withContext(Dispatchers.IO) {
                                    val local = ann.localImagePath?.takeIf { it.isNotBlank() }?.let { File(it) }
                                        ?.takeIf { it.exists() && it.length() > 50L }
                                    if (local != null) {
                                        UiPerformanceUtils.markFileExists(local.absolutePath, true)
                                        local
                                    } else {
                                        val backupThumb = File(ImageHelper.getAnnouncementImagesDir(context), "ann_img_backup_${ann.id}.jpg")
                                            .takeIf { it.exists() && it.length() > 50L }
                                        backupThumb ?: ImageHelper.decodeBase64ToBytes(ann.imageUrl)
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (thumbModel != null) {
                                    AsyncImage(
                                        model = thumbModel,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                }
                                Text(
                                    text = "🖼️ ፎቶ ተያይዟል (Photo attached)",
                                    fontSize = 11.sp,
                                    color = Color(0xFF15803D),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (!ann.voiceUrl.isNullOrBlank() || !ann.localVoicePath.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "🎙️ የድምፅ መልዕክት (${VoiceHelper.formatDuration(ann.voiceDurationSec)}) ተያይዟል",
                                fontSize = 11.sp,
                                color = SchoolPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (!ann.wordDocUrl.isNullOrBlank() || !ann.localWordPath.isNullOrBlank() || !ann.wordFileName.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            val sizeNote = ann.wordFileSize?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                            Text(
                                text = "📄 Word ፋይል፦ ${ann.wordFileName ?: "document.docx"}$sizeNote",
                                fontSize = 11.sp,
                                color = Color(0xFF1D4ED8),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // ================= SECTION 5: RULES =================
        if (activeSection == AdminSection.RULES) {
            item {
                Text(
                    text = "⚖️ የትምህርት ቤት ህጎች ማስተዳደር (Rules)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color(0xFF059669)
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (editingRuleId == null) "⚖️ አዲስ ደንብ መመዝገቢያ" else "✏️ ደንብ ማስተካከያ",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color(0xFF059669)
                        )

                        OutlinedTextField(
                            value = ruleTitle,
                            onValueChange = { ruleTitle = it },
                            label = { Text("የደንቡ ርዕስ (ምሳሌ፦ የሰዓት አከባበር)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = ruleText,
                            onValueChange = { ruleText = it },
                            label = { Text("የደንቡ ዝርዝር መመሪያ") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = rulePenalty,
                            onValueChange = { rulePenalty = it },
                            label = { Text("የቅጣት መጠን (ምሳሌ፦ ደረጃ 1: ማስጠንቀቂያ፣ ደረጃ 2: ወላጅ መጥራት)") },
                            placeholder = { Text("የቅጣት መጠን እና እርምጃዎችን እዚህ ይጻፉ...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Button(
                            onClick = {
                                if (ruleTitle.isNotBlank() && ruleText.isNotBlank()) {
                                    val fullText = if (rulePenalty.isNotBlank()) {
                                        "${ruleText.trim()}\n[PENALTY]${rulePenalty.trim()}"
                                    } else {
                                        ruleText.trim()
                                    }

                                    if (editingRuleId != null) {
                                        onUpdateRule(editingRuleId!!, ruleTitle, fullText, context)
                                        editingRuleId = null
                                    } else {
                                        onAddRule(ruleTitle, fullText, context)
                                    }
                                    ruleTitle = ""
                                    ruleText = ""
                                    rulePenalty = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            enabled = ruleTitle.isNotBlank() && ruleText.isNotBlank()
                        ) {
                            Text(if (editingRuleId == null) "ህጉን መዝግብ (Save Rule)" else "አስተካክለው አስቀምጥ", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            items(
                items = rules,
                key = { it.id },
                contentType = { "admin_rule_card" }
            ) { rule ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rule.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        editingRuleId = rule.id
                                        ruleTitle = rule.title
                                        ruleText = rule.getCleanRuleText()
                                        rulePenalty = if (rule.text.contains("[PENALTY]")) {
                                            rule.text.split("[PENALTY]", limit = 2).getOrNull(1)?.trim() ?: ""
                                        } else ""
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "አስተካክል", tint = Color(0xFF059669))
                                }
                                IconButton(
                                    onClick = { onDeleteRule(rule.id) }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "ሰርዝ", tint = SchoolError)
                                }
                            }
                        }
                        Text(text = rule.getCleanRuleText(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "⚖️ የቅጣት መጠን፦\n${rule.getPenaltyText()}",
                            fontSize = 11.sp,
                            color = Color(0xFFB91C1C),
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // ================= SECTION 5.5: USEFUL LINKS =================
        if (activeSection == AdminSection.LINKS) {
            item {
                Text(
                    text = "🔗 ጠቃሚ ሊንኮችን መልቀቅ (Useful Links Management)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color(0xFF0D9488)
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (editingLinkId == null) "➕ አዲስ ጠቃሚ ሊንክ መልቀቂያ" else "✏️ ሊንክ ማስተካከያ",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color(0xFF0D9488)
                        )

                        OutlinedTextField(
                            value = linkTitle,
                            onValueChange = { linkTitle = it },
                            label = { Text("የሊንኩ ርዕስ (ምሳሌ፦ የ12ኛ ክፍል ፈተና ውጤት)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = linkUrl,
                            onValueChange = { linkUrl = it },
                            label = { Text("የድረ-ገጽ አድራሻ / URL (ምሳሌ፦ https://eaes.et)") },
                            placeholder = { Text("https://...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = linkDescription,
                            onValueChange = { linkDescription = it },
                            label = { Text("ዝርዝር ማብራሪያ (አማራጭ)") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            shape = RoundedCornerShape(10.dp)
                        )

                        // Category chips
                        Text(
                            text = "ምድብ ይምረጡ (Select Category)፦",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SchoolMuted
                        )

                        val quickCategories = listOf("ፈተና ውጤት", "ትምህርት ሚኒስቴር", "ማህበራዊ ሚዲያ", "ትምህርታዊ ግብዓቶች", "አጠቃላይ")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickCategories.take(3).forEach { cat ->
                                val isSelected = linkCategory == cat
                                OutlinedButton(
                                    onClick = { linkCategory = cat },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (isSelected) Color(0xFF0D9488) else Color(0xFFCBD5E1)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isSelected) Color(0xFFCCFBF1) else Color.Transparent,
                                        contentColor = if (isSelected) Color(0xFF0D9488) else Color(0xFF475569)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(cat, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickCategories.drop(3).forEach { cat ->
                                val isSelected = linkCategory == cat
                                OutlinedButton(
                                    onClick = { linkCategory = cat },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (isSelected) Color(0xFF0D9488) else Color(0xFFCBD5E1)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isSelected) Color(0xFFCCFBF1) else Color.Transparent,
                                        contentColor = if (isSelected) Color(0xFF0D9488) else Color(0xFF475569)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(cat, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (linkTitle.isNotBlank() && linkUrl.isNotBlank()) {
                                    if (editingLinkId != null) {
                                        onUpdateUsefulLink(editingLinkId!!, linkTitle, linkUrl, linkDescription, linkCategory)
                                        editingLinkId = null
                                    } else {
                                        onAddUsefulLink(linkTitle, linkUrl, linkDescription, linkCategory, context)
                                    }
                                    linkTitle = ""
                                    linkUrl = ""
                                    linkDescription = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488)),
                            enabled = linkTitle.isNotBlank() && linkUrl.isNotBlank()
                        ) {
                            Icon(imageVector = Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (editingLinkId == null) "ሊንኩን ለተማሪዎች ልቀቅ (Publish Link)" else "አስተካክለው አስቀምጥ",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Existing links list
            if (usefulLinks.isEmpty()) {
                item {
                    Text(
                        text = "ምንም የተለቀቀ ጠቃሚ ሊንክ የለም።",
                        color = SchoolMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            } else {
                items(
                    items = usefulLinks,
                    key = { it.id },
                    contentType = { "admin_link_card" }
                ) { linkItem ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SchoolCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFFCCFBF1)
                                    ) {
                                        Text(
                                            text = "🏷️ ${linkItem.category}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F766E),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = linkItem.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = SchoolPrimary
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingLinkId = linkItem.id
                                            linkTitle = linkItem.title
                                            linkUrl = linkItem.url
                                            linkDescription = linkItem.description
                                            linkCategory = linkItem.category
                                        }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "አስተካክል", tint = Color(0xFF0D9488))
                                    }
                                    IconButton(
                                        onClick = { onDeleteUsefulLink(linkItem.id) }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "ሰርዝ", tint = SchoolError)
                                    }
                                }
                            }

                            if (linkItem.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = linkItem.description,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "🌐 ${linkItem.url}",
                                fontSize = 11.sp,
                                color = Color(0xFF0284C7),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // ================= SECTION 5.7: HOMEROOM TEACHER CODES =================
        if (activeSection == AdminSection.TEACHER_CODES) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "👩‍🏫 የክፍል ሀላፊ / ስም ጠሪ መምህራን ኮዶች",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color(0xFF059669)
                    )
                    Text(
                        text = "እያንዳንዱ ክፍል (A–መጨረሻ) የራሱ ሚስጥር ኮድ አለው። ከታች ኮዱን አይተው ለስም ጠሪ መምህሩ መስጠት፣ መቀየር ወይም ወደ ነባሪ መመለስ ይችላሉ።",
                        fontSize = 12.sp,
                        color = SchoolMuted,
                        lineHeight = 17.sp
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TeacherAuthHelper.GRADES.forEach { g ->
                        val isSelected = selectedTeacherCodeGrade == g
                        Button(
                            onClick = { selectedTeacherCodeGrade = g },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_teacher_code_grade_$g"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) Color(0xFF059669) else Color(0xFFE2E8F0),
                                contentColor = if (isSelected) Color.White else Color(0xFF334155)
                            )
                        ) {
                            Text("${g}ኛ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { revealAllTeacherCodes = !revealAllTeacherCodes },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (revealAllTeacherCodes) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (revealAllTeacherCodes) "ኮዶቹን ደብቅ (Hide Codes)" else "ኮዶቹን አሳይ (Show Codes)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }

            val codeMapById = teacherSectionCodes.associateBy { it.id }
            val gradeSections = TeacherAuthHelper.sectionsForGrade(selectedTeacherCodeGrade)

            items(
                items = gradeSections,
                key = { sec -> "${selectedTeacherCodeGrade}_$sec" }
            ) { sec ->
                val secKey = TeacherAuthHelper.sectionKey(selectedTeacherCodeGrade, sec)
                val stored = codeMapById[secKey]
                val currentCode = stored?.accessCode ?: TeacherAuthHelper.defaultAccessCode(selectedTeacherCodeGrade, sec)
                val defaultCode = TeacherAuthHelper.defaultAccessCode(selectedTeacherCodeGrade, sec)
                val isCustomized = currentCode != defaultCode

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_teacher_code_card_$secKey"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Grade $selectedTeacherCodeGrade - Section $sec",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isCustomized) Color(0xFFDBEAFE) else Color(0xFFD1FAE5)
                                ) {
                                    Text(
                                        text = if (isCustomized) "Custom" else "Default",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCustomized) SchoolPrimary else Color(0xFF047857),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (revealAllTeacherCodes) "🔑 ኮድ: $currentCode" else "🔑 ኮድ: •••••••",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF059669)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = {
                                    editingTeacherCodeSection = selectedTeacherCodeGrade to sec
                                    editingTeacherCodeDraft = currentCode
                                },
                                modifier = Modifier.testTag("admin_edit_teacher_code_$secKey")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "ኮድ ቀይር",
                                    tint = SchoolPrimary
                                )
                            }
                            IconButton(
                                onClick = { onAdminResetTeacherCode(selectedTeacherCodeGrade, sec) },
                                enabled = isCustomized,
                                modifier = Modifier.testTag("admin_reset_teacher_code_$secKey")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restore,
                                    contentDescription = "ወደ ነባሪ መልስ",
                                    tint = if (isCustomized) Color(0xFFD97706) else SchoolMuted.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ================= SECTION: SUBJECT TEACHERS (~200 TEACHERS & CODES) =================
        if (activeSection == AdminSection.SUBJECT_TEACHERS) {
            item(key = "admin_subject_teachers_item") {
                AdminSubjectTeachersContent(
                    subjectTeachers = subjectTeachers,
                    onSaveTeacher = onSaveSubjectTeacher,
                    onDeleteTeacher = onDeleteSubjectTeacher
                )
            }
        }

        // ================= SECTION: PERMANENT ACADEMIC ARCHIVE (2019-2030) =================
        if (activeSection == AdminSection.ACADEMIC_ARCHIVE) {
            item(key = "admin_academic_archive_item") {
                AdminAcademicArchiveContent(
                    subjectSheets = subjectArchiveSheets,
                    homeroomSheets = homeroomArchiveSheets,
                    dynamicSectionsByGrade = dynamicSectionsByGrade,
                    onOpenFullScreenSubject = { sheet -> fullScreenSubjectSheetId = sheet.id },
                    onOpenFullScreenHomeroom = { sheet -> fullScreenHomeroomSheetId = sheet.id },
                    onDeleteSubjectSheet = onDeleteSubjectArchiveSheet,
                    onDeleteHomeroomSheet = onDeleteHomeroomArchiveSheet
                )
            }
        }

        // ================= SECTION 6: CREDENTIALS =================
        if (activeSection == AdminSection.CREDENTIALS) {
            item {
                Text(
                    text = "🔐 የአስተዳዳሪ የይለፍ ቃል መቀየሪያ (Change Credentials)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color(0xFF7C3AED)
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "አዲስ የተጠቃሚ ስም እና ሚስጥር ቃል ያስገቡ",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFF7C3AED)
                        )

                        OutlinedTextField(
                            value = newUsername,
                            onValueChange = { newUsername = it },
                            label = { Text("አዲስ የተጠቃሚ ስም (New Username)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            label = { Text("አዲስ የይለፍ ቃል (New Password)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = if (newPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { newPasswordVisible = !newPasswordVisible }) {
                                    Icon(
                                        imageVector = if (newPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null
                                    )
                                }
                            },
                            shape = RoundedCornerShape(10.dp)
                        )

                        Button(
                            onClick = {
                                if (newUsername.isNotBlank() && newPassword.isNotBlank()) {
                                    onChangeCredentials(newUsername, newPassword)
                                    newUsername = ""
                                    newPassword = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                            enabled = newUsername.isNotBlank() && newPassword.isNotBlank()
                        ) {
                            Text("የይለፍ ቃሉን ቀይር (Save Credentials)", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onRestoreDefaultCredentials,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("ወደ ነባሪ መልስ (wag@siyum / wag@123)", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // ================= SECTION 7: SYNC & NOTIFICATION TEST =================
        if (activeSection == AdminSection.SYNC) {
            item {
                Text(
                    text = "🔄 ዳታ ማመሳከር እና ኖቲፊኬሽን (Cloud Sync & FCM)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color(0xFF4338CA)
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Button(
                            onClick = onRefreshData,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolPrimary)
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ከክላውድ ዳታ አድስ (Sync from Cloud)", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onUploadAllToCloud,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16865B))
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ሙሉውን ዳታ ወደ ክላውድ ላክ (Upload to Cloud)", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onTestNotification,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE58A00))
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("የሙከራ ኖቲፊኬሽን በስልክህ ላክ", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(themeMode.icon, fontSize = 18.sp)
                                Text(
                                    text = "የእይታ ገጽታ (Theme Mode)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = themeMode.amharicTitle,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val isSelected = themeMode == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onThemeChange(mode) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(mode.icon, fontSize = 13.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = when (mode) {
                                                ThemeMode.SYSTEM -> "Auto"
                                                ThemeMode.LIGHT -> "ብርሃን"
                                                ThemeMode.DARK -> "ጨለማ"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Developer Footer
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "@app developer bereket melaku",
                    fontSize = 12.sp,
                    color = SchoolMuted,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
        }
    }

    // Edit Student Dialog
    studentToEdit?.let { s ->
        AlertDialog(
            onDismissRequest = { studentToEdit = null },
            title = { Text("ተማሪውን አስተካክል (Edit Student)", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("ስም") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editGrade,
                        onValueChange = { editGrade = it },
                        label = { Text("ክፍል (9, 10, 11, 12)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editSection,
                        onValueChange = { editSection = it },
                        label = { Text("ሴክሽን (A-I)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editName.isNotBlank() && editGrade.isNotBlank() && editSection.isNotBlank()) {
                            onUpdateStudent(s.id, editName, editGrade, editSection)
                            studentToEdit = null
                        }
                    }
                ) {
                    Text("አስቀምጥ")
                }
            },
            dismissButton = {
                TextButton(onClick = { studentToEdit = null }) {
                    Text("ይቅር")
                }
            }
        )
    }

    // Delete Student Dialog
    studentToDelete?.let { s ->
        AlertDialog(
            onDismissRequest = { studentToDelete = null },
            title = { Text("ተማሪውን መሰረዝ ይፈልጋሉ?", fontWeight = FontWeight.Bold, color = SchoolError) },
            text = {
                Text(
                    text = "'${s.name}' (Grade ${s.grade}-${s.section}) ይሰረዝ? ስትሰርዙት ከተማሪዎቹም ስልክ ላይ ይጠፋል።"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStudent(s)
                        studentToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolError)
                ) {
                    Text("አዎ ሰርዝ")
                }
            },
            dismissButton = {
                TextButton(onClick = { studentToDelete = null }) {
                    Text("ይቅር")
                }
            }
        )
    }

    // Delete Sample Books Dialog
    if (showDeleteSampleDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteSampleDialog = false },
            title = { Text("ናሙና መጽሐፍትን ማጥፋት (Purge Sample Books)", fontWeight = FontWeight.Bold, color = SchoolError) },
            text = {
                Text(
                    text = "በአፑ ውስጥ እንደ ምሳሌ/ናሙና ተቀምጠው የነበሩትን መጽሐፍት በሙሉ ከስልክህና ከክላውድ ሰርዘህ እራስህ አዲስ መጽሐፍትን መጫን ትፈልጋለህ?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSampleBooks()
                        showDeleteSampleDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolError)
                ) {
                    Text("አዎ ሁሉንም ናሙና አጥፋ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteSampleDialog = false }) {
                    Text("ይቅር")
                }
            }
        )
    }

    // Clear All Books Dialog
    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("ሁሉንም መጽሐፍት ማጽዳት (Clear All Books)", fontWeight = FontWeight.Bold, color = Color(0xFFB91C1C)) },
            text = {
                Text(
                    text = "ሁሉንም የተጫኑ መጽሐፍት ከስልክ እና ከክላውድ ሙሉ በሙሉ ማጥፋት ይፈልጋሉ? (ይህ እርምጃ አይመለስም)"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllBooks()
                        showClearAllDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C))
                ) {
                    Text("አዎ ሁሉንም አጽዳ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("ይቅር")
                }
            }
        )
    }

    // Edit Homeroom Teacher Code Dialog
    editingTeacherCodeSection?.let { (g, sec) ->
        AlertDialog(
            onDismissRequest = { editingTeacherCodeSection = null },
            title = {
                Text(
                    text = "🔑 Grade $g - Section $sec የመምህር ኮድ መቀየሪያ",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "ለዚህ ክፍል ስም ጠሪ መምህር አዲስ ሚስጥር ኮድ ያስገቡ (ቢያንስ 4 ቁምፊ)፦",
                        fontSize = 12.sp,
                        color = SchoolMuted
                    )
                    OutlinedTextField(
                        value = editingTeacherCodeDraft,
                        onValueChange = { editingTeacherCodeDraft = it },
                        label = { Text("አዲስ የመምህር ኮድ") },
                        leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_edit_teacher_code_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAdminUpdateTeacherCode(g, sec, editingTeacherCodeDraft)
                        editingTeacherCodeSection = null
                    },
                    enabled = editingTeacherCodeDraft.trim().length >= 4,
                    modifier = Modifier.testTag("admin_save_teacher_code_btn")
                ) {
                    Text("አስቀምጥ")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTeacherCodeSection = null }) {
                    Text("ይቅር")
                }
            }
        )
    }
}

@Composable
fun AdminActionCard(
    icon: ImageVector,
    iconTint: Color,
    bgColor: Color,
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, SchoolCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = SchoolMuted,
                        lineHeight = 15.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = bgColor
                    ) {
                        Text(
                            text = badge,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = iconTint,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = SchoolMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun AdminStatItem(
    modifier: Modifier = Modifier,
    count: String,
    label: String,
    color: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SchoolCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = color
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                color = SchoolMuted,
                maxLines = 1
            )
        }
    }
}
