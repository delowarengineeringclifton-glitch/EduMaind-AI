package com.example.data.db.dao

import androidx.room.*
import com.example.data.db.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EduMindDao {

    // --- Study Notes ---
    @Query("SELECT * FROM study_notes ORDER BY createdAt DESC")
    fun getAllNotes(): Flow<List<StudyNoteEntity>>

    @Query("SELECT * FROM study_notes WHERE isFavorite = 1 ORDER BY createdAt DESC")
    fun getFavoriteNotes(): Flow<List<StudyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: StudyNoteEntity): Long

    @Delete
    suspend fun deleteNote(note: StudyNoteEntity)

    @Query("UPDATE study_notes SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateNoteFavorite(id: Long, isFavorite: Boolean)

    // --- Flashcard Decks & Items ---
    @Query("SELECT * FROM flashcard_decks ORDER BY createdAt DESC")
    fun getAllDecks(): Flow<List<FlashcardDeckEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeck(deck: FlashcardDeckEntity): Long

    @Delete
    suspend fun deleteDeck(deck: FlashcardDeckEntity)

    @Query("SELECT * FROM flashcard_items WHERE deckId = :deckId ORDER BY id ASC")
    fun getFlashcardsForDeck(deckId: Long): Flow<List<FlashcardItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcard(item: FlashcardItemEntity): Long

    @Query("UPDATE flashcard_items SET isMastered = :isMastered WHERE id = :id")
    suspend fun updateFlashcardMastery(id: Long, isMastered: Boolean)

    // --- Quizzes ---
    @Query("SELECT * FROM quizzes ORDER BY createdAt DESC")
    fun getAllQuizzes(): Flow<List<QuizEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuiz(quiz: QuizEntity): Long

    @Query("UPDATE quizzes SET score = :score, totalQuestions = :total, isCompleted = 1 WHERE id = :id")
    suspend fun updateQuizScore(id: Long, score: Int, total: Int)

    @Delete
    suspend fun deleteQuiz(quiz: QuizEntity)

    // --- Study Plan Items ---
    @Query("SELECT * FROM study_plan_items ORDER BY dayNumber ASC, id ASC")
    fun getAllStudyPlanItems(): Flow<List<StudyPlanItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyPlanItem(item: StudyPlanItemEntity): Long

    @Query("UPDATE study_plan_items SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateStudyPlanTaskCompletion(id: Long, isCompleted: Boolean)

    @Query("DELETE FROM study_plan_items WHERE planTitle = :planTitle")
    suspend fun deleteStudyPlan(planTitle: String)
}
