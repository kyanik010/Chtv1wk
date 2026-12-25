package dev.novastream.core.designsystem

import androidx.compose.material3.ColorScheme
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

/**
 * Exact Chillio 1.4.0 palette tokens extracted from classes.dex:
 * - Ljs; enum ordinal -> packed-switch palette singleton mapping
 * - Theme.Chillio window background = #FF000000 (resources.arsc)
 * - Glass surface overlay = #1AFFFFFF (10% white, present in all dark themes)
 */
@Immutable
data class ChillioExtendedColors(
    val gradientStart: Color,
    val gradientEnd: Color,
    val baseBackground: Color,
    val cardElevated: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val focusRing: Color,
    val focusGlow: Color,
    val liveRed: Color,
    val successGreen: Color,
    val infoBlue: Color,
    val warningAmber: Color,
    val ratingGold: Color,
    val brandPink: Color,
    val mutedText: Color,
    val scrimOverlay: Color,
)

// Backward-compatibility alias for modules importing NovaExtendedColors
typealias NovaExtendedColors = ChillioExtendedColors

// Brand & system highlights confirmed across classes.dex
val ChillioAccentPink = Color(0xFFFF3E6A)
val ChillioRatingGold = Color(0xFFF2C879)
val ChillioGlassOverlay = Color(0x1AFFFFFF)
val ChillioGlassBorder = Color(0x26FFFFFF)
val ChillioScrim = Color(0x80000000)

// Chilphone portrait mobile tokens (VodMax-inspired dark obsidian layering)
object ChilphoneColors {
    val Obsidian = Color(0xFF0B0C10)
    val Surface = Color(0xFF13151B)
    val Raised = Color(0xFF1D2028)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSoft = Color(0xFFA9ABB5)
    val TextFaint = Color(0xFF6E717C)
    val ControlFill = Color(0x21FFFFFF)
    val ControlFillStrong = Color(0x33FFFFFF)
    val Accent = Color(0xFF00D6CA)
    val AccentEnd = Color(0xFF00B8F5)
    val AccentInk = Color(0xFF04262A)
    val AccentSoft = Color(0x2E00D6CA)
    val Hairline = Color(0x1FFFFFFF)
    val LiveRed = Color(0xFFFF4D4F)
    val Success = Color(0xFF7FD8AD)
    val StarGold = Color(0xFFF2C879)
}

object ChilphoneRadii {
    const val Panel = 22
    const val Card = 14
    const val Control = 10
    const val Badge = 8
}

object ChilphoneSpacing {
    const val Xs = 4
    const val Sm = 8
    const val Md = 12
    const val Base = 16
    const val Lg = 20
    const val Xl = 24
    const val Xxl = 32
}

private data class PaletteBundle(val scheme: ColorScheme, val extended: ChillioExtendedColors)

private fun chillioPalette(
    primary: Long,
    onPrimary: Long,
    text: Long,
    bg: Long,
    surface: Long,
    danger: Long,
    success: Long,
    info: Long,
    warning: Long = 0xFFFFCC00,
    muted: Long = 0xFF8E8E93,
    glass: Long = 0x1AFFFFFF,
    gradStart: Long = bg,
    gradEnd: Long = bg,
): PaletteBundle {
    val primaryCol = Color(primary)
    val onPrimaryCol = Color(onPrimary)
    val textCol = Color(text)
    val bgCol = Color(bg)
    val surfaceCol = Color(surface)
    val dangerCol = Color(danger)
    val successCol = Color(success)
    val infoCol = Color(info)
    val warningCol = Color(warning)
    val mutedCol = Color(muted)
    val glassCol = Color(glass)

    return PaletteBundle(
        scheme = darkColorScheme(
            primary = primaryCol,
            onPrimary = onPrimaryCol,
            primaryContainer = surfaceCol,
            onPrimaryContainer = textCol,
            secondary = infoCol,
            onSecondary = onPrimaryCol,
            secondaryContainer = Color(0x26FFFFFF),
            onSecondaryContainer = textCol,
            tertiary = ChillioAccentPink,
            onTertiary = Color.White,
            background = bgCol,
            onBackground = textCol,
            surface = surfaceCol,
            onSurface = textCol,
            surfaceVariant = glassCol,
            onSurfaceVariant = mutedCol,
            error = dangerCol,
            onError = Color.White,
            outline = Color(0x33FFFFFF),
        ),
        extended = ChillioExtendedColors(
            gradientStart = Color(gradStart),
            gradientEnd = Color(gradEnd),
            baseBackground = bgCol,
            cardElevated = surfaceCol,
            glassSurface = glassCol,
            glassBorder = ChillioGlassBorder,
            focusRing = Color.White,
            focusGlow = primaryCol,
            liveRed = dangerCol,
            successGreen = successCol,
            infoBlue = infoCol,
            warningAmber = warningCol,
            ratingGold = ChillioRatingGold,
            brandPink = ChillioAccentPink,
            mutedText = mutedCol,
            scrimOverlay = ChillioScrim,
        ),
    )
}

