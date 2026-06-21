package com.cel.bg.domain

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.cel.bg.ml.BackgroundRemover
import com.cel.bg.ml.RembgModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

class ExportImageUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun saveToGallery(
        bitmap: Bitmap,
        originalName: String,
        format: ExportFormat = ExportFormat.PNG,
        backgroundColor: Int = Color.WHITE,
    ): Result<Uri> = runCatching {
        val (displayName, mimeType, bytes) = encode(bitmap, originalName, format, backgroundColor)
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: throw IllegalStateException("Could not create MediaStore entry")
        resolver.openOutputStream(uri)?.use { out -> out.write(bytes) }
            ?: throw IllegalStateException("Could not open output stream")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            contentValues.clear()
            contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)
        }
        uri
    }

    fun createShareIntent(
        bitmap: Bitmap,
        originalName: String,
        format: ExportFormat = ExportFormat.PNG,
        backgroundColor: Int = Color.WHITE,
    ): Intent {
        val (fileName, mimeType, bytes) = encode(bitmap, originalName, format, backgroundColor)
        val cacheDir = File(context.cacheDir, "shared").also { it.mkdirs() }
        val file = File(cacheDir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun bitmapToJpgBytes(bitmap: Bitmap, backgroundColor: Int = Color.WHITE, quality: Int = 90): ByteArray {
        val flat = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(flat)
        canvas.drawColor(backgroundColor)
        canvas.drawBitmap(bitmap, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        val out = ByteArrayOutputStream()
        flat.compress(Bitmap.CompressFormat.JPEG, quality, out)
        flat.recycle()
        return out.toByteArray()
    }

    private fun encode(
        bitmap: Bitmap,
        originalName: String,
        format: ExportFormat,
        backgroundColor: Int,
    ): Triple<String, String, ByteArray> = when (format) {
        ExportFormat.PNG -> Triple(buildExportName(originalName, "png"), "image/png", bitmapToPngBytes(bitmap))
        ExportFormat.JPG -> Triple(buildExportName(originalName, "jpg"), "image/jpeg", bitmapToJpgBytes(bitmap, backgroundColor))
    }

    private fun bitmapToPngBytes(bitmap: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    private fun buildExportName(originalName: String, extension: String): String {
        val base = originalName.substringBeforeLast('.').ifBlank { "image" }
        return "${base}_BGREMOVED.$extension"
    }
}

class ProcessImageUseCase @Inject constructor(
    private val backgroundRemover: BackgroundRemover,
) {
    suspend operator fun invoke(
        imageBytes: ByteArray,
        model: RembgModel,
        trim: Boolean = false,
        tightenEdges: Boolean = false,
        featherEdges: Boolean = false,
        onProgress: suspend (ProcessProgress) -> Unit = {},
    ): ProcessResult = backgroundRemover.removeBackground(
        imageBytes = imageBytes,
        model = model,
        trim = trim,
        tightenEdges = tightenEdges,
        featherEdges = featherEdges,
        onProgress = onProgress,
    )
}
