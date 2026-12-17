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
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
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
import com.example.ui.components.AnnouncementWordDocAttachment
import com.example.ui.components.AppUpdateDialog
import com.example.util.AppUpdateStatus
import com.example.util.AppUpdateUiState
import com.example.util.AppUpdater
import com.example.util.UiPerformanceUtils
import com.example.util.VoicePlayerManager
import com.example.util.WordDocHelper
import com.example.util.rememberFileExists

private val CompactHomeTextStyle = TextStyle(
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    announcements: List<AnnouncementEntity>,
    photoDownloadProgressMap: Map<String, AnnouncementMediaDownloadState> = emptyMap(),
    voiceDownloadProgressMap: Map<String, AnnouncementMediaDownloadState> = emptyMap(),
    wordDownloadProgressMap: Map<String, AnnouncementMediaDownloadState> = emptyMap(),
    onDownloadPhoto: (AnnouncementEntity, Context, (String) -> Unit) -> Unit = { _, _, _ -> },
    onDownloadVoice: (AnnouncementEntity, Context, (String) -> Unit) -> Unit = { _, _, _ -> },
    onDownloadWord: (AnnouncementEntity, Context, (String) -> Unit) -> Unit = { _, _, _ -> },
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

    val recentAnnouncements = remember(announcements) { announcements.take(1) }

    PullToRefreshBox(
        isRefreshing = isSyncing,
        onRefresh = onRefresh,
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                shape = RoundedCornerShape(17.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(syncSurface)
                        .border(1.dp, syncBorder, RoundedCornerShape(17.dp))
                        .padding(horizontal = 13.dp, vertical = 9.dp)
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
                                modifier = Modifier.size(35.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Sync,
                                        contentDescription = null,
                                        tint = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = appLanguage.pick("🔄 የድሮ መረጃዎችን አድስ (Sync)", "🔄 Refresh & Sync Data"),
                                    style = CompactHomeTextStyle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                    color = if (isDark) Color(0xFF34D399) else Color(0xFF047857),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = appLanguage.pick(
                                        "አዳዲስ ማስታወቂያዎችንና መጽሐፍትን ከሰርቨር ጋር ያመሳስሉ",
                                        "Sync new notices & books with server"
                                    ),
                                    style = CompactHomeTextStyle,
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.5.sp,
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
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp),
                            modifier = Modifier.testTag("home_refresh_top_btn")
                        ) {
                            Text(
                                text = if (isSyncing) appLanguage.pick("በማደስ...", "Syncing...") else "Refresh",
                                style = CompactHomeTextStyle,
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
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
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onCheckAppUpdate() }
                        .testTag("home_update_available_banner"),
                    shape = RoundedCornerShape(12.dp),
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
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF0284C7).copy(alpha = 0.18f),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = null,
                                        tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                        modifier = Modifier.size(15.dp)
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
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp,
                                    color = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = appLanguage.pick(
                                        "ከቤትዎ ሆነው ቀጥታ ለማዘመን እዚህ ይንኩ",
                                        "Tap here to download & update directly"
                                    ),
                                    fontSize = 9.5.sp,
                                    lineHeight = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF0284C7)
                        ) {
                            Text(
                                text = appLanguage.pick("አፕዴት", "Update"),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                // Balanced 2x3 Cards Grid
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeMenuCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        icon = Icons.Default.School,
                        accentColor = Color(0xFF2563EB), // Vibrant Royal Blue
                        tagText = "Grades 9-12",
                        title = appLanguage.pick("ተማሪዎች", "Students"),
                        subtitle = appLanguage.pick(
                            "የተማሪዎች ክፍሎች እና ስም ዝርዝር ይመልከቱ",
                            "Classes and name lists"
                        ),
                        testTag = "menu_students",
                        isDark = isDark,
                        onClick = onNavigateToGrades
                    )
                    HomeMenuCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeMenuCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        icon = Icons.Default.Gavel,
                        accentColor = Color(0xFF10B981), // Emerald Mint
                        tagText = appLanguage.pick("ደንቦች", "Rules"),
                        title = appLanguage.pick("የትምህርት ቤት ህጎች", "School Rules"),
                        subtitle = appLanguage.pick(
                            "ደንቦችንና መመሪያዎችን ያንብቡ",
                            "Regulations & guidelines"
                        ),
                        testTag = "menu_rules",
                        isDark = isDark,
                        onClick = onNavigateToRules
                    )
                    // Dedicated Books Card with Grade 9-12 inside
                    BookSquareCardWithGrades(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        accentColor = Color(0xFF0284C7), // Vibrant Cyan / Sky
                        isDark = isDark,
                        appLanguage = appLanguage,
                        onOpenAllBooks = onNavigateToBooks,
                        onSelectGrade = onNavigateToBooksForGrade
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeMenuCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        icon = Icons.Default.Language,
                        accentColor = Color(0xFF0D9488), // Ocean Teal
                        tagText = "Links",
                        title = appLanguage.pick("ጠቃሚ ሊንኮች", "Useful Links"),
                        subtitle = appLanguage.pick(
                            "የፈተና ውጤት፣ ቴሌግራም",
                            "Exam results & portals"
                        ),
                        testTag = "menu_useful_links",
                        isDark = isDark,
                        onClick = onNavigateToUsefulLinks
                    )
                    HomeMenuCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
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
                        "ለመምህራን (ስም ጠሪ) እና ለት/ቤት አስተዳደር",
                        "Homeroom teachers & School administration"
                    ),
                    testTag = "menu_admin",
                    isDark = isDark,
                    onClick = onNavigateToAdmin
                )
            }
        }

        // ==========================================
        // 3. RECENT ANNOUNCEMENTS (Balanced Preview)
        // ==========================================
        item(key = "recent_announcements_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "📢", fontSize = 14.sp, style = CompactHomeTextStyle, lineHeight = 17.sp)
                    Text(
                        text = appLanguage.pick("የቅርብ ጊዜ ማስታወቂያዎች", "Recent Announcements"),
                        style = CompactHomeTextStyle,
                        fontSize = 13.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onNavigateToAnnouncements() }
                        .testTag("home_view_all_announcements_btn")
                ) {
                    val viewAllText = if (announcements.size > 1) {
                        appLanguage.pick("ሁሉን (${announcements.size}) ይመልከቱ →", "View All (${announcements.size}) →")
                    } else {
                        appLanguage.pick("ሁሉን ማስታወቂያ ይመልከቱ →", "View All Notices →")
                    }
                    Text(
                        text = viewAllText,
                        style = CompactHomeTextStyle,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (recentAnnouncements.isEmpty()) {
            item(key = "empty_ann", contentType = "empty") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_empty_announcements"),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GlassEffects.surfaceBrush(isDark = isDark, accent = Color(0xFFF59E0B)))
                            .border(1.dp, GlassEffects.borderBrush(isDark = isDark, accent = Color(0xFFF59E0B)), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = appLanguage.pick(
                                "አዲስ ማስታወቂያ ሲኖር እዚህ ይታያል።",
                                "New announcements will appear here."
                            ),
                            style = CompactHomeTextStyle,
                            color = SchoolMuted,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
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
                    isCompact = true,
                    photoDownloadState = photoDownloadProgressMap[item.id],
                    voiceDownloadState = voiceDownloadProgressMap[item.id],
                    wordDownloadState = wordDownloadProgressMap[item.id],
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
                    onDownloadWord = {
                        onDownloadWord(item, context) { _ -> }
                    },
                    onOpenWordWith = { filePath, fileName ->
                        WordDocHelper.openWordWithChooser(context, filePath, fileName)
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
        // 8. SLEEK FOOTER WITH DEVELOPER SIGNATURE
        // ==========================================
        item(key = "home_footer", contentType = "footer") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 4.dp)
                    .testTag("home_footer"),
                shape = RoundedCornerShape(12.dp),
                color = (if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)).copy(alpha = 0.88f),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🏫 Wag Seyum School  •  ⭐ @app developer bereket melaku ⭐",
                        style = CompactHomeTextStyle,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
}

// ==========================================
// 3D Elevated Menu Card Component (Rich Vertical Layout matching user design)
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
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(accentColor, RoundedCornerShape(10.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (tagText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = accentColor.copy(alpha = 0.08f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            accentColor.copy(alpha = 0.35f)
                        )
                    ) {
                        Text(
                            text = tagText,
                            style = CompactHomeTextStyle,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = CompactHomeTextStyle,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = subtitle,
                    style = CompactHomeTextStyle,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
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
    isCompact: Boolean = false,
    photoDownloadState: AnnouncementMediaDownloadState? = null,
    voiceDownloadState: AnnouncementMediaDownloadState? = null,
    wordDownloadState: AnnouncementMediaDownloadState? = null,
    isVoicePlaying: Boolean = false,
    isActiveVoicePlayer: Boolean = false,
    voiceCurrentPosMsProvider: () -> Int = { 0 },
    voiceTotalDurMsProvider: () -> Int = { 0 },
    onDownloadPhoto: () -> Unit = {},
    onOpenLocalPhoto: (String) -> Unit = {},
    onDownloadWord: () -> Unit = {},
    onOpenWordWith: (String, String) -> Unit = { _, _ -> },
    onVoicePlayOrDownload: () -> Unit = {},
    onVoiceSeekFraction: (Float) -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val cardSurface = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val hasPhoto = !announcement.imageUrl.isNullOrBlank() || !announcement.localImagePath.isNullOrBlank()
    val hasVoice = !announcement.voiceUrl.isNullOrBlank() || !announcement.localVoicePath.isNullOrBlank()
    val hasWord = !announcement.wordDocUrl.isNullOrBlank() || !announcement.localWordPath.isNullOrBlank() || !announcement.wordFileName.isNullOrBlank()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("announcement_item_${announcement.id}"),
        shape = RoundedCornerShape(if (isCompact) 12.dp else 18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isCompact) 10.dp else 16.dp,
                    vertical = if (isCompact) 5.dp else 16.dp
                )
        ) {
            val dateStr = remember(announcement.createdAt) {
                UiPerformanceUtils.formatShortDate(announcement.createdAt)
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "📢 " + announcement.title,
                        style = if (isCompact) CompactHomeTextStyle else MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 11.5.sp else 15.sp,
                        lineHeight = if (isCompact) 14.sp else 20.sp,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = if (isCompact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        val audience = when {
                            announcement.targetGrade == "all" -> lang.pick("ለሁሉም", "All")
                            announcement.targetSection == "all" -> lang.pick("ለ${announcement.targetGrade}ኛ ክፍል", "Grade ${announcement.targetGrade}")
                            else -> "${announcement.targetGrade}-${announcement.targetSection}"
                        }
                        Text(
                            text = if (isCompact) "$audience • $dateStr" else audience,
                            style = if (isCompact) CompactHomeTextStyle else MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = if (isCompact) 8.5.sp else 11.sp,
                            lineHeight = if (isCompact) 11.sp else 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 5.dp else 7.dp,
                                vertical = if (isCompact) 1.dp else 3.dp
                            )
                        )
                    }
                }

                if (announcement.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(if (isCompact) 2.dp else 8.dp))
                    Text(
                        text = announcement.text,
                        style = if (isCompact) CompactHomeTextStyle else MaterialTheme.typography.bodySmall,
                        fontSize = if (isCompact) 10.sp else 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = if (isCompact) 13.sp else 18.sp,
                        maxLines = if (isCompact) 1 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasPhoto) {
                    Spacer(modifier = Modifier.height(if (isCompact) 3.dp else 10.dp))
                    AnnouncementPhotoAttachment(
                        announcement = announcement,
                        downloadState = photoDownloadState,
                        thumbnailHeightDp = if (isCompact) 48 else 150,
                        onDownloadPhoto = onDownloadPhoto,
                        onOpenLocalPhoto = onOpenLocalPhoto
                    )
                }

                if (hasVoice) {
                    Spacer(modifier = Modifier.height(if (isCompact) 3.dp else 10.dp))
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

                if (hasWord) {
                    Spacer(modifier = Modifier.height(if (isCompact) 3.dp else 10.dp))
                    AnnouncementWordDocAttachment(
                        announcement = announcement,
                        downloadState = wordDownloadState,
                        onDownloadWord = onDownloadWord,
                        onOpenWith = onOpenWordWith
                    )
                }

                if (!isCompact) {
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "🕒 $dateStr",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = SchoolMuted
                        )
                    }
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
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onOpenAllBooks() }
            .testTag("menu_books"),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(accentColor, RoundedCornerShape(10.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = accentColor.copy(alpha = 0.08f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        accentColor.copy(alpha = 0.35f)
                    )
                ) {
                    Text(
                        text = "PDF Books",
                        style = CompactHomeTextStyle,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = appLanguage.pick("የተማሪዎች መጽሐፍት", "Student Textbooks"),
                    style = CompactHomeTextStyle,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = appLanguage.pick("ከ9ኛ–12ኛ መጽሐፍት", "Grades 9–12 Books"),
                    style = CompactHomeTextStyle,
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Grades 9, 10, 11, 12 badges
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
                            shape = RoundedCornerShape(7.dp),
                            color = chipColor,
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.4f))
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = appLanguage.pick("${g}ኛ", "G$g"),
                                    style = CompactHomeTextStyle,
                                    fontSize = 9.5.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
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
// 3D Elevated Side-by-Side Student Results Card (Code-Only Lookup)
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
            .clip(RoundedCornerShape(17.dp))
            .clickable { onClick() }
            .testTag("menu_student_results"),
        shape = RoundedCornerShape(17.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(35.dp)
                    .background(accentColor, RoundedCornerShape(10.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Assessment,
                    contentDescription = appLanguage.pick("የተማሪ ውጤት", "Student Results"),
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = appLanguage.pick("የተማሪ ውጤት", "Student Results"),
                    style = CompactHomeTextStyle,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = accentColor.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            accentColor.copy(alpha = 0.35f)
                        )
                    ) {
                        Text(
                            text = appLanguage.pick("በኮድ እይ", "By Code"),
                            style = CompactHomeTextStyle,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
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
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(19.dp))
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(19.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(accentColor, RoundedCornerShape(12.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(23.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = CompactHomeTextStyle,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        lineHeight = 18.sp,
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
                                style = CompactHomeTextStyle,
                                fontSize = 9.5.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                            )
                        }
                    }
                }

                Text(
                    text = subtitle,
                    style = CompactHomeTextStyle,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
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
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

// ==========================================
// Compact Side-by-Side In-App Update Card (GitHub Releases 1%-100%)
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
            .clip(RoundedCornerShape(17.dp))
            .clickable { onClick() }
            .testTag("menu_app_update"),
        shape = RoundedCornerShape(17.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = androidx.compose.foundation.BorderStroke(if (hasAvailable) 1.5.dp else 1.dp, cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(35.dp)
                    .background(accentColor, RoundedCornerShape(10.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = appLanguage.pick("አፑን አፕዴት አድርግ", "Update App"),
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = appLanguage.pick("አፑን አፕዴት", "Update App"),
                    style = CompactHomeTextStyle,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = accentColor.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            accentColor.copy(alpha = 0.35f)
                        )
                    ) {
                        Text(
                            text = tagText,
                            style = CompactHomeTextStyle,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
