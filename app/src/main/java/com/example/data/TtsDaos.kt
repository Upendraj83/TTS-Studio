package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history_items ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: HistoryEntity)

    @Query("DELETE FROM history_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM history_items")
    suspend fun clearAll()
}

@Dao
interface CustomPresetDao {
    @Query("SELECT * FROM custom_presets ORDER BY name ASC")
    fun observeAll(): Flow<List<CustomPresetEntity>>

    @Query("SELECT * FROM custom_presets ORDER BY name ASC")
    suspend fun getAllOnce(): List<CustomPresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: CustomPresetEntity)

    @Query("DELETE FROM custom_presets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM studio_projects ORDER BY updatedAtMs DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM studio_projects ORDER BY updatedAtMs DESC")
    suspend fun getAllProjectsOnce(): List<ProjectEntity>

    @Query("SELECT * FROM studio_projects WHERE id = :projectId LIMIT 1")
    fun observeProject(projectId: String): Flow<ProjectEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("DELETE FROM studio_projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: String)

    @Query("SELECT * FROM project_lines WHERE projectId = :projectId ORDER BY orderIndex ASC")
    fun observeLines(projectId: String): Flow<List<ProjectLineEntity>>

    @Query("SELECT * FROM project_lines WHERE projectId = :projectId ORDER BY orderIndex ASC")
    suspend fun getLinesOnce(projectId: String): List<ProjectLineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLines(lines: List<ProjectLineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLine(line: ProjectLineEntity)

    @Query("DELETE FROM project_lines WHERE id = :lineId")
    suspend fun deleteLineById(lineId: String)

    @Query("DELETE FROM project_lines WHERE projectId = :projectId")
    suspend fun deleteLinesByProjectId(projectId: String)

    @Query("SELECT * FROM pronunciation_rules WHERE projectId = :projectId ORDER BY word ASC")
    fun observeRules(projectId: String): Flow<List<PronunciationRuleEntity>>

    @Query("SELECT * FROM pronunciation_rules WHERE projectId = :projectId ORDER BY word ASC")
    suspend fun getRulesOnce(projectId: String): List<PronunciationRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: PronunciationRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRules(rules: List<PronunciationRuleEntity>)

    @Query("DELETE FROM pronunciation_rules WHERE id = :ruleId")
    suspend fun deleteRuleById(ruleId: String)

    @Query("DELETE FROM pronunciation_rules WHERE projectId = :projectId")
    suspend fun deleteRulesByProjectId(projectId: String)
}
