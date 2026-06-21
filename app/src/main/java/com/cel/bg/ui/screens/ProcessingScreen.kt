package com.cel.bg.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cel.bg.ui.EditorViewModel
import com.cel.bg.ui.components.CelProcessingLogo
import com.cel.bg.ui.components.CelProcessingRing
import com.cel.bg.ui.components.CelSecondaryButton
import com.cel.bg.ui.components.CelSubScreenHeader
import com.cel.bg.ui.components.CelSurfaceCard
import com.cel.bg.ui.theme.CelSpacing
import com.cel.bg.ui.theme.CelTypography

@Composable
fun ProcessingScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            CelSubScreenHeader(
                title = "Processing",
                onBack = onBack,
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = CelSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CelSurfaceCard(elevated = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(CelSpacing.sm),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CelProcessingRing()
                            CelProcessingLogo()
                        }
                        Spacer(modifier = Modifier.height(CelSpacing.xxl))
                        Text(
                            text = uiState.progress?.message ?: "Starting…",
                            style = CelTypography.ButtonLarge,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(CelSpacing.sm))
                        Text(
                            text = "You can leave Cel — we'll notify you when it's done.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(CelSpacing.lg))
                        LinearProgressIndicator(
                            progress = {
                                val pct = uiState.progress?.percent ?: 5
                                (pct.coerceIn(0, 100) / 100f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(980.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primaryContainer,
                        )
                        uiState.error?.let { error ->
                            Spacer(modifier = Modifier.height(CelSpacing.xl))
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Spacer(modifier = Modifier.height(CelSpacing.lg))
                            CelSecondaryButton(text = "Go back", onClick = {
                                viewModel.clearError()
                                onBack()
                            })
                        }
                    }
                }
            }
        }
    }
}
