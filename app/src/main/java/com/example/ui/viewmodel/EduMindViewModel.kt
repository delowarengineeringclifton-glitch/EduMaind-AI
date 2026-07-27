package com.example.data.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeneratedFlashcardDeckDto
import com.example.data.api.GeneratedQuizDto
import com.example.data.api.GeneratedStudyPlanDto
import com.example.data.api.QuizQuestionDto
import com.example.data.db.EduMindDatabase
import com.example.data.db.entities.*
import com.example.data.repository.EduMindRepository
import com.squareup.moshi.Types
import com.squareup.moshi.Moshi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class MainTab {
    HOME,
    ASSISTANT,
    QUIZZES,
    FLASHCARDS,
    PLANNER,
    LIBRARY
}

data class AssistantChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: String, // "USER" or "EDUMIND"
    val message: String,
    val subject: String = "General",
    val mode: String = "Tutor",
    val timestamp: Long = System.currentTimeMillis()
)

data class EduMindUiState(
    val currentTab: MainTab = MainTab.HOME,
    val selectedMode: String = "Tutor", // "Tutor", "Problem Solver", "Research Assistant", "PDF/Document Learning", "Image & Handwriting Solver"
    val selectedSubject: String = "Mathematics",
    val selectedLevel: String = "Intermediate",
    
    // Assistant state
    val promptInput: String = "",
    val attachedDocumentText: String = "",
    val attachedImageBase64: String? = null,
    val isLoadingAiResponse: Boolean = false,
    val chatMessages: List<AssistantChatMessage> = emptyList(),
    val lastQuestionAnswer: Pair<String, String>? = null, // For "I don't understand" button
    
    // Quiz state
    val activeQuiz: GeneratedQuizDto? = null,
    val activeQuizEntityId: Long? = null,
    val currentQuestionIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val quizScore: Int = 0,
    val isAnswerSubmitted: Boolean = false,
    val isQuizFinished: Boolean = false,
    val isGeneratingQuiz: Boolean = false,
    val quizTopicInput: String = "",

    // Flashcard state
    val selectedDeck: FlashcardDeckEntity? = null,
    val flashcardList: List<FlashcardItemEntity> = emptyList(),
    val currentCardIndex: Int = 0,
    val isCardFlipped: Boolean = false,
    val isGeneratingFlashcards: Boolean = false,
    val flashcardTopicInput: String = "",

    // Study Planner state
    val isGeneratingPlan: Boolean = false,
    val planSubjectInput: String = "Computer Science",
    val planGoalInput: String = "Master Data Structures & Algorithms",
    val planDaysInput: Int = 7
)

class EduMindViewModel(application: Application) : AndroidViewModel(application) {

    private val db = EduMindDatabase.getInstance(application)
    private val repository = EduMindRepository(db.eduMindDao())

    private val _uiState = MutableStateFlow(EduMindUiState())
    val uiState: StateFlow<EduMindUiState> = _uiState.asStateFlow()

    val isApiKeyConfigured: Boolean
        get() = repository.isApiKeyConfigured()

