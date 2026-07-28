package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "podcast_projects")
data class PodcastProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val fileName: String,
    val durationSeconds: Float,
    val timestampCreated: Long = System.currentTimeMillis(),
    val status: String, // "COMPLETED", "PROCESSING", "READY"
    val cameraSwitchesCount: Int,
    val speakerACount: Int,
    val speakerBCount: Int,
    val wideCount: Int,
    val configZoom: Float,
    val configMinTime: Float,
    val configTransitionDuration: Float,
    val outputPath: String
)
