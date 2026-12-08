package com.example.balaghat_app.ui.navigation

object BalaghatRoutes {
    const val HOME = "home"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val REPORT_EDITOR = "report_editor"
    const val REPORT_DETAIL = "report_detail"
    const val SETTINGS_TYPES = "settings_types"
    const val SETTINGS_SOURCES = "settings_sources"
    const val SETTINGS_PRIMARY_SOURCES = "settings_primary_sources"
    const val SETTINGS_CLASSIFICATIONS = "settings_classifications"
    const val SETTINGS_THEME = "settings_theme"
    const val SETTINGS_LANGUAGE = "settings_language"
    const val SETTINGS_WEEK_START = "settings_week_start"
    const val SETTINGS_DISPLAY_EDITOR = "settings_display_editor"
    const val SETTINGS_SHARE_TEMPLATE = "settings_share_template"
    const val SETTINGS_BACKUP = "settings_backup"
    const val SETTINGS_TRASH = "settings_trash"
    const val SETTINGS_PERMISSIONS = "settings_permissions"
    const val SETTINGS_APP_LOCK = "settings_app_lock"
    const val SETTINGS_ABOUT = "settings_about"

    const val ARG_REPORT_ID = "reportId"
    const val ARG_INITIAL_DATE = "initialDate"

    fun reportEditorRoute(reportId: Long? = null, initialDateMillis: Long? = null): String {
        val params = buildList {
            if (reportId != null) add("$ARG_REPORT_ID=$reportId")
            if (initialDateMillis != null) add("$ARG_INITIAL_DATE=$initialDateMillis")
        }
        return if (params.isEmpty()) REPORT_EDITOR else "$REPORT_EDITOR?${params.joinToString("&")}"
    }

    fun reportDetailRoute(reportId: Long): String = "$REPORT_DETAIL/$reportId"
}
