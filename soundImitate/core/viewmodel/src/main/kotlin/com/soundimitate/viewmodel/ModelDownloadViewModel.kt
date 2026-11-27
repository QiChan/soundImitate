package com.soundimitate.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soundimitate.data.storage.PreferencesHelper
import com.soundimitate.local.Logger
import com.soundimitate.local.ModelDownloader
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * State and actions for the OmniVoice model flow: licence acceptance and download.
 */
class ModelDownloadViewModel(
    context: Context
) : ViewModel() {

    sealed interface Status {
        data object Idle : Status
        data object Downloading : Status
        data object Ready : Status
        data class Error(val message: String) : Status
    }

    private val appContext = context.applicationContext
    private val preferences = PreferencesHelper(appContext)

    private val _licenceAccepted = MutableStateFlow(preferences.omnivoiceLicenceAccepted)
    val licenceAccepted: StateFlow<Boolean> = _licenceAccepted.asStateFlow()

    private val _status = MutableStateFlow<Status>(if (isModelReady()) Status.Ready else Status.Idle)
    val status: StateFlow<Status> = _status.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    fun setLicenceAccepted(accepted: Boolean) {
        preferences.omnivoiceLicenceAccepted = accepted
        _licenceAccepted.value = accepted
        if (!accepted) _status.value = Status.Idle
    }

    fun download() {
        Logger.i("ModelDownloadViewModel.download: entry (licence=${_licenceAccepted.value})")
        if (!_licenceAccepted.value) {
            _status.value = Status.Error("Please accept the CC-BY-NC-4.0 licence first.")
            return
        }
        if (_status.value is Status.Downloading) return
        _status.value = Status.Downloading
        _progress.value = 0f
        val downloader = ModelDownloader(modelsDir()) { frac, _ -> _progress.value = frac.toFloat() }
        viewModelScope.launch(Dispatchers.IO) {
            Logger.i("ModelDownloadViewModel: downloading to ${modelsDir().absolutePath}")
            downloader.ensureModel()
                .onSuccess {
                    Logger.i("ModelDownloadViewModel: download ready")
                    _status.value = Status.Ready
                    _progress.value = 1f
                }
                .onFailure { e ->
                    Logger.e("ModelDownloadViewModel: download failed", e)
                    val msg = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                    _status.value = Status.Error("Download failed: $msg")
                }
        }
    }

    fun modelDir(): File = modelsDir()

    private fun modelsDir(): File = File(
        appContext.getExternalFilesDir(null) ?: appContext.filesDir,
        "models"
    )

    private fun isModelReady(): Boolean {
        val dir = modelsDir()
        val base = File(dir, ModelDownloader.BASE)
        val tok = File(dir, ModelDownloader.TOKENIZER)
        return base.exists() && tok.exists() &&
            base.length() >= ModelDownloader.BASE_MIN_BYTES &&
            tok.length() >= ModelDownloader.TOKENIZER_MIN_BYTES
    }
}
