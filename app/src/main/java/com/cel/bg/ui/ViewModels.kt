package com.cel.bg.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cel.bg.data.CelSettings
import com.cel.bg.data.ModelDownloadManager
import com.cel.bg.data.ModelRepository
import com.cel.bg.data.SettingsRepository
import com.cel.bg.domain.ExportFormat
import com.cel.bg.domain.ProcessProgress
import com.cel.bg.domain.ProcessResult
import com.cel.bg.domain.SourceInfo
import com.cel.bg.domain.ThemeMode
import com.cel.bg.ml.OnnxSessionManager
import com.cel.bg.ml.RembgModel
import com.cel.bg.processing.BackgroundRemovalService
import com.cel.bg.processing.ProcessingJobStore
import com.cel.bg.processing.ProcessingNotificationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditorUiState(
    val imageBytes: ByteArray? = null,
    val displayName: String = "image",
    val sourceInfo: SourceInfo? = null,
    val selectedModel: RembgModel = RembgModel.DEFAULT,
    val trim: Boolean = false,
    val tightenEdges: Boolean = false,
    val featherEdges: Boolean = false,
    val isProcessing: Boolean = false,
    val progress: ProcessProgress? = null,
    val result: ProcessResult? = null,
    val error: String? = null,
    val showModelPicker: Boolean = false,
    val exportFormat: ExportFormat = ExportFormat.PNG,
    val jpgBackgroundColor: Int = android.graphics.Color.WHITE,
)

