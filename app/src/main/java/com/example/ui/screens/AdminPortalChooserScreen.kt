package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary

@Composable
fun AdminPortalChooserScreen(
    loggedInTeacherClass: String? = null,
    loggedInSubjectTeacherName: String? = null,
    onChooseSchoolAdmin: () -> Unit,
    onChooseHomeroomTeacher: () -> Unit,
    onChooseSubjectTeacher: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val lang = LocalAppLanguage.current
    val isDark = LocalIsDarkTheme.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(18.dp)
            .testTag("admin_portal_chooser_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = CircleShape,
            color = Color(0xFF7C3AED).copy(alpha = 0.14f),
            modifier = Modifier.size(68.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = Color(0xFF7C3AED),
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Text(
            text = lang.pick("የአስተዳደር መግቢያ (Admin Portal)", "Administration Portal"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Text(
            text = lang.pick(
                "እባክዎ የሚገቡበትን የስራ ክፍል ይምረጡ",
                "Please choose which portal you want to open"
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = SchoolMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Option 1: Homeroom Teachers (ስም ጠሪ / የክፍል ሀላፊ መምህራን)
        val activeTeacherLabel = loggedInTeacherClass?.let { key ->
            val parts = key.split("_")
            if (parts.size == 2) "Grade ${parts[0]}-${parts[1]}" else null
        }

        PortalChoiceCard(
            icon = Icons.Default.AssignmentInd,
            accentColor = Color(0xFF059669),
            badge = activeTeacherLabel ?: lang.pick("9ኛ – 12ኛ ክፍል", "Grades 9 – 12"),
            title = lang.pick("👩‍🏫 ለመምህራን / ስም ጠሪ (Homeroom)", "👩‍🏫 Homeroom Teachers"),
            subtitle = lang.pick(
                "የየክፍሉ ስም ጠሪ መምህር በክፍሉ ኮድ ገብቶ ለተማሪዎች ውጤት የሚለቅበት እና ለአስተዳዳሪው ማጠቃለያ የሚልክበት",
                "Enter student results for students AND submit multi-subject class summary to School Admin archive"
            ),
            isDark = isDark,
            testTag = "portal_choice_teacher",
            onClick = onChooseHomeroomTeacher
        )

        // Option 2: Subject Teachers Grade Entry (ለመምህራን ውጤት ማስገቢያ)
        PortalChoiceCard(
            icon = Icons.Default.EditNote,
            accentColor = Color(0xFF0284C7),
            badge = loggedInSubjectTeacherName ?: lang.pick("የትምህርት ዓይነት መምህራን", "Subject Teachers"),
            title = lang.pick("📝 ለመምህራን ውጤት ማስገቢያ", "📝 Subject Teachers Grade Entry"),
            subtitle = lang.pick(
                "የየትምህርት ዓይነቱ መምህራን በግል ኮዳቸው ገብተው የ40%፣ 60% እና 100% ውጤት ለት/ቤት አስተዳዳሪ በቋሚነት የሚልኩበት",
                "Subject teachers sign in with personal code to enter 40%/60%/100% grades permanently to School Admin"
            ),
            isDark = isDark,
            testTag = "portal_choice_subject_teacher",
            onClick = onChooseSubjectTeacher
        )

        // Option 3: School Administration (ለትምህርት ቤቱ አስተዳደር)
        PortalChoiceCard(
            icon = Icons.Default.School,
            accentColor = Color(0xFF7C3AED),
            badge = lang.pick("ዋና አስተዳደር", "School Admin"),
            title = lang.pick("🏫 ለትምህርት ቤቱ አስተዳደር", "🏫 School Administration"),
            subtitle = lang.pick(
                "የተማሪዎች ቋሚ ውጤት መዝገብ (2019–2030)፣ የመምህራን ኮድ፣ ማስታወቂያ፣ መጽሐፍት እና የትምህርት ቤት ህጎች መቆጣጠሪያ",
                "Manage permanent student grade archive (2019–2030), teacher codes, announcements, textbooks, and rules"
            ),
            isDark = isDark,
            testTag = "portal_choice_school",
            onClick = onChooseSchoolAdmin
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("portal_chooser_back_btn"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, SchoolCardBorder)
        ) {
            Text(
                text = lang.pick("← ወደ መነሻ ተመለስ", "← Back to Home"),
                color = SchoolPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PortalChoiceCard(
    icon: ImageVector,
    accentColor: Color,
    badge: String,
    title: String,
    subtitle: String,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val cardSurface = if (isDark) Color(0xFF1E293B) else Color.White
    val borderColor = accentColor.copy(alpha = if (isDark) 0.55f else 0.35f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface),
        border = BorderStroke(1.5.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(accentColor, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.14f),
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
