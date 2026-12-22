package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.CheckCircle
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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
import com.example.data.local.TaskWithSubtasks
import com.example.ui.components.QuickAddSheet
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
    val label: String,
    val route: ScholarRoute,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun ScholarAppShell(
    openQuickAddInitially: Boolean = false,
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
    val focusState by focusViewModel.uiState.collectAsStateWithLifecycle()

    var showQuickAdd by remember { mutableStateOf(openQuickAddInitially) }
    var quickAddCourseId by remember { mutableStateOf<Long?>(null) }
    var editingTaskItem by remember { mutableStateOf<TaskWithSubtasks?>(null) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val primaryTabs = remember {
        listOf(
            PrimaryTabItem("Today", ScholarRoute.Today, Icons.Rounded.Today, Icons.Outlined.Today, "nav_today"),
            PrimaryTabItem("Calendar", ScholarRoute.Calendar, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
            PrimaryTabItem("Courses", ScholarRoute.Courses, Icons.Rounded.School, Icons.Outlined.School, "nav_courses"),
            PrimaryTabItem("Focus", ScholarRoute.Focus(), Icons.Rounded.Timer, Icons.Outlined.Timer, "nav_focus"),
        )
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

    if (drawerState.isOpen) {
        BackHandler { scope.launch { drawerState.close() } }
    }

    val isCourseDetail = currentDest?.hasRoute<ScholarRoute.CourseDetail>() == true

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isCourseDetail,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(296.dp)) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Text("Scholar OS", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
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
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.SmartList(SmartListKind.INBOX)) },
                    icon = { Icon(Icons.Outlined.Inbox, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                NavigationDrawerItem(
                    label = { Text("Next 7 Days") },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.SmartList(SmartListKind.NEXT_7_DAYS)) },
                    icon = { Icon(Icons.Outlined.CalendarViewWeek, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                NavigationDrawerItem(
                    label = { Text("All Tasks") },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.SmartList(SmartListKind.ALL_TASKS)) },
                    icon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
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
                    label = { Text("Exams & Study Prep") },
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
                    label = { Text("Settings & Backup") },
                    selected = currentDest?.hasRoute<ScholarRoute.Settings>() == true,
                    onClick = { scope.launch { drawerState.close() }; navigateTopLevel(ScholarRoute.Settings) },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
            }
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    if (!isCourseDetail) {
                        TopAppBar(
                            title = { Text("Scholar OS", style = MaterialTheme.typography.titleMedium) },
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("drawer_menu_button"),
                                ) {
                                    Icon(Icons.Outlined.Menu, contentDescription = "Open navigation menu")
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { navigateTopLevel(ScholarRoute.CloudSync) },
                                    modifier = Modifier.testTag("top_cloud_button"),
                                ) {
                                    Icon(
                                        imageVector = if (currentUser != null) Icons.Rounded.CloudDone else Icons.Outlined.CloudOff,
                                        contentDescription = if (currentUser != null) "Cloud sync connected" else "Cloud sync offline",
                                        tint = if (currentUser != null) LocalScholarColors.current.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = { navigateTopLevel(ScholarRoute.Exams) },
                                    modifier = Modifier.testTag("top_exams_button"),
                                ) {
                                    Icon(Icons.Outlined.Quiz, contentDescription = "Exams and prep")
                                }
                                IconButton(
                                    onClick = { navigateTopLevel(ScholarRoute.Analytics) },
                                    modifier = Modifier.testTag("top_analytics_button"),
                                ) {
                                    Icon(Icons.Outlined.Analytics, contentDescription = "Academic analytics")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                            ),
                        )
                    }
                },
                bottomBar = {
                    if (!useRail && !isCourseDetail) {
                        NavigationBar {
                            primaryTabs.forEach { tab ->
                                val selected = when (tab.route) {
                                    ScholarRoute.Today -> currentDest?.hasRoute<ScholarRoute.Today>() == true
                                    ScholarRoute.Calendar -> currentDest?.hasRoute<ScholarRoute.Calendar>() == true
                                    ScholarRoute.Courses -> currentDest?.hasRoute<ScholarRoute.Courses>() == true
                                    is ScholarRoute.Focus -> currentDest?.hasRoute<ScholarRoute.Focus>() == true
                                    else -> false
                                }
                                NavigationBarItem(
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
                },
                floatingActionButton = {
                    if (!isCourseDetail &&
                        currentDest?.hasRoute<ScholarRoute.Focus>() != true &&
                        currentDest?.hasRoute<ScholarRoute.Settings>() != true &&
                        currentDest?.hasRoute<ScholarRoute.CloudSync>() != true
                    ) {
                        FloatingActionButton(
                            onClick = {
                                quickAddCourseId = null
                                showQuickAdd = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("quick_add_fab"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Quick add task")
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail && !isCourseDetail) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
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

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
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
                                    onLoadSampleSemester = taskViewModel::loadSampleSemester,
                                    onDismissWelcome = taskViewModel::dismissWelcomeBanner,
                                )
                            }

                            composable<ScholarRoute.Calendar> {
                                val calVm: CalendarViewModel = hiltViewModel()
                                val calState by calVm.uiState.collectAsStateWithLifecycle()
                                CalendarScreen(
                                    state = calState,
                                    onSelectDate = calVm::selectDate,
                                    onShiftDate = calVm::shiftDate,
                                    onChangeMode = calVm::setViewMode,
                                    onLogAttendance = calVm::logAttendance,
                                    onToggleTask = calVm::toggleTask,
                                    onOpenTaskDetail = { editingTaskItem = it },
                                    onOpenCourse = { courseId -> navController.navigate(ScholarRoute.CourseDetail(courseId)) },
                                )
                            }

                            composable<ScholarRoute.Courses> {
                                val coursesVm: CoursesViewModel = hiltViewModel()
                                val coursesState by coursesVm.uiState.collectAsStateWithLifecycle()
                                CoursesScreen(
                                    state = coursesState,
                                    onOpenCourseDetail = { courseId -> navController.navigate(ScholarRoute.CourseDetail(courseId)) },
                                    onCreateCourse = { code, name, inst, room, credits, colorKey, target, slots ->
                                        coursesVm.saveCourse(0L, code, name, inst, room, credits, colorKey, target, slots)
                                    },
                                    onLoadSampleSemester = taskViewModel::loadSampleSemester,
                                )
                            }

                            composable<ScholarRoute.CourseDetail> { entry ->
                                val route = entry.toRoute<ScholarRoute.CourseDetail>()
                                val coursesVm: CoursesViewModel = hiltViewModel()
                                val detailState by coursesVm.observeCourseDetail(route.courseId)
                                    .collectAsStateWithLifecycle(initialValue = CourseDetailUiState())

                                CourseDetailScreen(
                                    state = detailState,
                                    onBack = { navController.popBackStack() },
                                    onUpdateCourse = { code, name, inst, room, credits, colorKey, target, slots ->
                                        coursesVm.saveCourse(route.courseId, code, name, inst, room, credits, colorKey, target, slots)
                                    },
                                    onDeleteCourse = coursesVm::deleteCourse,
                                    onLogAttendance = { cid, status -> coursesVm.logAttendance(cid, status) },
                                    onDeleteAttendance = coursesVm::deleteAttendance,
                                    onAddSyllabusTopic = coursesVm::addSyllabusTopic,
                                    onCycleTopicMastery = coursesVm::cycleTopicMastery,
                                    onToggleTopicCompleted = coursesVm::toggleTopicCompleted,
                                    onScheduleStudyTask = coursesVm::scheduleStudyTaskForTopic,
                                    onDeleteSyllabusTopic = coursesVm::deleteSyllabusTopic,
                                    onSaveAssessment = coursesVm::saveAssessment,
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
                                FocusScreen(
                                    state = focusState,
                                    onSelectMode = focusViewModel::selectMode,
                                    onToggleStartPause = focusViewModel::toggleStartPause,
                                    onReset = focusViewModel::resetTimer,
                                    onFinishAndLog = focusViewModel::finishAndLogNow,
                                    onSelectContext = focusViewModel::setContextSelection,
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
                                    onSaveExam = { cid, title, type, date, start, dur, loc, weight, scope ->
                                        examsVm.saveExam(0L, cid, title, type, date, start, dur, loc, weight, scope)
                                    },
                                    onDeleteExam = examsVm::deleteExam,
                                    onPreviewStudyPlan = examsVm::previewStudyPlan,
                                    onCommitStudyPlan = examsVm::commitStudyPlan,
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
                                    cloudUserEmail = currentUser?.email ?: currentUser?.displayName,
                                    isCloudSignedIn = currentUser != null,
                                    onOpenCloudSync = { navigateTopLevel(ScholarRoute.CloudSync) },
                                    onSetThemeMode = settingsVm::setThemeMode,
                                    onSetAccentPreset = settingsVm::setAccentPreset,
                                    onSetDynamicColor = settingsVm::setDynamicColor,
                                    onSetDensity = settingsVm::setDensity,
                                    onSetGradingScale = settingsVm::setGradingScale,
                                    onSetAttendanceTarget = settingsVm::setAttendanceTarget,
                                    onSetFocusDurations = settingsVm::setFocusDurations,
                                    onSetRemindersEnabled = settingsVm::setRemindersEnabled,
                                    onSetDailyDigest = settingsVm::setDailyDigestEnabled,
                                    onLoadSampleSemester = settingsVm::loadSampleSemester,
                                    onClearAllData = settingsVm::clearAllData,
                                    onExportBackup = settingsVm::exportBackupToUri,
                                    onImportBackup = settingsVm::importBackupFromUri,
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
                                                ScholarWidgetUpdater.requestUpdate(appContext)
                                            },
                                            onSignedOut = {
                                                currentUser = null
                                            },
                                        )
                                    }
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