// 0. LUMINARA -> Lin4;
private val LuminaraBundle = chillioPalette(
    primary = 0xFFF3E8D7, onPrimary = 0xFF1D1D1D, text = 0xFFFFFFFF,
    bg = 0xFF4A4E69, surface = 0xFF393C52,
    danger = 0xFFE07A5F, success = 0xFF81C995, info = 0xFF89B0AE, warning = 0xFFF4C95D,
    muted = 0xFFD0D2DE,
)

// 1. SYSTEM_DARK -> Lil7;
private val SystemDarkBundle = chillioPalette(
    primary = 0xFF565555, onPrimary = 0xFFFFFFFF, text = 0xFFFFFFFF,
    bg = 0xFF1D1D1D, surface = 0xFF282828,
    danger = 0xFFFF3B30, success = 0xFF34C759, info = 0xFF007AFF, warning = 0xFFFFCC00,
    muted = 0xFFA0A0A5,
)

// 2. MIDNIGHT -> Ljz4; (Pure OLED Black matching Theme.Chillio)
private val MidnightBundle = chillioPalette(
    primary = 0xFF00D6CA, onPrimary = 0xFF04262A, text = 0xFFF5F5F7,
    bg = 0xFF000000, surface = 0xFF0E1015,
    danger = 0xFFFF4D4F, success = 0xFF7FD8AD, info = 0xFF0A84FF, warning = 0xFFF2C879,
    muted = 0xFFA9ABB5,
)

// 3. BLURISH -> Lub0; (Chilphone default: deep obsidian layered dark theme)
private val BlurishBundle = chillioPalette(
    primary = 0xFF00D6CA, onPrimary = 0xFF04262A, text = 0xFFF5F5F7,
    bg = 0xFF0B0C10, surface = 0xFF13151B,
    danger = 0xFFFF4D4F, success = 0xFF7FD8AD, info = 0xFF00B8F5, warning = 0xFFF2C879,
    muted = 0xFFA9ABB5, gradStart = 0xFF101218, gradEnd = 0xFF0B0C10,
)

// 4. ORIGINAL -> Lf31;
private val OriginalBundle = chillioPalette(
    primary = 0xFFA8CD9F, onPrimary = 0xFF1A2429, text = 0xFFE0E4DD,
    bg = 0xFF2F3E46, surface = 0xFF243037,
    danger = 0xFFDA8B84, success = 0xFF84A98C, info = 0xFF6FA3E1, warning = 0xFFFBCC50,
    muted = 0xFFB0BDB5,
)

// 5. ORIGINAL_LIGHT -> Lg31;
private val OriginalLightBundle = chillioPalette(
    primary = 0xFFA8CD9F, onPrimary = 0xFF1F2B30, text = 0xFFFFFFFF,
    bg = 0xFF5B6B73, surface = 0xFF4A5860,
    danger = 0xFFE8A09A, success = 0xFFA0D2B5, info = 0xFFA2C5E8, warning = 0xFFFADB88,
    muted = 0xFFD9E0E3,
)

// 6. WATCHIO -> Lpo8; (#FACD6E matches res/raw/loading_animation_watchio.json)
private val WatchioBundle = chillioPalette(
    primary = 0xFFFACD6E, onPrimary = 0xFF191A1F, text = 0xFFFFFFFF,
    bg = 0xFF191A1F, surface = 0xFF23252D,
    danger = 0xFFFF7A5B, success = 0xFF5BFFCC, info = 0xFF5B8EFF, warning = 0xFFFACD6E,
    muted = 0xFFA5A8B3,
)

// 7. LAVENDER_DREAM -> Lf64;
private val LavenderBundle = chillioPalette(
    primary = 0xFFAC92B4, onPrimary = 0xFF1E1A22, text = 0xFFFFFFFF,
    bg = 0xFF3A3541, surface = 0xFF2E2934,
    danger = 0xFFFF7A5B, success = 0xFF5BFFCC, info = 0xFF5B8EFF, warning = 0xFFFFCC00,
    muted = 0xFFC5BCD0,
)

// 8. FOREST -> Lf33;
private val ForestBundle = chillioPalette(
    primary = 0xFF574635, onPrimary = 0xFFEBD9C6, text = 0xFFEBD9C6,
    bg = 0xFF1B1712, surface = 0xFF2D261E,
    danger = 0xFFCC4141, success = 0xFF4EAB76, info = 0xFF3078B0, warning = 0xFFDD9F0C,
    muted = 0xFFAB916D,
)

