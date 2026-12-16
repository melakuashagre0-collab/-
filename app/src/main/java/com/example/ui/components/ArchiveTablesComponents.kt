package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HomeroomArchiveRow
import com.example.data.local.SubjectStudentRow
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SchoolError
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary

/**
 * High-speed lazy horizontal+vertical spreadsheet for Subject Teachers & Admin Archive.
 * Renders only visible rows in a LazyColumn and mounts at most ONE active BasicTextField on tap
 * to guarantee zero UI thread freezes (ANR-free) on low-RAM Android devices.
 */
@Composable
fun SubjectGradeSpreadsheetTable(
    rows: List<SubjectStudentRow>,
    editable: Boolean,
    zoomScale: Float = 1f,
    isFullScreen: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    onRowFocused: (Int) -> Unit = {},
    onRowChange: (index: Int, updated: SubjectStudentRow) -> Unit = { _, _ -> },
    onRemoveRow: (index: Int) -> Unit = {},
    footerContent: @Composable (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    val safeZoom = zoomScale.coerceIn(0.75f, 1.65f)
    fun d(base: Float): Dp = (base * safeZoom).dp
    fun s(base: Float): TextUnit = (base * safeZoom).sp

    val hScroll = rememberScrollState()
    val headerBg = if (isDark) Color(0xFF1E3A8A) else Color(0xFF1D4ED8)
    val rowEvenBg = if (isDark) Color(0xFF0F172A) else Color.White
    val rowOddBg = if (isDark) Color(0xFF1E293B).copy(alpha = 0.65f) else Color(0xFFF8FAFC)
    val gridBorder = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    val summaryBg = if (isDark) Color(0xFF064E3B).copy(alpha = 0.35f) else Color(0xFFECFDF5)

    var activeCellKey by remember { mutableStateOf<String?>(null) }
    val rowHeight = d(48f).coerceAtLeast(40.dp)
    val colIndexW = 42f
    val colNameW = 172f
    val colSexW = 54f
    val colAgeW = 54f
    val colT1W = 58f
    val colT2W = 58f
    val colGrpW = 64f
    val colT3W = 60f
    val colT4W = 60f
    val col40W = 62f
    val col60W = 62f
    val col100W = 68f
    val colDelW = if (editable) 48f else 0f
    val totalTableWidth = d(
        colIndexW + colNameW + colSexW + colAgeW +
            colT1W + colT2W + colGrpW + colT3W + colT4W +
            col40W + col60W + col100W + colDelW
    )

    Surface(
        shape = if (isFullScreen) RoundedCornerShape(0.dp) else RoundedCornerShape(12.dp),
        border = if (isFullScreen) null else BorderStroke(1.dp, gridBorder),
        color = rowEvenBg,
        modifier = (if (isFullScreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .testTag("subject_spreadsheet_table")
    ) {
        Column(
            modifier = (if (isFullScreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .horizontalScroll(hScroll)
                .padding(end = 8.dp)
        ) {
            // Sticky Header Row
            Row(
                modifier = Modifier
                    .width(totalTableWidth)
                    .background(headerBg)
                    .padding(vertical = d(8f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableHeaderCell("ተ.ቁ", d(colIndexW), s(11f), TextAlign.Center)
                TableHeaderCell("የተማሪ ስም (Name)", d(colNameW), s(11f), TextAlign.Start)
                TableHeaderCell("ጾታ", d(colSexW), s(11f), TextAlign.Center)
                TableHeaderCell("ዕድሜ", d(colAgeW), s(11f), TextAlign.Center)
                TableHeaderCell("T1 /5", d(colT1W), s(11f), TextAlign.Center)
                TableHeaderCell("T2 /5", d(colT2W), s(11f), TextAlign.Center)
                TableHeaderCell("Grp /10", d(colGrpW), s(11f), TextAlign.Center)
                TableHeaderCell("T3 /10", d(colT3W), s(11f), TextAlign.Center)
                TableHeaderCell("T4 /10", d(colT4W), s(11f), TextAlign.Center)
                TableHeaderCell("40%", d(col40W), s(11f), TextAlign.Center)
                TableHeaderCell("60%", d(col60W), s(11f), TextAlign.Center)
                TableHeaderCell("100%", d(col100W), s(11f), TextAlign.Center)
                if (editable) {
                    TableHeaderCell("", d(colDelW), s(11f), TextAlign.Center)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .width(totalTableWidth)
                    .then(
                        if (isFullScreen) Modifier.weight(1f)
                        else Modifier.heightIn(max = 320.dp)
                    ),
                contentPadding = PaddingValues(bottom = if (isFullScreen && editable) 180.dp else 12.dp)
            ) {
                if (rows.isEmpty()) {
                    item(key = "sub_empty") {
                        Box(
                            modifier = Modifier
                                .width(totalTableWidth)
                                .padding(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "ምንም የተማሪ መስመር የለም።",
                                fontSize = s(12f),
                                color = SchoolMuted
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = rows,
                        key = { _, item -> item.id },
                        contentType = { _, _ -> "subject_row" }
                    ) { index, row ->
                        SubjectStudentRowItem(
                            index = index,
                            row = row,
                            editable = editable,
                            bg = if (index % 2 == 0) rowEvenBg else rowOddBg,
                            gridBorder = gridBorder,
                            summaryBg = summaryBg,
                            rowHeight = rowHeight,
                            zoomScale = safeZoom,
                            activeCellKey = activeCellKey,
                            onActivateCell = { key ->
                                activeCellKey = key
                                onRowFocused(index)
                            },
                            onDeactivateCell = { activeCellKey = null },
                            onRowChange = onRowChange,
                            onRemoveRow = {
                                if (activeCellKey?.startsWith("${row.id}_") == true) {
                                    activeCellKey = null
                                }
                                onRemoveRow(index)
                            }
                        )
                    }
                }

                if (footerContent != null) {
                    item(key = "sub_table_footer") {
                        footerContent()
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
    rowHeight: Dp,
    zoomScale: Float,
    activeCellKey: String?,
    onActivateCell: (String) -> Unit,
    onDeactivateCell: () -> Unit,
    onRowChange: (index: Int, updated: SubjectStudentRow) -> Unit,
    onRemoveRow: () -> Unit
) {
    fun d(base: Float): Dp = (base * zoomScale).dp
    fun s(base: Float): TextUnit = (base * zoomScale).sp

    Row(
        modifier = Modifier
            .background(bg)
            .border(0.5.dp, gridBorder.copy(alpha = 0.7f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TableCellBox(d(42f), rowHeight, gridBorder) {
            Text(
                text = "${index + 1}",
                fontSize = s(11f),
                fontWeight = FontWeight.Bold,
                color = SchoolMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        TapToEditTableCell(
            cellKey = "${row.id}_name",
            isActive = editable && activeCellKey == "${row.id}_name",
            value = row.studentName,
            width = d(172f),
            height = rowHeight,
            fontSize = s(12f),
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "ስም ጻፍ...",
            textAlign = TextAlign.Start,
            keyboardType = KeyboardType.Text,
            testTag = "sub_row_${index}_name",
            onActivate = { onActivateCell("${row.id}_name") },
            onDeactivate = onDeactivateCell,
            onValueChange = { v -> onRowChange(index, row.copy(studentName = v)) }
        )

        TapToEditTableCell(
            cellKey = "${row.id}_sex",
            isActive = editable && activeCellKey == "${row.id}_sex",
            value = row.sex,
            width = d(54f),
            height = rowHeight,
            fontSize = s(12f),
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "ወ/ሴ",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Text,
            onActivate = { onActivateCell("${row.id}_sex") },
            onDeactivate = onDeactivateCell,
            onValueChange = { v -> onRowChange(index, row.copy(sex = v.take(4))) }
        )

        TapToEditTableCell(
            cellKey = "${row.id}_age",
            isActive = editable && activeCellKey == "${row.id}_age",
            value = row.age,
            width = d(54f),
            height = rowHeight,
            fontSize = s(12f),
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "-",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Number,
            onActivate = { onActivateCell("${row.id}_age") },
            onDeactivate = onDeactivateCell,
            onValueChange = { v -> onRowChange(index, row.copy(age = v.take(3))) }
        )

        TapToEditTableCell(
            cellKey = "${row.id}_t1",
            isActive = editable && activeCellKey == "${row.id}_t1",
            value = row.test1,
            width = d(58f),
            height = rowHeight,
            fontSize = s(12f),
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "/5",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            testTag = "sub_row_${index}_t1",
            onActivate = { onActivateCell("${row.id}_t1") },
            onDeactivate = onDeactivateCell,
            onValueChange = { v -> onRowChange(index, row.copy(test1 = v.take(5))) }
        )

        TapToEditTableCell(
            cellKey = "${row.id}_t2",
            isActive = editable && activeCellKey == "${row.id}_t2",
            value = row.test2,
            width = d(58f),
            height = rowHeight,
            fontSize = s(12f),
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "/5",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            testTag = "sub_row_${index}_t2",
            onActivate = { onActivateCell("${row.id}_t2") },
            onDeactivate = onDeactivateCell,
            onValueChange = { v -> onRowChange(index, row.copy(test2 = v.take(5))) }
        )

        TapToEditTableCell(
            cellKey = "${row.id}_ga",
            isActive = editable && activeCellKey == "${row.id}_ga",
            value = row.groupAssign,
            width = d(64f),
            height = rowHeight,
            fontSize = s(12f),
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "/10",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            testTag = "sub_row_${index}_ga",
            onActivate = { onActivateCell("${row.id}_ga") },
            onDeactivate = onDeactivateCell,
            onValueChange = { v -> onRowChange(index, row.copy(groupAssign = v.take(5))) }
        )

        TapToEditTableCell(
            cellKey = "${row.id}_t3",
            isActive = editable && activeCellKey == "${row.id}_t3",
            value = row.test3,
            width = d(60f),
            height = rowHeight,
            fontSize = s(12f),
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "/10",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            testTag = "sub_row_${index}_t3",
            onActivate = { onActivateCell("${row.id}_t3") },
            onDeactivate = onDeactivateCell,
            onValueChange = { v -> onRowChange(index, row.copy(test3 = v.take(5))) }
        )

        TapToEditTableCell(
            cellKey = "${row.id}_t4",
            isActive = editable && activeCellKey == "${row.id}_t4",
            value = row.test4,
            width = d(60f),
            height = rowHeight,
            fontSize = s(12f),
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "/10",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            testTag = "sub_row_${index}_t4",
            onActivate = { onActivateCell("${row.id}_t4") },
            onDeactivate = onDeactivateCell,
            onValueChange = { v -> onRowChange(index, row.copy(test4 = v.take(5))) }
        )

        TapToEditTableCell(
            cellKey = "${row.id}_40",
            isActive = editable && activeCellKey == "${row.id}_40",
            value = row.total40,
            width = d(62f),
            height = rowHeight,
            fontSize = s(12f),
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "40%",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            isBold = true,
            bgHighlight = summaryBg.copy(alpha = 0.55f),
            testTag = "sub_row_${index}_40",
            onActivate = { onActivateCell("${row.id}_40") },
            onDeactivate = onDeactivateCell,
            onValueChange = { v -> onRowChange(index, row.copy(total40 = v.take(5))) }
        )

        TapToEditTableCell(
            cellKey = "${row.id}_60",
            isActive = editable && activeCellKey == "${row.id}_60",
            value = row.final60,
            width = d(62f),
            height = rowHeight,
            fontSize = s(12f),
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "/60",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Decimal,
            testTag = "sub_row_${index}_60",
            onActivate = { onActivateCell("${row.id}_60") },
            onDeactivate = onDeactivateCell,
            onValueChange = { v -> onRowChange(index, row.copy(final60 = v.take(5))) }
        )

        TableCellBox(d(68f), rowHeight, gridBorder, bgHighlight = summaryBg) {
            Text(
                text = row.total100.ifBlank { "-" },
                fontSize = s(12f),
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
                    .width(d(48f))
                    .height(rowHeight),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onRemoveRow,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove Row",
                        tint = SchoolError,
                        modifier = Modifier.size(d(16f))
                    )
                }
            }
        }
    }
}

/**
 * High-speed lazy multi-subject spreadsheet for Homeroom Teachers -> School Admin Archive.
 */
@Composable
fun HomeroomArchiveSpreadsheetTable(
    subjects: List<String>,
    rows: List<HomeroomArchiveRow>,
    editable: Boolean,
    zoomScale: Float = 1f,
    isFullScreen: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    onRowFocused: (Int) -> Unit = {},
    onRemoveSubject: (String) -> Unit = {},
    onRowChange: (index: Int, updated: HomeroomArchiveRow) -> Unit = { _, _ -> },
    onRemoveRow: (index: Int) -> Unit = {},
    footerContent: @Composable (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    val safeZoom = zoomScale.coerceIn(0.75f, 1.65f)
    fun d(base: Float): Dp = (base * safeZoom).dp
    fun s(base: Float): TextUnit = (base * safeZoom).sp

    val hScroll = rememberScrollState()
    val headerBg = if (isDark) Color(0xFF065F46) else Color(0xFF059669)
    val rowEvenBg = if (isDark) Color(0xFF0F172A) else Color.White
    val rowOddBg = if (isDark) Color(0xFF1E293B).copy(alpha = 0.65f) else Color(0xFFF8FAFC)
    val gridBorder = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    val summaryBg = if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.35f) else Color(0xFFEFF6FF)

    var activeCellKey by remember { mutableStateOf<String?>(null) }
    val rowHeight = d(48f).coerceAtLeast(40.dp)
    val totalTableWidth = d(42f + 172f + (subjects.size * 94f) + 72f + 64f + 56f + if (editable) 48f else 0f)

    Surface(
        shape = if (isFullScreen) RoundedCornerShape(0.dp) else RoundedCornerShape(12.dp),
        border = if (isFullScreen) null else BorderStroke(1.dp, gridBorder),
        color = rowEvenBg,
        modifier = (if (isFullScreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .testTag("homeroom_archive_spreadsheet_table")
    ) {
        Column(
            modifier = (if (isFullScreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .horizontalScroll(hScroll)
                .padding(end = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .width(totalTableWidth)
                    .background(headerBg)
                    .padding(vertical = d(8f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableHeaderCell("ተ.ቁ", d(42f), s(11f), TextAlign.Center)
                TableHeaderCell("የተማሪ ስም (Student)", d(172f), s(11f), TextAlign.Start)
                subjects.forEach { subject ->
                    Row(
                        modifier = Modifier
                            .width(d(94f))
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = subject,
                            fontSize = s(11f),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (editable && subjects.size > 1) {
                            Spacer(modifier = Modifier.width(3.dp))
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onRemoveSubject(subject) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove $subject",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(d(14f))
                                )
                            }
                        }
                    }
                }
                TableHeaderCell("Total", d(72f), s(11f), TextAlign.Center)
                TableHeaderCell("Avg", d(64f), s(11f), TextAlign.Center)
                TableHeaderCell("Rank", d(56f), s(11f), TextAlign.Center)
                if (editable) {
                    TableHeaderCell("", d(48f), s(11f), TextAlign.Center)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .width(totalTableWidth)
                    .then(
                        if (isFullScreen) Modifier.weight(1f)
                        else Modifier.heightIn(max = 320.dp)
                    ),
                contentPadding = PaddingValues(bottom = if (isFullScreen && editable) 180.dp else 12.dp)
            ) {
                if (rows.isEmpty()) {
                    item(key = "hr_empty") {
                        Box(
                            modifier = Modifier
                                .width(totalTableWidth)
                                .padding(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "ተማሪዎችን (+ ተማሪ ጨምር) በመጫን ይጀምሩ።",
                                fontSize = s(12f),
                                color = SchoolMuted
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = rows,
                        key = { _, item -> item.id },
                        contentType = { _, _ -> "homeroom_row" }
                    ) { index, row ->
                        HomeroomArchiveRowItem(
                            index = index,
                            row = row,
                            subjects = subjects,
                            editable = editable,
                            bg = if (index % 2 == 0) rowEvenBg else rowOddBg,
                            gridBorder = gridBorder,
                            summaryBg = summaryBg,
                            rowHeight = rowHeight,
                            zoomScale = safeZoom,
                            activeCellKey = activeCellKey,
                            onActivateCell = { key ->
                                activeCellKey = key
                                onRowFocused(index)
                            },
                            onDeactivateCell = { activeCellKey = null },
                            onRowChange = onRowChange,
                            onRemoveRow = {
                                if (activeCellKey?.startsWith("${row.id}_") == true) {
                                    activeCellKey = null
                                }
                                onRemoveRow(index)
                            }
                        )
                    }
                }

                if (footerContent != null) {
                    item(key = "hr_table_footer") {
                        footerContent()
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
    rowHeight: Dp,
    zoomScale: Float,
    activeCellKey: String?,
    onActivateCell: (String) -> Unit,
    onDeactivateCell: () -> Unit,
    onRowChange: (index: Int, updated: HomeroomArchiveRow) -> Unit,
    onRemoveRow: () -> Unit
) {
    fun d(base: Float): Dp = (base * zoomScale).dp
    fun s(base: Float): TextUnit = (base * zoomScale).sp

    Row(
        modifier = Modifier
            .background(bg)
            .border(0.5.dp, gridBorder.copy(alpha = 0.7f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TableCellBox(d(42f), rowHeight, gridBorder) {
            Text(
                text = "${index + 1}",
                fontSize = s(11f),
                fontWeight = FontWeight.Bold,
                color = SchoolMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        TapToEditTableCell(
            cellKey = "${row.id}_name",
            isActive = editable && activeCellKey == "${row.id}_name",
            value = row.studentName,
            width = d(172f),
            height = rowHeight,
            fontSize = s(12f),
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "የተማሪ ስም...",
            textAlign = TextAlign.Start,
            keyboardType = KeyboardType.Text,
            testTag = "hr_row_${index}_name",
            onActivate = { onActivateCell("${row.id}_name") },
            onDeactivate = onDeactivateCell,
            onValueChange = { v -> onRowChange(index, row.copy(studentName = v)) }
        )

        subjects.forEach { subject ->
            val scoreVal = row.scores[subject].orEmpty()
            val cKey = "${row.id}_subj_$subject"
            TapToEditTableCell(
                cellKey = cKey,
                isActive = editable && activeCellKey == cKey,
                value = scoreVal,
                width = d(94f),
                height = rowHeight,
                fontSize = s(12f),
                gridBorder = gridBorder,
                editable = editable,
                placeholder = "/100",
                textAlign = TextAlign.Center,
                keyboardType = KeyboardType.Decimal,
                onActivate = { onActivateCell(cKey) },
                onDeactivate = onDeactivateCell,
                onValueChange = { v ->
                    val nextMap = row.scores.toMutableMap()
                    nextMap[subject] = v.take(6)
                    onRowChange(index, row.copy(scores = nextMap))
                }
            )
        }

        TableCellBox(d(72f), rowHeight, gridBorder, bgHighlight = summaryBg) {
            Text(
                text = row.totalScore.ifBlank { "-" },
                fontSize = s(12f),
                fontWeight = FontWeight.ExtraBold,
                color = SchoolPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        TableCellBox(d(64f), rowHeight, gridBorder, bgHighlight = summaryBg) {
            Text(
                text = row.averageScore.ifBlank { "-" },
                fontSize = s(12f),
                fontWeight = FontWeight.Bold,
                color = SchoolPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        TapToEditTableCell(
            cellKey = "${row.id}_rank",
            isActive = editable && activeCellKey == "${row.id}_rank",
            value = row.rank,
            width = d(56f),
            height = rowHeight,
            fontSize = s(12f),
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "#",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Number,
            isBold = true,
            bgHighlight = summaryBg,
            onActivate = { onActivateCell("${row.id}_rank") },
            onDeactivate = onDeactivateCell,
            onValueChange = { v -> onRowChange(index, row.copy(rank = v.take(4))) }
        )

        if (editable) {
            Box(
                modifier = Modifier
                    .width(d(48f))
                    .height(rowHeight),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onRemoveRow,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove Row",
                        tint = SchoolError,
                        modifier = Modifier.size(d(16f))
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
    fontSize: TextUnit,
    align: TextAlign
) {
    Text(
        text = text,
        fontSize = fontSize,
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
    height: Dp,
    gridBorder: Color,
    bgHighlight: Color = Color.Transparent,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(bgHighlight)
            .border(0.5.dp, gridBorder.copy(alpha = 0.55f))
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun TapToEditTableCell(
    cellKey: String,
    isActive: Boolean,
    value: String,
    width: Dp,
    height: Dp,
    fontSize: TextUnit,
    gridBorder: Color,
    editable: Boolean,
    placeholder: String,
    textAlign: TextAlign,
    keyboardType: KeyboardType,
    isBold: Boolean = false,
    bgHighlight: Color = Color.Transparent,
    testTag: String? = null,
    onActivate: () -> Unit,
    onDeactivate: () -> Unit,
    onValueChange: (String) -> Unit
) {
    val textColor = MaterialTheme.colorScheme.onSurface
    val borderColor = if (isActive) SchoolPrimary else gridBorder.copy(alpha = 0.55f)
    val borderWidth = if (isActive) 1.5.dp else 0.5.dp

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(if (isActive) SchoolPrimary.copy(alpha = 0.08f) else bgHighlight)
            .border(borderWidth, borderColor)
            .then(if (editable && !isActive) Modifier.clickable(onClick = onActivate) else Modifier)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 6.dp),
        contentAlignment = if (textAlign == TextAlign.Start) Alignment.CenterStart else Alignment.Center
    ) {
        if (editable && isActive) {
            val focusRequester = remember(cellKey) { FocusRequester() }
            val focusManager = LocalFocusManager.current

            LaunchedEffect(cellKey) {
                focusRequester.requestFocus()
            }

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        onDeactivate()
                        focusManager.clearFocus()
                    }
                ),
                textStyle = TextStyle(
                    fontSize = fontSize,
                    fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    textAlign = textAlign
                ),
                cursorBrush = SolidColor(SchoolPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (textAlign == TextAlign.Start) Alignment.CenterStart else Alignment.Center
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                fontSize = fontSize * 0.9f,
                                color = SchoolMuted.copy(alpha = 0.55f),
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
            val shown = if (editable) value.ifEmpty { placeholder } else value.ifBlank { "-" }
            val shownColor = when {
                editable && value.isEmpty() -> SchoolMuted.copy(alpha = 0.55f)
                value.isNotBlank() -> textColor
                else -> SchoolMuted
            }
            Text(
                text = shown,
                fontSize = if (editable && value.isEmpty()) fontSize * 0.9f else fontSize,
                fontWeight = if (isBold && value.isNotBlank()) FontWeight.Bold else FontWeight.Medium,
                color = shownColor,
                textAlign = textAlign,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
