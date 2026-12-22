package com.paper.thaleia.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.domain.CyclePhase

data class SkinIcons(
    @param:DrawableRes val calendar: Int,
    @param:DrawableRes val fertile: Int,
    @param:DrawableRes val notifications: Int,
    @param:DrawableRes val graph: Int,
    @param:DrawableRes val help: Int,
    @param:DrawableRes val settings: Int,
    @param:DrawableRes val info: Int,
    @param:DrawableRes val add: Int,
    @param:DrawableRes val note: Int,
    @param:DrawableRes val refresh: Int,
    @param:DrawableRes val export: Int,
    @param:DrawableRes val save: Int,
    @param:DrawableRes val phaseMenstrual: Int,
    @param:DrawableRes val phaseFollicular: Int,
    @param:DrawableRes val phaseOvulatory: Int,
    @param:DrawableRes val phaseLuteal: Int,
    @param:DrawableRes val today: Int = R.drawable.ic_nav_today,
    @param:DrawableRes val appearance: Int = R.drawable.ic_nav_appearance,
)

fun SkinIcons.phaseIcon(phase: CyclePhase): Int = when (phase) {
    CyclePhase.MENSTRUAL -> phaseMenstrual
    CyclePhase.FOLLICULAR -> phaseFollicular
    CyclePhase.OVULATORY -> phaseOvulatory
    CyclePhase.LUTEAL -> phaseLuteal
}

data class ThaleiaSkin(
    val appSkin: AppSkin,
    val lightColors: ColorScheme,
    val darkColors: ColorScheme,
    val typography: Typography,
    val shapes: Shapes,
    val icons: SkinIcons,
    val lightBackground: List<Color>,
    val darkBackground: List<Color>,
    val cornerRadius: Dp,
    val spacingUnit: Dp,
    val borderWidth: Dp,
    val usesSerifHeadings: Boolean,
    val usesFlatSurfaces: Boolean,
)

private fun Typography.styled(
    headingFamily: FontFamily,
    bodyFamily: FontFamily,
    headingWeight: FontWeight,
    bodyWeight: FontWeight,
    displayTracking: TextUnit = 0.sp,
    labelTracking: TextUnit = 0.5.sp,
): Typography {
    fun TextStyle.heading(weight: FontWeight = headingWeight, tracking: TextUnit = displayTracking) = copy(
        fontFamily = headingFamily,
        fontWeight = weight,
        letterSpacing = tracking,
    )

    fun TextStyle.body(weight: FontWeight = bodyWeight) = copy(
        fontFamily = bodyFamily,
        fontWeight = weight,
    )

    return Typography(
        displayLarge = displayLarge.heading(tracking = displayTracking),
        displayMedium = displayMedium.heading(tracking = displayTracking),
        displaySmall = displaySmall.heading(tracking = displayTracking),
        headlineLarge = headlineLarge.heading(tracking = displayTracking),
        headlineMedium = headlineMedium.heading(tracking = displayTracking),
        headlineSmall = headlineSmall.heading(tracking = displayTracking),
        titleLarge = titleLarge.heading(tracking = displayTracking),
        titleMedium = titleMedium.heading(tracking = displayTracking),
        titleSmall = titleSmall.heading(tracking = displayTracking),
        bodyLarge = bodyLarge.body(),
        bodyMedium = bodyMedium.body(),
        bodySmall = bodySmall.body(),
        labelLarge = labelLarge.copy(fontFamily = bodyFamily, fontWeight = headingWeight, letterSpacing = labelTracking),
        labelMedium = labelMedium.copy(fontFamily = bodyFamily, fontWeight = headingWeight, letterSpacing = labelTracking),
        labelSmall = labelSmall.copy(fontFamily = bodyFamily, fontWeight = headingWeight, letterSpacing = labelTracking),
    )
}

private val DefaultIcons = SkinIcons(
    calendar = R.drawable.ic_calendar,
    fertile = R.drawable.ic_fertile,
    notifications = R.drawable.ic_notifications,
    graph = R.drawable.ic_graph,
    help = R.drawable.ic_help,
    settings = R.drawable.ic_settings,
    info = R.drawable.ic_info,
    add = R.drawable.ic_add,
    note = R.drawable.ic_note,
    refresh = R.drawable.ic_refresh,
    export = R.drawable.ic_export,
    save = R.drawable.ic_save,
    phaseMenstrual = R.drawable.ic_phase_menstrual,
    phaseFollicular = R.drawable.ic_phase_follicular,
    phaseOvulatory = R.drawable.ic_phase_ovulatory,
    phaseLuteal = R.drawable.ic_phase_luteal,
)

