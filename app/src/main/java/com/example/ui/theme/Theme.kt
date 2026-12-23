package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class ChatterPalette(
    val outgoingBubble: Color,
    val outgoingBubbleText: Color,
    val incomingBubble: Color,
    val incomingBubbleText: Color,
    val chatMeta: Color,
    val readTick: Color,
    val onlineDot: Color,
    val unreadBadge: Color,
    val chatWallpaperScrim: Color,
    val isDark: Boolean
)

val LocalChatterPalette = staticCompositionLocalOf {
    ChatterPalette(
        outgoingBubble = OutgoingBubbleLight,
        outgoingBubbleText = OutgoingBubbleTextLight,
        incomingBubble = IncomingBubbleLight,
        incomingBubbleText = IncomingBubbleTextLight,
        chatMeta = ChatMetaLight,
        readTick = ReadTickBlue,
        onlineDot = OnlineGreen,
        unreadBadge = UnreadBadgeEmerald,
        chatWallpaperScrim = Color(0x28ECE9E2),
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = TealSecondary,
    onSecondary = TealOnSecondary,
    secondaryContainer = TealSecondaryContainer,
    onSecondaryContainer = TealOnSecondaryContainer,
    tertiary = MintTertiary,
    onTertiary = MintOnTertiary,
    tertiaryContainer = MintTertiaryContainer,
    onTertiaryContainer = MintOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ErrorRed,
    errorContainer = ErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = MintTertiary,
    onTertiary = MintOnTertiary,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFF87171),
    errorContainer = ErrorContainerDark
)

val ChatterShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ChatterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val palette = if (darkTheme) {
        ChatterPalette(
            outgoingBubble = OutgoingBubbleDark,
            outgoingBubbleText = OutgoingBubbleTextDark,
            incomingBubble = IncomingBubbleDark,
            incomingBubbleText = IncomingBubbleTextDark,
            chatMeta = ChatMetaDark,
            readTick = Color(0xFF53BDEB),
            onlineDot = OnlineGreen,
            unreadBadge = Color(0xFF00A884),
            chatWallpaperScrim = Color(0xEA0B141A),
            isDark = true
        )
    } else {
        ChatterPalette(
            outgoingBubble = OutgoingBubbleLight,
            outgoingBubbleText = OutgoingBubbleTextLight,
            incomingBubble = IncomingBubbleLight,
            incomingBubbleText = IncomingBubbleTextLight,
            chatMeta = ChatMetaLight,
            readTick = ReadTickBlue,
            onlineDot = OnlineGreen,
            unreadBadge = UnreadBadgeEmerald,
            chatWallpaperScrim = Color(0x18ECE9E2),
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalChatterPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ChatterShapes,
            content = content
        )
    }
}

object ChatterThemeExtras {
    val palette: ChatterPalette
        @Composable get() = LocalChatterPalette.current
}
