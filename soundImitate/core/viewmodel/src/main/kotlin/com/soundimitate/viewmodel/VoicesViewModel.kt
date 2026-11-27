package com.soundimitate.viewmodel

import androidx.lifecycle.*
import com.soundimitate.data.model.VoiceProfile
import com.soundimitate.data.repository.AudioRepository
import com.soundimitate.data.repository.VoiceRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

/**
 * ViewModel for Voices Screen.
 *
 * Holds the current category filter ("reference" = my recordings, "cloned" = clones)
 * and a local search query; both are applied in-memory on top of a category-filtered
 * source so the list always reflects "current filter + search".
 */
class VoicesViewModel(
    voiceRepository: VoiceRepository,
    audioRepository: AudioRepository
) : BaseViewModel(voiceRepository, audioRepository) {

    private val _voices = MutableStateFlow<List<VoiceProfile>>(emptyList())
    val voices: StateFlow<List<VoiceProfile>> = _voices.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("reference")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var categoryJob: Job? = null

    init {
        loadVoices()
    }

    private fun matches(voice: VoiceProfile, query: String): Boolean =
        voice.name.contains(query, ignoreCase = true) ||
            voice.tags.any { it.contains(query, ignoreCase = true) }

    fun loadVoices() {
        categoryJob?.cancel(kotlinx.coroutines.CancellationException("category changed"))

        _isLoading.value = true
        categoryJob = viewModelScope.launch {
            voiceRepository.getVoicesByCategory(_selectedCategory.value)
                .collect { categoryVoices ->
                    val q = _searchQuery.value
                    _voices.value = if (q.isBlank()) categoryVoices else categoryVoices.filter { matches(it, q) }
                    _isLoading.value = false
                }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        loadVoices()
    }

    fun setCategory(category: String) {
        if (_selectedCategory.value == category) return
        _selectedCategory.value = category
        loadVoices()
    }

    @Deprecated("use setCategory", ReplaceWith("setCategory(category)"))
    fun filterByCategory(category: String) = setCategory(category)

    fun deleteVoice(voiceProfile: VoiceProfile) {
        viewModelScope.launch {
            voiceRepository.deleteVoice(voiceProfile)
        }
    }
}
