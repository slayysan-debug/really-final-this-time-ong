package com.akira.island.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.akira.island.R

/** Inter — свободный шрифт, близкий к SF Pro на iPhone (лицензия OFL, docs/licenses/Inter-OFL.txt). */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun TextStyle.inter() = copy(fontFamily = Inter)

/** Shared type scale for lists, forms, navigation and dialogs across the app. */
val InterTypography: Typography = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.inter(),
        displayMedium = t.displayMedium.inter(),
        displaySmall = t.displaySmall.inter(),
        headlineLarge = t.headlineLarge.inter(),
        headlineMedium = t.headlineMedium.inter(),
        headlineSmall = t.headlineSmall.inter(),
        titleLarge = t.titleLarge.inter(),
        titleMedium = t.titleMedium.inter().copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
        titleSmall = t.titleSmall.inter().copy(fontSize = 15.sp, lineHeight = 20.sp),
        bodyLarge = t.bodyLarge.inter().copy(fontSize = 17.sp, lineHeight = 24.sp),
        bodyMedium = t.bodyMedium.inter().copy(fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = t.bodySmall.inter().copy(fontSize = 14.sp, lineHeight = 19.sp),
        labelLarge = t.labelLarge.inter(),
        labelMedium = t.labelMedium.inter().copy(fontSize = 13.sp, lineHeight = 18.sp),
        labelSmall = t.labelSmall.inter().copy(fontSize = 12.sp, lineHeight = 16.sp),
    )
}
