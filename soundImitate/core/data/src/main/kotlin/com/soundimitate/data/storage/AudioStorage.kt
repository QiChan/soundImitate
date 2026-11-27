package com.soundimitate.data.storage

import android.content.Context
import java.io.File

class AudioStorage(private val context: Context) {
    private val audioDir: File
        get() = context.getExternalFilesDir("audio") ?: context.filesDir
    
    suspend fun saveAudio(name: String, data: ByteArray): String {
        val file = File(audioDir, "$name.wav")
        file.writeBytes(data)
        return file.absolutePath
    }
    
    suspend fun loadAudio(path: String): File? {
        val file = File(path)
        return if (file.exists()) file else null
    }
    
    suspend fun deleteAudioFile(path: String): Boolean {
        val file = File(path)
        return if (file.exists()) file.delete() else false
    }
    
    fun getStorageUsage(): Long {
        return audioDir.walkTopDown().map { it.length() }.sum()
    }
    
    fun getAudioFiles(): List<File> {
        return audioDir.listFiles { _, name -> name.endsWith(".wav") || name.endsWith(".mp3") }?.toList() ?: emptyList()
    }
    
    fun getAudioPath(id: Long): String? {
        // This would typically query the database
        // For now, return null
        return null
    }
}
