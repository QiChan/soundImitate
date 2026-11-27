package com.soundimitate.features.settings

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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.soundimitate.designsystem.components.GlassCard
import androidx.lifecycle.viewmodel.compose.viewModel
import com.soundimitate.features.navigation.LocalViewModelFactory
import com.soundimitate.viewmodel.ModelDownloadViewModel
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import com.soundimitate.data.storage.PreferencesHelper
import android.app.Activity
import com.soundimitate.features.R
import com.soundimitate.designsystem.appBackgroundBrush
import com.soundimitate.designsystem.textPrimary
import com.soundimitate.designsystem.textSecondary
import com.soundimitate.designsystem.textFieldColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageSection(localeLang: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Column {
        Text(text = stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium, color = textSecondary())
        Spacer(modifier = Modifier.height(8.dp))
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it }
            ) {
                TextField(
                    value = if (localeLang == "en") stringResource(R.string.settings_language_english) else stringResource(R.string.settings_language_chinese),
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.menuAnchor().fillMaxWidth().padding(horizontal = 16.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    colors = textFieldColors()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.settings_language_chinese), color = textPrimary()) },
                        onClick = { expanded = false; onSelect("zh") }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.settings_language_english), color = textPrimary()) },
                        onClick = { expanded = false; onSelect("en") }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OneOptionRow(
    icon: ImageVector,
    title: String,
    description: String?,
    selected: String,
    options: List<Pair<String, String>>, // key -> localized label
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = textPrimary())
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge, color = textPrimary())
                if (description != null) {
                    Text(text = description, style = MaterialTheme.typography.bodySmall, color = textSecondary())
                }
            }
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                TextField(
                    value = options.firstOrNull { it.first == selected }?.second ?: selected,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.menuAnchor().width(168.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    colors = textFieldColors()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    options.forEach { (key, label) ->
                        DropdownMenuItem(
                            text = { Text(label, color = textPrimary()) },
                            onClick = { expanded = false; onSelect(key) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val prefs = remember { PreferencesHelper(context) }

    var darkMode by remember { mutableStateOf(prefs.darkMode) }
    var autoDownload by remember { mutableStateOf(prefs.autoDownloadModels) }
    var audioQuality by remember { mutableStateOf(prefs.audioQuality) }
    var sampleSteps by remember { mutableIntStateOf(prefs.sampleSteps) }
    var currentLanguage by remember { mutableStateOf(prefs.appLanguage) }

    val modelDownload: ModelDownloadViewModel = viewModel(factory = LocalViewModelFactory.current)
    val licenceAccepted by modelDownload.licenceAccepted.collectAsState()
    val modelStatus by modelDownload.status.collectAsState()
    val modelProgress by modelDownload.progress.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.settings_title), color = textPrimary()) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, titleContentColor = textPrimary())
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingValues).background(brush = appBackgroundBrush()).verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            Text(text = stringResource(R.string.settings_appearance), style = MaterialTheme.typography.titleMedium, color = textSecondary())
            Spacer(modifier = Modifier.height(8.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DarkMode, contentDescription = null, tint = textPrimary())
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(text = stringResource(R.string.settings_dark_mode), style = MaterialTheme.typography.bodyLarge, color = textPrimary(), modifier = Modifier.weight(1f))
                    Switch(checked = darkMode, onCheckedChange = {
                        darkMode = it
                        prefs.darkMode = it
                        (context as Activity).recreate()
                    })
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            Text(text = stringResource(R.string.settings_audio), style = MaterialTheme.typography.titleMedium, color = textSecondary())
            Spacer(modifier = Modifier.height(8.dp))
            OneOptionRow(
                icon = Icons.Default.Headset,
                title = stringResource(R.string.settings_quality),
                description = stringResource(R.string.settings_quality_note),
                selected = audioQuality,
                options = listOf(
                    "low" to stringResource(R.string.settings_quality_low),
                    "standard" to stringResource(R.string.settings_quality_standard),
                    "high" to stringResource(R.string.settings_quality_high)
                ),
                onSelect = { audioQuality = it; prefs.audioQuality = it }
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text(text = stringResource(R.string.settings_steps_desc), style = MaterialTheme.typography.bodySmall, color = textSecondary())
            Spacer(modifier = Modifier.height(8.dp))
            OneOptionRow(
                icon = Icons.Default.Speed,
                title = stringResource(R.string.settings_steps),
                description = null,
                selected = sampleSteps.toString(),
                options = listOf(
                    "16" to stringResource(R.string.settings_steps_16),
                    "24" to stringResource(R.string.settings_steps_24),
                    "32" to stringResource(R.string.settings_steps_32)
                ),
                onSelect = { sampleSteps = it.toInt(); prefs.sampleSteps = sampleSteps }
            )
            Spacer(modifier = Modifier.height(16.dp))

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = textPrimary())
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(text = stringResource(R.string.settings_auto_download), style = MaterialTheme.typography.bodyLarge, color = textPrimary(), modifier = Modifier.weight(1f))
                    Switch(checked = autoDownload, onCheckedChange = {
                        autoDownload = it
                        prefs.autoDownloadModels = it
                    })
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            LanguageSection(localeLang = currentLanguage, onSelect = { lang -> prefs.appLanguage = lang; (context as Activity).recreate() })
            Spacer(modifier = Modifier.height(16.dp))

            Text(text = stringResource(R.string.settings_omnivoice), style = MaterialTheme.typography.titleMedium, color = textSecondary())
            Spacer(modifier = Modifier.height(8.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.settings_license_text),
                        style = MaterialTheme.typography.bodySmall, color = textSecondary()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = licenceAccepted,
                            onCheckedChange = { modelDownload.setLicenceAccepted(it) },
                            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF9D4EDD), uncheckedColor = textSecondary())
                        )
                        Text(text = stringResource(R.string.settings_license_accept), color = textPrimary(), modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    val statusText = when (val st = modelStatus) {
                        is ModelDownloadViewModel.Status.Idle -> stringResource(R.string.settings_model_not_downloaded)
                        is ModelDownloadViewModel.Status.Downloading -> stringResource(R.string.settings_model_downloading, (modelProgress * 100).toInt())
                        is ModelDownloadViewModel.Status.Ready -> stringResource(R.string.settings_model_ready)
                        is ModelDownloadViewModel.Status.Error -> st.message
                    }
                    Text(text = statusText, style = MaterialTheme.typography.bodyMedium, color = textSecondary())
                    if (modelStatus is ModelDownloadViewModel.Status.Downloading) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(progress = { modelProgress }, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { modelDownload.download() },
                        enabled = licenceAccepted && modelStatus !is ModelDownloadViewModel.Status.Downloading && modelStatus !is ModelDownloadViewModel.Status.Ready,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6200EE)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = when (modelStatus) {
                            is ModelDownloadViewModel.Status.Ready -> stringResource(R.string.settings_installed)
                            is ModelDownloadViewModel.Status.Downloading -> stringResource(R.string.settings_downloading_btn)
                            else -> stringResource(R.string.settings_download_button)
                        }, color = Color.White)
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
            Text(text = stringResource(R.string.settings_about), style = MaterialTheme.typography.titleMedium, color = textSecondary())
            Spacer(modifier = Modifier.height(8.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(text = stringResource(R.string.settings_version), style = MaterialTheme.typography.bodyLarge, color = textPrimary())
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = stringResource(R.string.settings_about_text), style = MaterialTheme.typography.bodySmall, color = textSecondary())
                }
            }
        }
    }
}