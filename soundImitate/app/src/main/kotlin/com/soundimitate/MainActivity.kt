package com.soundimitate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.soundimitate.ui.LocaleHelper
import com.soundimitate.data.db.AppDatabase
import com.soundimitate.data.repository.AudioRepository
import com.soundimitate.data.repository.VoiceRepository
import com.soundimitate.designsystem.SoundImitateTheme
import com.soundimitate.features.navigation.MainNavigation
import com.soundimitate.viewmodel.ViewModelFactory

class MainActivity : ComponentActivity() {
    private val database by lazy { AppDatabase.getDatabase(this) }
    private val voiceRepository by lazy { VoiceRepository(database.voiceProfileDao()) }
    private val audioRepository by lazy { AudioRepository(database.audioGenerationDao(), com.soundimitate.data.storage.AudioStorage(this)) }
    private val viewModelFactory by lazy { ViewModelFactory(voiceRepository, audioRepository, this) }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleHelper.ensureLocale(this)
        val prefs = com.soundimitate.data.storage.PreferencesHelper(this)
        setContent {
            SoundImitateTheme(darkTheme = prefs.darkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainNavigation(viewModelFactory)
                }
            }
        }
    }
}
