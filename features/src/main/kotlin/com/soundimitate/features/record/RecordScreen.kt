package com.soundimitate.features.record

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.soundimitate.designsystem.components.GlassCard
import com.soundimitate.designsystem.components.GlassTextField
import com.soundimitate.ui.UiState
import com.soundimitate.viewmodel.RecordViewModel
import com.soundimitate.features.navigation.LocalViewModelFactory
import com.soundimitate.features.R
import com.soundimitate.local.ReferenceAudioStore
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import com.soundimitate.designsystem.appBackgroundBrush
import com.soundimitate.designsystem.textPrimary
import com.soundimitate.designsystem.textSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordScreen(
    onNavigate: (String) -> Unit,
    viewModel: RecordViewModel = viewModel(factory = LocalViewModelFactory.current)
) {
    val context = LocalContext.current
    val isRecording by viewModel.isRecording.collectAsState()
    val recordingDuration by viewModel.recordingDuration.collectAsState()
    val audioPath by viewModel.audioPath.collectAsState()
    val referenceName by viewModel.referenceName.collectAsState()
    val referenceTranscript by viewModel.referenceTranscript.collectAsState()
    val permissionGranted by viewModel.permissionGranted.collectAsState()
    val recordingStatus by viewModel.recordingStatus.collectAsState()
    val viewModelScope = rememberCoroutineScope()
    var showWaveform by remember { mutableStateOf(false) }
    
    // Launch the real system prompt on first entry; the fallback dialog only
    // appears after the system prompt has actually been issued and denied.
    var permissionDenied by remember { mutableStateOf(false) }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionResult(granted)
        permissionDenied = !granted
    }
    LaunchedEffect(Unit) {
        if (!viewModel.checkPermission(context)) {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            viewModel.onPermissionResult(true)
        }
    }
    
    // Format time
    val formattedTime = remember(recordingDuration) {
        val totalSeconds = recordingDuration
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        String.format("%02d:%02d", minutes, seconds)
    }
    
    // Handle permission result (only after the system prompt was actually shown,
    // otherwise the dialog flashes on every entry)
    if (!permissionGranted && permissionDenied && !isRecording) {
        AlertDialog(
            onDismissRequest = { /* Cannot dismiss */ },
            title = { Text(stringResource(R.string.record_permission_title)) },
            text = { Text(stringResource(R.string.record_permission_text)) },
            confirmButton = {
                TextButton(onClick = {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) {
                    Text(stringResource(R.string.record_grant), color = Color(0xFF6200EE))
                }
            },
            dismissButton = {
                TextButton(onClick = { onNavigate("voices") }) {
                    Text(stringResource(R.string.record_cancel), color = textPrimary())
                }
            }
        )
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.record_title), color = textPrimary()) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, titleContentColor = textPrimary())
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingValues).background(brush = appBackgroundBrush()).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))
            Text(text = formattedTime, style = MaterialTheme.typography.displayLarge, color = textPrimary())
            Spacer(modifier = Modifier.height(32.dp))
            GlassCard(
                modifier = Modifier.size(120.dp),
                onClick = {
                    if (isRecording) {
                        viewModel.stopRecording()
                        showWaveform = true
                    } else {
                        viewModel.startRecording()
                    }
                }
            ) {
                if (isRecording) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color(0xFFFF0000), shape = MaterialTheme.shapes.medium),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(60.dp), strokeWidth = 3.dp, color = textPrimary())
                    }
                } else {
                    Icon(
                        Icons.Default.FiberManualRecord,
                        contentDescription = stringResource(R.string.record_record_desc),
                        tint = Color.Red,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (isRecording) stringResource(R.string.record_recording_in_progress) else stringResource(R.string.record_tap_to_record),
                style = MaterialTheme.typography.bodyLarge,
                color = textPrimary()
            )
            
            // Name + optional transcript of the recording (saved so it can be picked at synthesis time)
            if (audioPath != null) {
                Spacer(modifier = Modifier.height(16.dp))
                GlassTextField(
                    value = referenceName,
                    onValueChange = { viewModel.updateReferenceName(it) },
                    placeholder = stringResource(R.string.record_name_placeholder),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                GlassTextField(
                    value = referenceTranscript,
                    onValueChange = { viewModel.updateReferenceTranscript(it) },
                    placeholder = stringResource(R.string.record_transcript_placeholder),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.record_save_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary(),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Show status message
            when (recordingStatus) {
                is UiState.Loading -> {
                    Spacer(modifier = Modifier.height(16.dp))
                    CircularProgressIndicator(color = textPrimary())
                }
                is UiState.Success -> {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = (recordingStatus as UiState.Success).data,
                        color = Color(0xFF00FF00),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                is UiState.Error -> {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = (recordingStatus as UiState.Error).message,
                        color = Color.Red,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                else -> {}
            }
            
            Spacer(modifier = Modifier.height(48.dp))
            if (showWaveform || audioPath != null) {
                GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { viewModel.playRecording() }) {
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp).padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            repeat(30) {
                                Box(
                                    modifier = Modifier.width(3.dp).height((20..80).random().dp).background(textSecondary(), shape = MaterialTheme.shapes.small)
                                )
                            }
                        }
                        // Center play badge hinting the waveform is clickable
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            GlassCard(
                                modifier = Modifier.size(52.dp),
                                onClick = { viewModel.playRecording() }
                            ) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = stringResource(R.string.record_play_desc),
                                    tint = textPrimary(),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    GlassCard(
                        modifier = Modifier.weight(1f).height(48.dp),
                        onClick = {
                            viewModel.cancelRecording()
                            showWaveform = false
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Replay, contentDescription = null, tint = textPrimary(), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.record_retake), color = textPrimary())
                        }
                    }
                    GlassCard(
                        modifier = Modifier.weight(1f).height(48.dp).then(if (referenceName.isBlank() || referenceTranscript.isBlank() || audioPath == null) Modifier.alpha(0.5f) else Modifier),
                        onClick = {
                            val path = audioPath ?: return@GlassCard
                            val name = referenceName.trim()
                            if (name.isBlank() || referenceTranscript.isBlank()) return@GlassCard
                            viewModelScope.launch {
                                val saved = viewModel.saveReferenceVoice(path, name, referenceTranscript)
                                if (saved != null) onNavigate("clone")
                            }
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = textPrimary(), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.record_save), color = textPrimary())
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
            Text(text = stringResource(R.string.record_or_upload), style = MaterialTheme.typography.titleMedium, color = textPrimary())
            Spacer(modifier = Modifier.height(12.dp))
            GlassCard(modifier = Modifier.fillMaxWidth().height(56.dp), onClick = {}) {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Upload, contentDescription = null, tint = textPrimary(), modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.record_upload_file), style = MaterialTheme.typography.titleMedium, color = textPrimary())
                }
            }
        }
    }
}
