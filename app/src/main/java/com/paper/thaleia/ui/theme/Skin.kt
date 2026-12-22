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
import androidx.compose.ui.unit.dp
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
)

fun SkinIcons.phaseIcon(phase: CyclePhase): Int = when (phase) {
    CyclePhase.MENSTRUAL -> phaseMenstrual
    CyclePhase.FOLLICULAR -> phaseFollicular
    CyclePhase.OVULATORY -> phaseOvulatory
    CyclePhase.LUTEAL -> phaseLuteal
}

data class ThaleiaSkin(
    val lightColors: ColorScheme,
    val darkColors: ColorScheme,
    val typography: Typography,
    val shapes: Shapes,
    val icons: SkinIcons,
    val lightBackground: List<Color>,
    val darkBackground: List<Color>,
)

private fun Typography.withStyle(
    fontFamily: FontFamily,
    fontWeight: FontWeight? = null,
): Typography {
    fun TextStyle.styled(): TextStyle = copy(
        fontFamily = fontFamily,
        fontWeight = fontWeight ?: this.fontWeight,
    )

    return Typography(
        displayLarge = displayLarge.styled(),
        displayMedium = displayMedium.styled(),
        displaySmall = displaySmall.styled(),
        headlineLarge = headlineLarge.styled(),
        headlineMedium = headlineMedium.styled(),
        headlineSmall = headlineSmall.styled(),
        titleLarge = titleLarge.styled(),
        titleMedium = titleMedium.styled(),
        titleSmall = titleSmall.styled(),
        bodyLarge = bodyLarge.styled(),
        bodyMedium = bodyMedium.styled(),
        bodySmall = bodySmall.styled(),
        labelLarge = labelLarge.styled(),
        labelMedium = labelMedium.styled(),
        labelSmall = labelSmall.styled(),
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

private val DefaultLightColors = lightColorScheme(
    primary = Color(0xFF6650A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8DEF8),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = Color(0xFF7D5260),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD8E4),
    onTertiaryContainer = Color(0xFF31111D),
    background = Color(0xFFFFFBFE),
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFFFBFE),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = Color(0xFF49454F),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4D0),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFF3EDF7),
    surfaceContainerHigh = Color(0xFFECE6F0),
    surfaceContainerHighest = Color(0xFFE6E0E9),
    error = Color(0xFFB3261E),
    onError = Color.White,
)

private val DefaultDarkColors = darkColorScheme(
    primary = Purple80,
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = PurpleGrey80,
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4A4458),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Pink80,
    onTertiary = Color(0xFF492532),
    tertiaryContainer = Color(0xFF633B48),
    onTertiaryContainer = Color(0xFFFFD8E4),
    background = Color(0xFF1C1B1F),
    onBackground = Color(0xFFE6E1E5),
    surface = Color(0xFF1C1B1F),
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = Color(0xFF49454F),
    onSurfaceVariant = Color(0xFFCAC4D0),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F),
    surfaceContainerLowest = Color(0xFF0F0D13),
    surfaceContainerLow = Color(0xFF1D1B20),
    surfaceContainer = Color(0xFF211F26),
    surfaceContainerHigh = Color(0xFF2B2930),
    surfaceContainerHighest = Color(0xFF36343B),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
)

private val WarmLightColors = lightColorScheme(
    primary = Color(0xFF9A452B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBD0),
    onPrimaryContainer = Color(0xFF3B0A00),
    secondary = Color(0xFF77574C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDBD0),
    onSecondaryContainer = Color(0xFF2C160F),
    tertiary = Color(0xFF7A5900),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDEA6),
    onTertiaryContainer = Color(0xFF271900),
    background = Color(0xFFFFF8F4),
    onBackground = Color(0xFF221A17),
    surface = Color(0xFFFFF8F4),
    onSurface = Color(0xFF221A17),
    surfaceVariant = Color(0xFFF5DED7),
    onSurfaceVariant = Color(0xFF53433F),
    outline = Color(0xFF85736E),
    outlineVariant = Color(0xFFD8C2BC),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFF3EA),
    surfaceContainer = Color(0xFFFBE9E0),
    surfaceContainerHigh = Color(0xFFF5E1D8),
    surfaceContainerHighest = Color(0xFFEED8CE),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
)

