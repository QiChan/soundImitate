package com.soundimitate.data.repository

import com.soundimitate.data.db.AudioGenerationDao
import com.soundimitate.data.model.AudioGeneration
import com.soundimitate.data.storage.AudioStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AudioRepository(
    private val audioGenerationDao: AudioGenerationDao,
    private val audioStorage: AudioStorage
) {
    fun getAllAudios(): Flow<List<AudioGeneration>> = audioGenerationDao.getAll()
    
    fun getAudioById(id: Long): Flow<AudioGeneration?> {
        return audioGenerationDao.getAll().map { audios ->
            audios.find { it.id == id }
        }
    }
    
    fun getAudiosByVoice(voiceProfileId: Long): Flow<List<AudioGeneration>> = audioGenerationDao.getByVoiceProfile(voiceProfileId)
    
    suspend fun insertAudio(audioGeneration: AudioGeneration): Long = audioGenerationDao.insert(audioGeneration)
    
    suspend fun updateAudio(audioGeneration: AudioGeneration) = audioGenerationDao.update(audioGeneration)
    
    suspend fun deleteAudioGeneration(audioGeneration: AudioGeneration) {
        audioGenerationDao.delete(audioGeneration)
        audioStorage.deleteAudioFile(audioGeneration.audioPath)
    }
    
    suspend fun deleteAudioById(id: Long) {
        audioGenerationDao.deleteById(id)
    }
    
    fun getAudioPath(id: Long): String? {
        return audioStorage.getAudioPath(id)
    }
}
