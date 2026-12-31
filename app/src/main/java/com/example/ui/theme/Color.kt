package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// NOVA-1.0 Official Brand Palette
val NovaNavy = Color(0xFF071B49)
val NovaNavyDeep = Color(0xFF041030)
val NovaNavyContainer = Color(0xFFDCE7FA)
val NovaOnNavyContainer = Color(0xFF071B49)

val NovaRoyalBlue = Color(0xFF155EEF)
val NovaSky = NovaRoyalBlue
val NovaCyan = Color(0xFF22D3EE)
val NovaSkyLight = NovaCyan
val NovaSkyContainer = Color(0xFFDBF4FF)
val NovaOnSkyContainer = Color(0xFF073B59)

val NovaGold = Color(0xFFF5B942)
val NovaGoldContainer = Color(0xFFFEF3C7)
val NovaOnGoldContainer = Color(0xFF6B4500)

val NovaTeal = Color(0xFF0891B2)
val NovaTealContainer = Color(0xFFCFFAFE)

val NovaBackgroundLight = Color(0xFFF6F9FF)
val NovaSurfaceLight = Color(0xFFFFFFFF)
val NovaSurfaceVariantLight = Color(0xFFECF2FA)
val NovaOutlineLight = Color(0xFFD2DDF0)
val NovaOutlineVariantLight = Color(0xFFE3EAF7)
val NovaTextPrimaryLight = Color(0xFF071B49)
val NovaTextSecondaryLight = Color(0xFF475569)

// NOVA-1.0 Dark Palette — Deep Navy Night, Royal Blue, Cyan & Gold
val NovaBackgroundDark = Color(0xFF04102B)
val NovaSurfaceDark = Color(0xFF091D48)
val NovaSurfaceVariantDark = Color(0xFF102A61)
val NovaOutlineDark = Color(0xFF214282)
val NovaOutlineVariantDark = Color(0xFF17326A)
val NovaPrimaryDark = Color(0xFF7CB4FF)
val NovaOnPrimaryDark = Color(0xFF041538)
val NovaPrimaryContainerDark = Color(0xFF103070)
val NovaOnPrimaryContainerDark = Color(0xFFDBEAFE)
val NovaSecondaryDark = NovaCyan
val NovaSecondaryContainerDark = Color(0xFF0A3954)
val NovaOnSecondaryContainerDark = Color(0xFFCFFAFE)
val NovaTextPrimaryDark = Color(0xFFFFFFFF)
val NovaTextSecondaryDark = Color(0xFFB3C5E5)

// Semantic Status & Card Accents (light mode defaults)
val NovaSuccess = Color(0xFF059669)
val NovaSuccessContainer = Color(0xFFD1FAE5)
val NovaWarning = Color(0xFFB45309)
val NovaWarningContainer = Color(0xFFFEF3C7)
val NovaDanger = Color(0xFFDC2626)
val NovaDangerContainer = Color(0xFFFEE2E2)
val NovaPurple = Color(0xFF155EEF)
val NovaPurpleContainer = Color(0xFFDCE7FA)
val NovaCyanContainer = Color(0xFFCFFAFE)

@Immutable
data class NovaSemanticColors(
    val navyCardBg: Color,
    val navyCardIcon: Color,
    val skyCardBg: Color,
    val skyCardIcon: Color,
    val cyanCardBg: Color,
    val cyanCardIcon: Color,
    val videoCardBg: Color,
    val videoCardIcon: Color,
    val goldCardBg: Color,
    val goldCardIcon: Color,
    val successBg: Color,
    val successFg: Color,
    val warningBg: Color,
    val warningFg: Color,
    val dangerBg: Color,
    val dangerFg: Color,
    val unreadBadgeBg: Color,
    val unreadBadgeFg: Color
)

val LightNovaSemanticColors = NovaSemanticColors(
    navyCardBg = NovaNavyContainer,
    navyCardIcon = NovaNavy,
    skyCardBg = NovaSkyContainer,
    skyCardIcon = NovaRoyalBlue,
    cyanCardBg = NovaCyanContainer,
    cyanCardIcon = Color(0xFF0E7490),
    videoCardBg = Color(0xFFE0E7FF),
    videoCardIcon = NovaRoyalBlue,
    goldCardBg = NovaGoldContainer,
    goldCardIcon = NovaOnGoldContainer,
    successBg = NovaSuccessContainer,
    successFg = Color(0xFF047857),
    warningBg = NovaWarningContainer,
    warningFg = NovaWarning,
    dangerBg = NovaDangerContainer,
    dangerFg = NovaDanger,
    unreadBadgeBg = Color(0xFFB45309),
    unreadBadgeFg = Color.White
)

val DarkNovaSemanticColors = NovaSemanticColors(
    navyCardBg = Color(0xFF143678),
    navyCardIcon = Color(0xFFA8CCFF),
    skyCardBg = Color(0xFF0E3963),
    skyCardIcon = Color(0xFF7AD7FF),
    cyanCardBg = Color(0xFF0B4052),
    cyanCardIcon = NovaCyan,
    videoCardBg = Color(0xFF193572),
    videoCardIcon = Color(0xFF93C5FD),
    goldCardBg = Color(0xFF3E2D0B),
    goldCardIcon = NovaGold,
    successBg = Color(0xFF0A3D2F),
    successFg = Color(0xFF6EE7B7),
    warningBg = Color(0xFF422C08),
    warningFg = Color(0xFFFCD34D),
    dangerBg = Color(0xFF4C1419),
    dangerFg = Color(0xFFFCA5A5),
    unreadBadgeBg = NovaGold,
    unreadBadgeFg = NovaNavyDeep
)
