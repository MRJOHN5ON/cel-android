package com.cel.bg.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cel.bg.domain.ExportFormat
import com.cel.bg.domain.ExportImageUseCase
import com.cel.bg.ml.RembgModel
import com.cel.bg.ui.EditorViewModel
import com.cel.bg.ui.components.CelPrimaryButton
import com.cel.bg.ui.components.CelSecondaryButton
import com.cel.bg.ui.components.CelSegmentedControl
import com.cel.bg.ui.components.CelSubScreenHeader
import com.cel.bg.ui.components.CheckerboardBackground
import com.cel.bg.ui.components.CompareSlider
import com.cel.bg.ui.components.ExportViewMode
import com.cel.bg.ui.components.ModelPickerSheet
import com.cel.bg.ui.components.ResultViewMode
import com.cel.bg.ui.theme.CelRadius
import com.cel.bg.ui.theme.CelSpacing
import com.cel.bg.ui.theme.LocalCelSnackbar
import com.cel.bg.util.BitmapUtils
import kotlinx.coroutines.launch

@Composable
fun ResultScreen(
    viewModel: EditorViewModel,
    exportImageUseCase: ExportImageUseCase,
    onBack: () -> Unit,
    onNavigateProcessing: () -> Unit,
    onNavigateDownload: (String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val result = uiState.result
    val context = LocalContext.current
    val snackbarHostState = LocalCelSnackbar.current
    val scope = rememberCoroutineScope()
    var viewMode by remember { mutableStateOf(ResultViewMode.Result) }
    var exportMode by remember { mutableStateOf(ExportViewMode.Png) }

    if (result == null) {
        Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                CelSubScreenHeader(title = "Result", onBack = onBack)
                Text("No result available.", modifier = Modifier.padding(CelSpacing.xl))
            }
        }
        return
    }

    val comparePair = remember(result.bitmap, uiState.imageBytes, result.sourceInfo) {
        val (before, after) = BitmapUtils.createComparePair(
            uiState.imageBytes,
            result.bitmap,
            result.sourceInfo.width,
            result.sourceInfo.height,
        )
        before.asImageBitmap() to after.asImageBitmap()
    }

    ModelPickerSheet(
        visible = uiState.showModelPicker,
        selected = uiState.selectedModel,
        readyModels = remember(uiState) {
            RembgModel.entries.filter { viewModel.isModelReady(it) }.toSet()
        },
        onDismiss = { viewModel.showModelPicker(false) },
        onSelect = { model ->
            viewModel.showModelPicker(false)
            viewModel.rerunWithModel(model, onNavigateProcessing)
        },
        onDownload = { model ->
            viewModel.showModelPicker(false)
            onNavigateDownload(model.id)
        },
    )

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            CelSubScreenHeader(title = "Result", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = CelSpacing.xl)
                    .padding(bottom = CelSpacing.xl),
            ) {
                CelSegmentedControl(
                    options = listOf(ResultViewMode.Result, ResultViewMode.Compare),
                    selected = viewMode,
                    onSelect = { viewMode = it },
                    label = {
                        when (it) {
                            ResultViewMode.Result -> "Result"
                            ResultViewMode.Compare -> "Compare"
                        }
                    },
                )
                Spacer(modifier = Modifier.height(CelSpacing.sm))
                CelSegmentedControl(
                    options = listOf(ExportViewMode.Png, ExportViewMode.Jpg),
                    selected = exportMode,
                    onSelect = {
                        exportMode = it
                        viewModel.setExportFormat(
                            when (it) {
                                ExportViewMode.Png -> ExportFormat.PNG
                                ExportViewMode.Jpg -> ExportFormat.JPG
                            },
                        )
                    },
                    label = {
                        when (it) {
                            ExportViewMode.Png -> "PNG"
                            ExportViewMode.Jpg -> "JPG"
                        }
                    },
                )
                Spacer(modifier = Modifier.height(CelSpacing.md))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .shadow(10.dp, RoundedCornerShape(CelRadius.image), ambientColor = Color.Black.copy(0.12f))
                        .clip(RoundedCornerShape(CelRadius.image)),
                ) {
                    if (viewMode == ResultViewMode.Compare) {
                        CompareSlider(
                            before = comparePair.first,
                            after = comparePair.second,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        CheckerboardBackground(modifier = Modifier.fillMaxSize())
                        Image(
                            bitmap = comparePair.second,
                            contentDescription = "Background removed result",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Text(
                    text = "Model: ${result.model.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = CelSpacing.sm),
                )
                result.warnings.forEach { warning ->
                    Text(
                        text = warning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CelPrimaryButton(
                        text = "Save",
                        onClick = {
                            val format = when (exportMode) {
                                ExportViewMode.Png -> ExportFormat.PNG
                                ExportViewMode.Jpg -> ExportFormat.JPG
                            }
                            exportImageUseCase.saveToGallery(
                                bitmap = result.bitmap,
                                originalName = uiState.displayName,
                                format = format,
                                backgroundColor = uiState.jpgBackgroundColor,
                            ).onSuccess {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        message = "Saved to Photos",
                                        duration = SnackbarDuration.Short,
                                    )
                                }
                            }.onFailure {
                                Toast.makeText(context, it.message ?: "Save failed", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    CelSecondaryButton(
                        text = "New pic",
                        onClick = {
                            viewModel.clearImage()
                            onBack()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(CelSpacing.sm))
                CelSecondaryButton(
                    text = "Try another model",
                    onClick = { viewModel.showModelPicker(true) },
                )
            }
        }
    }
}
