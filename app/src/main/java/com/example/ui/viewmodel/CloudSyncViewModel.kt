package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.CloudWorkspaceSnapshot
import com.example.data.local.ScholarDao
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ScholarRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface CloudSyncEntryPoint {
    fun cloudSyncRepository(): CloudSyncRepository
    fun scholarRepository(): ScholarRepository
    fun scholarDao(): ScholarDao
    fun userPreferencesRepository(): UserPreferencesRepository
}

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

data class LocalWorkspaceCounts(
    val semesters: Int = 0,
    val courses: Int = 0,
    val tasks: Int = 0,
    val exams: Int = 0,
    val focusSessions: Int = 0,
) {
    val totalObserved: Int
        get() = semesters + courses + tasks + exams + focusSessions
}

data class CloudActionState(
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class CloudSyncViewModel(
    private val cloudRepo: CloudSyncRepository,
    private val localRepo: ScholarRepository,
    private val prefsRepo: UserPreferencesRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
) : ViewModel() {

    val cloudWorkspaceState: StateFlow<CloudUiState<CloudWorkspaceSnapshot>> =
        cloudRepo.observeCloudWorkspace(currentUserId)
            .map<CloudWorkspaceSnapshot, CloudUiState<CloudWorkspaceSnapshot>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing cloud workspace", rootError)
                emit(CloudUiState.Error(rootError.localizedMessage ?: "Failed to load cloud workspace"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = CloudUiState.Loading,
            )

    val localCounts: StateFlow<LocalWorkspaceCounts> = combine(
        localRepo.semesters,
        localRepo.allCourses,
        localRepo.tasksWithSubtasks,
        localRepo.exams,
        localRepo.focusSessions,
    ) { semesters, courses, tasks, exams, focus ->
        LocalWorkspaceCounts(
            semesters = semesters.size,
            courses = courses.size,
            tasks = tasks.size,
            exams = exams.size,
            focusSessions = focus.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = LocalWorkspaceCounts(),
    )

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UserPreferences(),
    )

    private val _actionState = MutableStateFlow(CloudActionState())
    val actionState: StateFlow<CloudActionState> = _actionState.asStateFlow()

    init {
        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                val autoSync = preferences.value.cloudAutoSyncEnabled
                cloudRepo.ensureUserProfile(currentUserId, userDisplayName, autoSync)
            }
        }
    }

    fun syncLocalToCloud() {
        if (_actionState.value.isBusy || currentUserId.isBlank()) return
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val result = cloudRepo.pushLocalWorkspaceToCloud(
                userId = currentUserId,
                displayName = userDisplayName,
                autoSyncEnabled = preferences.value.cloudAutoSyncEnabled,
            )
            result.onSuccess { summary ->
                prefsRepo.setLastCloudSyncMillis(System.currentTimeMillis())
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Synced ${summary.totalRecords} records to cloud.",
                        errorMessage = null,
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = null,
                        errorMessage = err.localizedMessage ?: "Cloud sync failed.",
                    )
                }
            }
        }
    }

    fun restoreCloudToLocal(onRestored: () -> Unit) {
        if (_actionState.value.isBusy || currentUserId.isBlank()) return
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val result = cloudRepo.pullCloudWorkspaceToLocal(currentUserId)
            result.onSuccess { summary ->
                prefsRepo.setLastCloudSyncMillis(System.currentTimeMillis())
                onRestored()
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Restored ${summary.totalRecords} records from cloud.",
                        errorMessage = null,
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = null,
                        errorMessage = err.localizedMessage ?: "Cloud restore failed.",
                    )
                }
            }
        }
    }

    fun toggleAutoSync(enabled: Boolean) {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            prefsRepo.setCloudAutoSyncEnabled(enabled)
            val result = cloudRepo.setAutoSyncEnabled(currentUserId, enabled)
            result.onSuccess {
                _actionState.update {
                    it.copy(
                        statusMessage = if (enabled) "Auto-sync enabled." else "Auto-sync paused.",
                        errorMessage = null,
                    )
                }
            }.onFailure { err ->
                _actionState.update {
                    it.copy(
                        errorMessage = err.localizedMessage ?: "Failed to update auto-sync preference.",
                    )
                }
            }
        }
    }

    fun clearStatus() {
        _actionState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private companion object {
        const val TAG = "CloudSyncVM"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
