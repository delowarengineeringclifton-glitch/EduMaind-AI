package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ui.viewmodel.AssistantChatMessage
import com.example.data.ui.viewmodel.EduMindUiState
import com.example.data.ui.viewmodel.EduMindViewModel
import java.io.ByteArrayOutputStream

val LearningModes = listOf(
    "Tutor", "Problem Solver", "Research Assistant", "PDF/Document Learning", "Image & Handwriting Solver"
)

val KnowledgeLevels = listOf("Beginner", "Intermediate", "Advanced", "Researcher")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(
    viewModel: EduMindViewModel,
    uiState: EduMindUiState
) {
    val listState = rememberLazyListState()
    val clipboardManager = LocalClipboardManager.current
    var showDocumentDialog by remember { mutableStateOf(false) }
    var showImagePresetDialog by remember { mutableStateOf(false) }
    var noteTitleInput by remember { mutableStateOf("") }
    var savingNoteContent by remember { mutableStateOf<String?>(null) }

    // Scroll to bottom on new message
    LaunchedEffect(uiState.chatMessages.size) {
        if (uiState.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.chatMessages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Mode & Subject Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Mode Selector
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("assistant_mode_row")
                ) {
                    items(LearningModes) { mode ->
                        val isSel = uiState.selectedMode == mode
                        FilterChip(
                            selected = isSel,
                            onClick = { viewModel.selectMode(mode) },
                            label = { Text(mode, fontSize = 12.sp) },
                            leadingIcon = if (isSel) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Level Selector Dropdown / Chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(KnowledgeLevels) { lvl ->
                            val isSel = uiState.selectedLevel == lvl
                            SuggestionChip(
                                onClick = { viewModel.selectLevel(lvl) },
                                label = { Text(lvl, fontSize = 11.sp) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        }
                    }

                    // Current Subject indicator
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape
                    ) {
                        Text(
                            text = uiState.selectedSubject,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Attached Indicator Banner
        if (uiState.attachedDocumentText.isNotBlank() || uiState.attachedImageBase64 != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.attachedImageBase64 != null) Icons.Default.Image else Icons.Default.Attachment,
                            contentDescription = "Attachment",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = if (uiState.attachedImageBase64 != null) "Academic Diagram Attached" else "Document / Lecture Notes Attached",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    IconButton(
                        onClick = {
                            viewModel.updateAttachedDocumentText("")
                            viewModel.attachImageBase64(null)
                        },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
        }

        // Chat Message List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(uiState.chatMessages) { msg ->
                ChatMessageItem(
                    message = msg,
                    onCopy = { clipboardManager.setText(AnnotatedString(msg.message)) },
                    onSaveNote = { savingNoteContent = msg.message }
                )
            }

            if (uiState.isLoadingAiResponse) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = "EduMind AI is reasoning step-by-step...",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Live Explanation Booster ("I don't understand" button)
        if (uiState.lastQuestionAnswer != null && !uiState.isLoadingAiResponse) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Confused by the answer?",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { viewModel.requestSimplerExplanation() },
                        modifier = Modifier.testTag("btn_explain_simpler")
                    ) {
                        Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("I don't understand (ELI5)", fontSize = 12.sp)
                    }
                }
            }
        }

        // Input Action Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Attach Document / PDF Text Button
                IconButton(
                    onClick = { showDocumentDialog = true },
                    modifier = Modifier.testTag("btn_attach_doc")
                ) {
                    Icon(
                        imageVector = Icons.Default.NoteAdd,
                        contentDescription = "Attach Document",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                // Attach Image / Diagram Button
                IconButton(
                    onClick = { showImagePresetDialog = true },
                    modifier = Modifier.testTag("btn_attach_img")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = "Attach Diagram/Image",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }

                // Input Text Box
                OutlinedTextField(
                    value = uiState.promptInput,
                    onValueChange = { viewModel.updatePromptInput(it) },
                    placeholder = {
                        Text(
                            text = when (uiState.selectedMode) {
                                "Problem Solver" -> "Enter problem statement or equation..."
                                "Research Assistant" -> "Ask research paper question or gap..."
                                "PDF/Document Learning" -> "Ask question on document text..."
                                else -> "Ask EduMind AI anything about ${uiState.selectedSubject}..."
                            },
                            fontSize = 13.sp
                        )
                    },
                    maxLines = 4,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_prompt_textfield"),
                    shape = CircleShape
                )

                // Send Button
                FloatingActionButton(
                    onClick = { viewModel.submitAiQuery() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_send_prompt")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
        }
    }

    // Modal Dialog: Document / PDF Text Input
    if (showDocumentDialog) {
        var tempDocText by remember { mutableStateOf(uiState.attachedDocumentText) }
        AlertDialog(
            onDismissRequest = { showDocumentDialog = false },
            title = { Text("Paste Lecture Notes or PDF Text") },
            text = {
                OutlinedTextField(
                    value = tempDocText,
                    onValueChange = { tempDocText = it },
                    placeholder = { Text("Paste chapter text, article abstract, or lecture notes here...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    maxLines = 10
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateAttachedDocumentText(tempDocText)
                    showDocumentDialog = false
                }) {
                    Text("Attach Document")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDocumentDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Modal Dialog: Academic Diagram Image Preset Generator
    if (showImagePresetDialog) {
        AlertDialog(
            onDismissRequest = { showImagePresetDialog = false },
            title = { Text("Select Academic Image Sample") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select a sample academic diagram or handwriting page to test Multimodal Gemini AI OCR:", fontSize = 12.sp)
                    
                    Button(
                        onClick = {
                            val b64 = createSampleAcademicImage("E = mc^2\nIntegral(2x dx) = x^2 + C")
                            viewModel.attachImageBase64(b64)
                            showImagePresetDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("📐 Math & Physics Equation Sample")
                    }

                    Button(
                        onClick = {
                            val b64 = createSampleAcademicImage("RLC Circuit: V = IR, L=2H, C=10uF, R=50 ohm")
                            viewModel.attachImageBase64(b64)
                            showImagePresetDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("⚡ Electrical Circuit Diagram")
                    }

                    Button(
                        onClick = {
                            val b64 = createSampleAcademicImage("Cell Mitosis: Prophase -> Metaphase -> Anaphase -> Telophase")
                            viewModel.attachImageBase64(b64)
                            showImagePresetDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🔬 Biology Diagram Notes")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showImagePresetDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Modal Dialog: Save Note
    if (savingNoteContent != null) {
        AlertDialog(
            onDismissRequest = { savingNoteContent = null },
            title = { Text("Save to EduMind Study Notes") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = noteTitleInput,
                        onValueChange = { noteTitleInput = it },
                        label = { Text("Note Title") },
                        placeholder = { Text("e.g., Quantum Mechanics Overview") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    savingNoteContent?.let { content ->
                        viewModel.saveCurrentAiAnswerAsNote(noteTitleInput, content)
                    }
                    savingNoteContent = null
                    noteTitleInput = ""
                }) {
                    Text("Save Note")
                }
            },
            dismissButton = {
                TextButton(onClick = { savingNoteContent = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ChatMessageItem(
    message: AssistantChatMessage,
    onCopy: () -> Unit,
    onSaveNote: () -> Unit
) {
    val isUser = message.sender == "USER"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 2.dp,
                bottomEnd = if (isUser) 2.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUser) "You" else "EduMind AI (${message.mode})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                    )
                    if (!isUser) {
                        Row {
                            IconButton(onClick = onCopy, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(14.dp))
                            }
                            IconButton(onClick = onSaveNote, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.BookmarkAdd, contentDescription = "Save Note", modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = message.message,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Generates a simple Base64 JPEG bitmap simulating an academic diagram/note photo
fun createSampleAcademicImage(titleText: String): String {
    val bitmap = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(AndroidColor.parseColor("#1E293B"))

    val paint = Paint().apply {
        color = AndroidColor.WHITE
        textSize = 22f
        isAntiAlias = true
    }
    canvas.drawText("EduMind Academic Note", 20f, 40f, paint)

    paint.color = AndroidColor.parseColor("#38BDF8")
    paint.textSize = 18f
    val lines = titleText.split("\n")
    var y = 90f
    for (line in lines) {
        canvas.drawText(line, 20f, y, paint)
        y += 35f
    }

    val stream = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
    return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
}
