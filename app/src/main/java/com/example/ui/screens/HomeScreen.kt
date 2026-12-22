package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.ChhaonStrings
import com.example.core.UserPreferences
import com.example.data.local.OfflineReportDraft
import com.example.domain.AppNotification
import com.example.domain.CommunityProject
import com.example.domain.PriorityBand
import com.example.domain.ReferenceCatalog
import com.example.domain.ShadeReport
import com.example.domain.TreePassport
import com.example.domain.UiState
import com.example.ui.components.ChhaonBrandMark
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricStatTile
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DeepForest
import com.example.ui.theme.SoftLime

@Composable
fun HomeScreen(
    displayName: String,
    preferences: UserPreferences,
    strings: ChhaonStrings,
    myReportsState: UiState<List<ShadeReport>>,
    publicReportsState: UiState<List<ShadeReport>>,
    myTreesState: UiState<List<TreePassport>>,
    projectsState: UiState<List<CommunityProject>>,
    notificationsState: UiState<List<AppNotification>>,
    joinedProjectIds: Set<String>,
    offlineDrafts: List<OfflineReportDraft>,
    onSelectCity: (String, String) -> Unit,
    onOpenReportForm: () -> Unit,
    onOpenTreeForm: () -> Unit,
    onOpenProjectForm: () -> Unit,
    onOpenCopilot: () -> Unit,
    onOpenActivityTab: (Int) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenLearning: () -> Unit,
    onToggleJoinProject: (CommunityProject, Boolean) -> Unit,
    onOpenReportDetail: (ShadeReport) -> Unit,
    onOpenExplore: () -> Unit
) {
    var showCityPicker by remember { mutableStateOf(false) }

    val myReports = (myReportsState as? UiState.Success)?.data.orEmpty()
    val publicReports = (publicReportsState as? UiState.Success)?.data.orEmpty()
    val myTrees = (myTreesState as? UiState.Success)?.data.orEmpty()
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    val firstName = displayName.substringBefore(" ").ifBlank { "Friend" }
    val cityInfo = ReferenceCatalog.findCity(preferences.city)

    if (showCityPicker) {
        CityPickerDialog(
            selectedCity = preferences.city,
            onSelect = { onSelectCity(it.countryCode, it.city) },
            onDismiss = { showCityPicker = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ChhaonBrandMark()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { showCityPicker = true }
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(99.dp))
                            .testTag("home_city_picker"),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "Selected city",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = preferences.city,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge { Text("$unreadCount") }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Notifications",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Hero Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_canopy),
                    contentDescription = "Shaded urban canopy promenade",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    DeepForest.copy(alpha = 0.90f),
                                    DeepForest.copy(alpha = 0.62f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${strings.greetingPrefix} $firstName",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "${cityInfo.city}, ${cityInfo.countryName} · ${cityInfo.plantingSeason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftLime
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenReportForm,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SoftLime,
                                contentColor = DeepForest
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("hero_report_button")
                        ) {
                            Icon(Icons.Rounded.ReportProblem, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.reportShadeGap, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Honest Real-time Metric Tiles (strictly from Firestore & Room)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatTile(
                    value = "${myReports.size}",
                    label = strings.myReports,
                    icon = Icons.Rounded.ReportProblem,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenActivityTab(0) }
                )
                MetricStatTile(
                    value = "${myTrees.size}",
                    label = strings.myTrees,
                    icon = Icons.Rounded.Park,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenActivityTab(1) }
                )
                MetricStatTile(
                    value = "${projects.size}",
                    label = strings.projects,
                    icon = Icons.Rounded.Groups,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenActivityTab(2) }
                )
                MetricStatTile(
                    value = "${offlineDrafts.size}",
                    label = strings.drafts,
                    icon = Icons.Rounded.CloudOff,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenActivityTab(3) }
                )
            }
        }

        // Offline Drafts Banner if any
        if (offlineDrafts.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenActivityTab(3) },
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${offlineDrafts.size} offline draft(s) saved locally",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = strings.offlineDraftNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.quickActions)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionCard(
                        icon = Icons.Rounded.Park,
                        label = strings.registerTree,
                        onClick = onOpenTreeForm,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_tree_button")
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.Groups,
                        label = strings.startProject,
                        onClick = onOpenProjectForm,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_project_button")
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.AutoAwesome,
                        label = strings.askCopilot,
                        onClick = onOpenCopilot,
                        highlighted = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_copilot_button")
                    )
                }
            }
        }

        // Active Community Projects
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = strings.activeProjects,
                    actionLabel = strings.viewAll,
                    onAction = { onOpenActivityTab(2) }
                )
                if (projects.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column {
                            Image(
                                painter = painterResource(id = R.drawable.img_project_planting),
                                contentDescription = "Volunteers planting saplings",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentScale = ContentScale.Crop
                            )
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Launch your first community planting drive",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Coordinate local volunteers, target tree counts, and maintenance schedules in ${preferences.city}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = onOpenProjectForm,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(strings.startProject)
                                }
                            }
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(projects.take(5), key = { it.id }) { project ->
                            val isJoined = project.id in joinedProjectIds
                            Surface(
                                modifier = Modifier
                                    .width(280.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_project_planting),
                                        contentDescription = project.name,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp),
                                        contentScale = ContentScale.Crop
                                    )
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = project.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${project.city} · ${project.eventDateLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                                text = "${project.verifiedPlantedCount}/${project.targetTreeCount} verified",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Button(
                                                onClick = { onToggleJoinProject(project, isJoined) },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = if (isJoined) ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ) else ButtonDefaults.buttonColors()
                                            ) {
                                                Text(if (isJoined) "Joined" else "Join", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Priority Shade Gaps
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Top Community Shade Gaps",
                    actionLabel = "Map",
                    onAction = onOpenExplore
                )
                if (publicReports.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReportProblem,
                        title = "No public reports yet",
                        subtitle = "Be the first to map a heat-exposed location that needs shade in ${preferences.city}.",
                        actionLabel = strings.reportShadeGap,
                        onAction = onOpenReportForm
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        publicReports.take(3).forEach { report ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenReportDetail(report) }
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        PriorityBadge(
                                            band = PriorityBand.safeFrom(report.priorityBand),
                                            score = report.priorityScore.toInt()
                                        )
                                        Text(
                                            text = report.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${report.locationName}, ${report.city}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Learning Centre Highlight
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenLearning)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.learningTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Urban forestry basics, monsoon sapling care, and responsible reporting.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .border(
                1.dp,
                if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(16.dp)
            ),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
