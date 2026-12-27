package com.example.bookshelf.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class BookshelfPalette(
    val name: String,
    val swatch: Color,
    val light: ColorScheme,
    val dark: ColorScheme
)

private val ChampagnePalette = BookshelfPalette(
    name = "Champagne",
    swatch = Color(0xFFA07428),
    light = lightColorScheme(
        primary = Color(0xFF835B12),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDEA8),
        onPrimaryContainer = Color(0xFF2B1A00),
        secondary = Color(0xFF705B3E),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFCDFB9),
        onSecondaryContainer = Color(0xFF271904),
        tertiary = Color(0xFF536345),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFD6E8C2),
        onTertiaryContainer = Color(0xFF121F07),
        background = Color(0xFFFAF6F0),
        onBackground = Color(0xFF1F1B16),
        surface = Color(0xFFFAF6F0),
        onSurface = Color(0xFF1F1B16),
        surfaceVariant = Color(0xFFECE1D0),
        onSurfaceVariant = Color(0xFF4D4539),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF5EFE6),
        surfaceContainer = Color(0xFFEFE9DF),
        surfaceContainerHigh = Color(0xFFE9E2D7),
        surfaceContainerHighest = Color(0xFFE3DCD0),
        outline = Color(0xFF7E7568),
        outlineVariant = Color(0xFFD0C5B4),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002)
    ),
    dark = darkColorScheme(
        primary = Color(0xFFEEC170),
        onPrimary = Color(0xFF452E00),
        primaryContainer = Color(0xFF644300),
        onPrimaryContainer = Color(0xFFFFDEA8),
        secondary = Color(0xFFDFC39F),
        onSecondary = Color(0xFF3F2E14),
        secondaryContainer = Color(0xFF574428),
        onSecondaryContainer = Color(0xFFFCDFB9),
        tertiary = Color(0xFFBACCA7),
        onTertiary = Color(0xFF26351A),
        tertiaryContainer = Color(0xFF3C4C2F),
        onTertiaryContainer = Color(0xFFD6E8C2),
        background = Color(0xFF161310),
        onBackground = Color(0xFFEAE1D7),
        surface = Color(0xFF161310),
        onSurface = Color(0xFFEAE1D7),
        surfaceVariant = Color(0xFF4D4539),
        onSurfaceVariant = Color(0xFFD0C5B4),
        surfaceContainerLowest = Color(0xFF110E0B),
        surfaceContainerLow = Color(0xFF1E1A16),
        surfaceContainer = Color(0xFF231F1A),
        surfaceContainerHigh = Color(0xFF2D2822),
        surfaceContainerHighest = Color(0xFF38332C),
        outline = Color(0xFF998F80),
        outlineVariant = Color(0xFF4D4539),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6)
    )
)

private val TerracottaPalette = BookshelfPalette(
    name = "Terracotta",
    swatch = Color(0xFFB35F3E),
    light = lightColorScheme(
        primary = Color(0xFF9A4627),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDBD0),
        onPrimaryContainer = Color(0xFF380D00),
        secondary = Color(0xFF77574B),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFFDBD0),
        onSecondaryContainer = Color(0xFF2C150C),
        tertiary = Color(0xFF685E33),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFF1E2AC),
        onTertiaryContainer = Color(0xFF211B00),
        background = Color(0xFFFBF5F2),
        onBackground = Color(0xFF221A17),
        surface = Color(0xFFFBF5F2),
        onSurface = Color(0xFF221A17),
        surfaceVariant = Color(0xFFF3DDD6),
        onSurfaceVariant = Color(0xFF52433E),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF6EFEA),
        surfaceContainer = Color(0xFFF0E8E2),
        surfaceContainerHigh = Color(0xFFEAE1DB),
        surfaceContainerHighest = Color(0xFFE4DBD4),
        outline = Color(0xFF85736D),
        outlineVariant = Color(0xFFD7C2BB),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002)
    ),
    dark = darkColorScheme(
        primary = Color(0xFFFFB59C),
        onPrimary = Color(0xFF5A1C05),
        primaryContainer = Color(0xFF7B3014),
        onPrimaryContainer = Color(0xFFFFDBD0),
        secondary = Color(0xFFE7BEB0),
        onSecondary = Color(0xFF442A20),
        secondaryContainer = Color(0xFF5D4035),
        onSecondaryContainer = Color(0xFFFFDBD0),
        tertiary = Color(0xFFD4C692),
        onTertiary = Color(0xFF383008),
        tertiaryContainer = Color(0xFF50461E),
        onTertiaryContainer = Color(0xFFF1E2AC),
        background = Color(0xFF181210),
        onBackground = Color(0xFFEDE0DB),
        surface = Color(0xFF181210),
        onSurface = Color(0xFFEDE0DB),
        surfaceVariant = Color(0xFF52433E),
        onSurfaceVariant = Color(0xFFD7C2BB),
        surfaceContainerLowest = Color(0xFF120D0B),
        surfaceContainerLow = Color(0xFF211A17),
        surfaceContainer = Color(0xFF251E1B),
        surfaceContainerHigh = Color(0xFF302825),
        surfaceContainerHighest = Color(0xFF3B332F),
        outline = Color(0xFFA08D86),
        outlineVariant = Color(0xFF52433E),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6)
    )
)

