package com.cel.bg.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cel.bg.ui.theme.CelRadius
import com.cel.bg.ui.theme.CelSpacing
import com.cel.bg.ui.theme.CelTypography

@Composable
fun <T> CelSegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CelRadius.pill))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(CelRadius.pill))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f),
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(option)
                    }
                    .padding(vertical = CelSpacing.sm),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = CelTypography.ButtonLarge,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

enum class ResultViewMode { Result, Compare }

enum class ExportViewMode { Png, Jpg }

enum class ThemeViewMode { Light, Dark, System }

fun ThemeViewMode.toDomain(): com.cel.bg.domain.ThemeMode = when (this) {
    ThemeViewMode.Light -> com.cel.bg.domain.ThemeMode.LIGHT
    ThemeViewMode.Dark -> com.cel.bg.domain.ThemeMode.DARK
    ThemeViewMode.System -> com.cel.bg.domain.ThemeMode.SYSTEM
}

fun com.cel.bg.domain.ThemeMode.toView(): ThemeViewMode = when (this) {
    com.cel.bg.domain.ThemeMode.LIGHT -> ThemeViewMode.Light
    com.cel.bg.domain.ThemeMode.DARK -> ThemeViewMode.Dark
    com.cel.bg.domain.ThemeMode.SYSTEM -> ThemeViewMode.System
}
