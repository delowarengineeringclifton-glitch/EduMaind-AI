package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ui.viewmodel.EduMindUiState
import com.example.data.ui.viewmodel.MainTab

val AcademicSubjects = listOf(
    "Mathematics", "Physics", "Computer Science", "Electrical Eng",
    "Biology", "Chemistry", "Law & Legal Studies", "Finance & Economics",
    "Medical Science", "History", "Literature", "Psychology"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: EduMindUiState,
    isApiKeyConfigured: Boolean,
    onSelectTab: (MainTab) -> Unit,
    onSelectMode: (String) -> Unit,
    onSelectSubject: (String) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Warning Banner if API key not set
        if (!isApiKeyConfigured) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("api_key_warning_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Warning",
                        tint = MaterialTheme.colorScheme.error
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GEMINI API Key Required",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "Please add your GEMINI_API_KEY in the Secrets Panel in AI Studio to enable AI features.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        // Hero Card with Generated Image
        Card(
            shape = RoundedCornerShape(28.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_hero_card"),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Box(modifier = Modifier.height(200.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_learning_1785150415790),
                    contentDescription = "Hero Learning",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "EDUMIND AI",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Learn Smarter. Understand Deeper.",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "AI-Powered Learning, Problem Solving & Research Assistant",
                        fontSize = 12.sp,
                        color = Color.LightGray
                    )
                }
            }
        }

        // Quick Mode Selector Grid Title
        Text(
            text = "Learning Modes",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureTile(
                    title = "Smart AI Tutor",
                    subtitle = "Ask & learn any subject",
                    icon = Icons.Default.Psychology,
                    badgeColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f).testTag("tile_tutor")
                ) {
                    onSelectMode("Tutor")
                    onSelectTab(MainTab.ASSISTANT)
                }
                FeatureTile(
                    title = "Step Problem Solver",
                    subtitle = "Math, Coding & Calculations",
                    icon = Icons.Default.Calculate,
                    badgeColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f).testTag("tile_solver")
                ) {
                    onSelectMode("Problem Solver")
                    onSelectTab(MainTab.ASSISTANT)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureTile(
                    title = "PDF / Notes Learning",
                    subtitle = "Summarize & extract topics",
                    icon = Icons.Default.Description,
                    badgeColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f).testTag("tile_pdf")
                ) {
                    onSelectMode("PDF/Document Learning")
                    onSelectTab(MainTab.ASSISTANT)
                }
                FeatureTile(
                    title = "Image & Diagram OCR",
                    subtitle = "Photos, circuits, graphs",
                    icon = Icons.Default.CameraAlt,
                    badgeColor = Color(0xFF8B5CF6),
                    modifier = Modifier.weight(1f).testTag("tile_ocr")
                ) {
                    onSelectMode("Image & Handwriting Solver")
                    onSelectTab(MainTab.ASSISTANT)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureTile(
                    title = "Research Assistant",
                    subtitle = "Papers, gaps & citations",
                    icon = Icons.Default.MenuBook,
                    badgeColor = Color(0xFFEC4899),
                    modifier = Modifier.weight(1f).testTag("tile_research")
                ) {
                    onSelectMode("Research Assistant")
                    onSelectTab(MainTab.ASSISTANT)
                }
                FeatureTile(
                    title = "Quiz & Practice Exam",
                    subtitle = "AI test generator",
                    icon = Icons.Default.Quiz,
                    badgeColor = Color(0xFFF59E0B),
                    modifier = Modifier.weight(1f).testTag("tile_quiz")
                ) {
                    onSelectTab(MainTab.QUIZZES)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureTile(
                    title = "Flashcard Master",
                    subtitle = "3D Flip & Self testing",
                    icon = Icons.Default.Style,
                    badgeColor = Color(0xFF10B981),
                    modifier = Modifier.weight(1f).testTag("tile_flashcards")
                ) {
                    onSelectTab(MainTab.FLASHCARDS)
                }
                FeatureTile(
                    title = "AI Study Planner",
                    subtitle = "Schedule & goal tracking",
                    icon = Icons.Default.CalendarToday,
                    badgeColor = Color(0xFF06B6D4),
                    modifier = Modifier.weight(1f).testTag("tile_planner")
                ) {
                    onSelectTab(MainTab.PLANNER)
                }
            }
        }

        // Subjects Carousel
        Text(
            text = "Select Academic Discipline",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().testTag("subject_carousel")
        ) {
            items(AcademicSubjects) { subj ->
                val isSelected = uiState.selectedSubject == subj
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectSubject(subj) },
                    label = { Text(subj, fontSize = 13.sp) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null
                )
            }
        }

        // Jump to Assistant Action Button
        Button(
            onClick = { onSelectTab(MainTab.ASSISTANT) },
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("btn_start_learning")
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Launch Assistant (${uiState.selectedSubject})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
            }
        }
    }
}

@Composable
fun FeatureTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .clickable { onClick() }
            .height(115.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = badgeColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
        }
    }
}