private val SagePalette = BookshelfPalette(
    name = "Sage",
    swatch = Color(0xFF5A7354),
    light = lightColorScheme(
        primary = Color(0xFF42653E),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC3ECBA),
        onPrimaryContainer = Color(0xFF042104),
        secondary = Color(0xFF54634F),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD7E8CE),
        onSecondaryContainer = Color(0xFF121F0F),
        tertiary = Color(0xFF3A646F),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFBEEAF6),
        onTertiaryContainer = Color(0xFF001F27),
        background = Color(0xFFF6F9F3),
        onBackground = Color(0xFF191D17),
        surface = Color(0xFFF6F9F3),
        onSurface = Color(0xFF191D17),
        surfaceVariant = Color(0xFFDEE6D8),
        onSurfaceVariant = Color(0xFF42493F),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF0F4EC),
        surfaceContainer = Color(0xFFEAEFE6),
        surfaceContainerHigh = Color(0xFFE4E9E0),
        surfaceContainerHighest = Color(0xFFDFE4DA),
        outline = Color(0xFF727A6E),
        outlineVariant = Color(0xFFC2CABC),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002)
    ),
    dark = darkColorScheme(
        primary = Color(0xFFA7D09F),
        onPrimary = Color(0xFF143712),
        primaryContainer = Color(0xFF2B4D28),
        onPrimaryContainer = Color(0xFFC3ECBA),
        secondary = Color(0xFFBBCBB3),
        onSecondary = Color(0xFF273423),
        secondaryContainer = Color(0xFF3C4B38),
        onSecondaryContainer = Color(0xFFD7E8CE),
        tertiary = Color(0xFFA2CDD9),
        onTertiary = Color(0xFF013640),
        tertiaryContainer = Color(0xFF1F4C57),
        onTertiaryContainer = Color(0xFFBEEAF6),
        background = Color(0xFF121510),
        onBackground = Color(0xFFE1E5DC),
        surface = Color(0xFF121510),
        onSurface = Color(0xFFE1E5DC),
        surfaceVariant = Color(0xFF42493F),
        onSurfaceVariant = Color(0xFFC2CABC),
        surfaceContainerLowest = Color(0xFF0D0F0B),
        surfaceContainerLow = Color(0xFF1A1D18),
        surfaceContainer = Color(0xFF1E221C),
        surfaceContainerHigh = Color(0xFF292C26),
        surfaceContainerHighest = Color(0xFF343731),
        outline = Color(0xFF8C9487),
        outlineVariant = Color(0xFF42493F),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6)
    )
)

