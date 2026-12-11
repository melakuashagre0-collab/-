package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StudentResultEntity
import com.example.ui.StudentResultLookupState
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolError
import com.example.ui.theme.SchoolGold
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.ui.theme.SchoolSuccess

@Composable
fun StudentResultsScreen(
    lookupState: StudentResultLookupState,
    onLookupByCode: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val lang = LocalAppLanguage.current
    val isDark = LocalIsDarkTheme.current

    var codeInput by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()
    val accent = Color(0xFF0284C7)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
            .testTag("student_results_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Code Entry Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, SchoolCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(58.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Assessment,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Text(
                    text = lang.pick("📊 የተማሪ ውጤት መመልከቻ", "📊 Student Result Portal"),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = lang.pick(
                        "ከመምህርዎ የተሰጥዎትን የተማሪ ኮድ ብቻ በጥንቃቄ ያስገቡና Enter / ውጤት አሳይ ይጫኑ፤ ስምዎ እና ሙሉ ውጤትዎ ይመጣልዎታል።",
                        "Enter only your assigned Student Code and press Enter to view your name and full result."
                    ),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = SchoolMuted,
                    textAlign = TextAlign.Center
                )

                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.uppercase() },
                    label = { Text(lang.pick("የተማሪ ኮድ (Student Code)", "Student Code")) },
                    placeholder = { Text(lang.pick("ምሳሌ፦ 9A-01", "e.g. 9A-01")) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = "Student Code",
                            tint = accent
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = SchoolCardBorder
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (codeInput.isNotBlank()) onLookupByCode(codeInput)
                        },
                        onDone = {
                            if (codeInput.isNotBlank()) onLookupByCode(codeInput)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_result_code_input")
                )

                Button(
                    onClick = { onLookupByCode(codeInput) },
                    enabled = codeInput.isNotBlank() && lookupState !is StudentResultLookupState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("student_result_lookup_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    if (lookupState is StudentResultLookupState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(lang.pick("ውጤት በመፈለግ ላይ...", "Searching..."), fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Search, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = lang.pick("🔍 ውጤቴን አሳይ (View Result)", "🔍 View My Result"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        // 2. Lookup Outcome Card
        when (lookupState) {
            is StudentResultLookupState.Found -> {
                StudentResultReportCard(
                    result = lookupState.result,
                    isDark = isDark
                )
            }

            is StudentResultLookupState.NotFound -> {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_result_not_found_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF450A0A).copy(alpha = 0.55f) else Color(0xFFFEF2F2)
                    ),
                    border = BorderStroke(1.dp, SchoolError.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = null,
                            tint = SchoolError,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = lang.pick(
                                "በኮድ '${lookupState.searchedCode}' የተለቀቀ ውጤት አልተገኘም",
                                "No published result found for '${lookupState.searchedCode}'"
                            ),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = SchoolError,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (lookupState.offlineHint) {
                                lang.pick(
                                    "ኢንተርኔት ስለሌለ አዲስ ውጤቶችን ማግኘት አልተቻለም። እባክዎ ዳታ ወይም Wi-Fi አብርተው እንደገና ይሞክሩ።",
                                    "You appear offline. Please connect to the internet to check newly published results."
                                )
                            } else {
                                lang.pick(
                                    "እባክዎ የተሰጥዎትን ኮድ በትክክል ማስገባትዎን ያረጋግጡ፣ ወይም የክፍል ሀላፊዎ ውጤቱን መልቀቃቸውን ይጠይቁ።",
                                    "Please check your student code carefully, or ask your homeroom teacher if results are published."
                                )
                            },
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            else -> Unit
        }

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("student_results_back_btn"),
            shape = RoundedCornerShape(12.dp),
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
private fun StudentResultReportCard(
    result: StudentResultEntity,
    isDark: Boolean
) {
    val lang = LocalAppLanguage.current
    val statusColor = if (result.passed) SchoolSuccess else SchoolError
    val cardBg = if (isDark) Color(0xFF1E293B) else Color.White

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_result_found_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // School & Class Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SchoolPrimary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = lang.pick(
                            "Grade ${result.grade} - Section ${result.section}",
                            "Grade ${result.grade} - Section ${result.section}"
                        ),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = SchoolPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SchoolGold.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = "🔑 ${result.studentCode}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = if (isDark) SchoolGold else Color(0xFF854D0E),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Student Full Name
            Column {
                Text(
                    text = lang.pick("የተማሪ ስም (Student Name)", "Student Name"),
                    fontSize = 11.sp,
                    color = SchoolMuted
                )
                Text(
                    text = result.studentName,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("student_result_found_name")
                )
            }

            HorizontalDivider(color = SchoolCardBorder)

            // 3 Metrics Row: ድምር (Total), አማካኝ (Average), ደረጃ (Rank)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ResultMetricTile(
                    modifier = Modifier.weight(1f),
                    label = lang.pick("ድምር (Total)", "Total"),
                    value = result.totalScore,
                    accent = Color(0xFF2563EB),
                    isDark = isDark
                )
                ResultMetricTile(
                    modifier = Modifier.weight(1f),
                    label = lang.pick("አማካኝ (Avg)", "Average"),
                    value = result.averageScore,
                    accent = Color(0xFF0284C7),
                    isDark = isDark
                )
                ResultMetricTile(
                    modifier = Modifier.weight(1f),
                    label = lang.pick("ደረጃ (Rank)", "Rank"),
                    value = "#${result.rank}",
                    accent = Color(0xFF7C3AED),
                    isDark = isDark
                )
            }

            // Pass / Fail Outcome Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = statusColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("student_result_found_status")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (result.passed) Icons.Default.CheckCircle else Icons.Default.Cancel,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (result.passed) {
                            lang.pick("ውጤት፦ አልፏል (PASSED)", "Status: PASSED")
                        } else {
                            lang.pick("ውጤት፦ አላለፈም (NOT PASSED)", "Status: NOT PASSED")
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultMetricTile(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    accent: Color,
    isDark: Boolean
) {
    Box(
        modifier = modifier
            .background(
                color = accent.copy(alpha = if (isDark) 0.18f else 0.08f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = SchoolMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                textAlign = TextAlign.Center
            )
        }
    }
}
