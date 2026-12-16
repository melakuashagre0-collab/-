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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.runtime.getValue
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
import com.example.data.local.HomeroomArchiveRow
import com.example.data.model.HomeroomArchiveSheetEntity
import com.example.data.model.StudentEntity
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.ui.theme.SchoolSuccess

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeroomAdminSummaryContent(
    grade: String,
    section: String,
    currentStep: Int,
    selectedYear: String,
    selectedSemester: String,
    subjects: List<String>,
    rows: List<HomeroomArchiveRow>,
    classStudents: List<StudentEntity>,
    archiveSheets: List<HomeroomArchiveSheetEntity>,
    isLocked: Boolean,
    isCloudBusy: Boolean = false,
    onSelectYearStep: (year: String) -> Unit,
    onSelectSemesterStep: (semester: String) -> Unit,
    onStepChange: (Int) -> Unit,
    onAddSubject: (String) -> Unit,
    onRemoveSubject: (String) -> Unit,
    onImportRoster: () -> Unit,
    onAutoRank: () -> Unit,
    onEnterFullScreenTable: () -> Unit,
    onSaveDraft: () -> Unit,
    onRequestPublish: () -> Unit
) {
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var customSubjectInput by remember { mutableStateOf("") }
    val purpleAccent = Color(0xFF7C3AED)

    val semLabel = AcademicArchiveHelper.semesterLabel(selectedSemester)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("homeroom_admin_summary_content"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Step-by-Step Progress Card (Step 1: Academic Year, Step 2: Semester, Step 3: Subjects & Enter Full-Screen Table)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hr_step_progress_bar"),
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
                        text = "ደረጃ $currentStep / 3 • Grade $grade-$section",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = purpleAccent
                    )
                    if (currentStep > 1) {
                        TextButton(
                            onClick = { onStepChange((currentStep - 1).coerceAtLeast(1)) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("hr_step_back_btn")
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
                    listOf(
                        1 to "1. ዓ.ም",
                        2 to "2. ወሰን",
                        3 to "3. ትምህርት እና ሰንጠረዥ"
                    ).forEach { (stepNum, label) ->
                        val isActive = currentStep == stepNum
                        val isCompleted = currentStep > stepNum
                        val displayText = when {
                            stepNum == 1 && isCompleted -> "✓ $selectedYear"
                            stepNum == 2 && isCompleted -> "✓ ${selectedSemester}ኛ ሴሚ"
                            else -> label
                        }
                        Surface(
                            modifier = Modifier
                                .weight(if (stepNum == 3) 1.35f else 0.85f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = isCompleted) { onStepChange(stepNum) }
                                .testTag("hr_step_pill_$stepNum"),
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                isActive -> purpleAccent
                                isCompleted -> SchoolSuccess.copy(alpha = 0.14f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isActive -> purpleAccent
                                    isCompleted -> SchoolSuccess.copy(alpha = 0.45f)
                                    else -> SchoolCardBorder
                                }
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp)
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
            targetState = currentStep,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "homeroom_admin_step"
        ) { step ->
            when (step) {
                // Step 1: Uniform Year Selector (2019 - 2030)
                1 -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hr_step_1_year_card"),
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
                                text = "ደረጃ 1፦ እባክዎ የሚፈልጉትን ዓመተ ምህረት ይምረጡ (2019 – 2030)",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = SchoolPrimary
                            )
                            Text(
                                text = "ለትምህርት ቤት አስተዳዳሪ የGrade $grade-$section ማጠቃለያ ለመላክ እባክዎ ዓመተ ምህረት ይምረጡ፦",
                                fontSize = 12.sp,
                                color = SchoolMuted,
                                lineHeight = 16.sp
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AcademicArchiveHelper.ACADEMIC_YEARS.forEach { yr ->
                                    val hasPublished = archiveSheets.any { it.academicYear == yr && it.isPublished }
                                    Surface(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectYearStep(yr) }
                                            .testTag("hr_archive_year_chip_$yr"),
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
                                                text = if (hasPublished) "$yr 🔒" else yr,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 2: Semester Selection (1st / 2nd Semester)
                2 -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hr_step_2_semester_card"),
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
                                text = "ለ$selectedYear ዓ.ም (Grade $grade-$section) እባክዎ 1ኛ ሴሚስተር ወይም 2ኛ ሴሚስተር ከታች ይምረጡ፦",
                                fontSize = 12.sp,
                                color = SchoolMuted,
                                lineHeight = 16.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AcademicArchiveHelper.SEMESTERS.forEach { sem ->
                                    val hasPublished = archiveSheets.any {
                                        it.academicYear == selectedYear &&
                                            AcademicArchiveHelper.normalizeSemester(it.semester) == sem &&
                                            it.isPublished
                                    }
                                    val label = AcademicArchiveHelper.semesterLabel(sem)
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectSemesterStep(sem) }
                                            .testTag("hr_semester_chip_$sem"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, SchoolCardBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = if (hasPublished) "$label 🔒" else label,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 3: Subject Management, Roster & Full-Screen Spreadsheet Launcher
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hr_step_3_setup_card"),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isLocked) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hr_archive_locked_banner"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                                border = BorderStroke(1.dp, Color(0xFFD97706))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFB45309))
                                    Text(
                                        text = "🔒 የ$selectedYear ዓ.ም • $semLabel የGrade $grade-$section የስም ጠሪ ማጠቃለያ ለአስተዳዳሪው ተልኳል። ከተላከ በኋላ ማስተካከል አይቻልም (አስተዳዳሪው ብቻ መሰረዝ ይችላል)።",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF92400E)
                                    )
                                }
                            }
                        }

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
                                    text = "ደረጃ 3፦ የትምህርት ዓይነቶች እና ሰንጠረዥ ($selectedYear ዓ.ም • $semLabel • ${grade}ኛ-$section)",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = SchoolPrimary
                                )
                                Text(
                                    text = "${subjects.size} ትምህርቶች • ${rows.size} የተማሪ ረድፎች ተዘጋጅተዋል። እባክዎ ትምህርቶችን አስተካክለው 'ወደ ሰንጠረዥ ግባ' የሚለውን ይጫኑ፦",
                                    fontSize = 12.sp,
                                    color = SchoolMuted,
                                    lineHeight = 16.sp
                                )

                                // Selected subjects chips
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    subjects.forEach { subject ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF0284C7).copy(alpha = 0.1f),
                                            border = BorderStroke(1.dp, Color(0xFF0284C7).copy(alpha = 0.35f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = subject,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF0284C7)
                                                )
                                                if (!isLocked && subjects.size > 1) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Remove $subject",
                                                        tint = Color(0xFF0284C7),
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clickable { onRemoveSubject(subject) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!isLocked) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                customSubjectInput = ""
                                                showAddSubjectDialog = true
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                                            modifier = Modifier
                                                .height(44.dp)
                                                .testTag("hr_add_subject_btn")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("+ Add Subject (${subjects.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }

                                        if (classStudents.isNotEmpty()) {
                                            OutlinedButton(
                                                onClick = onImportRoster,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .height(44.dp)
                                                    .testTag("hr_import_roster_btn")
                                            ) {
                                                Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("ከዝርዝር አስገባ (${classStudents.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = onAutoRank,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .height(44.dp)
                                                .testTag("hr_auto_rank_btn")
                                        ) {
                                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("ደረጃ አስላ (Auto Rank)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                // Primary CTA: Open Full-Screen Spreadsheet
                                Button(
                                    onClick = onEnterFullScreenTable,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = purpleAccent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("hr_enter_table_btn")
                                ) {
                                    Icon(Icons.Default.TableRows, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isLocked) {
                                            "📊 ሙሉ ሰንጠረዥ እይ (Full Screen)"
                                        } else {
                                            "📊 ወደ ሰንጠረዥ ግባ (በሰንጠረዥ ስራ)"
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
                                            onClick = onSaveDraft,
                                            enabled = !isCloudBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("hr_save_draft_btn"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("💾 ረቂቅ አስቀምጥ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }

                                        Button(
                                            onClick = onRequestPublish,
                                            enabled = !isCloudBusy,
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .height(48.dp)
                                                .testTag("hr_publish_archive_btn"),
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
                                            Text("🚀 ለአስተዳዳሪው ላክ (Publish)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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

    if (showAddSubjectDialog) {
        AlertDialog(
            onDismissRequest = { showAddSubjectDialog = false },
            title = { Text("+ Add Subject (ትምህርት ጨምር)", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "ዝግጁ ትምህርት ይንኩ ወይም ከታች አዲስ ስም ይጻፉ፦",
                        fontSize = 12.sp,
                        color = SchoolMuted
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AcademicArchiveHelper.DEFAULT_SUBJECTS.filter { it !in subjects }.forEach { sub ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onAddSubject(sub)
                                        showAddSubjectDialog = false
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = SchoolPrimary.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, SchoolPrimary.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "+ $sub",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SchoolPrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customSubjectInput,
                        onValueChange = { customSubjectInput = it },
                        label = { Text("ሌላ ትምህርት ስም (Custom Subject)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hr_custom_subject_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = customSubjectInput.isNotBlank() && customSubjectInput.trim() !in subjects,
                    onClick = {
                        onAddSubject(customSubjectInput.trim())
                        showAddSubjectDialog = false
                    },
                    modifier = Modifier.testTag("hr_confirm_add_subject_btn")
                ) {
                    Text("ጨምር (Add)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubjectDialog = false }) {
                    Text("ዝጋ")
                }
            }
        )
    }
}