private val CocoaPalette = BookshelfPalette(
    name = "Cocoa",
    swatch = Color(0xFF7B5D47),
    light = lightColorScheme(
        primary = Color(0xFF6E503A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFF9DCC4),
        onPrimaryContainer = Color(0xFF261405),
        secondary = Color(0xFF6B5B50),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFF4DFD0),
        onSecondaryContainer = Color(0xFF241910),
        tertiary = Color(0xFF566246),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDAE7C4),
        onTertiaryContainer = Color(0xFF141E08),
        background = Color(0xFFFAF6F2),
        onBackground = Color(0xFF201A16),
        surface = Color(0xFFFAF6F2),
        onSurface = Color(0xFF201A16),
        surfaceVariant = Color(0xFFEDE0D5),
        onSurfaceVariant = Color(0xFF4E453D),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF5EFE9),
        surfaceContainer = Color(0xFFEFE8E1),
        surfaceContainerHigh = Color(0xFFE9E2DA),
        surfaceContainerHighest = Color(0xFFE3DCD4),
        outline = Color(0xFF80756C),
        outlineVariant = Color(0xFFD1C4B9),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002)
    ),
    dark = darkColorScheme(
        primary = Color(0xFFDCBFA8),
        onPrimary = Color(0xFF3E2613),
        primaryContainer = Color(0xFF553A25),
        onPrimaryContainer = Color(0xFFF9DCC4),
        secondary = Color(0xFFD7C3B5),
        onSecondary = Color(0xFF3A2E25),
        secondaryContainer = Color(0xFF52443A),
        onSecondaryContainer = Color(0xFFF4DFD0),
        tertiary = Color(0xFFBECAA9),
        onTertiary = Color(0xFF29341B),
        tertiaryContainer = Color(0xFF3F4A30),
        onTertiaryContainer = Color(0xFFDAE7C4),
        background = Color(0xFF161310),
        onBackground = Color(0xFFEBE1D8),
        surface = Color(0xFF161310),
        onSurface = Color(0xFFEBE1D8),
        surfaceVariant = Color(0xFF4E453D),
        onSurfaceVariant = Color(0xFFD1C4B9),
        surfaceContainerLowest = Color(0xFF110D0B),
        surfaceContainerLow = Color(0xFF1F1B17),
        surfaceContainer = Color(0xFF231F1B),
        surfaceContainerHigh = Color(0xFF2E2925),
        surfaceContainerHighest = Color(0xFF39342F),
        outline = Color(0xFF9A8F85),
        outlineVariant = Color(0xFF4E453D),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6)
    )
)

private val OceanPalette = BookshelfPalette(
    name = "Ocean",
    swatch = Color(0xFF3D6B7A),
    light = lightColorScheme(
        primary = Color(0xFF286375),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFB3EAFF),
        onPrimaryContainer = Color(0xFF001F29),
        secondary = Color(0xFF4C616B),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFCFE6F1),
        onSecondaryContainer = Color(0xFF071E26),
        tertiary = Color(0xFF5A5B7E),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFE0E0FF),
        onTertiaryContainer = Color(0xFF171937),
        background = Color(0xFFF5F8FA),
        onBackground = Color(0xFF171C1F),
        surface = Color(0xFFF5F8FA),
        onSurface = Color(0xFF171C1F),
        surfaceVariant = Color(0xFFDCE4E8),
        onSurfaceVariant = Color(0xFF40484C),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFEFF3F5),
        surfaceContainer = Color(0xFFE9EEF0),
        surfaceContainerHigh = Color(0xFFE3E8EA),
        surfaceContainerHighest = Color(0xFFDDE3E5),
        outline = Color(0xFF70787D),
        outlineVariant = Color(0xFFC0C8CC),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002)
    ),
    dark = darkColorScheme(
        primary = Color(0xFF93CEE2),
        onPrimary = Color(0xFF003544),
        primaryContainer = Color(0xFF044B5E),
        onPrimaryContainer = Color(0xFFB3EAFF),
        secondary = Color(0xFFB3CAD4),
        onSecondary = Color(0xFF1D333C),
        secondaryContainer = Color(0xFF344A53),
        onSecondaryContainer = Color(0xFFCFE6F1),
        tertiary = Color(0xFFC2C3EB),
        onTertiary = Color(0xFF2C2D4D),
        tertiaryContainer = Color(0xFF424465),
        onTertiaryContainer = Color(0xFFE0E0FF),
        background = Color(0xFF101416),
        onBackground = Color(0xFFDFE3E6),
        surface = Color(0xFF101416),
        onSurface = Color(0xFFDFE3E6),
        surfaceVariant = Color(0xFF40484C),
        onSurfaceVariant = Color(0xFFC0C8CC),
        surfaceContainerLowest = Color(0xFF0B0F11),
        surfaceContainerLow = Color(0xFF181C1F),
        surfaceContainer = Color(0xFF1C2023),
        surfaceContainerHigh = Color(0xFF262B2E),
        surfaceContainerHighest = Color(0xFF313538),
        outline = Color(0xFF8A9296),
        outlineVariant = Color(0xFF40484C),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6)
    )
)

