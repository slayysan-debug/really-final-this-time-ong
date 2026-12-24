package com.akira.island.ui

import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.akira.island.core.Lang

/** Settings use the app language, which can differ from Android's system language. */
@Composable
internal fun settingsStrings(): Resources {
    val context = LocalContext.current
    val current = LocalConfiguration.current
    val locale = Lang.locale
    return remember(context, current, locale) {
        val configuration = Configuration(current).apply { setLocale(locale) }
        context.createConfigurationContext(configuration).resources
    }
}
