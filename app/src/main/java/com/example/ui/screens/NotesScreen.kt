package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StudentNoteEntity
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SchoolError
import com.example.ui.theme.SchoolMuted
import com.example.ui.theme.SchoolPrimary
import com.example.util.UiPerformanceUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val noteAccentColors = listOf(
    Color(0xFFEA580C), // Vibrant Orange
    Color(0xFF2563EB), // Royal Blue
    Color(0xFF059669), // Emerald Green
    Color(0xFF7C3AED), // Deep Violet
    Color(0xFFD97706), // Warm Amber
    Color(0xFF0D9488)  // Ocean Teal
)

private val noteSubjects = listOf(
    "አጠቃላይ",
    "ሒሳብ",
    "ፊዚክስ",
    "ኬሚስትሪ",
    "ባዮሎጂ",
    "እንግሊዝኛ",
    "አማርኛ",
    "ታሪክ"
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun NotesScreen(
    notes: List<StudentNoteEntity>,
    onSaveNote: (id: String?, title: String, content: String, subject: String, colorIndex: Int) -> Unit,
    onDeleteNote: (String) -> Unit,
    onBack: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val lang = LocalAppLanguage.current

    var isEditorOpen by remember { mutableStateOf(false) }
    var editingNoteId by remember { mutableStateOf<String?>(null) }
    var noteTitle by remember { mutableStateOf("") }
    var noteContent by remember { mutableStateOf("") }
    var noteSubject by remember { mutableStateOf("አጠቃላይ") }
    var noteColorIndex by remember { mutableIntStateOf(0) }

    var searchQuery by remember { mutableStateOf("") }
    var noteToDelete by remember { mutableStateOf<StudentNoteEntity?>(null) }

    // Handle back press depending on whether editor is open
    BackHandler {
        if (isEditorOpen) {
            isEditorOpen = false
        } else {
            onBack()
        }
    }

    // Delete confirmation dialog
    noteToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            title = {
                Text(
                    text = lang.pick("ማስታወሻውን መሰረዝ ይፈልጋሉ?", "Delete Note?"),
                    fontWeight = FontWeight.Bold,
                    color = SchoolError
                )
            },
            text = {
                Text(
                    text = lang.pick(
                        "'${target.title}' ከኖት ቡክዎ ላይ በቋሚነት ይሰረዛል።",
                        "'${target.title}' will be permanently deleted from your notebook."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNote(target.id)
                        noteToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SchoolError)
                ) {
                    Text(lang.pick("አዎ፣ ሰርዝ", "Delete"), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { noteToDelete = null }) {
                    Text(lang.pick("ተመለስ", "Cancel"))
                }
            }
        )
    }

    if (isEditorOpen) {
        val activeAccent = noteAccentColors[noteColorIndex.coerceIn(0, noteAccentColors.lastIndex)]
        val canSave = noteTitle.isNotBlank() || noteContent.isNotBlank()
        val editorScrollState = rememberScrollState()
        val coroutineScope = rememberCoroutineScope()
        val density = LocalDensity.current
        val isImeVisible = WindowInsets.isImeVisible
        val imeBottomPx = WindowInsets.ime.getBottom(density)

        val titleBringIntoView = remember { BringIntoViewRequester() }
        val noteBringIntoView = remember { BringIntoViewRequester() }
        var isTitleFocused by remember { mutableStateOf(false) }
        var isNoteFocused by remember { mutableStateOf(false) }
        var noteWrapperSize by remember { mutableStateOf(IntSize.Zero) }

        var noteFieldValue by remember(editingNoteId, isEditorOpen) {
            mutableStateOf(
                TextFieldValue(
                    text = noteContent,
                    selection = TextRange(noteContent.length)
                )
            )
        }

        // Sync external resets if noteContent changed externally
        LaunchedEffect(noteContent) {
            if (noteFieldValue.text != noteContent) {
                noteFieldValue = TextFieldValue(
                    text = noteContent,
                    selection = TextRange(noteContent.length)
                )
            }
        }

        // Auto-scroll Title input into view above keyboard when focused or keyboard opens
        LaunchedEffect(isTitleFocused, imeBottomPx) {
            if (isTitleFocused) {
                delay(180)
                titleBringIntoView.bringIntoView()
            }
        }

        // Auto-scroll active Note input & cursor position clearly above keyboard
        LaunchedEffect(isNoteFocused, imeBottomPx, noteFieldValue.selection, noteFieldValue.text, noteWrapperSize) {
            if (isNoteFocused) {
                delay(120)
                if (noteWrapperSize.height > 0 && noteWrapperSize.width > 0) {
                    val textLen = noteFieldValue.text.length
                    val cursorIdx = noteFieldValue.selection.end.coerceIn(0, textLen)
                    val totalLines = maxOf(1, noteFieldValue.text.count { it == '\n' } + 1)
                    val cursorLine = noteFieldValue.text.substring(0, cursorIdx).count { it == '\n' }
                    val charProgress = if (textLen > 0) cursorIdx.toFloat() / textLen else 1f
                    val lineProgress = if (totalLines > 1) cursorLine.toFloat() / (totalLines - 1) else charProgress
                    val progress = maxOf(charProgress, lineProgress).coerceIn(0f, 1f)

                    val clearancePx = with(density) { 48.dp.toPx() }
                    val contentHeightPx = (noteWrapperSize.height - clearancePx).coerceAtLeast(1f)
                    val minLinePx = with(density) { 56.dp.toPx() }
                    val cursorBottomPx = (minLinePx + (contentHeightPx - minLinePx) * progress + clearancePx)
                        .coerceIn(minLinePx, noteWrapperSize.height.toFloat())
                    val cursorTopPx = (cursorBottomPx - with(density) { 120.dp.toPx() }).coerceAtLeast(0f)

                    noteBringIntoView.bringIntoView(
                        Rect(
                            left = 0f,
                            top = cursorTopPx,
                            right = noteWrapperSize.width.toFloat(),
                            bottom = cursorBottomPx
                        )
                    )
                } else {
                    noteBringIntoView.bringIntoView()
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .imePadding()
                .testTag("note_editor_screen")
        ) {
            // Sticky Editor Top Action Row (always reachable even with keyboard open)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.background,
                shadowElevation = if (editorScrollState.value > 0) 3.dp else 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = { isEditorOpen = false },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("note_editor_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "ተመለስ",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (editingNoteId == null) {
                                lang.pick("አዲስ ማስታወሻ (New Note)", "New Note")
                            } else {
                                lang.pick("ማስታወሻ አስተካክል", "Edit Note")
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = activeAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            onSaveNote(editingNoteId, noteTitle, noteContent, noteSubject, noteColorIndex)
                            isEditorOpen = false
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = activeAccent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("save_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Save Note",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lang.pick("አስቀምጥ / Save", "Save"),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Entire form body smoothly scrollable above keyboard with generous bottom breathing room
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(editorScrollState)
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp)
                    .navigationBarsPadding()
            ) {
                // Subject tag selector row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    noteSubjects.forEach { subj ->
                        val selected = noteSubject == subj
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) activeAccent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) activeAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { noteSubject = subj }
                        ) {
                            Text(
                                text = subj,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Color accent dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = lang.pick("ቀለም:", "Color:"),
                        fontSize = 12.sp,
                        color = SchoolMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                    noteAccentColors.forEachIndexed { idx, color ->
                        val isSelected = noteColorIndex == idx
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 30.dp else 24.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.7f),
                                    shape = CircleShape
                                )
                                .clickable { noteColorIndex = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 1. Title Input (ከላይ ርዕስ) with auto bring-into-view
                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    label = { Text(lang.pick("ርዕስ (Title)", "Title")) },
                    placeholder = { Text(lang.pick("የማስታወሻውን ርዕስ እዚህ ይጻፉ...", "Write your note title here...")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = activeAccent,
                        focusedLabelColor = activeAccent,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(titleBringIntoView)
                        .onFocusChanged { focusState ->
                            isTitleFocused = focusState.isFocused
                            if (focusState.isFocused) {
                                coroutineScope.launch {
                                    delay(180)
                                    titleBringIntoView.bringIntoView()
                                }
                            }
                        }
                        .testTag("note_title_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 2. Content Input (ከታች ማስታወሻ) wrapped with bottom breathing space for clear typing above keyboard
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(noteBringIntoView)
                        .onSizeChanged { noteWrapperSize = it }
                ) {
                    OutlinedTextField(
                        value = noteFieldValue,
                        onValueChange = { updated ->
                            noteFieldValue = updated
                            noteContent = updated.text
                        },
                        label = { Text(lang.pick("ማስታወሻ (Note)", "Note")) },
                        placeholder = { Text(lang.pick("የሚፈልጉትን ትምህርት ወይም ማስታወሻ በዝርዝር እዚህ ይጻፉ...", "Write your study note or summary here...")) },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            lineHeight = 23.sp
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = activeAccent,
                            focusedLabelColor = activeAccent,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 210.dp)
                            .onFocusChanged { focusState ->
                                isNoteFocused = focusState.isFocused
                                if (focusState.isFocused) {
                                    coroutineScope.launch {
                                        delay(200)
                                        noteBringIntoView.bringIntoView()
                                    }
                                }
                            }
                            .testTag("note_content_input")
                    )

                    // Built-in bottom breathing space inside the Note wrapper so cursor lines sit clearly above the keyboard
                    Spacer(modifier = Modifier.height(if (isImeVisible) 48.dp else 12.dp))
                }

                // Bottom Save / Done Action Bar for effortless saving
                Button(
                    onClick = {
                        onSaveNote(editingNoteId, noteTitle, noteContent, noteSubject, noteColorIndex)
                        isEditorOpen = false
                    },
                    enabled = canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_note_bottom_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activeAccent,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = lang.pick("Done / Save (አስቀምጥ)", "Save Note"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Extra scrollable bottom clearance when keyboard is open so the whole form scrolls freely above IME
                Spacer(modifier = Modifier.height(if (isImeVisible) 96.dp else 24.dp))
            }
        }
    } else {
        // ======================================
        // NOTES LIST SCREEN WITH FLOATING (+) BUTTON
        // ======================================
        val filteredNotes = remember(notes, searchQuery) {
            if (searchQuery.isBlank()) {
                notes
            } else {
                val q = searchQuery.trim().lowercase()
                notes.filter {
                    it.title.lowercase().contains(q) ||
                        it.content.lowercase().contains(q) ||
                        it.subject.lowercase().contains(q)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("notes_screen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFEA580C).copy(alpha = 0.14f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = Color(0xFFEA580C),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = lang.pick("Notes / የግል ኖት ቡክ", "Personal Study Notebook"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = SchoolPrimary
                            )
                            Text(
                                text = lang.pick("የትምህርት ማስታወሻዎችዎን እዚህ ይጻፉና ያስቀምጡ", "Write and organize your study notes offline"),
                                fontSize = 12.sp,
                                color = SchoolMuted
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFEA580C).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color(0xFFEA580C).copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = lang.pick("${notes.size} ኖቶች", "${notes.size} notes"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEA580C),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search bar if there are notes
                if (notes.isNotEmpty()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(lang.pick("ማስታወሻ በርዕስ ወይም በትምህርት ይፈልጉ...", "Search notes by title or subject...")) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "ፈልግ",
                                tint = SchoolMuted
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "አጽዳ",
                                        tint = SchoolMuted
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notes_search_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (filteredNotes.isEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFEA580C).copy(alpha = 0.12f),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.EditNote,
                                        contentDescription = null,
                                        tint = Color(0xFFEA580C),
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = if (searchQuery.isNotEmpty()) {
                                    lang.pick("የተፈለገው ማስታወሻ አልተገኘም", "No matching notes found")
                                } else {
                                    lang.pick("ምንም የተቀመጠ ማስታወሻ የለም", "No saved notes yet")
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = if (searchQuery.isNotEmpty()) {
                                    lang.pick("እባክዎ ሌላ ቃል ይሞክሩ።", "Please try a different keyword.")
                                } else {
                                    lang.pick(
                                        "አዲስ ማስታወሻ ለመጻፍ ከታች በስክሪኑ ቀኝ ጥግ ላይ የሚታየውን የፕላስ ምልክት (+) ይጫኑ።",
                                        "Tap the (+) button at the bottom right corner to create your first note."
                                    )
                                },
                                color = SchoolMuted,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp
                            )

                            if (searchQuery.isEmpty()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        editingNoteId = null
                                        noteTitle = ""
                                        noteContent = ""
                                        noteSubject = "አጠቃላይ"
                                        noteColorIndex = 0
                                        isEditorOpen = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C))
                                ) {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(lang.pick("አዲስ ማስታወሻ ጻፍ (+)", "Create Note (+)"), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 96.dp),
                        modifier = Modifier.testTag("notes_list")
                    ) {
                        items(
                            items = filteredNotes,
                            key = { it.id },
                            contentType = { "note_card" }
                        ) { note ->
                            val accent = noteAccentColors[note.colorIndex.coerceIn(0, noteAccentColors.lastIndex)]
                            val dateStr = remember(note.updatedAt) {
                                UiPerformanceUtils.formatDateTime(note.updatedAt)
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        editingNoteId = note.id
                                        noteTitle = note.title
                                        noteContent = note.content
                                        noteSubject = note.subject
                                        noteColorIndex = note.colorIndex
                                        isEditorOpen = true
                                    }
                                    .testTag("note_card_${note.id}"),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isDark) Color(0xFF1E293B) else Color.White
                                ),
                                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.35f))
                            ) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    // Colored vertical notebook spine bar
                                    Box(
                                        modifier = Modifier
                                            .width(6.dp)
                                            .height(110.dp)
                                            .background(accent)
                                    )

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = accent.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = note.subject,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }

                                            IconButton(
                                                onClick = { noteToDelete = note },
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .testTag("delete_note_${note.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "ሰርዝ",
                                                    tint = SchoolError.copy(alpha = 0.85f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Text(
                                            text = note.title,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        if (note.content.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = note.content,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                lineHeight = 18.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Text(
                                            text = "🕒 $dateStr",
                                            fontSize = 10.sp,
                                            color = SchoolMuted
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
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

            // Prominent Floating Action Button (+)
            FloatingActionButton(
                onClick = {
                    editingNoteId = null
                    noteTitle = ""
                    noteContent = ""
                    noteSubject = "አጠቃላይ"
                    noteColorIndex = 0
                    isEditorOpen = true
                },
                containerColor = Color(0xFFEA580C),
                contentColor = Color.White,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(20.dp)
                    .size(60.dp)
                    .testTag("add_note_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "አዲስ ማስታወሻ ጻፍ",
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}
