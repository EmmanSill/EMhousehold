package com.example.familyos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalProjectDao {
  @Query("SELECT * FROM household_goals ORDER BY pinned DESC, updatedAtMillis DESC")
  fun observeAllGoals(): Flow<List<HouseholdGoalEntity>>

  @Query("SELECT * FROM household_goals ORDER BY pinned DESC, updatedAtMillis DESC")
  suspend fun getAllGoalsOnce(): List<HouseholdGoalEntity>

  @Query("SELECT * FROM household_goals WHERE id = :id LIMIT 1")
  suspend fun getGoalById(id: String): HouseholdGoalEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertGoal(entity: HouseholdGoalEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertGoals(entities: List<HouseholdGoalEntity>)

  @Query("DELETE FROM household_goals WHERE id = :id")
  suspend fun deleteGoalById(id: String)

  @Query("DELETE FROM household_goals")
  suspend fun clearAllGoals()

  @Query("SELECT * FROM goal_projects ORDER BY updatedAtMillis DESC")
  fun observeAllProjects(): Flow<List<GoalProjectEntity>>

  @Query("SELECT * FROM goal_projects ORDER BY updatedAtMillis DESC")
  suspend fun getAllProjectsOnce(): List<GoalProjectEntity>

  @Query("SELECT * FROM goal_projects WHERE id = :id LIMIT 1")
  suspend fun getProjectById(id: String): GoalProjectEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProject(entity: GoalProjectEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProjects(entities: List<GoalProjectEntity>)

  @Query("DELETE FROM goal_projects WHERE id = :id")
  suspend fun deleteProjectById(id: String)

  @Query("DELETE FROM goal_projects")
  suspend fun clearAllProjects()

  @Query("SELECT * FROM project_tasks ORDER BY sortOrder ASC, updatedAtMillis DESC")
  fun observeAllTasks(): Flow<List<ProjectTaskEntity>>

  @Query("SELECT * FROM project_tasks ORDER BY sortOrder ASC, updatedAtMillis DESC")
  suspend fun getAllTasksOnce(): List<ProjectTaskEntity>

  @Query("SELECT * FROM project_tasks WHERE id = :id LIMIT 1")
  suspend fun getTaskById(id: String): ProjectTaskEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTask(entity: ProjectTaskEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTasks(entities: List<ProjectTaskEntity>)

  @Query("DELETE FROM project_tasks WHERE id = :id")
  suspend fun deleteTaskById(id: String)

  @Query("DELETE FROM project_tasks WHERE projectId = :projectId")
  suspend fun deleteTasksByProjectId(projectId: String)

  @Query("DELETE FROM project_tasks")
  suspend fun clearAllTasks()
}
