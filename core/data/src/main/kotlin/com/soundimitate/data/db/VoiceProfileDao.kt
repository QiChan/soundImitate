package com.soundimitate.data.db

import com.soundimitate.data.model.VoiceProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.builtins.ListSerializer
import java.io.File

interface VoiceProfileDao {
    fun getAll(): Flow<List<VoiceProfile>>
    suspend fun getById(id: Long): VoiceProfile?
    fun getByCategory(category: String): Flow<List<VoiceProfile>>
    fun search(query: String): Flow<List<VoiceProfile>>
    suspend fun insert(voiceProfile: VoiceProfile): Long
    suspend fun update(voiceProfile: VoiceProfile)
    suspend fun delete(voiceProfile: VoiceProfile)
    suspend fun deleteById(id: Long)
}

class InMemoryVoiceProfileDao : VoiceProfileDao {
    private val _voices = MutableStateFlow<List<VoiceProfile>>(emptyList())
    private val voices: Flow<List<VoiceProfile>> = _voices.asStateFlow()
    private var nextId = 1L

    override fun getAll(): Flow<List<VoiceProfile>> = voices
    override suspend fun getById(id: Long): VoiceProfile? = _voices.value.find { it.id == id }
    override fun getByCategory(category: String): Flow<List<VoiceProfile>> = voices.map { list -> list.filter { it.category == category } }
    override fun search(query: String): Flow<List<VoiceProfile>> = voices.map { list ->
        list.filter { it.name.contains(query, ignoreCase = true) || it.tags.any { t -> t.contains(query, ignoreCase = true) } }
    }
    override suspend fun insert(voiceProfile: VoiceProfile): Long {
        val newVoice = voiceProfile.copy(id = nextId++)
        _voices.update { it + newVoice }
        return newVoice.id
    }
    override suspend fun update(voiceProfile: VoiceProfile) {
        nextId = maxOf(nextId, voiceProfile.id + 1)
        _voices.update { it.map { v -> if (v.id == voiceProfile.id) voiceProfile else v } }
    }
    override suspend fun delete(voiceProfile: VoiceProfile) {
        _voices.update { it.filter { v -> v.id != voiceProfile.id } }
    }
    override suspend fun deleteById(id: Long) {
        _voices.update { it.filter { v -> v.id != id } }
    }
}

/**
 * JSON-file-backed implementation: voices (references and clones) survive app restarts.
 * The file lives under [File.getFilesDir] so it survives uninstall/update; it is not exported.
 */
class JsonVoiceProfileDao(context: android.content.Context) : VoiceProfileDao {
    private val file: File = File(context.filesDir, "voices.json")
    private val _voices = MutableStateFlow<List<VoiceProfile>>(load())
    private var nextId = (_voices.value.maxOfOrNull { it.id } ?: 0L) + 1

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun load(): List<VoiceProfile> {
        if (!file.exists()) return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(VoiceProfile.serializer()), file.readText())
        }.getOrDefault(emptyList())
    }

    private fun persist() {
        file.parentFile?.mkdirs()
        file.writeText(json.encodeToString(ListSerializer(VoiceProfile.serializer()), _voices.value))
    }

    override fun getAll(): Flow<List<VoiceProfile>> = _voices.asStateFlow()
    override suspend fun getById(id: Long): VoiceProfile? = _voices.value.find { it.id == id }
    override fun getByCategory(category: String): Flow<List<VoiceProfile>> = _voices.map { list -> list.filter { it.category == category } }
    override fun search(query: String): Flow<List<VoiceProfile>> = _voices.map { list ->
        list.filter { it.name.contains(query, ignoreCase = true) || it.tags.any { t -> t.contains(query, ignoreCase = true) } }
    }
    override suspend fun insert(voiceProfile: VoiceProfile): Long {
        val newVoice = voiceProfile.copy(id = nextId++)
        _voices.update { it + newVoice }
        persist()
        return newVoice.id
    }
    override suspend fun update(voiceProfile: VoiceProfile) {
        _voices.update { it.map { v -> if (v.id == voiceProfile.id) voiceProfile else v } }
        persist()
    }
    override suspend fun delete(voiceProfile: VoiceProfile) {
        _voices.update { it.filter { v -> v.id != voiceProfile.id } }
        persist()
    }
    override suspend fun deleteById(id: Long) {
        _voices.update { it.filter { v -> v.id != id } }
        persist()
    }
}
