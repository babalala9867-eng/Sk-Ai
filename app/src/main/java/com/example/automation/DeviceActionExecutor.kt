package com.example.automation

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.data.ai.ActionType
import com.example.data.ai.PlannedAction
import com.example.data.ai.StepStatus
import java.net.URLEncoder

private const val TAG = "DeviceActionExecutor"

data class QuickAppTarget(
    val key: String,
    val labelPs: String,
    val labelEn: String,
    val packageName: String,
    val fallbackUrl: String? = null,
)

object SupportedApps {
    val all = listOf(
        QuickAppTarget("whatsapp", "واټساپ", "WhatsApp", "com.whatsapp", "https://web.whatsapp.com"),
        QuickAppTarget("youtube", "یوټیوب", "YouTube", "com.google.android.youtube", "https://www.youtube.com"),
        QuickAppTarget("gmail", "جیمیل", "Gmail", "com.google.android.gm", "https://mail.google.com"),
        QuickAppTarget("chrome", "کروم", "Chrome", "com.android.chrome", "https://www.google.com"),
        QuickAppTarget("maps", "نقشه", "Maps", "com.google.android.apps.maps", "https://maps.google.com"),
        QuickAppTarget("telegram", "ټیلیګرام", "Telegram", "org.telegram.messenger", "https://web.telegram.org"),
        QuickAppTarget("facebook", "فیسبوک", "Facebook", "com.facebook.katana", "https://www.facebook.com"),
        QuickAppTarget("instagram", "انسټاګرام", "Instagram", "com.instagram.android", "https://www.instagram.com"),
        QuickAppTarget("drive", "ډرایو", "Drive", "com.google.android.apps.docs", "https://drive.google.com"),
        QuickAppTarget("photos", "انځورونه", "Photos", "com.google.android.apps.photos"),
        QuickAppTarget("keep", "یادښتونه", "Keep Notes", "com.google.android.keep"),
        QuickAppTarget("files", "فایلونه", "Files", "com.google.android.apps.nbu.files"),
        QuickAppTarget("calendar", "کلیزه", "Calendar", "com.google.android.calendar"),
        QuickAppTarget("spotify", "سپاټیفای", "Spotify", "com.spotify.music", "https://open.spotify.com"),
        QuickAppTarget("discord", "ډیسکارډ", "Discord", "com.discord", "https://discord.com"),
    )
}

class DeviceActionExecutor(private val context: Context) {

    private val audioManager: AudioManager
        get() = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val cameraManager: CameraManager
        get() = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager

    private var currentTorchOn = false

    fun getVolumePercent(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((current * 100f) / max).toInt().coerceIn(0, 100)
    }

    fun setVolumePercent(percent: Int): Int {
        val clamped = percent.coerceIn(0, 100)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = Math.round((clamped / 100f) * max)
        return try {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            clamped
        } catch (e: SecurityException) {
            Log.w(TAG, "Volume adjustment restricted by DND policy", e)
            getVolumePercent()
        }
    }

    fun toggleFlashlight(turnOn: Boolean? = null): Result<Boolean> {
        return try {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return Result.failure(IllegalStateException("فلش لایټ په دې وسیله کې نشته."))

            val nextState = turnOn ?: !currentTorchOn
            cameraManager.setTorchMode(cameraId, nextState)
            currentTorchOn = nextState
            Result.success(nextState)
        } catch (e: Exception) {
            Log.e(TAG, "Flashlight toggle failed", e)
            Result.failure(e)
        }
    }

    fun isTorchOn(): Boolean = currentTorchOn

