package com.cel.bg.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cel.bg.ml.RembgModel
import com.cel.bg.ui.SettingsViewModel
import com.cel.bg.ui.components.CelDivider
import com.cel.bg.ui.components.CelModelOptionCard
import com.cel.bg.ui.components.CelSectionLabel
import com.cel.bg.ui.components.CelSegmentedControl
import com.cel.bg.ui.components.CelStatusBadge
import com.cel.bg.ui.components.CelSubScreenHeader
import com.cel.bg.ui.components.CelSurfaceCard
import com.cel.bg.ui.components.ThemeViewMode
import com.cel.bg.ui.components.toDomain
import com.cel.bg.ui.components.toView
import com.cel.bg.ui.theme.CelSpacing
import com.cel.bg.ui.theme.CelTypography

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigateAbout: () -> Unit,
    onNavigateDownload: (String) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var showClearDialog by remember { mutableStateOf(false) }
    var themeMode by remember(settings.themeMode) { mutableStateOf(settings.themeMode.toView()) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            CelSubScreenHeader(title = "Settings", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = CelSpacing.xl)
                    .padding(bottom = CelSpacing.xxl),
            ) {
                CelSectionLabel("Default model")
                CelSurfaceCard {
                    RembgModel.entries.forEachIndexed { index, model ->
                        SettingsModelRow(
                            model = model,
                            selected = settings.defaultModel == model,
                            ready = viewModel.isModelReady(model),
                            sizeBytes = viewModel.modelSizeBytes(model),
                            onSelect = { viewModel.setDefaultModel(model) },
                            onDownload = { onNavigateDownload(model.id) },
                            onDelete = { viewModel.deleteModel(model) },
                        )
                        if (index < RembgModel.entries.lastIndex) {
                            CelDivider(modifier = Modifier.padding(vertical = CelSpacing.sm))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(CelSpacing.xxl))
                CelSectionLabel("Appearance")
                CelSurfaceCard {
                    CelSegmentedControl(
                        options = ThemeViewMode.entries,
                        selected = themeMode,
                        onSelect = {
                            themeMode = it
                            viewModel.setThemeMode(it.toDomain())
                        },
                        label = {
                            when (it) {
                                ThemeViewMode.Light -> "Light"
                                ThemeViewMode.Dark -> "Dark"
                                ThemeViewMode.System -> "System"
                            }
                        },
                    )
                }

                Spacer(modifier = Modifier.height(CelSpacing.xxl))
                CelSectionLabel("Downloads")
                CelSurfaceCard {
                    SettingSwitch(
                        title = "Prefer Wi‑Fi for downloads",
                        subtitle = "Shows a tip on cellular — downloads still work",
                        checked = settings.wifiOnlyDownloads,
                        onCheckedChange = viewModel::setWifiOnlyDownloads,
                    )
                }

                Spacer(modifier = Modifier.height(CelSpacing.lg))
                TextButton(onClick = { showClearDialog = true }) {
                    Text("Clear model cache", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onNavigateAbout) {
                    Text("About & licenses", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear model cache?") },
            text = { Text("Downloaded models will be removed. You can re-download them later.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearModelCache()
                    showClearDialog = false
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SettingsModelRow(
    model: RembgModel,
    selected: Boolean,
    ready: Boolean,
    sizeBytes: Long,
    onSelect: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        CelModelOptionCard(
            title = model.displayName,
            description = model.description,
            selected = selected,
            recommended = model.isRecommended,
            onSelect = onSelect,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = CelSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CelStatusBadge(
                text = if (ready) "Cached · ${sizeBytes / 1_000_000} MB" else "Not downloaded",
                accent = ready,
            )
            if (!ready) {
                TextButton(onClick = onDownload) {
                    Text("Download", color = MaterialTheme.colorScheme.primary)
                }
            } else {
                TextButton(onClick = onDelete) {
                    Text("Delete", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = CelSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = CelTypography.ButtonLarge)
            subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            ),
        )
    }
}
