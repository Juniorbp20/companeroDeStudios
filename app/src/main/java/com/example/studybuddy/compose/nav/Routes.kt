package com.example.studybuddy.compose.nav

/** Rutas de navegación de la app Compose. */
object Routes {
    const val HOME = "home"
    const val TASKS = "tasks"
    const val FOCUS = "focus"
    /** Abre Enfoque y arranca el temporizador. No es un destino: lo traduce CompaneroApp. */
    const val FOCUS_START = "focus/start"
    const val AGENDA = "agenda"
    const val SUBJECTS = "subjects"
    const val SETTINGS = "settings"
    const val STATS = "stats"
    const val CALENDAR = "calendar"
    const val ACHIEVEMENTS = "achievements"
    const val ONBOARDING = "onboarding"

    const val TASK_NEW = "task/new"
    const val TASK_DETAIL = "task/{id}"
    const val TASK_EDIT = "task/{id}/edit"
    const val SUBJECT_DETAIL = "subject/{id}"

    fun taskDetail(id: Int) = "task/$id"
    fun taskEdit(id: Int) = "task/$id/edit"
    fun subjectDetail(id: Int) = "subject/$id"

    /** Pestañas de la barra inferior. */
    val TABS = listOf(HOME, TASKS, FOCUS, AGENDA, SUBJECTS)

    /** Rutas que un Intent externo (notificación, widget) puede pedir abrir. */
    fun fromExternal(value: String?): String? = when {
        value == null -> null
        value in TABS || value == FOCUS_START -> value
        value.startsWith("task/") -> value
        value in listOf(STATS, CALENDAR, ACHIEVEMENTS, SETTINGS) -> value
        else -> null
    }
}
