package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.entities.QuizEntity
import com.example.data.ui.viewmodel.EduMindUiState
import com.example.data.ui.viewmodel.EduMindViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    viewModel: EduMindViewModel,
    uiState: EduMindUiState
) {
    val savedQuizzes by viewModel.savedQuizzes.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Quiz Generator Card
        Card(
            shape = RoundedCornerShape(24.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            ),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth().testTag("quiz_generator_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "🎯 AI Practice Quiz Generator",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = uiState.quizTopicInput,
                        onValueChange = { viewModel.updateQuizTopicInput(it) },
                        placeholder = { Text("Topic e.g. Quantum Physics or Data Structures", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f).testTag("input_quiz_topic"),
                        shape = androidx.compose.foundation.shape.CircleShape,
                        singleLine = true
                    )

                    Button(
                        onClick = { viewModel.generateQuiz() },
                        enabled = !uiState.isGeneratingQuiz,
                        shape = androidx.compose.foundation.shape.CircleShape,
                        modifier = Modifier.testTag("btn_generate_quiz")
                    ) {
                        if (uiState.isGeneratingQuiz) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Generate")
                        }
                    }
                }
            }
        }

        // Active Quiz Player OR Saved Quizzes List
        val quiz = uiState.activeQuiz
        if (quiz != null && quiz.questions.isNotEmpty() && !uiState.isQuizFinished) {
            val currentQ = quiz.questions.getOrNull(uiState.currentQuestionIndex)
            if (currentQ != null) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f).testTag("quiz_player_card")
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Header Progress Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Question ${uiState.currentQuestionIndex + 1} of ${quiz.questions.size}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Score: ${uiState.quizScore}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { (uiState.currentQuestionIndex + 1).toFloat() / quiz.questions.size },
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Question Text
                            Text(
                                text = currentQ.question,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // Options List
                            currentQ.options.forEachIndexed { optIndex, optText ->
                                val isSelected = uiState.selectedOptionIndex == optIndex
                                val isCorrect = currentQ.correctIndex == optIndex

                                val cardColor = when {
                                    !uiState.isAnswerSubmitted -> if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    isCorrect -> Color(0xFFD1FAE5) // Green
                                    isSelected -> Color(0xFFFEE2E2) // Red
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }

                                val textColor = when {
                                    !uiState.isAnswerSubmitted -> if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    isCorrect -> Color(0xFF065F46)
                                    isSelected -> Color(0xFF991B1B)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = cardColor),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.selectQuizOption(optIndex) }
                                        .testTag("quiz_option_$optIndex")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "${('A' + optIndex)}.",
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                        Text(
                                            text = optText,
                                            fontSize = 14.sp,
                                            color = textColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            // Step-by-Step Explanation Box after submission
                            if (uiState.isAnswerSubmitted) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("quiz_explanation_box")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "💡 Explanation:",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = currentQ.explanation,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom Action Button
                        if (!uiState.isAnswerSubmitted) {
                            Button(
                                onClick = { viewModel.submitQuizAnswer() },
                                enabled = uiState.selectedOptionIndex != null,
                                modifier = Modifier.fillMaxWidth().testTag("btn_submit_quiz_answer")
                            ) {
                                Text("Submit Answer")
                            }
                        } else {
                            Button(
                                onClick = { viewModel.nextQuizQuestion() },
                                modifier = Modifier.fillMaxWidth().testTag("btn_next_quiz_question")
                            ) {
                                Text(
                                    if (uiState.currentQuestionIndex + 1 < quiz.questions.size) "Next Question" else "Finish & See Score"
                                )
                            }
                        }
                    }
                }
            }
        } else if (uiState.isQuizFinished) {
            // Finished Quiz Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth().testTag("quiz_finished_card")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Trophy",
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = "Quiz Completed!",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "You scored ${uiState.quizScore} out of ${quiz?.questions?.size ?: 0}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Button(
                        onClick = { viewModel.generateQuiz() },
                        modifier = Modifier.fillMaxWidth().testTag("btn_retake_quiz")
                    ) {
                        Text("Try Another Quiz")
                    }
                }
            }
        } else {
            // Saved Quizzes List Header
            Text(
                text = "Saved Quizzes & History",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (savedQuizzes.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Text(
                        text = "No saved quizzes yet. Enter a topic above and tap Generate to test your knowledge!",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(savedQuizzes) { q ->
                        SavedQuizCard(
                            quiz = q,
                            onPlay = { viewModel.loadQuizFromEntity(q) },
                            onDelete = { viewModel.deleteQuiz(q) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SavedQuizCard(
    quiz: QuizEntity,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().clickable { onPlay() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = quiz.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "Subject: ${quiz.subject} • Score: ${quiz.score}/${quiz.totalQuestions}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
