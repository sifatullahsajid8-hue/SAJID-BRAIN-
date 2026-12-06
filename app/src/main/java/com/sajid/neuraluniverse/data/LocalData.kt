package com.sajid.neuraluniverse.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "sajid_settings")

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: String,
    val createdAt: Long,
    val modifiedAt: Long
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topic: String,
    val score: Int,
    val total: Int,
    val completedAt: Long
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(@PrimaryKey val structureId: String, val savedAt: Long)

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(@PrimaryKey val lessonId: String, val completedAt: Long)

@Dao
interface SajidDao {
    @Query("SELECT * FROM notes ORDER BY modifiedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Insert
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    @Query("SELECT * FROM quiz_attempts ORDER BY completedAt DESC")
    fun observeAttempts(): Flow<List<QuizAttemptEntity>>

    @Insert
    suspend fun insertAttempt(attempt: QuizAttemptEntity)

    @Query("SELECT * FROM bookmarks ORDER BY savedAt DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE structureId = :id")
    suspend fun removeBookmark(id: String)

    @Query("SELECT * FROM lesson_progress ORDER BY completedAt DESC")
    fun observeCompletedLessons(): Flow<List<LessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markLessonComplete(progress: LessonProgressEntity)
}

@Database(
    entities = [NoteEntity::class, QuizAttemptEntity::class, BookmarkEntity::class, LessonProgressEntity::class],
    version = 1,
    exportSchema = true
)
abstract class SajidDatabase : RoomDatabase() {
    abstract fun sajidDao(): SajidDao
}

class UserSettings(private val context: Context) {
    private val languageKey = stringPreferencesKey("language")
    private val onboardingKey = booleanPreferencesKey("onboarding_complete")

    val language: Flow<String> = context.settingsStore.data.map { it[languageKey] ?: "en" }
    val onboardingComplete: Flow<Boolean> =
        context.settingsStore.data.map { it[onboardingKey] ?: false }

    suspend fun setLanguage(language: String) {
        require(language == "en" || language == "ps")
        context.settingsStore.edit { it[languageKey] = language }
    }

    suspend fun completeOnboarding() {
        context.settingsStore.edit { it[onboardingKey] = true }
    }
}
