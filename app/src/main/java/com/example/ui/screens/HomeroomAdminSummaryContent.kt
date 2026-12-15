package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AcademicArchiveHelper
import com.example.data.local.HomeroomArchiveRow
import com.example.data.model.HomeroomArchiveSheetEntity
import com.example.data.model.StudentEntity
import com.example.ui.components.HomeroomArchiveSpreadsheetTable
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.ui.theme.SchoolSuccess

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeroomAdminSummaryContent(
    grade: String,
    section: String,
    classStudents: List<StudentEntity>,
    archiveSheets: List<HomeroomArchiveSheetEntity>,
    isCloudBusy: Boolean = false,
    onSaveDraft: (
        academicYear: String,
        subjects: List<String>,
        rows: List<HomeroomArchiveRow>
    ) -> Unit,
    onPublishToAdmin: (
        academicYear: String,
        subjects: List<String>,
        rows: List<HomeroomArchiveRow>
    ) -> Unit
) {
    var selectedYear by remember { mutableStateOf("2019") }

    val existingSheet = remember(archiveSheets, selectedYear, grade, section) {
        archiveSheets.firstOrNull {
            it.academicYear == selectedYear &&
                it.grade.trim() == grade.trim() &&
                it.section.trim().uppercase() == section.trim().uppercase()
        }
    }
    val isLocked = existingSheet?.isLocked == true

    val subjectsState = remember { mutableStateListOf<String>() }
    val rowsState = remember { mutableStateListOf<HomeroomArchiveRow>() }

    LaunchedEffect(selectedYear, existingSheet?.updatedAt) {
        subjectsState.clear()
        rowsState.clear()
        if (existingSheet != null) {
            val savedSubs = AcademicArchiveHelper.deserializeSubjects(existingSheet.subjectsJson)
            val savedRows = AcademicArchiveHelper.deserializeHomeroomRows(existingSheet.rowsJson)
            if (savedSubs.isNotEmpty()) {
                subjectsState.addAll(savedSubs)
            } else {
                subjectsState.addAll(listOf("Physics", "Mathematics", "Chemistry", "Biology", "English", "Amharic"))
            }
            if (savedRows.isNotEmpty()) {
                rowsState.addAll(savedRows)
            } else {
                rowsState.addAll((1..5).map { HomeroomArchiveRow(rowNo = it) })
            }
        } else {
            subjectsState.addAll(listOf("Physics", "Mathematics", "Chemistry", "Biology", "English", "Amharic"))
            rowsState.addAll((1..5).map { HomeroomArchiveRow(rowNo = it) })
        }
    }

    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var customSubjectInput by remember { mutableStateOf("") }
    var showPublishConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("homeroom_admin_summary_content"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                    text = "🗂️ ለትምህርት ቤት አስተዳዳሪ ማጠቃለያ (Grade $grade - $section)",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = SchoolPrimary
                )
                Text(
                    text = "'+ Add Subject' በመጫን ከ8–12+ ትምህርቶችን በሰንጠረዥ ይጨምሩ፣ የተማሪዎችን ውጤት ሞልተው ለአስተዳዳሪው በቋሚነት ይላኩ።",
                    fontSize = 12.sp,
                    color = SchoolMuted,
                    lineHeight = 16.sp
                )

                Text(
                    text = "እባክዎ የሚፈልጉትን ዓመተ ምህረት ይምረጡ (Academic Year)፦",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = SchoolPrimary
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AcademicArchiveHelper.ACADEMIC_YEARS.forEach { yr ->
                        val isSelected = selectedYear == yr
                        val hasPublished = archiveSheets.any { it.academicYear == yr && it.isPublished }
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedYear = yr }
                                .testTag("hr_archive_year_chip_$yr"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) Color(0xFF7C3AED) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isSelected -> Color(0xFF7C3AED)
                                    hasPublished -> Color(0xFF10B981)
                                    else -> SchoolCardBorder
                                }
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
                                Text(
                                    text = if (hasPublished) "$yr 🔒" else yr,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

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
                        text = "🔒 የ$selectedYear ዓ.ም የGrade $grade-$section የስም ጠሪ ማጠቃለያ ለአስተዳዳሪው ተልኳል። ከተላከ በኋላ ማስተካከል አይቻልም (አስተዳዳሪው ብቻ መሰረዝ ይችላል)።",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF92400E)
                    )
                }
            }
        } else {
            // Action bar above table: + Add Subject, + Add Student, Import Class Roster, Auto Rank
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
                    Text("+ Add Subject (${subjectsState.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        rowsState.add(HomeroomArchiveRow(rowNo = rowsState.size + 1))
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("hr_add_student_row_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+ ተማሪ ጨምር", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                if (classStudents.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val existingNames = rowsState.map { it.studentName.trim().lowercase() }.toSet()
                            val blankCleaned = rowsState.filter { it.studentName.isNotBlank() || it.scores.isNotEmpty() }
                            rowsState.clear()
                            rowsState.addAll(blankCleaned)
                            classStudents.forEach { st ->
                                if (st.name.trim().lowercase() !in existingNames) {
                                    rowsState.add(
                                        HomeroomArchiveRow(
                                            rowNo = rowsState.size + 1,
                                            studentName = st.name
                                        )
                                    )
                                }
                            }
                        },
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
                    onClick = {
                        val ranked = AcademicArchiveHelper.recomputeHomeroomRanks(
                            rowsState.map {
                                AcademicArchiveHelper.recalculateHomeroomRow(it, subjectsState.toList())
                            }
                        )
                        rowsState.clear()
                        rowsState.addAll(ranked)
                    },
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

        HomeroomArchiveSpreadsheetTable(
            subjects = subjectsState.toList(),
            rows = rowsState.toList(),
            editable = !isLocked,
            onRemoveSubject = { subject ->
                if (subjectsState.size > 1) {
                    subjectsState.remove(subject)
                    for (i in rowsState.indices) {
                        rowsState[i] = AcademicArchiveHelper.recalculateHomeroomRow(
                            rowsState[i],
                            subjectsState.toList()
                        )
                    }
                }
            },
            onRowChange = { idx, updated ->
                if (idx in rowsState.indices) {
                    rowsState[idx] = AcademicArchiveHelper.recalculateHomeroomRow(
                        updated,
                        subjectsState.toList()
                    )
                }
            },
            onRemoveRow = { idx ->
                if (idx in rowsState.indices && rowsState.size > 1) {
                    rowsState.removeAt(idx)
                }
            }
        )

        if (!isLocked) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onSaveDraft(selectedYear, subjectsState.toList(), rowsState.toList())
                    },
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
                    onClick = { showPublishConfirm = true },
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
                        AcademicArchiveHelper.DEFAULT_SUBJECTS.filter { it !in subjectsState }.forEach { sub ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        subjectsState.add(sub)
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
                    enabled = customSubjectInput.isNotBlank() && customSubjectInput.trim() !in subjectsState,
                    onClick = {
                        subjectsState.add(customSubjectInput.trim())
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

    if (showPublishConfirm) {
        AlertDialog(
            onDismissRequest = { showPublishConfirm = false },
            title = { Text("🚀 ለአስተዳዳሪው ቋሚ መዝገብ ይላክ?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    "የ$selectedYear ዓ.ም • Grade $grade - $section (${subjectsState.size} ትምህርቶች) የስም ጠሪ ማጠቃለያ ወደ ትምህርት ቤት አስተዳዳሪው ቋሚ መዝገብ ይላካል።\n\n⚠️ አንዴ ከላኩት በኋላ መምህራን ማስተካከልም ሆነ መሰረዝ አይችሉም (አስተዳዳሪው ብቻ መሰረዝ ይችላል)።",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPublishConfirm = false
                        onPublishToAdmin(selectedYear, subjectsState.toList(), rowsState.toList())
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolSuccess),
                    modifier = Modifier.testTag("hr_confirm_publish_archive_btn")
                ) {
                    Text("አዎ ላክ (Publish)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPublishConfirm = false }) {
                    Text("ይቅር")
                }
            }
        )
    }
}
