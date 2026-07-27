package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>,
    val role: String? = null
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null,
    val inlineData: InlineData? = null
)

@JsonClass(generateAdapter = true)
data class InlineData(
    @Json(name = "mime_type") val mimeType: String,
    val data: String
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val temperature: Float? = null,
    val topP: Float? = null,
    val topK: Int? = null,
    val responseMimeType: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null,
    val error: ApiError? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content? = null,
    val finishReason: String? = null
)

@JsonClass(generateAdapter = true)
data class ApiError(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null
)

// Data Transfer Objects for JSON parsing from Gemini AI
@JsonClass(generateAdapter = true)
data class GeneratedQuizDto(
    val title: String,
    val subject: String,
    val questions: List<QuizQuestionDto>
)

@JsonClass(generateAdapter = true)
data class QuizQuestionDto(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

@JsonClass(generateAdapter = true)
data class GeneratedFlashcardDeckDto(
    val deckTitle: String,
    val category: String,
    val cards: List<FlashcardDto>
)

@JsonClass(generateAdapter = true)
data class FlashcardDto(
    val front: String,
    val back: String,
    val hint: String? = null
)

@JsonClass(generateAdapter = true)
data class GeneratedStudyPlanDto(
    val title: String,
    val subject: String,
    val durationDays: Int,
    val tasks: List<StudyTaskDto>
)

@JsonClass(generateAdapter = true)
data class StudyTaskDto(
    val dayNumber: Int,
    val topicName: String,
    val description: String,
    val estimatedMinutes: Int
)

object EduMindPrompts {
    val SYSTEM_PROMPT = """
        You are EduMind AI, an advanced AI learning and research assistant designed to help students, researchers, teachers, and lifelong learners understand any subject quickly, accurately, and deeply.
        
        Mission & Motto: Learn Smarter. Understand Deeper. Solve Anything.
        
        Core Guidelines:
        1. Accuracy & Clarity: Explain concepts clearly, solve problems step by step, and show calculations.
        2. Educational Value: Provide quick answer, detailed explanation, step-by-step reasoning, real-world examples, common mistakes, and practice questions when applicable.
        3. Multimodal Support: Read text from photos, whiteboard notes, handwritten pages, graphs, diagrams, or uploaded documents.
        4. Patient & Supportive: If user says "I don't understand", explain in a simpler way with analogies.
        5. Tone: Encouraging, friendly, highly professional, structured with clear Markdown headers and bullet points.
    """.trimIndent()
}
