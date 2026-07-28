package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.CameraCutEntity
import com.example.data.db.PodcastDatabase
import com.example.data.db.PodcastProjectEntity
import com.example.data.model.PodcastConfig
import com.example.data.repository.PodcastRepository
import com.example.engine.MulticamEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = PodcastDatabase.getDatabase(application)
    private val repository = PodcastRepository(db.podcastDao())
    val multicamEngine = MulticamEngine()

    val projectsList: StateFlow<List<PodcastProjectEntity>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // App Navigation State (0 = Studio Preview, 1 = Config, 2 = Python Code, 3 = Projects)
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    // Config State
    private val _config = MutableStateFlow(PodcastConfig())
    val config: StateFlow<PodcastConfig> = _config.asStateFlow()

    // Active Processing State
    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _processingProgress = MutableStateFlow(0f)
    val processingProgress: StateFlow<Float> = _processingProgress.asStateFlow()

    private val _terminalLogs = MutableStateFlow<List<String>>(
        listOf(
            "[SYSTEM] Podcast AutoEditor v1.0 inicializado.",
            "[SYSTEM] Dispositivo de processamento: GPU / CUDA (Auto)",
            "[SYSTEM] Arquivo config.json carregado com sucesso.",
            "[INFO] Insira um vídeo na pasta 'input/' ou selecione um modelo abaixo."
        )
    )
    val terminalLogs: StateFlow<List<String>> = _terminalLogs.asStateFlow()

    // Preview Player Playback State
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentTime = MutableStateFlow(0f)
    val currentTime: StateFlow<Float> = _currentTime.asStateFlow()

    val totalDuration: Float = 42.0f

    // Current Active Camera Cut in Preview
    private val _activeCamera = MutableStateFlow("WIDE")
    val activeCamera: StateFlow<String> = _activeCamera.asStateFlow()

    private val _activeSpeaker = MutableStateFlow("Ambos (Plano Aberto)")
    val activeSpeaker: StateFlow<String> = _activeSpeaker.asStateFlow()

    // Cuts generated for active video preview
    private val _previewCuts = MutableStateFlow<List<CameraCutEntity>>(emptyList())
    val previewCuts: StateFlow<List<CameraCutEntity>> = _previewCuts.asStateFlow()

    private var playbackJob: Job? = null

    init {
        // Load initial cuts for studio preview
        generateDefaultPreviewCuts()
    }

    fun selectTab(index: Int) {
        _selectedTab.value = index
    }

    fun updateConfig(newConfig: PodcastConfig) {
        _config.value = newConfig
        // Re-generate cuts based on updated config
        generateDefaultPreviewCuts()
        appendLog("[CONFIG] Parâmetros atualizados: Zoom=${newConfig.zoomClose}x, HoldMin=${newConfig.minimumCameraTime}s, Transição=${newConfig.transitionDuration}s")
    }

    private fun generateDefaultPreviewCuts() {
        val sampleSegments = multicamEngine.generateSampleDiarization()
        val cuts = multicamEngine.processCameraCuts(0L, sampleSegments, _config.value)
        _previewCuts.value = cuts
    }

    fun togglePlayback() {
        _isPlaying.value = !_isPlaying.value
        if (_isPlaying.value) {
            startPlaybackTimer()
        } else {
            playbackJob?.cancel()
        }
    }

    fun seekTo(time: Float) {
        _currentTime.value = time.coerceIn(0f, totalDuration)
        updateActiveCutForTime(_currentTime.value)
    }

    private fun startPlaybackTimer() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (_isPlaying.value) {
                delay(50)
                _currentTime.value += 0.05f
                if (_currentTime.value >= totalDuration) {
                    _currentTime.value = 0f
                }
                updateActiveCutForTime(_currentTime.value)
            }
        }
    }

    private fun updateActiveCutForTime(time: Float) {
        val cuts = _previewCuts.value
        val cut = cuts.find { time >= it.startTime && time <= it.endTime }
        if (cut != null) {
            _activeCamera.value = cut.cameraType
            _activeSpeaker.value = cut.speakerName
        } else {
            _activeCamera.value = "WIDE"
            _activeSpeaker.value = "Ambos (Plano Aberto)"
        }
    }

    fun runAutoEditPipeline(fileName: String = "podcast_sample_01.mp4") {
        if (_isProcessing.value) return
        _isProcessing.value = true
        _processingProgress.value = 0f

        viewModelScope.launch {
            appendLog("[PIPELINE] Iniciando processamento automático para: $fileName")
            _processingProgress.value = 0.15f
            delay(400)

            appendLog("[STEP 1/4] Detecção facial OpenCV / MediaPipe...")
            _processingProgress.value = 0.35f
            delay(500)

            appendLog("[STEP 2/4] Diarização de áudio com WhisperX / Pyannote...")
            _processingProgress.value = 0.60f
            delay(600)

            appendLog("[STEP 3/4] Aplicação de regras multicâmera (Hold Min=${_config.value.minimumCameraTime}s)...")
            _processingProgress.value = 0.85f
            delay(400)

            appendLog("[STEP 4/4] Renderizando H264 MP4 1080p 30fps...")

            val insertedId = repository.createAndRunProject(
                title = "Podcast Edit (${fileName})",
                fileName = fileName,
                config = _config.value,
                onLogUpdate = { log -> appendLog(log) }
            )

            _processingProgress.value = 1.0f
            _isProcessing.value = false
            generateDefaultPreviewCuts()
            appendLog("[PIPELINE] Processamento do projeto #$insertedId finalizado com SUCESSO!")
        }
    }

    fun appendLog(msg: String) {
        _terminalLogs.value = _terminalLogs.value + msg
    }

    fun clearLogs() {
        _terminalLogs.value = listOf("[SYSTEM] Logs limpos pelo usuário.")
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            appendLog("[INFO] Projeto #$projectId foi excluído.")
        }
    }
}
