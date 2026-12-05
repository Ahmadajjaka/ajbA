package com.example.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppThemePalette

@Immutable
data class YawmiExtendedColors(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val goldAccent: Color,
    val lavenderAccent: Color,
    val mutedText: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val info: Color,
)

private data class PaletteBundle(
    val scheme: ColorScheme,
    val extended: YawmiExtendedColors,
)

private val MidnightNavyBundle = PaletteBundle(
    scheme = darkColorScheme(
        primary = ChampagneGold,
        onPrimary = MidnightNavy,
        primaryContainer = RoyalSlate,
        onPrimaryContainer = ChampagneGold,
        secondary = SoftLavender,
        onSecondary = MidnightNavy,
        secondaryContainer = Color(0xFF252D52),
        onSecondaryContainer = SoftLavender,
        tertiary = SageEmerald,
        onTertiary = MidnightNavy,
        background = MidnightNavy,
        onBackground = PearlWhite,
        surface = DeepIndigo,
        onSurface = PearlWhite,
        surfaceVariant = RoyalSlate,
        onSurfaceVariant = WarmTaupe,
        outline = Color(0xFF2E3860),
        error = RoseCoral,
        onError = MidnightNavy,
    ),
    extended = YawmiExtendedColors(
        isDark = true,
        bgTop = MidnightNavy,
        bgMid = DeepIndigo,
        bgBottom = Color(0xFF0E1429),
        glassSurface = DarkGlassSurface,
        glassBorder = DarkGlassHighlight,
        goldAccent = ChampagneGold,
        lavenderAccent = SoftLavender,
        mutedText = WarmTaupe,
        success = SageEmerald,
        warning = AmberSand,
        danger = RoseCoral,
        info = SkyMist,
    ),
)

private val PearlWhiteBundle = PaletteBundle(
    scheme = lightColorScheme(
        primary = IndigoInk,
        onPrimary = SoftAlabaster,
        primaryContainer = MutedLavender,
        onPrimaryContainer = IndigoInk,
        secondary = DeepBronzeGold,
        onSecondary = SoftAlabaster,
        secondaryContainer = Color(0xFFFAF0DC),
        onSecondaryContainer = Color(0xFF5D4312),
        tertiary = Color(0xFF1F9D74),
        onTertiary = SoftAlabaster,
        background = PearlWhite,
        onBackground = CharcoalInk,
        surface = SoftAlabaster,
        onSurface = CharcoalInk,
        surfaceVariant = MutedLavender,
        onSurfaceVariant = LightMutedText,
        outline = Color(0xFFD1D6E8),
        error = Color(0xFFD64C60),
        onError = SoftAlabaster,
    ),
    extended = YawmiExtendedColors(
        isDark = false,
        bgTop = PearlWhite,
        bgMid = Color(0xFFF0F2FA),
        bgBottom = Color(0xFFE7EBF7),
        glassSurface = LightGlassSurface,
        glassBorder = LightGlassHighlight,
        goldAccent = DeepBronzeGold,
        lavenderAccent = IndigoInk,
        mutedText = LightMutedText,
        success = Color(0xFF1F9D74),
        warning = Color(0xFFC9801F),
        danger = Color(0xFFD64C60),
        info = Color(0xFF2B7AC9),
    ),
)

private val OceanBlueBundle = PaletteBundle(
    scheme = darkColorScheme(
        primary = Color(0xFF6CD4FF),
        onPrimary = Color(0xFF042130),
        primaryContainer = Color(0xFF0E3752),
        onPrimaryContainer = Color(0xFF9EE6FF),
        secondary = Color(0xFF7AD9D1),
        onSecondary = Color(0xFF042623),
        secondaryContainer = Color(0xFF103F46),
        onSecondaryContainer = Color(0xFFA9EFE8),
        tertiary = ChampagneGold,
        onTertiary = Color(0xFF161306),
        background = Color(0xFF061626),
        onBackground = Color(0xFFF1F8FD),
        surface = Color(0xFF0B2239),
        onSurface = Color(0xFFF1F8FD),
        surfaceVariant = Color(0xFF12324F),
        onSurfaceVariant = Color(0xFF96B8D1),
        outline = Color(0xFF224B6E),
        error = RoseCoral,
        onError = Color(0xFF061626),
    ),
    extended = YawmiExtendedColors(
        isDark = true,
        bgTop = Color(0xFF051423),
        bgMid = Color(0xFF0B243B),
        bgBottom = Color(0xFF071B2E),
        glassSurface = Color(0xB80E2C47),
        glassBorder = Color(0x386CD4FF),
        goldAccent = Color(0xFF6CD4FF),
        lavenderAccent = Color(0xFF7AD9D1),
        mutedText = Color(0xFF96B8D1),
        success = SageEmerald,
        warning = AmberSand,
        danger = RoseCoral,
        info = Color(0xFF6CD4FF),
    ),
)

