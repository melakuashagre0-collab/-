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
    val headerHeight = d(44f).coerceAtLeast(44.dp)
    val wIndex = d(42f)
    val wName = d(172f)
    val wSex = d(54f)
    val wAge = d(54f)
    val wT1 = d(58f)
    val wT2 = d(58f)
    val wGrp = d(64f)
    val wT3 = d(60f)
    val wT4 = d(60f)
    val w40 = d(62f)
    val w60 = d(62f)
    val w100 = d(68f)
    val wDel = if (editable) d(48f).coerceAtLeast(48.dp) else 0.dp
    val totalTableWidth = wIndex + wName + wSex + wAge + wT1 + wT2 + wGrp + wT3 + wT4 + w40 + w60 + w100 + wDel
    val headerDivider = Color.White.copy(alpha = 0.28f)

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
            // Sticky Header Row with straight vertical borders matching body cells
            Row(
                modifier = Modifier
                    .width(totalTableWidth)
                    .height(headerHeight)
                    .background(headerBg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableHeaderCell("ተ.ቁ", wIndex, s(11f), TextAlign.Center, headerDivider)
                TableHeaderCell("የተማሪ ስም (Name)", wName, s(11f), TextAlign.Start, headerDivider)
                TableHeaderCell("ጾታ", wSex, s(11f), TextAlign.Center, headerDivider)
                TableHeaderCell("ዕድሜ", wAge, s(11f), TextAlign.Center, headerDivider)
                TableHeaderCell("T1 /5", wT1, s(11f), TextAlign.Center, headerDivider)
                TableHeaderCell("T2 /5", wT2, s(11f), TextAlign.Center, headerDivider)
                TableHeaderCell("Grp /10", wGrp, s(11f), TextAlign.Center, headerDivider)
                TableHeaderCell("T3 /10", wT3, s(11f), TextAlign.Center, headerDivider)
                TableHeaderCell("T4 /10", wT4, s(11f), TextAlign.Center, headerDivider)
                TableHeaderCell("40%", w40, s(11f), TextAlign.Center, headerDivider)
                TableHeaderCell("60%", w60, s(11f), TextAlign.Center, headerDivider)
                TableHeaderCell("100%", w100, s(11f), TextAlign.Center, headerDivider)
                if (editable) {
                    TableHeaderCell("", wDel, s(11f), TextAlign.Center, headerDivider)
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
                            isDark = isDark,
                            bg = if (index % 2 == 0) rowEvenBg else rowOddBg,
                            gridBorder = gridBorder,
                            summaryBg = summaryBg,
                            rowHeight = rowHeight,
                            totalTableWidth = totalTableWidth,
                            wDel = wDel,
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
    isDark: Boolean,
    bg: Color,
    gridBorder: Color,
    summaryBg: Color,
    rowHeight: Dp,
    totalTableWidth: Dp,
    wDel: Dp,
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
            .width(totalTableWidth)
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
                color = when {
                    row.total100.isBlank() -> SchoolMuted
                    isDark -> Color(0xFF34D399)
                    else -> Color(0xFF047857)
                },
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sub_row_${index}_100")
            )
        }

        if (editable) {
            Box(
                modifier = Modifier
                    .width(wDel)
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
    val summaryHeaderTint = Color(0xFF0F172A).copy(alpha = 0.24f)
    val headerDivider = Color.White.copy(alpha = 0.28f)
    val rowEvenBg = if (isDark) Color(0xFF0F172A) else Color.White
    val rowOddBg = if (isDark) Color(0xFF1E293B).copy(alpha = 0.65f) else Color(0xFFF8FAFC)
    val gridBorder = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)

    // Distinct high-contrast non-blue backgrounds & crisp text for Total, Avg, Rank (visible in both Light & Dark themes)
    val totalBg = if (isDark) Color(0xFF3F2E18) else Color(0xFFFEF3C7)
    val totalTextColor = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E)
    val avgBg = if (isDark) Color(0xFF133A2E) else Color(0xFFDCFCE7)
    val avgTextColor = if (isDark) Color(0xFF6EE7B7) else Color(0xFF065F46)
    val rankBg = if (isDark) Color(0xFF3B214A) else Color(0xFFF3E8FF)
    val rankTextColor = if (isDark) Color.White else Color(0xFF5B21B6)

    var activeCellKey by remember { mutableStateOf<String?>(null) }
    val rowHeight = d(48f).coerceAtLeast(40.dp)
    val headerHeight = d(48f).coerceAtLeast(48.dp)
    val wIndex = d(42f)
    val wName = d(172f)
    val wSubj = d(120f)
    val wTotal = d(76f)
    val wAvg = d(68f)
    val wRank = d(60f)
    val wDel = if (editable) d(48f).coerceAtLeast(48.dp) else 0.dp
    val totalTableWidth = wIndex + wName + (wSubj * subjects.size) + wTotal + wAvg + wRank + wDel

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
                    .height(headerHeight)
                    .background(headerBg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableHeaderCell("ተ.ቁ", wIndex, s(11f), TextAlign.Center, headerDivider)
                TableHeaderCell("የተማሪ ስም (Student)", wName, s(11f), TextAlign.Start, headerDivider)
                subjects.forEach { subject ->
                    Box(
                        modifier = Modifier
                            .width(wSubj)
                            .fillMaxHeight()
                            .border(0.5.dp, headerDivider)
                            .testTag("hr_subj_header_$subject")
                    ) {
                        Text(
                            text = subject,
                            fontSize = s(10.5f),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth()
                                .padding(
                                    start = 6.dp,
                                    end = if (editable && subjects.size > 1) 24.dp else 6.dp
                                )
                        )
                        if (editable && subjects.size > 1) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .minimumInteractiveComponentSize()
                                    .clickable { onRemoveSubject(subject) }
                                    .testTag("hr_remove_subj_$subject"),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove $subject",
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .size(d(14f))
                                )
                            }
                        }
                    }
                }
                TableHeaderCell("Total", wTotal, s(11f), TextAlign.Center, headerDivider, summaryHeaderTint)
                TableHeaderCell("Avg", wAvg, s(11f), TextAlign.Center, headerDivider, summaryHeaderTint)
                TableHeaderCell("Rank", wRank, s(11f), TextAlign.Center, headerDivider, summaryHeaderTint)
                if (editable) {
                    TableHeaderCell("", wDel, s(11f), TextAlign.Center, headerDivider)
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
                            totalBg = totalBg,
                            totalTextColor = totalTextColor,
                            avgBg = avgBg,
                            avgTextColor = avgTextColor,
                            rankBg = rankBg,
                            rankTextColor = rankTextColor,
                            rowHeight = rowHeight,
                            totalTableWidth = totalTableWidth,
                            wIndex = wIndex,
                            wName = wName,
                            wSubj = wSubj,
                            wTotal = wTotal,
                            wAvg = wAvg,
                            wRank = wRank,
                            wDel = wDel,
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
    totalBg: Color,
    totalTextColor: Color,
    avgBg: Color,
    avgTextColor: Color,
    rankBg: Color,
    rankTextColor: Color,
    rowHeight: Dp,
    totalTableWidth: Dp,
    wIndex: Dp,
    wName: Dp,
    wSubj: Dp,
    wTotal: Dp,
    wAvg: Dp,
    wRank: Dp,
    wDel: Dp,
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
            .width(totalTableWidth)
            .background(bg)
            .border(0.5.dp, gridBorder.copy(alpha = 0.7f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TableCellBox(wIndex, rowHeight, gridBorder) {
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
            width = wName,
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
                width = wSubj,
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

        TableCellBox(wTotal, rowHeight, gridBorder, bgHighlight = totalBg) {
            Text(
                text = row.totalScore.ifBlank { "-" },
                fontSize = s(12f),
                fontWeight = FontWeight.ExtraBold,
                color = if (row.totalScore.isNotBlank()) totalTextColor else SchoolMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hr_row_${index}_total")
            )
        }

        TableCellBox(wAvg, rowHeight, gridBorder, bgHighlight = avgBg) {
            Text(
                text = row.averageScore.ifBlank { "-" },
                fontSize = s(12f),
                fontWeight = FontWeight.ExtraBold,
                color = if (row.averageScore.isNotBlank()) avgTextColor else SchoolMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hr_row_${index}_avg")
            )
        }

        TapToEditTableCell(
            cellKey = "${row.id}_rank",
            isActive = editable && activeCellKey == "${row.id}_rank",
            value = row.rank,
            width = wRank,
            height = rowHeight,
            fontSize = s(12f),
            gridBorder = gridBorder,
            editable = editable,
            placeholder = "#",
            textAlign = TextAlign.Center,
            keyboardType = KeyboardType.Number,
            isBold = true,
            bgHighlight = rankBg,
            valueTextColor = rankTextColor,
            testTag = "hr_row_${index}_rank",
            onActivate = { onActivateCell("${row.id}_rank") },
            onDeactivate = onDeactivateCell,
            onValueChange = { v -> onRowChange(index, row.copy(rank = v.take(4))) }
        )

        if (editable) {
            Box(
                modifier = Modifier
                    .width(wDel)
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
    align: TextAlign,
    borderColor: Color = Color.White.copy(alpha = 0.28f),
    bgTint: Color = Color.Transparent
) {
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(bgTint)
            .border(0.5.dp, borderColor)
            .padding(horizontal = 4.dp),
        contentAlignment = if (align == TextAlign.Start) Alignment.CenterStart else Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = align,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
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
    valueTextColor: Color? = null,
    testTag: String? = null,
    onActivate: () -> Unit,
    onDeactivate: () -> Unit,
    onValueChange: (String) -> Unit
) {
    val textColor = valueTextColor ?: MaterialTheme.colorScheme.onSurface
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
                                color = SchoolMuted.copy(alpha = 0.65f),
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
                editable && value.isEmpty() -> SchoolMuted.copy(alpha = 0.65f)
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
