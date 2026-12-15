package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HomeroomArchiveRow
import com.example.data.local.SubjectStudentRow
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolError
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary

/**
 * Word/Excel-style horizontal scrollable spreadsheet for Subject Teacher grade entry & Admin Archive viewing.
 */
@Composable
fun SubjectGradeSpreadsheetTable(
    rows: List<SubjectStudentRow>,
    editable: Boolean,
    onRowChange: (index: Int, updated: SubjectStudentRow) -> Unit = { _, _ -> },
    onRemoveRow: (index: Int) -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val hScroll = rememberScrollState()
    val headerBg = if (isDark) Color(0xFF1E3A8A) else Color(0xFF1D4ED8)
    val rowEvenBg = if (isDark) Color(0xFF0F172A) else Color.White
    val rowOddBg = if (isDark) Color(0xFF1E293B).copy(alpha = 0.65f) else Color(0xFFF8FAFC)
    val gridBorder = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    val summaryBg = if (isDark) Color(0xFF064E3B).copy(alpha = 0.35f) else Color(0xFFECFDF5)

    Surface(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, gridBorder),
        color = rowEvenBg,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subject_spreadsheet_table")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(hScroll)
        ) {
            // Header Row
            Row(
                modifier = Modifier
                    .background(headerBg)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableHeaderCell("ተ.ቁ", 42.dp, TextAlign.Center)
                TableHeaderCell("የተማሪ ስም (Name)", 168.dp, TextAlign.Start)
                TableHeaderCell("ጾታ", 54.dp, TextAlign.Center)
                TableHeaderCell("ዕድሜ", 54.dp, TextAlign.Center)
                TableHeaderCell("T1 /5", 58.dp, TextAlign.Center)
                TableHeaderCell("T2 /5", 58.dp, TextAlign.Center)
                TableHeaderCell("Grp /10", 64.dp, TextAlign.Center)
                TableHeaderCell("T3 /10", 60.dp, TextAlign.Center)
                TableHeaderCell("T4 /10", 60.dp, TextAlign.Center)
                TableHeaderCell("40%", 62.dp, TextAlign.Center)
                TableHeaderCell("60%", 62.dp, TextAlign.Center)
                TableHeaderCell("100%", 68.dp, TextAlign.Center)
                if (editable) {
                    TableHeaderCell("", 40.dp, TextAlign.Center)
                }
            }

            if (rows.isEmpty()) {
                Box(
                    modifier = Modifier
                        .width(660.dp)
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ምንም የተማሪ መስመር የለም።",
                        fontSize = 12.sp,
                        color = SchoolMuted
                    )
                }
            } else {
                rows.forEachIndexed { index, row ->
                    key(index) {
                        SubjectStudentRowItem(
                            index = index,
                            row = row,
                            editable = editable,
                            bg = if (index % 2 == 0) rowEvenBg else rowOddBg,
                            gridBorder = gridBorder,
                            summaryBg = summaryBg,
                            onRowChange = onRowChange,
                            onRemoveRow = onRemoveRow
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectStudentRowItem(
    index: Int,
    row: SubjectStudentRow,
    editable: Boolean,
    bg: Color,
    gridBorder: Color,
    summaryBg: Color,
    onRowChange: (index: Int, updated: SubjectStudentRow) -> Unit,
    onRemoveRow: (index: Int) -> Unit
) {
    Row(
        modifier = Modifier
            .background(bg)
            .border(0.5.dp, gridBorder.copy(alpha = 0.7f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TableCellBox(42.dp, gridBorder) {
            Text(
                text = "${index + 1}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SchoolMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        EditableTableCell(
            value = row.studentName,
            width = 168.dp,
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "ስም ጻፍ...",
            textAlign = TextAlign.Start,
            keyboardType = KeyboardType.Text,
            testTag = "sub_row_${index}_name"
        ) { v -> onRowChange(index, row.copy(studentName = v)) }

        EditableTableCell(
            value = row.sex,
            width = 54.dp,
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "ወ/ሴ",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Text
        ) { v -> onRowChange(index, row.copy(sex = v.take(4))) }

        EditableTableCell(
            value = row.age,
            width = 54.dp,
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "-",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Number
        ) { v -> onRowChange(index, row.copy(age = v.take(3))) }

        EditableTableCell(
            value = row.test1,
            width = 58.dp,
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "/5",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            testTag = "sub_row_${index}_t1"
        ) { v -> onRowChange(index, row.copy(test1 = v.take(5))) }

        EditableTableCell(
            value = row.test2,
            width = 58.dp,
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "/5",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            testTag = "sub_row_${index}_t2"
        ) { v -> onRowChange(index, row.copy(test2 = v.take(5))) }

        EditableTableCell(
            value = row.groupAssign,
            width = 64.dp,
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "/10",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            testTag = "sub_row_${index}_ga"
        ) { v -> onRowChange(index, row.copy(groupAssign = v.take(5))) }

        EditableTableCell(
            value = row.test3,
            width = 60.dp,
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "/10",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            testTag = "sub_row_${index}_t3"
        ) { v -> onRowChange(index, row.copy(test3 = v.take(5))) }

        EditableTableCell(
            value = row.test4,
            width = 60.dp,
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "/10",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            testTag = "sub_row_${index}_t4"
        ) { v -> onRowChange(index, row.copy(test4 = v.take(5))) }

        EditableTableCell(
            value = row.total40,
            width = 62.dp,
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "40%",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            isBold = true,
            bgHighlight = summaryBg.copy(alpha = 0.55f),
            testTag = "sub_row_${index}_40"
        ) { v -> onRowChange(index, row.copy(total40 = v.take(5))) }

        EditableTableCell(
            value = row.final60,
            width = 62.dp,
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "/60",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            testTag = "sub_row_${index}_60"
        ) { v -> onRowChange(index, row.copy(final60 = v.take(5))) }

        TableCellBox(68.dp, gridBorder, bgHighlight = summaryBg) {
            Text(
                text = row.total100.ifBlank { "-" },
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (row.total100.isNotBlank()) Color(0xFF059669) else SchoolMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sub_row_${index}_100")
            )
        }

        if (editable) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(40.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = { onRemoveRow(index) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove Row",
                        tint = SchoolError,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Multi-subject spreadsheet for Homeroom Teachers -> School Admin Archive.
 */
@Composable
fun HomeroomArchiveSpreadsheetTable(
    subjects: List<String>,
    rows: List<HomeroomArchiveRow>,
    editable: Boolean,
    onRemoveSubject: (String) -> Unit = {},
    onRowChange: (index: Int, updated: HomeroomArchiveRow) -> Unit = { _, _ -> },
    onRemoveRow: (index: Int) -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val hScroll = rememberScrollState()
    val headerBg = if (isDark) Color(0xFF065F46) else Color(0xFF059669)
    val rowEvenBg = if (isDark) Color(0xFF0F172A) else Color.White
    val rowOddBg = if (isDark) Color(0xFF1E293B).copy(alpha = 0.65f) else Color(0xFFF8FAFC)
    val gridBorder = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    val summaryBg = if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.35f) else Color(0xFFEFF6FF)

    Surface(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, gridBorder),
        color = rowEvenBg,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("homeroom_archive_spreadsheet_table")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(hScroll)
        ) {
            Row(
                modifier = Modifier
                    .background(headerBg)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableHeaderCell("ተ.ቁ", 42.dp, TextAlign.Center)
                TableHeaderCell("የተማሪ ስም (Student)", 168.dp, TextAlign.Start)
                subjects.forEach { subject ->
                    Row(
                        modifier = Modifier
                            .width(92.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = subject,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (editable) {
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove $subject",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onRemoveSubject(subject) }
                            )
                        }
                    }
                }
                TableHeaderCell("Total", 72.dp, TextAlign.Center)
                TableHeaderCell("Avg", 64.dp, TextAlign.Center)
                TableHeaderCell("Rank", 54.dp, TextAlign.Center)
                if (editable) {
                    TableHeaderCell("", 40.dp, TextAlign.Center)
                }
            }

            if (rows.isEmpty()) {
                Box(
                    modifier = Modifier
                        .width(440.dp)
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ተማሪዎችን (+ Add Student) በመጫን ይጀምሩ።",
                        fontSize = 12.sp,
                        color = SchoolMuted
                    )
                }
            } else {
                rows.forEachIndexed { index, row ->
                    key(index) {
                        HomeroomArchiveRowItem(
                            index = index,
                            row = row,
                            subjects = subjects,
                            editable = editable,
                            bg = if (index % 2 == 0) rowEvenBg else rowOddBg,
                            gridBorder = gridBorder,
                            summaryBg = summaryBg,
                            onRowChange = onRowChange,
                            onRemoveRow = onRemoveRow
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeroomArchiveRowItem(
    index: Int,
    row: HomeroomArchiveRow,
    subjects: List<String>,
    editable: Boolean,
    bg: Color,
    gridBorder: Color,
    summaryBg: Color,
    onRowChange: (index: Int, updated: HomeroomArchiveRow) -> Unit,
    onRemoveRow: (index: Int) -> Unit
) {
    Row(
        modifier = Modifier
            .background(bg)
            .border(0.5.dp, gridBorder.copy(alpha = 0.7f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TableCellBox(42.dp, gridBorder) {
            Text(
                text = "${index + 1}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SchoolMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        EditableTableCell(
            value = row.studentName,
            width = 168.dp,
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "የተማሪ ስም...",
            textAlign = TextAlign.Start,
            keyboardType = KeyboardType.Text
        ) { v -> onRowChange(index, row.copy(studentName = v)) }

        subjects.forEach { subject ->
            val scoreVal = row.scores[subject].orEmpty()
            EditableTableCell(
                value = scoreVal,
                width = 92.dp,
                gridBorder = gridBorder,
                editable = editable,
                placeholder = "/100",
                textAlign = TextAlign.Center,
                keyboardType = KeyboardType.Decimal
            ) { v ->
                val nextMap = row.scores.toMutableMap()
                nextMap[subject] = v.take(6)
                onRowChange(index, row.copy(scores = nextMap))
            }
        }

        TableCellBox(72.dp, gridBorder, bgHighlight = summaryBg) {
            Text(
                text = row.totalScore.ifBlank { "-" },
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SchoolPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        TableCellBox(64.dp, gridBorder, bgHighlight = summaryBg) {
            Text(
                text = row.averageScore.ifBlank { "-" },
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SchoolPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        EditableTableCell(
            value = row.rank,
            width = 54.dp,
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "#",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Number,
            isBold = true,
            bgHighlight = summaryBg
        ) { v -> onRowChange(index, row.copy(rank = v.take(4))) }

        if (editable) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(40.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = { onRemoveRow(index) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove Row",
                        tint = SchoolError,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    width: Dp,
    align: TextAlign
) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        color = Color.White,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp)
    )
}

@Composable
private fun TableCellBox(
    width: Dp,
    gridBorder: Color,
    bgHighlight: Color = Color.Transparent,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(40.dp)
            .background(bgHighlight)
            .border(0.5.dp, gridBorder.copy(alpha = 0.55f))
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun EditableTableCell(
    value: String,
    width: Dp,
    gridBorder: Color,
    editable: Boolean,
    placeholder: String,
    textAlign: TextAlign,
    keyboardType: KeyboardType,
    isBold: Boolean = false,
    bgHighlight: Color = Color.Transparent,
    testTag: String? = null,
    onValueChange: (String) -> Unit
) {
    val textColor = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .width(width)
            .height(40.dp)
            .background(bgHighlight)
            .border(0.5.dp, gridBorder.copy(alpha = 0.55f))
            .padding(horizontal = 6.dp),
        contentAlignment = if (textAlign == TextAlign.Start) Alignment.CenterStart else Alignment.Center
    ) {
        if (editable) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    textAlign = textAlign
                ),
                cursorBrush = SolidColor(SchoolPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (textAlign == TextAlign.Start) Alignment.CenterStart else Alignment.Center
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                fontSize = 11.sp,
                                color = SchoolMuted.copy(alpha = 0.6f),
                                textAlign = textAlign,
                                maxLines = 1,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        innerTextField()
                    }
                }
            )
        } else {
            Text(
                text = value.ifBlank { "-" },
                fontSize = 12.sp,
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
                color = if (value.isNotBlank()) textColor else SchoolMuted,
                textAlign = textAlign,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