private val SoftLavenderBundle = PaletteBundle(
    scheme = lightColorScheme(
        primary = Color(0xFF5D46A6),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE9E2FB),
        onPrimaryContainer = Color(0xFF311F6B),
        secondary = Color(0xFF9E7037),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFF7ECE0),
        onSecondaryContainer = Color(0xFF563B19),
        tertiary = Color(0xFF2B8C75),
        onTertiary = Color(0xFFFFFFFF),
        background = Color(0xFFF7F4FD),
        onBackground = Color(0xFF1E1738),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1E1738),
        surfaceVariant = Color(0xFFECE6F8),
        onSurfaceVariant = Color(0xFF5E5480),
        outline = Color(0xFFD5CBEB),
        error = Color(0xFFD1455B),
        onError = Color(0xFFFFFFFF),
    ),
    extended = YawmiExtendedColors(
        isDark = false,
        bgTop = Color(0xFFF9F6FE),
        bgMid = Color(0xFFF1ECFC),
        bgBottom = Color(0xFFEAE2F8),
        glassSurface = Color(0xD4FFFFFF),
        glassBorder = Color(0x385D46A6),
        goldAccent = Color(0xFF8C6239),
        lavenderAccent = Color(0xFF5D46A6),
        mutedText = Color(0xFF5E5480),
        success = Color(0xFF248C6D),
        warning = Color(0xFFC2791D),
        danger = Color(0xFFD1455B),
        info = Color(0xFF3E6AC2),
    ),
)

private val ForestGreenBundle = PaletteBundle(
    scheme = darkColorScheme(
        primary = Color(0xFF7EE0B5),
        onPrimary = Color(0xFF062116),
        primaryContainer = Color(0xFF11392B),
        onPrimaryContainer = Color(0xFFA8F2CF),
        secondary = ChampagneGold,
        onSecondary = Color(0xFF1B1605),
        secondaryContainer = Color(0xFF2B3522),
        onSecondaryContainer = ChampagneGold,
        tertiary = Color(0xFF72B5F5),
        onTertiary = Color(0xFF071E26),
        background = Color(0xFF071914),
        onBackground = Color(0xFFEFF9F4),
        surface = Color(0xFF0E261E),
        onSurface = Color(0xFFEFF9F4),
        surfaceVariant = Color(0xFF16352B),
        onSurfaceVariant = Color(0xFF9AC2B0),
        outline = Color(0xFF265243),
        error = RoseCoral,
        onError = Color(0xFF071914),
    ),
    extended = YawmiExtendedColors(
        isDark = true,
        bgTop = Color(0xFF061611),
        bgMid = Color(0xFF0D261D),
        bgBottom = Color(0xFF091D16),
        glassSurface = Color(0xBA112D23),
        glassBorder = Color(0x387EE0B5),
        goldAccent = ChampagneGold,
        lavenderAccent = Color(0xFF7EE0B5),
        mutedText = Color(0xFF9AC2B0),
        success = Color(0xFF7EE0B5),
        warning = AmberSand,
        danger = RoseCoral,
        info = SkyMist,
    ),
)

private val WarmSandBundle = PaletteBundle(
    scheme = lightColorScheme(
        primary = Color(0xFF8C5D24),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFF3E4CE),
        onPrimaryContainer = Color(0xFF472C0C),
        secondary = Color(0xFF3E5C76),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE2ECF5),
        onSecondaryContainer = Color(0xFF1F3447),
        tertiary = Color(0xFF2F8467),
        onTertiary = Color(0xFFFFFFFF),
        background = Color(0xFFFAF5EC),
        onBackground = Color(0xFF2A2116),
        surface = Color(0xFFFFFDF9),
        onSurface = Color(0xFF2A2116),
        surfaceVariant = Color(0xFFF2E9DB),
        onSurfaceVariant = Color(0xFF736351),
        outline = Color(0xFFDFD2BE),
        error = Color(0xFFC94452),
        onError = Color(0xFFFFFFFF),
    ),
    extended = YawmiExtendedColors(
        isDark = false,
        bgTop = Color(0xFFFCF8F0),
        bgMid = Color(0xFFF6EFE2),
        bgBottom = Color(0xFFEEE4D3),
        glassSurface = Color(0xD8FFFDF8),
        glassBorder = Color(0x388C5D24),
        goldAccent = Color(0xFF9C692A),
        lavenderAccent = Color(0xFF3E5C76),
        mutedText = Color(0xFF736351),
        success = Color(0xFF248561),
        warning = Color(0xFFB56E18),
        danger = Color(0xFFC94452),
        info = Color(0xFF326D9E),
    ),
)

