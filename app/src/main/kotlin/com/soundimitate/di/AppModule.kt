package com.soundimitate.di

import android.content.Context
import com.soundimitate.data.db.AppDatabase
import com.soundimitate.data.repository.AudioRepository
import com.soundimitate.data.repository.VoiceRepository
import com.soundimitate.data.storage.AudioStorage

object DatabaseModule {
    
    fun provideAppDatabase(context: Context): AppDatabase {
        return AppDatabase.getDatabase(context)
    }
    
    fun provideVoiceProfileDao(database: AppDatabase) = database.voiceProfileDao()
    
    fun provideAudioGenerationDao(database: AppDatabase) = database.audioGenerationDao()
}

object RepositoryModule {
    
    fun provideVoiceRepository(voiceProfileDao: com.soundimitate.data.db.VoiceProfileDao): VoiceRepository {
        return VoiceRepository(voiceProfileDao)
    }
    
    fun provideAudioRepository(
        context: Context,
        audioGenerationDao: com.soundimitate.data.db.AudioGenerationDao
    ): AudioRepository {
        val audioStorage = AudioStorage(context)
        return AudioRepository(audioGenerationDao, audioStorage)
    }
}