private val DustyRosePalette = BookshelfPalette(
    name = "Dusty Rose",
    swatch = Color(0xFFA25F68),
    light = lightColorScheme(
        primary = Color(0xFF904954),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFD9DD),
        onPrimaryContainer = Color(0xFF3B0714),
        secondary = Color(0xFF76565A),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFFD9DD),
        onSecondaryContainer = Color(0xFF2C1519),
        tertiary = Color(0xFF775931),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDDB7),
        onTertiaryContainer = Color(0xFF291800),
        background = Color(0xFFFBF5F5),
        onBackground = Color(0xFF221A1B),
        surface = Color(0xFFFBF5F5),
        onSurface = Color(0xFF221A1B),
        surfaceVariant = Color(0xFFF3DDDF),
        onSurfaceVariant = Color(0xFF524344),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF6EFEF),
        surfaceContainer = Color(0xFFF0E8E9),
        surfaceContainerHigh = Color(0xFFEBE2E3),
        surfaceContainerHighest = Color(0xFFE5DCDE),
        outline = Color(0xFF847375),
        outlineVariant = Color(0xFFD6C2C4),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002)
    ),
    dark = darkColorScheme(
        primary = Color(0xFFFFB2BC),
        onPrimary = Color(0xFF581B27),
        primaryContainer = Color(0xFF74323D),
        onPrimaryContainer = Color(0xFFFFD9DD),
        secondary = Color(0xFFE6BDC1),
        onSecondary = Color(0xFF43292D),
        secondaryContainer = Color(0xFF5C3F43),
        onSecondaryContainer = Color(0xFFFFD9DD),
        tertiary = Color(0xFFE8BF90),
        onTertiary = Color(0xFF442B08),
        tertiaryContainer = Color(0xFF5D411C),
        onTertiaryContainer = Color(0xFFFFDDB7),
        background = Color(0xFF181213),
        onBackground = Color(0xFFEDE0E1),
        surface = Color(0xFF181213),
        onSurface = Color(0xFFEDE0E1),
        surfaceVariant = Color(0xFF524344),
        onSurfaceVariant = Color(0xFFD6C2C4),
        surfaceContainerLowest = Color(0xFF120D0E),
        surfaceContainerLow = Color(0xFF211A1B),
        surfaceContainer = Color(0xFF251E1F),
        surfaceContainerHigh = Color(0xFF302829),
        surfaceContainerHighest = Color(0xFF3B3233),
        outline = Color(0xFF9F8D8F),
        outlineVariant = Color(0xFF524344),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6)
    )
)

val BookshelfPalettes = listOf(
    ChampagnePalette,
    TerracottaPalette,
    SagePalette,
    CocoaPalette,
    OceanPalette,
    DustyRosePalette
)

val BookshelfTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.25.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp
    )
)

val BookshelfShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BookshelfTheme(
    darkTheme: Boolean,
    accentIndex: Int,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val palette = BookshelfPalettes[accentIndex.coerceIn(BookshelfPalettes.indices)]
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> palette.dark
        else -> palette.light
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = BookshelfTypography,
        shapes = BookshelfShapes,
        content = content
    )
}
