package com.example.ui.screens

import androidx.compose.ui.graphics.Color
import com.example.domain.CommunityProject
import com.example.domain.PriorityBand
import com.example.domain.ShadeLevel
import com.example.domain.ShadeReport
import com.example.domain.SunLevel
import com.example.domain.TreePassport
import com.example.ui.theme.Leaf
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class MapFilter(val label: String) {
    ALL("All"),
    HIGH_PRIORITY("High"),
    MEDIUM_PRIORITY("Medium"),
    LOW_PRIORITY("Low"),
    SHADE_GAPS("Shade Gaps"),
    TREES("Trees"),
    PROJECTS("Projects")
}

data class MapLayerState(
    val showHeatIslands: Boolean = true,
    val showCanopyCooling: Boolean = true,
    val showShadeGaps: Boolean = true,
    val showTrees: Boolean = true,
    val showProjects: Boolean = true
)

sealed interface MapRecordItem {
    val id: String
    val title: String
    val subtitle: String
    val lat: Double
    val lng: Double
    val pinColor: Color
    val isPrivate: Boolean

    data class ReportItem(val report: ShadeReport) : MapRecordItem {
        override val id: String = "r_${report.id}"
        override val title: String = report.title
        override val subtitle: String = "${report.locationName} · ${report.city}"
        override val lat: Double = report.latitude
        override val lng: Double = report.longitude
        override val isPrivate: Boolean = report.visibility != "PUBLIC"
        override val pinColor: Color = when (PriorityBand.safeFrom(report.priorityBand)) {
            PriorityBand.HIGH -> StatusError
            PriorityBand.MEDIUM -> StatusWarning
            PriorityBand.LOW -> StatusSuccess
        }

        /** Normalized 0.25..1.0 heat-island contribution derived strictly from the real report score and sun/shade factors. */
        val heatWeight: Float
            get() {
                val base = (report.priorityScore.toFloat() / 100f).coerceIn(0.15f, 1.0f)
                val sunBoost = when (SunLevel.safeFrom(report.sunLevel)) {
                    SunLevel.MOST_DAY -> 0.14f
                    SunLevel.HALF_DAY -> 0.05f
                    SunLevel.FEW_HOURS -> 0f
                }
                val shadeBoost = when (ShadeLevel.safeFrom(report.shadeLevel)) {
                    ShadeLevel.NONE -> 0.12f
                    ShadeLevel.SOME -> 0.03f
                    ShadeLevel.PLENTY -> -0.10f
                }
                return (base + sunBoost + shadeBoost).coerceIn(0.22f, 1.0f)
            }
    }

    data class TreeItem(val tree: TreePassport) : MapRecordItem {
        override val id: String = "t_${tree.id}"
        override val title: String = "${tree.commonName} (${tree.treeCode})"
        override val subtitle: String = "${tree.locationName} · ${tree.city}"
        override val lat: Double = tree.latitude
        override val lng: Double = tree.longitude
        override val isPrivate: Boolean = tree.visibility != "PUBLIC"
        override val pinColor: Color = Leaf
    }

    data class ProjectItem(val project: CommunityProject) : MapRecordItem {
        override val id: String = "p_${project.id}"
        override val title: String = project.name
        override val subtitle: String = "${project.city} · ${project.eventDateLabel}"
        override val lat: Double = project.latitude
        override val lng: Double = project.longitude
        override val isPrivate: Boolean = project.visibility != "PUBLIC"
        override val pinColor: Color = Color(0xFF2D6A8A)
    }
}

data class HeatCluster(
    val id: String,
    val lat: Double,
    val lng: Double,
    val reportCount: Int,
    val peakScore: Int,
    val avgHeatWeight: Float,
    val topLocation: String
)

/** Real great-circle distance in kilometers using the Haversine formula. */
fun haversineDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLng / 2) * sin(dLng / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadiusKm * c
}

fun formatDistance(distanceKm: Double): String {
    return if (distanceKm < 1.0) {
        "${(distanceKm * 1000).toInt().coerceAtLeast(1)} m"
    } else {
        String.format(Locale.US, "%.1f km", distanceKm)
    }
}

/**
 * Groups nearby real ShadeReports within [clusterRadiusKm] into urban heat-island hotspots
 * so overlapping high-exposure reports combine into a stronger thermal contour.
 */
fun computeHeatClusters(
    reports: List<MapRecordItem.ReportItem>,
    clusterRadiusKm: Double = 0.8
): List<HeatCluster> {
    if (reports.isEmpty()) return emptyList()
    val visited = BooleanArray(reports.size)
    val clusters = mutableListOf<HeatCluster>()

    for (i in reports.indices) {
        if (visited[i]) continue
        visited[i] = true
        val group = mutableListOf(reports[i])

        for (j in i + 1 until reports.size) {
            if (!visited[j]) {
                val dist = haversineDistanceKm(reports[i].lat, reports[i].lng, reports[j].lat, reports[j].lng)
                if (dist <= clusterRadiusKm) {
                    visited[j] = true
                    group.add(reports[j])
                }
            }
        }

        val avgLat = group.map { it.lat }.average()
        val avgLng = group.map { it.lng }.average()
        val peak = group.maxOf { it.report.priorityScore.toInt() }
        val avgWeight = group.map { it.heatWeight }.average().toFloat()
        val densityBonus = ((group.size - 1) * 0.12f).coerceAtMost(0.30f)
        val combinedWeight = (avgWeight + densityBonus).coerceIn(0.25f, 1.0f)
        val topLocation = group.maxByOrNull { it.report.priorityScore }?.report?.locationName.orEmpty()

        clusters.add(
            HeatCluster(
                id = "cluster_${i}_${group.size}",
                lat = avgLat,
                lng = avgLng,
                reportCount = group.size,
                peakScore = peak,
                avgHeatWeight = combinedWeight,
                topLocation = topLocation
            )
        )
    }
    return clusters
}
