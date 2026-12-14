package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.AnnouncementEntity
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.GlassEffects
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.ui.theme.SchoolPrimaryLight
import com.example.ui.theme.ThemeMode
import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.ui.AnnouncementMediaDownloadState
import com.example.ui.components.AnnouncementFullScreenImageDialog
import com.example.ui.components.AnnouncementPhotoAttachment
import com.example.ui.components.AnnouncementVoicePlayerBar
import com.example.ui.components.AppUpdateDialog
import com.example.util.AppUpdateStatus
import com.example.util.AppUpdateUiState
import com.example.util.AppUpdater
import com.example.util.UiPerformanceUtils
import com.example.util.VoicePlayerManager
import com.example.util.rememberFileExists

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    announcements: List<AnnouncementEntity>,
    photoDownloadProgressMap: Map<String, AnnouncementMediaDownloadState> = emptyMap(),
    voiceDownloadProgressMap: Map<String, AnnouncementMediaDownloadState> = emptyMap(),
    onDownloadPhoto: (AnnouncementEntity, Context, (String) -> Unit) -> Unit = { _, _, _ -> },
    onDownloadVoice: (AnnouncementEntity, Context, (String) -> Unit) -> Unit = { _, _, _ -> },
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeChange: (ThemeMode) -> Unit = {},
    appLanguage: AppLanguage = LocalAppLanguage.current,
    onLanguageChange: (AppLanguage) -> Unit = {},
    isSyncing: Boolean = false,
    onNavigateToGrades: () -> Unit,
    onNavigateToAnnouncements: () -> Unit,
    onNavigateToRules: () -> Unit,
    onNavigateToBooks: () -> Unit,
    onNavigateToBooksForGrade: (String) -> Unit = {},
    onNavigateToUsefulLinks: () -> Unit = {},
    onNavigateToNotes: () -> Unit = {},
    onNavigateToResults: () -> Unit = {},
    onNavigateToAdmin: () -> Unit,
    onTestNotification: () -> Unit,
    appUpdateState: AppUpdateUiState = AppUpdateUiState(),
    onCheckAppUpdate: () -> Unit = {},
    onStartAppUpdateDownload: () -> Unit = {},
    onInstallAppUpdate: () -> Unit = {},
    onOpenInstallPermissionSettings: () -> Unit = {},
    onOpenAppDetailsSettings: () -> Unit = {},
    onOpenReleaseInBrowser: (String) -> Unit = {},
    onDismissAppUpdateDialog: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current

    var previewLocalPhotoPath by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

    val voicePlayer = androidx.compose.runtime.remember { VoicePlayerManager() }
    var playingVoiceId by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    var isVoicePlaying by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var voiceCurrentPosMs by androidx.compose.runtime.remember { mutableIntStateOf(0) }
    var voiceTotalDurMs by androidx.compose.runtime.remember { mutableIntStateOf(0) }

    androidx.compose.runtime.LaunchedEffect(playingVoiceId, isVoicePlaying) {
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

    AppUpdateDialog(
        updateState = appUpdateState,
        onRetryCheck = onCheckAppUpdate,
        onStartDownload = onStartAppUpdateDownload,
        onOpenPermissionSettings = onOpenInstallPermissionSettings,
        onInstallNow = onInstallAppUpdate,
        onDismiss = onDismissAppUpdateDialog,
        onOpenAppDetailsSettings = onOpenAppDetailsSettings,
        onOpenReleaseInBrowser = onOpenReleaseInBrowser
    )

    val recentAnnouncements = remember(announcements) { announcements.take(3) }

    PullToRefreshBox(
        isRefreshing = isSyncing,
        onRefresh = onRefresh,
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // ==========================================
        // 1. TOP DATA SYNC / REFRESH BANNER
        // ==========================================
        item(key = "sync_banner", contentType = "banner") {
            val syncSurface = remember(isDark) {
                if (isDark) {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF064E3B).copy(alpha = 0.65f),
                            Color(0xFF047857).copy(alpha = 0.35f),
                            Color(0xFF022C22).copy(alpha = 0.75f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFECFDF5),
                            Color(0xFFD1FAE5),
                            Color(0xFFF0FDF4)
                        )
                    )
                }
            }

            val syncBorder = remember {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color(0xFF34D399).copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.40f)
                    )
                )
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_refresh_banner_top"),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(syncSurface)
                        .border(1.dp, syncBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                color = (if (isDark) Color(0xFF10B981) else Color(0xFF059669)).copy(alpha = 0.20f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.5f)),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Sync,
                                        contentDescription = null,
                                        tint = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = appLanguage.pick("🔄 የድሮ መረጃዎችን አድስ (Sync)", "🔄 Refresh & Sync Data"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isDark) Color(0xFF34D399) else Color(0xFF047857)
                                )
                                Text(
                                    text = appLanguage.pick(
                                        "አዳዲስ ማስታወቂያዎችንና መጽሐፍትን ከሰርቨር ጋር ያመሳስሉ",
                                        "Sync latest announcements & textbooks from cloud"
                                    ),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = onRefresh,
                            enabled = !isSyncing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) Color(0xFF059669) else Color(0xFF10B981)
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("home_refresh_top_btn")
                        ) {
                            Text(
                                text = if (isSyncing) appLanguage.pick("በማደስ ላይ...", "Syncing...") else "Refresh",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // 1B. OPTIONAL TOP NEW-APP-UPDATE BANNER (Shown automatically when a newer release exists on GitHub)
        // ==========================================
        val availableUpdateRelease = appUpdateState.badgeRelease
        if (availableUpdateRelease != null) {
            item(key = "app_update_top_banner", contentType = "banner") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onCheckAppUpdate() }
                        .testTag("home_update_available_banner"),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF0C4A6E).copy(alpha = 0.72f) else Color(0xFFE0F2FE)
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.2.dp,
                        Color(0xFF0284C7).copy(alpha = 0.55f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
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
                                color = Color(0xFF0284C7).copy(alpha = 0.18f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = null,
                                        tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = appLanguage.pick(
                                        "🆕 አዲስ የአፕ Update አለ (v${availableUpdateRelease.versionName})",
                                        "🆕 New App Update Available (v${availableUpdateRelease.versionName})"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)
                                )
                                Text(
                                    text = appLanguage.pick(
                                        "ከቤትዎ ሆነው ቀጥታ ለማዘመን እዚህ ይንኩ",
                                        "Tap here to download & update directly"
                                    ),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0284C7)
                        ) {
                            Text(
                                text = appLanguage.pick("አፕዴት", "Update"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // 2. NAVIGATION GRID (Vibrant 3D Cards + Admin Portal)
        // ==========================================
        item(key = "navigation_grid", contentType = "nav_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Uniform Square Cards (2x2 Grid)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HomeMenuCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.School,
                        accentColor = Color(0xFF2563EB), // Vibrant Royal Blue
                        tagText = "Grades 9-12",
                        title = appLanguage.pick("ተማሪዎች", "Students"),
                        subtitle = appLanguage.pick(
                            "የተማሪዎች ክፍሎች እና ስም ዝርዝር ይመልከቱ",
                            "View student classes and name lists"
                        ),
                        testTag = "menu_students",
                        isDark = isDark,
                        onClick = onNavigateToGrades
                    )
                    HomeMenuCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Campaign,
                        accentColor = Color(0xFFF59E0B), // Vibrant Amber / Tangerine
                        tagText = appLanguage.pick("ዜናና መረጃ", "News & Alerts"),
                        title = appLanguage.pick("ማስታወቂያዎች", "Announcements"),
                        subtitle = appLanguage.pick("የትምህርት ቤት ዜና", "School notices & media"),
                        testTag = "menu_announcements",
                        isDark = isDark,
                        onClick = onNavigateToAnnouncements
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HomeMenuCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Gavel,
                        accentColor = Color(0xFF10B981), // Emerald Mint
                        tagText = appLanguage.pick("ደንቦች", "Rules"),
                        title = appLanguage.pick("የትምህርት ቤት ህጎች", "School Rules"),
                        subtitle = appLanguage.pick(
                            "ደንቦችንና መመሪያዎችን ያንብቡ",
                            "Read regulations & guidelines"
                        ),
                        testTag = "menu_rules",
                        isDark = isDark,
                        onClick = onNavigateToRules
                    )
                    // Dedicated Square Books Card with Grade 9-12 inside
                    BookSquareCardWithGrades(
                        modifier = Modifier.weight(1f),
                        accentColor = Color(0xFF0284C7), // Vibrant Cyan / Sky
                        isDark = isDark,
                        appLanguage = appLanguage,
                        onOpenAllBooks = onNavigateToBooks,
                        onSelectGrade = onNavigateToBooksForGrade
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HomeMenuCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Language,
                        accentColor = Color(0xFF0D9488), // Ocean Teal
                        tagText = "Links",
                        title = appLanguage.pick("ጠቃሚ ሊንኮች", "Useful Links"),
                        subtitle = appLanguage.pick(
                            "የፈተና ውጤት፣ ቴሌግራም",
                            "Exam results, official portals"
                        ),
                        testTag = "menu_useful_links",
                        isDark = isDark,
                        onClick = onNavigateToUsefulLinks
                    )
                    HomeMenuCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.EditNote,
                        accentColor = Color(0xFFEA580C), // Vibrant Burnt Orange
                        tagText = "Note Book",
                        title = appLanguage.pick("Notes / ኖት ቡክ", "Student Notebook"),
                        subtitle = appLanguage.pick(
                            "የግል ማስታወሻ መጻፊያ",
                            "Personal study notes"
                        ),
                        testTag = "menu_notes",
                        isDark = isDark,
                        onClick = onNavigateToNotes
                    )
                }

                // Compact Side-by-Side Row: Student Results + In-App Update
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudentResultsWideCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        appLanguage = appLanguage,
                        isDark = isDark,
                        onClick = onNavigateToResults
                    )

                    AppUpdateWideCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        updateState = appUpdateState,
                        appLanguage = appLanguage,
                        isDark = isDark,
                        onClick = onCheckAppUpdate
                    )
                }

                AdminPortalWideCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = Color(0xFF7C3AED), // Royal Violet
                    tagText = appLanguage.pick("መምህራን እና አስተዳደር", "Teachers & Admin"),
                    title = "Admin Portal",
                    subtitle = appLanguage.pick(
                        "ለመምህራን (ስም ጠሪ) እና ለትምህርት ቤት አስተዳደር",
                        "Homeroom teachers & School administration"
                    ),
                    testTag = "menu_admin",
                    isDark = isDark,
                    onClick = onNavigateToAdmin
                )
            }
        }

        // ==========================================
        // 3. RECENT ANNOUNCEMENTS (3D Glass Cards)
        // ==========================================
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(0.9f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "📢", fontSize = 16.sp)
                    Text(
                        text = appLanguage.pick("የቅርብ ጊዜ ማስታወቂያዎች", "Recent Announcements"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1.1f, fill = false)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onNavigateToAnnouncements() }
                        .testTag("home_view_all_announcements_btn")
                ) {
                    Text(
                        text = appLanguage.pick(
                            "ሁሉን ማስታወቂያ ይህንን ነክተው ይመልከቱ",
                            "Tap here to view all announcements →"
                        ),
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (recentAnnouncements.isEmpty()) {
            item(key = "empty_ann", contentType = "empty") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GlassEffects.surfaceBrush(isDark = isDark, accent = Color(0xFFF59E0B)))
                            .border(1.dp, GlassEffects.borderBrush(isDark = isDark, accent = Color(0xFFF59E0B)), RoundedCornerShape(16.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = appLanguage.pick(
                                "አዲስ ማስታወቂያ ሲኖር እዚህ ይታያል።",
                                "New announcements will appear here."
                            ),
                            color = SchoolMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(
                items = recentAnnouncements,
                key = { it.id },
                contentType = { "announcement_item" }
            ) { item ->
                val voiceReady = rememberFileExists(item.localVoicePath, minBytes = 50L)
                val existingVoice = if (voiceReady) item.localVoicePath else null
                AnnouncementItemCard(
                    announcement = item,
                    isDark = isDark,
                    photoDownloadState = photoDownloadProgressMap[item.id],
                    voiceDownloadState = voiceDownloadProgressMap[item.id],
                    isVoicePlaying = playingVoiceId == item.id && isVoicePlaying,
                    isActiveVoicePlayer = playingVoiceId == item.id,
                    voiceCurrentPosMsProvider = { if (playingVoiceId == item.id) voiceCurrentPosMs else 0 },
                    voiceTotalDurMsProvider = { if (playingVoiceId == item.id) voiceTotalDurMs else 0 },
                    onDownloadPhoto = {
                        onDownloadPhoto(item, context) { localPath ->
                            previewLocalPhotoPath = localPath
                        }
                    },
                    onOpenLocalPhoto = { localPath ->
                        previewLocalPhotoPath = localPath
                    },
                    onVoicePlayOrDownload = {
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
                    onVoiceSeekFraction = { frac ->
                        val targetFile = existingVoice ?: return@AnnouncementItemCard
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
        }

        // ==========================================
        // 8. FOOTER WITH DEVELOPER SIGNATURE
        // ==========================================
        item(key = "home_footer", contentType = "footer") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = (if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)).copy(alpha = 0.85f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = "🏫", fontSize = 12.sp)
                        Text(
                            text = "Wag Sium Admasu School Management",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "⭐ @app developer bereket melaku ⭐",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}
}

// ==========================================
// 3D Elevated Menu Card Component (Colorful & Fast, No Glassmorphism)
// ==========================================
@Composable
fun HomeMenuCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    accentColor: Color,
    tagText: String = "",
    title: String,
    subtitle: String,
    testTag: String,
    isDark: Boolean = false,
    onClick: () -> Unit
) {
    val cardSurface = if (isDark) {
        Color(0xFF1E293B)
    } else {
        Color(0xFFFFFFFF)
    }

    val cardBorder = if (isDark) {
        Color(0xFF334155)
    } else {
        Color(0xFFE2E8F0)
    }

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Vibrant Raised Icon Emblem
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .background(accentColor, RoundedCornerShape(16.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // Mini pill or arrow indicator
                    if (tagText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accentColor.copy(alpha = 0.14f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = tagText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.12f),
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.ArrowForward,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = title,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ==========================================
// 3D Elevated Announcement Item Card (No Glass, Pure Speed)
// ==========================================
@Composable
fun AnnouncementItemCard(
    announcement: AnnouncementEntity,
    isDark: Boolean = false,
    modifier: Modifier = Modifier,
    photoDownloadState: AnnouncementMediaDownloadState? = null,
    voiceDownloadState: AnnouncementMediaDownloadState? = null,
    isVoicePlaying: Boolean = false,
    isActiveVoicePlayer: Boolean = false,
    voiceCurrentPosMsProvider: () -> Int = { 0 },
    voiceTotalDurMsProvider: () -> Int = { 0 },
    onDownloadPhoto: () -> Unit = {},
    onOpenLocalPhoto: (String) -> Unit = {},
    onVoicePlayOrDownload: () -> Unit = {},
    onVoiceSeekFraction: (Float) -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val cardSurface = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("announcement_item_${announcement.id}"),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "📢 " + announcement.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        val audience = when {
                            announcement.targetGrade == "all" -> lang.pick("ለሁሉም", "All")
                            announcement.targetSection == "all" -> lang.pick("ለ${announcement.targetGrade}ኛ ክፍል", "Grade ${announcement.targetGrade}")
                            else -> "${announcement.targetGrade}-${announcement.targetSection}"
                        }
                        Text(
                            text = audience,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                if (announcement.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = announcement.text,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!announcement.imageUrl.isNullOrBlank() || !announcement.localImagePath.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AnnouncementPhotoAttachment(
                        announcement = announcement,
                        downloadState = photoDownloadState,
                        thumbnailHeightDp = 150,
                        onDownloadPhoto = onDownloadPhoto,
                        onOpenLocalPhoto = onOpenLocalPhoto
                    )
                }

                if (!announcement.voiceUrl.isNullOrBlank() || !announcement.localVoicePath.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AnnouncementVoicePlayerBar(
                        announcement = announcement,
                        downloadState = voiceDownloadState,
                        isPlaying = isVoicePlaying,
                        isActivePlayer = isActiveVoicePlayer,
                        currentPositionMsProvider = voiceCurrentPosMsProvider,
                        totalDurationMsProvider = voiceTotalDurMsProvider,
                        onPlayOrDownloadClick = onVoicePlayOrDownload,
                        onSeekFraction = onVoiceSeekFraction
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val dateStr = remember(announcement.createdAt) {
                    UiPerformanceUtils.formatShortDate(announcement.createdAt)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "🕒 $dateStr",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = SchoolMuted
                    )
                }
            }
        }
    }
}

// ==========================================
// 3D Elevated Square Books Card with Grade 9-12 Inside
// ==========================================
@Composable
fun BookSquareCardWithGrades(
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFF0284C7),
    isDark: Boolean = false,
    appLanguage: AppLanguage = LocalAppLanguage.current,
    onOpenAllBooks: () -> Unit,
    onSelectGrade: (String) -> Unit
) {
    val cardSurface = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onOpenAllBooks() }
            .testTag("menu_books"),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Vibrant Raised Icon Emblem
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(accentColor, RoundedCornerShape(14.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "PDF Books",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = appLanguage.pick("የተማሪዎች መጽሐፍት", "Student Textbooks"),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = appLanguage.pick("ከ9ኛ–12ኛ መጽሐፍት", "Grades 9–12 Textbooks"),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Grades 9, 10, 11, 12 decorative badges (tapping card always opens Grade selection cleanly)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("9", "10", "11", "12").forEach { g ->
                        val chipColor = when (g) {
                            "9" -> Color(0xFF2563EB)
                            "10" -> Color(0xFF059669)
                            "11" -> Color(0xFFD97706)
                            "12" -> Color(0xFF7C3AED)
                            else -> accentColor
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_grade_chip_$g"),
                            shape = RoundedCornerShape(8.dp),
                            color = chipColor,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = appLanguage.pick("${g}ኛ", "G$g"),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 3D Elevated Full-Width Student Results Card (Code-Only Lookup)
// ==========================================
@Composable
fun StudentResultsWideCard(
    modifier: Modifier = Modifier,
    appLanguage: AppLanguage = LocalAppLanguage.current,
    isDark: Boolean = false,
    onClick: () -> Unit
) {
    val accentColor = Color(0xFF0284C7)
    val cardSurface = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) accentColor.copy(alpha = 0.50f) else accentColor.copy(alpha = 0.35f)

    Card(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("menu_student_results"),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(accentColor, RoundedCornerShape(9.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Assessment,
                    contentDescription = appLanguage.pick("የተማሪ ውጤት", "Student Results"),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = appLanguage.pick("የተማሪ ውጤት", "Student Results"),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accentColor.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            accentColor.copy(alpha = 0.35f)
                        )
                    ) {
                        Text(
                            text = appLanguage.pick("በኮድ እይ", "By Code"),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

// ==========================================
// 3D Elevated Full-Width Horizontal Admin Portal Card
// ==========================================
@Composable
fun AdminPortalWideCard(
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFF7C3AED),
    tagText: String = "Admin Only",
    title: String = "Admin Portal",
    subtitle: String = "የአስተዳደር መቆጣጠሪያ",
    testTag: String = "menu_admin",
    isDark: Boolean = false,
    onClick: () -> Unit
) {
    val cardSurface = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) accentColor.copy(alpha = 0.45f) else accentColor.copy(alpha = 0.30f)

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Vibrant Raised Royal Violet Icon Emblem
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .background(accentColor, RoundedCornerShape(16.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (tagText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accentColor.copy(alpha = 0.14f),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    accentColor.copy(alpha = 0.35f)
                                )
                            ) {
                                Text(
                                    text = tagText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.30f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// Compact Slim In-App Update Card (GitHub Releases 1%-100%)
// ==========================================
@Composable
fun AppUpdateWideCard(
    modifier: Modifier = Modifier,
    updateState: AppUpdateUiState,
    appLanguage: AppLanguage = LocalAppLanguage.current,
    isDark: Boolean = false,
    onClick: () -> Unit
) {
    val hasAvailable = updateState.badgeRelease != null
    val status = updateState.status
    val accentColor = if (hasAvailable) Color(0xFF0284C7) else Color(0xFF059669)
    val cardSurface = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
    val cardBorder = if (hasAvailable) {
        accentColor.copy(alpha = 0.60f)
    } else if (isDark) {
        accentColor.copy(alpha = 0.40f)
    } else {
        accentColor.copy(alpha = 0.28f)
    }

    val ctx = LocalContext.current
    val currentVer = remember(ctx) { AppUpdater.getCurrentVersionInfo(ctx).second }
    val tagText = when (status) {
        is AppUpdateStatus.Downloading -> "${status.progressPercent}%"
        is AppUpdateStatus.ReadyToInstall -> appLanguage.pick("100% ጫን", "Install")
        else -> if (hasAvailable) {
            appLanguage.pick("አዲስ v${updateState.badgeRelease?.versionName}", "New v${updateState.badgeRelease?.versionName}")
        } else {
            "v$currentVer"
        }
    }

    Card(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("menu_app_update"),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = androidx.compose.foundation.BorderStroke(if (hasAvailable) 1.5.dp else 1.dp, cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(accentColor, RoundedCornerShape(9.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = appLanguage.pick("አፑን አፕዴት አድርግ", "Update App"),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = appLanguage.pick("አፑን አፕዴት", "Update App"),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accentColor.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            accentColor.copy(alpha = 0.35f)
                        )
                    ) {
                        Text(
                            text = tagText,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}
