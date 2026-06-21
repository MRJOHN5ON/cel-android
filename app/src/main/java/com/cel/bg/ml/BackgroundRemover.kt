package com.cel.bg.ml

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.cel.bg.domain.ProcessProgress
import com.cel.bg.domain.ProcessResult
import com.cel.bg.domain.SourceInfo
import com.cel.bg.util.BitmapUtils
import com.cel.bg.util.ImageOrientation
import java.nio.FloatBuffer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

@Singleton
class BackgroundRemover @Inject constructor(
    private val sessionManager: OnnxSessionManager,
) {
    private val ortEnv = OrtEnvironment.getEnvironment()

    suspend fun removeBackground(
        imageBytes: ByteArray,
        model: RembgModel,
        trim: Boolean = false,
        tightenEdges: Boolean = false,
        featherEdges: Boolean = false,
        onProgress: suspend (ProcessProgress) -> Unit = {},
    ): ProcessResult = withContext(Dispatchers.Default) {
        ensureActive()
        val sourceInfo = analyzeSource(imageBytes)
        val warnings = sourceInfo.warnings.toMutableList()
        val pixels = sourceInfo.width.toLong() * sourceInfo.height

        if (pixels > LARGE_IMAGE_PIXELS) {
            warnings += "Large image — keep the app open. This may take a minute."
        }

        onProgress(ProcessProgress(10, "Loading model…"))
        ensureActive()
        val session = loadSession(model)
        val inputName = session.inputNames.iterator().next()

        onProgress(ProcessProgress(25, "Preparing image…"))
        ensureActive()
        val inferenceBitmap = decodeForInference(imageBytes, model)

        try {
            onProgress(ProcessProgress(40, "Removing background…"))
            ensureActive()

            var maskedSmall = runInference(session, inputName, inferenceBitmap, model, onProgress)

            onProgress(ProcessProgress(88, "Building full resolution…"))
            ensureActive()

            var resultBitmap = mergeToFullResolution(imageBytes, sourceInfo, maskedSmall)
            if (maskedSmall !== resultBitmap) {
                maskedSmall.recycle()
            }

            resultBitmap = applyEdgePostProcessing(resultBitmap, tightenEdges, featherEdges, trim)

            onProgress(ProcessProgress(100, "Done"))
            ProcessResult(resultBitmap, sourceInfo, model, warnings)
        } catch (e: Exception) {
            sessionManager.closeSession(model)
            if (isDelegateFailure(e)) {
                val retrySession = sessionManager.recreateSession(model)
                val retryInput = retrySession.inputNames.iterator().next()
                try {
                    var maskedSmall = runInference(retrySession, retryInput, inferenceBitmap, model, onProgress)
                    onProgress(ProcessProgress(88, "Building full resolution…"))
                    var resultBitmap = mergeToFullResolution(imageBytes, sourceInfo, maskedSmall)
                    if (maskedSmall !== resultBitmap) maskedSmall.recycle()
                    resultBitmap = applyEdgePostProcessing(resultBitmap, tightenEdges, featherEdges, trim)
                    onProgress(ProcessProgress(100, "Done"))
                    return@withContext ProcessResult(resultBitmap, sourceInfo, model, warnings)
                } catch (retryError: Exception) {
                    throw friendlyProcessingError(model, retryError)
                }
            }
            throw friendlyProcessingError(model, e)
        } catch (e: OutOfMemoryError) {
            sessionManager.closeAll()
            throw IllegalStateException(
                "Not enough memory for this image with ${model.displayName}. " +
                    "Try a smaller photo or a different model.",
                e,
            )
        } finally {
            inferenceBitmap.recycle()
        }
    }

    private fun applyEdgePostProcessing(
        bitmap: Bitmap,
        tightenEdges: Boolean,
        featherEdges: Boolean,
        trim: Boolean,
    ): Bitmap {
        var resultBitmap = bitmap
        if (tightenEdges) {
            val tightened = MaskPostprocessor.tightenEdges(resultBitmap)
            if (tightened !== resultBitmap) {
                resultBitmap.recycle()
                resultBitmap = tightened
            }
        }
        if (featherEdges) {
            val feathered = MaskPostprocessor.featherEdges(resultBitmap)
            if (feathered !== resultBitmap) {
                resultBitmap.recycle()
                resultBitmap = feathered
            }
        }
        if (trim) {
            val trimmed = MaskPostprocessor.trimTransparent(resultBitmap)
            if (trimmed != resultBitmap) {
                resultBitmap.recycle()
                resultBitmap = trimmed
            }
        }
        return resultBitmap
    }

    private fun loadSession(model: RembgModel): ai.onnxruntime.OrtSession {
        return try {
            sessionManager.getSession(model)
        } catch (e: Throwable) {
            throw IllegalStateException(
                "Could not load ${model.displayName}. Try re-downloading the model in Settings.",
                e,
            )
        }
    }

    private fun decodeForInference(imageBytes: ByteArray, model: RembgModel): Bitmap {
        val target = max(model.inputWidth, model.inputHeight)
        val decoded = ImageOrientation.decodeOrientedBitmap(imageBytes, target)
        val fitted = BitmapUtils.scaleToFit(decoded, model.inputWidth, model.inputHeight)
        if (fitted !== decoded) decoded.recycle()
        return fitted
    }

    private fun mergeToFullResolution(
        imageBytes: ByteArray,
        sourceInfo: SourceInfo,
        maskedSmall: Bitmap,
    ): Bitmap {
        if (maskedSmall.width == sourceInfo.width && maskedSmall.height == sourceInfo.height) {
            return maskedSmall
        }
        val sourceBitmap = ImageOrientation.decodeOrientedBitmap(imageBytes)
        try {
            val upscaledAlpha = Bitmap.createScaledBitmap(
                maskedSmall,
                sourceBitmap.width,
                sourceBitmap.height,
                true,
            )
            return applyFullResolutionColors(sourceBitmap, upscaledAlpha).also { upscaledAlpha.recycle() }
        } finally {
            sourceBitmap.recycle()
        }
    }

    private suspend fun runInference(
        session: ai.onnxruntime.OrtSession,
        inputName: String,
        bitmap: Bitmap,
        model: RembgModel,
        onProgress: suspend (ProcessProgress) -> Unit,
    ): Bitmap {
        onProgress(ProcessProgress(45, "Running model…"))
        val tensorData = ImagePreprocessor.prepareInput(bitmap, model)
        val inputShape = longArrayOf(1, 3, model.inputHeight.toLong(), model.inputWidth.toLong())

        val (mask, maskW, maskH) = OnnxTensor.createTensor(ortEnv, FloatBuffer.wrap(tensorData), inputShape)
            .use { inputTensor ->
                session.run(mapOf(inputName to inputTensor)).use { results ->
                    MaskPostprocessor.parseMaskFromValue(results[0])
                }
            }

        sessionManager.closeSession(model)
        onProgress(ProcessProgress(72, "Finishing up…"))
        return MaskPostprocessor.applyMask(bitmap, mask, maskW, maskH, model.needsSigmoidOutput)
    }

    private fun isDelegateFailure(error: Throwable): Boolean {
        val message = generateSequence(error) { it.cause }
            .joinToString(" ") { it.message.orEmpty() }
            .lowercase()
        return message.contains("aneuralnetworks") ||
            message.contains("nnapi") ||
            message.contains("ort_fail")
    }

    private fun friendlyProcessingError(model: RembgModel, error: Throwable): IllegalStateException {
        val detail = error.message?.take(120)
        return IllegalStateException(
            "Couldn't process this photo with ${model.displayName}. " +
                "Try another model in Settings, or a smaller image." +
                (detail?.let { " ($it)" } ?: ""),
            error,
        )
    }

    private fun applyFullResolutionColors(source: Bitmap, alphaSource: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val stripeRows = 256
        val rgb = IntArray(w * stripeRows)
        val alpha = IntArray(w * stripeRows)

        var y = 0
        while (y < h) {
            val rows = min(stripeRows, h - y)
            val count = w * rows
            source.getPixels(rgb, 0, w, 0, y, w, rows)
            alphaSource.getPixels(alpha, 0, w, 0, y, w, rows)
            for (i in 0 until count) {
                rgb[i] = (rgb[i] and 0x00FFFFFF) or (alpha[i] and 0xFF000000.toInt())
            }
            output.setPixels(rgb, 0, w, 0, y, w, rows)
            y += rows
        }
        return output
    }

    fun analyzeSource(imageBytes: ByteArray): SourceInfo {
        val (width, height) = ImageOrientation.orientedDimensions(imageBytes)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, options)
        val warnings = mutableListOf<String>()
        if (imageBytes.size < LOW_RES_FILE_SIZE_BYTES) {
            warnings += "This image is low resolution — use the original file for best results."
        }
        if (width < LOW_RES_DIMENSION_PX || height < LOW_RES_DIMENSION_PX) {
            warnings += "Image dimensions (${width}×${height}) are below ${LOW_RES_DIMENSION_PX}px — use the original file for best results."
        }
        return SourceInfo(
            width = width,
            height = height,
            format = options.outMimeType ?: "unknown",
            fileSize = imageBytes.size.toLong(),
            warnings = warnings,
        )
    }

    companion object {
        private const val LOW_RES_FILE_SIZE_BYTES = 100 * 1024
        private const val LOW_RES_DIMENSION_PX = 1000
        private const val LARGE_IMAGE_PIXELS = 2_500_000L
    }
}
