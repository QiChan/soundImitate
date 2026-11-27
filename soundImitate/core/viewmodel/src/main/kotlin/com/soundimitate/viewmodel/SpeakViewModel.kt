package com.soundimitate.viewmodel

import androidx.lifecycle.*
import com.soundimitate.data.model.AudioGeneration
import com.soundimitate.data.model.VoiceProfile
import com.soundimitate.data.repository.AudioRepository
import com.soundimitate.data.repository.VoiceRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * ViewModel for Speak Screen (Text to Speech)
 */
class SpeakViewModel(
    voiceRepository: VoiceRepository,
    audioRepository: AudioRepository
) : BaseViewModel(voiceRepository, audioRepository) {
    
    private val _text = MutableStateFlow("")
    val text: StateFlow<String> = _text.asStateFlow()
    
    private val _selectedVoice = MutableStateFlow<VoiceProfile?>(null)
    val selectedVoice: StateFlow<VoiceProfile?> = _selectedVoice.asStateFlow()
    
    private val _voices = MutableStateFlow<List<VoiceProfile>>(emptyList())
    val voices: StateFlow<List<VoiceProfile>> = _voices.asStateFlow()
    
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()
    
    private val _generatedAudio = MutableStateFlow<AudioGeneration?>(null)
    val generatedAudio: StateFlow<AudioGeneration?> = _generatedAudio.asStateFlow()
    
    private val _generatedAudioPath = MutableStateFlow<String?>(null)
    val generatedAudioPath: StateFlow<String?> = _generatedAudioPath.asStateFlow()
    
    init {
        loadVoices()
    }
    
    fun loadVoices() {
        viewModelScope.launch {
            voiceRepository.getAllVoices().collect { voiceList ->
                _voices.value = voiceList
            }
        }
    }
    
    fun updateText(newText: String) {
        _text.value = newText
    }
    
    fun selectVoice(voice: VoiceProfile) {
        _selectedVoice.value = voice
    }
    
    fun generateSpeech() {
        if (_text.value.isBlank() || _selectedVoice.value == null) return
        
        _isGenerating.value = true
        viewModelScope.launch {
            try {
                // TODO: Call TTSService to generate speech
                // For now, simulate generation
                kotlinx.coroutines.delay(2000)
                // Simulate generated audio path
                _generatedAudioPath.value = "/storage/emulated/0/soundImitate/tts_${System.currentTimeMillis()}.wav"
                _isGenerating.value = false
            } catch (e: Exception) {
                _isGenerating.value = false
            }
        }
    }
    
    fun playAudio(audioGeneration: AudioGeneration) {
        // TODO: Implement audio playback
    }
    
    fun deleteAudio(audioGeneration: AudioGeneration) {
        viewModelScope.launch {
            audioRepository.deleteAudioGeneration(audioGeneration)
        }
    }
}
