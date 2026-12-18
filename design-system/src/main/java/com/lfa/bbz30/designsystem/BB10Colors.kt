package com.lfa.bbz30.designsystem

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class BB10ThemeMode(val label: String, val shortLabel: String) {
    DARK("Acristalado Oscuro", "Oscuro"),
    LIGHT("Acristalado Claro", "Claro")
}

data class BB10SemanticPalette(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val card: Color,
    val cardElevated: Color,
    val unreadRowBg: Color,
    val selectedRowBg: Color,
    val headerStart: Color,
    val headerEnd: Color,
    val actionBarBg: Color,
    val divider: Color,
    val bevel: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val frameFooterBg: Color,
    val frameFooterTop: Color,
    val frameFooterInk: Color,
    val frameFooterBorder: Color,
    val glassWindowShell: Color,
    val glassWindowRim: Color,
    val glassHighlight: Color,
    val inputBg: Color,
    val inputBorder: Color,
    val accent: Color,
    val accentPressed: Color
)

/**
 * Exact BlackBerry PlayBook Tablet OS 2.1 Color System unified into the Launcher & Apps:
 * - Translucent Smoked-Glass (`Acristalado`) chrome, dock, app tray, and window frames
 * - PlayBook Cyan (#00A8E8) & Royal Blue (#1E7CC8) accents
 * - PlayBook 2-Panel Calculator Petrol-Teal, Serrated Yellow Tape, Graphite & Espresso LCD tokens
 * - GroovyNotes Spiral Notebook Cream, Ochre & Colored Tab tokens
 */
object PlayBookColors {
    // 1. Smoked-Glass Window & Launcher Chrome (`Transparente Acristalado`)
    val BezelBlack = Color(0xFF07090D)
    val GlassObsidian = Color(0xBF0E131B)
    val GlassSlate = Color(0x9E1D2532)
    val GlassDockTop = Color(0x8F2D3746)
    val GlassDockBottom = Color(0xBA0F131B)
    val GlassCardFooterTop = Color(0x9E3A4454)
    val GlassCardFooterBottom = Color(0xC2171C24)
    val GlassRimLight = Color(0x66FFFFFF)
    val GlassBorderOuter = Color(0x9998A8BD)

    // 2. Brushed Anodized Silver / Aluminum App Chrome
    val SilverChassisTop = Color(0xFFD6DCE4)
    val SilverChassisMid = Color(0xFFC2CAD4)
    val SilverChassisBottom = Color(0xFFACB6C2)
    val ChromeToolbarTop = Color(0xFFEDF1F6)
    val ChromeToolbarBottom = Color(0xFFD0D7E1)
    val ChromeBevelHighlight = Color(0xFFFFFFFF)
    val ChromeBevelShadow = Color(0xFF8C96A4)

    // 3. Light Paper & Content Surfaces
    val PaperWhite = Color(0xFFFFFFFF)
    val PaperOffWhite = Color(0xFFF3F6FA)
    val SidebarSilver = Color(0xFFE5EAF0)
    val SidebarSelectedBlue = Color(0xFFD2E6F9)
    val LightBorder = Color(0xFFC0CAD6)
    val HairlineSilver = Color(0xFFD7DFE8)

    // 4. PlayBook Calculator 2-Panel Palette (02_calculadora_playbook.jpg)
    val CalcPetrolTop = Color(0xFF0C72A3)
    val CalcPetrolMid = Color(0xFF066290)
    val CalcPetrolBottom = Color(0xFF00527A)
    val CalcPetrolDeboss = Color(0xFF044466)
    val CalcPetrolHighlight = Color(0xFF399BC8)
    val CalcPaperRollHeader = Color(0xFFF3F6F8)
    val CalcPaperYellowTop = Color(0xFFF6E8B8)
    val CalcPaperYellowMid = Color(0xFFF0E0AD)
    val CalcPaperYellowBottom = Color(0xFFEAD79C)
    val CalcPaperRule = Color(0xFFD9C382)
    val CalcGraphiteTop = Color(0xFF4C5057)
    val CalcGraphiteBottom = Color(0xFF383C42)
    val CalcChannelDark = Color(0xFF1E2126)
    val CalcLcdTop = Color(0xFF3B322E)
    val CalcLcdBottom = Color(0xFF2A2320)

