package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.UserPreferences
import com.example.domain.ExposureLevel
import com.example.domain.HealthState
import com.example.domain.PriorityEngine
import com.example.domain.ReferenceCatalog
import com.example.domain.ReportCategory
import com.example.domain.ShadeLevel
import com.example.domain.SpaceCategory
import com.example.domain.SunLevel
import com.example.ui.components.PriorityBadge
import java.util.Locale

@SuppressLint("MissingPermission")
private fun readLastKnownLatLng(context: Context): Pair<Double, Double>? {
    return try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val gps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        val net = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        val best = gps ?: net ?: return null
        best.latitude to best.longitude
    } catch (_: SecurityException) {
        null
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportShadeGapScreen(
    preferences: UserPreferences,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (
        title: String,
        description: String,
        category: ReportCategory,
        locationName: String,
        city: String,
        countryCode: String,
        lat: Double,
        lng: Double,
        exposure: ExposureLevel,
        sun: SunLevel,
        shade: ShadeLevel,
        waterAvailable: Boolean,
        visibility: String
    ) -> Unit,
    onSaveDraft: (
        title: String,
        description: String,
        category: ReportCategory,
        locationName: String,
        city: String,
        countryCode: String,
        lat: Double,
        lng: Double,
        exposure: ExposureLevel,
        sun: SunLevel,
        shade: ShadeLevel,
        waterAvailable: Boolean,
        visibility: String,
        photoUri: String?
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val cityInfo = ReferenceCatalog.findCity(preferences.city)

    var title by remember { mutableStateOf("") }
    var locationName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ReportCategory.SHADE_GAP) }
    var exposure by remember { mutableStateOf(ExposureLevel.VULNERABLE_HIGH) }
    var sun by remember { mutableStateOf(SunLevel.MOST_DAY) }
    var shade by remember { mutableStateOf(ShadeLevel.NONE) }
    var waterAvailable by remember { mutableStateOf(false) }
    var isPublic by remember { mutableStateOf(true) }
    var lat by remember { mutableDoubleStateOf(cityInfo.latitude) }
    var lng by remember { mutableDoubleStateOf(cityInfo.longitude) }
    var locationNote by remember { mutableStateOf("City center (${cityInfo.city})") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val priority = remember(exposure, sun, shade, waterAvailable, preferences.countryCode) {
        PriorityEngine.calculate(exposure, sun, shade, waterAvailable, preferences.countryCode)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> selectedPhotoUri = uri }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val coords = readLastKnownLatLng(context)
            if (coords != null) {
                lat = coords.first
                lng = coords.second
                locationNote = String.format(Locale.US, "GPS %.4f°, %.4f°", lat, lng)
            } else {
                locationNote = "GPS granted (using ${cityInfo.city} fallback)"
            }
        } else {
            locationNote = "Permission denied — using manual ${cityInfo.city} coordinates"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Report Shade Gap") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
            // Privacy Reminder
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Please avoid photographing faces or vehicle number plates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Live Priority Score Card (Deterministic IN-v1.0)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Environmental Priority", style = MaterialTheme.typography.titleMedium)
                            PriorityBadge(band = priority.band, score = priority.score)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ScorePart("Exposure", "${priority.exposurePoints}/40")
                            ScorePart("Sun", "${priority.sunPoints}/30")
                            ScorePart("Shade", "${priority.shadePoints}/30")
                        }
                        Text(
                            text = "Profile ${priority.version} · Planting readiness: ${priority.readinessLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Category Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Category", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReportCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }
            }

            // Location & Optional Photo Picker
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. Location & Details", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; validationError = null },
                        label = { Text("Report title") },
                        placeholder = { Text("e.g., Central Bus Stop lacks afternoon shade") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_title_input")
                    )
                    OutlinedTextField(
                        value = locationName,
                        onValueChange = { locationName = it; validationError = null },
                        label = { Text("Specific spot / landmark") },
                        placeholder = { Text("e.g., Outside Ward 14 School Gate") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_location_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = locationNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Use GPS")
                        }
                    }
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it; validationError = null },
                        label = { Text("Describe the situation") },
                        placeholder = { Text("Who waits here? When is heat worst? Space available for trees?") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_description_input")
                    )

                    // Zero-Permission Photo Picker
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (selectedPhotoUri == null) "Attach photo" else "Change photo")
                        }
                        if (selectedPhotoUri != null) {
                            AsyncImage(
                                model = selectedPhotoUri,
                                contentDescription = "Selected site photo preview",
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }

            // Deterministic Scoring Inputs
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("3. Priority Factors (India IN-v1.0)", style = MaterialTheme.typography.titleSmall)
                    RadioGroupCard("People exposed", ExposureLevel.entries, exposure, { "${it.label} (+${it.points})" }) { exposure = it }
                    RadioGroupCard("Direct sun duration", SunLevel.entries, sun, { "${it.label} (+${it.points})" }) { sun = it }
                    RadioGroupCard("Existing shade", ShadeLevel.entries, shade, { "${it.label} (+${it.points})" }) { shade = it }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Local water source available?", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Affects planting readiness only — never changes priority score.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = waterAvailable, onCheckedChange = { waterAvailable = it })
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Share publicly on Explore map", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Private reports are visible only in your account.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                        }
                    }
                }
            }

            if (validationError != null) {
                item {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onSaveDraft(
                                title, description, category, locationName,
                                preferences.city, preferences.countryCode, lat, lng,
                                exposure, sun, shade, waterAvailable,
                                if (isPublic) "PUBLIC" else "PRIVATE",
                                selectedPhotoUri?.toString()
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("save_draft_button")
                    ) {
                        Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Draft")
                    }
                    Button(
                        onClick = {
                            when {
                                title.trim().length < 3 -> validationError = "Please enter a title (at least 3 characters)."
                                locationName.trim().length < 2 -> validationError = "Please enter a landmark or location."
                                description.trim().length < 5 -> validationError = "Please add a short description (at least 5 characters)."
                                else -> onSubmit(
                                    title, description, category, locationName,
                                    preferences.city, preferences.countryCode, lat, lng,
                                    exposure, sun, shade, waterAvailable,
                                    if (isPublic) "PUBLIC" else "PRIVATE"
                                )
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(50.dp)
                            .testTag("submit_report_button")
                    ) {
                        if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Text("Submit Report")
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterTreeScreen(
    preferences: UserPreferences,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (
        speciesId: String,
        commonName: String,
        scientificName: String,
        locationName: String,
        city: String,
        countryCode: String,
        lat: Double,
        lng: Double,
        heightMeters: Double,
        canopyMeters: Double,
        healthState: HealthState,
        notes: String,
        visibility: String
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    val cityInfo = ReferenceCatalog.findCity(preferences.city)
    var selectedSpecies by remember { mutableStateOf(ReferenceCatalog.indiaSpecies.first { it.id == "neem" }) }
    var spaceFilter by remember { mutableStateOf<SpaceCategory?>(null) }
    var locationName by remember { mutableStateOf("") }
    var heightText by remember { mutableStateOf("2.0") }
    var canopyText by remember { mutableStateOf("1.2") }
    var healthState by remember { mutableStateOf(HealthState.HEALTHY) }
    var notes by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    val speciesList = remember(spaceFilter) {
        if (spaceFilter == null) ReferenceCatalog.indiaSpecies
        else ReferenceCatalog.indiaSpecies.filter { it.space == spaceFilter }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Register Tree Passport") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Select Species (Initial India Catalogue)", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = spaceFilter == null, onClick = { spaceFilter = null }, label = { Text("All") })
                    SpaceCategory.entries.forEach { sp ->
                        FilterChip(selected = spaceFilter == sp, onClick = { spaceFilter = sp }, label = { Text(sp.label) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    speciesList.forEach { sp ->
                        val active = selectedSpecies.id == sp.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedSpecies = sp }
                                .border(
                                    if (active) 2.dp else 1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(14.dp)
                                ),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Park, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${sp.commonName} (${sp.localName})", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${sp.scientificName} · ${sp.space.label} · ${sp.matureHeightMeters}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (active) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = locationName,
                    onValueChange = { locationName = it; error = null },
                    label = { Text("Location / planting spot") },
                    placeholder = { Text("e.g., Model Colony Park Corner") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tree_location_input")
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it },
                        label = { Text("Height (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = canopyText,
                        onValueChange = { canopyText = it },
                        label = { Text("Canopy (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Initial health condition", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HealthState.entries.forEach { state ->
                            FilterChip(
                                selected = healthState == state,
                                onClick = { healthState = state },
                                label = { Text(state.label) }
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Caretaker notes (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Make Tree Passport publicly viewable", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                }
            }

            if (error != null) {
                item { Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }

            item {
                Button(
                    onClick = {
                        if (locationName.trim().length < 2) {
                            error = "Please enter the tree location."
                        } else {
                            val h = heightText.toDoubleOrNull()?.coerceIn(0.1, 120.0) ?: 1.5
                            val c = canopyText.toDoubleOrNull()?.coerceIn(0.1, 80.0) ?: 1.0
                            onSubmit(
                                selectedSpecies.id,
                                selectedSpecies.commonName,
                                selectedSpecies.scientificName,
                                locationName,
                                preferences.city,
                                preferences.countryCode,
                                cityInfo.latitude + 0.008,
                                cityInfo.longitude - 0.006,
                                h,
                                c,
                                healthState,
                                notes,
                                if (isPublic) "PUBLIC" else "PRIVATE"
                            )
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("register_tree_submit")
                ) {
                    if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    else Text("Create Digital Tree Passport")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateProjectScreen(
    preferences: UserPreferences,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (
        name: String,
        org: String,
        city: String,
        countryCode: String,
        description: String,
        maintenancePlan: String,
        lat: Double,
        lng: Double,
        targetCount: Int,
        dateLabel: String
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    val cityInfo = ReferenceCatalog.findCity(preferences.city)
    var name by remember { mutableStateOf("") }
    var org by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var maintenancePlan by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("40") }
    var dateLabel by remember { mutableStateOf("Sun · 8:00 AM") }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Start Community Project") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Project name") },
                    placeholder = { Text("e.g., Green Corridor Ward 14") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_name_input")
                )
            }
            item {
                OutlinedTextField(
                    value = org,
                    onValueChange = { org = it },
                    label = { Text("Organizing group / collective") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it },
                        label = { Text("Target trees") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dateLabel,
                        onValueChange = { dateLabel = it },
                        label = { Text("Event schedule") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; error = null },
                    label = { Text("Objectives & site overview") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = maintenancePlan,
                    onValueChange = { maintenancePlan = it },
                    label = { Text("First-year watering & care plan") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Text(
                    text = "Verified planted counts start at 0 and are never auto-inflated.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (error != null) {
                item { Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
            item {
                Button(
                    onClick = {
                        when {
                            name.trim().length < 3 -> error = "Project name must be at least 3 characters."
                            description.trim().length < 5 -> error = "Please describe your project objectives."
                            else -> onSubmit(
                                name,
                                org,
                                preferences.city,
                                preferences.countryCode,
                                description,
                                maintenancePlan,
                                cityInfo.latitude - 0.005,
                                cityInfo.longitude + 0.007,
                                targetText.toIntOrNull()?.coerceIn(1, 100000) ?: 25,
                                dateLabel
                            )
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("create_project_submit")
                ) {
                    if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    else Text("Publish Community Project")
                }
            }
        }
    }
}

@Composable
private fun ScorePart(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun <T> RadioGroupCard(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 4.dp))
            options.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(option) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = selected == option, onClick = { onSelect(option) })
                    Text(
                        text = labelOf(option),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
