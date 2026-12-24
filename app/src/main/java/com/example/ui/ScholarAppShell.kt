package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import androidx.credentials.CredentialManager
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.auth.attemptAutoSignIn
import com.example.core.designsystem.components.GlassFloatingActionButton
import com.example.core.designsystem.components.GlassIconButton
import com.example.core.designsystem.components.GlassNavItem
import com.example.core.designsystem.components.GlassNavigationBar
import com.example.core.designsystem.components.GlassToolbarAction
import com.example.core.designsystem.components.GlassToolbarGroup
import com.example.core.designsystem.glass.GlassBackdropHost
import com.example.core.designsystem.glass.GlassVariant
import com.example.core.designsystem.showcase.DesignSystemShowcaseScreen
import com.example.data.local.TaskWithSubtasks
import com.example.ui.components.QuickAddSheet
import com.example.ui.components.TaskBulkActions
import com.example.ui.components.TaskDetailSheet
import com.example.ui.navigation.ScholarRoute
import com.example.ui.navigation.SmartListKind
import com.example.ui.screens.analytics.AnalyticsScreen
import com.example.ui.screens.calendar.CalendarScreen
import com.example.ui.screens.cloud.CloudAuthScreen
import com.example.ui.screens.cloud.CloudSyncConnectedScreen
import com.example.ui.screens.courses.CourseDetailScreen
import com.example.ui.screens.courses.CoursesScreen
import com.example.ui.screens.exams.ExamsScreen
import com.example.ui.screens.focus.FocusScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.tasks.EisenhowerMatrixScreen
import com.example.ui.screens.tasks.KanbanBoardScreen
import com.example.ui.screens.tasks.SmartListScreen
import com.example.ui.screens.today.TodayScreen
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.AnalyticsViewModel
import com.example.ui.viewmodel.CalendarViewModel
import com.example.ui.viewmodel.CloudSyncEntryPoint
import com.example.ui.viewmodel.CourseDetailUiState
import com.example.ui.viewmodel.CoursesViewModel
import com.example.ui.viewmodel.ExamsViewModel
import com.example.ui.viewmodel.FocusViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.TaskViewModel
import com.example.widget.ScholarWidgetUpdater
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import dagger.hilt.android.EntryPointAccessors
import java.time.LocalDate
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private data class PrimaryTabItem(
    val id: String,
    val label: String,
    val route: ScholarRoute,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@OptIn(FlowPreview::class)
@Composable
fun ScholarAppShell(
    openQuickAddInitially: Boolean = false,
    pendingNotificationTarget: com.example.notifications.NotificationTarget? = null,
    onNotificationTargetConsumed: () -> Unit = {},
    taskViewModel: TaskViewModel = hiltViewModel(),
    focusViewModel: FocusViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val firebaseReady = remember(appContext) {
        runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)
    }
    var currentUser by remember {
        mutableStateOf<FirebaseUser?>(
            if (firebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null,
        )
    }
    if (firebaseReady) {
        DisposableEffect(Unit) {
            val auth = runCatching { Firebase.auth }.getOrNull()
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth?.addAuthStateListener(listener)
            onDispose { auth?.removeAuthStateListener(listener) }
        }
        LaunchedEffect(Unit) {
            runCatching { CredentialManager.create(context) }.getOrNull()?.let { cm ->
                attemptAutoSignIn(
                    context = context,
                    credentialManager = cm,
                    onAuthSuccess = { currentUser = runCatching { Firebase.auth.currentUser }.getOrNull() },
                    onUnauthenticated = {},
                    scope = scope,
                )
            }
        }
    }

    // Authenticated-only background auto-sync observer
    currentUser?.let { activeUser ->
        key(activeUser.uid) {
            val entryPoint = remember(appContext) {
                EntryPointAccessors.fromApplication(appContext, CloudSyncEntryPoint::class.java)
            }
            val prefs by entryPoint.userPreferencesRepository().preferencesFlow
                .collectAsStateWithLifecycle(initialValue = com.example.data.preferences.UserPreferences())
            LaunchedEffect(activeUser.uid, prefs.cloudAutoSyncEnabled) {
                if (!prefs.cloudAutoSyncEnabled) return@LaunchedEffect
                val repo = entryPoint.scholarRepository()
                val cloudRepo = entryPoint.cloudSyncRepository()
                combine(
                    repo.semesters,
                    repo.allCourses,
                    repo.tasksWithSubtasks,
                    repo.exams,
                    repo.focusSessions,
                ) { s, c, t, e, f ->
                    listOf(s.hashCode(), c.hashCode(), t.hashCode(), e.hashCode(), f.hashCode())
                }
                    .drop(1)
                    .debounce(2_500L)
                    .collect {
                        cloudRepo.pushLocalWorkspaceToCloud(
                            userId = activeUser.uid,
                            displayName = activeUser.displayName ?: "Student",
                            autoSyncEnabled = true,
                        ).onSuccess {
                            entryPoint.userPreferencesRepository().setLastCloudSyncMillis(System.currentTimeMillis())
                        }
                    }
            }
        }
    }

    val taskState by taskViewModel.uiState.collectAsStateWithLifecycle()

    val taskBulkActions = remember(taskViewModel, scope, snackbarHostState) {
        TaskBulkActions(
            onSetCompleted = { ids, done ->
                taskViewModel.bulkSetTasksCompleted(ids, done)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = if (done) "Completed ${ids.size} task${if (ids.size == 1) "" else "s"}" else "Reopened ${ids.size} task${if (ids.size == 1) "" else "s"}",
                        duration = SnackbarDuration.Short,
                    )
                }
            },
            onReschedule = { ids, epochDay ->
                taskViewModel.bulkRescheduleTasks(ids, epochDay)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = if (epochDay == null) "Moved ${ids.size} task${if (ids.size == 1) "" else "s"} to Inbox" else "Rescheduled ${ids.size} task${if (ids.size == 1) "" else "s"}",
                        duration = SnackbarDuration.Short,
                    )
                }
            },
            onSetPriority = { ids, priority ->
                taskViewModel.bulkUpdateTasksPriority(ids, priority)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = "Updated priority for ${ids.size} task${if (ids.size == 1) "" else "s"}",
                        duration = SnackbarDuration.Short,
                    )
                }
            },
            onAssignCourse = { ids, courseId ->
                taskViewModel.bulkAssignTasksCourse(ids, courseId)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = "Updated course for ${ids.size} task${if (ids.size == 1) "" else "s"}",
                        duration = SnackbarDuration.Short,
                    )
                }
            },
            onDelete = { ids ->
                taskViewModel.bulkDeleteTasks(ids)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = "Deleted ${ids.size} task${if (ids.size == 1) "" else "s"}",
                        duration = SnackbarDuration.Short,
                    )
                }
            },
        )
    }

    var showQuickAdd by remember { mutableStateOf(openQuickAddInitially) }
    var quickAddCourseId by remember { mutableStateOf<Long?>(null) }
    var editingTaskItem by remember { mutableStateOf<TaskWithSubtasks?>(null) }
    var pendingExamDetailId by remember { mutableStateOf<Long?>(null) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val primaryTabs = remember {
        listOf(
            PrimaryTabItem("today", "Today", ScholarRoute.Today, Icons.Rounded.Today, Icons.Outlined.Today, "nav_today"),
            PrimaryTabItem("calendar", "Calendar", ScholarRoute.Calendar, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
            PrimaryTabItem("courses", "Courses", ScholarRoute.Courses, Icons.Rounded.School, Icons.Outlined.School, "nav_courses"),
            PrimaryTabItem("focus", "Focus", ScholarRoute.Focus(), Icons.Rounded.Timer, Icons.Outlined.Timer, "nav_focus"),
        )
    }

    val glassNavItems = remember(primaryTabs) {
        primaryTabs.map { tab ->
            GlassNavItem(
                id = tab.id,
                label = tab.label,
                icon = tab.unselectedIcon,
                selectedIcon = tab.selectedIcon,
                testTag = tab.testTag,
            )
        }
    }

    val selectedTabIndex = when {
        currentDest?.hasRoute<ScholarRoute.Calendar>() == true -> 1
        currentDest?.hasRoute<ScholarRoute.Courses>() == true -> 2
        currentDest?.hasRoute<ScholarRoute.Focus>() == true -> 3
        else -> 0
    }

    // Undo completion snackbar
    LaunchedEffect(taskState.lastCompletedTask?.id) {
        val completed = taskState.lastCompletedTask ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "Completed \"${completed.title.take(28)}\"",
            actionLabel = "Undo",
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) {
            taskViewModel.undoLastCompletion()
        } else {
            taskViewModel.clearUndoBanner()
        }
    }

    fun navigateTopLevel(route: ScholarRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingNotificationTarget, taskState.isLoading, taskState.allTasks) {
        val target = pendingNotificationTarget ?: return@LaunchedEffect
        when (target) {
            com.example.notifications.NotificationTarget.Today -> {
                navigateTopLevel(ScholarRoute.Today)
                onNotificationTargetConsumed()
            }
            com.example.notifications.NotificationTarget.Focus -> {
                navigateTopLevel(ScholarRoute.Focus())
                onNotificationTargetConsumed()
            }
            is com.example.notifications.NotificationTarget.Course -> {
                navController.navigate(ScholarRoute.CourseDetail(target.courseId)) {
                    launchSingleTop = true
                }
                onNotificationTargetConsumed()
            }
            is com.example.notifications.NotificationTarget.Exam -> {
                pendingExamDetailId = target.examId
                navigateTopLevel(ScholarRoute.Exams)
                onNotificationTargetConsumed()
            }
            is com.example.notifications.NotificationTarget.Task -> {
                if (taskState.isLoading) return@LaunchedEffect
                val matched = taskState.allTasks.firstOrNull { it.task.id == target.taskId }
                if (matched != null) {
                    editingTaskItem = matched
                } else {
                    navigateTopLevel(ScholarRoute.Today)
                }
                onNotificationTargetConsumed()
            }
        }
    }

    if (drawerState.isOpen) {
        BackHandler { scope.launch { drawerState.close() } }
    }

    val isCourseDetail = currentDest?.hasRoute<ScholarRoute.CourseDetail>() == true
    val isSettings = currentDest?.hasRoute<ScholarRoute.Settings>() == true
    val isDesignShowcase = BuildConfig.DEBUG && currentDest?.hasRoute<ScholarRoute.DesignShowcase>() == true
    val isStandaloneScreen = isCourseDetail || isSettings || isDesignShowcase

    var isBulkSelectionActive by remember { mutableStateOf(false) }
    var openCreateCourseSignal by remember { mutableStateOf(0) }
    val isCoursesTab = currentDest?.hasRoute<ScholarRoute.Courses>() == true
    LaunchedEffect(isBulkSelectionActive) {
        if (isBulkSelectionActive) {
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    val showQuickAddFab = !isStandaloneScreen &&
        !isBulkSelectionActive &&
        currentDest?.hasRoute<ScholarRoute.Focus>() != true &&
        currentDest?.hasRoute<ScholarRoute.Exams>() != true &&
        currentDest?.hasRoute<ScholarRoute.Settings>() != true &&
        currentDest?.hasRoute<ScholarRoute.CloudSync>() != true

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isStandaloneScreen,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(296.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                    Text(
                        "Scholar OS",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "Your university life, organized.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalScholarColors.current.secondaryText,
                    )
                }
                HorizontalDivider(color = LocalScholarColors.current.divider)
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "SMART LISTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalScholarColors.current.secondaryText,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                NavigationDrawerItem(
                    label = { Text("Today") },
                    selected = currentDest?.hasRoute<ScholarRoute.Today>() == true,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.Today) },
                    icon = { Icon(Icons.Outlined.Today, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                NavigationDrawerItem(
                    label = { Text("Inbox") },
                    selected = currentDest?.hasRoute<ScholarRoute.Inbox>() == true,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.Inbox) },
                    icon = { Icon(Icons.Outlined.Inbox, contentDescription = null) },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("drawer_inbox"),
                )
                NavigationDrawerItem(
                    label = { Text("Next 7 Days") },
                    selected = currentDest?.hasRoute<ScholarRoute.Next7Days>() == true,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.Next7Days) },
                    icon = { Icon(Icons.Outlined.CalendarViewWeek, contentDescription = null) },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("drawer_next_7_days"),
                )
                NavigationDrawerItem(
                    label = { Text("All Tasks") },
                    selected = currentDest?.hasRoute<ScholarRoute.AllTasks>() == true,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.AllTasks) },
                    icon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("drawer_all_tasks"),
                )
                NavigationDrawerItem(
                    label = { Text("Priority Matrix") },
                    selected = currentDest?.hasRoute<ScholarRoute.Matrix>() == true,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.Matrix) },
                    icon = { Icon(Icons.Outlined.GridView, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                NavigationDrawerItem(
                    label = { Text("Kanban Board") },
                    selected = currentDest?.hasRoute<ScholarRoute.Kanban>() == true,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.Kanban) },
                    icon = { Icon(Icons.Outlined.ViewKanban, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = LocalScholarColors.current.divider)
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "ACADEMICS",
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalScholarColors.current.secondaryText,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                NavigationDrawerItem(
                    label = { Text("Exams") },
                    selected = currentDest?.hasRoute<ScholarRoute.Exams>() == true,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.Exams) },
                    icon = { Icon(Icons.Outlined.Quiz, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                NavigationDrawerItem(
                    label = { Text("Analytics & GPA") },
                    selected = currentDest?.hasRoute<ScholarRoute.Analytics>() == true,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.Analytics) },
                    icon = { Icon(Icons.Outlined.Analytics, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                NavigationDrawerItem(
                    label = { Text("Cloud Sync") },
                    selected = currentDest?.hasRoute<ScholarRoute.CloudSync>() == true,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.CloudSync) },
                    icon = {
                        Icon(
                            if (currentUser != null) Icons.Rounded.CloudDone else Icons.Outlined.CloudSync,
                            contentDescription = null,
                        )
                    },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("drawer_cloud_sync"),
                )
                NavigationDrawerItem(
                    label = { Text("Settings") },
                    selected = currentDest?.hasRoute<ScholarRoute.Settings>() == true,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.Settings) },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                }
            }
        },
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            val useRail = maxWidth >= 600.dp

            // Two-Layer Architecture:
            // Layer A = Clean neutral content layer recorded by GlassBackdropHost
            // Layer B = Floating Liquid Glass chrome overlaid above Layer A (zero recursive sampling)
            GlassBackdropHost(
                modifier = Modifier.fillMaxSize(),
                overlay = {
                    if (!isStandaloneScreen) {
                        // Floating top Liquid Glass toolbar controls
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GlassIconButton(
                                icon = Icons.Outlined.Menu,
                                contentDescription = "Open navigation menu",
                                onClick = { scope.launch { drawerState.open() } },
                                variant = GlassVariant.REGULAR,
                                modifier = Modifier.testTag("drawer_menu_button"),
                            )

                            GlassToolbarGroup(variant = GlassVariant.REGULAR) {
                                val iconTint = MaterialTheme.colorScheme.onSurface
                                GlassToolbarAction(
                                    icon = if (currentUser != null) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                                    contentDescription = if (currentUser != null) "Cloud sync connected" else "Cloud sync offline",
                                    tooltip = if (currentUser != null) "Cloud sync connected" else "Cloud sync",
                                    tint = iconTint,
                                    onClick = { navigateTopLevel(ScholarRoute.CloudSync) },
                                    testTag = "top_cloud_button",
                                )
                                GlassToolbarAction(
                                    icon = ImageVector.vectorResource(id = R.drawable.ic_clipboard_list),
                                    contentDescription = "Exams",
                                    tooltip = "Exams",
                                    tint = iconTint,
                                    onClick = { navigateTopLevel(ScholarRoute.Exams) },
                                    testTag = "top_exams_button",
                                )
                                GlassToolbarAction(
                                    icon = Icons.Outlined.Analytics,
                                    contentDescription = "Academic analytics",
                                    tooltip = "Analytics",
                                    tint = iconTint,
                                    onClick = { navigateTopLevel(ScholarRoute.Analytics) },
                                    testTag = "top_analytics_button",
                                )
                            }
                        }
                    }

                    // Floating Quick-Add Glass FAB
                    if (showQuickAddFab) {
                        GlassFloatingActionButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = if (isCoursesTab) "Add new course" else "Quick add task",
                            onClick = {
                                if (isCoursesTab) {
                                    openCreateCourseSignal++
                                } else {
                                    quickAddCourseId = null
                                    showQuickAdd = true
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .navigationBarsPadding()
                                .padding(
                                    end = 18.dp,
                                    bottom = if (!useRail) 88.dp else 20.dp,
                                )
                                .testTag("quick_add_fab"),
                        )
                    }

                    // Floating Liquid Glass Capsule Bottom Navigation Bar (Compact screens)
                    if (!useRail && !isStandaloneScreen) {
                        GlassNavigationBar(
                            items = glassNavItems,
                            selectedIndex = selectedTabIndex,
                            onSelect = { idx -> navigateTopLevel(primaryTabs[idx].route) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .widthIn(max = 420.dp)
                                .fillMaxWidth(),
                        )
                    }

                    // Undo completion & status Snackbar positioned cleanly above floating nav bar
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = when {
                                    isBulkSelectionActive -> 158.dp
                                    !useRail && !isStandaloneScreen -> 86.dp
                                    else -> 16.dp
                                },
                            ),
                    )
                },
            ) {
                // Layer A: Clean neutral academic content layer
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail && !isStandaloneScreen) {
                        NavigationRail(
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .padding(top = 64.dp),
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            primaryTabs.forEach { tab ->
                                val selected = when (tab.route) {
                                    ScholarRoute.Today -> currentDest?.hasRoute<ScholarRoute.Today>() == true
                                    ScholarRoute.Calendar -> currentDest?.hasRoute<ScholarRoute.Calendar>() == true
                                    ScholarRoute.Courses -> currentDest?.hasRoute<ScholarRoute.Courses>() == true
                                    is ScholarRoute.Focus -> currentDest?.hasRoute<ScholarRoute.Focus>() == true
                                    else -> false
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ScholarRoute.Today,
                        ) {
                            composable<ScholarRoute.Today> {
                                TodayScreen(
                                    state = taskState,
                                    onOpenQuickAdd = { quickAddCourseId = null; showQuickAdd = true },
                                    onToggleTask = taskViewModel::toggleTaskCompletion,
                                    onOpenTaskDetail = { editingTaskItem = it },
                                    onSnoozeTaskTomorrow = {
                                        taskViewModel.snoozeTaskToDate(it, LocalDate.now().plusDays(1).toEpochDay())
                                    },
                                    onStartFocusForTask = { task ->
                                        focusViewModel.setContextSelection(task.courseId, task.id)
                                        navigateTopLevel(ScholarRoute.Focus(task.id, task.courseId ?: -1L))
                                    },
                                    onDeleteTask = taskViewModel::deleteTask,
                                    onLogClassAttendance = taskViewModel::logTodayAttendance,
                                    onOpenCourse = { courseId -> navController.navigate(ScholarRoute.CourseDetail(courseId)) },
                                    onOpenCourseTab = { courseId, tab -> navController.navigate(ScholarRoute.CourseDetail(courseId, tab)) },
                                    onLoadSampleSemester = taskViewModel::loadSampleSemester,
                                    onDismissWelcome = taskViewModel::dismissWelcomeBanner,
                                    bulkActions = taskBulkActions,
                                    onSelectionModeChanged = { isBulkSelectionActive = it },
                                )
                            }

                            composable<ScholarRoute.Calendar> {
                                val calVm: CalendarViewModel = hiltViewModel()
                                val calState by calVm.uiState.collectAsStateWithLifecycle()
                                CalendarScreen(
                                    state = calState,
                                    onSelectDate = calVm::selectDate,
                                    onShiftDate = calVm::shiftDate,
                                    onShiftMonth = calVm::shiftMonth,
                                    onChangeMode = calVm::setViewMode,
                                    onLogAttendance = calVm::logAttendance,
                                    onToggleTask = calVm::toggleTask,
                                    onOpenTaskDetail = { editingTaskItem = it },
                                    onOpenCourse = { courseId -> navController.navigate(ScholarRoute.CourseDetail(courseId)) },
                                    onRescheduleTask = calVm::rescheduleTask,
                                    onRescheduleClassSlot = calVm::rescheduleClassSlot,
                                )
                            }

                            composable<ScholarRoute.Courses> {
                                val coursesVm: CoursesViewModel = hiltViewModel()
                                val coursesState by coursesVm.uiState.collectAsStateWithLifecycle()
                                CoursesScreen(
                                    state = coursesState,
                                    onOpenCourseDetail = { courseId -> navController.navigate(ScholarRoute.CourseDetail(courseId)) },
                                    onOpenCourseDetailTab = { courseId, tab -> navController.navigate(ScholarRoute.CourseDetail(courseId, tab)) },
                                    onCreateCourse = { code, name, credits, colorKey, minPct, targetPct, slots ->
                                        coursesVm.saveCourse(
                                            existing = null,
                                            code = code,
                                            name = name,
                                            credits = credits,
                                            colorKey = colorKey,
                                            attendanceMinimumPercent = minPct,
                                            attendanceTargetPercent = targetPct,
                                            slots = slots,
                                        )
                                    },
                                    onLoadSampleSemester = taskViewModel::loadSampleSemester,
                                    onSelectSemester = coursesVm::setActiveSemester,
                                    onCreateSemester = coursesVm::createSemester,
                                    openAddCourseSignal = openCreateCourseSignal,
                                    onConsumeAddCourseSignal = { openCreateCourseSignal = 0 },
                                )
                            }

                            composable<ScholarRoute.CourseDetail> { entry ->
                                val route = entry.toRoute<ScholarRoute.CourseDetail>()
                                val coursesVm: CoursesViewModel = hiltViewModel()
                                val detailState by coursesVm.observeCourseDetail(route.courseId)
                                    .collectAsStateWithLifecycle(initialValue = CourseDetailUiState())

                                CourseDetailScreen(
                                    state = detailState,
                                    initialTab = route.initialTab,
                                    onBack = { navController.popBackStack() },
                                    onUpdateCourse = { code, name, credits, colorKey, minPct, targetPct, slots ->
                                        coursesVm.saveCourse(
                                            existing = detailState.course,
                                            code = code,
                                            name = name,
                                            credits = credits,
                                            colorKey = colorKey,
                                            attendanceMinimumPercent = minPct,
                                            attendanceTargetPercent = targetPct,
                                            slots = slots,
                                        )
                                    },
                                    onDeleteCourse = coursesVm::deleteCourse,
                                    onRecordAttendance = { cid, date, slotId, status, note ->
                                        coursesVm.logAttendance(cid, status, date, slotId, note)
                                    },
                                    onUpdateAttendance = coursesVm::updateAttendanceRecord,
                                    onBulkRecordAttendance = coursesVm::bulkRecordAttendance,
                                    onRestoreAttendance = coursesVm::restoreAttendanceRecord,
                                    onDeleteAttendance = coursesVm::deleteAttendance,
                                    onAddSyllabusTopic = { cid, mod, title, mins, order, revDay, examId, notes ->
                                        coursesVm.addSyllabusTopic(cid, mod, title, mins, order, revDay, examId, notes)
                                    },
                                    onSaveSyllabusTopic = coursesVm::saveSyllabusTopic,
                                    onBulkAddSyllabusTopics = coursesVm::bulkAddSyllabusTopics,
                                    onSetTopicMastery = coursesVm::setTopicMastery,
                                    onToggleTopicCompleted = coursesVm::toggleTopicCompleted,
                                    onMoveTopic = coursesVm::moveTopicWithinModule,
                                    onScheduleStudyTask = { c, t -> coursesVm.scheduleStudyTaskForTopic(c, t) },
                                    onStartFocusForTopic = { c, t ->
                                        focusViewModel.setContextSelection(c.id, null, t.id)
                                        navigateTopLevel(ScholarRoute.Focus(-1L, c.id))
                                    },
                                    onDeleteSyllabusTopic = coursesVm::deleteSyllabusTopic,
                                    onSaveAssessment = coursesVm::saveAssessment,
                                    onLinkExamToGrade = coursesVm::linkExamToGrade,
                                    onDeleteAssessment = coursesVm::deleteAssessment,
                                    onToggleTask = taskViewModel::toggleTaskCompletion,
                                    onOpenTaskDetail = { editingTaskItem = it },
                                    onSnoozeTaskTomorrow = {
                                        taskViewModel.snoozeTaskToDate(it, LocalDate.now().plusDays(1).toEpochDay())
                                    },
                                    onStartFocusForTask = { task ->
                                        focusViewModel.setContextSelection(task.courseId, task.id)
                                        navigateTopLevel(ScholarRoute.Focus(task.id, task.courseId ?: -1L))
                                    },
                                    onDeleteTask = taskViewModel::deleteTask,
                                    onQuickAddForCourse = { cid ->
                                        quickAddCourseId = cid
                                        showQuickAdd = true
                                    },
                                )
                            }

                            composable<ScholarRoute.Focus> {
                                val focusState by focusViewModel.uiState.collectAsStateWithLifecycle()
                                FocusScreen(
                                    state = focusState,
                                    tickStateFlow = focusViewModel.tickState,
                                    onSyncClock = focusViewModel::syncTimerWithClock,
                                    onSelectMode = { mode, duration -> focusViewModel.selectMode(mode, duration) },
                                    onSelectCustomDuration = focusViewModel::selectCustomDuration,
                                    onToggleStartPause = focusViewModel::toggleStartPause,
                                    onReset = focusViewModel::resetTimer,
                                    onFinishAndLog = focusViewModel::finishAndLogNow,
                                    onStartBreak = focusViewModel::startBreakPhase,
                                    onSkipBreak = focusViewModel::skipBreakToFocus,
                                    onSelectContext = focusViewModel::setContextSelection,
                                    onUpdateSession = focusViewModel::updateFocusSession,
                                    onDeleteSession = focusViewModel::deleteFocusSession,
                                )
                            }

                            composable<ScholarRoute.Inbox> {
                                SmartListScreen(
                                    kind = SmartListKind.INBOX,
                                    state = taskState,
                                    onToggleTask = taskViewModel::toggleTaskCompletion,
                                    onOpenTaskDetail = { editingTaskItem = it },
                                    onSnoozeTaskTomorrow = {
                                        taskViewModel.snoozeTaskToDate(it, LocalDate.now().plusDays(1).toEpochDay())
                                    },
                                    onStartFocusForTask = { task ->
                                        focusViewModel.setContextSelection(task.courseId, task.id)
                                        navigateTopLevel(ScholarRoute.Focus(task.id, task.courseId ?: -1L))
                                    },
                                    onDeleteTask = taskViewModel::deleteTask,
                                    bulkActions = taskBulkActions,
                                    onSelectionModeChanged = { isBulkSelectionActive = it },
                                )
                            }

                            composable<ScholarRoute.Next7Days> {
                                SmartListScreen(
                                    kind = SmartListKind.NEXT_7_DAYS,
                                    state = taskState,
                                    onToggleTask = taskViewModel::toggleTaskCompletion,
                                    onOpenTaskDetail = { editingTaskItem = it },
                                    onSnoozeTaskTomorrow = {
                                        taskViewModel.snoozeTaskToDate(it, LocalDate.now().plusDays(1).toEpochDay())
                                    },
                                    onStartFocusForTask = { task ->
                                        focusViewModel.setContextSelection(task.courseId, task.id)
                                        navigateTopLevel(ScholarRoute.Focus(task.id, task.courseId ?: -1L))
                                    },
                                    onDeleteTask = taskViewModel::deleteTask,
                                    bulkActions = taskBulkActions,
                                    onSelectionModeChanged = { isBulkSelectionActive = it },
                                )
                            }

                            composable<ScholarRoute.AllTasks> {
                                SmartListScreen(
                                    kind = SmartListKind.ALL_TASKS,
                                    state = taskState,
                                    onToggleTask = taskViewModel::toggleTaskCompletion,
                                    onOpenTaskDetail = { editingTaskItem = it },
                                    onSnoozeTaskTomorrow = {
                                        taskViewModel.snoozeTaskToDate(it, LocalDate.now().plusDays(1).toEpochDay())
                                    },
                                    onStartFocusForTask = { task ->
                                        focusViewModel.setContextSelection(task.courseId, task.id)
                                        navigateTopLevel(ScholarRoute.Focus(task.id, task.courseId ?: -1L))
                                    },
                                    onDeleteTask = taskViewModel::deleteTask,
                                    bulkActions = taskBulkActions,
                                    onSelectionModeChanged = { isBulkSelectionActive = it },
                                )
                            }

                            composable<ScholarRoute.SmartList> { entry ->
                                val route = entry.toRoute<ScholarRoute.SmartList>()
                                SmartListScreen(
                                    kind = route.kind,
                                    state = taskState,
                                    onToggleTask = taskViewModel::toggleTaskCompletion,
                                    onOpenTaskDetail = { editingTaskItem = it },
                                    onSnoozeTaskTomorrow = {
                                        taskViewModel.snoozeTaskToDate(it, LocalDate.now().plusDays(1).toEpochDay())
                                    },
                                    onStartFocusForTask = { task ->
                                        focusViewModel.setContextSelection(task.courseId, task.id)
                                        navigateTopLevel(ScholarRoute.Focus(task.id, task.courseId ?: -1L))
                                    },
                                    onDeleteTask = taskViewModel::deleteTask,
                                    bulkActions = taskBulkActions,
                                    onSelectionModeChanged = { isBulkSelectionActive = it },
                                )
                            }

                            composable<ScholarRoute.Matrix> {
                                EisenhowerMatrixScreen(
                                    state = taskState,
                                    onToggleTask = taskViewModel::toggleTaskCompletion,
                                    onOpenTaskDetail = { editingTaskItem = it },
                                    onMoveQuadrant = taskViewModel::updateTaskEisenhower,
                                )
                            }

                            composable<ScholarRoute.Kanban> {
                                KanbanBoardScreen(
                                    state = taskState,
                                    onUpdateStatus = taskViewModel::updateTaskStatus,
                                    onOpenTaskDetail = { editingTaskItem = it },
                                )
                            }

                            composable<ScholarRoute.Exams> {
                                val examsVm: ExamsViewModel = hiltViewModel()
                                val examsState by examsVm.uiState.collectAsStateWithLifecycle()
                                ExamsScreen(
                                    state = examsState,
                                    onSaveExam = examsVm::saveExam,
                                    onDeleteExam = examsVm::deleteExam,
                                    onPreviewStudyPlan = examsVm::previewStudyPlan,
                                    onCommitStudyPlan = examsVm::commitStudyPlan,
                                    initialExamId = pendingExamDetailId,
                                    onInitialExamConsumed = { pendingExamDetailId = null },
                                )
                            }

                            composable<ScholarRoute.Analytics> {
                                val analyticsVm: AnalyticsViewModel = hiltViewModel()
                                val analyticsState by analyticsVm.uiState.collectAsStateWithLifecycle()
                                AnalyticsScreen(
                                    state = analyticsState,
                                    onOpenCourse = { cid -> navController.navigate(ScholarRoute.CourseDetail(cid)) },
                                )
                            }

                            composable<ScholarRoute.Settings> {
                                val settingsVm: SettingsViewModel = hiltViewModel()
                                val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()
                                SettingsScreen(
                                    state = settingsState,
                                    onBack = { navController.popBackStack() },
                                    cloudUserEmail = currentUser?.email ?: currentUser?.displayName,
                                    isCloudSignedIn = currentUser != null,
                                    onOpenCloudSync = { navigateTopLevel(ScholarRoute.CloudSync) },
                                    onSetThemeMode = settingsVm::setThemeMode,
                                    onSetAccentPreset = settingsVm::setAccentPreset,
                                    onSetDensity = settingsVm::setDensity,
                                    onSetReducedMotion = settingsVm::setReducedMotion,
                                    onSetReducedTransparency = settingsVm::setReducedTransparency,
                                    onSetEnhancedContrast = settingsVm::setEnhancedContrast,
                                    onSetGradingScale = settingsVm::setGradingScale,
                                    onSetAttendanceTarget = settingsVm::setAttendanceTarget,
                                    onSetAttendanceMinimum = settingsVm::setAttendanceMinimum,
                                    onSetFocusDurations = settingsVm::setFocusDurations,
                                    onSetRemindersEnabled = settingsVm::setRemindersEnabled,
                                    onSetClassRemindersEnabled = settingsVm::setClassRemindersEnabled,
                                    onSetAttendanceRemindersEnabled = settingsVm::setAttendanceRemindersEnabled,
                                    onSetCriticalAttendanceAlertsEnabled = settingsVm::setCriticalAttendanceAlertsEnabled,
                                    onSetFocusAlertsEnabled = settingsVm::setFocusAlertsEnabled,
                                    onSetQuietHours = settingsVm::setQuietHours,
                                    onSetDailyDigest = settingsVm::setDailyDigestEnabled,
                                    onClearAllData = settingsVm::clearAllData,
                                    onExportBackup = settingsVm::exportBackupToUri,
                                    onImportBackup = settingsVm::importBackupFromUri,
                                    onClearMessage = settingsVm::clearMessage,
                                )
                            }

                            composable<ScholarRoute.CloudSync> {
                                val user = currentUser
                                if (user == null) {
                                    CloudAuthScreen(
                                        onAuthSuccess = {
                                            currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                                        },
                                    )
                                } else {
                                    key(user.uid) {
                                        CloudSyncConnectedScreen(
                                            currentUserId = user.uid,
                                            userDisplayName = user.displayName ?: "Student",
                                            userEmail = user.email,
                                            onRestoredFromCloud = {
                                                taskViewModel.rescheduleReminders()
                                                ScholarWidgetUpdater.requestUpdate(appContext)
                                            },
                                            onSignedOut = {
                                                currentUser = null
                                            },
                                        )
                                    }
                                }
                            }

                            if (BuildConfig.DEBUG) {
                                composable<ScholarRoute.DesignShowcase> {
                                    DesignSystemShowcaseScreen(
                                        onBack = { navController.popBackStack() },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickAdd) {
        QuickAddSheet(
            courses = taskState.courses,
            initialCourseId = quickAddCourseId,
            onDismiss = { showQuickAdd = false },
            onCreateTask = { title, notes, courseId, dueDate, dueMin, priority, type, remindMin, recurrence ->
                taskViewModel.saveTask(
                    title = title,
                    notes = notes,
                    courseId = courseId,
                    dueDateEpochDay = dueDate,
                    dueMinuteOfDay = dueMin,
                    priority = priority,
                    taskType = type,
                    reminderMinutesBefore = remindMin,
                    recurrence = recurrence,
                )
            },
        )
    }

    editingTaskItem?.let { item ->
        val freshItem = taskState.allTasks.firstOrNull { it.task.id == item.task.id } ?: item
        TaskDetailSheet(
            item = freshItem,
            courses = taskState.courses,
            onDismiss = { editingTaskItem = null },
            onSave = { updated ->
                taskViewModel.saveTask(
                    existingId = updated.id,
                    title = updated.title,
                    notes = updated.notes,
                    courseId = updated.courseId,
                    examId = updated.examId,
                    dueDateEpochDay = updated.dueDateEpochDay,
                    dueMinuteOfDay = updated.dueMinuteOfDay,
                    priority = updated.priority,
                    status = updated.status,
                    isImportant = updated.isImportant,
                    isUrgent = updated.isUrgent,
                    taskType = updated.taskType,
                    reminderMinutesBefore = updated.reminderMinutesBefore,
                    recurrence = updated.recurrence,
                    estimatedMinutes = updated.estimatedMinutes,
                )
            },
            onToggleSubtask = taskViewModel::toggleSubtask,
            onAddSubtask = taskViewModel::addSubtask,
            onDeleteSubtask = taskViewModel::deleteSubtask,
            onStartFocus = { task ->
                editingTaskItem = null
                focusViewModel.setContextSelection(task.courseId, task.id)
                navigateTopLevel(ScholarRoute.Focus(task.id, task.courseId ?: -1L))
            },
            onDeleteTask = taskViewModel::deleteTask,
        )
    }
}
