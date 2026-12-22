package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.UnitSystem
import com.example.domain.CareActionType
import com.example.domain.CareLog
import com.example.domain.HealthState
import com.example.domain.ReferenceCatalog
import com.example.domain.TreePassport
import com.example.domain.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HealthBadge
import com.example.ui.components.formatLength
import com.example.ui.components.sharePlainText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreePassportScreen(
    tree: TreePassport,
    currentUserId: String,
    unitSystem: UnitSystem,
    careLogsState: UiState<List<CareLog>>,
    isBusy: Boolean,
    onLoadLogs: (TreePassport) -> Unit,
    onAddCareLog: (CareActionType, HealthState, String, () -> Unit) -> Unit,
    onDeleteTree: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isOwner = tree.userId == currentUserId
    var showCareSheet by remember { mutableStateOf(false) }

    LaunchedEffect(tree.id) {
        onLoadLogs(tree)
    }

    val speciesImg = remember(tree.speciesId) {
        ReferenceCatalog.indiaSpecies.firstOrNull { it.id == tree.speciesId }?.imageRes ?: R.drawable.img_tree_neem
    }

    val logs = (careLogsState as? UiState.Success)?.data.orEmpty()

    if (showCareSheet) {
        var action by remember { mutableStateOf(CareActionType.WATERED) }
        var health by remember { mutableStateOf(HealthState.safeFrom(tree.healthState)) }
        var note by remember { mutableStateOf("") }

        ModalBottomSheet(onDismissRequest = { showCareSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Log Tree Care", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CareActionType.entries.forEach { a ->
                        FilterChip(selected = action == a, onClick = { action = a }, label = { Text(a.label) })
                    }
                }
                Text("Updated health state", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HealthState.entries.forEach { h ->
                        FilterChip(selected = health == h, onClick = { health = h }, label = { Text(h.label) })
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Observation note") },
                    placeholder = { Text("e.g., Watered 10L around mulch ring, new leaves visible") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onAddCareLog(action, health, note.ifBlank { "${action.label} logged." }) {
                            showCareSheet = false
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_care_log_button")
                ) {
                    Text("Save Care Log")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tree Passport") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            com.example.ui.components.openInGoogleMaps(
                                context = context,
                                lat = tree.latitude,
                                lng = tree.longitude,
                                label = "${tree.commonName} (${tree.treeCode})"
                            )
                        }
                    ) {
                        Icon(androidx.compose.material.icons.Icons.Rounded.LocationOn, contentDescription = "Open tree location in Google Maps")
                    }
                    IconButton(
                        onClick = {
                            sharePlainText(
                                context = context,
                                title = "Chhaon Tree Passport: ${tree.treeCode}",
                                body = "Tree Passport ${tree.treeCode}\nSpecies: ${tree.commonName} (${tree.scientificName})\nLocation: ${tree.locationName}, ${tree.city}\nHealth: ${HealthState.safeFrom(tree.healthState).label}\nLink: chhaon://tree/${tree.treeCode}"
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share passport")
                    }
                    if (isOwner) {
                        IconButton(onClick = { onDeleteTree(tree.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete tree", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = speciesImg),
                        contentDescription = tree.commonName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = "Passport ID", tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tree.treeCode, color = Color.White, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tree.commonName, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                tree.scientificName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HealthBadge(state = HealthState.safeFrom(tree.healthState))
                    }
                    Text(
                        text = "${tree.locationName}, ${tree.city}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PassportStat("Height", formatLength(tree.heightMeters, unitSystem))
                        PassportStat("Canopy", formatLength(tree.canopyWidthMeters, unitSystem))
                        PassportStat("Planted", tree.plantedDate)
                    }
                }
            }

            if (isOwner) {
                item {
                    Button(
                        onClick = { showCareSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("add_care_log_button")
                    ) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Care Log")
                    }
                }
            }

            item {
                Text(
                    text = "Care History (${logs.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            if (logs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.WaterDrop,
                        title = "No care logs yet",
                        subtitle = if (isOwner) "Record watering, mulching, or inspections to track real survival."
                        else "Read-only public passport. Only the caretaker can add logs."
                    )
                }
            } else {
                items(logs, key = { it.id }) { log ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(CareActionType.safeFrom(log.actionType).label, style = MaterialTheme.typography.titleSmall)
                                Text(log.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HealthBadge(state = HealthState.safeFrom(log.healthState))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PassportStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
    }
}
