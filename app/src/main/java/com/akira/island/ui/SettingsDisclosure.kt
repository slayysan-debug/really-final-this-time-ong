package com.akira.island.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.invisibleToUser

internal val LocalDisclosureActionsEnabled = staticCompositionLocalOf { true }

@Composable
internal fun SettingsDisclosure(
    visible: Boolean,
    reduceEffects: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (reduceEffects) {
        if (visible) Column(Modifier.fillMaxWidth(), content = content)
        return
    }

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(230, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) + fadeIn(tween(175)),
        exit = shrinkVertically(tween(185, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) + fadeOut(tween(120)),
    ) {
        val enabled = visible && LocalDisclosureActionsEnabled.current
        val accessibility = if (enabled) Modifier else Modifier.clearAndSetSemantics { invisibleToUser() }
        CompositionLocalProvider(LocalDisclosureActionsEnabled provides enabled) {
            Column(Modifier.fillMaxWidth().then(accessibility), content = content)
        }
    }
}
