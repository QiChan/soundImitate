package com.soundimitate.data.db

// Simple in-memory database container - no Room dependency
class AppDatabase(private val context: android.content.Context) {
    private val voiceProfileDao by lazy { JsonVoiceProfileDao(context) }
    private val audioGenerationDao by lazy { InMemoryAudioGenerationDao() }
    
    fun voiceProfileDao(): VoiceProfileDao = voiceProfileDao
    fun audioGenerationDao(): AudioGenerationDao = audioGenerationDao
    
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        fun getDatabase(context: android.content.Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppDatabase(context).also { INSTANCE = it }
            }
        }
    }
}
