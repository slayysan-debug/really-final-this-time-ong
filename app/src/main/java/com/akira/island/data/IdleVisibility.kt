package com.akira.island.data

import android.view.Display

/** Deadlines must still run for cards shown on an always-on display. */
internal fun shouldUpdateDeadlines(screenOn: Boolean, displayState: Int, hideOnAod: Boolean): Boolean = when (displayState) {
    Display.STATE_OFF -> false
    Display.STATE_DOZE, Display.STATE_DOZE_SUSPEND -> !hideOnAod
    else -> screenOn
}

/** Only a visible idle capsule can expire; never hide active cards, calibration or the lock screen. */
internal fun shouldTimeOutIdle(
    settings: IslandSettings,
    idle: Boolean,
    expanded: Boolean,
    calibrating: Boolean,
    screenOn: Boolean,
    keyguard: Boolean,
    shadeOpen: Boolean,
): Boolean = settings.enabled && settings.idleHideSec > 0 && !settings.hideIdle && idle && !expanded &&
    !calibrating && screenOn && !keyguard && !(settings.collapseOnShade && shadeOpen)
