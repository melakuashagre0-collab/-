package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolPrimary
import com.example.ui.theme.SchoolPrimaryLight
import com.example.ui.theme.ThemeMode

import androidx.compose.foundation.layout.statusBarsPadding

@Composable
fun SchoolTopBar(
    title: String = "Wag Seyum Admasu Wosen",
    subtitle: String = "ዋግ ሰዩም አድማሱ ወሰን ት/ቤት",
    isOnline: Boolean = true,
    isSyncing: Boolean = false,
    showBackButton: Boolean = false,
    isAdmin: Boolean = false,
    isDarkTheme: Boolean = false,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appLanguage: AppLanguage = LocalAppLanguage.current,
    onBackClick: () -> Unit = {},
    onRefreshClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onThemeSelect: (ThemeMode) -> Unit = {},
    onLanguageSelect: (AppLanguage) -> Unit = {}
) {
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentMode = themeMode,
            appLanguage = appLanguage,
            onSelectMode = {
                onThemeSelect(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = appLanguage,
            onSelectLanguage = {
                onLanguageSelect(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    val topBarGradient = remember(isDarkTheme) {
        if (isDarkTheme) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF0F172A),
                    Color(0xFF1E293B),
                    Color(0xFF1E3A8A)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    SchoolPrimary,
                    Color(0xFF2563EB),
                    SchoolPrimaryLight
                )
            )
        }
    }

    val topBarBorder = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.7f),
                Color(0xFF93C5FD).copy(alpha = 0.5f),
                Color.White.copy(alpha = 0.35f)
            )
        )
    }

    val topBarShape = remember { RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("school_top_bar"),
        shape = topBarShape,
        shadowElevation = 4.dp,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .background(topBarGradient)
                .statusBarsPadding()
                .border(1.dp, topBarBorder, topBarShape)
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (showBackButton) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(40.dp)
                                    .background(Color.White.copy(alpha = 0.2f), CircleShape)
                                    .testTag("back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(40.dp)
                                    .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = "School Logo",
                                    tint = SchoolGold,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.padding(end = 6.dp)) {
                            val topTextStyle = TextStyle(
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.Both
                                )
                            )
                            Text(
                                text = title,
                                style = topTextStyle,
                                color = Color.White,
                                fontSize = 16.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitle,
                                style = topTextStyle,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val squareTileShape = remember { RoundedCornerShape(10.dp) }

                        // 1. Language Switcher Square Tile (አማ / EN) - Emerald Gradient
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(squareTileShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF10B981), Color(0xFF047857))
                                    )
                                )
                                .border(1.2.dp, Color(0xFFA7F3D0).copy(alpha = 0.85f), squareTileShape)
                                .clickable { showLanguageDialog = true }
                                .testTag("language_toggle_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = appLanguage.shortLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        // 2. Theme Switcher Square Tile (🌓 / 🌕 / 🌑) - Violet Gradient
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(squareTileShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9))
                                    )
                                )
                                .border(1.2.dp, Color(0xFFDDD6FE).copy(alpha = 0.85f), squareTileShape)
                                .clickable { showThemeDialog = true }
                                .testTag("theme_toggle_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = themeMode.icon,
                                fontSize = 16.sp
                            )
                        }

                        // 3. Refresh Square Tile - Vibrant Sky/Cyan Gradient
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(squareTileShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF0EA5E9), Color(0xFF0369A1))
                                    )
                                )
                                .border(1.2.dp, Color(0xFFBAE6FD).copy(alpha = 0.85f), squareTileShape)
                                .clickable { onRefreshClick() }
                                .testTag("refresh_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            SyncRefreshIcon(isSyncing = isSyncing)
                        }

                        // 4. Instant Notification Bell Square Tile - Warm Amber/Orange Gradient
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(squareTileShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFFF59E0B), Color(0xFFEA580C))
                                    )
                                )
                                .border(1.2.dp, Color(0xFFFDE68A).copy(alpha = 0.90f), squareTileShape)
                                .clickable { onNotificationClick() }
                                .testTag("notification_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Test Notification",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                // Network & Cloud Database sync status badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isOnline) Color(0xFF16865B).copy(alpha = 0.25f) else Color(0xFFD97706).copy(alpha = 0.35f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isOnline) Color(0xFF34D399) else Color(0xFFFCD34D)
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(
                                        if (isOnline) Color(0xFF34D399) else Color(0xFFFCD34D),
                                        CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSyncing) {
                                    appLanguage.pick("🔄 በማመሳሰል ላይ (Syncing...)", "🔄 Syncing with cloud...")
                                } else if (isOnline) {
                                    appLanguage.pick("🌐 Online (ከCloud ጋር የተገናኘ)", "🌐 Online (Cloud Connected)")
                                } else {
                                    appLanguage.pick("📴 Offline (በስልኩ ዳታ ይሰራል)", "📴 Offline (Using Local Data)")
                                },
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    lineHeightStyle = LineHeightStyle(
                                        alignment = LineHeightStyle.Alignment.Center,
                                        trim = LineHeightStyle.Trim.Both
                                    )
                                ),
                                color = Color.White,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isAdmin) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF7C3AED).copy(alpha = 0.85f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "👤 Admin",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "☁️ Supabase + SQLite",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LanguageSelectionDialog(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("language_selection_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "🌐", fontSize = 22.sp)
                    Column {
                        Text(
                            text = currentLanguage.pick("ቋንቋ ይምረጡ (Language)", "Select Language"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = currentLanguage.pick(
                                "የመተግበሪያውን ቋንቋ በአማርኛ ወይም በእንግሊዝኛ ይምረጡ",
                                "Choose Amharic or English for the app interface"
                            ),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Box(modifier = Modifier.testTag("language_option_amharic")) {
                    ThemeOptionItem(
                        icon = "🇪🇹",
                        title = "አማርኛ (Amharic)",
                        description = currentLanguage.pick(
                            "ሙሉ መተግበሪያውን በአማርኛ ለመጠቀም",
                            "Use the app interface in Amharic"
                        ),
                        isSelected = currentLanguage == AppLanguage.AMHARIC,
                        onClick = { onSelectLanguage(AppLanguage.AMHARIC) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(modifier = Modifier.testTag("language_option_english")) {
                    ThemeOptionItem(
                        icon = "🌐",
                        title = "English",
                        description = currentLanguage.pick(
                            "ሙሉ መተግበሪያውን በእንግሊዝኛ ለመጠቀም",
                            "Use the app interface in English"
                        ),
                        isSelected = currentLanguage == AppLanguage.ENGLISH,
                        onClick = { onSelectLanguage(AppLanguage.ENGLISH) }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = currentLanguage.pick("ዝጋ", "Close"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeSelectionDialog(
    currentMode: ThemeMode,
    appLanguage: AppLanguage = LocalAppLanguage.current,
    onSelectMode: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("theme_selection_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "🌓", fontSize = 22.sp)
                    Column {
                        Text(
                            text = appLanguage.pick("የእይታ ገጽታ (Theme Mode)", "Display Theme Mode"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = appLanguage.pick(
                                "ለስልክዎ ተስማሚ የሆነውን ገጽታ ይምረጡ",
                                "Choose the visual theme that suits your screen"
                            ),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                ThemeOptionItem(
                    icon = "🌓",
                    title = appLanguage.pick("የስልኩ ምርጫ (System Auto)", "System Default (Auto)"),
                    description = appLanguage.pick(
                        "ስልክዎ ላይ የተቀመጠውን የቀን ወይም የማታ ገጽታ ይከተላል",
                        "Follows your phone's day or night theme setting"
                    ),
                    isSelected = currentMode == ThemeMode.SYSTEM,
                    onClick = { onSelectMode(ThemeMode.SYSTEM) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                ThemeOptionItem(
                    icon = "🌕",
                    title = appLanguage.pick("የብርሃን ሞድ (Light Mode)", "Light Mode"),
                    description = appLanguage.pick(
                        "ደማቅና ንጹህ የቀን እይታ",
                        "Bright and crisp daytime display"
                    ),
                    isSelected = currentMode == ThemeMode.LIGHT,
                    onClick = { onSelectMode(ThemeMode.LIGHT) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                ThemeOptionItem(
                    icon = "🌑",
                    title = appLanguage.pick("የጨለማ ሞድ (Dark Mode)", "Dark Mode"),
                    description = appLanguage.pick(
                        "ለዓይን ምቹ የሆነና ባትሪ ቆጣቢ የማታ እይታ",
                        "Eye-friendly and battery-saving night display"
                    ),
                    isSelected = currentMode == ThemeMode.DARK,
                    onClick = { onSelectMode(ThemeMode.DARK) }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(appLanguage.pick("ዝጋ", "Close"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeOptionItem(
    icon: String,
    title: String,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        border = if (isSelected) {
            androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(text = icon, fontSize = 24.sp)
                Column {
                    Text(
                        text = title,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = description,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "ተመርጧል",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncRefreshIcon(isSyncing: Boolean) {
    if (!isSyncing) {
        Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Refresh & Sync",
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "sync_spin_transition")
        val rotationState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = LinearEasing)
            ),
            label = "sync_spin"
        )
        Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Refresh & Sync",
            tint = Color.White,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = rotationState.value }
        )
    }
}
