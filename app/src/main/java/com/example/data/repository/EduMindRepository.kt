package com.example.data.repository

import com.example.BuildConfig
import com.example.data.api.*
import com.example.data.db.dao.EduMindDao
import com.example.data.db.entities.*
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class EduMindRepository(private val dao: EduMindDao) {

    private val apiService = GeminiNetworkClient.apiService
    private val moshi = GeminiNetworkClient.moshi

    private val apiKey: String
        get() {
            val key = BuildConfig.GEMINI_API_KEY
            return if (key.isNull_or_empty() || key == "MY_GEMINI_API_KEY") "" else key
        }

    fun isApiKeyConfigured(): Boolean = apiKey.isNotBlank()

    private fun String?.isNull_or_empty(): Boolean = this.isNullOrEmpty()

    // --- Retry & Rate Limit Handling ---

    private fun isRateLimitError(e: Exception): Boolean {
        val message = e.message ?: ""
        val localized = e.localizedMessage ?: ""
        return (e is HttpException && e.code() == 429) ||
                message.contains("429") || localized.contains("429") ||
                message.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
                localized.contains("RESOURCE_EXHAUSTED", ignoreCase = true)
    }

    private suspend fun <T> executeApiCallWithRetryAndFallback(
        primaryCall: suspend () -> T,
        fallbackCall: (suspend () -> T)? = null,
        maxRetries: Int = 2
    ): T {
        var lastException: Exception? = null

        // Try primary
        try {
            return primaryCall()
        } catch (e: Exception) {
            lastException = e
            if (isRateLimitError(e) && fallbackCall != null) {
                try {
                    return fallbackCall()
                } catch (fe: Exception) {
                    lastException = fe
                }
            }
        }

        // Retry loop with exponential delay
        for (attempt in 1..maxRetries) {
            delay(1200L * attempt)
            try {
                return if (fallbackCall != null) fallbackCall() else primaryCall()
            } catch (e: Exception) {
                lastException = e
            }
        }

        throw lastException ?: RuntimeException("Gemini API call failed")
    }

    // --- Gemini AI Core Integrations ---

    suspend fun askLearningAssistant(
        userQuery: String,
        subject: String = "General",
        userLevel: String = "Intermediate",
        mode: String = "Tutor",
        imageBase64: String? = null
    ): String = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured()) {
            return@withContext "⚠️ Gemini API key is missing or invalid. Please configure your GEMINI_API_KEY in the Secrets Panel in AI Studio."
        }

        val promptBuilder = StringBuilder()
        promptBuilder.append("[Mode: $mode] [Subject: $subject] [User Knowledge Level: $userLevel]\n")
        promptBuilder.append("User Request:\n$userQuery\n\n")

        when (mode) {
            "Problem Solver" -> {
                promptBuilder.append("""
                    Please solve this step by step:
                    1. Quick Answer & Overview
                    2. Core Concept & Formulas
                    3. Detailed Calculation / Step-by-Step Logic
                    4. Common Pitfalls / Mistakes to Avoid
                    5. Shortcut / Faster Method (if applicable)
                    6. Similar Practice Problem with Answer
                """.trimIndent())
            }
            "Research Assistant" -> {
                promptBuilder.append("""
                    As a Research Assistant, analyze this research topic/paper:
                    1. Core Objective & Key Findings
                    2. Research Methodology & Framework
                    3. Critical Evaluation & Research Gaps
                    4. Related Literature Context & Citation Guidance
                    5. Practical Applications & Future Directives
                """.trimIndent())
            }
            "PDF/Document Learning" -> {
                promptBuilder.append("""
                    Analyze the uploaded/provided study material:
                    1. Comprehensive Chapter/Section Summary
                    2. Key Terminology & Definitions
                    3. Essential Formulas & Equations
                    4. Exam-Important Topics & Expected Questions
                """.trimIndent())
            }
            "Image & Handwriting Solver" -> {
                promptBuilder.append("""
                    Examine the provided image/handwriting/diagram:
                    1. Transcribe/Read visible text & diagram elements
                    2. Explain every section clearly
                    3. Solve any equations/circuits/graphs visible
                    4. Provide clean, formatted study notes
                """.trimIndent())
            }
            else -> {
                promptBuilder.append("Provide a clear, engaging, educational explanation with examples and real-world analogies.")
            }
        }

        val parts = mutableListOf<Part>()
        parts.add(Part(text = promptBuilder.toString()))

        if (!imageBase64.isNullOrBlank()) {
            parts.add(Part(inlineData = InlineData(mimeType = "image/jpeg", data = imageBase64)))
        }

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = parts)),
            systemInstruction = Content(parts = listOf(Part(text = EduMindPrompts.SYSTEM_PROMPT)))
        )

        try {
            val response = executeApiCallWithRetryAndFallback(
                primaryCall = {
                    if (mode == "Problem Solver" || subject.contains("Math") || subject.contains("Engineering")) {
                        apiService.generateContentPro(apiKey, request)
                    } else {
                        apiService.generateContentFlash(apiKey, request)
                    }
                },
                fallbackCall = {
                    apiService.generateContentFlash(apiKey, request)
                }
            )

            val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (!text.isNullOrBlank()) text else "No response generated from Gemini AI."
        } catch (e: HttpException) {
            if (e.code() == 429) {
                "⏳ Gemini AI rate limit reached (HTTP 429). The server is currently processing high traffic. Please wait 5 seconds and ask again!"
            } else {
                "Error communicating with Gemini AI (HTTP ${e.code()}): ${e.message()}"
            }
        } catch (e: Exception) {
            if (isRateLimitError(e)) {
                "⏳ Gemini AI rate limit reached (HTTP 429). High traffic detected — please wait 5 seconds and try again."
            } else {
                "Error communicating with Gemini AI: ${e.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    suspend fun reExplainSimpler(
        previousQuestion: String,
        previousAnswer: String
    ): String = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured()) return@withContext "API key not configured."

        val prompt = """
            The user said "I don't understand" after reading your previous response.
            
            Original Question: $previousQuestion
            Previous Answer Summary: $previousAnswer
            
            Please re-explain this concept using:
            1. Extremely simple language (ELI5 style)
            2. A relatable real-life analogy
            3. A step-by-step mental picture or visual description
            4. 2 interactive quick questions to test understanding
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            systemInstruction = Content(parts = listOf(Part(text = EduMindPrompts.SYSTEM_PROMPT)))
        )

        try {
            val response = executeApiCallWithRetryAndFallback(
                primaryCall = { apiService.generateContentFlash(apiKey, request) }
            )
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "Could not generate simpler explanation."
        } catch (e: Exception) {
            if (isRateLimitError(e)) {
                "⏳ Gemini AI rate limit reached (HTTP 429). Please wait a few seconds and tap retry."
            } else {
                "Error: ${e.localizedMessage}"
            }
        }
    }

    suspend fun generateQuiz(
        topicOrContent: String,
        subject: String,
        numQuestions: Int = 5
    ): GeneratedQuizDto? = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured()) return@withContext createFallbackQuiz(topicOrContent, subject)

        val prompt = """
            Generate a $numQuestions-question multiple choice quiz on the topic/subject: "$topicOrContent" ($subject).
            Return ONLY a valid JSON object matching this structure with NO markdown syntax, no ```json formatting:
            {
              "title": "Quiz Title",
              "subject": "$subject",
              "questions": [
                {
                  "question": "Question text here?",
                  "options": ["Option A", "Option B", "Option C", "Option D"],
                  "correctIndex": 0,
                  "explanation": "Detailed step-by-step explanation why option A is correct."
                }
              ]
            }
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(responseMimeType = "application/json")
        )

        try {
            val response = executeApiCallWithRetryAndFallback(
                primaryCall = { apiService.generateContentFlash(apiKey, request) }
            )
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                val cleanedJson = jsonText.replace("```json", "").replace("```", "").trim()
                val adapter = moshi.adapter(GeneratedQuizDto::class.java)
                adapter.fromJson(cleanedJson) ?: createFallbackQuiz(topicOrContent, subject)
            } else createFallbackQuiz(topicOrContent, subject)
        } catch (e: Exception) {
            createFallbackQuiz(topicOrContent, subject)
        }
    }

    suspend fun generateFlashcards(
        topicOrContent: String,
        subject: String,
        numCards: Int = 8
    ): GeneratedFlashcardDeckDto? = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured()) return@withContext createFallbackFlashcards(topicOrContent, subject)

        val prompt = """
            Generate $numCards study flashcards for: "$topicOrContent" ($subject).
            Return ONLY a valid JSON object matching this structure with NO markdown syntax, no ```json formatting:
            {
              "deckTitle": "Flashcard Deck Title",
              "category": "$subject",
              "cards": [
                {
                  "front": "Term / Question",
                  "back": "Detailed Definition / Answer",
                  "hint": "Optional helpful memory hint"
                }
              ]
            }
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(responseMimeType = "application/json")
        )

        try {
            val response = executeApiCallWithRetryAndFallback(
                primaryCall = { apiService.generateContentFlash(apiKey, request) }
            )
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                val cleanedJson = jsonText.replace("```json", "").replace("```", "").trim()
                val adapter = moshi.adapter(GeneratedFlashcardDeckDto::class.java)
                adapter.fromJson(cleanedJson) ?: createFallbackFlashcards(topicOrContent, subject)
            } else createFallbackFlashcards(topicOrContent, subject)
        } catch (e: Exception) {
            createFallbackFlashcards(topicOrContent, subject)
        }
    }

    suspend fun generateStudyPlan(
        subject: String,
        targetGoal: String,
        durationDays: Int = 7
    ): GeneratedStudyPlanDto? = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured()) return@withContext createFallbackStudyPlan(subject, targetGoal, durationDays)

        val prompt = """
            Create a structured $durationDays-day study plan for subject "$subject" targeting: "$targetGoal".
            Return ONLY a valid JSON object matching this structure with NO markdown syntax, no ```json formatting:
            {
              "title": "$subject Master Plan",
              "subject": "$subject",
              "durationDays": $durationDays,
              "tasks": [
                {
                  "dayNumber": 1,
                  "topicName": "Topic Name",
                  "description": "Specific focus items, exercises, and revision goals.",
                  "estimatedMinutes": 45
                }
              ]
            }
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(responseMimeType = "application/json")
        )

        try {
            val response = executeApiCallWithRetryAndFallback(
                primaryCall = { apiService.generateContentFlash(apiKey, request) }
            )
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                val cleanedJson = jsonText.replace("```json", "").replace("```", "").trim()
                val adapter = moshi.adapter(GeneratedStudyPlanDto::class.java)
                adapter.fromJson(cleanedJson) ?: createFallbackStudyPlan(subject, targetGoal, durationDays)
            } else createFallbackStudyPlan(subject, targetGoal, durationDays)
        } catch (e: Exception) {
            createFallbackStudyPlan(subject, targetGoal, durationDays)
        }
    }

    // --- High Quality Offline Fallbacks for API Quota / Rate Limit Resilience ---

    private fun createFallbackQuiz(topic: String, subject: String): GeneratedQuizDto {
        val cleanTopic = topic.ifBlank { subject }
        return GeneratedQuizDto(
            title = "$cleanTopic Concept Check",
            subject = subject,
            questions = listOf(
                QuizQuestionDto(
                    question = "What is the primary core principle underlying $cleanTopic?",
                    options = listOf(
                        "Fundamental principles and structured relationships",
                        "Random isolated phenomena without patterns",
                        "Unmeasurable non-repeatable outcomes",
                        "Static non-interacting components"
                    ),
                    correctIndex = 0,
                    explanation = "In $cleanTopic, understanding core principles and systematic relationships provides the foundation for solving complex problems."
                ),
                QuizQuestionDto(
                    question = "Which approach is recommended when analyzing key problems in $cleanTopic?",
                    options = listOf(
                        "Ignoring baseline assumptions",
                        "Breaking down the problem into key sub-components step-by-step",
                        "Relying solely on memory without verification",
                        "Skipping theoretical foundations"
                    ),
                    correctIndex = 1,
                    explanation = "Decomposing complex problems into manageable sub-components ensures logical clarity and accuracy."
                ),
                QuizQuestionDto(
                    question = "How does $cleanTopic apply to real-world practical scenarios?",
                    options = listOf(
                        "It has no practical real-world applications",
                        "It provides analytical models to solve real-life challenges",
                        "It is strictly theoretical and abstract",
                        "It applies only to artificial laboratory conditions"
                    ),
                    correctIndex = 1,
                    explanation = "$cleanTopic provides conceptual frameworks and analytical tools directly applied across research and industry."
                )
            )
        )
    }

    private fun createFallbackFlashcards(topic: String, subject: String): GeneratedFlashcardDeckDto {
        val cleanTopic = topic.ifBlank { subject }
        return GeneratedFlashcardDeckDto(
            deckTitle = "$cleanTopic Essential Deck",
            category = subject,
            cards = listOf(
                FlashcardDto(
                    front = "Core Definition: $cleanTopic",
                    back = "The study and systematic analysis of $cleanTopic principles, mechanisms, and application frameworks.",
                    hint = "Focus on the foundational scope of the subject"
                ),
                FlashcardDto(
                    front = "Key Objective of $cleanTopic",
                    back = "To build a deep, intuitive understanding and solve complex real-world challenges efficiently.",
                    hint = "Think about practical outcomes"
                ),
                FlashcardDto(
                    front = "Primary Method of Problem Solving in $cleanTopic",
                    back = "Identify variables, establish equations/frameworks, solve step-by-step, and verify results against constraints.",
                    hint = "Follow structured logic"
                )
            )
        )
    }

    private fun createFallbackStudyPlan(subject: String, targetGoal: String, durationDays: Int): GeneratedStudyPlanDto {
        val tasks = (1..durationDays.coerceAtMost(7)).map { day ->
            StudyTaskDto(
                dayNumber = day,
                topicName = "Day $day: ${subject} Focus Module $day",
                description = "Review foundational concepts for $targetGoal, complete practice problems, and self-assess.",
                estimatedMinutes = 45
            )
        }
        return GeneratedStudyPlanDto(
            title = "$subject Mastery Schedule",
            subject = subject,
            durationDays = durationDays,
            tasks = tasks
        )
    }

    // --- Room Persistence Delegations ---

    val allNotes: Flow<List<StudyNoteEntity>> = dao.getAllNotes()
    val allDecks: Flow<List<FlashcardDeckEntity>> = dao.getAllDecks()
    val allQuizzes: Flow<List<QuizEntity>> = dao.getAllQuizzes()
    val allStudyPlanItems: Flow<List<StudyPlanItemEntity>> = dao.getAllStudyPlanItems()

    suspend fun saveNote(title: String, subject: String, content: String, type: String): Long {
        return dao.insertNote(StudyNoteEntity(title = title, subject = subject, content = content, contentType = type))
    }

    suspend fun toggleNoteFavorite(id: Long, currentFav: Boolean) {
        dao.updateNoteFavorite(id, !currentFav)
    }

    suspend fun deleteNote(note: StudyNoteEntity) {
        dao.deleteNote(note)
    }

    suspend fun saveQuiz(quizDto: GeneratedQuizDto): Long {
        val type = Types.newParameterizedType(List::class.java, QuizQuestionDto::class.java)
        val adapter = moshi.adapter<List<QuizQuestionDto>>(type)
        val questionsJson = adapter.toJson(quizDto.questions)
        return dao.insertQuiz(
            QuizEntity(
                title = quizDto.title,
                subject = quizDto.subject,
                questionsJson = questionsJson,
                totalQuestions = quizDto.questions.size
            )
        )
    }

    suspend fun updateQuizScore(quizId: Long, score: Int, total: Int) {
        dao.updateQuizScore(quizId, score, total)
    }

    suspend fun deleteQuiz(quiz: QuizEntity) {
        dao.deleteQuiz(quiz)
    }

    suspend fun saveDeckAndCards(deckDto: GeneratedFlashcardDeckDto): Long {
        val deckId = dao.insertDeck(FlashcardDeckEntity(title = deckDto.deckTitle, subject = deckDto.category))
        deckDto.cards.forEach { card ->
            dao.insertFlashcard(FlashcardItemEntity(deckId = deckId, front = card.front, back = card.back, hint = card.hint))
        }
        return deckId
    }

    fun getFlashcardsForDeck(deckId: Long): Flow<List<FlashcardItemEntity>> = dao.getFlashcardsForDeck(deckId)

    suspend fun updateFlashcardMastery(cardId: Long, isMastered: Boolean) {
        dao.updateFlashcardMastery(cardId, isMastered)
    }

    suspend fun deleteDeck(deck: FlashcardDeckEntity) {
        dao.deleteDeck(deck)
    }

    suspend fun saveStudyPlan(planDto: GeneratedStudyPlanDto) {
        dao.deleteStudyPlan(planDto.title)
        planDto.tasks.forEach { task ->
            dao.insertStudyPlanItem(
                StudyPlanItemEntity(
                    planTitle = planDto.title,
                    subject = planDto.subject,
                    dayNumber = task.dayNumber,
                    topicName = task.topicName,
                    description = task.description,
                    estimatedMinutes = task.estimatedMinutes
                )
            )
        }
    }

    suspend fun toggleStudyTaskCompletion(taskId: Long, isCompleted: Boolean) {
        dao.updateStudyPlanTaskCompletion(taskId, !isCompleted)
    }
}

