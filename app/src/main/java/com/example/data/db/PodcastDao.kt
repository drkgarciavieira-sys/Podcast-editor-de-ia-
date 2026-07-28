package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PodcastDao {
    @Query("SELECT * FROM podcast_projects ORDER BY timestampCreated DESC")
    fun getAllProjects(): Flow<List<PodcastProjectEntity>>

    @Query("SELECT * FROM podcast_projects WHERE id = :projectId")
    suspend fun getProjectById(projectId: Long): PodcastProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: PodcastProjectEntity): Long

    @Query("SELECT * FROM camera_cuts WHERE projectId = :projectId ORDER BY startTime ASC")
    fun getCutsForProject(projectId: Long): Flow<List<CameraCutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCuts(cuts: List<CameraCutEntity>)

    @Query("DELETE FROM podcast_projects WHERE id = :projectId")
    suspend fun deleteProject(projectId: Long)
}