    fun openSettingsScreen(key: String): Boolean {
        val action = when (key.lowercase().trim()) {
            "wifi", "وايفاي", "وائی فای" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Settings.Panel.ACTION_WIFI
                } else {
                    Settings.ACTION_WIFI_SETTINGS
                }
            }
            "bluetooth", "بلوټوت" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "mobile_data", "data", "انټرنټ", "internet" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                } else {
                    Settings.ACTION_DATA_ROAMING_SETTINGS
                }
            }
            "hotspot", "هاټسپاټ" -> Settings.ACTION_WIRELESS_SETTINGS
            "display", "brightness", "رڼا" -> Settings.ACTION_DISPLAY_SETTINGS
            "sound", "volume", "غږ" -> Settings.ACTION_SOUND_SETTINGS
            "dnd", "silent", "چپ" -> Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
            "location", "ځای" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            "battery", "بیټرۍ" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        return launchIntent(Intent(action))
    }

    fun openAppByKey(keyOrName: String): Pair<Boolean, String> {
        val normalized = keyOrName.lowercase().trim()
        when (normalized) {
            "camera", "کیمره" -> {
                val ok = launchIntent(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
                return ok to if (ok) "کیمره خلاصه شوه." else "کیمره ونه موندل شوه."
            }
            "calculator", "ماشین حساب", "حساب" -> {
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_APP_CALCULATOR)
                }
                val ok = launchIntent(intent)
                return ok to if (ok) "حساب ماشین خلاص شو." else "حساب ماشین اپلیکیشن ونه موندل شو."
            }
            "clock", "alarm", "ساعت" -> {
                val ok = launchIntent(Intent(AlarmClock.ACTION_SHOW_ALARMS))
                return ok to if (ok) "ساعت/الارم خلاص شو." else "ساعت اپلیکیشن خلاص نه شو."
            }
            "settings", "تنظیمات" -> {
                val ok = openSettingsScreen("main")
                return ok to if (ok) "تنظیمات خلاص شول." else "تنظیمات خلاص نه شول."
            }
            "gallery", "ګالري", "photos" -> {
                val intent = Intent(Intent.ACTION_VIEW).apply { type = "image/*" }
                val ok = launchIntent(intent)
                return ok to if (ok) "ګالري خلاصه شوه." else "ګالري خلاصه نه شوه."
            }
        }

        val match = SupportedApps.all.firstOrNull { app ->
            normalized.contains(app.key) ||
                normalized.contains(app.labelEn.lowercase()) ||
                normalized.contains(app.labelPs)
        }

        if (match != null) {
            val launch = context.packageManager.getLaunchIntentForPackage(match.packageName)
            if (launch != null && launchIntent(launch)) {
                return true to "${match.labelPs} خلاص شو."
            }
            if (match.fallbackUrl != null) {
                val webOk = launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse(match.fallbackUrl)))
                if (webOk) {
                    return true to "${match.labelPs} اپلیکیشن نه و، ویب پاڼه یې خلاصه شوه."
                }
            }
            return false to "${match.labelPs} په دې موبایل کې نصب نه دی."
        }

        // Fallback to web search
        val queryOk = searchGoogle(keyOrName)
        return queryOk to if (queryOk) {
            "\"$keyOrName\" لپاره د ګوګل لټون خلاص شو."
        } else {
            "غوښتل شوی اپلیکیشن ونه موندل شو."
        }
    }

    fun openYouTubeSearch(query: String): Boolean {
        val clean = query.trim()
        val uri = if (clean.isBlank()) {
            Uri.parse("https://www.youtube.com")
        } else {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            Uri.parse("https://www.youtube.com/results?search_query=$encoded")
        }
        val ytIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.youtube")
        }
        return launchIntent(ytIntent) || launchIntent(Intent(Intent.ACTION_VIEW, uri))
    }

    fun openWhatsAppMessage(target: String, message: String): Boolean {
        val digits = target.filter { it.isDigit() }
        val encodedMsg = URLEncoder.encode(message, "UTF-8")
        val uri = if (digits.length >= 7) {
            Uri.parse("https://api.whatsapp.com/send?phone=$digits&text=$encodedMsg")
        } else {
            Uri.parse("https://api.whatsapp.com/send?text=$encodedMsg")
        }
        val waIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.whatsapp")
        }
        return launchIntent(waIntent) || launchIntent(Intent(Intent.ACTION_VIEW, uri))
    }

    fun composeEmail(to: String, subject: String, body: String): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            if (to.isNotBlank()) putExtra(Intent.EXTRA_EMAIL, arrayOf(to.trim()))
            if (subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
            if (body.isNotBlank()) putExtra(Intent.EXTRA_TEXT, body)
        }
        return launchIntent(intent)
    }

    fun searchGoogle(query: String): Boolean {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return launchIntent(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded"))
        )
    }

    fun openUrl(rawUrl: String): Boolean {
        val normalized = rawUrl.trim().let {
            if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
        }
        return launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
    }

    fun setAlarm(hourMinute: Int, label: String): Boolean {
        val hour = if (hourMinute in 0..2359) (hourMinute / 100).coerceIn(0, 23) else 7
        val minute = if (hourMinute in 0..2359) (hourMinute % 100).coerceIn(0, 59) else 0
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "SK AI الارم" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return launchIntent(intent)
    }

    fun setTimer(seconds: Int, label: String): Boolean {
        val safeSeconds = if (seconds > 0) seconds else 60
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, safeSeconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "SK AI ټایمر" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return launchIntent(intent)
    }

    suspend fun executeStep(
        action: PlannedAction,
        onBrightnessRequest: (Float) -> Unit,
        onSaveMemoryRequest: suspend (String, String) -> Unit,
    ): PlannedAction {
        if (action.requiresConfirmation && action.status == StepStatus.NEEDS_CONFIRMATION) {
            return action
        }

        return when (action.type) {
            ActionType.OPEN_APP -> {
                val (ok, detail) = openAppByKey(action.target)
                action.copy(
                    status = if (ok) StepStatus.SUCCESS else StepStatus.FAILED,
                    resultDetailPs = detail
                )
            }
            ActionType.YOUTUBE_SEARCH -> {
                val ok = openYouTubeSearch(action.target.ifBlank { action.message })
                action.copy(
                    status = if (ok) StepStatus.SUCCESS else StepStatus.FAILED,
                    resultDetailPs = if (ok) "یوټیوب لټون خلاص شو." else "یوټیوب خلاص نه شو."
                )
            }
            ActionType.WHATSAPP_MESSAGE -> {
                val ok = openWhatsAppMessage(action.target, action.message)
                action.copy(
                    status = if (ok) StepStatus.SUCCESS else StepStatus.FAILED,
                    resultDetailPs = if (ok) "واټساپ پیغام چمتو شو." else "واټساپ خلاص نه شو."
                )
            }
            ActionType.COMPOSE_EMAIL -> {
                val ok = composeEmail(action.target, action.subject, action.message)
                action.copy(
                    status = if (ok) StepStatus.SUCCESS else StepStatus.FAILED,
                    resultDetailPs = if (ok) "د ایمیل مسوده خلاصه شوه." else "د ایمیل اپلیکیشن ونه موندل شو."
                )
            }
            ActionType.BROWSER_SEARCH -> {
                val ok = searchGoogle(action.target.ifBlank { action.message })
                action.copy(
                    status = if (ok) StepStatus.SUCCESS else StepStatus.FAILED,
                    resultDetailPs = if (ok) "ګوګل لټون خلاص شو." else "براوزر خلاص نه شو."
                )
            }
            ActionType.OPEN_URL -> {
                val ok = openUrl(action.target)
                action.copy(
                    status = if (ok) StepStatus.SUCCESS else StepStatus.FAILED,
                    resultDetailPs = if (ok) "ویب پاڼه خلاصه شوه." else "ویب پاڼه خلاصه نه شوه."
                )
            }
            ActionType.OPEN_SETTINGS -> {
                val ok = openSettingsScreen(action.target)
                action.copy(
                    status = if (ok) StepStatus.SUCCESS else StepStatus.FAILED,
                    resultDetailPs = if (ok) "د موبایل تنظیمات خلاص شول." else "تنظیمات خلاص نه شول."
                )
            }
            ActionType.TOGGLE_FLASHLIGHT -> {
                val result = toggleFlashlight(action.toggleState)
                result.fold(
                    onSuccess = { isOn ->
                        action.copy(
                            status = StepStatus.SUCCESS,
                            resultDetailPs = if (isOn) "فلش لایټ چالان شو." else "فلش لایټ مړ شو."
                        )
                    },
                    onFailure = { err ->
                        action.copy(
                            status = StepStatus.FAILED,
                            resultDetailPs = err.localizedMessage ?: "فلش لایټ بدل نه شو."
                        )
                    }
                )
            }
            ActionType.SET_VOLUME -> {
                val target = if (action.numberValue in 0..100) action.numberValue else 70
                val applied = setVolumePercent(target)
                action.copy(
                    status = StepStatus.SUCCESS,
                    resultDetailPs = "د غږ کچه $applied% ته تنظیم شوه."
                )
            }
            ActionType.SET_BRIGHTNESS -> {
                val pct = (if (action.numberValue in 5..100) action.numberValue else 75) / 100f
                onBrightnessRequest(pct)
                action.copy(
                    status = StepStatus.SUCCESS,
                    resultDetailPs = "د سکرین رڼا ${(pct * 100).toInt()}% ته تنظیم شوه."
                )
            }
            ActionType.SET_ALARM -> {
                val ok = setAlarm(action.numberValue, action.subject.ifBlank { action.labelPs })
                action.copy(
                    status = if (ok) StepStatus.SUCCESS else StepStatus.FAILED,
                    resultDetailPs = if (ok) "الارم تنظیم ته واستول شو." else "الارم اپلیکیشن خلاص نه شو."
                )
            }
            ActionType.SET_TIMER -> {
                val ok = setTimer(action.numberValue, action.subject.ifBlank { action.labelPs })
                action.copy(
                    status = if (ok) StepStatus.SUCCESS else StepStatus.FAILED,
                    resultDetailPs = if (ok) "ټایمر پیل شو." else "ټایمر خلاص نه شو."
                )
            }
            ActionType.SAVE_MEMORY -> {
                val title = action.target.ifBlank { "د کارن یادښت" }
                val value = action.message.ifBlank { action.labelPs }
                onSaveMemoryRequest(title, value)
                action.copy(
                    status = StepStatus.SUCCESS,
                    resultDetailPs = "په سمارټ حافظه کې خوندي شو."
                )
            }
            ActionType.RISKY_CONFIRMATION -> {
                action.copy(
                    status = StepStatus.SUCCESS,
                    resultDetailPs = "تاسو تائید کړ، خو سیسټمې امنیتي بدلون باید پخپله ترسره شي."
                )
            }
            ActionType.SPEAK_ONLY -> {
                action.copy(
                    status = StepStatus.SUCCESS,
                    resultDetailPs = "بشپړ شو."
                )
            }
        }
    }

    private fun launchIntent(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to launch intent: ${intent.action} / ${intent.data}", e)
            false
        }
    }
}
