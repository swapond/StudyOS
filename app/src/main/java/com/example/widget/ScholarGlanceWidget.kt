package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.MainActivity
import com.example.data.local.TaskStatus
import com.example.domain.formatMinuteOfDay
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.first

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ScholarWidgetEntryPoint {
    fun scholarDao(): com.example.data.local.ScholarDao
}

class ScholarGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(context, ScholarWidgetEntryPoint::class.java)
        val dao = entryPoint.scholarDao()

        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val todayDow = today.dayOfWeek.value
        val nowMinutes = LocalTime.now().let { it.hour * 60 + it.minute }

        val courses = dao.observeAllActiveCourses().first().associateBy { it.id }
        val slotsToday = dao.observeAllClassSlots().first()
            .filter { it.dayOfWeek == todayDow && courses.containsKey(it.courseId) }
            .sortedBy { it.startMinuteOfDay }
        val nextClass = slotsToday.firstOrNull { it.endMinuteOfDay >= nowMinutes } ?: slotsToday.firstOrNull()
        val nextClassCourse = nextClass?.let { courses[it.courseId] }

        val pendingToday = dao.observeAllTasksWithSubtasks().first()
            .map { it.task }
            .filter {
                it.status != TaskStatus.DONE &&
                    (it.dueDateEpochDay == null || it.dueDateEpochDay <= todayEpoch)
            }
            .take(4)

        val dateHeader = today.format(DateTimeFormatter.ofPattern("EEE, MMM d"))

        provideContent {
            GlanceTheme {
                WidgetContent(
                    context = context,
                    dateHeader = dateHeader,
                    nextClassText = if (nextClass != null && nextClassCourse != null) {
                        "${nextClassCourse.code} · ${formatMinuteOfDay(nextClass.startMinuteOfDay)}"
                    } else {
                        "No more classes today"
                    },
                    tasks = pendingToday,
                )
            }
        }
    }
}

@Composable
private fun WidgetContent(
    context: Context,
    dateHeader: String,
    nextClassText: String,
    tasks: List<com.example.data.local.TaskEntity>,
) {
    val openAppIntent = Intent(context, MainActivity::class.java)
    val quickAddIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_OPEN_QUICK_ADD, true)
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(16.dp)
            .padding(14.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(openAppIntent)),
            ) {
                Text(
                    text = "Scholar OS · $dateHeader",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = nextClassText,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 12.sp,
                    ),
                )
            }
            Text(
                text = "+ Add",
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                modifier = GlanceModifier
                    .background(GlanceTheme.colors.primary)
                    .cornerRadius(10.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .clickable(actionStartActivity(quickAddIntent)),
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (tasks.isEmpty()) {
            Text(
                text = "All caught up for today",
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
                modifier = GlanceModifier.clickable(actionStartActivity(openAppIntent)),
            )
        } else {
            tasks.forEach { task ->
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "○",
                        style = TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = GlanceModifier
                            .padding(end = 8.dp)
                            .clickable(
                                actionRunCallback<ToggleTaskActionCallback>(
                                    actionParametersOf(TASK_ID_KEY to task.id),
                                ),
                            ),
                    )
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    Text(
                        text = task.title,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 13.sp,
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier
                            .defaultWeight()
                            .clickable(actionStartActivity(openAppIntent)),
                    )
                }
            }
        }
    }
}

private val TASK_ID_KEY = ActionParameters.Key<Long>("task_id")

class ToggleTaskActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val taskId = parameters[TASK_ID_KEY] ?: return
        val entryPoint = EntryPointAccessors.fromApplication(context, ScholarWidgetEntryPoint::class.java)
        val dao = entryPoint.scholarDao()
        val task = dao.getTaskById(taskId) ?: return
        dao.updateTask(
            task.copy(
                status = TaskStatus.DONE,
                completedAtMillis = System.currentTimeMillis(),
            ),
        )
        ScholarGlanceWidget().update(context, glanceId)
    }
}

class ScholarGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ScholarGlanceWidget()
}
