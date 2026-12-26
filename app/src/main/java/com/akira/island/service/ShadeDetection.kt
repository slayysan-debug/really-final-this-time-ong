package com.akira.island.service

internal object ShadeDetection {
    private val panelIds = setOf(
        "notification_panel",
        "notification_shade",
        "quick_settings_panel",
        "qs_panel",
        "qs_container",
        "notification_stack_scroller",
        "status_bar",
        "status_bar_container",
        "status_bar_window",
        "control_center",
        "miui_notification",
        "panel_view",
    )

    fun isPanel(viewId: String, className: String): Boolean {
        val id = viewId.substringAfterLast('/').lowercase()
        val cls = className.substringAfterLast('.').lowercase()
        return id in panelIds ||
            cls == "notificationshadewindowview" ||
            cls == "notificationpanelview" ||
            cls == "statusbarwindowview" ||
            cls == "collapsedstatusbarfragment" ||
            cls.contains("notificationshade") ||
            cls.contains("controlcenter")
    }
}
