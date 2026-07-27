package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.db.dao.EduMindDao
import com.example.data.db.entities.*

@Database(
    entities = [
        StudyNoteEntity::class,
        FlashcardDeckEntity::class,
        FlashcardItemEntity::class,
        QuizEntity::class,
        StudyPlanItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class EduMindDatabase : RoomDatabase() {

    abstract fun eduMindDao(): EduMindDao

    companion object {
        @Volatile
        private var INSTANCE: EduMindDatabase? = null

        fun getInstance(context: Context): EduMindDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    EduMindDatabase::class.java,
                    "edumind_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
