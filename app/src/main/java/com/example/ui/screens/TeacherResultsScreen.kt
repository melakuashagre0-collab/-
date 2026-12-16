package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AcademicArchiveHelper
import com.example.data.local.HomeroomArchiveRow
import com.example.data.local.TeacherAuthHelper
import com.example.data.model.HomeroomArchiveSheetEntity
import com.example.data.model.StudentEntity
import com.example.data.model.StudentResultEntity
import com.example.ui.components.FullScreenHomeroomSpreadsheet
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolError
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.ui.theme.SchoolSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TeacherResultsScreen(
    grade: String,
    section: String,
    classStudents: List<StudentEntity>,
    sectionResults: List<StudentResultEntity>,
    isCloudBusy: Boolean = false,
    archiveSheets: List<HomeroomArchiveSheetEntity> = emptyList(),
    isArchiveCloudBusy: Boolean = false,
    onSaveArchiveDraft: (
        academicYear: String,
        semester: String,
        subjects: List<String>,
        rows: List<HomeroomArchiveRow>
    ) -> Unit = { _, _, _, _ -> },
    onPublishArchiveSheet: (
        academicYear: String,
        semester: String,
        subjects: List<String>,
        rows: List<HomeroomArchiveRow>
    ) -> Unit = { _, _, _, _ -> },
    onGenerateNextCode: suspend () -> String,
    onAddOrUpdateResult: (
        existingId: String?,
        studentName: String,
        studentCode: String,
        totalScore: String,
        averageScore: String,
        rank: String,
        passed: Boolean,
        onSaved: () -> Unit
    ) -> Unit,
    onDeleteSingleRow: (StudentResultEntity) -> Unit,
    onPublishSection: () -> Unit,
    onUnpublishSection: () -> Unit,
    onDeleteAllFromServer: () -> Unit,
    onChangeTeacherCode: (newCode: String, onDone: () -> Unit) -> Unit,
    onLogoutTeacher: () -> Unit,
    onFullScreenChange: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isDark = LocalIsDarkTheme.current
    val scope = rememberCoroutineScope()

    // 0 = Release Results to Students, 1 = Send Multi-Subject Summary to School Admin Archive
    var teacherMode by rememberSaveable { mutableIntStateOf(0) }
    var hrStep by rememberSaveable { mutableIntStateOf(1) }
    var hrSelectedYear by rememberSaveable { mutableStateOf("2019") }
    var hrSelectedSemester by rememberSaveable { mutableStateOf("1") }
    var hrFullScreenTable by rememberSaveable { mutableStateOf(false) }

    val hrExistingSheet = remember(archiveSheets, hrSelectedYear, hrSelectedSemester, grade, section) {
        archiveSheets.firstOrNull {
            it.academicYear == hrSelectedYear &&
                AcademicArchiveHelper.normalizeSemester(it.semester) == hrSelectedSemester &&
                it.grade.trim() == grade.trim() &&
                it.section.trim().uppercase() == section.trim().uppercase()
        }
    }
    val hrIsLocked = hrExistingSheet?.isLocked == true

    val hrSubjectsState = remember { mutableStateListOf<String>() }
    val hrRowsState = remember { mutableStateListOf<HomeroomArchiveRow>() }
    var hrLoadedKey by rememberSaveable { mutableStateOf("") }
    var hrSavedSubjectsJson by rememberSaveable { mutableStateOf("") }
    var hrSavedRowsJson by rememberSaveable { mutableStateOf("") }
    var hrRowsEditTick by remember { mutableIntStateOf(0) }
    var showHrPublishConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(hrRowsEditTick) {
        if (hrRowsEditTick > 0) {
            delay(220L)
            hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
        }
    }

    LaunchedEffect(hrSelectedYear, hrSelectedSemester, grade, section, hrExistingSheet?.updatedAt) {
        val targetKey = "${hrSelectedYear}_${hrSelectedSemester}_${grade}_${section}_${hrExistingSheet?.updatedAt ?: 0L}"
        if (hrLoadedKey != targetKey) {
            hrSubjectsState.clear()
            hrRowsState.clear()
            if (hrExistingSheet != null) {
                val savedSubs = AcademicArchiveHelper.deserializeSubjects(hrExistingSheet.subjectsJson)
                val savedRows = AcademicArchiveHelper.deserializeHomeroomRows(hrExistingSheet.rowsJson)
                hrSubjectsState.addAll(
                    savedSubs.ifEmpty { listOf("Physics", "Mathematics", "Chemistry", "Biology", "English", "Amharic") }
                )
                hrRowsState.addAll(
                    savedRows.ifEmpty { (1..5).map { HomeroomArchiveRow(rowNo = it) } }
                )
            } else {
                hrSubjectsState.addAll(listOf("Physics", "Mathematics", "Chemistry", "Biology", "English", "Amharic"))
                hrRowsState.addAll((1..5).map { HomeroomArchiveRow(rowNo = it) })
            }
            hrSavedSubjectsJson = AcademicArchiveHelper.serializeSubjects(hrSubjectsState)
            hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
            hrLoadedKey = targetKey
        } else {
            if (hrSubjectsState.isEmpty() && hrSavedSubjectsJson.isNotBlank()) {
                val subs = AcademicArchiveHelper.deserializeSubjects(hrSavedSubjectsJson)
                hrSubjectsState.addAll(subs.ifEmpty { listOf("Physics", "Mathematics", "Chemistry", "Biology", "English", "Amharic") })
            }
            if (hrRowsState.isEmpty() && hrSavedRowsJson.isNotBlank()) {
                val rows = AcademicArchiveHelper.deserializeHomeroomRows(hrSavedRowsJson)
                hrRowsState.addAll(rows.ifEmpty { (1..5).map { HomeroomArchiveRow(rowNo = it) } })
            }
        }
    }

    LaunchedEffect(teacherMode, hrFullScreenTable) {
        onFullScreenChange(teacherMode == 1 && hrFullScreenTable)
    }

    BackHandler {
        when {
            teacherMode == 1 && hrFullScreenTable -> hrFullScreenTable = false
            teacherMode == 1 && hrStep > 1 -> hrStep -= 1
            else -> onBack()
        }
    }

    var editingRowId by remember { mutableStateOf<String?>(null) }
    var studentName by remember { mutableStateOf("") }
    var studentCode by remember { mutableStateOf("") }
    var totalScore by remember { mutableStateOf("") }
    var averageScore by remember { mutableStateOf("") }
    var rank by remember { mutableStateOf("") }
    var passed by remember { mutableStateOf(true) }

    var searchQuery by remember { mutableStateOf("") }
    var showStudentPickerDialog by remember { mutableStateOf(false) }
    var pickerSearch by remember { mutableStateOf("") }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var showChangeCodeDialog by remember { mutableStateOf(false) }
    var newTeacherCodeInput by remember { mutableStateOf("") }

    // Pre-populate initial auto-code cleanly when creating a new entry
    LaunchedEffect(sectionResults.size, editingRowId) {
        if (editingRowId == null && studentCode.isBlank()) {
            studentCode = onGenerateNextCode()
        }
    }

    val isCurrentlyPublished = remember(sectionResults) {
        sectionResults.any { it.isPublished }
    }

    val filteredResults = remember(sectionResults, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) sectionResults
        else sectionResults.filter {
            it.studentName.contains(q, ignoreCase = true) ||
                it.studentCode.contains(q, ignoreCase = true) ||
                it.rank.contains(q, ignoreCase = true)
        }
    }

    val addedStudentNamesLower = remember(sectionResults) {
        sectionResults.map { it.studentName.trim().lowercase() }.toSet()
    }

    val accent = Color(0xFF059669)
    val dashboardListState = rememberLazyListState()
    val mainContentStateHolder = rememberSaveableStateHolder()

    val hrSemLabel = AcademicArchiveHelper.semesterLabel(hrSelectedSemester)

    if (teacherMode == 1 && hrFullScreenTable) {
        FullScreenHomeroomSpreadsheet(
            title = "${hrSelectedYear} ($hrSemLabel) • ${grade}ኛ-$section ማጠቃለያ",
            subtitle = "የስም ጠሪ መዝገብ",
            subjects = hrSubjectsState,
            rows = hrRowsState,
            editable = !hrIsLocked,
            isLocked = hrIsLocked,
            isCloudBusy = isArchiveCloudBusy,
            onAddRow = {
                if (hrRowsState.size < 120) {
                    hrRowsState.add(HomeroomArchiveRow(rowNo = hrRowsState.size + 1))
                    hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
                }
            },
            onImportRoster = if (!hrIsLocked && classStudents.isNotEmpty()) {
                {
                    val existingNames = hrRowsState.map { it.studentName.trim().lowercase() }.toSet()
                    val blankCleaned = hrRowsState.filter { it.studentName.isNotBlank() || it.scores.isNotEmpty() }
                    hrRowsState.clear()
                    hrRowsState.addAll(blankCleaned)
                    classStudents.forEach { st ->
                        if (st.name.trim().lowercase() !in existingNames && hrRowsState.size < 120) {
                            hrRowsState.add(
                                HomeroomArchiveRow(
                                    rowNo = hrRowsState.size + 1,
                                    studentName = st.name
                                )
                            )
                        }
                    }
                    if (hrRowsState.isEmpty()) {
                        hrRowsState.addAll((1..5).map { HomeroomArchiveRow(rowNo = it) })
                    }
                    hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
                }
            } else null,
            rosterCount = classStudents.size,
            onAutoRank = {
                val ranked = AcademicArchiveHelper.recomputeHomeroomRanks(
                    hrRowsState.map {
                        AcademicArchiveHelper.recalculateHomeroomRow(it, hrSubjectsState.toList())
                    }
                )
                hrRowsState.clear()
                hrRowsState.addAll(ranked)
                hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
            },
            onRemoveSubject = { subject ->
                if (hrSubjectsState.size > 1) {
                    hrSubjectsState.remove(subject)
                    for (i in hrRowsState.indices) {
                        hrRowsState[i] = AcademicArchiveHelper.recalculateHomeroomRow(
                            hrRowsState[i],
                            hrSubjectsState.toList()
                        )
                    }
                    hrSavedSubjectsJson = AcademicArchiveHelper.serializeSubjects(hrSubjectsState)
                    hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
                }
            },
            onRowChange = { idx, updated ->
                if (idx in hrRowsState.indices) {
                    val prev = hrRowsState[idx]
                    hrRowsState[idx] = if (prev.scores != updated.scores) {
                        AcademicArchiveHelper.recalculateHomeroomRow(
                            updated,
                            hrSubjectsState.toList()
                        )
                    } else {
                        updated
                    }
                    hrRowsEditTick++
                }
            },
            onRemoveRow = { idx ->
                if (idx in hrRowsState.indices && hrRowsState.size > 1) {
                    hrRowsState.removeAt(idx)
                    hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
                }
            },
            onSaveDraft = {
                hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
                onSaveArchiveDraft(hrSelectedYear, hrSelectedSemester, hrSubjectsState.toList(), hrRowsState.toList())
            },
            onPublish = {
                hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
                showHrPublishConfirm = true
            },
            onBeforeRotate = {
                hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
            },
            onClose = {
                hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
                hrFullScreenTable = false
            }
        )
    } else {
        mainContentStateHolder.SaveableStateProvider("homeroom_main_content") {
    LazyColumn(
        state = dashboardListState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("teacher_results_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Class Header & Publication Status Card
        item(key = "teacher_header") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF064E3B).copy(alpha = 0.45f) else Color(0xFFECFDF5)
                ),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accent.copy(alpha = 0.18f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AssignmentInd,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Grade $grade - Section $section",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    color = if (isDark) Color(0xFF6EE7B7) else Color(0xFF065F46)
                                )
                                Text(
                                    text = lang.pick(
                                        "${sectionResults.size} የተማሪ ውጤቶች ተመዝግበዋል",
                                        "${sectionResults.size} student results recorded"
                                    ),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = onLogoutTeacher,
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolError),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("teacher_logout_btn")
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(lang.pick("ውጣ", "Logout"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isCurrentlyPublished) Color(0xFFDCFCE7) else Color(0xFFFEF3C7),
                            border = BorderStroke(
                                1.dp,
                                if (isCurrentlyPublished) Color(0xFF16A34A) else Color(0xFFD97706)
                            ),
                            modifier = Modifier.testTag("teacher_publish_status_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCurrentlyPublished) Icons.Default.Public else Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = if (isCurrentlyPublished) Color(0xFF15803D) else Color(0xFFB45309),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isCurrentlyPublished) {
                                        lang.pick("ተለቋል (Published - ለተማሪ ይታያል)", "Published (Visible to Students)")
                                    } else {
                                        lang.pick("አልተለቀቀም (Unpublished / Draft)", "Unpublished / Draft")
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrentlyPublished) Color(0xFF15803D) else Color(0xFFB45309)
                                )
                            }
                        }

                        TextButton(
                            onClick = {
                                newTeacherCodeInput = ""
                                showChangeCodeDialog = true
                            },
                            modifier = Modifier.testTag("teacher_open_change_code_btn")
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = lang.pick("ኮድ ቀይር", "Change Code"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }
        }

        // Two Modes Switcher: 1) Release Results to Students, 2) Send Multi-Subject Summary to School Admin
        item(key = "teacher_mode_switcher") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { teacherMode = 0 }
                        .testTag("teacher_mode_students_tab"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (teacherMode == 0) accent else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (teacherMode == 0) accent else SchoolCardBorder)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                        Text(
                            text = lang.pick("🎓 ለተማሪዎች ውጤት ልቀቅ", "🎓 Student Results"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (teacherMode == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { teacherMode = 1 }
                        .testTag("teacher_mode_admin_archive_tab"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (teacherMode == 1) Color(0xFF7C3AED) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (teacherMode == 1) Color(0xFF7C3AED) else SchoolCardBorder)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                        Text(
                            text = lang.pick("🗂️ ለአስተዳዳሪ ማጠቃለያ", "🗂️ Admin Summary"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (teacherMode == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (teacherMode == 1) {
            item(key = "homeroom_admin_summary_item") {
                HomeroomAdminSummaryContent(
                    grade = grade,
                    section = section,
                    currentStep = hrStep,
                    selectedYear = hrSelectedYear,
                    selectedSemester = hrSelectedSemester,
                    subjects = hrSubjectsState,
                    rows = hrRowsState,
                    classStudents = classStudents,
                    archiveSheets = archiveSheets,
                    isLocked = hrIsLocked,
                    isCloudBusy = isArchiveCloudBusy,
                    onSelectYearStep = { yr ->
                        hrSelectedYear = yr
                        hrStep = 2
                    },
                    onSelectSemesterStep = { sem ->
                        hrSelectedSemester = sem
                        hrStep = 3
                    },
                    onStepChange = { hrStep = it },
                    onAddSubject = { sub ->
                        if (sub !in hrSubjectsState) {
                            hrSubjectsState.add(sub)
                            hrSavedSubjectsJson = AcademicArchiveHelper.serializeSubjects(hrSubjectsState)
                        }
                    },
                    onRemoveSubject = { subject ->
                        if (hrSubjectsState.size > 1) {
                            hrSubjectsState.remove(subject)
                            for (i in hrRowsState.indices) {
                                hrRowsState[i] = AcademicArchiveHelper.recalculateHomeroomRow(
                                    hrRowsState[i],
                                    hrSubjectsState.toList()
                                )
                            }
                            hrSavedSubjectsJson = AcademicArchiveHelper.serializeSubjects(hrSubjectsState)
                            hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
                        }
                    },
                    onImportRoster = {
                        val existingNames = hrRowsState.map { it.studentName.trim().lowercase() }.toSet()
                        val blankCleaned = hrRowsState.filter { it.studentName.isNotBlank() || it.scores.isNotEmpty() }
                        hrRowsState.clear()
                        hrRowsState.addAll(blankCleaned)
                        classStudents.forEach { st ->
                            if (st.name.trim().lowercase() !in existingNames) {
                                hrRowsState.add(
                                    HomeroomArchiveRow(
                                        rowNo = hrRowsState.size + 1,
                                        studentName = st.name
                                    )
                                )
                            }
                        }
                        if (hrRowsState.isEmpty()) {
                            hrRowsState.addAll((1..5).map { HomeroomArchiveRow(rowNo = it) })
                        }
                        hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
                    },
                    onAutoRank = {
                        val ranked = AcademicArchiveHelper.recomputeHomeroomRanks(
                            hrRowsState.map {
                                AcademicArchiveHelper.recalculateHomeroomRow(it, hrSubjectsState.toList())
                            }
                        )
                        hrRowsState.clear()
                        hrRowsState.addAll(ranked)
                        hrSavedRowsJson = AcademicArchiveHelper.serializeHomeroomRows(hrRowsState)
                    },
                    onEnterFullScreenTable = { hrFullScreenTable = true },
                    onSaveDraft = {
                        onSaveArchiveDraft(hrSelectedYear, hrSelectedSemester, hrSubjectsState.toList(), hrRowsState.toList())
                    },
                    onRequestPublish = { showHrPublishConfirm = true }
                )
            }
        } else {
        // 2. Add / Edit Student Result Card (5 required fields + Student Name)
        item(key = "teacher_entry_form") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SchoolCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (editingRowId == null) {
                                lang.pick("➕ አዲስ የተማሪ ውጤት መመዝገቢያ", "➕ Add Student Result")
                            } else {
                                lang.pick("✏️ የተማሪ ውጤት ማስተካከያ", "✏️ Edit Student Result")
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = SchoolPrimary
                        )

                        if (classStudents.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    pickerSearch = ""
                                    showStudentPickerDialog = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, SchoolPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.testTag("teacher_pick_class_student_btn")
                            ) {
                                Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(15.dp), tint = SchoolPrimary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = lang.pick("ከዝርዝር ምረጥ (${classStudents.size})", "Pick (${classStudents.size})"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SchoolPrimary
                                )
                            }
                        }
                    }

                    // Student Full Name
                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text(lang.pick("የተማሪው ሙሉ ስም (Student Name)", "Student Full Name")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("teacher_result_name_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )

                    // Row 1: Total (ድምር) + Average (አማካኝ) + Rank (ደረጃ)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = totalScore,
                            onValueChange = { totalScore = it },
                            label = { Text(lang.pick("1. ድምር", "1. Total"), fontSize = 12.sp) },
                            placeholder = { Text("785", fontSize = 12.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("teacher_result_total_input")
                        )

                        OutlinedTextField(
                            value = averageScore,
                            onValueChange = { averageScore = it },
                            label = { Text(lang.pick("2. አማካኝ", "2. Avg"), fontSize = 12.sp) },
                            placeholder = { Text("78.5", fontSize = 12.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("teacher_result_average_input")
                        )

                        OutlinedTextField(
                            value = rank,
                            onValueChange = { rank = it },
                            label = { Text(lang.pick("3. ደረጃ", "3. Rank"), fontSize = 12.sp) },
                            placeholder = { Text("1", fontSize = 12.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(0.85f)
                                .testTag("teacher_result_rank_input")
                        )
                    }

                    // 4. Pass / Fail Selector (አልፏል / አላለፈም)
                    Text(
                        text = lang.pick("4. ሁኔታ (አልፏል / አላለፈም)፦", "4. Result Status (Passed / Failed):"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { passed = true }
                                .testTag("teacher_result_pass_btn"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (passed) SchoolSuccess else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.5.dp, if (passed) SchoolSuccess else SchoolCardBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(
                                    text = lang.pick("✅ አልፏል (Passed)", "✅ Passed"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (passed) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { passed = false }
                                .testTag("teacher_result_fail_btn"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (!passed) SchoolError else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.5.dp, if (!passed) SchoolError else SchoolCardBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(
                                    text = lang.pick("❌ አላለፈም (Failed)", "❌ Failed"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (!passed) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // 5. Unique Student Code (የተማሪ ኮድ) with Auto-Generate button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = studentCode,
                            onValueChange = { studentCode = it.uppercase() },
                            label = { Text(lang.pick("5. የተማሪ ኮድ (Student Code)", "5. Student Code")) },
                            placeholder = { Text("9A-01") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("teacher_result_code_input")
                        )

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    studentCode = onGenerateNextCode()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("teacher_result_autocode_btn")
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(lang.pick("Auto ኮድ", "Auto"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onAddOrUpdateResult(
                                    editingRowId,
                                    studentName,
                                    studentCode,
                                    totalScore,
                                    averageScore,
                                    rank,
                                    passed
                                ) {
                                    editingRowId = null
                                    studentName = ""
                                    totalScore = ""
                                    averageScore = ""
                                    rank = ""
                                    passed = true
                                    scope.launch {
                                        studentCode = onGenerateNextCode()
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("teacher_result_add_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolPrimary)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (editingRowId == null) {
                                    lang.pick("➕ ተማሪ ጨምር (+ Add)", "➕ Add Student")
                                } else {
                                    lang.pick("💾 ለውጡን አስቀምጥ", "💾 Save Update")
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (editingRowId != null) {
                            OutlinedButton(
                                onClick = {
                                    editingRowId = null
                                    studentName = ""
                                    totalScore = ""
                                    averageScore = ""
                                    rank = ""
                                    passed = true
                                    scope.launch {
                                        studentCode = onGenerateNextCode()
                                    }
                                },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(lang.pick("ይቅር", "Cancel"))
                            }
                        }
                    }
                }
            }
        }

        // 3. Publish / Unpublish / Permanent Server Delete Controls Card
        item(key = "teacher_publish_controls") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SchoolCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = lang.pick("📡 የሰርቨር መልቀቂያ እና ማጽጃ (Publish & Clear)", "📡 Publish, Unpublish & Server Clear"),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Button(
                        onClick = onPublishSection,
                        enabled = !isCloudBusy && sectionResults.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("teacher_publish_results_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        if (isCloudBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isCurrentlyPublished) {
                                lang.pick("🚀 ውጤቱን አዘምን / ፖስት (Update Published)", "🚀 Update Published Results")
                            } else {
                                lang.pick("🚀 ለተማሪዎች ፖስት / ፐብሊሽ (Publish All)", "🚀 Post / Publish Results")
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onUnpublishSection,
                            enabled = !isCloudBusy && sectionResults.isNotEmpty() && isCurrentlyPublished,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("teacher_unpublish_results_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFD97706)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD97706))
                        ) {
                            Icon(Icons.Default.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = lang.pick("አንፐብሊሽ (ደብቅ)", "Unpublish"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = { showDeleteAllConfirm = true },
                            enabled = !isCloudBusy && sectionResults.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("teacher_delete_all_results_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SchoolError),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SchoolError)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = lang.pick("ከሰርቨር ሰርዝ (Clear)", "Delete Server"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    Text(
                        text = lang.pick(
                            "• ፐብሊሽ፦ ሁሉንም የተመዘገቡ ተማሪዎች ውጤት ወደ ሰርቨር ይልካል።\n• አንፐብሊሽ፦ ያስገቡትን መረጃ ሳያጠፋ ለተማሪ እንዳይታይ ይደብቃል።\n• ከሰርቨር ሰርዝ፦ ተማሪዎች ካዩ በኋላ ሰርቨር ላይ ስቶሬጅ እንዳይዝ ሙሉ በሙሉ ያጸዳል።",
                            "• Publish: Makes all entered results live for students.\n• Unpublish: Hides results from students without erasing your entries.\n• Delete Server: Permanently clears this section from the server to free storage."
                        ),
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = SchoolMuted
                    )
                }
            }
        }

        // 4. List Header + Search Bar
        item(key = "teacher_list_search") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = lang.pick(
                        "📋 የተመዘገቡ ተማሪዎች (${sectionResults.size})፦",
                        "📋 Recorded Students (${sectionResults.size}):"
                    ),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = SchoolPrimary
                )

                if (sectionResults.isNotEmpty()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(lang.pick("በስም ወይም በኮድ ይፈልጉ...", "Search by name or code..."), fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SchoolMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("teacher_results_search_input")
                    )
                }
            }
        }

        if (filteredResults.isEmpty()) {
            item(key = "teacher_empty_list") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Text(
                        text = if (sectionResults.isEmpty()) {
                            lang.pick(
                                "እስካሁን ለGrade $grade - $section የተመዘገበ ውጤት የለም። ከላይ ያለውን ቅጽ ተጠቅመው '+ Add' በማለት ይጀምሩ።",
                                "No student results entered for Grade $grade - $section yet. Use the form above to add students."
                            )
                        } else {
                            lang.pick("የፈለጉት ስም/ኮድ አልተገኘም።", "No matching student/code found.")
                        },
                        fontSize = 13.sp,
                        color = SchoolMuted,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(
                items = filteredResults,
                key = { it.id },
                contentType = { "teacher_result_row" }
            ) { row ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("teacher_result_row_${row.studentCode}"),
                    shape = RoundedCornerShape(14.dp),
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
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SchoolPrimary.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "#${row.rank}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        color = SchoolPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = row.studentName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFEDE9FE)
                                ) {
                                    Text(
                                        text = "🔑 ${row.studentCode}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF5B21B6),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = lang.pick("ድምር: ${row.totalScore}", "Tot: ${row.totalScore}"),
                                    fontSize = 11.sp,
                                    color = SchoolMuted
                                )
                                Text(
                                    text = lang.pick("አማካኝ: ${row.averageScore}", "Avg: ${row.averageScore}"),
                                    fontSize = 11.sp,
                                    color = SchoolMuted
                                )
                            }

                            Text(
                                text = if (row.passed) {
                                    lang.pick("✅ አልፏል (Passed)", "✅ Passed")
                                } else {
                                    lang.pick("❌ አላለፈም (Failed)", "❌ Failed")
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (row.passed) SchoolSuccess else SchoolError
                            )
                        }

                        Row {
                            IconButton(
                                onClick = {
                                    editingRowId = row.id
                                    studentName = row.studentName
                                    studentCode = row.studentCode
                                    totalScore = row.totalScore
                                    averageScore = row.averageScore
                                    rank = row.rank
                                    passed = row.passed
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = SchoolPrimary)
                            }
                            IconButton(
                                onClick = { onDeleteSingleRow(row) }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = SchoolError)
                            }
                        }
                    }
                }
            }
        }
        }
    }
        }
    }

    if (showHrPublishConfirm) {
        AlertDialog(
            onDismissRequest = { showHrPublishConfirm = false },
            title = { Text("🚀 ለአስተዳዳሪው ቋሚ መዝገብ ይላክ?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    "የ$hrSelectedYear ዓ.ም • $hrSemLabel • Grade $grade - $section (${hrSubjectsState.size} ትምህርቶች) የስም ጠሪ ማጠቃለያ ወደ ትምህርት ቤት አስተዳዳሪው ቋሚ መዝገብ ይላካል።\n\n⚠️ አንዴ ከላኩት በኋላ መምህራን ማስተካከልም ሆነ መሰረዝ አይችሉም (አስተዳዳሪው ብቻ መሰረዝ ይችላል)።",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showHrPublishConfirm = false
                        onPublishArchiveSheet(hrSelectedYear, hrSelectedSemester, hrSubjectsState.toList(), hrRowsState.toList())
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolSuccess),
                    modifier = Modifier.testTag("hr_confirm_publish_archive_btn")
                ) {
                    Text("አዎ ላክ (Publish)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showHrPublishConfirm = false }) {
                    Text("ይቅር")
                }
            }
        )
    }

    // Student Picker Dialog from existing Grade+Section roster
    if (showStudentPickerDialog) {
        val filteredClassRoster = remember(classStudents, pickerSearch) {
            val q = pickerSearch.trim()
            if (q.isEmpty()) classStudents
            else classStudents.filter { it.name.contains(q, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { showStudentPickerDialog = false },
            title = {
                Text(
                    text = lang.pick("ከGrade $grade - $section ተማሪ ይምረጡ", "Pick Student (Grade $grade - $section)"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pickerSearch,
                        onValueChange = { pickerSearch = it },
                        placeholder = { Text(lang.pick("ስም ይፈልጉ...", "Search name..."), fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredClassRoster, key = { it.id }) { st ->
                            val alreadyAdded = st.name.trim().lowercase() in addedStudentNamesLower
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        studentName = st.name
                                        if (editingRowId == null) {
                                            scope.launch {
                                                studentCode = onGenerateNextCode()
                                            }
                                        }
                                        showStudentPickerDialog = false
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = st.name,
                                    fontSize = 14.sp,
                                    fontWeight = if (alreadyAdded) FontWeight.Normal else FontWeight.SemiBold,
                                    color = if (alreadyAdded) SchoolMuted else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (alreadyAdded) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Added",
                                        tint = SchoolSuccess,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = SchoolCardBorder.copy(alpha = 0.5f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStudentPickerDialog = false }) {
                    Text(lang.pick("ዝጋ", "Close"))
                }
            }
        )
    }

    // Confirm Permanent Server Delete Dialog
    if (showDeleteAllConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAllConfirm = false },
            title = {
                Text(
                    text = lang.pick("ሁሉንም ውጤት ከሰርቨር ማጥፋት?", "Delete All Results from Server?"),
                    fontWeight = FontWeight.Bold,
                    color = SchoolError
                )
            },
            text = {
                Text(
                    text = lang.pick(
                        "የGrade $grade - Section $section (${sectionResults.size} ተማሪዎች) ውጤት ከዳታቤዝና ከሰርቨር ላይ ሙሉ በሙሉ እንዲጠፋ ይፈልጋሉ? ሰርቨር ላይ ምንም ስቶሬጅ እንዳይዝ ሙሉ በሙሉ ክሊር ይሆናል።",
                        "Permanently delete all ${sectionResults.size} student results for Grade $grade - Section $section from the server and local database to clear storage? This cannot be undone."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAllConfirm = false
                        onDeleteAllFromServer()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolError),
                    modifier = Modifier.testTag("teacher_confirm_delete_all_btn")
                ) {
                    Text(lang.pick("አዎ ሙሉ በሙሉ አጥፋ", "Yes, Clear All"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllConfirm = false }) {
                    Text(lang.pick("ይቅር", "Cancel"))
                }
            }
        )
    }

    // Change Teacher Access Code Dialog
    if (showChangeCodeDialog) {
        AlertDialog(
            onDismissRequest = { showChangeCodeDialog = false },
            title = {
                Text(
                    text = lang.pick("🔑 የGrade $grade - $section ኮድ መቀየሪያ", "🔑 Change Grade $grade - $section Code"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = lang.pick(
                            "ቢያንስ 4 ቁምፊ ያለው አዲስ ሚስጥር ኮድ ያስገቡ።",
                            "Enter a new secret teacher code (at least 4 characters)."
                        ),
                        fontSize = 12.sp,
                        color = SchoolMuted
                    )
                    OutlinedTextField(
                        value = newTeacherCodeInput,
                        onValueChange = { newTeacherCodeInput = it },
                        label = { Text(lang.pick("አዲስ ኮድ", "New Teacher Code")) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("teacher_change_code_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = newTeacherCodeInput.trim().length >= 4,
                    onClick = {
                        onChangeTeacherCode(newTeacherCodeInput) {
                            showChangeCodeDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.testTag("teacher_save_new_code_btn")
                ) {
                    Text(lang.pick("አስቀምጥ", "Save"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangeCodeDialog = false }) {
                    Text(lang.pick("ይቅር", "Cancel"))
                }
            }
        )
    }
}
