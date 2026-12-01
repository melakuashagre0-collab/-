package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TextbookEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BooksGradesScreen(
    textbooks: List<TextbookEntity>,
    isSyncing: Boolean = false,
    onRefresh: () -> Unit = {},
    onGradeSelected: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val isDark = LocalIsDarkTheme.current
    val lang = LocalAppLanguage.current

    val grades = remember { listOf("9", "10", "11", "12") }
    // Precompute total & downloaded textbook counts in one O(N) pass
    val gradeStats = remember(textbooks) {
        val totals = mutableMapOf<String, Int>()
        val downloaded = mutableMapOf<String, Int>()
        for (book in textbooks) {
            val g = book.grade.trim()
            totals[g] = (totals[g] ?: 0) + 1
            if (book.isDownloaded) {
                downloaded[g] = (downloaded[g] ?: 0) + 1
            }
        }
        totals to downloaded
    }

    PullToRefreshBox(
        isRefreshing = isSyncing,
        onRefresh = onRefresh,
        modifier = Modifier
            .fillMaxSize()
            .testTag("books_grades_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        // Hero Header
        item(key = "books_hero_header", contentType = "hero_header") {
            val heroSurface = remember(isDark) {
                if (isDark) {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0C4A6E).copy(alpha = 0.70f),
                            Color(0xFF0284C7).copy(alpha = 0.20f),
                            Color(0xFF082F49).copy(alpha = 0.85f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFE0F2FE),
                            Color(0xFFBAE6FD).copy(alpha = 0.6f),
                            Color(0xFFF0F9FF)
                        )
                    )
                }
            }

            val heroBorder = remember {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.90f),
                        Color(0xFF38BDF8).copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.40f)
                    )
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroSurface)
                        .border(1.2.dp, heroBorder, RoundedCornerShape(22.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF0284C7).copy(alpha = 0.20f),
                            border = BorderStroke(1.2.dp, Color(0xFF38BDF8).copy(alpha = 0.6f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lang.pick("የተማሪዎች መማሪያ መጽሐፍት", "Student Textbooks"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0369A1)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = lang.pick(
                                    "የትምህርት መጽሐፍትን (PDF) በኦፍላይን ያውርዱ እና ያንብቡ",
                                    "Download and read PDF school textbooks offline"
                                ),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 17.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = onRefresh,
                                enabled = !isSyncing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) Color(0xFF0284C7) else Color(0xFF0369A1)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                modifier = Modifier.testTag("books_grades_refresh_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "Refresh",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isSyncing) lang.pick("በማደስ ላይ...", "Syncing...") else lang.pick("አዳዲስ መጽሐፍትን አድስ", "Refresh Textbooks"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Emerald Offline Feature Note Card
        item(key = "books_offline_note", contentType = "offline_note") {
            val noteSurface = remember(isDark) {
                if (isDark) {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF064E3B).copy(alpha = 0.60f),
                            Color(0xFF047857).copy(alpha = 0.20f),
                            Color(0xFF022C22).copy(alpha = 0.70f)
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

            val noteBorder = remember {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color(0xFF34D399).copy(alpha = 0.50f),
                        Color.White.copy(alpha = 0.40f)
                    )
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(noteSurface)
                        .border(1.2.dp, noteBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = (if (isDark) Color(0xFF34D399) else Color(0xFF059669)).copy(alpha = 0.20f),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.DownloadDone,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = lang.pick(
                                "መጽሐፍቱን አንዴ 'ጫን / አውርድ' በማለት በስልክዎ ላይ ካስቀመጡ በኋላ ያለ ኢንተርኔት (Offline) በማንኛውም ሰዓት ማንበብ ይችላሉ።",
                                "Once you tap Download, textbooks are saved on your phone so you can read them offline anytime."
                            ),
                            fontSize = 12.sp,
                            color = if (isDark) Color(0xFFA7F3D0) else Color(0xFF065F46),
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }

        // Section Title
        item {
            Text(
                text = lang.pick("የክፍል ደረጃዎን ይምረጡ (Select Grade)፦", "Select Your Grade Level:"),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        // Grade Cards
        items(
            items = grades,
            key = { it },
            contentType = { "book_grade_card" }
        ) { grade ->
            val totalCount = gradeStats.first[grade.trim()] ?: 0
            val downloadedCount = gradeStats.second[grade.trim()] ?: 0

            val gradeAccent = when (grade.trim()) {
                "9" -> Color(0xFF0284C7)   // Cyan / Sky
                "10" -> Color(0xFF059669)  // Emerald
                "11" -> Color(0xFFD97706)  // Amber
                "12" -> Color(0xFF7C3AED)  // Purple
                else -> SchoolPrimary
            }

            val cardBgColor = if (isDark) Color(0xFF1E293B) else Color.White

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onGradeSelected(grade) }
                    .testTag("book_grade_card_$grade"),
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.2.dp, gradeAccent.copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(containerColor = cardBgColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Grade Number Badge
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = gradeAccent.copy(alpha = 0.16f),
                                border = BorderStroke(1.2.dp, gradeAccent.copy(alpha = 0.45f)),
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = lang.pick("$grade ኛ", "G$grade"),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        color = gradeAccent
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = lang.pick("$grade ኛ ክፍል (Grade $grade)", "Grade $grade"),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (downloadedCount > 0) Color(0xFF10B981).copy(alpha = 0.15f) else gradeAccent.copy(alpha = 0.10f),
                                        border = BorderStroke(0.8.dp, if (downloadedCount > 0) Color(0xFF10B981).copy(alpha = 0.4f) else gradeAccent.copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            text = lang.pick(
                                                "📚 $totalCount መጽሐፍት" + if (downloadedCount > 0) " (${downloadedCount} በስልክ ተጭነዋል)" else "",
                                                "📚 $totalCount Books" + if (downloadedCount > 0) " ($downloadedCount downloaded)" else ""
                                            ),
                                            fontSize = 11.sp,
                                            color = if (downloadedCount > 0) Color(0xFF059669) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (downloadedCount > 0) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = gradeAccent.copy(alpha = 0.12f),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                    contentDescription = "ክፈት",
                                    tint = gradeAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Developer Footer
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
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
