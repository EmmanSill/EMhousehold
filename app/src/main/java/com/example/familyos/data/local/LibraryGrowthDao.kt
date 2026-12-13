package com.example.familyos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryGrowthDao {
    // Library Books
    @Query("SELECT * FROM library_books ORDER BY isFavorite DESC, updatedAtEpochMillis DESC")
    fun getAllLibraryBooks(): Flow<List<LibraryBookEntity>>

    @Query("SELECT * FROM library_books ORDER BY isFavorite DESC, updatedAtEpochMillis DESC")
    suspend fun getAllLibraryBooksOnce(): List<LibraryBookEntity>

    @Query("SELECT * FROM library_books WHERE id = :id LIMIT 1")
    suspend fun getLibraryBookById(id: String): LibraryBookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLibraryBook(book: LibraryBookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLibraryBooks(books: List<LibraryBookEntity>)

    @Query("DELETE FROM library_books WHERE id = :id")
    suspend fun deleteLibraryBookById(id: String)

    @Query("DELETE FROM library_books")
    suspend fun deleteAllLibraryBooks()

    // Study Areas
    @Query("SELECT * FROM study_areas ORDER BY name ASC")
    fun getAllStudyAreas(): Flow<List<StudyAreaEntity>>

    @Query("SELECT * FROM study_areas ORDER BY name ASC")
    suspend fun getAllStudyAreasOnce(): List<StudyAreaEntity>

    @Query("SELECT * FROM study_areas WHERE id = :id LIMIT 1")
    suspend fun getStudyAreaById(id: String): StudyAreaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyArea(area: StudyAreaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyAreas(areas: List<StudyAreaEntity>)

    @Query("DELETE FROM study_areas WHERE id = :id")
    suspend fun deleteStudyAreaById(id: String)

    @Query("DELETE FROM study_areas")
    suspend fun deleteAllStudyAreas()

    // Personal Growth Goals
    @Query("SELECT * FROM growth_goals ORDER BY updatedAtEpochMillis DESC")
    fun getAllGrowthGoals(): Flow<List<PersonalGrowthGoalEntity>>

    @Query("SELECT * FROM growth_goals ORDER BY updatedAtEpochMillis DESC")
    suspend fun getAllGrowthGoalsOnce(): List<PersonalGrowthGoalEntity>

    @Query("SELECT * FROM growth_goals WHERE id = :id LIMIT 1")
    suspend fun getGrowthGoalById(id: String): PersonalGrowthGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrowthGoal(goal: PersonalGrowthGoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrowthGoals(goals: List<PersonalGrowthGoalEntity>)

    @Query("DELETE FROM growth_goals WHERE id = :id")
    suspend fun deleteGrowthGoalById(id: String)

    @Query("DELETE FROM growth_goals")
    suspend fun deleteAllGrowthGoals()

    // Study Sessions
    @Query("SELECT * FROM study_sessions ORDER BY sessionEpochDay DESC, updatedAtEpochMillis DESC")
    fun getAllStudySessions(): Flow<List<StudySessionLogEntity>>

    @Query("SELECT * FROM study_sessions ORDER BY sessionEpochDay DESC, updatedAtEpochMillis DESC")
    suspend fun getAllStudySessionsOnce(): List<StudySessionLogEntity>

    @Query("SELECT * FROM study_sessions WHERE id = :id LIMIT 1")
    suspend fun getStudySessionById(id: String): StudySessionLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySession(session: StudySessionLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySessions(sessions: List<StudySessionLogEntity>)

    @Query("DELETE FROM study_sessions WHERE id = :id")
    suspend fun deleteStudySessionById(id: String)

    @Query("DELETE FROM study_sessions")
    suspend fun deleteAllStudySessions()

    // Study Reflection Notes
    @Query("SELECT * FROM study_notes ORDER BY isPinned DESC, updatedAtEpochMillis DESC")
    fun getAllStudyNotes(): Flow<List<StudyReflectionNoteEntity>>

    @Query("SELECT * FROM study_notes ORDER BY isPinned DESC, updatedAtEpochMillis DESC")
    suspend fun getAllStudyNotesOnce(): List<StudyReflectionNoteEntity>

    @Query("SELECT * FROM study_notes WHERE id = :id LIMIT 1")
    suspend fun getStudyNoteById(id: String): StudyReflectionNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyNote(note: StudyReflectionNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyNotes(notes: List<StudyReflectionNoteEntity>)

    @Query("DELETE FROM study_notes WHERE id = :id")
    suspend fun deleteStudyNoteById(id: String)

    @Query("DELETE FROM study_notes")
    suspend fun deleteAllStudyNotes()
}