private val WarmIcons = SkinIcons(
    calendar = R.drawable.ic_calendar_warm,
    fertile = R.drawable.ic_fertile_warm,
    notifications = R.drawable.ic_notifications_warm,
    graph = R.drawable.ic_graph_warm,
    help = R.drawable.ic_help_warm,
    settings = R.drawable.ic_settings_warm,
    info = R.drawable.ic_info_warm,
    add = R.drawable.ic_add_warm,
    note = R.drawable.ic_note_warm,
    refresh = R.drawable.ic_refresh_warm,
    export = R.drawable.ic_export_warm,
    save = R.drawable.ic_save_warm,
    phaseMenstrual = R.drawable.ic_phase_menstrual_warm,
    phaseFollicular = R.drawable.ic_phase_follicular_warm,
    phaseOvulatory = R.drawable.ic_phase_ovulatory_warm,
    phaseLuteal = R.drawable.ic_phase_luteal_warm,
)

private val ContrastIcons = SkinIcons(
    calendar = R.drawable.ic_calendar_contrast,
    fertile = R.drawable.ic_fertile_contrast,
    notifications = R.drawable.ic_notifications_contrast,
    graph = R.drawable.ic_graph_contrast,
    help = R.drawable.ic_help_contrast,
    settings = R.drawable.ic_settings_contrast,
    info = R.drawable.ic_info_contrast,
    add = R.drawable.ic_add_contrast,
    note = R.drawable.ic_note_contrast,
    refresh = R.drawable.ic_refresh_contrast,
    export = R.drawable.ic_export_contrast,
    save = R.drawable.ic_save_contrast,
    phaseMenstrual = R.drawable.ic_phase_menstrual_contrast,
    phaseFollicular = R.drawable.ic_phase_follicular_contrast,
    phaseOvulatory = R.drawable.ic_phase_ovulatory_contrast,
    phaseLuteal = R.drawable.ic_phase_luteal_contrast,
)

private val EditorialLightColors = lightColorScheme(
    primary = Color(0xFF7A2E2E),
    onPrimary = Color(0xFFFFF8F0),
    primaryContainer = Color(0xFFF3DAD4),
    onPrimaryContainer = Color(0xFF2D0908),
    secondary = Color(0xFF2B2926),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEAE3D6),
    onSecondaryContainer = Color(0xFF1C1A17),
    tertiary = Color(0xFF8C6A3F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEFE0C8),
    onTertiaryContainer = Color(0xFF2B1D0B),
    background = Color(0xFFF7F2E9),
    onBackground = Color(0xFF211D18),
    surface = Color(0xFFFFFCF6),
    onSurface = Color(0xFF211D18),
    surfaceVariant = Color(0xFFEDE5D8),
    onSurfaceVariant = Color(0xFF5C5348),
    outline = Color(0xFF8C8174),
    outlineVariant = Color(0xFFD8CEC0),
    surfaceContainerLowest = Color(0xFFFFFDF9),
    surfaceContainerLow = Color(0xFFFBF7EF),
    surfaceContainer = Color(0xFFF4EEE4),
    surfaceContainerHigh = Color(0xFFECE4D8),
    surfaceContainerHighest = Color(0xFFE3DACD),
    error = Color(0xFFB3261E),
    onError = Color.White,
)

