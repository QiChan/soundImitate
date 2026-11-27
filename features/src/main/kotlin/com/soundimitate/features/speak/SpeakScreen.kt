package com.soundimitate.features.speak

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.soundimitate.data.model.VoiceProfile
import com.soundimitate.designsystem.components.GlassCard
import com.soundimitate.designsystem.components.GlassTextField
import com.soundimitate.viewmodel.SpeakViewModel
import com.soundimitate.features.navigation.LocalViewModelFactory
import com.soundimitate.features.R
import androidx.compose.ui.res.stringResource
import com.soundimitate.designsystem.appBackgroundBrush
import com.soundimitate.designsystem.textPrimary
import com.soundimitate.designsystem.textSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeakScreen(
    onNavigate: (String) -> Unit,
    viewModel: SpeakViewModel = viewModel(factory = LocalViewModelFactory.current)
) {
    val text by viewModel.text.collectAsState()
    val selectedVoice by viewModel.selectedVoice.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val voices by viewModel.voices.collectAsState()
    val generatedAudioPath by viewModel.generatedAudioPath.collectAsState()
    var showVoicePicker by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.speak_title), color = textPrimary()) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = textPrimary()
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(brush = appBackgroundBrush())
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Voice selector
            GlassCard(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                onClick = { showVoicePicker = true }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = textPrimary())
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(text = stringResource(R.string.speak_selected_voice), style = MaterialTheme.typography.labelSmall, color = textSecondary())
                        Text(
                            text = selectedVoice?.name ?: stringResource(R.string.speak_select_voice),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selectedVoice != null) textPrimary() else textSecondary()
                        )
                    }
                }
            }
            
            // Voice picker dialog
            if (showVoicePicker) {
                AlertDialog(
                    onDismissRequest = { showVoicePicker = false },
                    title = { Text(stringResource(R.string.speak_select_voice_title), color = textPrimary()) },
                    text = {
                        LazyColumn {
                            items(voices.size) { index ->
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    onClick = {
                                        viewModel.selectVoice(voices[index])
                                        showVoicePicker = false
                                    }
                                ) {
                                    Text(
                                        text = voices[index].name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = textPrimary(),
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showVoicePicker = false }) {
                            Text(stringResource(R.string.speak_cancel), color = textPrimary())
                        }
                    }
                )
            }
            
            // Text input
            GlassTextField(
                value = text,
                onValueChange = { viewModel.updateText(it) },
                placeholder = stringResource(R.string.speak_placeholder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Generate button
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                onClick = {
                    if (text.isNotBlank() && selectedVoice != null && !isGenerating) {
                        generatedAudioPath?.let { 
                            onNavigate("player/$it")
                        }
                    }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.speak_generating),
                            style = MaterialTheme.typography.titleMedium,
                            color = textPrimary()
                        )
                    } else {
                        Icon(Icons.Default.Mic, contentDescription = null, tint = textPrimary())
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.speak_generate),
                            style = MaterialTheme.typography.titleMedium,
                            color = textPrimary()
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Audio player placeholder
            Text(text = stringResource(R.string.speak_generated_audio), style = MaterialTheme.typography.titleMedium, color = textPrimary())
            Spacer(modifier = Modifier.height(12.dp))
            
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.speak_play), tint = textPrimary())
                    Spacer(modifier = Modifier.width(16.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .background(textSecondary(), shape = MaterialTheme.shapes.small)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Icon(Icons.Default.Download, contentDescription = stringResource(R.string.speak_download), tint = textPrimary())
                }
            }
        }
    }
}
