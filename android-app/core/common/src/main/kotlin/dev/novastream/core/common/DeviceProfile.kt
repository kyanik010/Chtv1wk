package dev.novastream.core.common

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration

enum class InputModePreference { AUTO, DPAD, TOUCH }
enum class EffectiveInputMode { DPAD, TOUCH }
enum class LandscapeWidthClass { COMPACT, MEDIUM, EXPANDED }

data class DeviceProfile(
    val isTelevision: Boolean,
    val hasTouchscreen: Boolean,
    val widthDp: Int,
    val widthClass: LandscapeWidthClass,
    val effectiveInputMode: EffectiveInputMode,
    val applyOverscanPadding: Boolean,
)

object DeviceProfileDetector {
    fun resolve(
        isTelevision: Boolean,
        hasTouchscreen: Boolean,
        widthDp: Int,
        preference: InputModePreference,
    ): DeviceProfile {
        val widthClass = when {
            widthDp < 720 -> LandscapeWidthClass.COMPACT
            widthDp < 1024 -> LandscapeWidthClass.MEDIUM
            else -> LandscapeWidthClass.EXPANDED
        }
        val effectiveInputMode = when (preference) {
            InputModePreference.DPAD -> EffectiveInputMode.DPAD
            InputModePreference.TOUCH -> EffectiveInputMode.TOUCH
            InputModePreference.AUTO -> if (isTelevision || !hasTouchscreen) {
                EffectiveInputMode.DPAD
            } else {
                EffectiveInputMode.TOUCH
            }
        }
        return DeviceProfile(
            isTelevision = isTelevision,
            hasTouchscreen = hasTouchscreen,
            widthDp = widthDp,
            widthClass = widthClass,
            effectiveInputMode = effectiveInputMode,
            applyOverscanPadding = effectiveInputMode == EffectiveInputMode.DPAD,
        )
    }

    fun detect(context: Context, widthDp: Int, preference: InputModePreference): DeviceProfile {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isTv = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
        val hasTouch = context.packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
        return resolve(isTv, hasTouch, widthDp, preference)
    }
}
