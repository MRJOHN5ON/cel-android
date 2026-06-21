package com.cel.bg.data

import android.content.Context
import com.cel.bg.ml.RembgModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ModelRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val modelsDir: File
        get() = File(context.filesDir, "models").also { it.mkdirs() }

    fun getModelFile(model: RembgModel): File = File(modelsDir, model.fileName)

    fun isModelReady(model: RembgModel): Boolean {
        val file = getModelFile(model)
        return file.exists() && file.length() >= model.minBytes
    }

    fun getCachedSizeBytes(model: RembgModel): Long =
        getModelFile(model).takeIf { it.exists() }?.length() ?: 0L

    fun deleteModel(model: RembgModel): Boolean {
        val file = getModelFile(model)
        return file.exists() && file.delete()
    }

    fun clearAllModels() {
        modelsDir.listFiles()?.forEach { it.delete() }
    }

    fun listReadyModels(): List<RembgModel> =
        RembgModel.entries.filter { isModelReady(it) }
}
