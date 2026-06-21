package com.cel.bg.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.cel.bg.R
import com.cel.bg.ml.RembgModel
import com.cel.bg.ui.EditorUiState
import com.cel.bg.ui.EditorViewModel
import com.cel.bg.ui.components.CelDropZone
import com.cel.bg.ui.components.CelHeader
import com.cel.bg.ui.components.CelHeroGlow
import com.cel.bg.ui.components.CelHeroPill
import com.cel.bg.ui.components.CelModelOptionCard
import com.cel.bg.ui.components.CelPrimaryButton
import com.cel.bg.ui.components.CelRecommendedBadge
import com.cel.bg.ui.components.CelSecondaryButton
import com.cel.bg.ui.components.CelSurfaceCard
import com.cel.bg.ui.theme.CelRadius
import com.cel.bg.ui.theme.CelSpacing
import com.cel.bg.ui.theme.CelTypography

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: EditorViewModel,
    onNavigateSettings: () -> Unit,
    onNavigateDownload: (String) -> Unit,
    onNavigateProcessing: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    BackHandler(enabled = uiState.imageBytes != null) {
        viewModel.clearImage()
    }

    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val pickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        context.contentResolver.openInputStream(uri)?.use { stream ->
            viewModel.setImage(stream.readBytes(), uri.lastPathSegment?.substringAfterLast('/') ?: "image")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pickLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* processing continues even if declined */ }

    fun pickImage() {
        val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        if (granted || Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pickLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            permissionLauncher.launch(permission)
        }
    }

    fun startProcessing() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notificationsGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!notificationsGranted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        val model = uiState.selectedModel
        if (!viewModel.isModelReady(model)) onNavigateDownload(model.id)
        else {
            onNavigateProcessing()
            viewModel.process()
        }
    }

    val hasImage = uiState.imageBytes != null

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            CelHeader(
                onSettingsClick = onNavigateSettings,
                compact = hasImage,
                modifier = Modifier.statusBarsPadding(),
            )
            if (!hasImage) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = CelSpacing.xl)
                        .padding(bottom = CelSpacing.xxxl)
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    CelHeroGlow(modifier = Modifier.align(Alignment.Center))
                    EmptyHero(onPick = ::pickImage)
                }
            } else {
                ProcessingSetupContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    onPick = ::pickImage,
                    onProcess = ::startProcessing,
                )
            }
        }
    }
}

@Composable
private fun ProcessingSetupContent(
    uiState: EditorUiState,
    viewModel: EditorViewModel,
    onPick: () -> Unit,
    onProcess: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = CelSpacing.xl),
        ) {
            SelectedPhotoSummary(
                imageBytes = uiState.imageBytes,
                displayName = uiState.displayName,
                sourceInfo = uiState.sourceInfo,
                onRemove = viewModel::clearImage,
            )
            Spacer(modifier = Modifier.height(CelSpacing.sm))
            ProcessingOptionsCard(uiState, viewModel)
            uiState.error?.let { error ->
                Spacer(modifier = Modifier.height(CelSpacing.sm))
                CelSurfaceCard {
                    Text(
                        error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    CelSecondaryButton(text = "Dismiss", onClick = viewModel::clearError, compact = true)
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding()
                .padding(horizontal = CelSpacing.xl)
                .padding(top = CelSpacing.xs, bottom = CelSpacing.sm),
        ) {
            CelPrimaryButton(text = "Remove background", onClick = onProcess, compact = true)
            Spacer(modifier = Modifier.height(CelSpacing.xs))
            CelSecondaryButton(text = "Choose different photo", onClick = onPick, compact = true)
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyHero(onPick: () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = Modifier.fillMaxWidth(),
    ) {
        CelHeroPill("Free", R.drawable.ic_tag)
        CelHeroPill("On-device", R.drawable.ic_mac)
        CelHeroPill("No account", R.drawable.ic_person)
    }
    Spacer(modifier = Modifier.height(CelSpacing.xxl))
    Text(
        "Remove backgrounds\nin one tap",
        style = CelTypography.HeroTitle,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(CelSpacing.sm))
    Text(
        "Private, fast, and beautifully simple.",
        style = CelTypography.HeroSubtitle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(CelSpacing.xxxl))
    CelDropZone(onClick = onPick)
}

@Composable
private fun ProcessingOptionsCard(
    uiState: EditorUiState,
    viewModel: EditorViewModel,
) {
    CelSurfaceCard(contentPadding = PaddingValues(CelSpacing.md)) {
        Text(
            "Processing options",
            style = CelTypography.ButtonLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(CelSpacing.sm))
        Text("MODEL", style = CelTypography.SectionLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
        RembgModel.entries.forEach { model ->
            CelModelOptionCard(
                title = model.displayName,
                description = model.description,
                selected = uiState.selectedModel == model,
                recommended = model.isRecommended,
                onSelect = { viewModel.setModel(model) },
            )
        }
        Spacer(modifier = Modifier.height(CelSpacing.sm))
        ProcessingOptionToggle(
            title = "Tighten edges (1 px)",
            description = "Pulls the cutout inward to remove leftover background fringe",
            checked = uiState.tightenEdges,
            onCheckedChange = viewModel::setTightenEdges,
            recommended = true,
        )
        ProcessingOptionToggle(
            title = "Feather edges (1 px)",
            description = "Softens the edge after tightening — turn off for a harder cut",
            checked = uiState.featherEdges,
            onCheckedChange = viewModel::setFeatherEdges,
        )
        ProcessingOptionToggle(
            title = "Trim transparent borders",
            description = "Crops empty space around the cutout",
            checked = uiState.trim,
            onCheckedChange = viewModel::setTrim,
        )
    }
}

@Composable
private fun ProcessingOptionToggle(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    recommended: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = CelSpacing.sm)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(CelSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (recommended) CelRecommendedBadge()
            }
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SelectedPhotoSummary(
    imageBytes: ByteArray?,
    displayName: String,
    sourceInfo: com.cel.bg.domain.SourceInfo?,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CelRadius.md))
            .background(MaterialTheme.colorScheme.surface)
            .padding(CelSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CelSpacing.md),
    ) {
        AsyncImage(
            model = imageBytes,
            contentDescription = "Selected image",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(CelRadius.sm)),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            sourceInfo?.let { info ->
                Text(
                    text = "${info.width} × ${info.height} · ${formatFileSize(info.fileSize)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                info.warnings.forEach { warning ->
                    Text(
                        text = warning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove photo",
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    if (bytes < 1024 * 1024) return "${bytes / 1024} KB"
    return String.format("%.1f MB", bytes / (1024.0 * 1024.0))
}
