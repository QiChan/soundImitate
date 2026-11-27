package com.soundimitate.viewmodel

import android.content.Context
import androidx.lifecycle.*
import androidx.lifecycle.viewmodel.CreationExtras
import com.soundimitate.data.repository.AudioRepository
import com.soundimitate.data.repository.VoiceRepository
import com.soundimitate.local.AudioRecorder

/**
 * Base ViewModel that provides access to repositories
 */
open class BaseViewModel(
    protected val voiceRepository: VoiceRepository,
    protected val audioRepository: AudioRepository
) : ViewModel()

/**
 * Factory for creating ViewModels with dependencies
 */
class ViewModelFactory(
    private val voiceRepository: VoiceRepository,
    private val audioRepository: AudioRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
        extras: CreationExtras
    ): T {
        return when {
            modelClass.isAssignableFrom(VoicesViewModel::class.java) -> {
                VoicesViewModel(voiceRepository, audioRepository)
            }
            modelClass.isAssignableFrom(SpeakViewModel::class.java) -> {
                SpeakViewModel(voiceRepository, audioRepository)
            }
            modelClass.isAssignableFrom(CloneViewModel::class.java) -> {
                CloneViewModel(voiceRepository, audioRepository, context)
            }
            modelClass.isAssignableFrom(RecordViewModel::class.java) -> {
                RecordViewModel(voiceRepository, audioRepository, AudioRecorder(context), context)
            }
            modelClass.isAssignableFrom(EditorViewModel::class.java) -> {
                EditorViewModel(voiceRepository, audioRepository)
            }
            modelClass.isAssignableFrom(ModelDownloadViewModel::class.java) -> {
                ModelDownloadViewModel(context)
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class")
        } as T
    }
}
