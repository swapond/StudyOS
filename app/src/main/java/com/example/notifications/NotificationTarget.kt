package com.example.notifications

import android.content.Intent

sealed interface NotificationTarget {
    data object Today : NotificationTarget
    data object Focus : NotificationTarget
    data class Course(val id: Long) : NotificationTarget
    data class Exam(val id: Long) : NotificationTarget
    data class Task(val id: Long) : NotificationTarget

    fun applyTo(intent: Intent) {
        when (this) {
            Today -> intent.putExtra(EXTRA_NAV_TARGET, "today")
            Focus -> intent.putExtra(EXTRA_NAV_TARGET, "focus")
            is Course -> intent.putExtra(EXTRA_NAV_TARGET, "course").putExtra(EXTRA_TARGET_ID, id)
            is Exam -> intent.putExtra(EXTRA_NAV_TARGET, "exam").putExtra(EXTRA_TARGET_ID, id)
            is Task -> intent.putExtra(EXTRA_NAV_TARGET, "task").putExtra(EXTRA_TARGET_ID, id)
        }
    }

    companion object {
        const val EXTRA_NAV_TARGET = "extra_nav_target"
        const val EXTRA_TARGET_ID = "extra_target_id"

        fun fromIntent(intent: Intent?): NotificationTarget? {
            val target = intent?.getStringExtra(EXTRA_NAV_TARGET) ?: return null
            return when (target) {
                "today" -> Today
                "focus" -> Focus
                "course" -> intent.targetId()?.let(::Course)
                "exam" -> intent.targetId()?.let(::Exam)
                "task" -> intent.targetId()?.let(::Task)
                else -> null
            }
        }

        private fun Intent.targetId(): Long? {
            if (!hasExtra(EXTRA_TARGET_ID)) return null
            return getLongExtra(EXTRA_TARGET_ID, -1L).takeIf { it > 0L }
        }
    }
}
