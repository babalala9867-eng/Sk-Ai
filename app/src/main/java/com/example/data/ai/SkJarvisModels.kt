package com.example.data.ai

enum class ActionType {
    OPEN_APP,
    YOUTUBE_SEARCH,
    WHATSAPP_MESSAGE,
    COMPOSE_EMAIL,
    BROWSER_SEARCH,
    OPEN_URL,
    OPEN_SETTINGS,
    TOGGLE_FLASHLIGHT,
    SET_VOLUME,
    SET_BRIGHTNESS,
    SET_ALARM,
    SET_TIMER,
    SAVE_MEMORY,
    RISKY_CONFIRMATION,
    SPEAK_ONLY,
}

enum class StepStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILED,
    NEEDS_CONFIRMATION,
    CANCELLED,
}

data class PlannedAction(
    val id: String,
    val type: ActionType,
    val labelPs: String,
    val target: String = "",
    val message: String = "",
    val subject: String = "",
    val numberValue: Int = -1,
    val toggleState: Boolean? = null,
    val requiresConfirmation: Boolean = false,
    val confirmationReasonPs: String = "",
    val status: StepStatus = StepStatus.PENDING,
    val resultDetailPs: String = "",
)

data class JarvisPlan(
    val replyPs: String,
    val intentSummaryPs: String,
    val actions: List<PlannedAction>,
)
