package com.cel.bg.domain

import android.graphics.Bitmap
import com.cel.bg.ml.RembgModel

data class SourceInfo(
    val width: Int,
    val height: Int,
    val format: String,
    val fileSize: Long,
    val warnings: List<String> = emptyList(),
)

data class ProcessProgress(
    val percent: Int,
    val message: String,
)

data class ProcessResult(
    val bitmap: Bitmap,
    val sourceInfo: SourceInfo,
    val model: RembgModel,
    val warnings: List<String>,
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class ExportFormat {
    PNG,
    JPG,
}