    // Legacy / Secondary LCD Mode Accents (Converter & Tip)
    val LcdSageTop = Color(0xFFDCE6D3)
    val LcdSageBottom = Color(0xFFC4D3B8)
    val LcdInkDark = Color(0xFF1A221B)
    val LcdInkMuted = Color(0xFF536355)

    // 5. GroovyNotes Spiral Notebook Palette (03_groovynotes_cuaderno.jpg)
    val GroovyCreamPage = Color(0xFFF5E5C0)
    val GroovyCreamDark = Color(0xFFEAD3A3)
    val GroovyMonthOchre = Color(0xFFD9A86C)
    val GroovyMonthOchreDark = Color(0xFFC69255)
    val GroovySelectedRow = Color(0xFFE5BE82)
    val GroovyRuledLine = Color(0xFFD5E6F5)
    val GroovyTabOrange = Color(0xFFF05A1A)
    val GroovyTabLavender = Color(0xFF9EA6DF)
    val GroovyTabPink = Color(0xFFD94A8C)
    val GroovyTabPurple = Color(0xFF8C3B9E)
    val GroovyTabGreen = Color(0xFF4CA64C)

    // 6. Signature PlayBook Accents
    val PlayBookCyan = Color(0xFF00A8E8)
    val PlayBookCyanGlow = Color(0x4000A8E8)
    val PlayBookRoyalBlue = Color(0xFF1E7CC8)
    val PlayBookBlueDeep = Color(0xFF0E4B82)
    val PlayBookOrange = Color(0xFFEB831C)
    val AmberOrangeTop = Color(0xFFF69320)
    val PlayBookRed = Color(0xFFD93B3E)
    val PlayBookEmerald = Color(0xFF239B56)
    val PlayBookAmber = Color(0xFFE6A117)

    // 7. Typography Tokens
    val InkPrimary = Color(0xFF161B22)
    val InkSecondary = Color(0xFF4D5866)
    val InkMuted = Color(0xFF7D8897)
    val TextBright = Color(0xFFF4F7FB)
    val TextSilver = Color(0xFFAAB4C0)
    val TextDim = Color(0xFF6F7A87)
}

object BB10Colors {
    val CanvasBlack = PlayBookColors.BezelBlack
    // Translucent PlayBook Smoked-Glass Dark Tokens
    val SurfaceDark = Color(0xD40E131B)
    val SurfaceElevated = Color(0xCC171E2A)
    val CardSurface = Color(0xC71B2330)
    val CardSurfaceHigh = Color(0xD6242E3E)
    val HairlineDivider = Color(0x478FA4BF)
    val MetallicBevel = Color(0x739FB2C9)
    val ElectricBlue = PlayBookColors.PlayBookCyan
    val ElectricBluePressed = PlayBookColors.PlayBookRoyalBlue
    val ElectricBlueGlow = PlayBookColors.PlayBookCyanGlow
    val TextPrimary = PlayBookColors.TextBright
    val TextSecondary = PlayBookColors.TextSilver
    val TextMuted = PlayBookColors.TextDim
    val AlertRed = PlayBookColors.PlayBookRed
    val StatusGreen = Color(0xFF2ECC71)
    val AmberAccent = PlayBookColors.PlayBookAmber

    // Translucent PlayBook Frosted-Crystal Light Tokens
    val LightCanvas = Color(0xDCEAF0F7)
    val LightSurface = Color(0xEBFFFFFF)
    val LightSubtle = Color(0xD9DDE6F0)
    val LightDivider = Color(0x99B6C4D4)
    val LightInkPrimary = PlayBookColors.InkPrimary
    val LightInkSecondary = PlayBookColors.InkSecondary
    val LightInkMuted = PlayBookColors.InkMuted
    val BB10Orange = PlayBookColors.PlayBookOrange
    val BB10CoralRed = PlayBookColors.PlayBookRed
}

