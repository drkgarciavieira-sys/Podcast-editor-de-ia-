package com.example.data.model

data class PodcastConfig(
    val zoomClose: Float = 1.35f,
    val transitionDuration: Float = 0.5f,
    val minimumCameraTime: Float = 2.0f,
    val safeMargin: Float = 0.15f,
    val outputResolution: String = "1920x1080",
    val fps: Int = 30,
    val device: String = "auto",
    val useGpuAcceleration: Boolean = true
)
