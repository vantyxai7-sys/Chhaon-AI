package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.AppNotification
import com.example.domain.CareActionType
import com.example.domain.CareLog
import com.example.domain.CommunityProject
import com.example.domain.ExposureLevel
import com.example.domain.HealthState
import com.example.domain.PriorityEngine
import com.example.domain.ProjectMembership
import com.example.domain.ProjectStatus
import com.example.domain.ReportCategory
import com.example.domain.SavedItem
import com.example.domain.ShadeLevel
import com.example.domain.ShadeReport
import com.example.domain.SunLevel
import com.example.domain.TreePassport
import com.example.domain.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChhaonRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing cloud records.")

    // ---- Observations (every top-level list matches firestore.rules predicates) ----

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap -> snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) }

    fun observeMyReports(userId: String): Flow<List<ShadeReport>> =
        db.collection("reports")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(ShadeReport::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observePublicReports(): Flow<List<ShadeReport>> =
        db.collection("reports")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(ShadeReport::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.priorityScore }
            }

    fun observeMyTrees(userId: String): Flow<List<TreePassport>> =
        db.collection("trees")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(TreePassport::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observePublicTrees(): Flow<List<TreePassport>> =
        db.collection("trees")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(TreePassport::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeCareLogs(treeId: String, userId: String, isOwner: Boolean): Flow<List<CareLog>> {
        val base = db.collection("trees").document(treeId).collection("careLogs")
        val query = if (isOwner) {
            base.whereEqualTo("ownerId", userId)
        } else {
            base.whereEqualTo("visibility", "PUBLIC")
        }
        return query.snapshots().map { snap ->
            snap.toObjects(CareLog::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
    }

    fun observePublicProjects(): Flow<List<CommunityProject>> =
        db.collection("projects")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(CommunityProject::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeMemberships(userId: String): Flow<List<ProjectMembership>> =
        db.collection("users").document(userId).collection("projectMemberships")
            .snapshots()
            .map { snap ->
                snap.toObjects(ProjectMembership::class.java, ServerTimestampBehavior.ESTIMATE)
            }

    fun observeSavedItems(userId: String): Flow<List<SavedItem>> =
        db.collection("users").document(userId).collection("savedItems")
            .snapshots()
            .map { snap ->
                snap.toObjects(SavedItem::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        db.collection("users").document(userId).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    // ---- Profile ----

    suspend fun ensureUserProfile(
        displayName: String,
        countryCode: String,
        city: String,
        languageCode: String,
        themeMode: String,
        unitSystem: String
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Community Member" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "countryCode" to countryCode.take(4),
                    "city" to city.ifBlank { "Pune" }.take(80),
                    "languageCode" to if (languageCode == "hi") "hi" else "en",
                    "themeMode" to themeMode,
                    "unitSystem" to unitSystem,
                    "interests" to listOf("REPORTING", "PLANTING", "TREE_CARE"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        countryCode: String,
        city: String,
        languageCode: String,
        themeMode: String,
        unitSystem: String
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "countryCode" to countryCode.take(4),
                    "city" to city.ifBlank { "Pune" }.take(80),
                    "languageCode" to if (languageCode == "hi") "hi" else "en",
                    "themeMode" to themeMode,
                    "unitSystem" to unitSystem,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Reports ----

    suspend fun submitReport(
        reporterName: String,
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
        visibility: String
    ): Result<String> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanLoc = locationName.trim()
            require(cleanTitle.length in 3..120) { "Title must be between 3 and 120 characters." }
            require(cleanDesc.length in 5..1000) { "Description must be between 5 and 1000 characters." }
            require(cleanLoc.length in 2..120) { "Location name must be between 2 and 120 characters." }

            val priority = PriorityEngine.calculate(exposure, sun, shade, waterAvailable, countryCode)
            val docRef = db.collection("reports").document()
            path = docRef.path
            val safeVis = if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC"

            val payload = mapOf(
                "userId" to uid,
                "reporterName" to reporterName.trim().ifBlank { "Member" }.take(80),
                "title" to cleanTitle,
                "description" to cleanDesc,
                "category" to category.name,
                "locationName" to cleanLoc,
                "city" to city.trim().ifBlank { "Pune" }.take(80),
                "countryCode" to countryCode.take(4),
                "latitude" to latitude.coerceIn(-90.0, 90.0),
                "longitude" to longitude.coerceIn(-180.0, 180.0),
                "exposureLevel" to exposure.name,
                "sunLevel" to sun.name,
                "shadeLevel" to shade.name,
                "priorityScore" to priority.score.toLong(),
                "priorityBand" to priority.band.name,
                "scoringVersion" to priority.version,
                "waterAvailable" to waterAvailable,
                "status" to "SUBMITTED",
                "visibility" to safeVis,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            addNotificationInternal(
                uid = uid,
                title = "Report submitted",
                message = "\"$cleanTitle\" scored ${priority.score}/100 (${priority.band.label}).",
                category = "REPORT"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReport(reportId: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            require(reportId.isNotBlank()) { "Invalid report ID" }
            db.collection("reports").document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Tree Passports & Care Logs ----

    suspend fun registerTree(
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
        visibility: String
    ): Result<String> {
        var path = "trees"
        return try {
            val uid = requireUserId()
            val cleanLoc = locationName.trim()
            require(cleanLoc.length in 2..120) { "Location must be between 2 and 120 characters." }

            val docRef = db.collection("trees").document()
            path = docRef.path
            val year = SimpleDateFormat("yyyy", Locale.US).format(Date())
            val plantedDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val shortCode = docRef.id.take(4).uppercase(Locale.US)
            val treeCode = "CH-$year-$shortCode"
            val safeVis = if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC"

            val payload = mapOf(
                "userId" to uid,
                "treeCode" to treeCode,
                "speciesId" to speciesId.take(60),
                "commonName" to commonName.trim().take(80),
                "scientificName" to scientificName.trim().take(120),
                "locationName" to cleanLoc,
                "city" to city.trim().ifBlank { "Pune" }.take(80),
                "countryCode" to countryCode.take(4),
                "latitude" to latitude.coerceIn(-90.0, 90.0),
                "longitude" to longitude.coerceIn(-180.0, 180.0),
                "plantedDate" to plantedDate,
                "heightMeters" to heightMeters.coerceIn(0.1, 120.0),
                "canopyWidthMeters" to canopyWidthMeters.coerceIn(0.1, 80.0),
                "healthState" to healthState.name,
                "notes" to notes.trim().take(600),
                "visibility" to safeVis,
                "careLogCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            addNotificationInternal(
                uid = uid,
                title = "Tree Passport created",
                message = "$commonName registered as $treeCode.",
                category = "TREE"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCareLog(
        treeId: String,
        actionType: CareActionType,
        healthState: HealthState,
        note: String,
        visibility: String
    ): Result<Unit> {
        var path = "trees/$treeId/careLogs"
        return try {
            val uid = requireUserId()
            require(treeId.isNotBlank()) { "Tree ID required" }
            val safeVis = if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC"
            val treeRef = db.collection("trees").document(treeId)
            val logRef = treeRef.collection("careLogs").document()
            path = logRef.path

            val batch = db.batch()
            batch.set(
                logRef,
                mapOf(
                    "ownerId" to uid,
                    "treeId" to treeId,
                    "actionType" to actionType.name,
                    "healthState" to healthState.name,
                    "note" to note.trim().take(400),
                    "visibility" to safeVis,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                treeRef,
                mapOf(
                    "healthState" to healthState.name,
                    "careLogCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTree(treeId: String): Result<Unit> {
        val path = "trees/$treeId"
        return try {
            requireUserId()
            require(treeId.isNotBlank()) { "Invalid tree ID" }
            db.collection("trees").document(treeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Projects & Memberships ----

    suspend fun createProject(
        name: String,
        organizingEntity: String,
        city: String,
        countryCode: String,
        description: String,
        maintenancePlan: String,
        latitude: Double,
        longitude: Double,
        targetTreeCount: Int,
        eventDateLabel: String
    ): Result<String> {
        var path = "projects"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanDesc = description.trim()
            val cleanOrg = organizingEntity.trim().ifBlank { "Community Group" }
            require(cleanName.length in 3..120) { "Project name must be 3–120 characters." }
            require(cleanDesc.length in 5..1000) { "Description must be 5–1000 characters." }

            val docRef = db.collection("projects").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "organizingEntity" to cleanOrg.take(100),
                "city" to city.trim().ifBlank { "Pune" }.take(80),
                "countryCode" to countryCode.take(4),
                "description" to cleanDesc,
                "maintenancePlan" to maintenancePlan.trim().take(600),
                "latitude" to latitude.coerceIn(-90.0, 90.0),
                "longitude" to longitude.coerceIn(-180.0, 180.0),
                "targetTreeCount" to targetTreeCount.coerceIn(1, 100000).toLong(),
                "verifiedPlantedCount" to 0L,
                "eventDateLabel" to eventDateLabel.trim().ifBlank { "Upcoming" }.take(60),
                "status" to ProjectStatus.ACCEPTING_VOLUNTEERS.name,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            addNotificationInternal(
                uid = uid,
                title = "Project published",
                message = "\"$cleanName\" is now open for volunteers.",
                category = "PROJECT"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleJoinProject(project: CommunityProject, currentlyJoined: Boolean): Result<Unit> {
        var path = "users/unknown/projectMemberships/${project.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("projectMemberships").document(project.id)
            path = ref.path
            if (currentlyJoined) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "projectId" to project.id,
                        "projectName" to project.name.take(120),
                        "role" to "VOLUNTEER",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                addNotificationInternal(
                    uid = uid,
                    title = "Joined planting project",
                    message = "You registered for \"${project.name}\".",
                    category = "PROJECT"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Saved Items & Notifications ----

    suspend fun toggleSaveItem(
        itemType: String,
        itemId: String,
        title: String,
        subtitle: String,
        currentlySaved: Boolean
    ): Result<Unit> {
        val safeDocId = "${itemType.lowercase(Locale.US)}_$itemId".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        var path = "users/unknown/savedItems/$safeDocId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("savedItems").document(safeDocId)
            path = ref.path
            if (currentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "itemType" to itemType,
                        "itemId" to itemId,
                        "title" to title.take(120),
                        "subtitle" to subtitle.take(160),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        var path = "users/unknown/notifications/$notifId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notifications").document(notifId)
            path = ref.path
            ref.update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun addNotificationInternal(
        uid: String,
        title: String,
        message: String,
        category: String
    ) {
        try {
            db.collection("users").document(uid).collection("notifications").document()
                .set(
                    mapOf(
                        "userId" to uid,
                        "title" to title.take(120),
                        "message" to message.take(300),
                        "category" to category,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/notifications")
        }
    }
}
