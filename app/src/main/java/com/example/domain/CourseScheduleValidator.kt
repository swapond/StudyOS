package com.example.domain

import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity

enum class ScheduleIssueSeverity {
    ERROR,
    WARNING,
}

data class ScheduleIssue(
    val slotIndex: Int,
    val severity: ScheduleIssueSeverity,
    val message: String,
)

object CourseScheduleValidator {

    /**
     * Validates that minimum attendance and safety target are within sensible bounds
     * and that safety target is never lower than the minimum requirement.
     */
    fun validateAttendancePolicy(
        minimumPercent: Int,
        targetPercent: Int,
    ): String? = when {
        minimumPercent !in 30..95 -> "Minimum requirement must be between 30% and 95%."
        targetPercent !in 30..99 -> "Safety target must be between 30% and 99%."
        targetPercent < minimumPercent -> "Safety target ($targetPercent%) cannot be below minimum ($minimumPercent%)."
        else -> null
    }

    /**
     * Validates that a single class slot ends strictly after it starts.
     */
    fun validateSlotTimeRange(startMinute: Int, endMinute: Int): String? = when {
        startMinute !in 0..(23 * 60 + 59) -> "Invalid start time."
        endMinute !in 1..(24 * 60) -> "Invalid end time."
        endMinute <= startMinute -> "End time must be after start time."
        else -> null
    }

    /**
     * Evaluates draft slots for invalid durations, exact duplicates within the course,
     * intra-course time overlaps, and genuine conflicts against other courses.
     */
    fun findScheduleIssues(
        draftSlots: List<ClassSlotEntity>,
        otherCourseSlots: List<Pair<CourseEntity, ClassSlotEntity>>,
    ): List<ScheduleIssue> {
        val issues = mutableListOf<ScheduleIssue>()

        draftSlots.forEachIndexed { idx, slot ->
            val rangeError = validateSlotTimeRange(slot.startMinuteOfDay, slot.endMinuteOfDay)
            if (rangeError != null) {
                issues.add(ScheduleIssue(idx, ScheduleIssueSeverity.ERROR, rangeError))
                return@forEachIndexed
            }

            // Check against other draft slots in this same course
            for (otherIdx in 0 until idx) {
                val other = draftSlots[otherIdx]
                if (other.dayOfWeek != slot.dayOfWeek) continue
                if (validateSlotTimeRange(other.startMinuteOfDay, other.endMinuteOfDay) != null) continue

                val isExactDuplicate =
                    other.startMinuteOfDay == slot.startMinuteOfDay &&
                        other.endMinuteOfDay == slot.endMinuteOfDay &&
                        other.sessionType == slot.sessionType

                if (isExactDuplicate) {
                    issues.add(
                        ScheduleIssue(
                            slotIndex = idx,
                            severity = ScheduleIssueSeverity.ERROR,
                            message = "Duplicate ${slot.sessionType.label.lowercase()} on ${dayOfWeekShort(slot.dayOfWeek)} (${formatTimeRange(slot.startMinuteOfDay, slot.endMinuteOfDay)}).",
                        ),
                    )
                } else if (timesOverlap(slot.startMinuteOfDay, slot.endMinuteOfDay, other.startMinuteOfDay, other.endMinuteOfDay)) {
                    issues.add(
                        ScheduleIssue(
                            slotIndex = idx,
                            severity = ScheduleIssueSeverity.WARNING,
                            message = "Overlaps another class in this course on ${dayOfWeekShort(slot.dayOfWeek)} (${formatTimeRange(other.startMinuteOfDay, other.endMinuteOfDay)}).",
                        ),
                    )
                }
            }

            // Check against other active courses' slots
            otherCourseSlots.forEach { (otherCourse, otherSlot) ->
                if (otherSlot.dayOfWeek == slot.dayOfWeek &&
                    timesOverlap(slot.startMinuteOfDay, slot.endMinuteOfDay, otherSlot.startMinuteOfDay, otherSlot.endMinuteOfDay)
                ) {
                    issues.add(
                        ScheduleIssue(
                            slotIndex = idx,
                            severity = ScheduleIssueSeverity.WARNING,
                            message = "Conflicts with ${otherCourse.code} (${formatTimeRange(otherSlot.startMinuteOfDay, otherSlot.endMinuteOfDay)}).",
                        ),
                    )
                }
            }
        }

        return issues
    }

    /**
     * Checks whether a single candidate slot conflicts or duplicates existing slots.
     */
    fun validateCandidateSlot(
        candidate: ClassSlotEntity,
        editingIndex: Int?,
        allDraftSlots: List<ClassSlotEntity>,
        otherCourseSlots: List<Pair<CourseEntity, ClassSlotEntity>>,
    ): Pair<String?, String?> {
        val rangeError = validateSlotTimeRange(candidate.startMinuteOfDay, candidate.endMinuteOfDay)
        if (rangeError != null) return rangeError to null

        allDraftSlots.forEachIndexed { idx, other ->
            if (idx == editingIndex || other.dayOfWeek != candidate.dayOfWeek) return@forEachIndexed
            val isExactDuplicate =
                other.startMinuteOfDay == candidate.startMinuteOfDay &&
                    other.endMinuteOfDay == candidate.endMinuteOfDay &&
                    other.sessionType == candidate.sessionType
            if (isExactDuplicate) {
                return "This exact class slot already exists in this course." to null
            }
            if (timesOverlap(candidate.startMinuteOfDay, candidate.endMinuteOfDay, other.startMinuteOfDay, other.endMinuteOfDay)) {
                return null to "Overlaps another slot in this course (${formatTimeRange(other.startMinuteOfDay, other.endMinuteOfDay)})."
            }
        }

        val crossConflict = otherCourseSlots.firstOrNull { (_, otherSlot) ->
            otherSlot.dayOfWeek == candidate.dayOfWeek &&
                timesOverlap(candidate.startMinuteOfDay, candidate.endMinuteOfDay, otherSlot.startMinuteOfDay, otherSlot.endMinuteOfDay)
        }
        val warning = crossConflict?.let { (c, s) ->
            "Conflicts with ${c.code} on ${dayOfWeekShort(s.dayOfWeek)} (${formatTimeRange(s.startMinuteOfDay, s.endMinuteOfDay)})."
        }
        return null to warning
    }

    fun timesOverlap(startA: Int, endA: Int, startB: Int, endB: Int): Boolean =
        startA < endB && startB < endA
}
