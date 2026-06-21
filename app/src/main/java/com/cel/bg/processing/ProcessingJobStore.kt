package com.cel.bg.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.cel.bg.domain.ProcessProgress
import com.cel.bg.domain.ProcessResult
import com.cel.bg.domain.SourceInfo
import com.cel.bg.ml.RembgModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class ProcessingJobStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    data class Session(
        val id: String,
        val inputPath: String,
        val displayName: String,
        val sourceInfo: SourceInfo,
        val modelId: String,
        val trim: Boolean,
        val tightenEdges: Boolean,
        val featherEdges: Boolean,
        var resultPath: String? = null,
        var warnings: List<String> = emptyList(),
    )

    sealed interface JobState {
        data object Idle : JobState
        data class Running(val progress: ProcessProgress) : JobState
        data class Succeeded(val sessionId: String) : JobState
        data class Failed(val message: String) : JobState
    }

    private val _state = MutableStateFlow<JobState>(JobState.Idle)
    val state: StateFlow<JobState> = _state.asStateFlow()

    private var session: Session? = null
    private var cachedResult: ProcessResult? = null

    fun beginSession(
        inputBytes: ByteArray,
        displayName: String,
        sourceInfo: SourceInfo,
        modelId: String,
        trim: Boolean,
        tightenEdges: Boolean,
        featherEdges: Boolean,
    ): String {
        clearCachedResult()
        val dir = processingDir()
        dir.listFiles()?.forEach { it.delete() }

        val id = UUID.randomUUID().toString()
        val inputFile = File(dir, "$id-input.bin")
        inputFile.writeBytes(inputBytes)
        session = Session(
            id = id,
            inputPath = inputFile.absolutePath,
            displayName = displayName,
            sourceInfo = sourceInfo,
            modelId = modelId,
            trim = trim,
            tightenEdges = tightenEdges,
            featherEdges = featherEdges,
        )
        _state.value = JobState.Running(ProcessProgress(5, "Preparing…"))
        return id
    }

    fun currentSession(): Session? = session

    fun readInputBytes(): ByteArray {
        val path = session?.inputPath ?: error("No active processing session")
        return File(path).readBytes()
    }

    fun updateProgress(progress: ProcessProgress) {
        if (_state.value is JobState.Running) {
            _state.value = JobState.Running(progress)
        }
    }

    fun markSuccess(result: ProcessResult) {
        val active = session ?: return
        val resultFile = File(processingDir(), "${active.id}-result.png")
        FileOutputStream(resultFile).use { out ->
            result.bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        active.resultPath = resultFile.absolutePath
        active.warnings = result.warnings
        cachedResult = result
        _state.value = JobState.Succeeded(active.id)
    }

    fun markFailure(message: String) {
        _state.value = JobState.Failed(message)
    }

    fun getCachedResult(): ProcessResult? = cachedResult

    fun loadResultIfNeeded(): ProcessResult? {
        cachedResult?.let { return it }
        val active = session ?: return null
        val path = active.resultPath ?: return null
        val bitmap = BitmapFactory.decodeFile(path) ?: return null
        val model = RembgModel.fromId(active.modelId)
        val loaded = ProcessResult(
            bitmap = bitmap,
            sourceInfo = active.sourceInfo,
            model = model,
            warnings = active.warnings,
        )
        cachedResult = loaded
        return loaded
    }

    fun reset(deleteFiles: Boolean = true) {
        clearCachedResult()
        if (deleteFiles) {
            processingDir().listFiles()?.forEach { it.delete() }
        }
        session = null
        _state.value = JobState.Idle
    }

    private fun clearCachedResult() {
        cachedResult?.bitmap?.recycle()
        cachedResult = null
    }

    private fun processingDir(): File = File(context.cacheDir, "processing").apply { mkdirs() }
}
