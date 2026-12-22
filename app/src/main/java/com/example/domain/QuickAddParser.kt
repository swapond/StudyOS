package com.example.domain

import com.example.data.local.CourseEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.temporal.TemporalAdjusters

data class ParsedQuickAdd(
    val cleanedTitle: String,
    val dueDateEpochDay: Long? = null,
    val dueMinuteOfDay: Int? = null,
    val priority: TaskPriority? = null,
    val taskType: TaskType? = null,
    val matchedCourse: CourseEntity? = null,
    val tokensMatched: List<String> = emptyList(),
)

object QuickAddParser {

    fun parse(
        input: String,
        courses: List<CourseEntity>,
        today: LocalDate = LocalDate.now(),
    ): ParsedQuickAdd {
        if (input.isBlank()) return ParsedQuickAdd("")

        var working = " $input "
        val tokens = mutableListOf<String>()
        var dueDate: Long? = null
        var dueMinute: Int? = null
        var priority: TaskPriority? = null
        var taskType: TaskType? = null
        var matchedCourse: CourseEntity? = null

        // 1. Priority markers (!high, !1, !med, !medium, !2, !low, !3)
        val priorityRegex = Regex("""\s!(high|urgent|1|med|medium|2|low|3)\b""", RegexOption.IGNORE_CASE)
        priorityRegex.find(working)?.let { m ->
            val key = m.groupValues[1].lowercase()
            val parsedPriority = when (key) {
                "high", "urgent", "1" -> TaskPriority.HIGH
                "med", "medium", "2" -> TaskPriority.MEDIUM
                "low", "3" -> TaskPriority.LOW
                else -> null
            }
            if (parsedPriority != null) {
                priority = parsedPriority
                tokens += "Priority: ${parsedPriority.label}"
                working = working.replaceFirst(m.value, " ")
            }
        }

        // 2. Task type hashtags (#lab, #assignment, #reading, #exam, #revision, #prep)
        val typeRegex = Regex("""\s#(lab|assignment|hw|reading|exam|revision|prep)\b""", RegexOption.IGNORE_CASE)
        typeRegex.find(working)?.let { m ->
            val key = m.groupValues[1].lowercase()
            val parsedType = when (key) {
                "lab" -> TaskType.LAB
                "assignment", "hw" -> TaskType.ASSIGNMENT
                "reading" -> TaskType.READING
                "exam", "revision" -> TaskType.EXAM_REVISION
                "prep" -> TaskType.LECTURE_PREP
                else -> null
            }
            if (parsedType != null) {
                taskType = parsedType
                tokens += parsedType.label
                working = working.replaceFirst(m.value, " ")
            }
        }

        // 3. Match course by code (exact or spaceless, e.g. CS301 or CS 301)
        for (course in courses) {
            val normalizedCode = course.code.replace(" ", "")
            val codePattern = Regex("""\b(${Regex.escape(course.code)}|${Regex.escape(normalizedCode)})\b""", RegexOption.IGNORE_CASE)
            val match = codePattern.find(working)
            if (match != null) {
                matchedCourse = course
                tokens += course.code
                // Keep course code in title if it reads naturally, or strip? Keeping clean prefix looks great or stripping?
                // Stripping standalone tag keeps task title concise while chip shows the course!
                working = working.replaceFirst(match.value, " ")
                break
            }
        }

        // 4. Relative & named dates
        val inDaysRegex = Regex("""\bin\s+(\d{1,2})\s+days?\b""", RegexOption.IGNORE_CASE)
        inDaysRegex.find(working)?.let { m ->
            val days = m.groupValues[1].toLongOrNull()
            if (days != null) {
                dueDate = today.plusDays(days).toEpochDay()
                tokens += "In $days days"
                working = working.replaceFirst(m.value, " ")
            }
        }

        if (dueDate == null) {
            val relDateRegex = Regex("""\b(today|tod|tomorrow|tmr|tom|next week)\b""", RegexOption.IGNORE_CASE)
            relDateRegex.find(working)?.let { m ->
                when (m.groupValues[1].lowercase()) {
                    "today", "tod" -> {
                        dueDate = today.toEpochDay()
                        tokens += "Today"
                    }
                    "tomorrow", "tmr", "tom" -> {
                        dueDate = today.plusDays(1).toEpochDay()
                        tokens += "Tomorrow"
                    }
                    "next week" -> {
                        dueDate = today.plusWeeks(1).toEpochDay()
                        tokens += "Next week"
                    }
                }
                working = working.replaceFirst(m.value, " ")
            }
        }

        if (dueDate == null) {
            val weekdayRegex = Regex(
                """\b(next\s+)?(mon|monday|tue|tuesday|wed|wednesday|thu|thursday|fri|friday|sat|saturday|sun|sunday)\b""",
                RegexOption.IGNORE_CASE,
            )
            weekdayRegex.find(working)?.let { m ->
                val isNext = m.groupValues[1].isNotBlank()
                val dow = parseDayOfWeek(m.groupValues[2])
                if (dow != null) {
                    var target = today.with(TemporalAdjusters.nextOrSame(dow))
                    if (isNext && target == today) target = target.plusWeeks(1)
                    if (isNext && target.isBefore(today.plusDays(7))) {
                        // "next fri" when today is mon -> still upcoming or next week; keep intuitive next occurrence
                    }
                    dueDate = target.toEpochDay()
                    tokens += dow.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
                    working = working.replaceFirst(m.value, " ")
                }
            }
        }

        if (dueDate == null) {
            val monthDayRegex = Regex(
                """\b(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)\s+(\d{1,2})\b""",
                RegexOption.IGNORE_CASE,
            )
            monthDayRegex.find(working)?.let { m ->
                val month = parseMonth(m.groupValues[1])
                val day = m.groupValues[2].toIntOrNull()
                if (month != null && day != null && day in 1..month.length(today.isLeapYear)) {
                    var date = LocalDate.of(today.year, month, day)
                    if (date.isBefore(today)) date = date.plusYears(1)
                    dueDate = date.toEpochDay()
                    tokens += "${m.groupValues[1].replaceFirstChar { it.uppercase() }} $day"
                    working = working.replaceFirst(m.value, " ")
                }
            }
        }

        // 5. Time parsing: 5pm, 5:30pm, 14:30, 9:15 am
        val amPmRegex = Regex("""\b(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b""", RegexOption.IGNORE_CASE)
        amPmRegex.find(working)?.let { m ->
            val rawHour = m.groupValues[1].toIntOrNull()
            val minute = m.groupValues[2].toIntOrNull() ?: 0
            val amPm = m.groupValues[3].lowercase()
            if (rawHour != null && rawHour in 1..12 && minute in 0..59) {
                val hour24 = when {
                    amPm == "am" && rawHour == 12 -> 0
                    amPm == "pm" && rawHour < 12 -> rawHour + 12
                    else -> rawHour
                }
                val minuteVal = hour24 * 60 + minute
                dueMinute = minuteVal
                tokens += formatMinuteOfDay(minuteVal)
                working = working.replaceFirst(m.value, " ")
            }
        }

        if (dueMinute == null) {
            val militaryRegex = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)\b""")
            militaryRegex.find(working)?.let { m ->
                val h = m.groupValues[1].toIntOrNull()
                val min = m.groupValues[2].toIntOrNull()
                if (h != null && min != null) {
                    val minuteVal = h * 60 + min
                    dueMinute = minuteVal
                    tokens += formatMinuteOfDay(minuteVal)
                    working = working.replaceFirst(m.value, " ")
                }
            }
        }

        // If time was specified without date, assume Today
        if (dueMinute != null && dueDate == null) {
            dueDate = today.toEpochDay()
        }

        val cleaned = working.replace(Regex("""\s+"""), " ").trim()
        return ParsedQuickAdd(
            cleanedTitle = cleaned.ifEmpty { input.trim() },
            dueDateEpochDay = dueDate,
            dueMinuteOfDay = dueMinute,
            priority = priority,
            taskType = taskType,
            matchedCourse = matchedCourse,
            tokensMatched = tokens,
        )
    }

    private fun parseDayOfWeek(text: String): DayOfWeek? = when (text.lowercase().take(3)) {
        "mon" -> DayOfWeek.MONDAY
        "tue" -> DayOfWeek.TUESDAY
        "wed" -> DayOfWeek.WEDNESDAY
        "thu" -> DayOfWeek.THURSDAY
        "fri" -> DayOfWeek.FRIDAY
        "sat" -> DayOfWeek.SATURDAY
        "sun" -> DayOfWeek.SUNDAY
        else -> null
    }

    private fun parseMonth(text: String): Month? = when (text.lowercase().take(3)) {
        "jan" -> Month.JANUARY
        "feb" -> Month.FEBRUARY
        "mar" -> Month.MARCH
        "apr" -> Month.APRIL
        "may" -> Month.MAY
        "jun" -> Month.JUNE
        "jul" -> Month.JULY
        "aug" -> Month.AUGUST
        "sep" -> Month.SEPTEMBER
        "oct" -> Month.OCTOBER
        "nov" -> Month.NOVEMBER
        "dec" -> Month.DECEMBER
        else -> null
    }
}