private val EditorialDarkColors = darkColorScheme(
    primary = Color(0xFFE7B9A8),
    onPrimary = Color(0xFF4A1510),
    primaryContainer = Color(0xFF64251F),
    onPrimaryContainer = Color(0xFFFFDAD0),
    secondary = Color(0xFFD4C5AF),
    onSecondary = Color(0xFF352F25),
    secondaryContainer = Color(0xFF463F33),
    onSecondaryContainer = Color(0xFFF0E4CF),
    tertiary = Color(0xFFD9B77E),
    onTertiary = Color(0xFF3F2D12),
    tertiaryContainer = Color(0xFF594225),
    onTertiaryContainer = Color(0xFFF7E2BF),
    background = Color(0xFF171310),
    onBackground = Color(0xFFF0E8DC),
    surface = Color(0xFF1E1814),
    onSurface = Color(0xFFF0E8DC),
    surfaceVariant = Color(0xFF4A4238),
    onSurfaceVariant = Color(0xFFD2C6B6),
    outline = Color(0xFF9C9081),
    outlineVariant = Color(0xFF554B41),
    surfaceContainerLowest = Color(0xFF110E0B),
    surfaceContainerLow = Color(0xFF1B1612),
    surfaceContainer = Color(0xFF221C17),
    surfaceContainerHigh = Color(0xFF2C251F),
    surfaceContainerHighest = Color(0xFF382F28),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val BotanicalLightColors = lightColorScheme(
    primary = Color(0xFF3F5D4A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E7D8),
    onPrimaryContainer = Color(0xFF10281A),
    secondary = Color(0xFF8A5A44),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF4DDD0),
    onSecondaryContainer = Color(0xFF33170D),
    tertiary = Color(0xFF6B7E52),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE4EBCF),
    onTertiaryContainer = Color(0xFF1F2A12),
    background = Color(0xFFF6F2E9),
    onBackground = Color(0xFF25271F),
    surface = Color(0xFFFCFAF3),
    onSurface = Color(0xFF25271F),
    surfaceVariant = Color(0xFFE6E2D4),
    onSurfaceVariant = Color(0xFF525548),
    outline = Color(0xFF7D8172),
    outlineVariant = Color(0xFFCFCCBC),
    surfaceContainerLowest = Color(0xFFFFFEF9),
    surfaceContainerLow = Color(0xFFFAF6EC),
    surfaceContainer = Color(0xFFF1ECE0),
    surfaceContainerHigh = Color(0xFFE8E3D5),
    surfaceContainerHighest = Color(0xFFDFD9CA),
    error = Color(0xFFB3261E),
    onError = Color.White,
)

private val BotanicalDarkColors = darkColorScheme(
    primary = Color(0xFFB4D3B8),
    onPrimary = Color(0xFF1D3626),
    primaryContainer = Color(0xFF304C3A),
    onPrimaryContainer = Color(0xFFD7E7D8),
    secondary = Color(0xFFE7B9A3),
    onSecondary = Color(0xFF442A1C),
    secondaryContainer = Color(0xFF5D4030),
    onSecondaryContainer = Color(0xFFF4DDD0),
    tertiary = Color(0xFFB8CA9B),
    onTertiary = Color(0xFF2C3A19),
    tertiaryContainer = Color(0xFF43522E),
    onTertiaryContainer = Color(0xFFE4EBCF),
    background = Color(0xFF141A15),
    onBackground = Color(0xFFE5E5D8),
    surface = Color(0xFF1A211B),
    onSurface = Color(0xFFE5E5D8),
    surfaceVariant = Color(0xFF454B40),
    onSurfaceVariant = Color(0xFFC7CABC),
    outline = Color(0xFF909584),
    outlineVariant = Color(0xFF484E43),
    surfaceContainerLowest = Color(0xFF0E130F),
    surfaceContainerLow = Color(0xFF171E18),
    surfaceContainer = Color(0xFF1D251E),
    surfaceContainerHigh = Color(0xFF273028),
    surfaceContainerHighest = Color(0xFF323C33),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val MinimalistLightColors = lightColorScheme(
    primary = Color(0xFF111111),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEAEAE7),
    onPrimaryContainer = Color(0xFF111111),
    secondary = Color(0xFF555550),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDEDE8),
    onSecondaryContainer = Color(0xFF1A1A18),
    tertiary = Color(0xFF0057FF),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCE6FF),
    onTertiaryContainer = Color(0xFF001A55),
    background = Color(0xFFFAFAF8),
    onBackground = Color(0xFF111111),
    surface = Color.White,
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFEFEFEC),
    onSurfaceVariant = Color(0xFF4A4A46),
    outline = Color(0xFF111111),
    outlineVariant = Color(0xFFCFCFC9),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F7F4),
    surfaceContainer = Color(0xFFF1F1ED),
    surfaceContainerHigh = Color(0xFFE9E9E4),
    surfaceContainerHighest = Color(0xFFE0E0DA),
    error = Color(0xFFC4001A),
    onError = Color.White,
)

