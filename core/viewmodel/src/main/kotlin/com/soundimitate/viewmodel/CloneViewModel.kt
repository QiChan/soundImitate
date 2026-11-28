package com.soundimitate.viewmodel

import android.content.Context
import androidx.lifecycle.*
import com.soundimitate.data.model.VoiceProfile
import com.soundimitate.data.repository.AudioRepository
import com.soundimitate.data.repository.VoiceRepository
import com.soundimitate.local.ModelDownloader
import com.soundimitate.local.OmniVoiceEngine
import com.soundimitate.local.Logger
import com.soundimitate.local.VoiceCloneService
import java.io.File
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * ViewModel for the synthesis screen.
 *
 * The user picks a saved reference voice (recorded on the Record screen), names the
 * new cloned voice, optionally overrides the reference transcript, enters the target
 * text and synthesizes. All state lives here; the reference list is driven by the DB.
 */
class CloneViewModel(
    voiceRepository: VoiceRepository,
    audioRepository: AudioRepository,
    private val context: Context
) : BaseViewModel(voiceRepository, audioRepository) {

    private val _voiceName = MutableStateFlow("") // name of the NEW cloned voice
    val voiceName: StateFlow<String> = _voiceName.asStateFlow()

    private val _synthesisText = MutableStateFlow("")
    val synthesisText: StateFlow<String> = _synthesisText.asStateFlow()

    private val _speed = MutableStateFlow(1.0f)
    val speed: StateFlow<Float> = _speed.asStateFlow()

    /** Optional transcript override; blank falls back to the reference's stored transcript. */
    private val _referenceText = MutableStateFlow("")
    val referenceText: StateFlow<String> = _referenceText.asStateFlow()

    private val _referenceVoices = MutableStateFlow<List<VoiceProfile>>(emptyList())
    val referenceVoices: StateFlow<List<VoiceProfile>> = _referenceVoices.asStateFlow()

    private val _selectedReferenceId = MutableStateFlow<Long?>(null)
    val selectedReferenceId: StateFlow<Long?> = _selectedReferenceId.asStateFlow()

    private val _currentStep = MutableStateFlow(0)
    val currentStep: StateFlow<Int> = _currentStep.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _isCloned = MutableStateFlow(false)
    val isCloned: StateFlow<Boolean> = _isCloned.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        viewModelScope.launch {
            voiceRepository.getVoicesByCategory("reference").collect { list ->
                _referenceVoices.value = list
                val cur = _selectedReferenceId.value
                when {
                    cur != null && list.any { it.id == cur } -> Unit
                    list.isNotEmpty() -> _selectedReferenceId.value = list.last().id
                    else -> _selectedReferenceId.value = null
                }
            }
        }
    }

    fun updateVoiceName(name: String) {
        _voiceName.value = name
        if (name.isNotBlank()) _error.value = null
    }

    fun updateSynthesisText(text: String) {
        _synthesisText.value = text
        if (text.isNotBlank()) _error.value = null
    }

    fun updateSpeed(v: Float) { _speed.value = v.coerceIn(0.5f, 2.5f) }

    fun updateReferenceText(text: String) {
        _referenceText.value = text
    }

    fun selectReference(id: Long) {
        _selectedReferenceId.value = id
        _referenceText.value = "" // override resets to stored transcript
        _error.value = null
    }

    fun selectedReference(): VoiceProfile? {
        val id = _selectedReferenceId.value ?: return null
        return _referenceVoices.value.find { it.id == id }
    }

    fun effectiveReferenceText(): String {
        val override = _referenceText.value.trim()
        if (override.isNotBlank()) return override
        return selectedReference()?.transcript?.trim().orEmpty()
    }

    fun nextStep() { _currentStep.value = (_currentStep.value + 1).coerceAtMost(2) }
    fun previousStep() { _currentStep.value = (_currentStep.value - 1).coerceAtLeast(0) }

    fun cloneVoice() {
        Logger.i("CloneViewModel.cloneVoice: entry")
        val name = _voiceName.value.trim()
        val synth = _synthesisText.value.trim()
        val ref = effectiveReferenceText()
        Logger.i("CloneViewModel.cloneVoice: name=$name textLen=${synth.length} refTextLen=${ref.length}")

        if (name.isBlank()) { _error.value = "请输入克隆的声音名称"; return }
        if (synth.isBlank()) { _error.value = "请输入要合成的文本"; return }

        val reference = selectedReference() ?: run {
            _error.value = "请先在录音界面保存一个参考声音"; return
        }
        val refPath = reference.audioPath
        if (refPath == null || !File(refPath).exists()) {
            _error.value = "参考录音文件不存在：${refPath ?: "<null>"}"; return
        }

        val models = modelsDir()
        val base = File(models, ModelDownloader.BASE)
        val tokenizer = File(models, ModelDownloader.TOKENIZER)
        if (!base.exists() || !tokenizer.exists()) {
            _error.value = "OmniVoice 模型未下载。请在设置 → OmniVoice 模型中接受 CC-BY-NC-4.0 许可证并下载。"
            return
        }

        _isProcessing.value = true
        _progress.value = 0f
        viewModelScope.launch {
            try {
                Logger.i("CloneViewModel: constructing OmniVoiceEngine + loadModel")
                val engine = OmniVoiceEngine(base.absolutePath, tokenizer.absolutePath, com.soundimitate.data.storage.PreferencesHelper(context).sampleSteps)
                engine.loadModel().onFailure { e ->
                    _error.value = "引擎加载失败：${e.message}"
                    _isProcessing.value = false
                    return@launch
                }
                if (!engine.isNativeLoaded()) {
                    _error.value = "原生引擎不可用（libvs_omni.so 缺失或不支持该 ABI）。"
                    _isProcessing.value = false
                    return@launch
                }
                val service = VoiceCloneService(engine)
                Logger.i("CloneViewModel: synthesizeWithNativeEngine")
                val output = File(
                    context.getExternalFilesDir("audio") ?: context.filesDir,
                    "clone_${name.replace(Regex("[^A-Za-z0-9_.-]"), "_")}_${System.currentTimeMillis()}.wav"
                )
                service.synthesizeWithNativeEngine(File(refPath), name, synth, ref, output) { p -> _progress.value = p }
                    .onSuccess { file ->
                        Logger.i("CloneViewModel: synthesis done file=${file.absolutePath}")
                        val pcm = com.soundimitate.local.WavCodec.read(file)
                        val newVoice = VoiceProfile(
                            name = name,
                            audioPath = file.absolutePath,
                            category = "cloned",
                            isLocal = true,
                            sampleRate = 24000,
                            duration = pcm?.durationSeconds ?: 0.0,
                            speed = _speed.value.coerceIn(0.5f, 2.5f)
                        )
                        voiceRepository.insertVoice(newVoice)
                        _isProcessing.value = false
                        _isCloned.value = true
                        _progress.value = 1f
                        _currentStep.value = 2
                    }
                    .onFailure { e ->
                        Logger.e("CloneViewModel: synthesis failed", e)
                        _error.value = e.message ?: "合成失败"
                        _isProcessing.value = false
                    }
            } catch (e: Throwable) {
                Logger.e("CloneViewModel: unexpected error", e)
                _error.value = e.message ?: "合成失败"
                _isProcessing.value = false
            }
        }
    }

    fun resetClone() {
        _voiceName.value = ""
        _synthesisText.value = ""
        _referenceText.value = ""
        _speed.value = 1.0f
        _error.value = null
        _currentStep.value = 0
        _isProcessing.value = false
        _isCloned.value = false
        _progress.value = 0f
    }

    private fun modelsDir(): File = File(
        context.getExternalFilesDir(null) ?: context.filesDir,
        "models"
    )
}
