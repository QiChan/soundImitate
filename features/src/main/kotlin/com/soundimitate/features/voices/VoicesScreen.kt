package com.soundimitate.features.voices

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.soundimitate.data.model.VoiceProfile
import com.soundimitate.designsystem.components.GlassCard
import com.soundimitate.viewmodel.VoicesViewModel
import com.soundimitate.features.navigation.LocalViewModelFactory
import com.soundimitate.features.R
import androidx.compose.ui.res.stringResource
import android.media.MediaPlayer
import java.io.File
import androidx.compose.ui.platform.LocalContext
import com.soundimitate.designsystem.appBackgroundBrush
import com.soundimitate.designsystem.textPrimary
import com.soundimitate.designsystem.textSecondary
import com.soundimitate.designsystem.outlinedFieldColors
import com.soundimitate.designsystem.glassCardBrush
import androidx.compose.foundation.background
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.clickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoicesScreen(
    onNavigate: (String) -> Unit,
    viewModel: VoicesViewModel = viewModel(factory = LocalViewModelFactory.current)
) {
    val voices by viewModel.voices.collectAsState(initial = emptyList())
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val category by viewModel.selectedCategory.collectAsState()
    var dropdownExpanded by remember { mutableStateOf(false) }

    val categoryLabel = if (category == "cloned") stringResource(R.string.voices_dropdown_clones) else stringResource(R.string.voices_dropdown_mine)
    val emptyTitle = if (category == "cloned") stringResource(R.string.voices_empty_clones_title) else stringResource(R.string.voices_empty_mine_title)
    val emptySubtitle = if (category == "cloned") stringResource(R.string.voices_empty_clones_subtitle) else stringResource(R.string.voices_empty_subtitle)
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Box(modifier = Modifier.wrapContentSize()) {
                        Row(
                            modifier = Modifier
                                .clickable { dropdownExpanded = true }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = categoryLabel,
                                color = textPrimary(),
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = textPrimary(),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.align(Alignment.TopStart)
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.voices_dropdown_mine), color = textPrimary()) },
                                onClick = { dropdownExpanded = false; viewModel.setCategory("reference") }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.voices_dropdown_clones), color = textPrimary()) },
                                onClick = { dropdownExpanded = false; viewModel.setCategory("cloned") }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = textPrimary()
                ),
                actions = {
                    IconButton(onClick = { onNavigate("settings") }) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.voices_settings), tint = textPrimary())
                    }
                    IconButton(onClick = { onNavigate("record") }) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.voices_clone_voice), tint = textPrimary())
                    }
                }
            )
        },
        floatingActionButton = {
            IconButton(
                onClick = { onNavigate("clone") },
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = stringResource(R.string.voices_fab_synthesis),
                    modifier = Modifier.size(28.dp),
                    tint = textPrimary()
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(brush = appBackgroundBrush())
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                placeholder = { Text(stringResource(R.string.voices_search_placeholder), color = textSecondary()) },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = textSecondary()) },
                colors = outlinedFieldColors()
            )
            
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = textPrimary())
                }
            } else if (voices.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 40.dp)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(64.dp), tint = textSecondary())
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = emptyTitle, color = textSecondary(), style = MaterialTheme.typography.bodyLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = emptySubtitle, color = textSecondary(), style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    items(voices, key = { it.id }) { voice ->
                        VoiceCard(
                            voice = voice,
                            onPlay = { /* handled inside VoiceCard */ },
                            onDelete = { viewModel.deleteVoice(voice) },
                            onEdit = { onNavigate("editor") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceCard(
    voice: VoiceProfile,
    onPlay: () -> Unit = {},
    onDelete: () -> Unit = {},
    onEdit: () -> Unit = {}
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) {
        onDispose { player?.release(); player = null }
    }
    fun play() {
        val path = voice.audioPath ?: return
        if (!File(path).exists()) return
        player?.release()
        val p = MediaPlayer()
        player = p
        try {
            p.setDataSource(ctx, android.net.Uri.fromFile(File(path)))
            // Playback-rate speed keeps the voice pitch unchanged; the persona
            // (slow/fast) is a playback property, not a new synthesis rate.
            if (android.os.Build.VERSION.SDK_INT >= 30 && voice.speed != 1.0f) {
                p.setPlaybackParams(android.media.PlaybackParams().setSpeed(voice.speed))
            }
            p.setOnPreparedListener { it.start() }
            p.setOnCompletionListener { it.release(); if (player === it) player = null }
            p.setOnErrorListener { it, _, _ -> it.release(); if (player === it) player = null; true }
            p.prepareAsync()
        } catch (_: Throwable) {
            p.release()
            player = null
        }
    }
    
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.voices_delete_title)) },
            text = { Text(stringResource(R.string.voices_delete_confirm, voice.name)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete()
                    showDeleteConfirm = false
                }) {
                    Text(stringResource(R.string.voices_delete), color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.voices_cancel), color = textPrimary())
                }
            }
        )
    }
    
    GlassCard(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        brush = Brush.radialGradient(colors = listOf(Color(0x806200EE), Color(0x403700B3))),
                        shape = androidx.compose.foundation.shape.CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = textPrimary(), modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = voice.name, style = MaterialTheme.typography.titleMedium, color = textPrimary(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = if (voice.isLocal) stringResource(R.string.voices_local_category, voice.category) else stringResource(R.string.voices_cloud), style = MaterialTheme.typography.bodySmall, color = textSecondary())
            }
            IconButton(onClick = { play() }) {
                Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.voices_play), tint = textPrimary())
            }
            IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.voices_delete_desc), tint = textPrimary().copy(alpha = 0.7f))
            }
        }
    }
}