private val DarkSmokedGlassPalette = BB10SemanticPalette(
    isDark = true,
    canvas = Color(0xB80A0E15),          // Translucent smoked obsidian letting PlayBook wallpaper shine through!
    surface = Color(0xC9121822),         // Smoked dark glass sheet
    surfaceSubtle = Color(0xB31B2331),   // Frosted smoked slate pill
    card = Color(0xC419212E),            // Smoked glass card
    cardElevated = Color(0xD4222C3D),
    unreadRowBg = Color(0xC210273B),     // PlayBook cyan-tinted smoked glass unread row
    selectedRowBg = Color(0xD116344D),
    headerStart = Color(0xCC273140),     // PlayBook smoked-glass header top
    headerEnd = Color(0xD9121720),       // PlayBook smoked-glass header bottom
    actionBarBg = Color(0xCC10151E),     // Translucent smoked-glass action bar
    divider = Color(0x4098ACC4),
    bevel = Color(0x6B9FB4CC),
    inkPrimary = PlayBookColors.TextBright,
    inkSecondary = Color(0xFFB4C0CE),
    inkMuted = Color(0xFF7D8B9B),
    frameFooterBg = PlayBookColors.GlassCardFooterBottom,
    frameFooterTop = PlayBookColors.GlassCardFooterTop,
    frameFooterInk = Color(0xFFF4F8FC),
    frameFooterBorder = Color(0x73B8CAE0),
    glassWindowShell = Color(0xA6161D28),
    glassWindowRim = Color(0x8CA4B8CF),
    glassHighlight = Color(0x52FFFFFF),
    inputBg = Color(0xB80E131B),
    inputBorder = Color(0x668EA3BC),
    accent = PlayBookColors.PlayBookCyan,
    accentPressed = PlayBookColors.PlayBookRoyalBlue
)

private val LightCrystalGlassPalette = BB10SemanticPalette(
    isDark = false,
    canvas = Color(0xD4E8EFF7),          // Frosted PlayBook ice-silver glass letting wallpaper tint through!
    surface = Color(0xE8F9FBFE),
    surfaceSubtle = Color(0xD9DCE5F0),
    card = Color(0xEBFFFFFF),
    cardElevated = Color(0xF2FFFFFF),
    unreadRowBg = Color(0xE0DCF0FD),
    selectedRowBg = Color(0xEBD0EAFC),
    headerStart = Color(0xEDFFFFFF),     // PlayBook brushed chrome-glass light header
    headerEnd = Color(0xDED4DDE8),
    actionBarBg = Color(0xE3DCE4EE),
    divider = Color(0x8CB5C3D3),
    bevel = Color(0xB3FFFFFF),
    inkPrimary = PlayBookColors.InkPrimary,
    inkSecondary = PlayBookColors.InkSecondary,
    inkMuted = PlayBookColors.InkMuted,
    frameFooterBg = Color(0xCCD4DFEC),
    frameFooterTop = Color(0xE6F7FAFE),
    frameFooterInk = PlayBookColors.InkPrimary,
    frameFooterBorder = Color(0xB3FFFFFF),
    glassWindowShell = Color(0xCCE6EEF7),
    glassWindowRim = Color(0xCCFFFFFF),
    glassHighlight = Color(0x88FFFFFF),
    inputBg = Color(0xF0FFFFFF),
    inputBorder = Color(0xFFB4C2D2),
    accent = PlayBookColors.PlayBookRoyalBlue,
    accentPressed = PlayBookColors.PlayBookBlueDeep
)

object BB10ThemeState {
    private const val PREFS_NAME = "z30_system_theme_prefs"
    private const val KEY_MODE = "bb10_theme_mode"

    var mode by mutableStateOf(BB10ThemeMode.DARK)
        private set

    private var initialized = false

    val isDark: Boolean
        get() = mode == BB10ThemeMode.DARK

    val palette: BB10SemanticPalette
        get() = if (mode == BB10ThemeMode.DARK) DarkSmokedGlassPalette else LightCrystalGlassPalette

