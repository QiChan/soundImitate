package com.soundimitate.features.clone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import com.soundimitate.designsystem.components.GlassCard
import com.soundimitate.designsystem.components.GlassTextField
import com.soundimitate.viewmodel.CloneViewModel
import com.soundimitate.features.navigation.LocalViewModelFactory
import com.soundimitate.features.R
import androidx.compose.ui.res.stringResource
import com.soundimitate.designsystem.appBackgroundBrush
import com.soundimitate.designsystem.textPrimary
import com.soundimitate.designsystem.textSecondary
import com.soundimitate.designsystem.glassCardBrush
import com.soundimitate.designsystem.glassCardBorderBrush
import com.soundimitate.designsystem.textFieldColors
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloneScreen(
    onNavigate: (String) -> Unit,
    viewModel: CloneViewModel = viewModel(factory = LocalViewModelFactory.current)
) {
    val voiceName by viewModel.voiceName.collectAsState()
    val currentStep by viewModel.currentStep.collectAsState()
    val isProcessing by viewModel.isProcessing.collectAsState()
    val referenceText by viewModel.referenceText.collectAsState()
    val synthesisText by viewModel.synthesisText.collectAsState()
    val referenceVoices by viewModel.referenceVoices.collectAsState()
    val selectedReferenceId by viewModel.selectedReferenceId.collectAsState()
    val error by viewModel.error.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val speed by viewModel.speed.collectAsState()

    val reference = referenceVoices.find { it.id == selectedReferenceId }
    val effectiveTranscript = referenceText.ifBlank { reference?.transcript.orEmpty() }

    var referenceExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.clone_title), color = textPrimary()) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, titleContentColor = textPrimary())
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize()
                .padding(paddingValues)
                .background(brush = appBackgroundBrush())
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            LinearProgressIndicator(
                progress = (currentStep + 1) / 3f,
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
            )

            when (currentStep) {
                0 -> {
                    Text(text = stringResource(R.string.clone_step1_title), style = MaterialTheme.typography.titleLarge, color = textPrimary())
                    Spacer(modifier = Modifier.height(16.dp))

                    // Reference picker
                    Text(text = stringResource(R.string.clone_reference_picker), style = MaterialTheme.typography.bodyMedium, color = textSecondary())
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = referenceExpanded,
                            onExpandedChange = { referenceExpanded = it }
                        ) {
                            TextField(
                                value = reference?.name ?: stringResource(R.string.clone_no_reference_saved),
                                onValueChange = {},
                                placeholder = { Text(stringResource(R.string.clone_reference_picker), color = textSecondary()) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                                    .shadow(4.dp, RoundedCornerShape(12.dp), ambientColor = Color(0x12000000), spotColor = Color(0x12000000))
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(brush = glassCardBrush())
                                    .border(1.dp, glassCardBorderBrush(), RoundedCornerShape(12.dp)),
                                colors = textFieldColors(),
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = referenceExpanded) },
                                readOnly = true,
                                singleLine = true
                            )
                            ExposedDropdownMenu(expanded = referenceExpanded, onDismissRequest = { referenceExpanded = false }) {
                                if (referenceVoices.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.clone_no_reference_saved), color = textPrimary()) },
                                        onClick = { referenceExpanded = false }
                                    )
                                } else {
                                    referenceVoices.forEach { v ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(v.name, color = textPrimary())
                                                    if (!v.transcript.isNullOrBlank()) {
                                                        Text(v.transcript, color = textSecondary(), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                                    }
                                                }
                                            },
                                            onClick = { referenceExpanded = false; viewModel.selectReference(v.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // Cloned voice name
                    GlassTextField(
                        value = voiceName,
                        onValueChange = { viewModel.updateVoiceName(it) },
                        placeholder = stringResource(R.string.clone_name_cloned_placeholder),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Optional transcript override (blank = use stored transcript)
                    Text(
                        text = stringResource(R.string.clone_transcript_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textSecondary()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassTextField(
                        value = referenceText,
                        onValueChange = { viewModel.updateReferenceText(it) },
                        placeholder = reference?.transcript?.takeIf { it.isNotBlank() } ?: stringResource(R.string.clone_transcript_placeholder),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    error?.let {
                        Text(text = it, color = Color(0xFFFFCDD2), style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    GlassCard(
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        onClick = {
                            if (voiceName.isNotBlank() && reference != null) viewModel.nextStep()
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.clone_next), style = MaterialTheme.typography.titleMedium, color = textPrimary())
                        }
                    }
                }
                1 -> {
                    Text(text = stringResource(R.string.clone_step3_title), style = MaterialTheme.typography.titleLarge, color = textPrimary())
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = stringResource(R.string.clone_step3_hint), style = MaterialTheme.typography.bodyLarge, color = textSecondary())
                    Spacer(modifier = Modifier.height(16.dp))
                    GlassTextField(
                        value = synthesisText,
                        onValueChange = { viewModel.updateSynthesisText(it) },
                        placeholder = stringResource(R.string.clone_synth_placeholder),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (reference != null) {
                        Text(text = stringResource(R.string.clone_reference_label, reference.name), color = Color(0xFFBBDEFB), style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (effectiveTranscript.isNotBlank()) {
                        Text(text = effectiveTranscript, color = textSecondary(), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    error?.let {
                        Text(text = it, color = Color(0xFFFFCDD2), style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (isProcessing) {
                        if (progress < 0.95f) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                            )
                        } else {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = stringResource(R.string.clone_speed_label), style = MaterialTheme.typography.bodySmall, color = textSecondary())

                        Text(text = stringResource(R.string.clone_speed_value, speed), style = MaterialTheme.typography.bodySmall, color = textPrimary())
                    }
                    Slider(
                        value = speed,
                        onValueChange = { viewModel.updateSpeed(it) },
                        valueRange = 0.5f..2.5f,
                        steps = 19,
                        enabled = !isProcessing,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassCard(
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        onClick = { if (!isProcessing && synthesisText.isNotBlank() && reference != null) viewModel.cloneVoice() }
                    ) {
                        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            if (isProcessing) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    if (progress >= 0.95f) stringResource(R.string.clone_finishing, (progress * 100).toInt())
                                    else stringResource(R.string.clone_synthesizing),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = textPrimary()
                                )
                            } else {
                                Icon(Icons.Default.Check, contentDescription = null, tint = textPrimary(), modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.clone_button), style = MaterialTheme.typography.titleMedium, color = textPrimary())
                            }
                        }
                    }
                }
                2 -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF00FF00), modifier = Modifier.size(64.dp))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(text = stringResource(R.string.clone_success_title), style = MaterialTheme.typography.titleLarge, color = textPrimary())
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = voiceName, style = MaterialTheme.typography.bodyLarge, color = textSecondary())
                            Spacer(modifier = Modifier.height(32.dp))
                            GlassCard(modifier = Modifier.fillMaxWidth().height(56.dp), onClick = {
                                viewModel.resetClone()
                                onNavigate("voices")
                            }) {
                                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.clone_success_button), style = MaterialTheme.typography.titleMedium, color = textPrimary())
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}