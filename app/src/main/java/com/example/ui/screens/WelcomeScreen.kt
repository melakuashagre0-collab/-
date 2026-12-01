package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolPrimary

@Composable
fun WelcomeScreen(
    appLanguage: AppLanguage = LocalAppLanguage.current,
    onLanguageChange: (AppLanguage) -> Unit = {},
    onEnterApp: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current

    val heroGradient = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF0F172A),
                    Color(0xFF1E3A8A),
                    Color(0xFF172554)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF1E3A8A),
                    Color(0xFF2563EB),
                    Color(0xFF1D4ED8)
                )
            )
        }
    }

    val heroBorder = remember {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.78f),
                Color(0xFF93C5FD).copy(alpha = 0.48f),
                Color.White.copy(alpha = 0.28f)
            )
        )
    }

    val enterButtonGradient = remember(isDark) {
        if (isDark) {
            Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF1E3A8A),
                    Color(0xFF2563EB),
                    Color(0xFF0891B2)
                )
            )
        } else {
            Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF1D4ED8),
                    Color(0xFF3B82F6),
                    Color(0xFF06B6D4)
                )
            )
        }
    }

    val colorfulAccentBorder = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFFDE047),
                Color(0xFF38BDF8),
                Color(0xFF4ADE80),
                Color(0xFFF472B6),
                Color(0xFFFDE047)
            )
        )
    }

    val portraitRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.school_founder_portrait)
            .size(640, 640)
            .allowRgb565(true)
            .crossfade(false)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 16.dp)
            .testTag("welcome_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ==========================================
            // 0. QUICK LANGUAGE SELECTOR (አማርኛ / English)
            // ==========================================
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_language_bar"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = "🌐", fontSize = 15.sp)
                        Text(
                            text = appLanguage.pick("ቋንቋ / Language", "Language / ቋንቋ"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = appLanguage == lang
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onLanguageChange(lang) }
                                    .testTag("welcome_lang_${lang.code}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) SchoolPrimary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) SchoolGold.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                )
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.AMHARIC) "🇪🇹 አማርኛ" else "🌐 English",
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ==========================================
            // 1. PROMINENT BLUE SCHOOL PORTAL HERO CARD
            // ==========================================
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_hero_card"),
                shape = RoundedCornerShape(26.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroGradient)
                        .border(1.4.dp, heroBorder, RoundedCornerShape(26.dp))
                        .padding(horizontal = 22.dp, vertical = 24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Top Glass Badge
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.38f)),
                            modifier = Modifier.padding(bottom = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(text = "✦", color = SchoolGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "OFFICIAL SCHOOL PORTAL • 2026/27",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                )
                                Text(text = "✦", color = SchoolGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Framed School Emblem & Portrait (1:1 square aspect ratio)
                        Box(
                            modifier = Modifier
                                .background(
                                    Color.White.copy(alpha = 0.16f),
                                    RoundedCornerShape(22.dp)
                                )
                                .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = portraitRequest,
                                contentDescription = "ዋግ ስዩም አድማሱ ወሰን",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(164.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.5.dp, SchoolGold.copy(alpha = 0.88f), RoundedCornerShape(16.dp))
                                    .testTag("welcome_hero_portrait")
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // English Title
                        Text(
                            text = "Wag Seyum Admasu Wosen General Secondary and Preparatory School",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            lineHeight = 22.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Vivid Colorful Welcome Banner (Localized Amharic / English)
                        val colorfulWelcomeText = remember(appLanguage) {
                            buildAnnotatedString {
                                if (appLanguage == AppLanguage.ENGLISH) {
                                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                        append("✨ Welcome to ")
                                    }
                                    withStyle(SpanStyle(color = Color(0xFFFDE047), fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)) {
                                        append("Wag Seyum Admasu Wosen ")
                                    }
                                    withStyle(SpanStyle(color = Color(0xFF38BDF8), fontWeight = FontWeight.ExtraBold)) {
                                        append("General Secondary ")
                                    }
                                    withStyle(SpanStyle(color = Color(0xFF4ADE80), fontWeight = FontWeight.ExtraBold)) {
                                        append("& Preparatory School! 🎉")
                                    }
                                } else {
                                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                        append("✨ እንኳን ወደ ")
                                    }
                                    withStyle(SpanStyle(color = Color(0xFFFDE047), fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)) {
                                        append("ዋግ ሰዩም አድማሱ ወሰን ")
                                    }
                                    withStyle(SpanStyle(color = Color(0xFF38BDF8), fontWeight = FontWeight.ExtraBold)) {
                                        append("አጠቃላይ ሁለተኛ ደረጃ ")
                                    }
                                    withStyle(SpanStyle(color = Color(0xFF4ADE80), fontWeight = FontWeight.ExtraBold)) {
                                        append("እና መሰናዶ ትምህርት ቤት ")
                                    }
                                    withStyle(SpanStyle(color = Color(0xFFF472B6), fontWeight = FontWeight.ExtraBold)) {
                                        append("በሰላም መጡ! 🎉")
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = Color(0xFF0B1536).copy(alpha = 0.56f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .border(1.4.dp, colorfulAccentBorder, RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = colorfulWelcomeText,
                                fontSize = 14.5.sp,
                                lineHeight = 22.sp,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Subtitle
                        Text(
                            text = appLanguage.pick(
                                "የተማሪዎችን መረጃ፣ ማስታወቂያዎችን፣ ደንቦችንና የመማሪያ መጽሐፍትን ይመልከቱ።",
                                "Explore student records, school announcements, rules, and offline textbooks."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.90f),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // ==========================================
            // 2. ATTRACTIVE "ወደ ውስጥ ግባ (ይጀምሩ)" + "ይህንን ይዩ" ACTION BUTTON
            // ==========================================
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onEnterApp() }
                    .testTag("welcome_enter_button"),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = BorderStroke(1.8.dp, colorfulAccentBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(enterButtonGradient)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = SchoolGold,
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Text(
                                    text = appLanguage.pick("✨ ይህንን ይዩ • ዋና ማውጫ", "✨ Explore • Main Menu"),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = appLanguage.pick("ወደ ውስጥ ግባ (ይጀምሩ)", "Enter App (Get Started)"),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = appLanguage.pick(
                                    "ተማሪዎች፣ ማስታወቂያዎች፣ መጽሐፍት እና አገልግሎቶች",
                                    "Students, Announcements, Textbooks & Services"
                                ),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Surface(
                            shape = CircleShape,
                            color = SchoolGold,
                            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = appLanguage.pick("ወደ ውስጥ ግባ (ይጀምሩ)", "Enter App (Get Started)"),
                                    tint = Color(0xFF0F172A),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ==========================================
            // 3. DEVELOPER SIGNATURE FOOTER
            // ==========================================
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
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
