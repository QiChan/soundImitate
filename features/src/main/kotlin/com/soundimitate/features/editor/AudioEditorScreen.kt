package com.soundimitate.features.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.soundimitate.designsystem.components.GlassCard
import com.soundimitate.features.R
import androidx.compose.ui.res.stringResource
import com.soundimitate.designsystem.appBackgroundBrush
import com.soundimitate.designsystem.textPrimary
import com.soundimitate.designsystem.textSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioEditorScreen(audioPath: String? = null) {
    var trimStart by remember { mutableStateOf(0f) }
    var trimEnd by remember { mutableStateOf(1f) }
    var speed by remember { mutableStateOf(1f) }
    var pitch by remember { mutableStateOf(1f) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.editor_title), color = textPrimary()) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, titleContentColor = textPrimary()),
                actions = {
                    TextButton(onClick = { /* Save */ }) {
                        Text(stringResource(R.string.editor_save), color = textPrimary())
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingValues).background(brush = appBackgroundBrush()).padding(16.dp)
        ) {
            // Waveform with trim handles
            GlassCard(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        repeat(50) {
                            Box(modifier = Modifier.width(4.dp).height((30..90).random().dp).background(textSecondary(), shape = MaterialTheme.shapes.small))
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Trim controls
            Text(text = stringResource(R.string.editor_trim), style = MaterialTheme.typography.titleMedium, color = textPrimary())
            Slider(value = trimStart, onValueChange = { trimStart = it }, modifier = Modifier.fillMaxWidth())
            Slider(value = trimEnd, onValueChange = { trimEnd = it }, modifier = Modifier.fillMaxWidth())
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Speed control
            Text(text = stringResource(R.string.editor_speed, speed), style = MaterialTheme.typography.titleMedium, color = textPrimary())
            Slider(value = speed, onValueChange = { speed = it }, valueRange = 0.5f..2f, modifier = Modifier.fillMaxWidth())
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Pitch control
            Text(text = stringResource(R.string.editor_pitch, pitch), style = MaterialTheme.typography.titleMedium, color = textPrimary())
            Slider(value = pitch, onValueChange = { pitch = it }, valueRange = 0.5f..2f, modifier = Modifier.fillMaxWidth())
            
            Spacer(modifier = Modifier.height(32.dp))
            
            GlassCard(modifier = Modifier.fillMaxWidth().height(56.dp), onClick = { /* Apply edits */ }) {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = textPrimary(), modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.editor_apply), style = MaterialTheme.typography.titleMedium, color = textPrimary())
                }
            }
        }
    }
}