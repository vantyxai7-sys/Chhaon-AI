package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ReportCategory(val label: String, val hiLabel: String) {
    SHADE_GAP("Shade gap", "छाँव की कमी"),
    HEAT_EXPOSED("Heat-exposed spot", "तेज़ धूप वाला स्थान"),
    MISSING_TREE("Missing tree", "पेड़ की कमी"),
    DAMAGED_TREE("Damaged tree", "क्षतिग्रस्त पेड़"),
    PLANTING_SITE("Planting opportunity", "पौधारोपण स्थान"),
    WATERING_ISSUE("Watering problem", "सिंचाई समस्या"),
    MAINTENANCE("Maintenance need", "रखरखाव ज़रूरत");

    companion object {
        fun safeFrom(raw: String): ReportCategory = entries.firstOrNull { it.name == raw } ?: SHADE_GAP
    }
}

enum class ExposureLevel(val label: String, val points: Int) {
    VULNERABLE_HIGH("Children, elderly, patients or vendors", 40),
    MANY_PASSERSBY("Many passers-by", 28),
    FEW_PEOPLE("Few people", 12);

    companion object {
        fun safeFrom(raw: String): ExposureLevel = entries.firstOrNull { it.name == raw } ?: MANY_PASSERSBY
    }
}

enum class SunLevel(val label: String, val points: Int) {
    MOST_DAY("Most of the day", 30),
    HALF_DAY("Half the day", 20),
    FEW_HOURS("A few hours", 8);

    companion object {
        fun safeFrom(raw: String): SunLevel = entries.firstOrNull { it.name == raw } ?: HALF_DAY
    }
}

enum class ShadeLevel(val label: String, val points: Int) {
    NONE("No existing shade", 30),
    SOME("Some partial shade", 16),
    PLENTY("Plenty of shade", 4);

    companion object {
        fun safeFrom(raw: String): ShadeLevel = entries.firstOrNull { it.name == raw } ?: SOME
    }
}

enum class PriorityBand(val label: String) {
    HIGH("High Priority"),
    MEDIUM("Medium Priority"),
    LOW("Low Priority");

    companion object {
        fun safeFrom(raw: String): PriorityBand = entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class HealthState(val label: String) {
    HEALTHY("Healthy"),
    NEEDS_ATTENTION("Needs Attention"),
    CRITICAL("Critical"),
    DEAD("Dead"),
    UNKNOWN("Unknown");

    companion object {
        fun safeFrom(raw: String): HealthState = entries.firstOrNull { it.name == raw } ?: UNKNOWN
    }
}

enum class CareActionType(val label: String) {
    WATERED("Watered"),
    INSPECTED("Inspected"),
    PRUNED("Pruned"),
    MULCHED("Mulched"),
    FERTILIZED("Fertilized"),
    MEASURED("Measured");

    companion object {
        fun safeFrom(raw: String): CareActionType = entries.firstOrNull { it.name == raw } ?: INSPECTED
    }
}

enum class ProjectStatus(val label: String) {
    DRAFT("Draft"),
    PUBLISHED("Published"),
    ACCEPTING_VOLUNTEERS("Accepting Volunteers"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    ARCHIVED("Archived");

    companion object {
        fun safeFrom(raw: String): ProjectStatus = entries.firstOrNull { it.name == raw } ?: ACCEPTING_VOLUNTEERS
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val countryCode: String = "IN",
    val city: String = "Pune",
    val languageCode: String = "en",
    val themeMode: String = "SYSTEM",
    val unitSystem: String = "METRIC",
    val interests: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShadeReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reporterName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = ReportCategory.SHADE_GAP.name,
    val locationName: String = "",
    val city: String = "Pune",
    val countryCode: String = "IN",
    val latitude: Double = 18.5204,
    val longitude: Double = 73.8567,
    val exposureLevel: String = ExposureLevel.MANY_PASSERSBY.name,
    val sunLevel: String = SunLevel.MOST_DAY.name,
    val shadeLevel: String = ShadeLevel.NONE.name,
    val priorityScore: Long = 0L,
    val priorityBand: String = PriorityBand.MEDIUM.name,
    val scoringVersion: String = "IN-v1.0",
    val waterAvailable: Boolean = false,
    val status: String = "SUBMITTED",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TreePassport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val treeCode: String = "",
    val speciesId: String = "",
    val commonName: String = "",
    val scientificName: String = "",
    val locationName: String = "",
    val city: String = "Pune",
    val countryCode: String = "IN",
    val latitude: Double = 18.5204,
    val longitude: Double = 73.8567,
    val plantedDate: String = "",
    val heightMeters: Double = 1.5,
    val canopyWidthMeters: Double = 0.8,
    val healthState: String = HealthState.HEALTHY.name,
    val notes: String = "",
    val visibility: String = "PUBLIC",
    val careLogCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CareLog(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val treeId: String = "",
    val actionType: String = CareActionType.WATERED.name,
    val healthState: String = HealthState.HEALTHY.name,
    val note: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val organizingEntity: String = "",
    val city: String = "Pune",
    val countryCode: String = "IN",
    val description: String = "",
    val maintenancePlan: String = "",
    val latitude: Double = 18.5204,
    val longitude: Double = 73.8567,
    val targetTreeCount: Long = 25L,
    val verifiedPlantedCount: Long = 0L,
    val eventDateLabel: String = "",
    val status: String = ProjectStatus.ACCEPTING_VOLUNTEERS.name,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectMembership(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val projectName: String = "",
    val role: String = "VOLUNTEER",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = "SPECIES",
    val itemId: String = "",
    val title: String = "",
    val subtitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "SYSTEM",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)
