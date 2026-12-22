package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.PreferencesManager
import com.example.core.UnitSystem
import com.example.core.UserPreferences
import com.example.core.friendlyFirestoreMessage
import com.example.data.local.OfflineDraftDao
import com.example.data.local.OfflineReportDraft
import com.example.data.remote.ChhaonRepository
import com.example.domain.AppNotification
import com.example.domain.CareActionType
import com.example.domain.CareLog
import com.example.domain.CommunityProject
import com.example.domain.ExposureLevel
import com.example.domain.HealthState
import com.example.domain.ProjectMembership
import com.example.domain.ReferenceCatalog
import com.example.domain.ReportCategory
import com.example.domain.SavedItem
import com.example.domain.ShadeLevel
import com.example.domain.ShadeReport
import com.example.domain.SunLevel
import com.example.domain.TreePassport
import com.example.domain.UiState
import com.example.domain.UserProfile
import com.example.ui.theme.ThemeMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "ChhaonVM"
private const val STOP_TIMEOUT_MS = 5000L

data class ActionFeedback(
    val message: String,
    val isError: Boolean = false
)

class ChhaonViewModel(
    private val repository: ChhaonRepository,
    private val draftDao: OfflineDraftDao,
    private val prefsManager: PreferencesManager,
    val currentUserId: String,
    val userDisplayName: String
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = prefsManager.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = UserPreferences()
    )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("Failed to load profile")

    val myReports: StateFlow<UiState<List<ShadeReport>>> =
        repository.observeMyReports(currentUserId).toUiStateFlow("Failed to load your reports")

    val publicReports: StateFlow<UiState<List<ShadeReport>>> =
        repository.observePublicReports().toUiStateFlow("Failed to load public reports")

    val myTrees: StateFlow<UiState<List<TreePassport>>> =
        repository.observeMyTrees(currentUserId).toUiStateFlow("Failed to load your trees")

    val publicTrees: StateFlow<UiState<List<TreePassport>>> =
        repository.observePublicTrees().toUiStateFlow("Failed to load public trees")

    val projects: StateFlow<UiState<List<CommunityProject>>> =
        repository.observePublicProjects().toUiStateFlow("Failed to load projects")

    val memberships: StateFlow<UiState<List<ProjectMembership>>> =
        repository.observeMemberships(currentUserId).toUiStateFlow("Failed to load memberships")

    val savedItems: StateFlow<UiState<List<SavedItem>>> =
        repository.observeSavedItems(currentUserId).toUiStateFlow("Failed to load saved items")

    val notifications: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).toUiStateFlow("Failed to load notifications")

    val offlineDrafts: StateFlow<List<OfflineReportDraft>> =
        draftDao.observeDrafts(currentUserId).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val _selectedTreeLogs = MutableStateFlow<UiState<List<CareLog>>>(UiState.Loading)
    val selectedTreeLogs: StateFlow<UiState<List<CareLog>>> = _selectedTreeLogs.asStateFlow()

    private val _feedback = MutableStateFlow<ActionFeedback?>(null)
    val feedback: StateFlow<ActionFeedback?> = _feedback.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private var careLogJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            val prefs = preferences.value
            repository.ensureUserProfile(
                displayName = userDisplayName,
                countryCode = prefs.countryCode,
                city = prefs.city,
                languageCode = prefs.languageCode,
                themeMode = prefs.themeMode.name,
                unitSystem = prefs.unitSystem.name
            )
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(VM_TAG, fallbackMessage, rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError, fallbackMessage)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    fun clearFeedback() {
        _feedback.value = null
    }

    fun postMessage(message: String, isError: Boolean = false) {
        _feedback.value = ActionFeedback(message, isError)
    }

    // ---- Preferences ----

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsManager.setThemeMode(mode)
            val p = preferences.value
            repository.updateProfilePreferences(p.countryCode, p.city, p.languageCode, mode.name, p.unitSystem.name)
        }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            prefsManager.setLanguage(code)
            val p = preferences.value
            repository.updateProfilePreferences(p.countryCode, p.city, code, p.themeMode.name, p.unitSystem.name)
        }
    }

    fun setUnitSystem(unit: UnitSystem) {
        viewModelScope.launch {
            prefsManager.setUnitSystem(unit)
            val p = preferences.value
            repository.updateProfilePreferences(p.countryCode, p.city, p.languageCode, p.themeMode.name, unit.name)
        }
    }

    fun setCity(countryCode: String, city: String) {
        viewModelScope.launch {
            prefsManager.setLocation(countryCode, city)
            val p = preferences.value
            repository.updateProfilePreferences(countryCode, city, p.languageCode, p.themeMode.name, p.unitSystem.name)
            postMessage("Location set to $city")
        }
    }

    // ---- Reports & Offline Drafts ----

    fun submitReport(
        title: String,
        description: String,
        category: ReportCategory,
        locationName: String,
        city: String,
        countryCode: String,
        latitude: Double,
        longitude: Double,
        exposure: ExposureLevel,
        sun: SunLevel,
        shade: ShadeLevel,
        waterAvailable: Boolean,
        visibility: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitReport(
                reporterName = userDisplayName,
                title = title,
                description = description,
                category = category,
                locationName = locationName,
                city = city,
                countryCode = countryCode,
                latitude = latitude,
                longitude = longitude,
                exposure = exposure,
                sun = sun,
                shade = shade,
                waterAvailable = waterAvailable,
                visibility = visibility
            )
            _isBusy.value = false
            result.onSuccess {
                postMessage("Shade-gap report submitted.")
                onSuccess()
            }.onFailure { err ->
                postMessage(friendlyFirestoreMessage(err, err.localizedMessage ?: "Failed to submit report."), true)
            }
        }
    }

    fun saveOfflineDraft(
        title: String,
        description: String,
        category: ReportCategory,
        locationName: String,
        city: String,
        countryCode: String,
        latitude: Double,
        longitude: Double,
        exposure: ExposureLevel,
        sun: SunLevel,
        shade: ShadeLevel,
        waterAvailable: Boolean,
        visibility: String,
        localPhotoUri: String?,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            draftDao.insert(
                OfflineReportDraft(
                    userId = currentUserId,
                    title = title.trim().ifBlank { "Untitled Shade Report" },
                    description = description.trim(),
                    category = category.name,
                    locationName = locationName.trim().ifBlank { city },
                    city = city,
                    countryCode = countryCode,
                    latitude = latitude,
                    longitude = longitude,
                    exposureLevel = exposure.name,
                    sunLevel = sun.name,
                    shadeLevel = shade.name,
                    waterAvailable = waterAvailable,
                    visibility = visibility,
                    localPhotoUri = localPhotoUri
                )
            )
            postMessage("Saved locally as Offline Draft (not yet published).")
            onSaved()
        }
    }

    fun publishDraft(draft: OfflineReportDraft) {
        viewModelScope.launch {
            _isBusy.value = true
            val cityInfo = ReferenceCatalog.findCity(draft.city)
            val result = repository.submitReport(
                reporterName = userDisplayName,
                title = draft.title.ifBlank { "Shade Gap Report" },
                description = draft.description.ifBlank { "Submitted from offline draft." },
                category = ReportCategory.safeFrom(draft.category),
                locationName = draft.locationName.ifBlank { cityInfo.city },
                city = draft.city,
                countryCode = draft.countryCode,
                latitude = draft.latitude,
                longitude = draft.longitude,
                exposure = ExposureLevel.safeFrom(draft.exposureLevel),
                sun = SunLevel.safeFrom(draft.sunLevel),
                shade = ShadeLevel.safeFrom(draft.shadeLevel),
                waterAvailable = draft.waterAvailable,
                visibility = draft.visibility
            )
            _isBusy.value = false
            result.onSuccess {
                draftDao.deleteById(draft.localId, currentUserId)
                postMessage("Offline draft published to cloud!")
            }.onFailure { err ->
                val msg = friendlyFirestoreMessage(err, err.localizedMessage ?: "Sync failed.")
                draftDao.markSyncError(draft.localId, currentUserId, msg)
                postMessage(msg, true)
            }
        }
    }

    fun deleteDraft(localId: Long) {
        viewModelScope.launch {
            draftDao.deleteById(localId, currentUserId)
            postMessage("Offline draft removed.")
        }
    }

    fun deleteReport(reportId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteReport(reportId)
            result.onSuccess {
                postMessage("Report deleted.")
                onDone()
            }.onFailure { err ->
                postMessage(friendlyFirestoreMessage(err, "Could not delete report."), true)
            }
        }
    }

    // ---- Trees & Care Logs ----

    fun loadCareLogsForTree(tree: TreePassport) {
        careLogJob?.cancel()
        _selectedTreeLogs.value = UiState.Loading
        careLogJob = viewModelScope.launch {
            repository.observeCareLogs(
                treeId = tree.id,
                userId = currentUserId,
                isOwner = tree.userId == currentUserId
            ).catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                _selectedTreeLogs.value = UiState.Error(
                    friendlyFirestoreMessage(fsError ?: error, "Failed to load care history")
                )
            }.collect { logs ->
                _selectedTreeLogs.value = UiState.Success(logs)
            }
        }
    }

    fun registerTree(
        speciesId: String,
        commonName: String,
        scientificName: String,
        locationName: String,
        city: String,
        countryCode: String,
        latitude: Double,
        longitude: Double,
        heightMeters: Double,
        canopyWidthMeters: Double,
        healthState: HealthState,
        notes: String,
        visibility: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.registerTree(
                speciesId = speciesId,
                commonName = commonName,
                scientificName = scientificName,
                locationName = locationName,
                city = city,
                countryCode = countryCode,
                latitude = latitude,
                longitude = longitude,
                heightMeters = heightMeters,
                canopyWidthMeters = canopyWidthMeters,
                healthState = healthState,
                notes = notes,
                visibility = visibility
            )
            _isBusy.value = false
            result.onSuccess {
                postMessage("Tree Passport registered!")
                onSuccess()
            }.onFailure { err ->
                postMessage(friendlyFirestoreMessage(err, err.localizedMessage ?: "Failed to register tree."), true)
            }
        }
    }

    fun addCareLog(
        tree: TreePassport,
        actionType: CareActionType,
        healthState: HealthState,
        note: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addCareLog(
                treeId = tree.id,
                actionType = actionType,
                healthState = healthState,
                note = note,
                visibility = tree.visibility
            )
            _isBusy.value = false
            result.onSuccess {
                postMessage("Care log recorded.")
                onSuccess()
            }.onFailure { err ->
                postMessage(friendlyFirestoreMessage(err, "Failed to add care log."), true)
            }
        }
    }

    fun deleteTree(treeId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteTree(treeId)
            result.onSuccess {
                postMessage("Tree Passport deleted.")
                onDone()
            }.onFailure { err ->
                postMessage(friendlyFirestoreMessage(err, "Could not delete tree."), true)
            }
        }
    }

    // ---- Projects ----

    fun createProject(
        name: String,
        organizingEntity: String,
        city: String,
        countryCode: String,
        description: String,
        maintenancePlan: String,
        latitude: Double,
        longitude: Double,
        targetTreeCount: Int,
        eventDateLabel: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createProject(
                name = name,
                organizingEntity = organizingEntity,
                city = city,
                countryCode = countryCode,
                description = description,
                maintenancePlan = maintenancePlan,
                latitude = latitude,
                longitude = longitude,
                targetTreeCount = targetTreeCount,
                eventDateLabel = eventDateLabel
            )
            _isBusy.value = false
            result.onSuccess {
                postMessage("Community project published!")
                onSuccess()
            }.onFailure { err ->
                postMessage(friendlyFirestoreMessage(err, err.localizedMessage ?: "Failed to create project."), true)
            }
        }
    }

    fun toggleJoinProject(project: CommunityProject, isJoined: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleJoinProject(project, isJoined)
            result.onSuccess {
                postMessage(if (isJoined) "Left project." else "Registered as volunteer for ${project.name}!")
            }.onFailure { err ->
                postMessage(friendlyFirestoreMessage(err, "Failed to update registration."), true)
            }
        }
    }

    // ---- Bookmarks & Notifications ----

    fun toggleSaveItem(
        itemType: String,
        itemId: String,
        title: String,
        subtitle: String,
        currentlySaved: Boolean
    ) {
        viewModelScope.launch {
            val result = repository.toggleSaveItem(itemType, itemId, title, subtitle, currentlySaved)
            result.onSuccess {
                postMessage(if (currentlySaved) "Removed from saved." else "Saved to your list.")
            }.onFailure { err ->
                postMessage(friendlyFirestoreMessage(err, "Could not update saved item."), true)
            }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notifId)
        }
    }
}
