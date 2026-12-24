package dev.novastream.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import dev.novastream.core.common.DeviceProfile
import dev.novastream.core.common.EffectiveInputMode
import dev.novastream.core.common.LandscapeWidthClass
import dev.novastream.core.model.AppLanguage
import dev.novastream.core.model.AppTheme

val NunitoFontFamily = FontFamily(
    Font(R.font.nunito_light, FontWeight.Light),
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
)

val QuicksandFontFamily = FontFamily(
    Font(R.font.quicksand_light, FontWeight.Light),
    Font(R.font.quicksand_regular, FontWeight.Normal),
    Font(R.font.quicksand_medium, FontWeight.Medium),
    Font(R.font.quicksand_semibold, FontWeight.SemiBold),
    Font(R.font.quicksand_bold, FontWeight.Bold),
)

val IbmPlexArabicFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_light, FontWeight.Light),
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold),
)

@Immutable
data class NovaExtendedColors(
    val gradientStart: Color, val gradientEnd: Color, val focusRing: Color,
    val cardElevated: Color, val liveRed: Color, val ratingGold: Color, val successGreen: Color,
)

private val MidnightScheme = darkColorScheme(
    primary = Color(0xFF4FC3F7), onPrimary = Color(0xFF061522),
    secondary = Color(0xFF8B5CF6), onSecondary = Color.White,
    tertiary = Color(0xFFFFB74D),
    background = Color(0xFF0A0E17), onBackground = Color(0xFFEAF0FA),
    surface = Color(0xFF121826), onSurface = Color(0xFFEAF0FA),
    surfaceVariant = Color(0xFF1B2438), onSurfaceVariant = Color(0xFF9FB0CA),
    outline = Color(0xFF334155),
    primaryContainer = Color(0xFF1C3554), onPrimaryContainer = Color(0xFFEAF6FF),
    secondaryContainer = Color(0xFF2B2248), onSecondaryContainer = Color(0xFFEDE9FE),
)
private val MidnightExtended = NovaExtendedColors(Color(0xFF13203A), Color(0xFF0A0E17), Color(0xFF7DD3FC), Color(0xFF161F33), Color(0xFFEF4444), Color(0xFFF5B942), Color(0xFF22C55E))

private val ForestScheme = darkColorScheme(
    primary = Color(0xFF52D196), onPrimary = Color(0xFF041D13),
    secondary = Color(0xFF2DD4BF), onSecondary = Color(0xFF04201D),
    tertiary = Color(0xFFEAB308),
    background = Color(0xFF091310), onBackground = Color(0xFFE6F4EE),
    surface = Color(0xFF10211B), onSurface = Color(0xFFE6F4EE),
    surfaceVariant = Color(0xFF183129), onSurfaceVariant = Color(0xFF9AB8AA),
    outline = Color(0xFF2B4A3F),
    primaryContainer = Color(0xFF163D2F), onPrimaryContainer = Color(0xFFD1FAE5),
    secondaryContainer = Color(0xFF143A35), onSecondaryContainer = Color(0xFFCCFBF1),
)
private val ForestExtended = NovaExtendedColors(Color(0xFF113328), Color(0xFF091310), Color(0xFF6EE7B7), Color(0xFF142A22), Color(0xFFF87171), Color(0xFFFACC15), Color(0xFF34D399))

private val LavenderScheme = darkColorScheme(
    primary = Color(0xFFC4A1FF), onPrimary = Color(0xFF1E1133),
    secondary = Color(0xFFF472B6), onSecondary = Color(0xFF2D0A1D),
    tertiary = Color(0xFFFCD34D),
    background = Color(0xFF0E0B14), onBackground = Color(0xFFF3ECFF),
    surface = Color(0xFF1A1426), onSurface = Color(0xFFF3ECFF),
    surfaceVariant = Color(0xFF281F3A), onSurfaceVariant = Color(0xFFB5A4D4),
    outline = Color(0xFF42355C),
    primaryContainer = Color(0xFF372756), onPrimaryContainer = Color(0xFFF3E8FF),
    secondaryContainer = Color(0xFF4A203A), onSecondaryContainer = Color(0xFFFCE7F3),
)
private val LavenderExtended = NovaExtendedColors(Color(0xFF3A2D54), Color(0xFF0E0B14), Color(0xFFE0C8FF), Color(0xFF241C33), Color(0xFFFF6F91), Color(0xFFFACD6E), Color(0xFF7BE495))

val LocalNovaExtendedColors = staticCompositionLocalOf { MidnightExtended }
val LocalDeviceProfile = staticCompositionLocalOf {
    DeviceProfile(false, true, 915, LandscapeWidthClass.MEDIUM, EffectiveInputMode.TOUCH, false)
}

private fun buildTypography(language: AppLanguage): Typography {
    val bodyFont = if (language == AppLanguage.ARABIC) IbmPlexArabicFontFamily else NunitoFontFamily
    val displayFont = if (language == AppLanguage.ARABIC) IbmPlexArabicFontFamily else QuicksandFontFamily
    return Typography(
        displaySmall = TextStyle(fontFamily = displayFont, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
        headlineMedium = TextStyle(fontFamily = displayFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
        headlineSmall = TextStyle(fontFamily = displayFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
        titleMedium = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
        titleSmall = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
        bodyLarge = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
        labelMedium = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
    )
}

@Composable
fun NovaStreamTheme(appTheme: AppTheme, language: AppLanguage, deviceProfile: DeviceProfile, content: @Composable () -> Unit) {
    val (colors, extended) = when (appTheme) {
        AppTheme.MIDNIGHT -> MidnightScheme to MidnightExtended
        AppTheme.FOREST -> ForestScheme to ForestExtended
        AppTheme.LAVENDER_DREAM -> LavenderScheme to LavenderExtended
    }
    val direction = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalNovaExtendedColors provides extended,
        LocalDeviceProfile provides deviceProfile,
        LocalLayoutDirection provides direction,
    ) {
        MaterialTheme(colorScheme = colors, typography = buildTypography(language), content = content)
    }
}
