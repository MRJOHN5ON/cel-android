package com.cel.bg.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.cel.bg.ui.theme.CelRadius
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun CompareSlider(
    before: ImageBitmap,
    after: ImageBitmap,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    Box(modifier = modifier.clip(RoundedCornerShape(CelRadius.image))) {
        CheckerboardBackground(modifier = Modifier.matchParentSize())
        BoxWithConstraintsContent(
            before = before,
            after = after,
            accent = accent,
        )
        Text(
            text = "Before",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
        )
        Text(
            text = "After",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
        )
    }
}

@Composable
private fun BoxWithConstraintsContent(
    before: ImageBitmap,
    after: ImageBitmap,
    accent: Color,
) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val containerW = constraints.maxWidth.toFloat()
        var sliderFraction by remember(containerW) { mutableFloatStateOf(0.5f) }
        val density = LocalDensity.current
        val handleRadiusPx = with(density) { 18.dp.toPx() }
        val lineWidthPx = with(density) { 2.5.dp.toPx() }
        val handleRingPx = with(density) { 3.dp.toPx() }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(containerW) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        sliderFraction = (change.position.x / containerW).coerceIn(0f, 1f)
                    }
                },
        ) {
            val bw = before.width.toFloat()
            val bh = before.height.toFloat()
            val scale = min(size.width / bw, size.height / bh)
            val dstW = bw * scale
            val dstH = bh * scale
            val left = (size.width - dstW) / 2f
            val top = (size.height - dstH) / 2f
            val dstSize = IntSize(dstW.roundToInt(), dstH.roundToInt())
            val dstTopLeft = IntOffset(left.roundToInt(), top.roundToInt())
            val splitX = left + dstW * sliderFraction

            drawImage(image = after, dstOffset = dstTopLeft, dstSize = dstSize)

            clipRect(left = left, top = top, right = splitX, bottom = top + dstH) {
                drawImage(image = before, dstOffset = dstTopLeft, dstSize = dstSize)
            }

            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(splitX, top),
                end = Offset(splitX, top + dstH),
                strokeWidth = lineWidthPx,
            )
            drawLine(
                color = accent,
                start = Offset(splitX, top),
                end = Offset(splitX, top + dstH),
                strokeWidth = lineWidthPx * 0.6f,
            )
            drawCircle(color = Color.White, radius = handleRadiusPx + handleRingPx, center = Offset(splitX, top + dstH / 2f))
            drawCircle(color = accent, radius = handleRadiusPx, center = Offset(splitX, top + dstH / 2f))
            drawCircle(color = Color.White, radius = handleRadiusPx * 0.35f, center = Offset(splitX, top + dstH / 2f))
        }
    }
}
