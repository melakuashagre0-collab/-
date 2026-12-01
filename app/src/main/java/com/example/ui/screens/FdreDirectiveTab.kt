package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FdreArticle
import com.example.data.local.FdreClause
import com.example.data.local.FdreConductDirectiveData
import com.example.data.local.FdrePart
import com.example.data.local.FdreSubArticle
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.SchoolMuted

@Composable
fun FdreDirectiveTab() {
    val lang = LocalAppLanguage.current

    var searchQuery by remember { mutableStateOf("") }

    val expandedParts = remember { mutableStateMapOf<String, Boolean>() }
    val expandedArticles = remember { mutableStateMapOf<String, Boolean>() }
    val expandedSubs = remember { mutableStateMapOf<String, Boolean>() }

    val allParts = remember { FdreConductDirectiveData.parts }
    val query = remember(searchQuery) { searchQuery.trim() }

    val filteredParts = remember(allParts, query) {
        if (query.isEmpty()) {
            allParts
        } else {
            allParts.mapNotNull { part -> filterPart(part, query) }
        }
    }

    val allExpanded = remember(expandedParts.toMap(), filteredParts) {
        filteredParts.isNotEmpty() && filteredParts.all { expandedParts[it.id] == true }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("fdre_directive_list")
    ) {
        // Hero Banner + PDF Book CTA Card
        item(key = "fdre_hero_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fdre_hero_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF065F46), Color(0xFF0F766E), Color(0xFF115E59))
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = Color(0xFFFDE68A),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lang.pick(
                                    "በኢ.ፌ.ዲ.ሪ ትምህርት ሚኒስቴር የተማሪዎች የሥነ-ምግባር መመሪያ",
                                    FdreConductDirectiveData.DOCUMENT_TITLE_EN
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = lang.pick(
                                    "2018 ዓ.ም • መግቢያ፣ 7 ክፍሎች እና 32 አንቀጾች",
                                    "2018 E.C. • Intro, 7 Parts & 32 Articles"
                                ),
                                color = Color(0xFFD1FAE5),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }
        }

        // Search + Expand/Collapse Controls
        item(key = "fdre_search_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = lang.pick(
                                "በአንቀፅ ወይም ቃል ይፈልጉ (ለምሳሌ፡ አንቀፅ 8፣ 9.1.4፣ መብት...)",
                                "Search article or keyword (e.g., አንቀፅ 8, 9.1.4...)"
                            ),
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = Color(0xFF0F766E)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = lang.pick("አጽዳ", "Clear")
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF0F766E),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fdre_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lang.pick(
                            "ክፍሎችንና አንቀጾችን በመንካት በዝርዝር ይክፈቱ",
                            "Tap any part or article to browse nested clauses"
                        ),
                        fontSize = 11.5.sp,
                        color = SchoolMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF0F766E).copy(alpha = 0.1f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val target = !allExpanded
                                filteredParts.forEach { expandedParts[it.id] = target }
                            }
                            .testTag("fdre_toggle_all_parts_btn")
                    ) {
                        Text(
                            text = if (allExpanded) {
                                lang.pick("ሁሉንም ሰብስብ", "Collapse All")
                            } else {
                                lang.pick("ሁሉንም ክፈት", "Expand All")
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F766E),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (filteredParts.isEmpty()) {
            item(key = "fdre_empty_search") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lang.pick("ለ \"$query\" የሚዛመድ አንቀፅ አልተገኘም።", "No matching articles found for \"$query\"."),
                            color = SchoolMuted,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(
                items = filteredParts,
                key = { it.id },
                contentType = { "fdre_part_card" }
            ) { part ->
                val isPartExpanded = if (query.isNotEmpty()) {
                    true
                } else {
                    expandedParts[part.id] ?: false
                }
                FdrePartCard(
                    part = part,
                    isExpanded = isPartExpanded,
                    forceExpandChildren = query.isNotEmpty(),
                    expandedArticles = expandedArticles,
                    expandedSubs = expandedSubs,
                    onTogglePart = {
                        expandedParts[part.id] = !isPartExpanded
                    }
                )
            }
        }

        item(key = "fdre_footer_signature") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Text(
                    text = FdreConductDirectiveData.MINISTER_SIGNATURE,
                    fontSize = 11.5.sp,
                    color = SchoolMuted,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun FdrePartCard(
    part: FdrePart,
    isExpanded: Boolean,
    forceExpandChildren: Boolean,
    expandedArticles: MutableMap<String, Boolean>,
    expandedSubs: MutableMap<String, Boolean>,
    onTogglePart: () -> Unit
) {
    val accent = Color(part.accentColorHex)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fdre_part_${part.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isExpanded) 1.5.dp else 1.dp,
            color = if (isExpanded) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clickable(onClick = onTogglePart)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = part.partLabel,
                                color = accent,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (part.articles.size > 1) {
                            Text(
                                text = "${part.articles.size} አንቀጾች",
                                fontSize = 11.sp,
                                color = SchoolMuted,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = part.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "ሰብስብ" else "ክፈት",
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    part.articles.forEach { article ->
                        val isArticleOpen = if (forceExpandChildren) {
                            true
                        } else {
                            expandedArticles[article.id] ?: false
                        }
                        FdreArticleCard(
                            article = article,
                            accent = accent,
                            isExpanded = isArticleOpen,
                            forceExpandChildren = forceExpandChildren,
                            expandedSubs = expandedSubs,
                            onToggleArticle = {
                                expandedArticles[article.id] = !isArticleOpen
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FdreArticleCard(
    article: FdreArticle,
    accent: Color,
    isExpanded: Boolean,
    forceExpandChildren: Boolean,
    expandedSubs: MutableMap<String, Boolean>,
    onToggleArticle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fdre_article_${article.id}"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpanded) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(onClick = onToggleArticle)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Article,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "${article.articleNumber}፡- ${article.title}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val detailCount = article.items.size + article.subArticles.size
                        if (detailCount > 0) {
                            Text(
                                text = if (article.subArticles.isNotEmpty()) {
                                    "${article.subArticles.size} ንዑስ አንቀጾች"
                                } else {
                                    "${article.items.size} ነጥቦች"
                                },
                                fontSize = 11.sp,
                                color = SchoolMuted
                            )
                        }
                    }
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (article.bodyText.isNotBlank()) {
                        Text(
                            text = article.bodyText,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (article.items.isNotEmpty()) {
                        FdreClausesList(clauses = article.items, accent = accent)
                    }

                    if (article.subArticles.isNotEmpty()) {
                        article.subArticles.forEach { sub ->
                            val isSubOpen = if (forceExpandChildren) {
                                true
                            } else {
                                expandedSubs[sub.id] ?: false
                            }
                            FdreSubArticleCard(
                                subArticle = sub,
                                accent = accent,
                                isExpanded = isSubOpen,
                                forceExpandChildren = forceExpandChildren,
                                expandedSubs = expandedSubs,
                                onToggle = {
                                    expandedSubs[sub.id] = !isSubOpen
                                }
                            )
                        }
                    }

                    if (article.footerNote.isNotBlank()) {
                        Text(
                            text = article.footerNote,
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Medium,
                            color = SchoolMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FdreSubArticleCard(
    subArticle: FdreSubArticle,
    accent: Color,
    isExpanded: Boolean,
    forceExpandChildren: Boolean,
    expandedSubs: MutableMap<String, Boolean>,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fdre_sub_${subArticle.id}"),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = if (isExpanded) 0.45f else 0.22f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = subArticle.code,
                            color = accent,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = subArticle.title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (subArticle.introText.isNotBlank()) {
                        Text(
                            text = subArticle.introText,
                            fontSize = 12.8.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (subArticle.items.isNotEmpty()) {
                        FdreClausesList(clauses = subArticle.items, accent = accent)
                    }

                    if (subArticle.children.isNotEmpty()) {
                        subArticle.children.forEach { child ->
                            val isChildOpen = if (forceExpandChildren) {
                                true
                            } else {
                                expandedSubs[child.id] ?: false
                            }
                            FdreSubArticleCard(
                                subArticle = child,
                                accent = accent,
                                isExpanded = isChildOpen,
                                forceExpandChildren = forceExpandChildren,
                                expandedSubs = expandedSubs,
                                onToggle = {
                                    expandedSubs[child.id] = !isChildOpen
                                }
                            )
                        }
                    }

                    if (subArticle.footerNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFEF3C7).copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = subArticle.footerNote,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF78350F),
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FdreClausesList(
    clauses: List<FdreClause>,
    accent: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        clauses.forEach { clause ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accent.copy(alpha = 0.1f),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = clause.code,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = clause.text,
                    fontSize = 13.sp,
                    lineHeight = 19.5.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun filterPart(part: FdrePart, query: String): FdrePart? {
    if (part.partLabel.contains(query, ignoreCase = true) ||
        part.title.contains(query, ignoreCase = true)
    ) {
        return part
    }
    val matchingArticles = part.articles.mapNotNull { filterArticle(it, query) }
    return if (matchingArticles.isNotEmpty()) {
        part.copy(articles = matchingArticles)
    } else {
        null
    }
}

private fun filterArticle(article: FdreArticle, query: String): FdreArticle? {
    if (article.articleNumber.contains(query, ignoreCase = true) ||
        article.title.contains(query, ignoreCase = true) ||
        article.bodyText.contains(query, ignoreCase = true) ||
        article.footerNote.contains(query, ignoreCase = true)
    ) {
        return article
    }
    val matchingItems = article.items.filter {
        it.code.contains(query, ignoreCase = true) || it.text.contains(query, ignoreCase = true)
    }
    val matchingSubs = article.subArticles.mapNotNull { filterSubArticle(it, query) }
    return if (matchingItems.isNotEmpty() || matchingSubs.isNotEmpty()) {
        article.copy(items = matchingItems, subArticles = matchingSubs)
    } else {
        null
    }
}

private fun filterSubArticle(sub: FdreSubArticle, query: String): FdreSubArticle? {
    if (sub.code.contains(query, ignoreCase = true) ||
        sub.title.contains(query, ignoreCase = true) ||
        sub.introText.contains(query, ignoreCase = true) ||
        sub.footerNote.contains(query, ignoreCase = true)
    ) {
        return sub
    }
    val matchingItems = sub.items.filter {
        it.code.contains(query, ignoreCase = true) || it.text.contains(query, ignoreCase = true)
    }
    val matchingChildren = sub.children.mapNotNull { filterSubArticle(it, query) }
    return if (matchingItems.isNotEmpty() || matchingChildren.isNotEmpty()) {
        sub.copy(items = matchingItems, children = matchingChildren)
    } else {
        null
    }
}
