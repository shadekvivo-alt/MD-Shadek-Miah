package com.example.data.db

import androidx.room.*
import com.example.data.model.ScriptProject
import kotlinx.coroutines.flow.Flow

@Dao
interface ScriptProjectDao {
    @Query("SELECT * FROM script_projects ORDER BY createdAt DESC")
    fun getAllProjects(): Flow<List<ScriptProject>>

    @Query("SELECT * FROM script_projects WHERE id = :id")
    suspend fun getProjectById(id: Int): ScriptProject?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ScriptProject): Long

    @Delete
    suspend fun deleteProject(project: ScriptProject)

    @Query("DELETE FROM script_projects WHERE id = :id")
    suspend fun deleteProjectById(id: Int)
}
