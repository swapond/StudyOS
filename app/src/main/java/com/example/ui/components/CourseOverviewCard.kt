package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.ScholarProgressBar
import com.example.core.designsystem.components.ScholarProgressRing
import com.example.domain.AttendanceAlertLevel
import com.example.domain.CriticalAlertEvaluator
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.CourseOverviewCardModel

/**
 * Reusable, neutral grouped course summary component.
 *
 * Color discipline:
 * - Course color is used strictly for course identity (dot & code) and syllabus progress.
 * - Normal attendance uses calm neutral black/gray; amber is reserved for imminent minimum risk,
 *   and red for attendance already below the configured minimum.
 */
@Composable
fun CourseOverviewCard(
    model: CourseOverviewCardModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    val courseColor = CourseColor.fromKey(model.course.colorKey).resolve(semantic.isDark)
    val alertLevel = CriticalAlertEvaluator.attendanceAlertLevel(model.attendance)
    val attendanceRingColor = when (alertLevel) {
        AttendanceAlertLevel.CRITICAL -> semantic.critical
        AttendanceAlertLevel.IMMINENT -> semantic.warning
        AttendanceAlertLevel.NONE -> if (model.attendance.countedTotal == 0) {
            semantic.secondaryText
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
        }
    }
    val attendanceTextColor = when (alertLevel) {
        AttendanceAlertLevel.CRITICAL -> semantic.critical
        AttendanceAlertLevel.IMMINENT -> semantic.warning
        AttendanceAlertLevel.NONE -> if (model.attendance.countedTotal == 0) {
            semantic.secondaryText
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    }

    val pendingTaskLabel = when (model.pendingTasksCount) {
        0 -> "No pending tasks"
        1 -> "1 task"
        else -> "${model.pendingTasksCount} tasks"
    }

    val gradeLabel = model.gradeSummary.letterGrade.takeIf { it.isNotBlank() && it != "N/A" }
        ?.let { "Grade: $it" }
        ?: "Grade: —"

    val borderStroke = BorderStroke(
        width = 0.6.dp,
        color = semantic.divider.copy(alpha = if (semantic.isDark) 0.55f else 0.68f),
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = borderStroke,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("course_card_${model.course.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    // Course code + credits with subtle identity dot
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(courseColor),
                        )
                        Text(
                            text = "${model.course.code} · ${model.course.credits} cr",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = courseColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Course title: 17sp semibold
                    Text(
                        text = model.course.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    // Next scheduled class only (replaces full weekly routine list)
                    if (!model.nextClassLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "Next: ${model.nextClassLabel}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = semantic.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Attendance ring (54dp) with percentage & clear Attendance label
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ScholarProgressRing(
                        progress = if (model.attendance.countedTotal == 0) {
                            0f
                        } else {
                            (model.attendance.currentPercent / 100f).coerceIn(0f, 1f)
                        },
                        size = 54.dp,
                        strokeWidth = 5.dp,
                        progressColor = attendanceRingColor,
                        trackColor = semantic.divider.copy(alpha = if (semantic.isDark) 0.55f else 0.72f),
                    ) {
                        Text(
                            text = if (model.attendance.countedTotal == 0) {
                                "—"
                            } else {
                                "${model.attendance.currentPercent.toInt()}%"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = attendanceTextColor,
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Attendance",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = semantic.tertiaryText,
                        maxLines = 1,
                    )
                }
            }

            // Syllabus progress with neutral background track & course color fill
            if (model.syllabusTotalCount > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                val progress = (model.syllabusDoneCount.toFloat() / model.syllabusTotalCount.toFloat()).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Syllabus",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = semantic.secondaryText,
                    )
                    Text(
                        text = "${model.syllabusDoneCount}/${model.syllabusTotalCount} topics",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = semantic.tertiaryText,
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                ScholarProgressBar(
                    progress = progress,
                    height = 5.dp,
                    progressColor = courseColor,
                    trackColor = semantic.neutralControlSurface,
                )
            }

            // Compact footer: pending tasks (pluralized) & current grade
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(
                thickness = 0.6.dp,
                color = semantic.divider.copy(alpha = if (semantic.isDark) 0.55f else 0.72f),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = pendingTaskLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.5.sp),
                    color = semantic.secondaryText,
                    modifier = Modifier.testTag("course_tasks_label_${model.course.id}"),
                )
                Text(
                    text = gradeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
