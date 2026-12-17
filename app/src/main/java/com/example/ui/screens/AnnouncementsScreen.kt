package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.AnnouncementEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalContext
import com.example.ui.AnnouncementMediaDownloadState
import com.example.ui.components.AnnouncementFullScreenImageDialog
import com.example.ui.components.AnnouncementPhotoAttachment
import com.example.ui.components.AnnouncementVoicePlayerBar
import com.example.ui.components.AnnouncementWordDocAttachment
import com.example.util.UiPerformanceUtils
import com.example.util.VoicePlayerManager
import com.example.util.WordDocHelper
import com.example.util.rememberFileExists

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnouncementsScreen(
    announcements: List<AnnouncementEntity>,
    photoDownloadProgressMap: Map<String, AnnouncementMediaDownloadState> = emptyMap(),
    voiceDownloadProgressMap: Map<String, AnnouncementMediaDownloadState> = emptyMap(),
    wordDownloadProgressMap: Map<String, AnnouncementMediaDownloadState> = emptyMap(),
    onDownloadPhoto: (AnnouncementEntity, Context, (String) -> Unit) -> Unit = { _, _, _ -> },
    onDownloadVoice: (AnnouncementEntity, Context, (String) -> Unit) -> Unit = { _, _, _ -> },
    onDownloadWord: (AnnouncementEntity, Context, (String) -> Unit) -> Unit = { _, _, _ -> },
    isSyncing: Boolean = false,
    onTestNotification: () -> Unit,
    onRefresh: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var previewLocalPhotoPath by remember { mutableStateOf<String?>(null) }
    var selectedGradeFilter by remember { mutableStateOf("all") }
    val filteredAnnouncements = remember(announcements, selectedGradeFilter) {
        if (selectedGradeFilter == "all") {
            announcements
        } else {
            announcements.filter { it.targetGrade == "all" || it.targetGrade == selectedGradeFilter }
        }
    }

    val voicePlayer = remember { VoicePlayerManager() }
    var playingVoiceId by remember { mutableStateOf<String?>(null) }
    var isVoicePlaying by remember { mutableStateOf(false) }
    var voiceCurrentPosMs by remember { mutableIntStateOf(0) }
    var voiceTotalDurMs by remember { mutableIntStateOf(0) }

    LaunchedEffect(playingVoiceId, isVoicePlaying) {
        if (playingVoiceId == null) {
            voiceCurrentPosMs = 0
            voiceTotalDurMs = 0
        } else {
            val durInit = voicePlayer.totalDurationMs()
            if (durInit > 0) voiceTotalDurMs = durInit
            while (isVoicePlaying && playingVoiceId != null) {
                voiceCurrentPosMs = voicePlayer.currentPositionMs()
                val dur = voicePlayer.totalDurationMs()
                if (dur > 0) voiceTotalDurMs = dur
                kotlinx.coroutines.delay(150L)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            voicePlayer.release()
        }
    }

    AnnouncementFullScreenImageDialog(
        localFilePath = previewLocalPhotoPath,
        onDismiss = { previewLocalPhotoPath = null }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("announcements_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                Text(
                    text = lang.pick("📢 ማስታወቂያዎች", "📢 Announcements"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SchoolPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = lang.pick("ለተማሪዎችና ወላጆች የተላለፉ መልዕክቶች", "Official messages for students & parents"),
                    style = MaterialTheme.typography.bodySmall,
                    color = SchoolMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onRefresh,
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE5EDFF),
                        contentColor = SchoolPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("announcements_refresh_btn")
                ) {
                    Text(
                        text = if (isSyncing) lang.pick("🔄 ...", "🔄 ...") else lang.pick("🔄 አድስ", "🔄 Sync"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onTestNotification,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SchoolPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("announcement_test_notif_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = SchoolGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lang.pick("ማሳወቂያ", "Alerts"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Student Grade Filter Strip (All, Grade 9, 10, 11, 12)
        val filterOptions = remember(lang) {
            listOf(
                "all" to lang.pick("🌐 ሁሉም", "🌐 All"),
                "9" to lang.pick("9ኛ ክፍል", "Grade 9"),
                "10" to lang.pick("10ኛ ክፍል", "Grade 10"),
                "11" to lang.pick("11ኛ ክፍል", "Grade 11"),
                "12" to lang.pick("12ኛ ክፍል", "Grade 12")
            )
        }
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filterOptions, key = { it.first }) { (gradeKey, label) ->
                val selected = selectedGradeFilter == gradeKey
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { selectedGradeFilter = gradeKey }
                        .testTag("announcements_filter_$gradeKey"),
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) SchoolPrimary else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (selected) SchoolPrimary else SchoolCardBorder)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = isSyncing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (filteredAnnouncements.isEmpty()) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 20.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, SchoolCardBorder)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Campaign,
                                        contentDescription = null,
                                        tint = SchoolMuted,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (selectedGradeFilter == "all") {
                                            lang.pick("ምንም ማስታወቂያ የለም።", "No announcements yet.")
                                        } else {
                                            lang.pick("ለ${selectedGradeFilter}ኛ ክፍል የተለቀቀ ማስታወቂያ የለም።", "No announcements for Grade $selectedGradeFilter.")
                                        },
                                        color = SchoolMuted,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val cardBorder = remember {
                    BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f))
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("announcements_list")
                ) {
                items(
                    items = filteredAnnouncements,
                    key = { it.id },
                    contentType = { "announcement_card" }
                ) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("announcement_card_${item.id}"),
                        shape = RoundedCornerShape(18.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = cardBorder
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "📢 " + item.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.padding(start = 8.dp)
                                ) {
                                    val targetText = when {
                                        item.targetGrade == "all" -> lang.pick("🎯 ለሁሉም ተማሪዎች", "🎯 All Students")
                                        item.targetSection == "all" -> lang.pick("🎯 ለ${item.targetGrade}ኛ ክፍል", "🎯 Grade ${item.targetGrade}")
                                        else -> "🎯 ${item.targetGrade}-${item.targetSection}"
                                    }
                                    Text(
                                        text = targetText,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (item.text.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = item.text,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 21.sp
                                )
                            }

                            if (!item.imageUrl.isNullOrBlank() || !item.localImagePath.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                AnnouncementPhotoAttachment(
                                    announcement = item,
                                    downloadState = photoDownloadProgressMap[item.id],
                                    thumbnailHeightDp = 200,
                                    onDownloadPhoto = {
                                        onDownloadPhoto(item, context) { localPath ->
                                            previewLocalPhotoPath = localPath
                                        }
                                    },
                                    onOpenLocalPhoto = { localPath ->
                                        previewLocalPhotoPath = localPath
                                    }
                                )
                            }

                            if (!item.voiceUrl.isNullOrBlank() || !item.localVoicePath.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                val voiceReady = rememberFileExists(item.localVoicePath, minBytes = 50L)
                                val existingVoice = if (voiceReady) item.localVoicePath else null
                                AnnouncementVoicePlayerBar(
                                    announcement = item,
                                    downloadState = voiceDownloadProgressMap[item.id],
                                    isPlaying = playingVoiceId == item.id && isVoicePlaying,
                                    isActivePlayer = playingVoiceId == item.id,
                                    currentPositionMsProvider = { if (playingVoiceId == item.id) voiceCurrentPosMs else 0 },
                                    totalDurationMsProvider = { if (playingVoiceId == item.id) voiceTotalDurMs else 0 },
                                    onPlayOrDownloadClick = {
                                        if (existingVoice != null) {
                                            voicePlayer.playOrToggle(
                                                id = item.id,
                                                filePath = existingVoice,
                                                onStateChanged = { id, playing ->
                                                    playingVoiceId = id
                                                    isVoicePlaying = playing
                                                },
                                                onError = { err ->
                                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                        } else {
                                            onDownloadVoice(item, context) { localPath ->
                                                voicePlayer.playOrToggle(
                                                    id = item.id,
                                                    filePath = localPath,
                                                    onStateChanged = { id, playing ->
                                                        playingVoiceId = id
                                                        isVoicePlaying = playing
                                                    },
                                                    onError = { err ->
                                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            }
                                        }
                                    },
                                    onSeekFraction = { frac ->
                                        val targetFile = existingVoice ?: return@AnnouncementVoicePlayerBar
                                        voicePlayer.seekToFraction(
                                            id = item.id,
                                            filePath = targetFile,
                                            fraction = frac,
                                            fallbackDurationSec = item.voiceDurationSec,
                                            onStateChanged = { id, playing ->
                                                playingVoiceId = id
                                                isVoicePlaying = playing
                                            },
                                            onError = { err ->
                                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        val estTotal = voicePlayer.totalDurationMs().takeIf { it > 0 }
                                            ?: (item.voiceDurationSec.coerceAtLeast(1) * 1000)
                                        voiceTotalDurMs = estTotal
                                        voiceCurrentPosMs = (estTotal * frac.coerceIn(0f, 0.99f)).toInt()
                                    }
                                )
                            }

                            if (!item.wordDocUrl.isNullOrBlank() || !item.localWordPath.isNullOrBlank() || !item.wordFileName.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                AnnouncementWordDocAttachment(
                                    announcement = item,
                                    downloadState = wordDownloadProgressMap[item.id],
                                    onDownloadWord = {
                                        onDownloadWord(item, context) { _ -> }
                                    },
                                    onOpenWith = { filePath, fileName ->
                                        WordDocHelper.openWordWithChooser(context, filePath, fileName)
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val dateStr = remember(item.createdAt) {
                                UiPerformanceUtils.formatDateTime(item.createdAt)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "🕒 $dateStr",
                                    fontSize = 11.sp,
                                    color = SchoolMuted
                                )
                                Text(
                                    text = lang.pick("💾 በስልክ የተቀመጠ", "💾 Saved offline"),
                                    fontSize = 11.sp,
                                    color = Color(0xFF16865B)
                                )
                            }
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "@app developer bereket melaku",
                            fontSize = 11.sp,
                            color = SchoolMuted.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}
}
