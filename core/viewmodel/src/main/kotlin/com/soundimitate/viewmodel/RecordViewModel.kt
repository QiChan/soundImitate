package com.soundimitate.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.*
import com.soundimitate.data.model.VoiceProfile
import com.soundimitate.data.repository.AudioRepository
import com.soundimitate.data.repository.VoiceRepository
import com.soundimitate.local.WavCodec
import com.soundimitate.local.AudioRecorder
import com.soundimitate.local.Logger
import com.soundimitate.local.ReferenceAudioStore
import com.soundimitate.ui.UiState
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * ViewModel for Record Screen
 */
class RecordViewModel(
    voiceRepository: VoiceRepository,
    audioRepository: AudioRepository,
    private val audioRecorder: AudioRecorder,
    private val context: Context
) : BaseViewModel(voiceRepository, audioRepository) {

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingDuration = MutableStateFlow(0L)
    val recordingDuration: StateFlow<Long> = _recordingDuration.asStateFlow()

    private val _audioPath = MutableStateFlow<String?>(null)
    val audioPath: StateFlow<String?> = _audioPath.asStateFlow()

    private val _permissionGranted = MutableStateFlow(false)
    val permissionGranted: StateFlow<Boolean> = _permissionGranted.asStateFlow()

    private val _recordingStatus = MutableStateFlow<UiState<String>>(UiState.Idle)
    val recordingStatus: StateFlow<UiState<String>> = _recordingStatus.asStateFlow()

    private val _referenceName = MutableStateFlow("")
    val referenceName: StateFlow<String> = _referenceName.asStateFlow()

    private val _referenceTranscript = MutableStateFlow("")
    val referenceTranscript: StateFlow<String> = _referenceTranscript.asStateFlow()

    fun updateReferenceName(name: String) { _referenceName.value = name }
    fun updateReferenceTranscript(text: String) { _referenceTranscript.value = text }

    private var durationJob: kotlinx.coroutines.Job? = null

    fun checkPermission(context: Context): Boolean {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        _permissionGranted.value = granted
        return granted
    }

    fun onPermissionResult(granted: Boolean) {
        _permissionGranted.value = granted
        // Recording only starts when the user taps the record button.
    }

    private fun outputDirectory(): File {
        val dir = context.getExternalFilesDir("audio") ?: context.filesDir
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun startRecording() {
        Logger.i("RecordViewModel.startRecording")
        if (checkPermissionNeeded()) {
            _recordingStatus.value = UiState.Error("Microphone permission required")
            return
        }

        val outputFile = File(outputDirectory(), "recording_${System.currentTimeMillis()}.wav")
        Logger.i("RecordViewModel.startRecording: output=${outputFile.absolutePath}")
        val result = audioRecorder.startRecording(outputFile)
        result.onFailure { error ->
            _recordingStatus.value = UiState.Error(error.message ?: "Failed to start recording")
            return
        }

        _isRecording.value = true
        _recordingDuration.value = 0L
        _audioPath.value = outputFile.absolutePath
        _recordingStatus.value = UiState.Loading
        Logger.i("RecordViewModel.startRecording: recording started")

        durationJob?.cancel()
        durationJob = viewModelScope.launch {
            val start = System.currentTimeMillis()
            while (_isRecording.value) {
                _recordingDuration.value = TimeUnit.MILLISECONDS.toSeconds(System.currentTimeMillis() - start)
                kotlinx.coroutines.delay(500)
            }
        }
    }

    fun stopRecording(): String? {
        Logger.i("RecordViewModel.stopRecording")
        if (!_isRecording.value) return _audioPath.value

        _isRecording.value = false
        durationJob?.cancel()
        durationJob = null

        return runCatching {
            val file = audioRecorder.stopRecording().getOrNull()
            Logger.i("RecordViewModel.stopRecording: audioRecorder returned ${file?.absolutePath ?: "<null>"}")
            val path = file?.absolutePath ?: _audioPath.value
            if (path != null) ReferenceAudioStore.set(File(path))
            Logger.i("RecordViewModel.stopRecording: path=$path")
            _recordingStatus.value = if (path != null) UiState.Success("Recording saved") else UiState.Error("Failed to save recording")
            if (path != null) {
                // Persist generation metadata (kept simple; no new repository call needed yet)
                _audioPath.value = path
            }
            path
        }.getOrNull()
    }

    /**
     * Play back the most recently recorded audio file (from audioPath).
     */
    fun playRecording() {
        val path = _audioPath.value ?: return
        Logger.i("RecordViewModel.playRecording: path=$path")
        val result = audioRecorder.playRecording(File(path))
        result.onFailure { Logger.e("RecordViewModel.playRecording failed: ${it.message}") }
    }

    fun cancelRecording() {
        Logger.i("RecordViewModel.cancelRecording")
        _isRecording.value = false
        durationJob?.cancel()
        durationJob = null
        audioRecorder.stopRecording()
        if (ReferenceAudioStore.get()?.absolutePath == _audioPath.value) ReferenceAudioStore.clear()
        _audioPath.value?.let { File(it).delete() }
        _recordingDuration.value = 0L
        _audioPath.value = null
        _recordingStatus.value = UiState.Idle
    }

    /**
     * Persist the recorded voice as a reference voice (category "reference") so it
     * survives app restarts and can be picked at synthesis time.
     * Returns the saved VoiceProfile (or null on failure).
     */
    suspend fun saveReferenceVoice(audioPath: String, name: String, transcript: String = ""): VoiceProfile? {
        Logger.i("RecordViewModel.saveReferenceVoice: path=$audioPath name='$name' transcriptLen=${transcript.length}")
        if (name.isBlank()) {
            _recordingStatus.value = UiState.Error("录音名称不能为空")
            return null
        }
        if (transcript.isBlank()) {
            _recordingStatus.value = UiState.Error("录音转录不能为空")
            return null
        }
        if (!File(audioPath).exists()) {
            _recordingStatus.value = UiState.Error("录音文件不存在")
            return null
        }
        val pcm = WavCodec.read(File(audioPath))
        val voice = VoiceProfile(
            name = name.trim(),
            category = "reference",
            audioPath = audioPath,
            sampleRate = pcm?.sampleRate ?: 0,
            duration = pcm?.durationSeconds ?: 0.0,
            transcript = transcript.trim()
        )
        val id = voiceRepository.insertVoice(voice)
        Logger.i("RecordViewModel.saveReferenceVoice: saved id=$id")
        _audioPath.value = audioPath
        _referenceName.value = ""
        _referenceTranscript.value = ""
        _recordingStatus.value = UiState.Success("录音已保存")
        return voice.copy(id = id)
    }

    fun saveRecording(audioPath: String) {
        Logger.i("RecordViewModel.saveRecording: $audioPath")
        _audioPath.value = audioPath
        _recordingStatus.value = UiState.Success("Recording saved")
    }

    private fun checkPermissionNeeded(): Boolean = !_permissionGranted.value
}
