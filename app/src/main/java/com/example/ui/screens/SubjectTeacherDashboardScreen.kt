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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.EditNote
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
import com.example.data.local.AcademicArchiveHelper
import com.example.data.local.SubjectStudentRow
import com.example.data.local.TeacherAuthHelper
import com.example.data.model.SubjectGradeSheetEntity
import com.example.data.model.SubjectTeacherEntity
import com.example.ui.components.SubjectGradeSpreadsheetTable
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolError
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.ui.theme.SchoolSuccess

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectTeacherDashboardScreen(
    teacher: SubjectTeacherEntity,
    teacherSheets: List<SubjectGradeSheetEntity>,
    dynamicSectionsByGrade: Map<String, List<String>> = emptyMap(),
    isCloudBusy: Boolean = false,
    onSaveDraft: (
        academicYear: String,
        grade: String,
        section: String,
        subjectName: String,
        rows: List<SubjectStudentRow>
    ) -> Unit,
    onPublishSheet: (
        academicYear: String,
        grade: String,
        section: String,
        subjectName: String,
        rows: List<SubjectStudentRow>,
        onPublished: () -> Unit
    ) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isDark = LocalIsDarkTheme.current
    val accent = Color(0xFF0284C7)

    // Step 1 = Year (2019..2030), 2 = Grade (9..12), 3 = Section (A..I), 4 = Subject, 5 = Spreadsheet
    var currentStep by remember { mutableIntStateOf(1) }

    var selectedYear by remember { mutableStateOf("2019") }
    var selectedGrade by remember { mutableStateOf("9") }
    val sections = remember(selectedGrade, dynamicSectionsByGrade) {
        TeacherAuthHelper.sectionsForGrade(selectedGrade, dynamicSectionsByGrade[selectedGrade].orEmpty())
    }
    var selectedSection by remember { mutableStateOf("A") }
    if (selectedSection !in sections && sections.isNotEmpty()) {
        selectedSection = sections.first()
    }

    var selectedSubject by remember { mutableStateOf("Physics") }
    var showCustomSubjectInput by remember { mutableStateOf(false) }
    var customSubjectInput by remember { mutableStateOf("") }

    BackHandler {
        if (currentStep > 1) {
            currentStep -= 1
        } else {
            onBack()
        }
    }

    val activeSubjectName = if (showCustomSubjectInput) customSubjectInput.trim() else selectedSubject

    val activeSheetId = remember(selectedYear, selectedGrade, selectedSection, activeSubjectName, teacher.id) {
        AcademicArchiveHelper.buildSubjectSheetId(
            academicYear = selectedYear,
            grade = selectedGrade,
            section = selectedSection,
            subjectName = activeSubjectName.ifBlank { "subject" },
            teacherId = teacher.id
        )
    }

    val existingSavedSheet = remember(teacherSheets, activeSheetId) {
        teacherSheets.firstOrNull { it.id == activeSheetId }
    }
    val isLocked = existingSavedSheet?.isLocked == true

    val rowsState = remember { mutableStateListOf<SubjectStudentRow>() }

    // Load saved rows or fresh 7 blank rows when switching Year / Grade / Section / Subject
    LaunchedEffect(activeSheetId, existingSavedSheet?.updatedAt) {
        rowsState.clear()
        if (existingSavedSheet != null) {
            val parsed = AcademicArchiveHelper.deserializeSubjectRows(existingSavedSheet.rowsJson)
            if (parsed.isNotEmpty()) {
                rowsState.addAll(parsed)
            } else {
                rowsState.addAll(AcademicArchiveHelper.createEmptySubjectRows(7))
            }
        } else {
            rowsState.addAll(AcademicArchiveHelper.createEmptySubjectRows(7))
        }
    }

    var showPublishConfirm by remember { mutableStateOf(false) }

    val publishedSheets = remember(teacherSheets) {
        teacherSheets.filter { it.isPublished }
    }

    LazyColumn(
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
                2 to lang.pick("2. ክፍል", "2. Grade"),
                3 to lang.pick("3. ሴክሽን", "3. Sec"),
                4 to lang.pick("4. ትምህርት", "4. Subj"),
                5 to lang.pick("5. ሰንጠረዥ", "5. Sheet")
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
                            text = lang.pick("ደረጃ $currentStep / 5", "Step $currentStep of 5"),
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
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                                stepNum == 2 && isCompleted -> "✓ ${selectedGrade}ኛ"
                                stepNum == 3 && isCompleted -> "✓ $selectedSection"
                                stepNum == 4 && isCompleted -> "✓ ${activeSubjectName.take(6)}"
                                else -> label
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 36.dp)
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
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = displayText,
                                        fontSize = 10.sp,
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

        // 3. Active Step Wizard Content (Steps 1 -> 4 in AnimatedContent, Step 5 as LazyColumn items)
        if (currentStep in 1..4) {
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
                                            "Please tap an academic year below to continue to Grade selection."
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

                        // STEP 2: Grade (9 - 12)
                        2 -> {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sub_step_2_grade_card"),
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
                                            "ደረጃ 2፦ እባክዎ ክፍልዎን ይምረጡ (Grade 9 – 12)",
                                            "Step 2: Please select your Grade (9 – 12)"
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = SchoolPrimary
                                    )
                                    Text(
                                        text = lang.pick(
                                            "ለ$selectedYear ዓ.ም እባክዎ የሚያስተምሩትን ክፍል ከታች ይምረጡ፦",
                                            "For $selectedYear, please choose your class grade below:"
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
                                                        it.academicYear == selectedYear && it.grade == g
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
                                                                currentStep = 3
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

                        // STEP 3: Section (A - I)
                        3 -> {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sub_step_3_section_card"),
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
                                            "ደረጃ 3፦ እባክዎ የሚፈልጉትን ሴክሽን ይምረጡ",
                                            "Step 3: Please select the Section"
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = SchoolPrimary
                                    )
                                    Text(
                                        text = lang.pick(
                                            "ለ${selectedGrade}ኛ ክፍል ($selectedYear ዓ.ም) እባክዎ ሴክሽንዎን ከታች ይምረጡ፦",
                                            "For Grade $selectedGrade ($selectedYear), please select your section below:"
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
                                                it.academicYear == selectedYear && it.grade == selectedGrade && it.section == sec
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 68.dp, minHeight = 50.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        selectedSection = sec
                                                        currentStep = 4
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

                        // STEP 4: Subject Selection
                        else -> {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sub_step_4_subject_card"),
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
                                            "ደረጃ 4፦ እባክዎ የትምህርት ዓይነትዎን ይምረጡ",
                                            "Step 4: Please select your Subject"
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = SchoolPrimary
                                    )
                                    Text(
                                        text = lang.pick(
                                            "ለ$selectedYear • ${selectedGrade}ኛ-$selectedSection እባክዎ የሚያስተምሩትን የትምህርት ዓይነት ከታች ይምረጡ ወይም ይጻፉ፦",
                                            "For $selectedYear Grade $selectedGrade-$selectedSection, please choose or enter your subject:"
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
                                                    it.grade == selectedGrade &&
                                                    it.section == selectedSection &&
                                                    it.subjectName.equals(sub, ignoreCase = true)
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 46.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        showCustomSubjectInput = false
                                                        selectedSubject = sub
                                                        currentStep = 5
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
                                                .defaultMinSize(minHeight = 46.dp)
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
                                            onClick = { currentStep = 5 },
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
            // STEP 5: Dedicated LazyColumn items for Spreadsheet Status, Table, and Actions
            item(key = "sub_step_5_status") {
                Box(modifier = Modifier.fillMaxWidth().testTag("sub_step_5_sheet_container")) {
                    if (isLocked) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sub_sheet_locked_banner"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                            border = BorderStroke(1.dp, Color(0xFFD97706))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFB45309))
                                Text(
                                    text = lang.pick(
                                        "🔒 የ$selectedYear ዓ.ም • ${selectedGrade}ኛ-$selectedSection ($activeSubjectName) ውጤት ለት/ቤት አስተዳዳሪ ተልኳል። አንዴ ከተላከ በኋላ ማስተካከልም ሆነ መሰረዝ አይቻልም (አስተዳዳሪው ብቻ መሰረዝ ይችላል)።",
                                        "🔒 Published & Locked for $selectedYear Grade $selectedGrade-$selectedSection ($activeSubjectName). Only School Admin can delete archived records."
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
                                "📋 ደረጃ 5፦ እባክዎ የተማሪዎችን ውጤት በሰንጠረዥ ያስገቡ ($selectedYear • ${selectedGrade}ኛ-$selectedSection • $activeSubjectName) — ጎን ለጎን ይሸብልሉ 👉",
                                "📋 Step 5: Please enter grades in the sheet ($selectedYear • Grade $selectedGrade-$selectedSection • $activeSubjectName) — Scroll horizontally 👉"
                            ),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = SchoolPrimary
                        )
                    }
                }
            }

            item(key = "sub_step_5_table") {
                SubjectGradeSpreadsheetTable(
                    rows = rowsState,
                    editable = !isLocked,
                    onRowChange = { idx, updated ->
                        if (idx in rowsState.indices) {
                            rowsState[idx] = AcademicArchiveHelper.recalculateSubjectRow(updated)
                        }
                    },
                    onRemoveRow = { idx ->
                        if (idx in rowsState.indices && rowsState.size > 1) {
                            rowsState.removeAt(idx)
                        }
                    }
                )
            }

            if (!isLocked) {
                item(key = "sub_step_5_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    rowsState.add(SubjectStudentRow(rowNo = rowsState.size + 1))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sub_add_student_row_btn"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(lang.pick("➕ ተማሪ ጨምር", "+ Add Row"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    val target = 70
                                    if (rowsState.size < target) {
                                        val start = rowsState.size + 1
                                        for (i in start..target) {
                                            rowsState.add(SubjectStudentRow(rowNo = i))
                                        }
                                    }
                                },
                                enabled = rowsState.size < 70,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sub_fill_70_rows_btn"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.TableRows, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (rowsState.size >= 70) "70/70 ረድፍ" else "1–70 ረድፍ አዘጋጅ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onSaveDraft(
                                        selectedYear,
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
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedYear = sheet.academicYear
                            selectedGrade = sheet.grade
                            selectedSection = sheet.section
                            if (sheet.subjectName in AcademicArchiveHelper.DEFAULT_SUBJECTS) {
                                showCustomSubjectInput = false
                                selectedSubject = sheet.subjectName
                            } else {
                                showCustomSubjectInput = true
                                customSubjectInput = sheet.subjectName
                            }
                            currentStep = 5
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
                                text = "🔒 ${sheet.academicYear} • ${sheet.grade}ኛ-${sheet.section} • ${sheet.subjectName}",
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
                        "የ$selectedYear ዓ.ም • ${selectedGrade}ኛ-$selectedSection • $activeSubjectName ውጤት በመምህር '${teacher.teacherName}' ስም ወደ ቋሚ መዝገብ ይላካል።\n\n⚠️ አንዴ ከላኩት በኋላ እርስዎ መቀየርም ሆነ መሰረዝ አይችሉም (አስተዳዳሪው ብቻ መሰረዝ ይችላል)።",
                        "This will permanently publish $selectedYear Grade $selectedGrade-$selectedSection ($activeSubjectName) under ${teacher.teacherName} and lock further edits."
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
