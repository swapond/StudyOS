package com.example.ui.screens.courses

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.GlassButton
import com.example.core.designsystem.components.GlassButtonStyle
import com.example.data.local.ClassSlotEntity
import com.example.ui.components.CourseOverviewCard
import com.example.ui.components.NeedsAttentionSection
import com.example.ui.components.ScholarEmptyState
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.CoursesUiState

@Composable
fun CoursesScreen(
    state: CoursesUiState,
    onOpenCourseDetail: (Long) -> Unit,
    onCreateCourse: (
        code: String,
        name: String,
        credits: Float,
        colorKey: String,
        attendanceMinimumPercent: Int,
        attendanceTargetPercent: Int,
        slots: List<ClassSlotEntity>,
    ) -> Unit,
    onLoadSampleSemester: () -> Unit,
    onSelectSemester: (Long) -> Unit = {},
    onCreateSemester: (String) -> Unit = {},
    openAddCourseSignal: Int = 0,
    onConsumeAddCourseSignal: () -> Unit = {},
    onOpenCourseDetailTab: (Long, Int) -> Unit = { id, _ -> onOpenCourseDetail(id) },
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    var showAddSheet by remember { mutableStateOf(false) }
    var semesterMenuExpanded by remember { mutableStateOf(false) }
    var showNewSemesterDialog by remember { mutableStateOf(false) }
    var newSemesterName by remember { mutableStateOf("") }

    // Open Add Course sheet when the single shell-level floating '+' FAB is tapped on Courses
    LaunchedEffect(openAddCourseSignal) {
        if (openAddCourseSignal > 0) {
            showAddSheet = true
            onConsumeAddCourseSignal()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            // Generous bottom inset ensures the last course card and attendance ring scroll fully above floating nav & FAB
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 66.dp, bottom = 164.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "courses_header") {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                    Text(
                        text = "Courses",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 34.sp,
                            lineHeight = 38.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // Compact semester selector
                    Box {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { semesterMenuExpanded = true }
                                .testTag("semester_selector_button")
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = state.activeSemester?.name ?: "No active semester",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = semantic.secondaryText,
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Select semester",
                                tint = semantic.secondaryText,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        DropdownMenu(
                            expanded = semesterMenuExpanded,
                            onDismissRequest = { semesterMenuExpanded = false },
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            state.semesters.forEach { sem ->
                                val isActive = sem.id == state.activeSemester?.id
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = sem.name,
                                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    trailingIcon = if (isActive) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Active semester",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        semesterMenuExpanded = false
                                        onSelectSemester(sem.id)
                                    },
                                )
                            }
                            if (state.semesters.isNotEmpty()) {
                                HorizontalDivider(color = semantic.divider.copy(alpha = 0.65f))
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "New semester",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = {
                                    semesterMenuExpanded = false
                                    newSemesterName = ""
                                    showNewSemesterDialog = true
                                },
                            )
                        }
                    }
                }
            }

            if (state.criticalAlerts.isNotEmpty()) {
                item(key = "courses_needs_attention") {
                    NeedsAttentionSection(
                        alerts = state.criticalAlerts,
                        onAlertClick = { alert ->
                            alert.courseId?.let { cid -> onOpenCourseDetailTab(cid, alert.initialTab) }
                        },
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
            }

            if (state.courses.isEmpty()) {
                item(key = "courses_empty") {
                    ScholarEmptyState(
                        icon = Icons.Outlined.School,
                        title = "No courses added yet",
                        subtitle = "Add your university courses with weekly class times and attendance targets, or load a sample semester.",
                        primaryAction = {
                            GlassButton(
                                text = "Add Course",
                                onClick = { showAddSheet = true },
                                style = GlassButtonStyle.PRIMARY,
                            )
                        },
                        secondaryAction = {
                            GlassButton(
                                text = "Sample Semester",
                                onClick = onLoadSampleSemester,
                                style = GlassButtonStyle.SECONDARY,
                            )
                        },
                    )
                }
            } else {
                items(state.courses, key = { it.course.id }) { model ->
                    CourseOverviewCard(
                        model = model,
                        onClick = { onOpenCourseDetail(model.course.id) },
                    )
                }
            }
        }
    }

    if (showNewSemesterDialog) {
        AlertDialog(
            onDismissRequest = { showNewSemesterDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("New Semester") },
            text = {
                OutlinedTextField(
                    value = newSemesterName,
                    onValueChange = { newSemesterName = it },
                    label = { Text("Semester name") },
                    placeholder = { Text("e.g. Fall 2027") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newSemesterName.isNotBlank()) {
                            onCreateSemester(newSemesterName.trim())
                            showNewSemesterDialog = false
                        }
                    },
                    enabled = newSemesterName.isNotBlank(),
                ) {
                    Text("Create", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewSemesterDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showAddSheet) {
        AddOrEditCourseSheet(
            existing = null,
            existingSlots = emptyList(),
            otherCourseSlots = state.allCourseSlots,
            defaultMinimum = state.defaultMinimumAttendance,
            defaultTarget = state.defaultAttendanceTarget,
            onDismiss = { showAddSheet = false },
            onSave = { code, name, credits, colorKey, minPct, targetPct, slots ->
                onCreateCourse(code, name, credits, colorKey, minPct, targetPct, slots)
                showAddSheet = false
            },
        )
    }
}
