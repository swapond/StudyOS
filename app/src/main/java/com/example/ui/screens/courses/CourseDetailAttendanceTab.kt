package com.example.ui.screens.courses

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.GlassButton
import com.example.core.designsystem.components.GlassButtonStyle
import com.example.core.designsystem.components.ScholarFilterPill
import com.example.core.designsystem.components.ScholarGroupedCard
import com.example.core.designsystem.components.ScholarInsetDivider
import com.example.core.designsystem.components.ScholarProgressRing
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.domain.AttendanceHealth
import com.example.domain.CourseStudyIntelligence
import com.example.domain.formatEpochDayFull
import com.example.ui.components.ScholarCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.CourseDetailUiState

@Composable
fun CourseDetailAttendanceTab(
    state: CourseDetailUiState,
    listState: LazyListState,
    onOpenRecordAttendance: () -> Unit,
    onOpenBulkAttendance: () -> Unit,
    onEditAttendanceRecord: (AttendanceRecordEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    val att = state.attendanceSummary
    var statusFilter by remember { mutableStateOf<AttendanceStatus?>(null) }

    val monthGroups = remember(state.attendanceRecords, statusFilter) {
        CourseStudyIntelligence.groupAttendanceByMonth(state.attendanceRecords, statusFilter)
    }
    val slotMap = remember(state.slots) { state.slots.associateBy { it.id } }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (att != null) {
            item(key = "att_summary_card") {
                val healthColor = when (att.health) {
                    AttendanceHealth.SAFE -> semantic.success
                    AttendanceHealth.CAUTION -> semantic.warning
                    AttendanceHealth.CRITICAL -> semantic.critical
                    AttendanceHealth.NO_DATA -> semantic.secondaryText
                }
                val healthLabel = when (att.health) {
                    AttendanceHealth.SAFE -> "Safe"
                    AttendanceHealth.CAUTION -> "Caution"
                    AttendanceHealth.CRITICAL -> "Critical"
                    AttendanceHealth.NO_DATA -> "No Data"
                }

                ScholarCard(borderColor = healthColor.copy(alpha = 0.25f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Single prominent attendance ring (no duplicate linear bar)
                        ScholarProgressRing(
                            progress = if (att.countedTotal == 0) 0f else (att.currentPercent / 100f).coerceIn(0f, 1f),
                            size = 86.dp,
                            strokeWidth = 7.5.dp,
                            progressColor = healthColor,
                            trackColor = semantic.divider.copy(alpha = if (semantic.isDark) 0.55f else 0.72f),
                        ) {
                            Text(
                                text = if (att.countedTotal == 0) "—" else "${att.currentPercent.toInt()}%",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = healthColor,
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (att.countedTotal == 0) "No logs yet" else "${String.format("%.1f", att.currentPercent)}%",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                                StatusPill(text = healthLabel, color = healthColor)
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Minimum ${att.minimumPercent}% · Safety target ${att.targetPercent}%",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = semantic.secondaryText,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = att.guidanceText,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                                color = healthColor,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = semantic.divider.copy(alpha = 0.6f), thickness = 0.6.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Present / Absent / Held / Unmarked compact grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        AttendanceMetricCell(
                            label = "Present",
                            value = "${att.presentCount + att.excusedCount}",
                            color = semantic.success,
                        )
                        AttendanceMetricCell(
                            label = "Absent",
                            value = "${att.absentCount}",
                            color = semantic.critical,
                        )
                        AttendanceMetricCell(
                            label = "Held",
                            value = "${att.countedTotal}",
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        AttendanceMetricCell(
                            label = "Unmarked",
                            value = "${att.unmarkedCount}",
                            color = semantic.secondaryText,
                        )
                    }

                    if (att.countedTotal > 0) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = semantic.divider.copy(alpha = 0.6f), thickness = 0.6.dp)
                        Spacer(modifier = Modifier.height(10.dp))

                        // Next-class prediction & separate threshold allowance/recovery
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("If attend next", style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
                                Text(
                                    text = "${String.format("%.1f", att.predictedIfAttendNext)}%",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = semantic.success,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("If miss next", style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
                                Text(
                                    text = "${String.format("%.1f", att.predictedIfMissNext)}%",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (att.predictedIfMissNext < att.minimumPercent) semantic.critical else semantic.warning,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        val minLine = if (att.classesNeededForEligibility > 0) {
                            "Eligibility (${att.minimumPercent}%): attend next ${att.classesNeededForEligibility} ${if (att.classesNeededForEligibility == 1) "class" else "classes"}"
                        } else {
                            "Eligibility (${att.minimumPercent}%): can miss ${att.safeSkipsBeforeMinimum} ${if (att.safeSkipsBeforeMinimum == 1) "class" else "classes"}"
                        }
                        val targetLine = if (att.classesNeededToRecover > 0) {
                            "Safety (${att.targetPercent}%): attend next ${att.classesNeededToRecover} ${if (att.classesNeededToRecover == 1) "class" else "classes"}"
                        } else {
                            "Safety (${att.targetPercent}%): can miss ${att.safeSkipsRemaining} ${if (att.safeSkipsRemaining == 1) "class" else "classes"}"
                        }
                        Text(minLine, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = semantic.secondaryText)
                        Text(targetLine, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = semantic.secondaryText)
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassButton(
                            text = "Record Attendance",
                            onClick = onOpenRecordAttendance,
                            leadingIcon = Icons.Outlined.Add,
                            style = GlassButtonStyle.PRIMARY,
                            modifier = Modifier.weight(1f).testTag("record_attendance_button"),
                        )
                        GlassButton(
                            text = "Bulk",
                            onClick = onOpenBulkAttendance,
                            leadingIcon = Icons.Outlined.PlaylistAdd,
                            style = GlassButtonStyle.SECONDARY,
                            modifier = Modifier.testTag("bulk_attendance_button"),
                        )
                    }
                }
            }
        }

        if (state.attendanceRecords.isNotEmpty()) {
            item(key = "att_filter_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Attendance History",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ScholarFilterPill(
                            label = "All",
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                        )
                        AttendanceStatus.entries.forEach { st ->
                            ScholarFilterPill(
                                label = st.label,
                                selected = statusFilter == st,
                                onClick = { statusFilter = st },
                            )
                        }
                    }
                }
            }

            if (monthGroups.isEmpty()) {
                item(key = "att_filter_empty") {
                    Text(
                        text = "No ${statusFilter?.label?.lowercase().orEmpty()} records found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.secondaryText,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                    )
                }
            } else {
                monthGroups.forEach { group ->
                    item(key = "att_month_${group.yearMonth}") {
                        Text(
                            text = group.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp,
                            ),
                            color = semantic.secondaryText,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                        )
                    }
                    item(key = "att_group_${group.yearMonth}") {
                        ScholarGroupedCard {
                            group.records.forEachIndexed { idx, rec ->
                                val sColor = when (rec.status) {
                                    AttendanceStatus.PRESENT -> semantic.success
                                    AttendanceStatus.ABSENT -> semantic.critical
                                    AttendanceStatus.EXCUSED -> MaterialTheme.colorScheme.primary
                                    AttendanceStatus.CANCELLED -> semantic.secondaryText
                                }
                                val slot = rec.slotId?.let { slotMap[it] }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .clickable { onEditAttendanceRecord(rec) }
                                        .testTag("attendance_row_${rec.id}")
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(sColor),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formatEpochDayFull(rec.dateEpochDay),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        val detail = buildString {
                                            if (slot != null) append(slot.sessionType.label)
                                            if (rec.note.isNotBlank()) {
                                                if (isNotEmpty()) append(" · ")
                                                append(rec.note)
                                            }
                                        }
                                        if (detail.isNotBlank()) {
                                            Text(
                                                text = detail,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                                color = semantic.secondaryText,
                                            )
                                        }
                                    }
                                    Text(
                                        text = rec.status.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = sColor,
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Edit attendance record",
                                        tint = semantic.tertiaryText,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                if (idx < group.records.lastIndex) {
                                    ScholarInsetDivider(startIndent = 37.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceMetricCell(
    label: String,
    value: String,
    color: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            color = LocalScholarColors.current.secondaryText,
        )
    }
}
