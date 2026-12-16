package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AcademicArchiveHelper
import com.example.data.local.SubjectStudentRow
import com.example.data.local.TeacherAuthHelper
import com.example.data.model.StudentEntity
import com.example.data.model.SubjectGradeSheetEntity
import com.example.data.model.SubjectTeacherEntity
import com.example.ui.components.FullScreenSubjectSpreadsheet
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolError
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.ui.theme.SchoolSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectTeacherDashboardScreen(
    teacher: SubjectTeacherEntity,
    teacherSheets: List<SubjectGradeSheetEntity>,
    dynamicSectionsByGrade: Map<String, List<String>> = emptyMap(),
    studentsForSectionFlow: (grade: String, section: String) -> Flow<List<StudentEntity>> = { _, _ -> emptyFlow() },
    isCloudBusy: Boolean = false,
    onSaveDraft: (
        academicYear: String,
        semester: String,
        grade: String,
        section: String,
        subjectName: String,
        rows: List<SubjectStudentRow>
    ) -> Unit,
    onPublishSheet: (
        academicYear: String,
        semester: String,
        grade: String,
        section: String,
        subjectName: String,
        rows: List<SubjectStudentRow>,
        onPublished: () -> Unit
    ) -> Unit,
    onLogout: () -> Unit,
    onFullScreenChange: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isDark = LocalIsDarkTheme.current
    val accent = Color(0xFF0284C7)

    // Step 1 = Year (2019..2030), 2 = Semester (1/2), 3 = Grade (9..12), 4 = Section (A..I), 5 = Subject, 6 = Enter Table
    var currentStep by rememberSaveable { mutableIntStateOf(1) }
    var isFullScreenTable by rememberSaveable { mutableStateOf(false) }

    var selectedYear by rememberSaveable { mutableStateOf("2019") }
    var selectedSemester by rememberSaveable { mutableStateOf("1") }
    var selectedGrade by rememberSaveable { mutableStateOf("9") }
    val sections = remember(selectedGrade, dynamicSectionsByGrade) {
        TeacherAuthHelper.sectionsForGrade(selectedGrade, dynamicSectionsByGrade[selectedGrade].orEmpty())
    }
    var selectedSection by rememberSaveable { mutableStateOf("A") }
    if (selectedSection !in sections && sections.isNotEmpty()) {
        selectedSection = sections.first()
    }

    var selectedSubject by rememberSaveable { mutableStateOf("Physics") }
    var showCustomSubjectInput by rememberSaveable { mutableStateOf(false) }
    var customSubjectInput by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(isFullScreenTable) {
        onFullScreenChange(isFullScreenTable)
    }

    BackHandler {
        when {
            isFullScreenTable -> isFullScreenTable = false
            currentStep > 1 -> currentStep -= 1
            else -> onBack()
        }
    }

    val activeSubjectName = if (showCustomSubjectInput) customSubjectInput.trim() else selectedSubject

    val activeSheetId = remember(selectedYear, selectedSemester, selectedGrade, selectedSection, activeSubjectName, teacher.id) {
        AcademicArchiveHelper.buildSubjectSheetId(
            academicYear = selectedYear,
            grade = selectedGrade,
            section = selectedSection,
            subjectName = activeSubjectName.ifBlank { "subject" },
            teacherId = teacher.id,
            semester = selectedSemester
        )
    }

    val existingSavedSheet = remember(teacherSheets, activeSheetId) {
        teacherSheets.firstOrNull { it.id == activeSheetId }
    }
    val isLocked = existingSavedSheet?.isLocked == true

    val rowsState = remember { mutableStateListOf<SubjectStudentRow>() }
    var loadedSheetKey by rememberSaveable { mutableStateOf("") }
    var savedRowsJson by rememberSaveable { mutableStateOf("") }
    var rowsEditTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(rowsEditTick) {
        if (rowsEditTick > 0) {
            delay(220L)
            savedRowsJson = AcademicArchiveHelper.serializeSubjectRows(rowsState)
        }
    }

    // Load saved rows (or 5 blank rows) when switching Year / Grade / Section / Subject; restore unsaved edits on rotation
    LaunchedEffect(activeSheetId, existingSavedSheet?.updatedAt) {
        val targetKey = "$activeSheetId|${existingSavedSheet?.updatedAt ?: 0L}"
        if (loadedSheetKey != targetKey) {
            rowsState.clear()
            if (existingSavedSheet != null) {
                val parsed = AcademicArchiveHelper.deserializeSubjectRows(existingSavedSheet.rowsJson)
                if (parsed.isNotEmpty()) {
                    rowsState.addAll(parsed)
                } else {
                    rowsState.addAll(AcademicArchiveHelper.createEmptySubjectRows(5))
                }
            } else {
                rowsState.addAll(AcademicArchiveHelper.createEmptySubjectRows(5))
            }
            savedRowsJson = AcademicArchiveHelper.serializeSubjectRows(rowsState)
            loadedSheetKey = targetKey
        } else if (rowsState.isEmpty() && savedRowsJson.isNotBlank()) {
            val restored = AcademicArchiveHelper.deserializeSubjectRows(savedRowsJson)
            if (restored.isNotEmpty()) {
                rowsState.addAll(restored)
            } else {
                rowsState.addAll(AcademicArchiveHelper.createEmptySubjectRows(5))
            }
        }
    }

    var showPublishConfirm by remember { mutableStateOf(false) }

    val publishedSheets = remember(teacherSheets) {
        teacherSheets.filter { it.isPublished }
    }

    val classStudents by remember(selectedGrade, selectedSection) {
        studentsForSectionFlow(selectedGrade, selectedSection)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val importRosterIntoRows: () -> Unit = {
        if (!isLocked && classStudents.isNotEmpty()) {
            val existingNames = rowsState.map { it.studentName.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
            val nonBlankRows = rowsState.filter {
                it.studentName.isNotBlank() || it.test1.isNotBlank() || it.test2.isNotBlank() ||
                    it.groupAssign.isNotBlank() || it.test3.isNotBlank() || it.test4.isNotBlank() ||
                    it.total40.isNotBlank() || it.final60.isNotBlank()
            }
            val merged = nonBlankRows.toMutableList()
            classStudents.forEach { st ->
                val clean = st.name.trim()
                if (clean.isNotEmpty() && clean.lowercase() !in existingNames && merged.size < 120) {
                    merged.add(SubjectStudentRow(rowNo = merged.size + 1, studentName = clean))
                }
            }
            rowsState.clear()
            if (merged.isEmpty()) {
                rowsState.addAll(AcademicArchiveHelper.createEmptySubjectRows(5))
            } else {
                rowsState.addAll(merged.mapIndexed { idx, row -> row.copy(rowNo = idx + 1) })
            }
            savedRowsJson = AcademicArchiveHelper.serializeSubjectRows(rowsState)
        }
    }

    val dashboardListState = rememberLazyListState()
    val mainContentStateHolder = rememberSaveableStateHolder()

    val semLabel = lang.pick(
        AcademicArchiveHelper.semesterLabel(selectedSemester, amharic = true),
        AcademicArchiveHelper.semesterLabel(selectedSemester, amharic = false)
    )

    if (isFullScreenTable) {
        FullScreenSubjectSpreadsheet(
            title = "$selectedYear ($semLabel) • ${selectedGrade}ኛ-$selectedSection • $activeSubjectName",
            subtitle = teacher.teacherName,
            rows = rowsState,
            editable = !isLocked,
            isLocked = isLocked,
            isCloudBusy = isCloudBusy,
            onAddRow = {
                if (rowsState.size < 120) {
                    rowsState.add(SubjectStudentRow(rowNo = rowsState.size + 1))
                    savedRowsJson = AcademicArchiveHelper.serializeSubjectRows(rowsState)
                }
            },
            onImportRoster = if (!isLocked && classStudents.isNotEmpty()) importRosterIntoRows else null,
            rosterCount = classStudents.size,
            onRowChange = { idx, updated ->
                if (idx in rowsState.indices) {
                    val prev = rowsState[idx]
                    val scoresChanged = prev.test1 != updated.test1 ||
                        prev.test2 != updated.test2 ||
                        prev.groupAssign != updated.groupAssign ||
                        prev.test3 != updated.test3 ||
                        prev.test4 != updated.test4 ||
                        prev.total40 != updated.total40 ||
                        prev.final60 != updated.final60
                    rowsState[idx] = if (scoresChanged) {
                        AcademicArchiveHelper.recalculateSubjectRow(updated)
                    } else {
                        updated
                    }
                    rowsEditTick++
                }
            },
            onRemoveRow = { idx ->
                if (idx in rowsState.indices && rowsState.size > 1) {
                    rowsState.removeAt(idx)
                    savedRowsJson = AcademicArchiveHelper.serializeSubjectRows(rowsState)
                }
            },
            onSaveDraft = {
                savedRowsJson = AcademicArchiveHelper.serializeSubjectRows(rowsState)
                onSaveDraft(
                    selectedYear,
                    selectedSemester,
                    selectedGrade,
                    selectedSection,
                    activeSubjectName,
                    rowsState.toList()
                )
            },
            onPublish = {
                savedRowsJson = AcademicArchiveHelper.serializeSubjectRows(rowsState)
                showPublishConfirm = true
            },
            onBeforeRotate = {
                savedRowsJson = AcademicArchiveHelper.serializeSubjectRows(rowsState)
            },
            onClose = {
                savedRowsJson = AcademicArchiveHelper.serializeSubjectRows(rowsState)
                isFullScreenTable = false
            }
        )
    } else {
        mainContentStateHolder.SaveableStateProvider("subject_teacher_main_content") {
    LazyColumn(
        state = dashboardListState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("subject_teacher_dashboard_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Teacher Profile Header
        item(key = "sub_teacher_header") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF0C4A6E).copy(alpha = 0.45f) else Color(0xFFE0F2FE)
                ),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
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
                            color = accent.copy(alpha = 0.16f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = teacher.teacherName,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = if (isDark) Color(0xFF7DD3FC) else Color(0xFF075985),
                                modifier = Modifier.testTag("subject_teacher_header_name")
                            )
                            Text(
                                text = lang.pick(
                                    "ኮድ: ${teacher.accessCode} • ${publishedSheets.size} ፋይሎች ለአስተዳዳሪ ተልከዋል",
                                    "Code: ${teacher.accessCode} • ${publishedSheets.size} published sheets"
                                ),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onLogout,
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolError),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("subject_teacher_logout_btn")
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(lang.pick("ውጣ", "Logout"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Step-by-Step Progress Indicator & Clickable Breadcrumb Bar
        item(key = "sub_step_progress") {
            val stepLabels = listOf(
                1 to lang.pick("1. ዓ.ም", "1. Year"),
                2 to lang.pick("2. ወሰን", "2. Sem"),
                3 to lang.pick("3. ክፍል", "3. Grade"),
                4 to lang.pick("4. ሴክሽን", "4. Sec"),
                5 to lang.pick("5. ትምህርት", "5. Subj"),
                6 to lang.pick("6. ሰንጠረዥ", "6. Sheet")
            )
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sub_step_progress_bar"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SchoolCardBorder)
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
                        Text(
                            text = lang.pick("ደረጃ $currentStep / 6", "Step $currentStep of 6"),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = accent
                        )
                        if (currentStep > 1) {
                            TextButton(
                                onClick = { currentStep -= 1 },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("sub_step_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = lang.pick("ተመለስ", "Back"),
                                    modifier = Modifier.size(15.dp),
                                    tint = SchoolPrimary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = lang.pick("ወደ ቀድሞው ተመለስ", "Previous Step"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SchoolPrimary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        stepLabels.forEach { (stepNum, label) ->
                            val isActive = currentStep == stepNum
                            val isCompleted = currentStep > stepNum
                            val pillColor = when {
                                isActive -> accent
                                isCompleted -> SchoolSuccess.copy(alpha = 0.14f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val textColor = when {
                                isActive -> Color.White
                                isCompleted -> SchoolSuccess
                                else -> SchoolMuted
                            }
                            val displayText = when {
                                stepNum == 1 && isCompleted -> "✓ $selectedYear"
                                stepNum == 2 && isCompleted -> "✓ ${selectedSemester}ኛ"
                                stepNum == 3 && isCompleted -> "✓ ${selectedGrade}ኛ"
                                stepNum == 4 && isCompleted -> "✓ $selectedSection"
                                stepNum == 5 && isCompleted -> "✓ ${activeSubjectName.take(5)}"
                                else -> label
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = isCompleted || isActive) {
                                        if (isCompleted) currentStep = stepNum
                                    }
                                    .testTag("sub_step_pill_$stepNum"),
                                shape = RoundedCornerShape(8.dp),
                                color = pillColor,
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) accent else if (isCompleted) SchoolSuccess.copy(alpha = 0.45f) else SchoolCardBorder
                                )
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = displayText,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Active Step Wizard Content (Steps 1 -> 5 in AnimatedContent, Step 6 as LazyColumn items)
        if (currentStep in 1..5) {
            item(key = "sub_step_content") {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "subject_teacher_step"
                ) { step ->
                    when (step) {
                        // STEP 1: Academic Year (2019 - 2030)
                        1 -> {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sub_step_1_year_card"),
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
                                    Text(
                                        text = lang.pick(
                                            "ደረጃ 1፦ እባክዎ የሚፈልጉትን ዓመተ ምህረት ይምረጡ (2019 – 2030)",
                                            "Step 1: Please select the Academic Year (2019 – 2030)"
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = SchoolPrimary
                                    )
                                    Text(
                                        text = lang.pick(
                                            "ውጤት ለማስገባት እባክዎ ከታች ከ2019–2030 አንዱን ይምረጡ፦",
                                            "Please tap an academic year below to continue to Semester selection."
                                        ),
                                        fontSize = 12.sp,
                                        color = SchoolMuted
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AcademicArchiveHelper.ACADEMIC_YEARS.forEach { yr ->
                                            val yearCount = publishedSheets.count { it.academicYear == yr }
                                            Surface(
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        selectedYear = yr
                                                        currentStep = 2
                                                    }
                                                    .testTag("sub_year_chip_$yr"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, SchoolCardBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = yr,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 14.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (yearCount > 0) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = SchoolPrimary.copy(alpha = 0.12f)
                                                        ) {
                                                            Text(
                                                                text = "$yearCount",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = SchoolPrimary,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 2: Semester (1st / 2nd Semester)
                        2 -> {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sub_step_2_semester_card"),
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
                                    Text(
                                        text = lang.pick(
                                            "ደረጃ 2፦ እባክዎ የትምህርት ወሰን (ሴሚስተር) ይምረጡ",
                                            "Step 2: Please select the Semester"
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = SchoolPrimary
                                    )
                                    Text(
                                        text = lang.pick(
                                            "ለ$selectedYear ዓ.ም እባክዎ 1ኛ ሴሚስተር ወይም 2ኛ ሴሚስተር ከታች ይምረጡ፦",
                                            "For $selectedYear, please choose 1st Semester or 2nd Semester below:"
                                        ),
                                        fontSize = 12.sp,
                                        color = SchoolMuted
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AcademicArchiveHelper.SEMESTERS.forEach { sem ->
                                            val semCount = publishedSheets.count {
                                                it.academicYear == selectedYear &&
                                                    AcademicArchiveHelper.normalizeSemester(it.semester) == sem
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 56.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        selectedSemester = sem
                                                        currentStep = 3
                                                    }
                                                    .testTag("sub_semester_chip_$sem"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, SchoolCardBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = lang.pick(
                                                            AcademicArchiveHelper.semesterLabel(sem, amharic = true),
                                                            AcademicArchiveHelper.semesterLabel(sem, amharic = false)
                                                        ),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (semCount > 0) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = SchoolPrimary.copy(alpha = 0.12f)
                                                        ) {
                                                            Text(
                                                                text = "$semCount",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = SchoolPrimary,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 3: Grade (9 - 12)
                        3 -> {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sub_step_3_grade_card"),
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
                                    Text(
                                        text = lang.pick(
                                            "ደረጃ 3፦ እባክዎ ክፍልዎን ይምረጡ (Grade 9 – 12)",
                                            "Step 3: Please select your Grade (9 – 12)"
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = SchoolPrimary
                                    )
                                    Text(
                                        text = lang.pick(
                                            "ለ$selectedYear ዓ.ም • $semLabel እባክዎ የሚያስተምሩትን ክፍል ከታች ይምረጡ፦",
                                            "For $selectedYear ($semLabel), please choose your class grade below:"
                                        ),
                                        fontSize = 12.sp,
                                        color = SchoolMuted
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TeacherAuthHelper.GRADES.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                pair.forEach { g ->
                                                    val count = publishedSheets.count {
                                                        it.academicYear == selectedYear &&
                                                            AcademicArchiveHelper.normalizeSemester(it.semester) == selectedSemester &&
                                                            it.grade == g
                                                    }
                                                    Surface(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .defaultMinSize(minHeight = 56.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable {
                                                                selectedGrade = g
                                                                val nextSecs = TeacherAuthHelper.sectionsForGrade(
                                                                    g,
                                                                    dynamicSectionsByGrade[g].orEmpty()
                                                                )
                                                                if (selectedSection !in nextSecs && nextSecs.isNotEmpty()) {
                                                                    selectedSection = nextSecs.first()
                                                                }
                                                                currentStep = 4
                                                            }
                                                            .testTag("sub_grade_chip_$g"),
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                                        border = BorderStroke(1.dp, SchoolCardBorder)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                text = "${g}ኛ ክፍል (Grade $g)",
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 14.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            if (count > 0) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(6.dp),
                                                                    color = SchoolPrimary.copy(alpha = 0.12f)
                                                                ) {
                                                                    Text(
                                                                        text = "$count",
                                                                        fontSize = 10.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = SchoolPrimary,
                                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                    )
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
                        }

                        // STEP 4: Section (A - I)
                        4 -> {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sub_step_4_section_card"),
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
                                    Text(
                                        text = lang.pick(
                                            "ደረጃ 4፦ እባክዎ የሚፈልጉትን ሴክሽን ይምረጡ",
                                            "Step 4: Please select the Section"
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = SchoolPrimary
                                    )
                                    Text(
                                        text = lang.pick(
                                            "ለ${selectedGrade}ኛ ክፍል ($selectedYear ዓ.ም • $semLabel) እባክዎ ሴክሽንዎን ከታች ይምረጡ፦",
                                            "For Grade $selectedGrade ($selectedYear • $semLabel), please select your section below:"
                                        ),
                                        fontSize = 12.sp,
                                        color = SchoolMuted
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        sections.forEach { sec ->
                                            val count = publishedSheets.count {
                                                it.academicYear == selectedYear &&
                                                    AcademicArchiveHelper.normalizeSemester(it.semester) == selectedSemester &&
                                                    it.grade == selectedGrade &&
                                                    it.section == sec
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 68.dp, minHeight = 50.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        selectedSection = sec
                                                        currentStep = 5
                                                    }
                                                    .testTag("sub_section_chip_$sec"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, SchoolCardBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "${selectedGrade}$sec",
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 15.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (count > 0) {
                                                        Icon(
                                                            imageVector = Icons.Default.CheckCircle,
                                                            contentDescription = null,
                                                            tint = SchoolPrimary,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 5: Subject Selection
                        else -> {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sub_step_5_subject_card"),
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
                                    Text(
                                        text = lang.pick(
                                            "ደረጃ 5፦ እባክዎ የትምህርት ዓይነትዎን ይምረጡ",
                                            "Step 5: Please select your Subject"
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = SchoolPrimary
                                    )
                                    Text(
                                        text = lang.pick(
                                            "ለ$selectedYear ($semLabel) • ${selectedGrade}ኛ-$selectedSection እባክዎ የሚያስተምሩትን የትምህርት ዓይነት ከታች ይምረጡ ወይም ይጻፉ፦",
                                            "For $selectedYear ($semLabel) Grade $selectedGrade-$selectedSection, please choose or enter your subject:"
                                        ),
                                        fontSize = 12.sp,
                                        color = SchoolMuted
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AcademicArchiveHelper.DEFAULT_SUBJECTS.forEach { sub ->
                                            val alreadyPublished = publishedSheets.any {
                                                it.academicYear == selectedYear &&
                                                    AcademicArchiveHelper.normalizeSemester(it.semester) == selectedSemester &&
                                                    it.grade == selectedGrade &&
                                                    it.section == selectedSection &&
                                                    it.subjectName.equals(sub, ignoreCase = true)
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        showCustomSubjectInput = false
                                                        selectedSubject = sub
                                                        currentStep = 6
                                                    }
                                                    .testTag("sub_subject_chip_$sub"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, SchoolCardBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Text(
                                                        text = if (alreadyPublished) "$sub 🔒" else sub,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        Surface(
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { showCustomSubjectInput = true }
                                                .testTag("sub_subject_custom_chip"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (showCustomSubjectInput) Color(0xFFD97706) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                1.dp,
                                                if (showCustomSubjectInput) Color(0xFFD97706) else SchoolCardBorder
                                            )
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = lang.pick("✏️ ሌላ ትምህርት ጻፍ", "✏️ Custom Subject"),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (showCustomSubjectInput) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    if (showCustomSubjectInput) {
                                        OutlinedTextField(
                                            value = customSubjectInput,
                                            onValueChange = { customSubjectInput = it },
                                            label = { Text(lang.pick("የትምህርት ዓይነት ስም ይጻፉ", "Enter Subject Name")) },
                                            placeholder = { Text("ምሳሌ፦ Logic / Civics / Drawing") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("sub_custom_subject_input")
                                        )
                                        Button(
                                            onClick = { currentStep = 6 },
                                            enabled = customSubjectInput.isNotBlank(),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("sub_custom_subject_next_btn")
                                        ) {
                                            Text(
                                                text = lang.pick("ወደ ሰንጠረዥ ቀጥል", "Continue to Sheet"),
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // STEP 6: Clean Launch Card -> Opens Full-Screen Zoomable/Rotatable Spreadsheet
            item(key = "sub_step_6_launcher") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sub_step_6_sheet_container"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (isLocked) Color(0xFFD97706) else accent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = lang.pick(
                                "📋 ደረጃ 6፦ $selectedYear ($semLabel) • ${selectedGrade}ኛ-$selectedSection • $activeSubjectName",
                                "📋 Step 6: $selectedYear ($semLabel) • Grade $selectedGrade-$selectedSection • $activeSubjectName"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = SchoolPrimary
                        )

                        if (isLocked) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFEF3C7),
                                border = BorderStroke(1.dp, Color(0xFFD97706)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sub_sheet_locked_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFB45309))
                                    Text(
                                        text = lang.pick(
                                            "🔒 ውጤቱ ለት/ቤት አስተዳዳሪ ተልኳል። ከዚህ በኋላ ማስተካከል አይቻልም (አስተዳዳሪው ብቻ መሰረዝ ይችላል)።",
                                            "🔒 Published & Locked. Only School Admin can delete archived records."
                                        ),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF92400E)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = lang.pick(
                                    "ሰንጠረዡ ከ1 እስከ 5 ተማሪዎች ተዘጋጅቷል (${rowsState.size} ረድፎች)። ወደ ሙሉ ሰንጠረዥ ገብተው 'ተማሪ ጨምር' እያሉ፣ ስክሪኑን እያዞሩና ዞም እያደረጉ ውጤቱን መሙላት ይችላሉ።",
                                    "Ready with ${rowsState.size} rows. Open Full-Screen Sheet to add rows, rotate screen, zoom, and enter scores comfortably."
                                ),
                                fontSize = 12.sp,
                                color = SchoolMuted,
                                lineHeight = 17.sp
                            )
                        }

                        if (!isLocked && classStudents.isNotEmpty()) {
                            OutlinedButton(
                                onClick = importRosterIntoRows,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("sub_import_roster_btn")
                            ) {
                                Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = lang.pick(
                                        "ከተማሪዎች ዝርዝር አስገባ (${classStudents.size})",
                                        "Import Class Roster (${classStudents.size})"
                                    ),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Button(
                            onClick = { isFullScreenTable = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("sub_enter_table_btn")
                        ) {
                            Icon(Icons.Default.TableRows, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isLocked) {
                                    lang.pick("📊 ሙሉ ሰንጠረዥ እይ (Full Screen)", "📊 Open Full-Screen Sheet")
                                } else {
                                    lang.pick("📊 ወደ ሰንጠረዥ ግባ (በሰንጠረዥ ስራ)", "📊 Open Full-Screen Sheet")
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        if (!isLocked) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onSaveDraft(
                                            selectedYear,
                                            selectedSemester,
                                            selectedGrade,
                                            selectedSection,
                                            activeSubjectName,
                                            rowsState.toList()
                                        )
                                    },
                                    enabled = !isCloudBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sub_save_draft_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(lang.pick("💾 ረቂቅ አስቀምጥ", "Save Draft"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = { showPublishConfirm = true },
                                    enabled = !isCloudBusy,
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .height(48.dp)
                                        .testTag("sub_publish_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SchoolSuccess)
                                ) {
                                    if (isCloudBusy) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                        Spacer(modifier = Modifier.width(6.dp))
                                    } else {
                                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(lang.pick("🚀 ፐብሊሽ / ፖስት", "Publish & Lock"), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Teacher's Published History List (shown cleanly on Step 1 for 1-tap inspect)
        if (currentStep == 1 && publishedSheets.isNotEmpty()) {
            item(key = "sub_history_header") {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = lang.pick(
                        "🗂️ ወደ አስተዳዳሪ የላኳቸው ቋሚ ፋይሎች (${publishedSheets.size})፦",
                        "🗂️ Your Published Archive Sheets (${publishedSheets.size}):"
                    ),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = SchoolPrimary
                )
            }
            items(publishedSheets, key = { it.id }) { sheet ->
                val count = remember(sheet.rowsJson) {
                    AcademicArchiveHelper.deserializeSubjectRows(sheet.rowsJson).size
                }
                val sheetSemLabel = lang.pick(
                    AcademicArchiveHelper.semesterLabel(sheet.semester, amharic = true),
                    AcademicArchiveHelper.semesterLabel(sheet.semester, amharic = false)
                )
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedYear = sheet.academicYear
                            selectedSemester = AcademicArchiveHelper.normalizeSemester(sheet.semester)
                            selectedGrade = sheet.grade
                            selectedSection = sheet.section
                            if (sheet.subjectName in AcademicArchiveHelper.DEFAULT_SUBJECTS) {
                                showCustomSubjectInput = false
                                selectedSubject = sheet.subjectName
                            } else {
                                showCustomSubjectInput = true
                                customSubjectInput = sheet.subjectName
                            }
                            currentStep = 6
                        },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🔒 ${sheet.academicYear} ($sheetSemLabel) • ${sheet.grade}ኛ-${sheet.section} • ${sheet.subjectName}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = SchoolPrimary
                            )
                            Text(
                                text = "$count ተማሪዎች • ተመዝግቦ ተቆልፏል",
                                fontSize = 11.sp,
                                color = SchoolMuted
                            )
                        }
                        Text(
                            text = "እይ →",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
            }
        }
    }
        }
    }

    if (showPublishConfirm) {
        AlertDialog(
            onDismissRequest = { showPublishConfirm = false },
            title = {
                Text(
                    text = lang.pick("🚀 ወደ ት/ቤት አስተዳዳሪ ቋሚ መዝገብ ይላክ?", "🚀 Publish to School Admin Archive?"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = lang.pick(
                        "የ$selectedYear ዓ.ም • $semLabel • ${selectedGrade}ኛ-$selectedSection • $activeSubjectName ውጤት በመምህር '${teacher.teacherName}' ስም ወደ ቋሚ መዝገብ ይላካል።\n\n⚠️ አንዴ ከላኩት በኋላ እርስዎ መቀየርም ሆነ መሰረዝ አይችሉም (አስተዳዳሪው ብቻ መሰረዝ ይችላል)።",
                        "This will permanently publish $selectedYear ($semLabel) Grade $selectedGrade-$selectedSection ($activeSubjectName) under ${teacher.teacherName} and lock further edits."
                    ),
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPublishConfirm = false
                        onPublishSheet(
                            selectedYear,
                            selectedSemester,
                            selectedGrade,
                            selectedSection,
                            activeSubjectName,
                            rowsState.toList()
                        ) {}
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolSuccess),
                    modifier = Modifier.testTag("sub_confirm_publish_dialog_btn")
                ) {
                    Text(lang.pick("አዎ ፖስት አድርግ", "Yes, Publish"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPublishConfirm = false }) {
                    Text(lang.pick("ይቅር", "Cancel"))
                }
            }
        )
    }
}
