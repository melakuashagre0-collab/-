package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.local.TeacherAuthHelper
import com.example.data.model.HomeroomArchiveSheetEntity
import com.example.data.model.SubjectGradeSheetEntity
import com.example.data.model.SubjectTeacherEntity
import com.example.ui.components.HomeroomArchiveSpreadsheetTable
import com.example.ui.components.SubjectGradeSpreadsheetTable
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolError
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.ui.theme.SchoolSuccess

@Composable
fun AdminSubjectTeachersContent(
    subjectTeachers: List<SubjectTeacherEntity>,
    onSaveTeacher: (existingId: String?, name: String, code: String, onDone: () -> Unit) -> Unit,
    onDeleteTeacher: (SubjectTeacherEntity) -> Unit
) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var codeInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var teacherToDelete by remember { mutableStateOf<SubjectTeacherEntity?>(null) }

    val filteredTeachers = remember(subjectTeachers, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) subjectTeachers
        else subjectTeachers.filter {
            it.teacherName.contains(q, ignoreCase = true) ||
                it.accessCode.contains(q, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_subject_teachers_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "👨‍🏫 ለትምህርት ቤቱ ውጤት ማስገቢያ (የመምህራን ስም እና ኮድ)",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = Color(0xFF0284C7)
        )

        Text(
            text = "ወደ 200 የሚጠጉ የትምህርት ዓይነት መምህራንን ስም እና የሚስጥር ኮድ እዚህ ይመዝግቡ። መምህራን በዚህ ኮድ ገብተው ውጤት ለአስተዳዳሪው በቋሚነት ይልካሉ።",
            fontSize = 12.sp,
            color = SchoolMuted,
            lineHeight = 17.sp
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, SchoolCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (editingId == null) "➕ አዲስ መምህር ጨምር (Add Subject Teacher)" else "✏️ መምህሩን አስተካክል",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = SchoolPrimary
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("የመምህሩ ሙሉ ስም (Teacher Name)") },
                    placeholder = { Text("ምሳሌ፦ መምህር አበበ ከበደ") },
                    leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_sub_teacher_name_input")
                )

                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.uppercase() },
                    label = { Text("የመምህሩ ኮድ (Secret Code)") },
                    placeholder = { Text("ምሳሌ፦ TCH101") },
                    leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_sub_teacher_code_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onSaveTeacher(editingId, nameInput, codeInput) {
                                editingId = null
                                nameInput = ""
                                codeInput = ""
                            }
                        },
                        enabled = nameInput.isNotBlank() && codeInput.trim().length >= 3,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_sub_teacher_save_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolSuccess)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (editingId == null) "💾 ሴቭ አድርግ (Save & Sync)" else "💾 ለውጡን አስቀምጥ",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (editingId != null) {
                        OutlinedButton(
                            onClick = {
                                editingId = null
                                nameInput = ""
                                codeInput = ""
                            },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("ይቅር")
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("መምህር በስም ወይም በኮድ ይፈልጉ (${subjectTeachers.size})...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SchoolMuted) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_sub_teacher_search_input")
        )

        if (filteredTeachers.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SchoolCardBorder)
            ) {
                Text(
                    text = if (subjectTeachers.isEmpty()) {
                        "እስካሁን የተመዘገበ መምህር የለም። ከላይ ስምና ኮድ ጽፈው 'ሴቭ አድርግ' ይጫኑ።"
                    } else {
                        "የፈለጉት መምህር አልተገኘም።"
                    },
                    fontSize = 13.sp,
                    color = SchoolMuted,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filteredTeachers.forEach { teacher ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_sub_teacher_card_${teacher.accessCode}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = teacher.teacherName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFE0F2FE),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(
                                    text = "🔑 ${teacher.accessCode}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0369A1),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row {
                            IconButton(
                                onClick = {
                                    editingId = teacher.id
                                    nameInput = teacher.teacherName
                                    codeInput = teacher.accessCode
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = SchoolPrimary)
                            }
                            IconButton(
                                onClick = { teacherToDelete = teacher }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = SchoolError)
                            }
                        }
                    }
                }
            }
        }
    }

    teacherToDelete?.let { t ->
        AlertDialog(
            onDismissRequest = { teacherToDelete = null },
            title = { Text("መምህሩን መሰረዝ ይፈልጋሉ?", fontWeight = FontWeight.Bold, color = SchoolError) },
            text = { Text("'${t.teacherName}' (${t.accessCode}) ከመምህራን ዝርዝር ይሰረዝ? ከሰረዙት በዚህ ኮድ መግባት አይችልም (ቀድሞ የላከው ቋሚ ውጤት ግን አይጠፋም)።") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTeacher(t)
                        teacherToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolError)
                ) {
                    Text("አዎ ሰርዝ")
                }
            },
            dismissButton = {
                TextButton(onClick = { teacherToDelete = null }) {
                    Text("ይቅር")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAcademicArchiveContent(
    subjectSheets: List<SubjectGradeSheetEntity>,
    homeroomSheets: List<HomeroomArchiveSheetEntity>,
    dynamicSectionsByGrade: Map<String, List<String>> = emptyMap(),
    onOpenFullScreenSubject: (SubjectGradeSheetEntity) -> Unit = {},
    onOpenFullScreenHomeroom: (HomeroomArchiveSheetEntity) -> Unit = {},
    onDeleteSubjectSheet: (SubjectGradeSheetEntity) -> Unit,
    onDeleteHomeroomSheet: (HomeroomArchiveSheetEntity) -> Unit
) {
    // Step 1 = Year (2019..2030), 2 = Semester (1/2), 3 = Grade (9..12), 4 = Section (A..I), 5 = Archived Files
    var archiveStep by rememberSaveable { mutableIntStateOf(1) }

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

    // 0 = Subject Teachers (መምህራን የለቀቁት), 1 = Homeroom Teachers (ስም ጠሪ የለቀቁት)
    var sourceTab by rememberSaveable { mutableIntStateOf(0) }
    var expandedSubjectSheetId by rememberSaveable { mutableStateOf<String?>(null) }

    var subjectSheetToDelete by remember { mutableStateOf<SubjectGradeSheetEntity?>(null) }
    var homeroomSheetToDelete by remember { mutableStateOf<HomeroomArchiveSheetEntity?>(null) }

    val availableYears = remember(subjectSheets, homeroomSheets) {
        val set = linkedSetOf<String>()
        set.addAll(AcademicArchiveHelper.ACADEMIC_YEARS)
        subjectSheets.filter { it.isPublished }.forEach { set.add(it.academicYear) }
        homeroomSheets.filter { it.isPublished }.forEach { set.add(it.academicYear) }
        set.toList()
    }

    val yearCounts = remember(subjectSheets, homeroomSheets, availableYears) {
        availableYears.associateWith { yr ->
            subjectSheets.count { it.isPublished && it.academicYear == yr } +
                homeroomSheets.count { it.isPublished && it.academicYear == yr }
        }
    }

    val filteredSubjectSheets = remember(subjectSheets, selectedYear, selectedSemester, selectedGrade, selectedSection) {
        subjectSheets.filter {
            it.isPublished &&
                it.academicYear == selectedYear &&
                AcademicArchiveHelper.normalizeSemester(it.semester) == selectedSemester &&
                it.grade.trim() == selectedGrade &&
                it.section.trim().uppercase() == selectedSection
        }
    }

    val filteredHomeroomSheet = remember(homeroomSheets, selectedYear, selectedSemester, selectedGrade, selectedSection) {
        homeroomSheets.firstOrNull {
            it.isPublished &&
                it.academicYear == selectedYear &&
                AcademicArchiveHelper.normalizeSemester(it.semester) == selectedSemester &&
                it.grade.trim() == selectedGrade &&
                it.section.trim().uppercase() == selectedSection
        }
    }

    val semLabel = AcademicArchiveHelper.semesterLabel(selectedSemester)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_academic_archive_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "🗂️ የትምህርት ቤት የተማሪዎች መረጃ እና ውጤት ፋይል",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = Color(0xFF7C3AED)
        )
        Text(
            text = "የተማሪዎችን ዝርዝር ቢቀይሩ ወይም አፑ Update ቢደረግም በየዓመተ ምህረቱ እና በየሴሚስተሩ የተላኩ ፋይሎች በቋሚነት እዚህ ይቀመጣሉ።",
            fontSize = 12.sp,
            color = SchoolMuted,
            lineHeight = 17.sp
        )

        // Step-by-Step Progress Bar & Breadcrumb
        val stepLabels = listOf(
            1 to "1. ዓ.ም",
            2 to "2. ወሰን",
            3 to "3. ክፍል",
            4 to "4. ሴክሽን",
            5 to "5. ፋይሎች"
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("archive_step_progress_bar"),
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
                        text = "ደረጃ $archiveStep / 5",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = Color(0xFF7C3AED)
                    )
                    if (archiveStep > 1) {
                        TextButton(
                            onClick = {
                                archiveStep -= 1
                                expandedSubjectSheetId = null
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("archive_step_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "ተመለስ",
                                modifier = Modifier.size(15.dp),
                                tint = SchoolPrimary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ወደ ቀድሞው ተመለስ",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SchoolPrimary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    stepLabels.forEach { (stepNum, label) ->
                        val isActive = archiveStep == stepNum
                        val isCompleted = archiveStep > stepNum
                        val displayText = when {
                            stepNum == 1 && isCompleted -> "✓ $selectedYear"
                            stepNum == 2 && isCompleted -> "✓ ${selectedSemester}ኛ"
                            stepNum == 3 && isCompleted -> "✓ ${selectedGrade}ኛ"
                            stepNum == 4 && isCompleted -> "✓ $selectedSection"
                            else -> label
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = isCompleted) {
                                    archiveStep = stepNum
                                    expandedSubjectSheetId = null
                                }
                                .testTag("archive_step_pill_$stepNum"),
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                isActive -> Color(0xFF7C3AED)
                                isCompleted -> SchoolSuccess.copy(alpha = 0.14f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isActive -> Color(0xFF7C3AED)
                                    isCompleted -> SchoolSuccess.copy(alpha = 0.45f)
                                    else -> SchoolCardBorder
                                }
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = displayText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isActive -> Color.White
                                        isCompleted -> SchoolSuccess
                                        else -> SchoolMuted
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = archiveStep,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "admin_archive_step"
        ) { step ->
            when (step) {
                // Step 1: Select Academic Year (2019..2030)
                1 -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("archive_step_1_year_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SchoolCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "ደረጃ 1፦ እባክዎ ማየት የሚፈልጉትን ዓመተ ምህረት ይምረጡ (2019 – 2030)",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = SchoolPrimary
                            )
                            Text(
                                text = "የተማሪዎችን ቋሚ መረጃ ለማየት እባክዎ ከታች ከ2019–2030 አንዱን ይምረጡ፦",
                                fontSize = 12.sp,
                                color = SchoolMuted
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableYears.forEach { yr ->
                                    val count = yearCounts[yr] ?: 0
                                    Surface(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 88.dp, minHeight = 46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                selectedYear = yr
                                                expandedSubjectSheetId = null
                                                archiveStep = 2
                                            }
                                            .testTag("archive_year_chip_$yr"),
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
                                                text = yr,
                                                fontWeight = FontWeight.ExtraBold,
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

                // Step 2: Select Semester (1st / 2nd Semester)
                2 -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("archive_step_2_semester_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SchoolCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "ደረጃ 2፦ እባክዎ የትምህርት ወሰን (ሴሚስተር) ይምረጡ",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = SchoolPrimary
                            )
                            Text(
                                text = "ለ$selectedYear ዓ.ም እባክዎ 1ኛ ሴሚስተር ወይም 2ኛ ሴሚስተር ከታች ይምረጡ፦",
                                fontSize = 12.sp,
                                color = SchoolMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AcademicArchiveHelper.SEMESTERS.forEach { sem ->
                                    val semCount = subjectSheets.count {
                                        it.isPublished &&
                                            it.academicYear == selectedYear &&
                                            AcademicArchiveHelper.normalizeSemester(it.semester) == sem
                                    } + homeroomSheets.count {
                                        it.isPublished &&
                                            it.academicYear == selectedYear &&
                                            AcademicArchiveHelper.normalizeSemester(it.semester) == sem
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                selectedSemester = sem
                                                expandedSubjectSheetId = null
                                                archiveStep = 3
                                            }
                                            .testTag("archive_semester_chip_$sem"),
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
                                                text = AcademicArchiveHelper.semesterLabel(sem),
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

                // Step 3: Select Grade (9 - 12)
                3 -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("archive_step_3_grade_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SchoolCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "ደረጃ 3፦ እባክዎ ማየት የሚፈልጉትን ክፍል ይምረጡ (Grade 9 – 12)",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = SchoolPrimary
                            )
                            Text(
                                text = "ለ$selectedYear ዓ.ም • $semLabel እባክዎ ማየት የሚፈልጉትን ክፍል ከታች ይምረጡ፦",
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
                                            val gradeCount = subjectSheets.count {
                                                it.isPublished &&
                                                    it.academicYear == selectedYear &&
                                                    AcademicArchiveHelper.normalizeSemester(it.semester) == selectedSemester &&
                                                    it.grade.trim() == g
                                            } + homeroomSheets.count {
                                                it.isPublished &&
                                                    it.academicYear == selectedYear &&
                                                    AcademicArchiveHelper.normalizeSemester(it.semester) == selectedSemester &&
                                                    it.grade.trim() == g
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 54.dp)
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
                                                        expandedSubjectSheetId = null
                                                        archiveStep = 4
                                                    }
                                                    .testTag("archive_grade_chip_$g"),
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
                                                        text = "${g}ኛ ክፍል",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (gradeCount > 0) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = SchoolPrimary.copy(alpha = 0.12f)
                                                        ) {
                                                            Text(
                                                                text = "$gradeCount",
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

                // Step 4: Select Section (A - I)
                4 -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("archive_step_4_section_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, SchoolCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "ደረጃ 4፦ እባክዎ ማየት የሚፈልጉትን ሴክሽን ይምረጡ",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = SchoolPrimary
                            )
                            Text(
                                text = "ለ$selectedYear ($semLabel) • ${selectedGrade}ኛ ክፍል እባክዎ የሚፈልጉትን ሴክሽን ከታች ይምረጡ፦",
                                fontSize = 12.sp,
                                color = SchoolMuted
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                sections.forEach { sec ->
                                    val subCount = subjectSheets.count {
                                        it.isPublished &&
                                            it.academicYear == selectedYear &&
                                            AcademicArchiveHelper.normalizeSemester(it.semester) == selectedSemester &&
                                            it.grade == selectedGrade &&
                                            it.section == sec
                                    }
                                    val hasHr = homeroomSheets.any {
                                        it.isPublished &&
                                            it.academicYear == selectedYear &&
                                            AcademicArchiveHelper.normalizeSemester(it.semester) == selectedSemester &&
                                            it.grade == selectedGrade &&
                                            it.section == sec
                                    }
                                    val totalSecFiles = subCount + if (hasHr) 1 else 0
                                    Surface(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                selectedSection = sec
                                                expandedSubjectSheetId = null
                                                archiveStep = 5
                                            }
                                            .testTag("archive_section_chip_$sec"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, SchoolCardBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = "${selectedGrade}$sec",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (totalSecFiles > 0) {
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

                // Step 5: Two Archive Tabs (Subject Teachers vs Homeroom Teachers) + Sheets
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("archive_step_5_files_container"),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "📁 ደረጃ 5፦ $selectedYear ዓ.ም • $semLabel • ${selectedGrade}ኛ-$selectedSection የተማሪዎች ፋይል",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = SchoolPrimary
                        )
                        Text(
                            text = "እባክዎ ከታች የመምህራንን ወይም የስም ጠሪዎችን ፋይል መርጠው ይመልከቱ፦",
                            fontSize = 12.sp,
                            color = SchoolMuted
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { sourceTab = 0 }
                                    .testTag("archive_tab_subject_teachers"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (sourceTab == 0) Color(0xFF0284C7) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (sourceTab == 0) Color(0xFF0284C7) else SchoolCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MenuBook,
                                        contentDescription = null,
                                        tint = if (sourceTab == 0) Color.White else Color(0xFF0284C7),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "መምህራን የለቀቁት (${filteredSubjectSheets.size})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sourceTab == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    .clickable { sourceTab = 1 }
                                    .testTag("archive_tab_homeroom_teachers"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (sourceTab == 1) Color(0xFF059669) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (sourceTab == 1) Color(0xFF059669) else SchoolCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AssignmentInd,
                                        contentDescription = null,
                                        tint = if (sourceTab == 1) Color.White else Color(0xFF059669),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "ስም ጠሪ የለቀቁት (${if (filteredHomeroomSheet != null) 1 else 0})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sourceTab == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (sourceTab == 0) {
                            if (filteredSubjectSheets.isEmpty()) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, SchoolCardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = SchoolMuted)
                                        Text(
                                            text = "ለ$selectedYear ዓ.ም • $semLabel • ${selectedGrade}ኛ-$selectedSection እስካሁን በመምህራን የተለቀቀ ውጤት የለም።",
                                            fontSize = 12.sp,
                                            color = SchoolMuted
                                        )
                                    }
                                }
                            } else {
                                filteredSubjectSheets.forEach { sheet ->
                                    val parsedRows = remember(sheet.rowsJson) {
                                        AcademicArchiveHelper.deserializeSubjectRows(sheet.rowsJson)
                                    }
                                    val isExpanded = expandedSubjectSheetId == sheet.id
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("archive_subject_card_${sheet.subjectName}"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, if (isExpanded) Color(0xFF0284C7) else SchoolCardBorder)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        expandedSubjectSheetId = if (isExpanded) null else sheet.id
                                                    },
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "📘 ${sheet.subjectName}",
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 15.sp,
                                                        color = Color(0xFF0284C7)
                                                    )
                                                    Text(
                                                        text = "👨‍🏫 መምህር፦ ${sheet.teacherName} (${sheet.teacherCode}) • ${parsedRows.size} ተማሪዎች",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    TextButton(
                                                        onClick = {
                                                            expandedSubjectSheetId = if (isExpanded) null else sheet.id
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                                    ) {
                                                        Text(
                                                            text = if (isExpanded) "ደብቅ ▲" else "ሰንጠረዥ እይ ▼",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { subjectSheetToDelete = sheet },
                                                        modifier = Modifier.testTag("archive_delete_subject_btn_${sheet.subjectName}")
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = "Delete Sheet", tint = SchoolError)
                                                    }
                                                }
                                            }

                                            Button(
                                                onClick = { onOpenFullScreenSubject(sheet) },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(44.dp)
                                                    .testTag("archive_fullscreen_subject_btn_${sheet.subjectName}")
                                            ) {
                                                Icon(Icons.Default.TableRows, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("📊 በሙሉ ስክሪን እይ (Zoom / Rotate)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }

                                            if (isExpanded) {
                                                SubjectGradeSpreadsheetTable(
                                                    rows = parsedRows,
                                                    editable = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            val hrSheet = filteredHomeroomSheet
                            if (hrSheet == null) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, SchoolCardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = SchoolMuted)
                                        Text(
                                            text = "ለ$selectedYear ዓ.ም • $semLabel • ${selectedGrade}ኛ-$selectedSection እስካሁን በስም ጠሪ የተላከ ማጠቃለያ የለም።",
                                            fontSize = 12.sp,
                                            color = SchoolMuted
                                        )
                                    }
                                }
                            } else {
                                val subjects = remember(hrSheet.subjectsJson) {
                                    AcademicArchiveHelper.deserializeSubjects(hrSheet.subjectsJson)
                                }
                                val rows = remember(hrSheet.rowsJson) {
                                    AcademicArchiveHelper.deserializeHomeroomRows(hrSheet.rowsJson)
                                }
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("archive_homeroom_card"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, Color(0xFF059669))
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
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "👩‍🏫 የስም ጠሪ ማጠቃለያ (${hrSheet.academicYear} • ${AcademicArchiveHelper.semesterLabel(hrSheet.semester)} • ${hrSheet.grade}ኛ-${hrSheet.section})",
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 14.sp,
                                                    color = Color(0xFF059669)
                                                )
                                                Text(
                                                    text = "${subjects.size} ትምህርቶች • ${rows.size} ተማሪዎች",
                                                    fontSize = 12.sp,
                                                    color = SchoolMuted
                                                )
                                            }
                                            IconButton(
                                                onClick = { homeroomSheetToDelete = hrSheet },
                                                modifier = Modifier.testTag("archive_delete_homeroom_btn")
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete Archive", tint = SchoolError)
                                            }
                                        }

                                        Button(
                                            onClick = { onOpenFullScreenHomeroom(hrSheet) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                                .testTag("archive_fullscreen_homeroom_btn")
                                        ) {
                                            Icon(Icons.Default.TableRows, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("📊 በሙሉ ስክሪን እይ (Zoom / Rotate)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }

                                        HomeroomArchiveSpreadsheetTable(
                                            subjects = subjects,
                                            rows = rows,
                                            editable = false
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

    subjectSheetToDelete?.let { sheet ->
        AlertDialog(
            onDismissRequest = { subjectSheetToDelete = null },
            title = { Text("ፋይሉን መሰረዝ ይፈልጋሉ?", fontWeight = FontWeight.Bold, color = SchoolError) },
            text = {
                Text(
                    "የ${sheet.academicYear} ዓ.ም • ${AcademicArchiveHelper.semesterLabel(sheet.semester)} • ${sheet.grade}ኛ-${sheet.section} • ${sheet.subjectName} (መምህር: ${sheet.teacherName}) ውጤት ከቋሚ መዝገብ እና ከሰርቨር ይሰረዛል።"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSubjectSheet(sheet)
                        subjectSheetToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolError)
                ) {
                    Text("አዎ ሰርዝ")
                }
            },
            dismissButton = {
                TextButton(onClick = { subjectSheetToDelete = null }) {
                    Text("ይቅር")
                }
            }
        )
    }

    homeroomSheetToDelete?.let { sheet ->
        AlertDialog(
            onDismissRequest = { homeroomSheetToDelete = null },
            title = { Text("የስም ጠሪ ማጠቃለያውን ይሰርዙ?", fontWeight = FontWeight.Bold, color = SchoolError) },
            text = {
                Text(
                    "የ${sheet.academicYear} ዓ.ም • ${AcademicArchiveHelper.semesterLabel(sheet.semester)} • ${sheet.grade}ኛ-${sheet.section} የስም ጠሪ ማጠቃለያ ከቋሚ መዝገብ እና ከሰርቨር ይሰረዛል።"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteHomeroomSheet(sheet)
                        homeroomSheetToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolError)
                ) {
                    Text("አዎ ሰርዝ")
                }
            },
            dismissButton = {
                TextButton(onClick = { homeroomSheetToDelete = null }) {
                    Text("ይቅር")
                }
            }
        )
    }
}