// 9. BAMBOO -> Lz60;
private val BambooBundle = chillioPalette(
    primary = 0xFFF0B954, onPrimary = 0xFF1F4673, text = 0xFFFFFEF7,
    bg = 0xFF2D5C8B, surface = 0xFF1F4673,
    danger = 0xFFFF7B5C, success = 0xFF7DBE6A, info = 0xFF5BC4E8, warning = 0xFFF0B954,
    muted = 0xFFC4D6E8,
)

// 10. GOLDMEMBER -> Lv83;
private val GoldmemberBundle = chillioPalette(
    primary = 0xFF918253, onPrimary = 0xFF0B0A07, text = 0xFFFFFFFF,
    bg = 0xFF0B0A07, surface = 0xFF191710,
    danger = 0xFFC04B4B, success = 0xFF4E8B5C, info = 0xFF557B95, warning = 0xFF918253,
    muted = 0xFFB0A78A,
)

val LocalChillioExtendedColors = staticCompositionLocalOf { BlurishBundle.extended }
val LocalChillioAppTheme = staticCompositionLocalOf { AppTheme.BLURISH }
val LocalNovaExtendedColors = LocalChillioExtendedColors
val LocalDeviceProfile = staticCompositionLocalOf {
    DeviceProfile(false, true, 915, LandscapeWidthClass.MEDIUM, EffectiveInputMode.TOUCH, false)
}

// Original Chillio Latin font families (res/font/quicksand_*.ttf & nunito_*.ttf)
private val QuicksandFamily = FontFamily(
    Font(R.font.quicksand_light, FontWeight.Light),
    Font(R.font.quicksand_regular, FontWeight.Normal),
    Font(R.font.quicksand_medium, FontWeight.Medium),
    Font(R.font.quicksand_semibold, FontWeight.SemiBold),
    Font(R.font.quicksand_bold, FontWeight.Bold),
)

private val NunitoFamily = FontFamily(
    Font(R.font.nunito_light, FontWeight.Light),
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
)

// Arabic fallback (Chillio TTFs contain 0 Arabic glyphs in cmap; SIL OFL 1.1)
private val ArabicFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_light, FontWeight.Light),
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold),
)

private fun buildTypography(language: AppLanguage): Typography {
    val displayFont = if (language == AppLanguage.ARABIC) ArabicFamily else QuicksandFamily
    val bodyFont = if (language == AppLanguage.ARABIC) ArabicFamily else NunitoFamily
    return Typography(
        displayLarge = TextStyle(fontFamily = displayFont, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp),
        displaySmall = TextStyle(fontFamily = displayFont, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
        headlineMedium = TextStyle(fontFamily = displayFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
        headlineSmall = TextStyle(fontFamily = displayFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
        titleLarge = TextStyle(fontFamily = displayFont, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
        titleMedium = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
        titleSmall = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
        bodyLarge = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
        bodySmall = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
        labelMedium = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
        labelSmall = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 13.sp),
    )
}

@Composable
fun ChillioTheme(
    appTheme: AppTheme,
    language: AppLanguage,
    deviceProfile: DeviceProfile,
    content: @Composable () -> Unit,
) {
    val bundle = when (appTheme) {
        AppTheme.LUMINARA -> LuminaraBundle
        AppTheme.SYSTEM_DARK -> SystemDarkBundle
        AppTheme.MIDNIGHT -> MidnightBundle
        AppTheme.BLURISH -> BlurishBundle
        AppTheme.ORIGINAL -> OriginalBundle
        AppTheme.ORIGINAL_LIGHT -> OriginalLightBundle
        AppTheme.WATCHIO -> WatchioBundle
        AppTheme.LAVENDER_DREAM -> LavenderBundle
        AppTheme.FOREST -> ForestBundle
        AppTheme.BAMBOO -> BambooBundle
        AppTheme.GOLDMEMBER -> GoldmemberBundle
    }
    val direction = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalChillioExtendedColors provides bundle.extended,
        LocalChillioAppTheme provides appTheme,
        LocalDeviceProfile provides deviceProfile,
        LocalLayoutDirection provides direction,
    ) {
        MaterialTheme(
            colorScheme = bundle.scheme,
            typography = buildTypography(language),
            content = content,
        )
    }
}

@Composable
fun NovaStreamTheme(
    appTheme: AppTheme,
    language: AppLanguage,
    deviceProfile: DeviceProfile,
    content: @Composable () -> Unit,
) = ChillioTheme(appTheme = appTheme, language = language, deviceProfile = deviceProfile, content = content)
