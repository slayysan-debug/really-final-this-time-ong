package com.akira.island.island

/** A scheduled alarm may occupy the main card only after an explicit selection. */
internal fun primaryWithPendingAlarm(acts: List<Act>, expanded: Boolean, focus: String?): Act {
    val first = acts.firstOrNull { it !is Act.AlarmA || expanded && focus == it.id }
        ?: acts.firstOrNull { it is Act.AlarmA }
        ?: Act.Idle
    val urgent = first.transient || first is Act.CallA && first.c.incoming || first is Act.TimerA && first.t.ringing
    return if (expanded && focus == Act.Idle.id && !urgent) Act.Idle else first
}

internal fun secondaryWithPendingAlarm(acts: List<Act>, primary: Act): Act? =
    acts.firstOrNull { !it.transient && it.id != primary.id }
