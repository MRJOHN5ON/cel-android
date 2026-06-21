package com.cel.bg.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.cel.bg.R
import com.cel.bg.ui.components.CelSubScreenHeader
import com.cel.bg.ui.components.CelSurfaceCard
import com.cel.bg.ui.theme.CelColors
import com.cel.bg.ui.theme.CelTypography

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            CelSubScreenHeader(title = "About", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            ) {
                CelSurfaceCard {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        CelColors.PurpleTint,
                                    ),
                                ),
                            ),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_cel_logo),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Cel", style = CelTypography.HeroTitle)
                    Text("Version 1.5.3", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Remove image backgrounds on your device. No account, no credits.",
                        style = CelTypography.HeroSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Also available for macOS: github.com/MRJOHN5ON/cel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                CelSurfaceCard {
                    Text("Third-party notices", style = CelTypography.ButtonLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    LicenseSection(
                        title = "rembg",
                        body = "MIT License — background removal engine and ONNX model distribution.",
                    )
                    LicenseSection(
                        title = "BiRefNet Lite",
                        body = "Apache 2.0 — high-quality segmentation model by Zheng et al.",
                    )
                    LicenseSection(
                        title = "ISNet General",
                        body = "Apache 2.0 — segmentation model by Xuebin Qin et al.",
                    )
                    LicenseSection(
                        title = "U²-Net Human",
                        body = "Apache 2.0 — human portrait segmentation model.",
                    )
                    LicenseSection(
                        title = "ONNX Runtime",
                        body = "Microsoft ONNX Runtime — MIT License.",
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Images you process remain yours. Cel does not claim any rights to your photos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LicenseSection(title: String, body: String) {
    Spacer(modifier = Modifier.height(12.dp))
    Text(title, style = CelTypography.ButtonLarge)
    Text(
        body,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