private val MidnightLuxuryBundle = PaletteBundle(
    scheme = darkColorScheme(
        primary = Color(0xFFF2CF7E),
        onPrimary = Color(0xFF14110B),
        primaryContainer = Color(0xFF2A241A),
        onPrimaryContainer = Color(0xFFF9E2A8),
        secondary = Color(0xFFD2B8FF),
        onSecondary = Color(0xFF171124),
        secondaryContainer = Color(0xFF231D34),
        onSecondaryContainer = Color(0xFFE8DBFF),
        tertiary = SageEmerald,
        onTertiary = Color(0xFF0A1612),
        background = Color(0xFF07080D),
        onBackground = Color(0xFFFAF7F0),
        surface = Color(0xFF10121B),
        onSurface = Color(0xFFFAF7F0),
        surfaceVariant = Color(0xFF1A1D2B),
        onSurfaceVariant = Color(0xFFB2AC9E),
        outline = Color(0xFF36332D),
        error = RoseCoral,
        onError = Color(0xFF07080D),
    ),
    extended = YawmiExtendedColors(
        isDark = true,
        bgTop = Color(0xFF06070B),
        bgMid = Color(0xFF11131E),
        bgBottom = Color(0xFF090A10),
        glassSurface = Color(0xC2141724),
        glassBorder = Color(0x40F2CF7E),
        goldAccent = Color(0xFFF2CF7E),
        lavenderAccent = Color(0xFFD2B8FF),
        mutedText = Color(0xFFB2AC9E),
        success = SageEmerald,
        warning = AmberSand,
        danger = RoseCoral,
        info = SkyMist,
    ),
)

val LocalYawmiColors = staticCompositionLocalOf { MidnightNavyBundle.extended }

enum class ThemeMode {
    DARK, LIGHT, SYSTEM
}

@Composable
fun YawmiTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    palette: AppThemePalette? = null,
    isArabic: Boolean = true,
    content: @Composable () -> Unit,
) {
    val resolvedPalette = palette ?: when (themeMode) {
        ThemeMode.DARK -> AppThemePalette.MIDNIGHT_NAVY
        ThemeMode.LIGHT -> AppThemePalette.PEARL_WHITE
        ThemeMode.SYSTEM -> if (isSystemInDarkTheme()) AppThemePalette.MIDNIGHT_NAVY else AppThemePalette.PEARL_WHITE
    }
    val bundle = when (resolvedPalette) {
        AppThemePalette.MIDNIGHT_NAVY -> MidnightNavyBundle
        AppThemePalette.PEARL_WHITE -> PearlWhiteBundle
        AppThemePalette.OCEAN_BLUE -> OceanBlueBundle
        AppThemePalette.SOFT_LAVENDER -> SoftLavenderBundle
        AppThemePalette.FOREST_GREEN -> ForestGreenBundle
        AppThemePalette.WARM_SAND -> WarmSandBundle
        AppThemePalette.MIDNIGHT_LUXURY -> MidnightLuxuryBundle
    }
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalYawmiColors provides bundle.extended,
        LocalLayoutDirection provides layoutDirection,
    ) {
        MaterialTheme(
            colorScheme = bundle.scheme,
            typography = buildYawmiTypography(isArabic),
            content = content,
        )
    }
}

@Composable
fun LuxuryAtmosphereBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalYawmiColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(colors.bgTop, colors.bgMid, colors.bgBottom)
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.lavenderAccent.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.12f),
                        radius = size.maxDimension * 0.55f,
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.goldAccent.copy(alpha = if (colors.isDark) 0.10f else 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.78f),
                        radius = size.maxDimension * 0.45f,
                    )
                )
            },
        content = content,
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color = LocalYawmiColors.current.glassSurface,
    borderColor: Color = LocalYawmiColors.current.glassBorder,
    tonalElevation: Dp = 2.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            tonalElevation = tonalElevation,
            shadowElevation = if (LocalYawmiColors.current.isDark) 8.dp else 3.dp,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            tonalElevation = tonalElevation,
            shadowElevation = if (LocalYawmiColors.current.isDark) 8.dp else 3.dp,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun CollapsibleAdvancedCard(
    title: String,
    subtitle: String = "",
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    headerModifier: Modifier = Modifier,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalYawmiColors.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "collapsible_chevron",
    )

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = headerModifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = colors.goldAccent,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (subtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = title,
                    tint = colors.lavenderAccent,
                    modifier = Modifier.rotate(rotation),
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(220)) + expandVertically(tween(240, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(220, easing = FastOutSlowInEasing)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content,
                )
            }
        }
    }
}

