package com.example.ui.screens.cloud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.GoogleSignInButton
import com.example.auth.signOutFromCloud
import com.example.ui.components.ScholarCard
import com.example.ui.components.ScholarConfirmDialog
import com.example.ui.components.ScholarHairlineDivider
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.CloudSyncEntryPoint
import com.example.ui.viewmodel.CloudSyncViewModel
import com.example.ui.viewmodel.CloudUiState
import dagger.hilt.android.EntryPointAccessors
import java.text.DateFormat
import java.util.Date

@Composable
fun CloudAuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text("Cloud Sync & Backup", style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Keep your academic workspace synced privately across your Android devices.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.secondaryText,
                    )
                }
            }

            item {
                ScholarCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Offline-First Mode Active", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Sign in with Google to enable encrypted Firebase cloud backup and multi-device sync.",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.secondaryText,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    GoogleSignInButton(
                        onAuthSuccess = {
                            errorMessage = null
                            onAuthSuccess()
                        },
                        onAuthError = { msg -> errorMessage = msg },
                    )

                    errorMessage?.let { err ->
                        Spacer(modifier = Modifier.height(10.dp))
                        StatusPill(text = err, color = semantic.critical)
                    }
                }
            }

            item {
                ScholarCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("What Syncs Privately", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val syncedDomains = listOf(
                        "Semesters, enrolled courses & weekly timetable slots",
                        "Tasks, subtasks, recurrence & Eisenhower priority state",
                        "Attendance logs, syllabus topic mastery & readiness",
                        "Scheduled exams, grade assessments & focus study sessions",
                    )
                    syncedDomains.forEachIndexed { idx, label ->
                        Text(
                            text = "• $label",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.secondaryText,
                        )
                        if (idx < syncedDomains.lastIndex) {
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CloudSyncConnectedScreen(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    onRestoredFromCloud: () -> Unit,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val semantic = LocalScholarColors.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CloudSyncViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val ep = EntryPointAccessors.fromApplication(appContext, CloudSyncEntryPoint::class.java)
                CloudSyncViewModel(
                    cloudRepo = ep.cloudSyncRepository(),
                    localRepo = ep.scholarRepository(),
                    prefsRepo = ep.userPreferencesRepository(),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                )
            }
        },
    )

    val cloudState by viewModel.cloudWorkspaceState.collectAsStateWithLifecycle()
    val localCounts by viewModel.localCounts.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val actionState by viewModel.actionState.collectAsStateWithLifecycle()

    var confirmRestore by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text("Cloud Sync & Backup", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Connected to your private Scholar OS cloud workspace",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.secondaryText,
                    )
                    actionState.statusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(6.dp))
                        StatusPill(text = msg, color = semantic.success)
                    }
                    actionState.errorMessage?.let { err ->
                        Spacer(modifier = Modifier.height(6.dp))
                        StatusPill(text = err, color = semantic.critical)
                    }
                }
            }

            item {
                ScholarCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = CircleShape,
                                color = semantic.success.copy(alpha = 0.14f),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDone,
                                        contentDescription = null,
                                        tint = semantic.success,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(userDisplayName.ifBlank { "Student Account" }, style = MaterialTheme.typography.titleMedium)
                                if (!userEmail.isNullOrBlank()) {
                                    Text(
                                        userEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.secondaryText,
                                    )
                                }
                            }
                        }
                        StatusPill(text = "Connected", color = semantic.success)
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = {
                            signOutFromCloud(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut,
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cloud_sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign out")
                    }
                }
            }

            item {
                ScholarCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Automatic Cloud Sync", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Sync academic changes automatically while signed in",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.secondaryText,
                            )
                        }
                        Switch(
                            checked = prefs.cloudAutoSyncEnabled,
                            onCheckedChange = viewModel::toggleAutoSync,
                            modifier = Modifier.testTag("cloud_auto_sync_switch"),
                        )
                    }

                    if (actionState.isBusy) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = viewModel::syncLocalToCloud,
                            enabled = !actionState.isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cloud_push_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Now")
                        }
                        OutlinedButton(
                            onClick = { confirmRestore = true },
                            enabled = !actionState.isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cloud_restore_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }

            item {
                ScholarCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Workspace Comparison", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    when (val state = cloudState) {
                        is CloudUiState.Loading -> {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Connecting to Firestore cloud workspace…",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.secondaryText,
                            )
                        }

                        is CloudUiState.Error -> {
                            StatusPill(text = state.message, color = semantic.critical)
                        }

                        is CloudUiState.Success -> {
                            val remote = state.data
                            val lastSyncMillis = remote.profile?.updatedAt?.toDate()?.time
                                ?: prefs.lastCloudSyncMillis.takeIf { it > 0L }
                            val formattedSync = lastSyncMillis?.let {
                                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
                            } ?: "Not synced yet"

                            Text(
                                "Last synced: $formattedSync",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.secondaryText,
                            )
                            remote.profile?.deviceName?.takeIf { it.isNotBlank() }?.let { dev ->
                                Text(
                                    "Last device: $dev · Total synced records: ${remote.profile.syncedRecordCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.secondaryText,
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            ScholarHairlineDivider()
                            Spacer(modifier = Modifier.height(10.dp))

                            WorkspaceCountRow("Semesters", localCounts.semesters, remote.semesterCount)
                            WorkspaceCountRow("Courses", localCounts.courses, remote.courseCount)
                            WorkspaceCountRow("Tasks", localCounts.tasks, remote.taskCount)
                            WorkspaceCountRow("Exams", localCounts.exams, remote.examCount)
                            WorkspaceCountRow("Focus Sessions", localCounts.focusSessions, remote.focusSessionCount)
                        }
                    }
                }
            }
        }
    }

    if (confirmRestore) {
        ScholarConfirmDialog(
            title = "Restore From Cloud?",
            message = "This replaces your local on-device academic records with the data stored in your Google cloud workspace.",
            confirmLabel = "Restore Data",
            isDestructive = true,
            onConfirm = {
                confirmRestore = false
                viewModel.restoreCloudToLocal(onRestoredFromCloud)
            },
            onDismiss = { confirmRestore = false },
        )
    }
}

@Composable
private fun WorkspaceCountRow(
    label: String,
    localCount: Int,
    cloudCount: Int,
) {
    val semantic = LocalScholarColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = "Device: $localCount  ·  Cloud: $cloudCount",
            style = MaterialTheme.typography.bodySmall,
            color = semantic.secondaryText,
        )
    }
}
