package com.example.ui.screens.courses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.components.GlassBackButton
import com.example.core.designsystem.components.GlassToolbarAction
import com.example.core.designsystem.components.ScholarFloatingTopBar
import com.example.core.designsystem.components.ScholarSegmentedControl
import com.example.data.local.AssessmentItemEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.MasteryLevel
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.ui.components.ScholarConfirmDialog
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.CourseDetailUiState
import kotlinx.coroutines.launch

@Composable
fun CourseDetailScreen(
    state: CourseDetailUiState,
    onBack: () -> Unit,
    onUpdateCourse: (
        code: String,
        name: String,
        credits: Float,
        colorKey: String,
        attendanceMinimumPercent: Int,
        attendanceTargetPercent: Int,
        slots: List<ClassSlotEntity>,
    ) -> Unit,
    onDeleteCourse: (Long) -> Unit,
    onRecordAttendance: (courseId: Long, dateEpochDay: Long, slotId: Long?, status: AttendanceStatus, note: String) -> Unit,
    onUpdateAttendance: (AttendanceRecordEntity) -> Unit,
    onBulkRecordAttendance: (courseId: Long, occurrences: List<Pair<Long, Long?>>, status: AttendanceStatus, overwriteExisting: Boolean) -> Unit,
    onRestoreAttendance: (AttendanceRecordEntity) -> Unit,
    onDeleteAttendance: (Long) -> Unit,
    onAddSyllabusTopic: (
        courseId: Long,
        moduleName: String,
        title: String,
        estimatedMinutes: Int,
        sortOrder: Int,
        nextRevisionEpochDay: Long?,
        linkedExamId: Long?,
        notes: String,
    ) -> Unit,
    onSaveSyllabusTopic: (SyllabusTopicEntity) -> Unit,
    onBulkAddSyllabusTopics: (courseId: Long, moduleName: String, rawText: String, defaultMinutes: Int, startOrder: Int) -> Unit,
    onSetTopicMastery: (SyllabusTopicEntity, MasteryLevel) -> Unit,
    onToggleTopicCompleted: (SyllabusTopicEntity) -> Unit,
    onMoveTopic: (moduleTopics: List<SyllabusTopicEntity>, fromIndex: Int, delta: Int) -> Unit,
    onScheduleStudyTask: (CourseEntity, SyllabusTopicEntity) -> Unit,
    onStartFocusForTopic: (CourseEntity, SyllabusTopicEntity) -> Unit,
    onDeleteSyllabusTopic: (Long) -> Unit,
    onSaveAssessment: (AssessmentItemEntity) -> Unit,
    onLinkExamToGrade: (Long, ExamEntity) -> Unit,
    onDeleteAssessment: (Long) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
    onSnoozeTaskTomorrow: (TaskEntity) -> Unit,
    onStartFocusForTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onQuickAddForCourse: (Long) -> Unit,
    initialTab: Int = 0,
    modifier: Modifier = Modifier,
) {
    val course = state.course
    val semantic = LocalScholarColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedTab by remember(course?.id, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showEditCourse by remember { mutableStateOf(false) }
    var showDeleteCourseConfirm by remember { mutableStateOf(false) }

    // Attendance modal states
    var showRecordAttendanceSheet by remember { mutableStateOf(false) }
    var editingAttendanceRecord by remember { mutableStateOf<AttendanceRecordEntity?>(null) }
    var showBulkAttendanceSheet by remember { mutableStateOf(false) }

    // Syllabus modal states
    var masterySheetTopic by remember { mutableStateOf<SyllabusTopicEntity?>(null) }
    var showProgressDetailsSheet by remember { mutableStateOf(false) }
    var selectedTopicDetail by remember { mutableStateOf<Triple<SyllabusTopicEntity, List<SyllabusTopicEntity>, Int>?>(null) }
    var showAddTopicSheet by remember { mutableStateOf(false) }
    var showAddModuleSheet by remember { mutableStateOf(false) }
    var editingTopic by remember { mutableStateOf<SyllabusTopicEntity?>(null) }
    var showBulkAddTopicsSheet by remember { mutableStateOf(false) }

    // Grades modal states
    var showAssessmentBreakdownSheet by remember { mutableStateOf(false) }
    var showTargetCalculatorSheet by remember { mutableStateOf(false) }
    var showAddAssessmentSheet by remember { mutableStateOf(false) }
    var editingAssessment by remember { mutableStateOf<AssessmentItemEntity?>(null) }
    var showLinkExamSheet by remember { mutableStateOf(false) }

    // Per-tab scroll states preserved across tab switches
    val attendanceListState = rememberLazyListState()
    val syllabusListState = rememberLazyListState()
    val tasksListState = rememberLazyListState()
    val gradesListState = rememberLazyListState()

    if (course == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            Text("Loading course...", style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    val tabs = listOf("Attendance", "Syllabus", "Tasks", "Grades")
    val existingModules = remember(state.syllabusTopics) {
        state.syllabusTopics.map { it.moduleName.trim() }.filter { it.isNotEmpty() }.distinct()
    }
    val unlinkedExams = remember(state.exams, state.assessments) {
        state.exams.filter { !com.example.domain.GradeCalculator.isExamAlreadyRepresented(it, state.assessments) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                ScholarFloatingTopBar(
                    title = course.name,
                    subtitle = "${course.code} · ${course.credits} credits",
                    leading = { GlassBackButton(onClick = onBack) },
                    trailing = {
                        Box {
                            GlassToolbarAction(
                                icon = Icons.Outlined.MoreVert,
                                contentDescription = "Course options",
                                onClick = { showOverflowMenu = true },
                                testTag = "course_detail_overflow_button",
                            )
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Edit Course") },
                                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showEditCourse = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Course", color = semantic.critical) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = null,
                                            tint = semantic.critical,
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        showDeleteCourseConfirm = true
                                    },
                                )
                            }
                        }
                    },
                )

                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    ScholarSegmentedControl(
                        options = tabs.indices.toList(),
                        selectedOption = selectedTab,
                        onOptionSelected = { selectedTab = it },
                        labelFor = { tabs[it] },
                        testTagPrefix = "course_detail_tab",
                    )
                }

                when (selectedTab) {
                    0 -> CourseDetailAttendanceTab(
                        state = state,
                        listState = attendanceListState,
                        onOpenRecordAttendance = {
                            editingAttendanceRecord = null
                            showRecordAttendanceSheet = true
                        },
                        onOpenBulkAttendance = { showBulkAttendanceSheet = true },
                        onEditAttendanceRecord = { rec ->
                            editingAttendanceRecord = rec
                            showRecordAttendanceSheet = true
                        },
                    )
                    1 -> CourseDetailSyllabusTab(
                        state = state,
                        listState = syllabusListState,
                        onOpenProgressDetails = { showProgressDetailsSheet = true },
                        onOpenAddTopic = {
                            editingTopic = null
                            showAddTopicSheet = true
                        },
                        onOpenAddModule = { showAddModuleSheet = true },
                        onOpenBulkAdd = { showBulkAddTopicsSheet = true },
                        onOpenMasterySheet = { masterySheetTopic = it },
                        onOpenTopicDetail = { topic, moduleTopics, index ->
                            selectedTopicDetail = Triple(topic, moduleTopics, index)
                        },
                        onToggleTopicCompleted = onToggleTopicCompleted,
                        onEditTopic = { topic ->
                            editingTopic = topic
                            showAddTopicSheet = true
                        },
                        onMoveTopic = onMoveTopic,
                        onScheduleRevisionTask = { topic ->
                            onScheduleStudyTask(course, topic)
                            scope.launch {
                                snackbarHostState.showSnackbar("Revision task scheduled for \"${topic.title}\"")
                            }
                        },
                        onStartFocusForTopic = { topic -> onStartFocusForTopic(course, topic) },
                        onDeleteTopic = onDeleteSyllabusTopic,
                    )
                    2 -> CourseDetailTasksTab(
                        state = state,
                        listState = tasksListState,
                        onToggleTask = onToggleTask,
                        onOpenTaskDetail = onOpenTaskDetail,
                        onSnoozeTaskTomorrow = onSnoozeTaskTomorrow,
                        onStartFocusForTask = onStartFocusForTask,
                        onDeleteTask = onDeleteTask,
                        onQuickAddForCourse = onQuickAddForCourse,
                    )
                    3 -> CourseDetailGradesTab(
                        state = state,
                        listState = gradesListState,
                        onOpenBreakdown = { showAssessmentBreakdownSheet = true },
                        onOpenTargetCalculator = { showTargetCalculatorSheet = true },
                        onOpenAddAssessment = {
                            editingAssessment = null
                            showAddAssessmentSheet = true
                        },
                        onEditAssessment = { item ->
                            editingAssessment = item
                            showAddAssessmentSheet = true
                        },
                        onOpenLinkExam = { showLinkExamSheet = true },
                    )
                }
            }
        }
    }

    if (showEditCourse) {
        AddOrEditCourseSheet(
            existing = course,
            existingSlots = state.slots,
            otherCourseSlots = state.otherCourseSlots,
            defaultMinimum = state.defaultMinimumAttendance,
            defaultTarget = state.defaultAttendanceTarget,
            onDismiss = { showEditCourse = false },
            onSave = { code, name, credits, colorKey, minPct, targetPct, slots ->
                onUpdateCourse(code, name, credits, colorKey, minPct, targetPct, slots)
                showEditCourse = false
            },
        )
    }

    if (showDeleteCourseConfirm) {
        ScholarConfirmDialog(
            title = "Delete Course",
            message = "Delete ${course.code} (${course.name}) and all of its attendance, syllabus, and grade records? This cannot be undone.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                showDeleteCourseConfirm = false
                onDeleteCourse(course.id)
                onBack()
            },
            onDismiss = { showDeleteCourseConfirm = false },
        )
    }

    if (showRecordAttendanceSheet) {
        val editing = editingAttendanceRecord
        RecordAttendanceSheet(
            existing = editing,
            slots = state.slots,
            onSave = { dateEpochDay, slotId, status, note ->
                if (editing == null) {
                    onRecordAttendance(course.id, dateEpochDay, slotId, status, note)
                } else {
                    onUpdateAttendance(
                        editing.copy(
                            dateEpochDay = dateEpochDay,
                            slotId = slotId,
                            status = status,
                            note = note,
                            updatedAtMillis = System.currentTimeMillis(),
                        ),
                    )
                }
            },
            onDelete = editing?.let { rec ->
                {
                    onDeleteAttendance(rec.id)
                    scope.launch {
                        val res = snackbarHostState.showSnackbar(
                            message = "Attendance record deleted",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short,
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            onRestoreAttendance(rec)
                        }
                    }
                }
            },
            onDismiss = {
                showRecordAttendanceSheet = false
                editingAttendanceRecord = null
            },
        )
    }

    if (showBulkAttendanceSheet) {
        BulkAttendanceSheet(
            slots = state.slots,
            existingRecords = state.attendanceRecords,
            onApply = { occurrences, status, overwrite ->
                onBulkRecordAttendance(course.id, occurrences, status, overwrite)
            },
            onDismiss = { showBulkAttendanceSheet = false },
        )
    }

    if (showProgressDetailsSheet) {
        SyllabusMasteryBreakdownSheet(
            topics = state.syllabusTopics,
            onDismiss = { showProgressDetailsSheet = false },
        )
    }

    selectedTopicDetail?.let { (initialTopic, moduleTopics, idx) ->
        val liveTopic = state.syllabusTopics.firstOrNull { it.id == initialTopic.id } ?: initialTopic
        val linkedExam = liveTopic.linkedExamId?.let { id -> state.exams.firstOrNull { it.id == id } }
        TopicDetailSheet(
            topic = liveTopic,
            linkedExam = linkedExam,
            canMoveUp = idx > 0,
            canMoveDown = idx < moduleTopics.lastIndex,
            onOpenMasterySelector = { masterySheetTopic = liveTopic },
            onToggleCompleted = { onToggleTopicCompleted(liveTopic) },
            onStartFocus = { onStartFocusForTopic(course, liveTopic) },
            onScheduleRevision = {
                onScheduleStudyTask(course, liveTopic)
                scope.launch {
                    snackbarHostState.showSnackbar("Revision task scheduled for \"${liveTopic.title}\"")
                }
            },
            onEdit = {
                editingTopic = liveTopic
                showAddTopicSheet = true
            },
            onMoveUp = { onMoveTopic(moduleTopics, idx, -1) },
            onMoveDown = { onMoveTopic(moduleTopics, idx, 1) },
            onDelete = { onDeleteSyllabusTopic(liveTopic.id) },
            onDismiss = { selectedTopicDetail = null },
        )
    }

    if (showAddModuleSheet) {
        AddModuleSheet(
            onAddModule = { moduleName, firstTopicTitle ->
                val nextOrder = (state.syllabusTopics.maxOfOrNull { it.sortOrder } ?: -1) + 1
                onAddSyllabusTopic(course.id, moduleName, firstTopicTitle, 45, nextOrder, null, null, "")
            },
            onDismiss = { showAddModuleSheet = false },
        )
    }

    masterySheetTopic?.let { topic ->
        val liveTopic = state.syllabusTopics.firstOrNull { it.id == topic.id } ?: topic
        TopicMasterySelectionSheet(
            topic = liveTopic,
            onSelectMastery = { level -> onSetTopicMastery(liveTopic, level) },
            onDismiss = { masterySheetTopic = null },
        )
    }

    if (showAddTopicSheet) {
        val editing = editingTopic
        TopicEditorSheet(
            existing = editing,
            existingModules = existingModules,
            exams = state.exams,
            onSave = { mod, title, mins, revDay, examId, notes ->
                if (editing == null) {
                    val nextOrder = (state.syllabusTopics.maxOfOrNull { it.sortOrder } ?: -1) + 1
                    onAddSyllabusTopic(course.id, mod, title, mins, nextOrder, revDay, examId, notes)
                } else {
                    onSaveSyllabusTopic(
                        editing.copy(
                            moduleName = mod,
                            title = title,
                            estimatedMinutes = mins,
                            nextRevisionEpochDay = revDay,
                            linkedExamId = examId,
                            notes = notes,
                        ),
                    )
                }
            },
            onDelete = editing?.let { t -> { onDeleteSyllabusTopic(t.id) } },
            onDismiss = {
                showAddTopicSheet = false
                editingTopic = null
            },
        )
    }

    if (showBulkAddTopicsSheet) {
        BulkAddTopicsSheet(
            existingModules = existingModules,
            onAddTopics = { mod, rawText, defaultMins ->
                val startOrder = (state.syllabusTopics.maxOfOrNull { it.sortOrder } ?: -1) + 1
                onBulkAddSyllabusTopics(course.id, mod, rawText, defaultMins, startOrder)
            },
            onDismiss = { showBulkAddTopicsSheet = false },
        )
    }

    if (showAssessmentBreakdownSheet) {
        state.gradeSummary?.let { gs ->
            AssessmentBreakdownSheet(
                assessments = state.assessments,
                gradeSummary = gs,
                gradingScale = state.gradingScale,
                onEditAssessment = { item ->
                    editingAssessment = item
                    showAddAssessmentSheet = true
                },
                onDeleteAssessment = onDeleteAssessment,
                onDismiss = { showAssessmentBreakdownSheet = false },
            )
        }
    }

    if (showTargetCalculatorSheet) {
        TargetGradeCalculatorSheet(
            assessments = state.assessments,
            onOpenBreakdown = { showAssessmentBreakdownSheet = true },
            onDismiss = { showTargetCalculatorSheet = false },
        )
    }

    if (showAddAssessmentSheet) {
        val editing = editingAssessment
        val otherWeight = state.assessments
            .filter { it.id != editing?.id }
            .sumOf { it.weightPercent.toDouble() }
            .toFloat()
        AssessmentEditorSheet(
            courseId = course.id,
            existing = editing,
            otherConfiguredWeightPercent = otherWeight,
            onSave = onSaveAssessment,
            onDelete = editing?.let { a -> { onDeleteAssessment(a.id) } },
            onDismiss = {
                showAddAssessmentSheet = false
                editingAssessment = null
            },
        )
    }

    if (showLinkExamSheet && unlinkedExams.isNotEmpty()) {
        LinkExamScoreSheet(
            unlinkedExams = unlinkedExams,
            onLinkExam = { exam -> onLinkExamToGrade(course.id, exam) },
            onDismiss = { showLinkExamSheet = false },
        )
    }
}