    fun initialize(context: Context) {
        if (initialized) return
        initialized = true
        runCatching {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saved = sp.getString(KEY_MODE, BB10ThemeMode.DARK.name) ?: BB10ThemeMode.DARK.name
            mode = runCatching { BB10ThemeMode.valueOf(saved) }.getOrDefault(BB10ThemeMode.DARK)
        }
    }

    fun setThemeMode(context: Context, newMode: BB10ThemeMode) {
        mode = newMode
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_MODE, newMode.name)
                .apply()
        }
    }

    fun toggleThemeMode(context: Context) {
        val next = if (mode == BB10ThemeMode.DARK) BB10ThemeMode.LIGHT else BB10ThemeMode.DARK
        setThemeMode(context, next)
    }
}

object PlayBookTypography {
    val HeroNumber = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        color = PlayBookColors.TextBright
    )
    val WindowTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        color = PlayBookColors.InkPrimary
    )
    val PanelTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        color = PlayBookColors.InkPrimary
    )
    val SectionCap = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.0.sp,
        color = PlayBookColors.PlayBookRoyalBlue
    )
    val Body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        color = PlayBookColors.InkPrimary
    )
    val Caption = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = PlayBookColors.InkSecondary
    )
}

object BB10Typography {
    val DisplayHero = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 42.sp,
        lineHeight = 46.sp,
        color = BB10Colors.TextPrimary
    )
    val ScreenTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.2).sp,
        color = BB10Colors.TextPrimary
    )
    val SectionHeader = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 1.1.sp,
        color = PlayBookColors.PlayBookCyan
    )
    val BodyPrimary = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = BB10Colors.TextPrimary
    )
    val BodySecondary = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = BB10Colors.TextSecondary
    )
    val ActionLabel = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        color = BB10Colors.TextPrimary
    )
}

private val BB10DarkColorScheme = darkColorScheme(
    primary = PlayBookColors.PlayBookCyan,
    onPrimary = Color.Black,
    secondary = PlayBookColors.PlayBookRoyalBlue,
    onSecondary = Color.White,
    background = PlayBookColors.BezelBlack,
    onBackground = PlayBookColors.TextBright,
    surface = BB10Colors.SurfaceDark,
    onSurface = PlayBookColors.TextBright,
    surfaceVariant = BB10Colors.CardSurface,
    onSurfaceVariant = PlayBookColors.TextSilver,
    outline = BB10Colors.HairlineDivider,
    error = PlayBookColors.PlayBookRed,
    onError = Color.White
)

private val BB10LightColorScheme = lightColorScheme(
    primary = PlayBookColors.PlayBookRoyalBlue,
    onPrimary = Color.White,
    secondary = PlayBookColors.PlayBookCyan,
    onSecondary = Color.White,
    background = PlayBookColors.PaperOffWhite,
    onBackground = PlayBookColors.InkPrimary,
    surface = PlayBookColors.PaperWhite,
    onSurface = PlayBookColors.InkPrimary,
    surfaceVariant = PlayBookColors.SidebarSilver,
    onSurfaceVariant = PlayBookColors.InkSecondary,
    outline = PlayBookColors.LightBorder,
    error = PlayBookColors.PlayBookRed,
    onError = Color.White
)

private val BB10ComposeTypography = Typography(
    displayLarge = BB10Typography.DisplayHero,
    titleLarge = BB10Typography.ScreenTitle,
    titleSmall = BB10Typography.SectionHeader,
    bodyLarge = BB10Typography.BodyPrimary,
    bodyMedium = BB10Typography.BodySecondary,
    labelSmall = BB10Typography.ActionLabel
)

@Composable
fun BB10Theme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        BB10ThemeState.initialize(context)
        Z30WallpaperState.initialize(context)
    }
    val scheme = if (BB10ThemeState.isDark) BB10DarkColorScheme else BB10LightColorScheme
    MaterialTheme(
        colorScheme = scheme,
        typography = BB10ComposeTypography,
        content = content
    )
}
