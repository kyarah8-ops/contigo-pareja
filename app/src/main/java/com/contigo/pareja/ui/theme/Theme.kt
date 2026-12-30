package com.contigo.pareja.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object ContigoColors {
    val CreamCanvas = Color(0xFFFDF8F5)
    val WarmLinen = Color(0xFFF7EDE6)
    val PureCard = Color(0xFFFFFFFF)
    val BlushTint = Color(0xFFFBEDE8)
    val Terracotta = Color(0xFFC26148)
    val TerracottaDeep = Color(0xFF9C4630)
    val SoftRose = Color(0xFFE0A296)
    val WarmGold = Color(0xFFC99850)
    val WarmGoldSoft = Color(0xFFF9EEDB)
    val SageLeaf = Color(0xFF648870)
    val SageSoft = Color(0xFFEAF2EC)
    val EspressoInk = Color(0xFF39231F)
    val MutedCocoa = Color(0xFF7B625D)
    val WarmBorder = Color(0xFFECDCD4)
    val SoftPlum = Color(0xFF7E4A5C)
}

private val LightColorScheme = lightColorScheme(
    primary = ContigoColors.Terracotta,
    onPrimary = Color.White,
    primaryContainer = ContigoColors.BlushTint,
    onPrimaryContainer = ContigoColors.TerracottaDeep,
    secondary = ContigoColors.SoftPlum,
    onSecondary = Color.White,
    secondaryContainer = ContigoColors.WarmLinen,
    onSecondaryContainer = ContigoColors.EspressoInk,
    tertiary = ContigoColors.SageLeaf,
    onTertiary = Color.White,
    tertiaryContainer = ContigoColors.SageSoft,
    onTertiaryContainer = Color(0xFF284532),
    background = ContigoColors.CreamCanvas,
    onBackground = ContigoColors.EspressoInk,
    surface = ContigoColors.PureCard,
    onSurface = ContigoColors.EspressoInk,
    surfaceVariant = ContigoColors.WarmLinen,
    onSurfaceVariant = ContigoColors.MutedCocoa,
    outline = ContigoColors.WarmBorder,
    outlineVariant = ContigoColors.WarmBorder
)

val ContigoTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        color = ContigoColors.EspressoInk
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        color = ContigoColors.EspressoInk
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        color = ContigoColors.EspressoInk
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = ContigoColors.EspressoInk
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = ContigoColors.EspressoInk
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = ContigoColors.EspressoInk
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = ContigoColors.EspressoInk
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = ContigoColors.MutedCocoa
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = ContigoColors.MutedCocoa
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun ContigoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = ContigoTypography,
        content = content
    )
}
