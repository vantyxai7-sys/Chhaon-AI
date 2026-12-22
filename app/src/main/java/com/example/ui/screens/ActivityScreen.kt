package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ChhaonStrings
import com.example.core.UnitSystem
import com.example.data.local.OfflineReportDraft
import com.example.domain.CommunityProject
import com.example.domain.HealthState
import com.example.domain.PriorityBand
import com.example.domain.ReportCategory
import com.example.domain.ShadeReport
import com.example.domain.TreePassport
import com.example.domain.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HealthBadge
import com.example.ui.components.PriorityBadge
import com.example.ui.components.formatLength
import com.example.ui.components.sharePlainText

@Composable
fun ActivityScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    strings: ChhaonStrings,
    unitSystem: UnitSystem,
    myReportsState: UiState<List<ShadeReport>>,
    myTreesState: UiState<List<TreePassport>>,
    projectsState: UiState<List<CommunityProject>>,
    joinedProjectIds: Set<String>,
    offlineDrafts: List<OfflineReportDraft>,
    isBusy: Boolean,
    onOpenReportForm: () -> Unit,
    onOpenTreeForm: () -> Unit,
    onOpenProjectForm: () -> Unit,
    onOpenReportDetail: (ShadeReport) -> Unit,
    onOpenTreePassport: (TreePassport) -> Unit,
    onToggleJoinProject: (CommunityProject, Boolean) -> Unit,
    onPublishDraft: (OfflineReportDraft) -> Unit,
    onDeleteDraft: (Long) -> Unit
) {
    val tabs = listOf(strings.myReports, strings.myTrees, strings.projects, strings.drafts)
    val myReports = (myReportsState as? UiState.Success)?.data.orEmpty()
    val myTrees = (myTreesState as? UiState.Success)?.data.orEmpty()
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)) {
            Text(
                text = strings.navActivity,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Your cloud records and local offline drafts",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        PrimaryTabRow(selectedTabIndex = selectedTab.coerceIn(0, tabs.lastIndex)) {
            tabs.forEachIndexed { idx, label ->
                val countSuffix = if (idx == 3 && offlineDrafts.isNotEmpty()) " (${offlineDrafts.size})" else ""
                Tab(
                    selected = selectedTab == idx,
                    onClick = { onSelectTab(idx) },
                    text = {
                        Text(
                            text = "$label$countSuffix",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    if (myReports.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.ReportProblem,
                                title = "No reports submitted yet",
                                subtitle = "Report heat-exposed sidewalks, schools, or bus stops to prioritize shade.",
                                actionLabel = strings.reportShadeGap,
                                onAction = onOpenReportForm
                            )
                        }
                    } else {
                        items(myReports, key = { it.id }) { report ->
                            ReportRowCard(report = report, onClick = { onOpenReportDetail(report) })
                        }
                    }
                }
                1 -> {
                    if (myTrees.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Park,
                                title = "No Tree Passports yet",
                                subtitle = "Register a sapling or mature tree to track health and watering logs.",
                                actionLabel = strings.registerTree,
                                onAction = onOpenTreeForm
                            )
                        }
                    } else {
                        items(myTrees, key = { it.id }) { tree ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenTreePassport(tree) }
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tree.treeCode,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        HealthBadge(state = HealthState.safeFrom(tree.healthState))
                                    }
                                    Text(tree.commonName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${tree.locationName}, ${tree.city} · ${formatLength(tree.heightMeters, unitSystem)} · ${tree.careLogCount} care logs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (projects.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Groups,
                                title = "No community projects yet",
                                subtitle = "Start a neighborhood tree-planting initiative and invite volunteers.",
                                actionLabel = strings.startProject,
                                onAction = onOpenProjectForm
                            )
                        }
                    } else {
                        items(projects, key = { it.id }) { project ->
                            val isJoined = project.id in joinedProjectIds
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(project.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${project.organizingEntity} · ${project.city}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            project.eventDateLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        project.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val progress = if (project.targetTreeCount > 0) {
                                        (project.verifiedPlantedCount.toFloat() / project.targetTreeCount.toFloat()).coerceIn(0f, 1f)
                                    } else 0f
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${project.verifiedPlantedCount}/${project.targetTreeCount} verified trees",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = { onToggleJoinProject(project, isJoined) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = if (isJoined) ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ) else ButtonDefaults.buttonColors()
                                        ) {
                                            Text(if (isJoined) "Joined" else "Join Volunteer")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (offlineDrafts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.CloudOff,
                                title = "No offline drafts",
                                subtitle = "Reports saved while offline appear here until you publish them to the cloud."
                            )
                        }
                    } else {
                        items(offlineDrafts, key = { it.localId }) { draft ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = strings.offlineDraftNotice,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Text(draft.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${draft.locationName}, ${draft.city}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!draft.lastSyncError.isNullOrBlank()) {
                                        Text(
                                            text = "Last sync error: ${draft.lastSyncError}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onPublishDraft(draft) },
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Publish")
                                        }
                                        IconButton(onClick = { onDeleteDraft(draft.localId) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete draft", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ReportRowCard(report: ShadeReport, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PriorityBadge(
                    band = PriorityBand.safeFrom(report.priorityBand),
                    score = report.priorityScore.toInt()
                )
                Text(
                    text = report.status,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(report.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${ReportCategory.safeFrom(report.category).label} · ${report.locationName}, ${report.city}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ReportDetailDialog(
    report: ShadeReport,
    currentUserId: String,
    onDismiss: () -> Unit,
    onDelete: (String) -> Unit,
    onDraftLetterWithCopilot: (String) -> Unit
) {
    val context = LocalContext.current
    val isOwner = report.userId == currentUserId

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PriorityBadge(
                    band = PriorityBand.safeFrom(report.priorityBand),
                    score = report.priorityScore.toInt()
                )
                Text(report.title, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(report.description, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "Location: ${report.locationName}, ${report.city}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Scoring (${report.scoringVersion}): ${report.priorityScore}/100 · Status: ${report.status}",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = "Water source available: ${if (report.waterAvailable) "Yes (ready)" else "No (needs water plan)"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        com.example.ui.components.openInGoogleMaps(
                            context = context,
                            lat = report.latitude,
                            lng = report.longitude,
                            label = report.title
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(androidx.compose.material.icons.Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open in Google Maps")
                }
                OutlinedButton(
                    onClick = {
                        onDraftLetterWithCopilot(
                            "Draft a polite municipal request letter for a shade-gap report titled \"${report.title}\" at ${report.locationName}, ${report.city}. Deterministic priority score: ${report.priorityScore}/100 (${report.scoringVersion}). Details: ${report.description}"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Draft Request Letter (AI)")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    sharePlainText(
                        context = context,
                        title = "Chhaon Report: ${report.title}",
                        body = "Chhaon Global Shade-Gap Report\n${report.title}\nLocation: ${report.locationName}, ${report.city}\nPriority Score: ${report.priorityScore}/100 (${report.scoringVersion})\nDetails: ${report.description}"
                    )
                }
            ) {
                Text("Share")
            }
        },
        dismissButton = {
            Row {
                if (isOwner) {
                    TextButton(onClick = { onDelete(report.id) }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
