package com.cel.bg.processing

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.cel.bg.domain.ProcessImageUseCase
import com.cel.bg.ml.OnnxSessionManager
import com.cel.bg.ml.RembgModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class BackgroundRemovalService : Service() {

    @Inject lateinit var processImageUseCase: ProcessImageUseCase
    @Inject lateinit var sessionManager: OnnxSessionManager
    @Inject lateinit var jobStore: ProcessingJobStore
    @Inject lateinit var notifications: ProcessingNotificationHelper

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var processingJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                processingJob?.cancel()
                stopForeground(STOP_FOREGROUND_REMOVE)
                jobStore.reset()
                stopSelf()
            }
            ACTION_START -> {
                val sessionId = intent.getStringExtra(EXTRA_SESSION_ID) ?: return stopNotSticky()
                val modelId = intent.getStringExtra(EXTRA_MODEL_ID) ?: RembgModel.DEFAULT.id
                val trim = intent.getBooleanExtra(EXTRA_TRIM, false)
                val tighten = intent.getBooleanExtra(EXTRA_TIGHTEN, false)
                val feather = intent.getBooleanExtra(EXTRA_FEATHER, false)
                startProcessing(sessionId, modelId, trim, tighten, feather)
            }
        }
        return START_NOT_STICKY
    }

    private fun startProcessing(
        sessionId: String,
        modelId: String,
        trim: Boolean,
        tighten: Boolean,
        feather: Boolean,
    ) {
        val session = jobStore.currentSession()
        if (session == null || session.id != sessionId) {
            stopSelf()
            return
        }

        val model = RembgModel.fromId(modelId)
        val initialProgress = (jobStore.state.value as? ProcessingJobStore.JobState.Running)?.progress
            ?: com.cel.bg.domain.ProcessProgress(5, "Preparing…")

        startForeground(
            ProcessingNotificationHelper.NOTIFICATION_FOREGROUND,
            notifications.buildForegroundNotification(initialProgress),
        )

        processingJob?.cancel()
        processingJob = serviceScope.launch {
            try {
                val imageBytes = jobStore.readInputBytes()
                val result = processImageUseCase(
                    imageBytes = imageBytes,
                    model = model,
                    trim = trim,
                    tightenEdges = tighten,
                    featherEdges = feather,
                ) { progress ->
                    jobStore.updateProgress(progress)
                    val manager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
                    manager.notify(
                        ProcessingNotificationHelper.NOTIFICATION_FOREGROUND,
                        notifications.buildForegroundNotification(progress),
                    )
                }
                sessionManager.closeSession(model)
                jobStore.markSuccess(result)

                stopForeground(STOP_FOREGROUND_DETACH)
                val inForeground = ProcessLifecycleOwner.get().lifecycle.currentState
                    .isAtLeast(Lifecycle.State.STARTED)
                if (!inForeground) {
                    notifications.showCompleteNotification(session.displayName)
                }
            } catch (e: Throwable) {
                sessionManager.closeSession(model)
                val message = when {
                    e is OutOfMemoryError || e is IllegalStateException ||
                        e.message?.contains("memory", ignoreCase = true) == true ->
                        e.message ?: "Not enough memory — try BiRefNet Lite or a smaller photo."
                    else -> e.message ?: "Processing failed"
                }
                jobStore.markFailure(message)
                stopForeground(STOP_FOREGROUND_REMOVE)
            } finally {
                stopSelf()
            }
        }
    }

    override fun onDestroy() {
        processingJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun stopNotSticky(): Int {
        stopSelf()
        return START_NOT_STICKY
    }

    companion object {
        const val ACTION_START = "com.cel.bg.action.START_REMOVAL"
        const val ACTION_CANCEL = "com.cel.bg.action.CANCEL_REMOVAL"
        const val EXTRA_SESSION_ID = "session_id"
        const val EXTRA_MODEL_ID = "model_id"
        const val EXTRA_TRIM = "trim"
        const val EXTRA_TIGHTEN = "tighten"
        const val EXTRA_FEATHER = "feather"

        fun start(
            context: Context,
            sessionId: String,
            modelId: String,
            trim: Boolean,
            tightenEdges: Boolean,
            featherEdges: Boolean,
        ) {
            val intent = Intent(context, BackgroundRemovalService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SESSION_ID, sessionId)
                putExtra(EXTRA_MODEL_ID, modelId)
                putExtra(EXTRA_TRIM, trim)
                putExtra(EXTRA_TIGHTEN, tightenEdges)
                putExtra(EXTRA_FEATHER, featherEdges)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancel(context: Context) {
            val intent = Intent(context, BackgroundRemovalService::class.java).apply {
                action = ACTION_CANCEL
            }
            context.startService(intent)
        }
    }
}
