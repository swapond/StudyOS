package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.domain.AttendanceCalculator
import com.example.ui.screens.today.TodayScreen
import com.example.ui.theme.ScholarOsTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.TaskDashboardState
import com.example.ui.viewmodel.TodayClassItem
import com.example.ui.viewmodel.sortTodayClasses
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TodayClassesOrderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun makeItem(
        id: Long,
        code: String,
        startMinute: Int,
        status: AttendanceStatus? = null,
        markedAtMillis: Long? = null,
    ): TodayClassItem {
        val course = CourseEntity(
            id = id,
            semesterId = 1L,
            code = code,
            name = "Course $code",
        )
        val slot = ClassSlotEntity(
            id = id,
            courseId = id,
            dayOfWeek = 1,
            startMinuteOfDay = startMinute,
            endMinuteOfDay = startMinute + 60,
        )
        return TodayClassItem(
            course = course,
            slot = slot,
            todayStatus = status,
            attendanceSummary = AttendanceCalculator.calculate(
                records = emptyList(),
                targetPercent = 75,
                minimumPercent = 60,
            ),
            markedAtMillis = markedAtMillis,
        )
    }

    @Test
    fun `marked present or absent classes move to the end in selection order`() {
        val cs = makeItem(1L, "CS 301", startMinute = 9 * 60 + 30)
        val math = makeItem(2L, "MATH 240", startMinute = 11 * 60 + 15)
        val phys = makeItem(3L, "PHYS 101", startMinute = 14 * 60)

        // Initially chronological
        assertEquals(listOf(1L, 2L, 3L), sortTodayClasses(listOf(phys, cs, math)).map { it.slot.id })

        // Mark CS 301 Present -> moves to last
        val afterPresent = sortTodayClasses(
            listOf(
                cs.copy(todayStatus = AttendanceStatus.PRESENT, markedAtMillis = 1_000L),
                math,
                phys,
            ),
        )
        assertEquals(listOf(2L, 3L, 1L), afterPresent.map { it.slot.id })

        // Mark MATH 240 Absent -> moves to very last (after CS 301)
        val afterAbsent = sortTodayClasses(
            listOf(
                cs.copy(todayStatus = AttendanceStatus.PRESENT, markedAtMillis = 1_000L),
                math.copy(todayStatus = AttendanceStatus.ABSENT, markedAtMillis = 2_000L),
                phys,
            ),
        )
        assertEquals(listOf(3L, 1L, 2L), afterAbsent.map { it.slot.id })
    }

    @Test
    fun `tapping Present or Absent in TodayScreen moves the card after unmarked classes`() {
        var clock = 10_000L
        val initial = listOf(
            makeItem(1L, "CS 301", startMinute = 9 * 60 + 30),
            makeItem(2L, "MATH 240", startMinute = 11 * 60 + 15),
        )

        composeRule.setContent {
            var classes by remember { mutableStateOf(initial) }
            ScholarOsTheme(themeMode = ThemeMode.LIGHT) {
                TodayScreen(
                    state = TaskDashboardState(
                        todayClasses = classes,
                        isLoading = false,
                    ),
                    onOpenQuickAdd = {},
                    onToggleTask = {},
                    onOpenTaskDetail = {},
                    onSnoozeTaskTomorrow = {},
                    onStartFocusForTask = {},
                    onDeleteTask = {},
                    onLogClassAttendance = { _, slotId, status ->
                        clock += 1_000L
                        classes = classes.map { item ->
                            if (item.slot.id == slotId) {
                                item.copy(todayStatus = status, markedAtMillis = clock)
                            } else {
                                item
                            }
                        }
                    },
                    onOpenCourse = {},
                    onLoadSampleSemester = {},
                    onDismissWelcome = {},
                )
            }
        }

        // Initially CS 301 (slot 1) is to the left of MATH 240 (slot 2)
        val csInitialLeft = composeRule.onNodeWithTag("today_class_card_1").getUnclippedBoundsInRoot().left
        val mathInitialLeft = composeRule.onNodeWithTag("today_class_card_2").getUnclippedBoundsInRoot().left
        assertTrue("CS 301 should initially be before MATH 240", csInitialLeft < mathInitialLeft)

        // Tap Present on CS 301 -> MATH 240 moves ahead of CS 301
        composeRule.onNodeWithTag("today_class_present_1").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("today_class_card_2").assertIsDisplayed()
        val mathAfterPresentLeft = composeRule.onNodeWithTag("today_class_card_2").getUnclippedBoundsInRoot().left
        val csAfterPresentLeft = composeRule.onNodeWithTag("today_class_card_1").getUnclippedBoundsInRoot().left
        assertTrue("MATH 240 should be before CS 301 after marking CS 301 Present", mathAfterPresentLeft < csAfterPresentLeft)

        // Tap Absent on MATH 240 -> MATH 240 moves after CS 301 (to the very last position)
        composeRule.onNodeWithTag("today_class_absent_2").performClick()
        composeRule.waitForIdle()

        val csAfterAbsentLeft = composeRule.onNodeWithTag("today_class_card_1").getUnclippedBoundsInRoot().left
        val mathAfterAbsentLeft = composeRule.onNodeWithTag("today_class_card_2").getUnclippedBoundsInRoot().left
        assertTrue("CS 301 should be before MATH 240 after marking MATH 240 Absent last", csAfterAbsentLeft < mathAfterAbsentLeft)
    }
}
