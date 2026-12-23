package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
enum class SmartListKind(val title: String) {
    INBOX("Inbox"),
    NEXT_7_DAYS("Next 7 Days"),
    ALL_TASKS("All Tasks"),
}

sealed interface ScholarRoute {
    @Serializable data object Today : ScholarRoute
    @Serializable data object Calendar : ScholarRoute
    @Serializable data object Courses : ScholarRoute
    @Serializable data class CourseDetail(val courseId: Long, val initialTab: Int = 0) : ScholarRoute
    @Serializable data class Focus(val initialTaskId: Long = -1L, val initialCourseId: Long = -1L) : ScholarRoute
    @Serializable data object Inbox : ScholarRoute
    @Serializable data object Next7Days : ScholarRoute
    @Serializable data object AllTasks : ScholarRoute
    @Serializable data class SmartList(val kind: SmartListKind) : ScholarRoute
    @Serializable data object Matrix : ScholarRoute
    @Serializable data object Kanban : ScholarRoute
    @Serializable data object Exams : ScholarRoute
    @Serializable data object Analytics : ScholarRoute
    @Serializable data object Settings : ScholarRoute
    @Serializable data object CloudSync : ScholarRoute
    @Serializable data object DesignShowcase : ScholarRoute
}
