package com.cel.bg.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.cel.bg.ml.RembgModel
import com.cel.bg.ui.theme.CelRadius
import com.cel.bg.ui.theme.CelSpacing
import com.cel.bg.ui.theme.CelTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelPickerSheet(
    visible: Boolean,
    selected: RembgModel,
    readyModels: Set<RembgModel>,
    onDismiss: () -> Unit,
    onSelect: (RembgModel) -> Unit,
    onDownload: (RembgModel) -> Unit,
) {
    if (!visible) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = CelRadius.card, topEnd = CelRadius.card),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CelSpacing.xl)
                .padding(bottom = CelSpacing.xxxl),
        ) {
            Text(
                text = "Choose model",
                style = CelTypography.ButtonLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(CelSpacing.sm))
            Text(
                text = "Re-run background removal with a different model.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(CelSpacing.lg))
            RembgModel.entries.forEach { model ->
                val ready = model in readyModels
                CelModelOptionCard(
                    title = model.displayName,
                    description = if (ready) {
                        model.description
                    } else {
                        "${model.description} · Tap to download"
                    },
                    selected = selected == model,
                    recommended = model.isRecommended,
                    onSelect = {
                        if (ready) onSelect(model) else onDownload(model)
                    },
                )
            }
            Spacer(modifier = Modifier.height(CelSpacing.lg))
            CelSecondaryButton(text = "Cancel", onClick = onDismiss)
        }
    }
}
