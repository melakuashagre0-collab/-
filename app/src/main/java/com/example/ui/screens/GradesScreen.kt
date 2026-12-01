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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlassEffects
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SchoolPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradesScreen(
    gradeCounts: Map<String, Int>,
    isSyncing: Boolean = false,
    onRefresh: () -> Unit = {},
    onGradeSelected: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val isDark = LocalIsDarkTheme.current
    val lang = LocalAppLanguage.current

    val grades = remember { listOf("9", "10", "11", "12") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("grades_screen")
    ) {
        val headerSurface = remember(isDark) {
            GlassEffects.surfaceBrush(isDark = isDark, accent = SchoolPrimary)
        }
        val headerBorder = remember(isDark) {
            GlassEffects.borderBrush(isDark = isDark, accent = SchoolPrimary)
        }

        // Crisp Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerSurface)
                    .border(1.2.dp, headerBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = "🎓", fontSize = 20.sp)
                            Text(
                                text = lang.pick("ክፍል ይምረጡ (Select Grade)", "Select Grade (9–12)"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = lang.pick(
                                "ከ9ኛ እስከ 12ኛ ክፍል የተማሪዎችን ዝርዝር ለመመልከት ክፍል ይምረጡ",
                                "Choose a grade level from 9 to 12 to view student lists"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = onRefresh,
                        enabled = !isSyncing,
                        colors = ButtonDefaults.buttonColors(containerColor = SchoolPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("grades_refresh_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = "Refresh",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isSyncing) "..." else lang.pick("አድስ", "Sync"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        PullToRefreshBox(
            isRefreshing = isSyncing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = grades,
                    key = { it },
                    contentType = { "grade_card" }
                ) { grade ->
                    val count = gradeCounts[grade.trim()] ?: 0
                    GradeCard(
                        grade = grade,
                        studentCount = count,
                        isDark = isDark,
                        onClick = { onGradeSelected(grade) }
                    )
                }
            }
        }
    }
}

@Composable
fun GradeCard(
    grade: String,
    studentCount: Int,
    isDark: Boolean = false,
    onClick: () -> Unit
) {
    val accentColor = when (grade.trim()) {
        "9" -> Color(0xFF2563EB)   // Royal Blue
        "10" -> Color(0xFF059669)  // Emerald Green
        "11" -> Color(0xFFD97706)  // Sunset Amber
        "12" -> Color(0xFF7C3AED)  // Royal Purple
        else -> SchoolPrimary
    }

    val cardSurface = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    Card(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag("grade_card_$grade"),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.2.dp, cardBorder),
        colors = CardDefaults.cardColors(containerColor = cardSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Crisp Solid Circular Emblem (zero nested shadow passes)
            Surface(
                modifier = Modifier.size(60.dp),
                shape = CircleShape,
                color = accentColor,
                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.55f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Grade $grade",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = LocalAppLanguage.current.pick("$studentCount ተማሪዎች", "$studentCount Students"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionsScreen(
    grade: String,
    sectionCounts: Map<String, Int>,
    isSyncing: Boolean = false,
    onRefresh: () -> Unit = {},
    onSectionSelected: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val isDark = LocalIsDarkTheme.current
    val lang = LocalAppLanguage.current

    val sections = remember(grade) {
        when (grade.trim()) {
            "10" -> listOf("A", "B", "C", "D", "E", "F", "G")
            "11" -> listOf("A", "B", "C", "D", "E", "F", "G", "H", "I")
            "9" -> listOf("A", "B", "C", "D", "E", "F", "G", "H", "I")
            "12" -> listOf("A", "B", "C", "D", "E", "F")
            else -> listOf("A", "B", "C", "D", "E", "F", "G", "H", "I")
        }
    }

    val gradeAccent = when (grade.trim()) {
        "9" -> Color(0xFF2563EB)
        "10" -> Color(0xFF059669)
        "11" -> Color(0xFFD97706)
        "12" -> Color(0xFF7C3AED)
        else -> SchoolPrimary
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("sections_screen")
    ) {
        val headerSurface = remember(isDark, gradeAccent) {
            GlassEffects.surfaceBrush(isDark = isDark, accent = gradeAccent)
        }
        val headerBorder = remember(isDark, gradeAccent) {
            GlassEffects.borderBrush(isDark = isDark, accent = gradeAccent)
        }

        // Crisp Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerSurface)
                    .border(1.2.dp, headerBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = gradeAccent.copy(alpha = 0.18f),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = "🏫", fontSize = 14.sp)
                                }
                            }
                            Text(
                                text = lang.pick("Grade $grade - Section ይምረጡ", "Grade $grade - Select Section"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when (grade.trim()) {
                                "9", "11" -> lang.pick("የተማሪዎችን ዝርዝር ለማየት ከA እስከ I ክፍል ይምረጡ (9 ክፍሎች)", "Select a section from A to I to view students (9 sections)")
                                "10" -> lang.pick("የተማሪዎችን ዝርዝር ለማየት ከA እስከ G ክፍል ይምረጡ (7 ክፍሎች)", "Select a section from A to G to view students (7 sections)")
                                "12" -> lang.pick("የተማሪዎችን ዝርዝር ለማየት ከA እስከ F ክፍል ይምረጡ (6 ክፍሎች)", "Select a section from A to F to view students (6 sections)")
                                else -> lang.pick("የተማሪዎችን ዝርዝር ለማየት ክፍል ይምረጡ", "Select a section to view students")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = onRefresh,
                        enabled = !isSyncing,
                        colors = ButtonDefaults.buttonColors(containerColor = gradeAccent),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("sections_refresh_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = "Refresh",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isSyncing) "..." else lang.pick("አድስ", "Sync"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        PullToRefreshBox(
            isRefreshing = isSyncing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = sections,
                    key = { it },
                    contentType = { "section_card" }
                ) { section ->
                    val count = sectionCounts[section.trim().uppercase()] ?: 0
                    SectionCard(
                        section = section,
                        studentCount = count,
                        accentColor = gradeAccent,
                        isDark = isDark,
                        onClick = { onSectionSelected(section) }
                    )
                }
            }
        }
    }
}

@Composable
fun SectionCard(
    section: String,
    studentCount: Int,
    accentColor: Color = SchoolPrimary,
    isDark: Boolean = false,
    onClick: () -> Unit
) {
    val cardSurface = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    Card(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag("section_card_$section"),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.2.dp, cardBorder),
        colors = CardDefaults.cardColors(containerColor = cardSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Crisp Solid Section Emblem
            Surface(
                modifier = Modifier.size(42.dp),
                shape = CircleShape,
                color = accentColor,
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.55f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = section,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Section $section",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = LocalAppLanguage.current.pick("$studentCount ተማሪ", "$studentCount students"),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
