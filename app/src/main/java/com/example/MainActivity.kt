package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ui.viewmodel.EduMindViewModel
import com.example.data.ui.viewmodel.MainTab
import com.example.ui.screens.*
import com.example.ui.theme.EduMindTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EduMindTheme {
                EduMindApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EduMindApp(
    viewModel: EduMindViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.edumind_app_icon_1785150402976),
                            contentDescription = "App Icon",
                            modifier = Modifier.size(32.dp)
                        )
                        Column {
                            Text(
                                text = "EduMind AI",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Learn Smarter. Understand Deeper.",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = androidx.compose.foundation.shape.CircleShape,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                    ) {
                        Text(
                            text = uiState.selectedMode,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(modifier = Modifier.testTag("bottom_navigation")) {
                NavigationBarItem(
                    selected = uiState.currentTab == MainTab.HOME,
                    onClick = { viewModel.selectTab(MainTab.HOME) },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home", fontSize = 10.sp) },
                    modifier = Modifier.testTag("nav_home")
                )
                NavigationBarItem(
                    selected = uiState.currentTab == MainTab.ASSISTANT,
                    onClick = { viewModel.selectTab(MainTab.ASSISTANT) },
                    icon = { Icon(Icons.Default.Psychology, contentDescription = "Assistant") },
                    label = { Text("Assistant", fontSize = 10.sp) },
                    modifier = Modifier.testTag("nav_assistant")
                )
                NavigationBarItem(
                    selected = uiState.currentTab == MainTab.QUIZZES,
                    onClick = { viewModel.selectTab(MainTab.QUIZZES) },
                    icon = { Icon(Icons.Default.Quiz, contentDescription = "Quizzes") },
                    label = { Text("Quizzes", fontSize = 10.sp) },
                    modifier = Modifier.testTag("nav_quizzes")
                )
                NavigationBarItem(
                    selected = uiState.currentTab == MainTab.FLASHCARDS,
                    onClick = { viewModel.selectTab(MainTab.FLASHCARDS) },
                    icon = { Icon(Icons.Default.Style, contentDescription = "Flashcards") },
                    label = { Text("Flashcards", fontSize = 10.sp) },
                    modifier = Modifier.testTag("nav_flashcards")
                )
                NavigationBarItem(
                    selected = uiState.currentTab == MainTab.PLANNER,
                    onClick = { viewModel.selectTab(MainTab.PLANNER) },
                    icon = { Icon(Icons.Default.CalendarToday, contentDescription = "Planner") },
                    label = { Text("Planner", fontSize = 10.sp) },
                    modifier = Modifier.testTag("nav_planner")
                )
                NavigationBarItem(
                    selected = uiState.currentTab == MainTab.LIBRARY,
                    onClick = { viewModel.selectTab(MainTab.LIBRARY) },
                    icon = { Icon(Icons.Default.Bookmark, contentDescription = "Library") },
                    label = { Text("Library", fontSize = 10.sp) },
                    modifier = Modifier.testTag("nav_library")
                )
            }
        },
        contentWindowInsets = WindowInsets.systemBars
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.currentTab) {
                MainTab.HOME -> HomeScreen(
                    uiState = uiState,
                    isApiKeyConfigured = viewModel.isApiKeyConfigured,
                    onSelectTab = { viewModel.selectTab(it) },
                    onSelectMode = { viewModel.selectMode(it) },
                    onSelectSubject = { viewModel.selectSubject(it) }
                )
                MainTab.ASSISTANT -> AssistantScreen(
                    viewModel = viewModel,
                    uiState = uiState
                )
                MainTab.QUIZZES -> QuizScreen(
                    viewModel = viewModel,
                    uiState = uiState
                )
                MainTab.FLASHCARDS -> FlashcardScreen(
                    viewModel = viewModel,
                    uiState = uiState
                )
                MainTab.PLANNER -> StudyPlannerScreen(
                    viewModel = viewModel,
                    uiState = uiState
                )
                MainTab.LIBRARY -> LibraryScreen(
                    viewModel = viewModel
                )
            }
        }
    }
}
