package com.soundimitate.data.db

import com.soundimitate.data.model.AudioGeneration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.map

interface AudioGenerationDao {
    fun getAll(): Flow<List<AudioGeneration>>
    
    suspend fun getById(id: Long): AudioGeneration?
    
    fun getByVoiceProfile(voiceProfileId: Long): Flow<List<AudioGeneration>>
    
    suspend fun insert(audioGeneration: AudioGeneration): Long
    
    suspend fun update(audioGeneration: AudioGeneration)
    
    suspend fun delete(audioGeneration: AudioGeneration)
    
    suspend fun deleteById(id: Long)
}

// In-memory implementation as a temporary workaround
class InMemoryAudioGenerationDao : AudioGenerationDao {
    private val _audios = MutableStateFlow<List<AudioGeneration>>(emptyList())
    private val audios: Flow<List<AudioGeneration>> = _audios.asStateFlow()
    private var nextId = 1L
    
    override fun getAll(): Flow<List<AudioGeneration>> = audios
    
    override suspend fun getById(id: Long): AudioGeneration? {
        return _audios.value.find { it.id == id }
    }
    
    override fun getByVoiceProfile(voiceProfileId: Long): Flow<List<AudioGeneration>> {
        return audios.map { list -> list.filter { it.voiceProfileId == voiceProfileId } }
    }
    
    override suspend fun insert(audioGeneration: AudioGeneration): Long {
        val newAudio = audioGeneration.copy(id = nextId++)
        _audios.update { current -> current + newAudio }
        return newAudio.id
    }
    
    override suspend fun update(audioGeneration: AudioGeneration) {
        _audios.update { current -> 
            current.map { if (it.id == audioGeneration.id) audioGeneration else it } 
        }
    }
    
    override suspend fun delete(audioGeneration: AudioGeneration) {
        _audios.update { current -> current.filter { it.id != audioGeneration.id } }
    }
    
    override suspend fun deleteById(id: Long) {
        _audios.update { current -> current.filter { it.id != id } }
    }
}