private val WarmDarkColors = darkColorScheme(
    primary = Color(0xFFFFB59F),
    onPrimary = Color(0xFF5F1600),
    primaryContainer = Color(0xFF7D2C12),
    onPrimaryContainer = Color(0xFFFFDBD0),
    secondary = Color(0xFFE7BDB0),
    onSecondary = Color(0xFF442A22),
    secondaryContainer = Color(0xFF5D4037),
    onSecondaryContainer = Color(0xFFFFDBD0),
    tertiary = Color(0xFFF5BD48),
    onTertiary = Color(0xFF412D00),
    tertiaryContainer = Color(0xFF5D4200),
    onTertiaryContainer = Color(0xFFFFDEA6),
    background = Color(0xFF1F1410),
    onBackground = Color(0xFFF1DFDA),
    surface = Color(0xFF1F1410),
    onSurface = Color(0xFFF1DFDA),
    surfaceVariant = Color(0xFF53433F),
    onSurfaceVariant = Color(0xFFD8C2BC),
    outline = Color(0xFFA08C87),
    outlineVariant = Color(0xFF5D4A44),
    surfaceContainerLowest = Color(0xFF140C09),
    surfaceContainerLow = Color(0xFF241712),
    surfaceContainer = Color(0xFF2B1D17),
    surfaceContainerHigh = Color(0xFF36251E),
    surfaceContainerHighest = Color(0xFF422E26),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val ContrastLightColors = lightColorScheme(
    primary = Color(0xFF000000),
    onPrimary = Color.White,
    primaryContainer = Color.White,
    onPrimaryContainer = Color.Black,
    secondary = Color.Black,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0F0F0),
    onSecondaryContainer = Color.Black,
    tertiary = Color.Black,
    onTertiary = Color.White,
    tertiaryContainer = Color.White,
    onTertiaryContainer = Color.Black,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF2F2F2),
    onSurfaceVariant = Color.Black,
    outline = Color.Black,
    outlineVariant = Color(0xFF666666),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF2F2F2),
    surfaceContainerHigh = Color(0xFFF2F2F2),
    surfaceContainerHighest = Color(0xFFE8E8E8),
    error = Color(0xFFB00020),
    onError = Color.White,
)

private val ContrastDarkColors = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    primaryContainer = Color.Black,
    onPrimaryContainer = Color.White,
    secondary = Color.White,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF1A1A1A),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFFFFFF00),
    onTertiary = Color.Black,
    tertiaryContainer = Color.Black,
    onTertiaryContainer = Color(0xFFFFFF00),
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF141414),
    onSurfaceVariant = Color.White,
    outline = Color.White,
    outlineVariant = Color(0xFF808080),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF141414),
    surfaceContainerHigh = Color(0xFF1A1A1A),
    surfaceContainerHighest = Color(0xFF222222),
    error = Color(0xFFFF8A80),
    onError = Color.Black,
)

private val DefaultSkin = ThaleiaSkin(
    lightColors = DefaultLightColors,
    darkColors = DefaultDarkColors,
    typography = Typography,
    shapes = Shapes(),
    icons = DefaultIcons,
    lightBackground = listOf(Color(0xFFFFFBFE), Color(0xFFF7F2FA)),
    darkBackground = listOf(Color(0xFF1C1B1F), Color(0xFF141218)),
)

private val WarmSkin = ThaleiaSkin(
    lightColors = WarmLightColors,
    darkColors = WarmDarkColors,
    typography = Typography.withStyle(FontFamily.Serif),
    shapes = Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(24.dp),
    ),
    icons = WarmIcons,
    lightBackground = listOf(Color(0xFFFFF3EA), Color(0xFFFBE6DD)),
    darkBackground = listOf(Color(0xFF2A1A14), Color(0xFF1A100D)),
)

private val HighContrastSkin = ThaleiaSkin(
    lightColors = ContrastLightColors,
    darkColors = ContrastDarkColors,
    typography = Typography.withStyle(FontFamily.SansSerif, FontWeight.SemiBold),
    shapes = Shapes(
        small = RoundedCornerShape(2.dp),
        medium = RoundedCornerShape(4.dp),
        large = RoundedCornerShape(6.dp),
    ),
    icons = ContrastIcons,
    lightBackground = listOf(Color.White, Color(0xFFF5F5F5)),
    darkBackground = listOf(Color.Black, Color(0xFF0A0A0A)),
)

fun skinDefinition(skin: AppSkin): ThaleiaSkin = when (skin) {
    AppSkin.DEFAULT -> DefaultSkin
    AppSkin.WARM -> WarmSkin
    AppSkin.HIGH_CONTRAST -> HighContrastSkin
}

val LocalSkin = staticCompositionLocalOf { WarmSkin }
