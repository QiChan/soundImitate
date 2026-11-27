package com.soundimitate.viewmodel

import androidx.lifecycle.*
import com.soundimitate.data.model.AudioEditOptions
import com.soundimitate.data.repository.AudioRepository
import com.soundimitate.data.repository.VoiceRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * ViewModel for Audio Editor Screen
 */
class EditorViewModel(
    voiceRepository: VoiceRepository,
    audioRepository: AudioRepository
) : BaseViewModel(voiceRepository, audioRepository) {
    
    private val _audioPath = MutableStateFlow<String?>(null)
    val audioPath: StateFlow<String?> = _audioPath.asStateFlow()
    
    private val _trimStart = MutableStateFlow(0f)
    val trimStart: StateFlow<Float> = _trimStart.asStateFlow()
    
    private val _trimEnd = MutableStateFlow(1f)
    val trimEnd: StateFlow<Float> = _trimEnd.asStateFlow()
    
    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()
    
    private val _pitchShift = MutableStateFlow(0f)
    val pitchShift: StateFlow<Float> = _pitchShift.asStateFlow()
    
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    
    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()
    
    fun loadAudio(path: String) {
        _audioPath.value = path
    }
    
    fun updateTrimStart(value: Float) {
        _trimStart.value = value.coerceIn(0f, _trimEnd.value)
    }
    
    fun updateTrimEnd(value: Float) {
        _trimEnd.value = value.coerceIn(_trimStart.value, 1f)
    }
    
    fun updatePlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed.coerceIn(0.5f, 2f)
    }
    
    fun updatePitchShift(semitones: Float) {
        _pitchShift.value = semitones.coerceIn(-12f, 12f)
    }
    
    fun togglePlayback() {
        _isPlaying.value = !_isPlaying.value
        // TODO: Implement audio playback control
    }
    
    fun applyEdits(): String? {
        val edits = AudioEditOptions(
            start = _trimStart.value.toDouble(),
            end = _trimEnd.value.toDouble(),
            speed = _playbackSpeed.value,
            pitch = _pitchShift.value
        )
        
        _isProcessing.value = true
        viewModelScope.launch {
            // TODO: Apply audio edits using AudioEditService
            kotlinx.coroutines.delay(2000)
            _isProcessing.value = false
            // Return new audio path
        }
        return null
    }
    
    fun resetEdits() {
        _trimStart.value = 0f
        _trimEnd.value = 1f
        _playbackSpeed.value = 1f
        _pitchShift.value = 0f
    }
}
