package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SubjectTeacherEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.SchoolCardBorder
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.ui.theme.SchoolSuccess

@Composable
fun SubjectTeacherAuthScreen(
    matchedTeacher: SubjectTeacherEntity?,
    isBusy: Boolean = false,
    onLookupByCode: (String) -> Unit,
    onClearMatchedTeacher: () -> Unit,
    onConfirmEnter: (SubjectTeacherEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val lang = LocalAppLanguage.current

    var codeInput by remember { mutableStateOf("") }
    var codeVisible by remember { mutableStateOf(false) }

    val accent = Color(0xFF0284C7)
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
            .testTag("subject_teacher_auth_screen"),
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
                                imageVector = Icons.Default.EditNote,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = lang.pick("📝 ለመምህራን ውጤት ማስገቢያ", "📝 Subject Teacher Grade Entry"),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            color = accent
                        )
                        Text(
                            text = lang.pick(
                                "የተሰጥዎትን የመምህር ኮድ ያስገቡ — ስምዎ ከላይ ሲመጣ አረጋግጠው ይግቡ",
                                "Enter your personal teacher code to display your name and enter grades"
                            ),
                            fontSize = 12.sp,
                            color = SchoolMuted
                        )
                    }
                }

                // Matched Teacher Name Banner (Tick & Confirm!)
                if (matchedTeacher != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subject_teacher_matched_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                        border = BorderStroke(1.5.dp, SchoolSuccess)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = SchoolSuccess.copy(alpha = 0.15f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = SchoolSuccess,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lang.pick("የመምህር ስም ተረጋግጧል ✓", "Teacher Profile Verified ✓"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF047857)
                                    )
                                    Text(
                                        text = matchedTeacher.teacherName,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF065F46),
                                        modifier = Modifier.testTag("subject_teacher_matched_name")
                                    )
                                    Text(
                                        text = lang.pick("ኮድ፦ ${matchedTeacher.accessCode}", "Code: ${matchedTeacher.accessCode}"),
                                        fontSize = 11.sp,
                                        color = Color(0xFF047857)
                                    )
                                }
                            }

                            Button(
                                onClick = { onConfirmEnter(matchedTeacher) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("subject_teacher_confirm_enter_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SchoolSuccess)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = lang.pick("✓ አረጋግጥና ውጤት ለመጫን ግባ", "✓ Confirm & Open Grade Sheet"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = it.uppercase()
                        if (matchedTeacher != null) {
                            onClearMatchedTeacher()
                        }
                    },
                    label = { Text(lang.pick("የመምህር ሚስጥር ኮድ (Teacher Code)", "Personal Teacher Code")) },
                    placeholder = { Text(lang.pick("ምሳሌ፦ TCH101", "e.g. TCH101")) },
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
                        .testTag("subject_teacher_code_input"),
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
                            if (!isBusy && codeInput.isNotBlank()) {
                                onLookupByCode(codeInput)
                            }
                        }
                    )
                )

                Button(
                    onClick = { onLookupByCode(codeInput) },
                    enabled = !isBusy && codeInput.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("subject_teacher_verify_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(lang.pick("በመፈለግ ላይ...", "Checking code..."), fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text = lang.pick("🔍 ኮዴን አረጋግጥ (Verify & Show Name)", "🔍 Verify Code & Show My Name"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = lang.pick(
                            "ℹ️ የትምህርት ቤቱ አስተዳዳሪ ለእርስዎ በሰጠዎት የመምህር ኮድ ሲገቡ ስምዎ ከላይ ይታያል። ከዚያ የሚያስተምሩትን ክፍል፣ ሴክሽን እና የትምህርት ዓይነት መርጠው ውጤቱን በቋሚነት ለአስተዳዳሪው ይልካሉ።",
                            "ℹ️ Enter the personal code assigned to you by the School Admin. Your name will appear above to confirm before selecting your Grade, Section, Subject, and Academic Year."
                        ),
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("subject_teacher_auth_back_btn"),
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