    // Room DB Flow States
    val savedNotes: StateFlow<List<StudyNoteEntity>> = repository.allNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedDecks: StateFlow<List<FlashcardDeckEntity>> = repository.allDecks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedQuizzes: StateFlow<List<QuizEntity>> = repository.allQuizzes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyPlanItems: StateFlow<List<StudyPlanItemEntity>> = repository.allStudyPlanItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Welcome message
        val welcomeMsg = AssistantChatMessage(
            sender = "EDUMIND",
            message = "Hello! I'm EduMind AI, your personal study and research assistant. Select a mode or subject above, ask any question, paste study notes, or snap a problem photo to begin!"
        )
        _uiState.update { it.copy(chatMessages = listOf(welcomeMsg)) }
    }

    // --- Tab Navigation ---
    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun selectMode(mode: String) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun selectSubject(subject: String) {
        _uiState.update { it.copy(selectedSubject = subject) }
    }

    fun selectLevel(level: String) {
        _uiState.update { it.copy(selectedLevel = level) }
    }

    fun updatePromptInput(input: String) {
        _uiState.update { it.copy(promptInput = input) }
    }

    fun updateAttachedDocumentText(text: String) {
        _uiState.update { it.copy(attachedDocumentText = text) }
    }

    fun attachImageBase64(base64: String?) {
        _uiState.update { it.copy(attachedImageBase64 = base64) }
    }

    // --- AI Learning Assistant ---
    fun submitAiQuery() {
        val currentState = _uiState.value
        val queryText = when {
            currentState.promptInput.isNotBlank() -> currentState.promptInput
            currentState.attachedDocumentText.isNotBlank() -> "Please analyze this document:\n" + currentState.attachedDocumentText
            currentState.attachedImageBase64 != null -> "Please examine this attached image/diagram and explain it in detail."
            else -> return
        }

        val userMessage = AssistantChatMessage(
            sender = "USER",
            message = queryText,
            subject = currentState.selectedSubject,
            mode = currentState.selectedMode
        )

        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMessage,
                promptInput = "",
                isLoadingAiResponse = true
            )
        }

        viewModelScope.launch {
            val responseText = repository.askLearningAssistant(
                userQuery = queryText,
                subject = currentState.selectedSubject,
                userLevel = currentState.selectedLevel,
                mode = currentState.selectedMode,
                imageBase64 = currentState.attachedImageBase64
            )

            val aiMessage = AssistantChatMessage(
                sender = "EDUMIND",
                message = responseText,
                subject = currentState.selectedSubject,
                mode = currentState.selectedMode
            )

            _uiState.update {
                it.copy(
                    chatMessages = it.chatMessages + aiMessage,
                    isLoadingAiResponse = false,
                    attachedImageBase64 = null,
                    lastQuestionAnswer = Pair(queryText, responseText)
                )
            }
        }
    }

    fun requestSimplerExplanation() {
        val lastPair = _uiState.value.lastQuestionAnswer ?: return
        
        val userReq = AssistantChatMessage(
            sender = "USER",
            message = "I don't understand that response. Could you explain it simpler with an analogy?"
        )

        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userReq,
                isLoadingAiResponse = true
            )
        }

        viewModelScope.launch {
            val simplerText = repository.reExplainSimpler(lastPair.first, lastPair.second)
            val aiMessage = AssistantChatMessage(
                sender = "EDUMIND",
                message = simplerText,
                subject = _uiState.value.selectedSubject,
                mode = "Live Support"
            )

            _uiState.update {
                it.copy(
                    chatMessages = it.chatMessages + aiMessage,
                    isLoadingAiResponse = false
                )
            }
        }
    }

    fun saveCurrentAiAnswerAsNote(title: String, content: String, contentType: String = "SUMMARY") {
        viewModelScope.launch {
            repository.saveNote(
                title = title.ifBlank { "${_uiState.value.selectedSubject} Study Note" },
                subject = _uiState.value.selectedSubject,
                content = content,
                type = contentType
            )
        }
    }

    // --- Quiz Module ---
    fun updateQuizTopicInput(input: String) {
        _uiState.update { it.copy(quizTopicInput = input) }
    }

    fun generateQuiz(topicOverride: String? = null) {
        val topic = topicOverride ?: _uiState.value.quizTopicInput.ifBlank { _uiState.value.selectedSubject }
        _uiState.update { it.copy(isGeneratingQuiz = true) }

        viewModelScope.launch {
            val quizDto = repository.generateQuiz(topic, _uiState.value.selectedSubject, 5)
            if (quizDto != null && quizDto.questions.isNotEmpty()) {
                val entityId = repository.saveQuiz(quizDto)
                _uiState.update {
                    it.copy(
                        activeQuiz = quizDto,
                        activeQuizEntityId = entityId,
                        currentQuestionIndex = 0,
                        selectedOptionIndex = null,
                        quizScore = 0,
                        isAnswerSubmitted = false,
                        isQuizFinished = false,
                        isGeneratingQuiz = false
                    )
                }
            } else {
                _uiState.update { it.copy(isGeneratingQuiz = false) }
            }
        }
    }

    fun selectQuizOption(index: Int) {
        if (_uiState.value.isAnswerSubmitted) return
        _uiState.update { it.copy(selectedOptionIndex = index) }
    }

    fun submitQuizAnswer() {
        val state = _uiState.value
        val quiz = state.activeQuiz ?: return
        val currentQ = quiz.questions.getOrNull(state.currentQuestionIndex) ?: return
        val selected = state.selectedOptionIndex ?: return

        val isCorrect = selected == currentQ.correctIndex
        val newScore = if (isCorrect) state.quizScore + 1 else state.quizScore

        _uiState.update {
            it.copy(
                isAnswerSubmitted = true,
                quizScore = newScore
            )
        }
    }

    fun nextQuizQuestion() {
        val state = _uiState.value
        val quiz = state.activeQuiz ?: return

        if (state.currentQuestionIndex + 1 < quiz.questions.size) {
            _uiState.update {
                it.copy(
                    currentQuestionIndex = it.currentQuestionIndex + 1,
                    selectedOptionIndex = null,
                    isAnswerSubmitted = false
                )
            }
        } else {
            // Finish quiz
            _uiState.update { it.copy(isQuizFinished = true) }
            state.activeQuizEntityId?.let { id ->
                viewModelScope.launch {
                    repository.updateQuizScore(id, state.quizScore, quiz.questions.size)
                }
            }
        }
    }

    fun loadQuizFromEntity(quizEntity: QuizEntity) {
        viewModelScope.launch {
            try {
                val moshi = Moshi.Builder().build()
                val type = Types.newParameterizedType(List::class.java, QuizQuestionDto::class.java)
                val adapter = moshi.adapter<List<QuizQuestionDto>>(type)
                val questions = adapter.fromJson(quizEntity.questionsJson) ?: emptyList()
                if (questions.isNotEmpty()) {
                    val dto = GeneratedQuizDto(quizEntity.title, quizEntity.subject, questions)
                    _uiState.update {
                        it.copy(
                            activeQuiz = dto,
                            activeQuizEntityId = quizEntity.id,
                            currentQuestionIndex = 0,
                            selectedOptionIndex = null,
                            quizScore = quizEntity.score,
                            isAnswerSubmitted = false,
                            isQuizFinished = false,
                            currentTab = MainTab.QUIZZES
                        )
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    // --- Flashcards Module ---
    fun updateFlashcardTopicInput(input: String) {
        _uiState.update { it.copy(flashcardTopicInput = input) }
    }

    fun generateFlashcards() {
        val topic = _uiState.value.flashcardTopicInput.ifBlank { _uiState.value.selectedSubject }
        _uiState.update { it.copy(isGeneratingFlashcards = true) }

        viewModelScope.launch {
            val deckDto = repository.generateFlashcards(topic, _uiState.value.selectedSubject, 6)
            if (deckDto != null && deckDto.cards.isNotEmpty()) {
                val deckId = repository.saveDeckAndCards(deckDto)
                val deckEntity = FlashcardDeckEntity(id = deckId, title = deckDto.deckTitle, subject = deckDto.category)
                loadDeck(deckEntity)
            }
            _uiState.update { it.copy(isGeneratingFlashcards = false) }
        }
    }

    fun loadDeck(deck: FlashcardDeckEntity) {
        _uiState.update { it.copy(selectedDeck = deck, currentCardIndex = 0, isCardFlipped = false) }
        viewModelScope.launch {
            repository.getFlashcardsForDeck(deck.id).collect { cards ->
                _uiState.update { it.copy(flashcardList = cards) }
            }
        }
    }

    fun flipFlashcard() {
        _uiState.update { it.copy(isCardFlipped = !it.isCardFlipped) }
    }

    fun nextFlashcard() {
        val state = _uiState.value
        if (state.flashcardList.isNotEmpty() && state.currentCardIndex + 1 < state.flashcardList.size) {
            _uiState.update {
                it.copy(currentCardIndex = it.currentCardIndex + 1, isCardFlipped = false)
            }
        }
    }

    fun prevFlashcard() {
        val state = _uiState.value
        if (state.currentCardIndex > 0) {
            _uiState.update {
                it.copy(currentCardIndex = it.currentCardIndex - 1, isCardFlipped = false)
            }
        }
    }

    fun toggleFlashcardMastery() {
        val state = _uiState.value
        val card = state.flashcardList.getOrNull(state.currentCardIndex) ?: return
        viewModelScope.launch {
            repository.updateFlashcardMastery(card.id, !card.isMastered)
        }
    }

    // --- Study Planner Module ---
    fun updatePlanInputs(subject: String, goal: String, days: Int) {
        _uiState.update {
            it.copy(
                planSubjectInput = subject,
                planGoalInput = goal,
                planDaysInput = days
            )
        }
    }

    fun generateStudyPlan() {
        val state = _uiState.value
        _uiState.update { it.copy(isGeneratingPlan = true) }

        viewModelScope.launch {
            val planDto = repository.generateStudyPlan(
                subject = state.planSubjectInput,
                targetGoal = state.planGoalInput,
                durationDays = state.planDaysInput
            )
            if (planDto != null) {
                repository.saveStudyPlan(planDto)
            }
            _uiState.update { it.copy(isGeneratingPlan = false) }
        }
    }

    fun toggleStudyTask(task: StudyPlanItemEntity) {
        viewModelScope.launch {
            repository.toggleStudyTaskCompletion(task.id, task.isCompleted)
        }
    }

    // --- Saved Items Delete / Toggle ---
    fun toggleNoteFavorite(note: StudyNoteEntity) {
        viewModelScope.launch {
            repository.toggleNoteFavorite(note.id, note.isFavorite)
        }
    }

    fun deleteNote(note: StudyNoteEntity) {
        viewModelScope.launch { repository.deleteNote(note) }
    }

    fun deleteDeck(deck: FlashcardDeckEntity) {
        viewModelScope.launch { repository.deleteDeck(deck) }
    }

    fun deleteQuiz(quiz: QuizEntity) {
        viewModelScope.launch { repository.deleteQuiz(quiz) }
    }
}
