package com.example.ui.components

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HomeroomArchiveRow
import com.example.data.local.SubjectStudentRow
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.ui.theme.SchoolSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Full-screen spreadsheet container with Auto-Rotate + manual Rotate toggle,
 * crisp layout-based Zoom (- / + & 2-finger pinch), IME-aware scrolling, and pinned top actions.
 */
@Composable
fun FullScreenSubjectSpreadsheet(
    title: String,
    subtitle: String,
    rows: List<SubjectStudentRow>,
    editable: Boolean,
    isLocked: Boolean,
    isCloudBusy: Boolean = false,
    onAddRow: () -> Unit = {},
    onImportRoster: (() -> Unit)? = null,
    rosterCount: Int = 0,
    onRowChange: (index: Int, updated: SubjectStudentRow) -> Unit = { _, _ -> },
    onRemoveRow: (index: Int) -> Unit = {},
    onSaveDraft: () -> Unit = {},
    onPublish: () -> Unit = {},
    onBeforeRotate: () -> Unit = {},
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    var zoomScale by rememberSaveable { mutableFloatStateOf(1f) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    FullScreenSpreadsheetChrome(
        title = title,
        subtitle = "$subtitle • ${rows.size} ተማሪዎች",
        editable = editable,
        isLocked = isLocked,
        isCloudBusy = isCloudBusy,
        zoomScale = zoomScale,
        onZoomChange = { zoomScale = it.coerceIn(0.75f, 1.65f) },
        onAddRow = onAddRow,
        canAddRow = editable && rows.size < 120,
        onImportRoster = onImportRoster,
        rosterCount = rosterCount,
        onSaveDraft = onSaveDraft,
        onPublish = onPublish,
        onBeforeRotate = onBeforeRotate,
        onClose = onClose
    ) {
        SubjectGradeSpreadsheetTable(
            rows = rows,
            editable = editable,
            zoomScale = zoomScale,
            isFullScreen = true,
            listState = listState,
            onRowFocused = { rowIdx ->
                scope.launch {
                    delay(220L)
                    listState.animateScrollToItem((rowIdx - 1).coerceAtLeast(0))
                }
            },
            onRowChange = onRowChange,
            onRemoveRow = onRemoveRow,
            footerContent = if (editable && rows.size < 120) {
                {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        OutlinedButton(
                            onClick = onAddRow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("fullscreen_footer_add_row_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "➕ ተማሪ ጨምር (${rows.size})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else null
        )
    }
}

@Composable
fun FullScreenHomeroomSpreadsheet(
    title: String,
    subtitle: String,
    subjects: List<String>,
    rows: List<HomeroomArchiveRow>,
    editable: Boolean,
    isLocked: Boolean,
    isCloudBusy: Boolean = false,
    onAddRow: () -> Unit = {},
    onImportRoster: (() -> Unit)? = null,
    rosterCount: Int = 0,
    onAutoRank: (() -> Unit)? = null,
    onRemoveSubject: (String) -> Unit = {},
    onRowChange: (index: Int, updated: HomeroomArchiveRow) -> Unit = { _, _ -> },
    onRemoveRow: (index: Int) -> Unit = {},
    onSaveDraft: () -> Unit = {},
    onPublish: () -> Unit = {},
    onBeforeRotate: () -> Unit = {},
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    var zoomScale by rememberSaveable { mutableFloatStateOf(1f) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    FullScreenSpreadsheetChrome(
        title = title,
        subtitle = "$subtitle • ${subjects.size} ትምህርት • ${rows.size} ተማሪ",
        editable = editable,
        isLocked = isLocked,
        isCloudBusy = isCloudBusy,
        zoomScale = zoomScale,
        onZoomChange = { zoomScale = it.coerceIn(0.75f, 1.65f) },
        onAddRow = onAddRow,
        canAddRow = editable && rows.size < 120,
        onImportRoster = onImportRoster,
        rosterCount = rosterCount,
        onAutoRank = onAutoRank,
        onSaveDraft = onSaveDraft,
        onPublish = onPublish,
        onBeforeRotate = onBeforeRotate,
        onClose = onClose
    ) {
        HomeroomArchiveSpreadsheetTable(
            subjects = subjects,
            rows = rows,
            editable = editable,
            zoomScale = zoomScale,
            isFullScreen = true,
            listState = listState,
            onRowFocused = { rowIdx ->
                scope.launch {
                    delay(220L)
                    listState.animateScrollToItem((rowIdx - 1).coerceAtLeast(0))
                }
            },
            onRemoveSubject = onRemoveSubject,
            onRowChange = onRowChange,
            onRemoveRow = onRemoveRow,
            footerContent = if (editable && rows.size < 120) {
                {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        OutlinedButton(
                            onClick = onAddRow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("fullscreen_footer_add_row_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "➕ ተማሪ ጨምር (${rows.size})",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else null
        )
    }
}

@Composable
private fun FullScreenSpreadsheetChrome(
    title: String,
    subtitle: String,
    editable: Boolean,
    isLocked: Boolean,
    isCloudBusy: Boolean,
    zoomScale: Float,
    onZoomChange: (Float) -> Unit,
    onAddRow: () -> Unit,
    canAddRow: Boolean,
    onImportRoster: (() -> Unit)? = null,
    rosterCount: Int = 0,
    onAutoRank: (() -> Unit)? = null,
    onSaveDraft: () -> Unit,
    onPublish: () -> Unit,
    onBeforeRotate: () -> Unit = {},
    onClose: () -> Unit,
    tableContent: @Composable () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    // 0 = Auto-Rotate, 1 = Landscape, 2 = Portrait
    var orientationMode by rememberSaveable { mutableIntStateOf(0) }

    DisposableEffect(orientationMode) {
        if (activity != null) {
            activity.requestedOrientation = when (orientationMode) {
                1 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                2 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                else -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
            }
        }
        onDispose {
            if (activity != null && !activity.isChangingConfigurations) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("fullscreen_spreadsheet_overlay")
    ) {
        // Pinned Top Navigation + Zoom + Rotate Strip (always stays above keyboard)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onClose)
                            .testTag("fullscreen_table_back_btn"),
                        shape = RoundedCornerShape(10.dp),
                        color = SchoolPrimary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, SchoolPrimary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "ከሰንጠረዥ ውጣ / ተመለስ",
                                tint = SchoolPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "ውጣ",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SchoolPrimary
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SchoolPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isLocked) "🔒 $subtitle" else subtitle,
                            fontSize = 10.sp,
                            color = if (isLocked) Color(0xFFB45309) else SchoolMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Zoom Out
                    IconButton(
                        onClick = { onZoomChange(zoomScale - 0.15f) },
                        enabled = zoomScale > 0.76f,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("fullscreen_zoom_out_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ZoomOut,
                            contentDescription = "Zoom Out",
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = "${(zoomScale * 100).roundToInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SchoolPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onZoomChange(1f) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    )

                    // Zoom In
                    IconButton(
                        onClick = { onZoomChange(zoomScale + 0.15f) },
                        enabled = zoomScale < 1.64f,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("fullscreen_zoom_in_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ZoomIn,
                            contentDescription = "Zoom In",
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Rotate Toggle (Auto <-> Landscape <-> Portrait)
                    Surface(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onBeforeRotate()
                                orientationMode = (orientationMode + 1) % 3
                            }
                            .testTag("fullscreen_rotate_btn"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (orientationMode != 0) Color(0xFF0284C7) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, SchoolCardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ScreenRotation,
                                contentDescription = "ስክሪን አዙር",
                                tint = if (orientationMode != 0) Color.White else SchoolPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when (orientationMode) {
                                    1 -> "ጎን"
                                    2 -> "ቋሚ"
                                    else -> "አዙር"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (orientationMode != 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Second compact strip: Pinned top actions (+ Add, Auto Rank, Save Draft, Publish)
                if (editable) {
                    val actionScroll = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(actionScroll)
                            .padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onAddRow,
                            enabled = canAddRow,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .testTag("fullscreen_add_row_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+ ተማሪ ጨምር", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        if (onImportRoster != null) {
                            OutlinedButton(
                                onClick = onImportRoster,
                                enabled = canAddRow,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("fullscreen_import_roster_btn")
                            ) {
                                Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (rosterCount > 0) "ከዝርዝር አስገባ ($rosterCount)" else "ከዝርዝር አስገባ",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (onAutoRank != null) {
                            OutlinedButton(
                                onClick = onAutoRank,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .testTag("fullscreen_auto_rank_btn")
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ደረጃ አስላ", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = onSaveDraft,
                            enabled = !isCloudBusy,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .testTag("fullscreen_save_draft_btn")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("💾 ሴቭ አድርግ", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onPublish,
                            enabled = !isCloudBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SchoolSuccess),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .testTag("fullscreen_publish_btn")
                        ) {
                            if (isCloudBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                                Spacer(modifier = Modifier.width(5.dp))
                            } else {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                            }
                            Text("🚀 ፐብሊሽ / ፖስት", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (isLocked) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFEF3C7))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(15.dp))
                        Text(
                            text = "ተልኮ ተቆልፏል • በ2 ጣት ዞም ማድረግ ወይም ስክሪን ማዞር ይችላሉ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF92400E)
                        )
                    }
                }
                HorizontalDivider(color = SchoolCardBorder)
            }
        }

        // Full-Screen Spreadsheet Area with smooth 2-finger pinch-to-zoom support
        val currentZoom by rememberUpdatedState(zoomScale)
        val currentOnZoomChange by rememberUpdatedState(onZoomChange)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount >= 2) {
                                val zoomChange = event.calculateZoom()
                                if (kotlin.math.abs(zoomChange - 1f) > 0.01f) {
                                    currentOnZoomChange((currentZoom * zoomChange).coerceIn(0.75f, 1.65f))
                                    event.changes.forEach { it.consume() }
                                }
                            }
                            if (event.changes.none { it.pressed }) break
                        }
                    }
                }
        ) {
            tableContent()
        }
    }
}
