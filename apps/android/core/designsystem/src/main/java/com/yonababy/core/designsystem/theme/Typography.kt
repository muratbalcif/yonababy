package com.yonababy.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp

val Display = TextStyle(fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold)
val HeroTitle = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold)
val ScreenTitle = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold)
val SectionTitle = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)
val CardTitle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
val BodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal)
val Body = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal)
val BodySmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal)
val ButtonLabel = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
val Caption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)
val BadgeLabel = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold)

/** Ana sayfa ölçeği. */
val HomeBrand = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
val HomeGreeting = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
val HomeWeekNumber = TextStyle(fontSize = 50.sp, lineHeight = 54.sp, fontWeight = FontWeight.ExtraBold)
val HomeWeekUnit = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold)
val BabyWeekTitle = TextStyle(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold)
val BabyMeasure = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
val HomeSectionTitle = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
val HomeLabel = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)

/** Okuma ekranındaki Arapça ayet. Satır aralığı hareke için gövdeden geniş tutulur. */
val ArabicBody = TextStyle(
    fontSize = 22.sp,
    lineHeight = 36.sp,
    fontWeight = FontWeight.Normal,
    textDirection = TextDirection.Rtl,
)

/** Gebelik haftası. Display ile aynı ölçü. */
val WeekNumber = Display

/** Profil ve özet sayıları. ScreenTitle ile aynı ölçü. */
val StatValue = ScreenTitle

/** Zikir sayacı. Gövde ölçeğinin dışında kalır. */
val DhikrCounter = TextStyle(fontSize = 64.sp, lineHeight = 72.sp, fontWeight = FontWeight.SemiBold)

/** Bildirim noktası. 16 dp dairenin içinde kalır. */
val NotificationBadge = TextStyle(fontSize = 9.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold)

val PrimaryButtonLabel = ButtonLabel
val SecondaryButtonLabel = ButtonLabel
val QuietLinkLabel = ButtonLabel
val ToolbarTitle = ScreenTitle
val RowLabel = CardTitle
val RowChevron = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal)

fun TextStyle.readingScale(scale: Float): TextStyle =
    if (scale == 1f) this else copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)

val YonababyTypography = Typography(
    displayLarge = Display,
    displayMedium = Display,
    displaySmall = Display,
    headlineLarge = HeroTitle,
    headlineMedium = HeroTitle,
    headlineSmall = SectionTitle,
    titleLarge = ScreenTitle,
    titleMedium = CardTitle,
    titleSmall = ButtonLabel,
    bodyLarge = BodyLarge,
    bodyMedium = Body,
    bodySmall = BodySmall,
    labelLarge = ButtonLabel,
    labelMedium = Caption,
    labelSmall = BadgeLabel,
)
