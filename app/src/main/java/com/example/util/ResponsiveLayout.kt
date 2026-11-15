package com.example.util

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Width-based responsive layout breakpoints for 320dp+ phones, 768dp tablets,
 * and 1440dp desktops/foldables.
 */
enum class ScreenWidthClass {
    NARROW_PHONE, // < 350.dp (e.g. 320dp small phone)
    PHONE,        // 350.dp .. 599.dp (e.g. 360dp / 390dp phones)
    TABLET,       // 600.dp .. 1023.dp (e.g. 768dp tablet)
    DESKTOP       // >= 1024.dp (e.g. 1440dp desktop / Chromebook)
}

object ResponsiveLayout {

    fun classifyWidth(maxWidth: Dp): ScreenWidthClass {
        return when {
            maxWidth < 350.dp -> ScreenWidthClass.NARROW_PHONE
            maxWidth < 600.dp -> ScreenWidthClass.PHONE
            maxWidth < 1024.dp -> ScreenWidthClass.TABLET
            else -> ScreenWidthClass.DESKTOP
        }
    }

    fun gridColumnsForWidth(maxWidth: Dp): Int {
        return when (classifyWidth(maxWidth)) {
            ScreenWidthClass.NARROW_PHONE -> 1
            ScreenWidthClass.PHONE -> 2
            ScreenWidthClass.TABLET -> 3
            ScreenWidthClass.DESKTOP -> 4
        }
    }

    fun horizontalPaddingForWidth(maxWidth: Dp): Dp {
        return when (classifyWidth(maxWidth)) {
            ScreenWidthClass.NARROW_PHONE -> 12.dp
            ScreenWidthClass.PHONE -> 16.dp
            ScreenWidthClass.TABLET -> 24.dp
            ScreenWidthClass.DESKTOP -> 32.dp
        }
    }

    val MaxCatalogWidth: Dp = 1200.dp
    val MaxDetailWidth: Dp = 920.dp
    val MaxReadingWidth: Dp = 760.dp
    val MaxDialogWidth: Dp = 540.dp
}
