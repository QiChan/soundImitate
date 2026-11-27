package com.soundimitate.data.repository

import com.soundimitate.data.db.VoiceProfileDao
import com.soundimitate.data.model.VoiceProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class VoiceRepository(private val voiceProfileDao: VoiceProfileDao) {
    fun getAllVoices(): Flow<List<VoiceProfile>> = voiceProfileDao.getAll()
    
    fun getVoiceById(id: Long): Flow<VoiceProfile?> {
        return voiceProfileDao.getAll().map { voices ->
            voices.find { it.id == id }
        }
    }
    
    fun getVoicesByCategory(category: String): Flow<List<VoiceProfile>> = voiceProfileDao.getByCategory(category)
    
    fun searchVoices(query: String): Flow<List<VoiceProfile>> = voiceProfileDao.search(query)
    
    suspend fun insertVoice(voiceProfile: VoiceProfile): Long = voiceProfileDao.insert(voiceProfile)
    
    suspend fun updateVoice(voiceProfile: VoiceProfile) = voiceProfileDao.update(voiceProfile)
    
    suspend fun deleteVoice(voiceProfile: VoiceProfile) = voiceProfileDao.delete(voiceProfile)
    
    suspend fun deleteVoiceById(id: Long) = voiceProfileDao.deleteById(id)
}
