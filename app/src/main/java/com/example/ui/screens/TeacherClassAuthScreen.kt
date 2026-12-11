package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TeacherAuthHelper
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherClassAuthScreen(
    dynamicSectionsByGrade: Map<String, List<String>> = emptyMap(),
    isAuthBusy: Boolean = false,
    onLoginTeacher: (grade: String, section: String, code: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val lang = LocalAppLanguage.current

    var selectedGrade by remember { mutableStateOf("9") }
    val sections = remember(selectedGrade, dynamicSectionsByGrade) {
        TeacherAuthHelper.sectionsForGrade(selectedGrade, dynamicSectionsByGrade[selectedGrade].orEmpty())
    }
    var selectedSection by remember { mutableStateOf("A") }
    if (selectedSection !in sections && sections.isNotEmpty()) {
        selectedSection = sections.first()
    }

    var teacherCode by remember { mutableStateOf("") }
    var codeVisible by remember { mutableStateOf(false) }

    val accent = Color(0xFF059669)
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
            .testTag("teacher_class_auth_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, SchoolCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.14f),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AssignmentInd,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = lang.pick("👩‍🏫 የመምህራን / ስም ጠሪ መግቢያ", "👩‍🏫 Homeroom Teacher Sign-In"),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            color = accent
                        )
                        Text(
                            text = lang.pick(
                                "የሚያስተዳድሩትን ክፍል እና የክፍሉን ሚስጥር ኮድ ያስገቡ",
                                "Select your assigned Grade & Section and enter your class secret code"
                            ),
                            fontSize = 12.sp,
                            color = SchoolMuted
                        )
                    }
                }

                // Step 1: Select Grade (9, 10, 11, 12)
                Text(
                    text = lang.pick("1. ክፍል ይምረጡ (Grade 9 – 12)፦", "1. Select Grade (9 – 12):"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TeacherAuthHelper.GRADES.forEach { g ->
                        val isSelected = selectedGrade == g
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedGrade = g
                                    val nextSecs = TeacherAuthHelper.sectionsForGrade(
                                        g,
                                        dynamicSectionsByGrade[g].orEmpty()
                                    )
                                    if (selectedSection !in nextSecs && nextSecs.isNotEmpty()) {
                                        selectedSection = nextSecs.first()
                                    }
                                }
                                .testTag("teacher_grade_chip_$g"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) accent else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.5.dp,
                                if (isSelected) accent else SchoolCardBorder
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(
                                    text = lang.pick("${g}ኛ", "Gr $g"),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Step 2: Select Section (A .. last section for this grade)
                Text(
                    text = lang.pick(
                        "2. ሴክሽን ይምረጡ (Grade $selectedGrade: ${sections.first()} – ${sections.last()})፦",
                        "2. Select Section (Grade $selectedGrade: ${sections.first()} – ${sections.last()}):"
                    ),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sections.forEach { sec ->
                        val isSelected = selectedSection == sec
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedSection = sec }
                                .testTag("teacher_section_chip_$sec"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) SchoolPrimary else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.5.dp,
                                if (isSelected) SchoolPrimary else SchoolCardBorder
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = sec,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Step 3: Enter class-specific Teacher Secret Code
                Text(
                    text = lang.pick(
                        "3. የGrade $selectedGrade - Section $selectedSection የመምህር ሚስጥር ኮድ፦",
                        "3. Secret Teacher Code for Grade $selectedGrade - Section $selectedSection:"
                    ),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = teacherCode,
                    onValueChange = { teacherCode = it },
                    label = { Text(lang.pick("የመምህር ኮድ (Teacher Code)", "Teacher Code")) },
                    placeholder = { Text(lang.pick("የክፍሉን ሚስጥር ኮድ ያስገቡ", "Enter secret class code")) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = "Teacher Code",
                            tint = accent
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { codeVisible = !codeVisible }) {
                            Icon(
                                imageVector = if (codeVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (codeVisible) "Hide code" else "Show code",
                                tint = SchoolMuted
                            )
                        }
                    },
                    visualTransformation = if (codeVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("teacher_code_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = SchoolCardBorder
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (!isAuthBusy) {
                                onLoginTeacher(selectedGrade, selectedSection, teacherCode)
                            }
                        }
                    )
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = lang.pick(
                            "🔒 እያንዳንዱ ክፍል (A, B, C...) የራሱ ኮድ አለው። ከገቡ በኋላ ኮድዎን መቀየር ይችላሉ፤ ኮድዎን ከረሱ ዋናው የት/ቤት አስተዳዳሪ (School Admin) ሊሰጥዎት ይችላል።",
                            "🔒 Each Grade & Section has its own secret code. You can change your code inside, or ask the School Admin if forgotten."
                        ),
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Button(
                    onClick = { onLoginTeacher(selectedGrade, selectedSection, teacherCode) },
                    enabled = !isAuthBusy && teacherCode.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("teacher_login_submit_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    if (isAuthBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(lang.pick("በማረጋገጥ ላይ...", "Verifying..."), fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text = lang.pick(
                                "🔓 ወደ Grade $selectedGrade - $selectedSection ግባ",
                                "🔓 Open Grade $selectedGrade - $selectedSection"
                            ),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("teacher_auth_back_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SchoolCardBorder)
                ) {
                    Text(
                        text = lang.pick("← ተመለስ", "← Back"),
                        color = SchoolPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
