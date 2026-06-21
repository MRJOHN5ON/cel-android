package com.cel.bg.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cel.bg.R
import com.cel.bg.ml.RembgModel
import com.cel.bg.ui.SettingsViewModel
import com.cel.bg.ui.components.CelHeroGlow
import com.cel.bg.ui.components.CelPrimaryButton
import com.cel.bg.ui.components.CelSecondaryButton
import com.cel.bg.ui.components.CelSurfaceCard
import com.cel.bg.ui.theme.CelColors
import com.cel.bg.ui.theme.CelRadius
import com.cel.bg.ui.theme.CelSpacing
import com.cel.bg.ui.theme.CelTypography

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val defaultReady = viewModel.isModelReady(RembgModel.DEFAULT)
    val allReady = RembgModel.onboardingOrder.all { viewModel.isModelReady(it) }

    LaunchedEffect(Unit) {
        viewModel.downloadAllModels()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        CelHeroGlow(modifier = Modifier.align(Alignment.TopCenter))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(CelSpacing.xxxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(CelRadius.md))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                CelColors.PurpleTint,
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_cel_logo),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(36.dp),
                )
            }
            Spacer(modifier = Modifier.height(CelSpacing.xxl))
            Text(
                text = "Welcome to Cel",
                style = CelTypography.HeroTitle,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(CelSpacing.md))
            Text(
                text = "Remove backgrounds in one tap. Private, fast, and free.",
                style = CelTypography.HeroSubtitle,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(CelSpacing.xxxl))

            CelSurfaceCard(elevated = true) {
                Text(
                    text = if (defaultReady && !allReady) {
                        "Default model ready. Other models will finish downloading in the background."
                    } else {
                        "Downloading models (~570 MB total). Keep the app open on Wi‑Fi."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                downloadState.cellularSuggestion?.let { suggestion ->
                    Spacer(modifier = Modifier.height(CelSpacing.sm))
                    Text(
                        text = suggestion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(modifier = Modifier.height(CelSpacing.xl))

                if (downloadState.isDownloading) {
                    LinearProgressIndicator(
                        progress = { downloadState.progressFraction.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(980.dp)),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(CelSpacing.md))
                    downloadState.statusMessage?.let { msg ->
                        Text(msg, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                    }
                    downloadState.model?.let {
                        if (downloadState.totalBytes > 0) {
                            Spacer(modifier = Modifier.height(CelSpacing.xs))
                            Text(
                                "${downloadState.bytesDownloaded / 1_000_000} / ${downloadState.totalBytes / 1_000_000} MB",
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (downloadState.modelsTotal > 0) {
                        Spacer(modifier = Modifier.height(CelSpacing.xs))
                        Text(
                            "Model ${downloadState.modelsCompleted + 1} of ${downloadState.modelsTotal}",
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else if (allReady) {
                    Text(
                        "All models ready",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else if (downloadState.statusMessage != null) {
                    Text(
                        downloadState.statusMessage ?: "",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                if (defaultReady || allReady) {
                    Spacer(modifier = Modifier.height(CelSpacing.lg))
                    CelPrimaryButton(text = "Get started", onClick = onComplete)
                } else if (downloadState.error != null) {
                    Spacer(modifier = Modifier.height(CelSpacing.lg))
                    Text(
                        downloadState.error ?: "Download failed",
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(CelSpacing.md))
                    CelSecondaryButton(text = "Retry", onClick = { viewModel.downloadAllModels() })
                }
            }
        }
    }
}
