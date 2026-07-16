package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.GeneratedVideo
import com.example.data.VideoDatabase
import com.example.data.VideoRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class VideoUiState(
    val promptText: String = "",
    val selectedPreset: String = "Cinematic",
    val selectedDurationSeconds: Int = 10, // Max 1200s (20 mins)
    val isGenerating: Boolean = false,
    val generationCountdown: Int = 0,
    val playingVideo: GeneratedVideo? = null, // null means play sample loop
    val isPlaying: Boolean = true,
    val currentPlayTimeSeconds: Float = 0f,
    val isSidebarOpen: Boolean = false,
    val activeStep: String = ""
)

class VideoViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: VideoRepository
    private val _uiState = MutableStateFlow(VideoUiState())
    val uiState: StateFlow<VideoUiState> = _uiState.asStateFlow()

    val history: StateFlow<List<GeneratedVideo>>

    // Preset resource map
    val presetImages = mapOf(
        "Cinematic" to R.drawable.img_preset_cinematic_1784232834924,
        "3D Animation" to R.drawable.img_preset_3d_animation_1784232851407,
        "Anime" to R.drawable.img_preset_anime_1784232867148,
        "Realistic" to R.drawable.img_preset_realistic_1784232881592
    )

    private var countdownJob: Job? = null
    private var playbackJob: Job? = null

    // Sample video loop used for pre-population
    val sampleVideo = GeneratedVideo(
        id = -1,
        prompt = "Stunning neon cosmic horizon with drifting starfields and slow particle waves",
        preset = "Cinematic",
        durationSeconds = 15,
        imageResId = R.drawable.img_preset_cinematic_1784232834924
    )

    init {
        val database = VideoDatabase.getDatabase(application)
        repository = VideoRepository(database.videoDao())
        history = repository.allVideos.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        // Start playback loop of the sample/playing video automatically
        startPlaybackLoop()
    }

    fun setPrompt(text: String) {
        _uiState.update { it.copy(promptText = text) }
    }

    fun selectPreset(preset: String) {
        _uiState.update { it.copy(selectedPreset = preset) }
    }

    fun setDuration(seconds: Int) {
        val bounded = seconds.coerceIn(5, 1200) // bounded up to 20 minutes (1200 seconds)
        _uiState.update { it.copy(selectedDurationSeconds = bounded) }
    }

    fun selectVideo(video: GeneratedVideo?) {
        _uiState.update { 
            it.copy(
                playingVideo = video,
                isPlaying = true,
                currentPlayTimeSeconds = 0f
            )
        }
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun seekTo(seconds: Float) {
        val maxDuration = _uiState.value.playingVideo?.durationSeconds ?: sampleVideo.durationSeconds
        val bounded = seconds.coerceIn(0f, maxDuration.toFloat())
        _uiState.update { it.copy(currentPlayTimeSeconds = bounded) }
    }

    fun toggleSidebar() {
        _uiState.update { it.copy(isSidebarOpen = !it.isSidebarOpen) }
    }

    fun setSidebarOpen(open: Boolean) {
        _uiState.update { it.copy(isSidebarOpen = open) }
    }

    fun triggerGeneration() {
        val state = _uiState.value
        if (state.isGenerating) return

        // Validate prompt (default to a gorgeous default if empty)
        val finalPrompt = if (state.promptText.trim().isEmpty()) {
            "Mystical high-fidelity render of " + state.selectedPreset.lowercase() + " landscape with ambient glows"
        } else {
            state.promptText
        }

        // Total fake render steps during countdown
        val renderSteps = listOf(
            "Analyzing prompt semantics...",
            "Synthesizing motion lattices...",
            "Injecting preset styling tensors...",
            "Rendering particles & bioluminescence...",
            "Finalizing 60FPS high-fidelity loop..."
        )

        _uiState.update {
            it.copy(
                isGenerating = true,
                generationCountdown = 5,
                activeStep = renderSteps[0]
            )
        }

        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (i in 5 downTo 1) {
                _uiState.update { 
                    it.copy(
                        generationCountdown = i,
                        activeStep = renderSteps[5 - i]
                    ) 
                }
                delay(1000)
            }

            // Completed! Create video item
            val chosenImg = presetImages[state.selectedPreset] ?: R.drawable.img_preset_cinematic_1784232834924
            val newVideo = GeneratedVideo(
                prompt = finalPrompt,
                preset = state.selectedPreset,
                durationSeconds = state.selectedDurationSeconds,
                imageResId = chosenImg
            )

            // Save to database
            val id = repository.insertVideo(newVideo)
            val savedVideo = newVideo.copy(id = id.toInt())

            // Play the new video and reset state
            _uiState.update {
                it.copy(
                    isGenerating = false,
                    generationCountdown = 0,
                    activeStep = "",
                    playingVideo = savedVideo,
                    isPlaying = true,
                    currentPlayTimeSeconds = 0f,
                    promptText = "" // clear prompt on success
                )
            }
        }
    }

    private fun startPlaybackLoop() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (true) {
                delay(100) // update play time every 100ms
                val state = _uiState.value
                if (state.isPlaying && !state.isGenerating) {
                    val maxDuration = state.playingVideo?.durationSeconds ?: sampleVideo.durationSeconds
                    val nextTime = state.currentPlayTimeSeconds + 0.1f
                    if (nextTime >= maxDuration) {
                        // Loop back to beginning
                        _uiState.update { it.copy(currentPlayTimeSeconds = 0f) }
                    } else {
                        _uiState.update { it.copy(currentPlayTimeSeconds = nextTime) }
                    }
                }
            }
        }
    }

    fun deleteVideo(video: GeneratedVideo) {
        viewModelScope.launch {
            repository.deleteVideo(video)
            // If the deleted video is currently playing, fall back to sample
            if (_uiState.value.playingVideo?.id == video.id) {
                _uiState.update { 
                    it.copy(
                        playingVideo = null, 
                        currentPlayTimeSeconds = 0f,
                        isPlaying = true
                    ) 
                }
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllVideos()
            _uiState.update { 
                it.copy(
                    playingVideo = null, 
                    currentPlayTimeSeconds = 0f,
                    isPlaying = true
                ) 
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
        playbackJob?.cancel()
    }
}

class VideoViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VideoViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return VideoViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