private val MinimalistDarkColors = darkColorScheme(
    primary = Color(0xFFF5F5F2),
    onPrimary = Color(0xFF0D0D0D),
    primaryContainer = Color(0xFF252525),
    onPrimaryContainer = Color(0xFFF5F5F2),
    secondary = Color(0xFFB9B9B4),
    onSecondary = Color(0xFF161616),
    secondaryContainer = Color(0xFF2C2C2A),
    onSecondaryContainer = Color(0xFFE6E6E1),
    tertiary = Color(0xFF7AA7FF),
    onTertiary = Color(0xFF001A55),
    tertiaryContainer = Color(0xFF1E3A7A),
    onTertiaryContainer = Color(0xFFDCE6FF),
    background = Color(0xFF0D0D0D),
    onBackground = Color(0xFFF5F5F2),
    surface = Color(0xFF151515),
    onSurface = Color(0xFFF5F5F2),
    surfaceVariant = Color(0xFF292928),
    onSurfaceVariant = Color(0xFFC2C2BC),
    outline = Color(0xFF8A8A85),
    outlineVariant = Color(0xFF3A3A38),
    surfaceContainerLowest = Color(0xFF080808),
    surfaceContainerLow = Color(0xFF121212),
    surfaceContainer = Color(0xFF1A1A19),
    surfaceContainerHigh = Color(0xFF242423),
    surfaceContainerHighest = Color(0xFF2E2E2C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val ContemporaryLightColors = lightColorScheme(
    primary = Color(0xFFFF4F2E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD2),
    onPrimaryContainer = Color(0xFF3F0A00),
    secondary = Color(0xFF1C36FF),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE2FF),
    onSecondaryContainer = Color(0xFF000B4F),
    tertiary = Color(0xFFD7FF3F),
    onTertiary = Color(0xFF111111),
    tertiaryContainer = Color(0xFFE8FF9C),
    onTertiaryContainer = Color(0xFF1D2600),
    background = Color(0xFFF4F0E6),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFFFFDF7),
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFE6E1D5),
    onSurfaceVariant = Color(0xFF46433C),
    outline = Color(0xFF111111),
    outlineVariant = Color(0xFFB9B4A8),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9F5EB),
    surfaceContainer = Color(0xFFF0ECE1),
    surfaceContainerHigh = Color(0xFFE7E2D6),
    surfaceContainerHighest = Color(0xFFDDD7CA),
    error = Color(0xFFB3261E),
    onError = Color.White,
)