@HiltViewModel
class EditorViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val backgroundRemover: com.cel.bg.ml.BackgroundRemover,
    private val settingsRepository: SettingsRepository,
    private val modelRepository: ModelRepository,
    private val sessionManager: OnnxSessionManager,
    private val jobStore: ProcessingJobStore,
    private val notifications: ProcessingNotificationHelper,
) : ViewModel() {

    val settings: StateFlow<CelSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CelSettings(),
    )

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { celSettings ->
                _uiState.update { it.copy(selectedModel = celSettings.defaultModel) }
            }
        }
        viewModelScope.launch {
            jobStore.state.collect { jobState ->
                when (jobState) {
                    ProcessingJobStore.JobState.Idle -> Unit
                    is ProcessingJobStore.JobState.Running -> {
                        _uiState.update {
                            it.copy(
                                isProcessing = true,
                                progress = jobState.progress,
                                error = null,
                            )
                        }
                    }
                    is ProcessingJobStore.JobState.Succeeded -> {
                        applyLoadedResult(jobState.sessionId)
                    }
                    is ProcessingJobStore.JobState.Failed -> {
                        _uiState.update {
                            it.copy(
                                isProcessing = false,
                                progress = null,
                                error = jobState.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }

    fun clearImage() {
        BackgroundRemovalService.cancel(appContext)
        jobStore.reset()
        notifications.cancelCompleteNotification()
        _uiState.value.result?.bitmap?.recycle()
        _uiState.update {
            it.copy(
                imageBytes = null,
                displayName = "image",
                sourceInfo = null,
                result = null,
                error = null,
                isProcessing = false,
                progress = null,
                featherEdges = false,
                tightenEdges = false,
            )
        }
    }

    fun setImage(bytes: ByteArray, displayName: String) {
        val info = backgroundRemover.analyzeSource(bytes)
        _uiState.update {
            it.copy(
                imageBytes = bytes,
                displayName = displayName,
                sourceInfo = info,
                result = null,
                error = null,
                selectedModel = RembgModel.DEFAULT,
                tightenEdges = true,
                featherEdges = true,
            )
        }
    }

    fun setModel(model: RembgModel) {
        _uiState.update { it.copy(selectedModel = model, showModelPicker = false) }
    }

    fun setTrim(enabled: Boolean) = _uiState.update { it.copy(trim = enabled) }
    fun setTightenEdges(enabled: Boolean) = _uiState.update { it.copy(tightenEdges = enabled) }
    fun setFeatherEdges(enabled: Boolean) = _uiState.update { it.copy(featherEdges = enabled) }
    fun setExportFormat(format: ExportFormat) = _uiState.update { it.copy(exportFormat = format) }
    fun setJpgBackgroundColor(color: Int) = _uiState.update { it.copy(jpgBackgroundColor = color) }
    fun showModelPicker(show: Boolean) = _uiState.update { it.copy(showModelPicker = show) }
    fun isModelReady(model: RembgModel): Boolean = modelRepository.isModelReady(model)

    fun process() {
        val bytes = _uiState.value.imageBytes ?: return
        val state = _uiState.value
        val sourceInfo = state.sourceInfo ?: return
        _uiState.value.result?.bitmap?.recycle()
        _uiState.update {
            it.copy(
                isProcessing = true,
                progress = ProcessProgress(5, "Preparing…"),
                error = null,
                result = null,
            )
        }
        val sessionId = jobStore.beginSession(
            inputBytes = bytes,
            displayName = state.displayName,
            sourceInfo = sourceInfo,
            modelId = state.selectedModel.id,
            trim = state.trim,
            tightenEdges = state.tightenEdges,
            featherEdges = state.featherEdges,
        )
        BackgroundRemovalService.start(
            context = appContext,
            sessionId = sessionId,
            modelId = state.selectedModel.id,
            trim = state.trim,
            tightenEdges = state.tightenEdges,
            featherEdges = state.featherEdges,
        )
    }

    fun rerunWithModel(model: RembgModel, onNavigateProcessing: () -> Unit) {
        setModel(model)
        onNavigateProcessing()
        process()
    }

    fun cancelProcessing() {
        BackgroundRemovalService.cancel(appContext)
        jobStore.reset()
        notifications.cancelCompleteNotification()
        _uiState.update { it.copy(isProcessing = false, progress = null) }
    }

    fun ensureResultLoaded() {
        if (_uiState.value.result != null) return
        applyLoadedResult((jobStore.state.value as? ProcessingJobStore.JobState.Succeeded)?.sessionId)
    }

    fun dismissCompleteNotification() {
        notifications.cancelCompleteNotification()
    }

    fun clearResult() {
        _uiState.value.result?.bitmap?.recycle()
        _uiState.update { it.copy(result = null) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { settingsRepository.setOnboardingComplete(true) }
    }

    override fun onCleared() {
        val running = jobStore.state.value is ProcessingJobStore.JobState.Running
        if (!running) {
            sessionManager.closeAll()
        }
        super.onCleared()
    }

    private fun applyLoadedResult(sessionId: String?) {
        val active = jobStore.currentSession()
        if (sessionId != null && active?.id != sessionId) return
        val result = jobStore.loadResultIfNeeded() ?: return
        _uiState.update {
            it.copy(
                isProcessing = false,
                result = result,
                progress = ProcessProgress(100, "Done"),
                error = null,
            )
        }
    }
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val modelRepository: ModelRepository,
    private val modelDownloadManager: ModelDownloadManager,
    private val sessionManager: OnnxSessionManager,
) : ViewModel() {

    val settings: StateFlow<CelSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CelSettings(),
    )
    val downloadState = modelDownloadManager.state

    private var downloadAllJob: Job? = null

    fun setDefaultModel(model: RembgModel) {
        viewModelScope.launch { settingsRepository.setDefaultModel(model) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setWifiOnlyDownloads(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setWifiOnlyDownloads(enabled) }
    }

    fun isModelReady(model: RembgModel): Boolean = modelRepository.isModelReady(model)
    fun modelSizeBytes(model: RembgModel): Long = modelRepository.getCachedSizeBytes(model)

    fun downloadModel(model: RembgModel) {
        viewModelScope.launch {
            modelDownloadManager.downloadModel(model, settings.value.wifiOnlyDownloads)
        }
    }

    fun downloadAllModels() {
        if (downloadAllJob?.isActive == true) return
        val pending = RembgModel.onboardingOrder.count { !modelRepository.isModelReady(it) }
        modelDownloadManager.markBatchStarting(pending)
        downloadAllJob = viewModelScope.launch {
            modelDownloadManager.downloadAllModels(settings.value.wifiOnlyDownloads)
        }
    }

    fun deleteModel(model: RembgModel) {
        sessionManager.closeSession(model)
        modelRepository.deleteModel(model)
    }

    fun clearModelCache() {
        sessionManager.closeAll()
        modelRepository.clearAllModels()
    }
}
