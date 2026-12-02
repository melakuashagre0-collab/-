package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SchoolRuleEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesScreen(
    rules: List<SchoolRuleEntity>,
    isSyncing: Boolean = false,
    onRefresh: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val lang = LocalAppLanguage.current

    // Tab 0 = የዋግ ስዩም አድማሱ ት/ቤት ህጎች (21 School Rules)
    // Tab 1 = አጠቃላይ የኢፌድሪ ህግና ደንቦች / ግዴታዎች (FDRE Ministry Directive & PDF)
    var selectedTab by remember { mutableIntStateOf(0) }

    // Inside Tab 0: optional quick toggle between compact rules view vs all penalties expanded
    var showAllPenaltiesExpanded by remember { mutableStateOf(false) }

    // Map tracking which rule's penalty section is expanded
    val expandedPenalties = remember { mutableStateMapOf<String, Boolean>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("rules_screen")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedTab == 0) SchoolPrimary.copy(alpha = 0.12f) else Color(0xFF0F766E).copy(alpha = 0.12f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Default.Gavel else Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = if (selectedTab == 0) SchoolPrimary else Color(0xFF0F766E),
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (selectedTab == 0) {
                            lang.pick("የዋግ ስዩም አድማሱ ት/ቤት ህጎች", "Wag Seyum School Rules")
                        } else {
                            lang.pick("ኢፌዴሪ ት/ሚኒስቴር ስነ-ምግባር መመሪያ", "FDRE MoE Conduct Directive")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selectedTab == 0) SchoolPrimary else Color(0xFF0F766E),
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selectedTab == 0) {
                            lang.pick("ዋግ ሰዩም አድማሱ ወሰን ት/ቤት (21 ህጎች)", "Wag Seyum Admasu Wosen Secondary School")
                        } else {
                            lang.pick("አጠቃላይ ሀገራዊ የተማሪዎች ሥነ-ምግባር መመሪያ", "Ministry of Education Student Conduct Rules")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SchoolMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (selectedTab == 0) {
                Button(
                    onClick = onRefresh,
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE5EDFF),
                        contentColor = SchoolPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("rules_refresh_btn")
                ) {
                    Text(
                        text = if (isSyncing) "🔄 ..." else lang.pick("🔄 አድስ", "🔄 Refresh"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Side-by-Side 2-Tab Selector:
        // Left: የዋግ ስዩም አድማሱ ት/ቤት ህጎች | Right: አጠቃላይ የኢፌድሪ ህግና ደንቦች / ግዴታዎች
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, SchoolCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val isTab0 = selectedTab == 0
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedTab = 0 }
                        .testTag("rules_tab_school"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isTab0) SchoolPrimary else Color.Transparent,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = if (isTab0) Color.White else SchoolMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lang.pick("የዋግ ስዩም ት/ቤት ህጎች", "School Rules"),
                            fontSize = 12.sp,
                            fontWeight = if (isTab0) FontWeight.Bold else FontWeight.Medium,
                            color = if (isTab0) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val isTab1 = selectedTab == 1
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedTab = 1 }
                        .testTag("rules_tab_fdre"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isTab1) Color(0xFF0F766E) else Color.Transparent,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = if (isTab1) Color.White else SchoolMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lang.pick("ኢፌዴሪ ት/ሚኒስቴር ስነ-ምግባር መመሪያ", "FDRE MoE Conduct Directive"),
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = if (isTab1) FontWeight.Bold else FontWeight.Medium,
                            color = if (isTab1) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == 0) {
            SchoolRulesTabContent(
                rules = rules,
                isSyncing = isSyncing,
                showAllPenaltiesExpanded = showAllPenaltiesExpanded,
                onTogglePenaltiesFilter = { showAllPenaltiesExpanded = it },
                expandedPenalties = expandedPenalties,
                onRefresh = onRefresh
            )
        } else {
            FdreDirectiveTab()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SchoolRulesTabContent(
    rules: List<SchoolRuleEntity>,
    isSyncing: Boolean,
    showAllPenaltiesExpanded: Boolean,
    onTogglePenaltiesFilter: (Boolean) -> Unit,
    expandedPenalties: MutableMap<String, Boolean>,
    onRefresh: () -> Unit
) {
    val lang = LocalAppLanguage.current

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick Inside-Tab Filter: [ሁሉም ህጎች] | [የቅጣት መጠን]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !showAllPenaltiesExpanded,
                onClick = { onTogglePenaltiesFilter(false) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = lang.pick("ሁሉም ህጎች (${rules.size})", "All Rules (${rules.size})"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SchoolPrimary.copy(alpha = 0.14f),
                    selectedLabelColor = SchoolPrimary,
                    selectedLeadingIconColor = SchoolPrimary
                ),
                modifier = Modifier.testTag("school_rules_chip_all")
            )

            FilterChip(
                selected = showAllPenaltiesExpanded,
                onClick = { onTogglePenaltiesFilter(true) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = lang.pick("የቅጣት መጠን ክፈት", "Show All Penalties"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFFDC2626).copy(alpha = 0.12f),
                    selectedLabelColor = Color(0xFFDC2626),
                    selectedLeadingIconColor = Color(0xFFDC2626)
                ),
                modifier = Modifier.testTag("school_rules_chip_penalties")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Info Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = if (!showAllPenaltiesExpanded) Color(0xFFEFF6FF) else Color(0xFFFEF2F2),
            border = BorderStroke(1.dp, if (!showAllPenaltiesExpanded) Color(0xFFBFDBFE) else Color(0xFFFECACA))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (!showAllPenaltiesExpanded) Icons.Default.MenuBook else Icons.Default.ReportProblem,
                    contentDescription = null,
                    tint = if (!showAllPenaltiesExpanded) SchoolPrimary else Color(0xFFDC2626),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (!showAllPenaltiesExpanded) {
                        lang.pick(
                            "የዋግ ስዩም አድማሱ ት/ቤት 21 ህጎች — ከስር 'የቅጣት መጠን' በመጫን እርምጃዎችን ይመልከቱ።",
                            "Wag Seyum's 21 school rules — tap 'Penalty Steps' below any rule for details."
                        )
                    } else {
                        lang.pick(
                            "የእያንዳንዱን ደንብ የጣሰ ተማሪ የሚወሰድበትን የቅጣት ደረጃዎች ከዚህ ይመልከቱ።",
                            "Viewing all expanded disciplinary penalty steps for violating school rules."
                        )
                    },
                    fontSize = 12.sp,
                    color = if (!showAllPenaltiesExpanded) Color(0xFF1E3A8A) else Color(0xFF991B1B),
                    fontWeight = FontWeight.Medium,
                    lineHeight = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        PullToRefreshBox(
            isRefreshing = isSyncing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (rules.isEmpty()) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 20.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Gavel,
                                        contentDescription = null,
                                        tint = SchoolMuted,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = lang.pick("የትምህርት ቤቱ ህጎች ገና አልተጨመሩም።", "No school rules have been added yet."),
                                        color = SchoolMuted,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("rules_list")
                ) {
                    items(
                        items = rules,
                        key = { it.id },
                        contentType = { "rule_card" }
                    ) { rule ->
                        val isPenaltyOpen = if (showAllPenaltiesExpanded) {
                            expandedPenalties[rule.id] ?: true
                        } else {
                            expandedPenalties[rule.id] ?: false
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rule_card_${rule.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                1.2.dp,
                                if (isPenaltyOpen) Color(0xFFFCA5A5) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isPenaltyOpen) Color(0xFFFEE2E2) else Color(0xFFEFF6FF),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isPenaltyOpen) Icons.Default.Warning else Icons.Default.Gavel,
                                                contentDescription = null,
                                                tint = if (isPenaltyOpen) Color(0xFFDC2626) else SchoolPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = rule.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = rule.getCleanRuleText(),
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 21.sp
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            expandedPenalties[rule.id] = !isPenaltyOpen
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isPenaltyOpen) Color(0xFFFEF2F2) else Color(0xFFFFFBEB),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isPenaltyOpen) Color(0xFFF87171) else Color(0xFFFDE68A)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = if (isPenaltyOpen) Color(0xFFDC2626) else Color(0xFFD97706),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = lang.pick("የቅጣት መጠን (Penalty Steps)", "Penalty Steps"),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isPenaltyOpen) Color(0xFFDC2626) else Color(0xFFB45309)
                                            )
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (isPenaltyOpen) lang.pick("ደብቅ", "Hide") else lang.pick("ተመልከት", "View"),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isPenaltyOpen) Color(0xFFDC2626) else Color(0xFFB45309)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = if (isPenaltyOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = null,
                                                tint = if (isPenaltyOpen) Color(0xFFDC2626) else Color(0xFFB45309),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = isPenaltyOpen,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 10.dp)
                                            .background(Color(0xFFFEF2F2), RoundedCornerShape(12.dp))
                                            .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(12.dp))
                                            .padding(14.dp)
                                    ) {
                                        Text(
                                            text = lang.pick("🚨 ይህንን ደንብ የጣሰ ተማሪ ቅጣት መጠን፦", "🚨 Penalty for violating this rule:"),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            color = Color(0xFF991B1B),
                                            modifier = Modifier.padding(bottom = 6.dp)
                                        )
                                        Text(
                                            text = rule.getPenaltyText(),
                                            fontSize = 13.sp,
                                            color = Color(0xFF7F1D1D),
                                            lineHeight = 21.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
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