private val ContemporaryDarkColors = darkColorScheme(
    primary = Color(0xFFFF7458),
    onPrimary = Color(0xFF200500),
    primaryContainer = Color(0xFF6E1A0C),
    onPrimaryContainer = Color(0xFFFFDAD2),
    secondary = Color(0xFF8E9CFF),
    onSecondary = Color(0xFF000A4A),
    secondaryContainer = Color(0xFF1A2A99),
    onSecondaryContainer = Color(0xFFDDE2FF),
    tertiary = Color(0xFFD7FF3F),
    onTertiary = Color(0xFF111111),
    tertiaryContainer = Color(0xFF3E4A08),
    onTertiaryContainer = Color(0xFFE8FF9C),
    background = Color(0xFF0E0E0E),
    onBackground = Color(0xFFF5F0E8),
    surface = Color(0xFF171717),
    onSurface = Color(0xFFF5F0E8),
    surfaceVariant = Color(0xFF2E2C27),
    onSurfaceVariant = Color(0xFFD2CDC2),
    outline = Color(0xFFF5F0E8),
    outlineVariant = Color(0xFF45423B),
    surfaceContainerLowest = Color(0xFF080808),
    surfaceContainerLow = Color(0xFF131313),
    surfaceContainer = Color(0xFF1C1C1C),
    surfaceContainerHigh = Color(0xFF272727),
    surfaceContainerHighest = Color(0xFF333333),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val EditorialSkin = ThaleiaSkin(
    appSkin = AppSkin.EDITORIAL,
    lightColors = EditorialLightColors,
    darkColors = EditorialDarkColors,
    typography = Typography.styled(
        headingFamily = FontFamily.Serif,
        bodyFamily = FontFamily.SansSerif,
        headingWeight = FontWeight.SemiBold,
        bodyWeight = FontWeight.Normal,
        displayTracking = (-0.5).sp,
        labelTracking = 1.4.sp,
    ),
    shapes = Shapes(
        small = RoundedCornerShape(2.dp),
        medium = RoundedCornerShape(4.dp),
        large = RoundedCornerShape(6.dp),
    ),
    icons = DefaultIcons,
    lightBackground = listOf(Color(0xFFF7F2E9), Color(0xFFF1E8DB)),
    darkBackground = listOf(Color(0xFF171310), Color(0xFF100D0B)),
    cornerRadius = 4.dp,
    spacingUnit = 8.dp,
    borderWidth = 1.dp,
    usesSerifHeadings = true,
    usesFlatSurfaces = true,
)

private val BotanicalSkin = ThaleiaSkin(
    appSkin = AppSkin.BOTANICAL,
    lightColors = BotanicalLightColors,
    darkColors = BotanicalDarkColors,
    typography = Typography.styled(
        headingFamily = FontFamily.Serif,
        bodyFamily = FontFamily.SansSerif,
        headingWeight = FontWeight.Medium,
        bodyWeight = FontWeight.Normal,
        displayTracking = 0.sp,
        labelTracking = 0.7.sp,
    ),
    shapes = Shapes(
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(24.dp),
        large = RoundedCornerShape(32.dp),
    ),
    icons = WarmIcons,
    lightBackground = listOf(Color(0xFFF7F3E9), Color(0xFFE9EFDF)),
    darkBackground = listOf(Color(0xFF141A15), Color(0xFF101611)),
    cornerRadius = 24.dp,
    spacingUnit = 8.dp,
    borderWidth = 1.dp,
    usesSerifHeadings = true,
    usesFlatSurfaces = false,
)

private val MinimalistSkin = ThaleiaSkin(
    appSkin = AppSkin.MINIMALIST,
    lightColors = MinimalistLightColors,
    darkColors = MinimalistDarkColors,
    typography = Typography.styled(
        headingFamily = FontFamily.SansSerif,
        bodyFamily = FontFamily.SansSerif,
        headingWeight = FontWeight.Bold,
        bodyWeight = FontWeight.Normal,
        displayTracking = (-0.8).sp,
        labelTracking = 0.6.sp,
    ),
    shapes = Shapes(
        small = RoundedCornerShape(0.dp),
        medium = RoundedCornerShape(0.dp),
        large = RoundedCornerShape(0.dp),
    ),
    icons = ContrastIcons,
    lightBackground = listOf(Color(0xFFFAFAF8), Color(0xFFF3F3F0)),
    darkBackground = listOf(Color(0xFF0D0D0D), Color(0xFF121212)),
    cornerRadius = 0.dp,
    spacingUnit = 4.dp,
    borderWidth = 1.dp,
    usesSerifHeadings = false,
    usesFlatSurfaces = true,
)

private val ContemporarySkin = ThaleiaSkin(
    appSkin = AppSkin.CONTEMPORARY,
    lightColors = ContemporaryLightColors,
    darkColors = ContemporaryDarkColors,
    typography = Typography.styled(
        headingFamily = FontFamily.SansSerif,
        bodyFamily = FontFamily.SansSerif,
        headingWeight = FontWeight.Black,
        bodyWeight = FontWeight.Medium,
        displayTracking = (-1.2).sp,
        labelTracking = 1.2.sp,
    ),
    shapes = Shapes(
        small = RoundedCornerShape(0.dp),
        medium = RoundedCornerShape(0.dp),
        large = RoundedCornerShape(0.dp),
    ),
    icons = DefaultIcons,
    lightBackground = listOf(Color(0xFFF4F0E6), Color(0xFFFFE7DC)),
    darkBackground = listOf(Color(0xFF0E0E0E), Color(0xFF17120D)),
    cornerRadius = 0.dp,
    spacingUnit = 8.dp,
    borderWidth = 2.dp,
    usesSerifHeadings = false,
    usesFlatSurfaces = true,
)

fun skinDefinition(skin: AppSkin): ThaleiaSkin = when (skin) {
    AppSkin.EDITORIAL -> EditorialSkin
    AppSkin.BOTANICAL -> BotanicalSkin
    AppSkin.MINIMALIST -> MinimalistSkin
    AppSkin.CONTEMPORARY -> ContemporarySkin
}

val LocalSkin = staticCompositionLocalOf { EditorialSkin }
