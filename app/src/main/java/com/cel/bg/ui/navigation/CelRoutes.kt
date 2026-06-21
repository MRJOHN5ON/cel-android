package com.cel.bg.ui.navigation

object CelRoutes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val MODEL_DOWNLOAD = "model_download/{modelId}"
    const val PROCESSING = "processing"
    const val RESULT = "result"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    fun modelDownload(modelId: String) = "model_download/$modelId"
}
