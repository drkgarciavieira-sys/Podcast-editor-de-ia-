package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "camera_cuts")
data class CameraCutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val startTime: Float,
    val endTime: Float,
    val cameraType: String, // "WIDE", "LEFT", "RIGHT"
    val speakerName: String, // "Speaker A", "Speaker B", "Both"
    val cropX: Float,
    val cropY: Float,
    val cropWidth: Float,
    val cropHeight: Float
)
