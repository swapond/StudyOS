package com.example.ui.screens.focus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FreeBreakfast
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.components.GlassButton
import com.example.core.designsystem.components.GlassButtonStyle
import com.example.core.designsystem.components.GlassIconButton
import com.example.core.designsystem.components.ScholarProgressRing
import com.example.core.designsystem.components.ScholarSegmentedControl
import com.example.core.designsystem.glass.GlassVariant
import com.example.data.local.FocusMode
import com.example.data.local.FocusSessionEntity
import com.example.domain.computeRemainingProgress
import com.example.domain.formatFocusDuration
import com.example.domain.formatTimerCountdown
import com.example.ui.components.ScholarConfirmDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.TaskEditorCard
import com.example.ui.components.TaskEditorPropertyRow
import com.example.ui.components.TaskEditorRowDivider
import com.example.ui.components.rememberTaskEditorPalette
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.FocusTickState
import com.example.ui.viewmodel.FocusUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.StateFlow

@Composable
fun FocusScreen(
    state: FocusUiState,
    tickStateFlow: StateFlow<FocusTickState>,
    onSyncClock: () -> Unit,
    onSelectMode: (FocusMode, Int) -> Unit,
    onSelectCustomDuration: (Int) -> Unit,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onFinishAndLog: () -> Unit,
    onStartBreak: () -> Unit,
    onSkipBreak: () -> Unit,
    onSelectContext: (courseId: Long?, taskId: Long?) -> Unit,
    onUpdateSession: (FocusSessionEntity) -> Unit,
    onDeleteSession: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    val palette = rememberTaskEditorPalette()
    val timer = state.timer
    val accent = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background

    // Sync wall-clock timer whenever returning to foreground or navigating back to Focus tab
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onSyncClock()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onSyncClock()
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showCoursePicker by remember { mutableStateOf(false) }
    var showTaskPicker by remember { mutableStateOf(false) }
    var showCustomDurationSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var pendingResetElapsedText by remember { mutableStateOf("") }
    var editingSession by remember { mutableStateOf<FocusSessionEntity?>(null) }

    val activeCourse = remember(state.courses, timer.selectedCourseId) {
        state.courses.firstOrNull { it.id == timer.selectedCourseId }
    }
    val activeTask = remember(state.pendingTasks, timer.selectedTaskId) {
        state.pendingTasks.firstOrNull { it.task.id == timer.selectedTaskId }?.task
    }
    val courseMap = remember(state.courses) { state.courses.associateBy { it.id } }
    val sessionTimeFormatter = remember { DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.getDefault()) }

    val focusModes = remember { listOf(FocusMode.POMODORO, FocusMode.DEEP_WORK, FocusMode.CUSTOM) }
    val currentDurationMinutes = (timer.totalSeconds / 60).coerceAtLeast(1)
    val todayLabel = remember(state.todayFocusMinutes) {
        "${formatFocusDuration(state.todayFocusMinutes)} today"
    }
    val isActiveFocusMode = timer.isRunning

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("focus_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 70.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            item(key = "focus_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Focus",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = when {
                                timer.isBreakPhase && timer.isRunning -> "Break in progress · Recharge"
                                timer.isBreakPhase -> "Break phase"
                                timer.isRunning -> "Focus mode active"
                                timer.isCompleted -> "Session complete"
                                else -> "Distraction-free study session"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.secondaryText,
                        )
                    }
                    StatusPill(
                        text = todayLabel,
                        color = accent,
                        modifier = Modifier.testTag("focus_today_total"),
                    )
                }
            }

            // Segmented control + contextual custom duration selector (hidden during active focus mode)
            item(key = "focus_mode_controls") {
                AnimatedVisibility(
                    visible = !isActiveFocusMode,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ScholarSegmentedControl(
                            options = focusModes,
                            selectedOption = timer.mode,
                            onOptionSelected = { mode ->
                                val duration = when (mode) {
                                    FocusMode.POMODORO -> state.pomodoroMinutes
                                    FocusMode.DEEP_WORK -> state.deepWorkMinutes
                                    FocusMode.CUSTOM -> timer.customMinutes.coerceAtLeast(5)
                                }
                                onSelectMode(mode, duration)
                            },
                            labelFor = { mode ->
                                when (mode) {
                                    FocusMode.POMODORO -> "Pomodoro"
                                    FocusMode.DEEP_WORK -> "Deep Work"
                                    FocusMode.CUSTOM -> "Sprint"
                                }
                            },
                            testTagPrefix = "focus_mode_segment",
                        )

                        Surface(
                            onClick = { showCustomDurationSheet = true },
                            shape = CircleShape,
                            color = palette.cardSurface,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("focus_custom_duration_trigger"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = null,
                                    tint = semantic.secondaryText,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (timer.isCustomDuration) {
                                        "Custom · ${formatFocusDuration(currentDurationMinutes)}"
                                    } else {
                                        "Duration · ${formatFocusDuration(currentDurationMinutes)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = palette.primaryText,
                                )
                            }
                        }
                    }
                }
            }

            // Isolated Timer Centerpiece + Controls (recomposition boundary on every tick)
            item(key = "focus_timer_section") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (isActiveFocusMode) 12.dp else 4.dp)
                        .testTag("focus_timer_section"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val modeSubtitle = when {
                        timer.isBreakPhase -> "Break"
                        timer.isCustomDuration -> "Custom · ${formatFocusDuration(currentDurationMinutes)}"
                        timer.mode == FocusMode.CUSTOM -> "Sprint · ${formatFocusDuration(currentDurationMinutes)}"
                        else -> timer.mode.label
                    }

                    FocusTimerCenterpiece(
                        tickStateFlow = tickStateFlow,
                        modeSubtitle = modeSubtitle,
                        isDark = semantic.isDark,
                        activeColor = if (timer.isBreakPhase) semantic.success else accent,
                    )

                    if (activeCourse != null || activeTask != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        val contextLabel = listOfNotNull(
                            activeCourse?.code,
                            activeTask?.title?.take(28),
                        ).joinToString(" · ")
                        val courseColor = activeCourse?.let {
                            CourseColor.fromKey(it.colorKey).resolve(semantic.isDark)
                        } ?: accent
                        StatusPill(
                            text = contextLabel,
                            color = courseColor,
                        )
                    }

                    timer.lastCompletedMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(10.dp))
                        StatusPill(
                            text = msg,
                            color = semantic.success,
                            modifier = Modifier.testTag("focus_completion_message"),
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    FocusControlsRow(
                        tickStateFlow = tickStateFlow,
                        breakMinutes = state.breakMinutes,
                        onToggleStartPause = onToggleStartPause,
                        onResetRequest = { elapsedText ->
                            pendingResetElapsedText = elapsedText
                            showResetConfirmDialog = true
                        },
                        onResetImmediate = onReset,
                        onFinishAndLog = onFinishAndLog,
                        onStartBreak = onStartBreak,
                        onSkipBreak = onSkipBreak,
                    )
                }
            }

            // Session Context grouped rows (minimized during active focus mode)
            item(key = "focus_context_section") {
                AnimatedVisibility(
                    visible = !isActiveFocusMode,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Session Context",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                        TaskEditorCard(palette = palette) {
                            TaskEditorPropertyRow(
                                icon = Icons.Outlined.School,
                                iconTint = activeCourse?.let {
                                    CourseColor.fromKey(it.colorKey).resolve(palette.isDark)
                                } ?: accent,
                                label = "Course",
                                value = activeCourse?.code ?: "No Course",
                                emphasizeValue = activeCourse != null,
                                trailingDotColor = activeCourse?.let {
                                    CourseColor.fromKey(it.colorKey).resolve(palette.isDark)
                                },
                                onClick = { showCoursePicker = true },
                                palette = palette,
                                testTag = "focus_course_selector_row",
                            )
                            TaskEditorRowDivider(palette = palette)
                            TaskEditorPropertyRow(
                                icon = Icons.Outlined.TaskAlt,
                                iconTint = if (activeTask != null) accent else palette.secondaryValueText,
                                label = "Task",
                                value = activeTask?.title ?: "Free Study",
                                emphasizeValue = activeTask != null,
                                onClick = { showTaskPicker = true },
                                palette = palette,
                                testTag = "focus_task_selector_row",
                            )
                        }
                    }
                }
            }

            // Recent Sessions (latest 3 + See All)
            if (state.recentSessions.isNotEmpty()) {
                item(key = "focus_recent_sessions_section") {
                    AnimatedVisibility(
                        visible = !isActiveFocusMode,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Recent Sessions",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                TextButton(
                                    onClick = { showHistorySheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("focus_see_all_sessions"),
                                ) {
                                    Text(
                                        text = if (state.allSessions.size > 3) {
                                            "See All (${state.allSessions.size})"
                                        } else {
                                            "See All"
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = accent,
                                    )
                                }
                            }
                            TaskEditorCard(palette = palette) {
                                state.recentSessions.forEachIndexed { idx, session ->
                                    val course = session.courseId?.let { courseMap[it] }
                                    val timeStr = remember(session.completedAtMillis) {
                                        Instant.ofEpochMilli(session.completedAtMillis)
                                            .atZone(ZoneId.systemDefault())
                                            .format(sessionTimeFormatter)
                                    }
                                    FocusSessionCompactRow(
                                        session = session,
                                        course = course,
                                        timestampLabel = timeStr,
                                        palette = palette,
                                        onClick = { editingSession = session },
                                        modifier = Modifier.testTag("focus_recent_session_row_$idx"),
                                    )
                                    if (idx < state.recentSessions.lastIndex) {
                                        TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subtle edge fades so scrolling content cleanly recedes behind floating glass chrome
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .height(68.dp)
                .background(
                    Brush.verticalGradient(
                        0f to bgColor.copy(alpha = 0.94f),
                        0.65f to bgColor.copy(alpha = 0.45f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(92.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.38f to bgColor.copy(alpha = 0.65f),
                        1f to bgColor.copy(alpha = 0.96f),
                    ),
                ),
        )
    }

    if (showCoursePicker) {
        FocusCoursePickerSheet(
            courses = state.courses,
            selectedCourseId = timer.selectedCourseId,
            onSelectCourse = { courseId ->
                onSelectContext(courseId, timer.selectedTaskId)
            },
            onDismiss = { showCoursePicker = false },
            palette = palette,
        )
    }

    if (showTaskPicker) {
        FocusTaskPickerSheet(
            tasks = state.pendingTasks,
            courses = state.courses,
            selectedCourseId = timer.selectedCourseId,
            selectedTaskId = timer.selectedTaskId,
            onSelectTask = { courseId, taskId ->
                onSelectContext(courseId, taskId)
            },
            onDismiss = { showTaskPicker = false },
            palette = palette,
        )
    }

    if (showCustomDurationSheet) {
        FocusCustomDurationSheet(
            initialMinutes = currentDurationMinutes,
            onConfirmMinutes = onSelectCustomDuration,
            onDismiss = { showCustomDurationSheet = false },
            palette = palette,
        )
    }

    if (showHistorySheet) {
        FocusHistorySheet(
            groups = state.groupedHistory,
            courses = state.courses,
            onSelectSession = { session ->
                showHistorySheet = false
                editingSession = session
            },
            onDismiss = { showHistorySheet = false },
            palette = palette,
        )
    }

    editingSession?.let { session ->
        FocusSessionDetailSheet(
            session = session,
            courses = state.courses,
            onSave = onUpdateSession,
            onDelete = onDeleteSession,
            onDismiss = { editingSession = null },
            palette = palette,
        )
    }

    if (showResetConfirmDialog) {
        ScholarConfirmDialog(
            title = "Reset timer?",
            message = "You have $pendingResetElapsedText elapsed in this session. Resetting will discard this progress.",
            confirmLabel = "Reset",
            isDestructive = true,
            onConfirm = {
                showResetConfirmDialog = false
                onReset()
            },
            onDismiss = { showResetConfirmDialog = false },
        )
    }
}

/**
 * Isolated leaf composable collecting 1-second ticks so the rest of FocusScreen never recomposes.
 */
@Composable
private fun FocusTimerCenterpiece(
    tickStateFlow: StateFlow<FocusTickState>,
    modeSubtitle: String,
    isDark: Boolean,
    activeColor: Color,
) {
    val tick by tickStateFlow.collectAsStateWithLifecycle()
    val semantic = LocalScholarColors.current
    val remainingProgress = computeRemainingProgress(tick.remainingSeconds, tick.totalSeconds)
    val timeText = formatTimerCountdown(tick.remainingSeconds)
    val trackColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFDADAE0)
    val ringScale by animateFloatAsState(
        targetValue = if (tick.isRunning) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
        label = "focus_ring_scale",
    )

    ScholarProgressRing(
        progress = remainingProgress,
        size = 244.dp,
        strokeWidth = 11.dp,
        progressColor = activeColor,
        trackColor = trackColor,
        modifier = Modifier.scale(ringScale),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 60.sp,
                    lineHeight = 64.sp,
                    fontWeight = FontWeight.Light,
                    fontFeatureSettings = "tnum",
                    letterSpacing = (-1.5).sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                modifier = Modifier.testTag("focus_timer_readout"),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (tick.isCompleted) "Complete" else modeSubtitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                ),
                color = if (tick.isCompleted) semantic.success else semantic.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Isolated controls row collecting tick state so the primary button stays centered across
 * Idle (Start only), Running (Pause only), and Paused (Reset, Resume, End).
 */
@Composable
private fun FocusControlsRow(
    tickStateFlow: StateFlow<FocusTickState>,
    breakMinutes: Int,
    onToggleStartPause: () -> Unit,
    onResetRequest: (elapsedFormatted: String) -> Unit,
    onResetImmediate: () -> Unit,
    onFinishAndLog: () -> Unit,
    onStartBreak: () -> Unit,
    onSkipBreak: () -> Unit,
) {
    val tick by tickStateFlow.collectAsStateWithLifecycle()
    val semantic = LocalScholarColors.current
    val primaryScale by animateFloatAsState(
        targetValue = if (tick.isRunning) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "focus_primary_btn_scale",
    )

    val showPausedControls = tick.isPaused
    val showEndControl = showPausedControls && tick.canLogSession

    val primaryText = when {
        tick.isCompleted && !tick.isBreakPhase -> "Start ${breakMinutes}m Break"
        tick.isCompleted && tick.isBreakPhase -> "New Focus"
        tick.isRunning -> "Pause"
        tick.isPaused -> "Resume"
        else -> "Start"
    }
    val primaryIcon = when {
        tick.isCompleted && !tick.isBreakPhase -> Icons.Outlined.FreeBreakfast
        tick.isRunning -> Icons.Outlined.Pause
        else -> Icons.Outlined.PlayArrow
    }
    val primaryAction: () -> Unit = when {
        tick.isCompleted && !tick.isBreakPhase -> onStartBreak
        tick.isCompleted && tick.isBreakPhase -> onSkipBreak
        else -> onToggleStartPause
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Top,
    ) {
        // Left slot: Reset (visible only when Paused)
        AnimatedVisibility(
            visible = showPausedControls,
            enter = fadeIn() + expandHorizontally(expandFrom = Alignment.End) + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.End) + scaleOut(targetScale = 0.85f),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(end = 20.dp),
            ) {
                GlassIconButton(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = "Reset timer",
                    onClick = {
                        if (tick.needsResetConfirmation) {
                            onResetRequest(formatTimerCountdown(tick.elapsedSeconds))
                        } else if (tick.isBreakPhase) {
                            onSkipBreak()
                        } else {
                            onResetImmediate()
                        }
                    },
                    variant = GlassVariant.REGULAR,
                    size = 56.dp,
                    iconSize = 22.dp,
                    modifier = Modifier.testTag("focus_reset_button"),
                )
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = semantic.secondaryText,
                )
            }
        }

        // Center slot: Prominent Capsule Start / Pause / Resume primary control
        AnimatedContent(
            targetState = primaryText to primaryIcon,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "focus_primary_label",
            modifier = Modifier.scale(primaryScale),
        ) { (label, icon) ->
            GlassButton(
                text = label,
                onClick = primaryAction,
                style = GlassButtonStyle.PRIMARY,
                leadingIcon = icon,
                contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp),
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .testTag("focus_start_pause_button"),
            )
        }

        // Right slot: End with Stop icon (visible only when Paused in a focus session)
        AnimatedVisibility(
            visible = showEndControl,
            enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start) + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start) + scaleOut(targetScale = 0.85f),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(start = 20.dp),
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.Stop,
                    contentDescription = "End focus session",
                    onClick = onFinishAndLog,
                    variant = GlassVariant.REGULAR,
                    size = 56.dp,
                    iconSize = 22.dp,
                    modifier = Modifier.testTag("focus_end_button"),
                )
                Text(
                    text = "End",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = semantic.secondaryText,
                )
            }
        }

        // Keep Resume centered when a break phase is paused (no End button shown for breaks)
        if (showPausedControls && !showEndControl) {
            Spacer(modifier = Modifier.size(width = 76.dp, height = 56.dp))
        }
    }
}
