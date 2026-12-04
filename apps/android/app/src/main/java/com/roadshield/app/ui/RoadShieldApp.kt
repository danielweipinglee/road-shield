package com.roadshield.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import com.roadshield.app.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roadshield.app.data.CameraBundleInfo
import com.roadshield.app.data.MySpotEntity
import com.roadshield.app.data.UserSettings
import com.roadshield.app.data.VoiceProfile
import com.roadshield.app.engine.AlertSourceType
import com.roadshield.app.engine.FreeTierPolicy
import com.roadshield.app.engine.UnitsFormatter
import com.roadshield.app.service.DrivingSessionState
import java.util.Locale
import java.util.UUID

@Composable
fun RoadShieldApp(
    sessionState: DrivingSessionState,
    cameraBundle: CameraBundleInfo,
    spots: List<MySpotEntity>,
    userSettings: UserSettings,
    currentLocation: Pair<Double, Double>?,
    onStartLiveSession: () -> Unit,
    onStartSyntheticReplay: () -> Unit,
    onMinimizeToFloatingGauge: () -> Unit,
    onQuickMarkSpot: () -> Unit,
    onStopSession: () -> Unit,
    onStopAndExit: () -> Unit,
    onAddSpot: (MySpotEntity) -> Unit,
    onToggleSpot: (String, Boolean) -> Unit,
    onToggleSpotSharing: (String, Boolean) -> Unit,
    onDeleteSpot: (String) -> Unit,
    onToggleCommunitySpots: (Boolean) -> Unit,
    onToggleVoiceAlerts: (Boolean) -> Unit,
    onSelectVoiceProfile: (String) -> Unit,
    onSelectWarningLeadSeconds: (Int) -> Unit,
    onSelectSpeedThresholdOffsetMph: (Int) -> Unit,
    onToggleOnlyAlertWhenOverThreshold: (Boolean) -> Unit,
    onToggleMetricUnits: (Boolean) -> Unit,
    onSelectAutoStopMinutes: (Int) -> Unit,
    onTestVoiceAlert: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = RoadShieldColors.Background,
        bottomBar = {
            NavigationBar(containerColor = RoadShieldColors.Surface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.DirectionsCar, contentDescription = "Drive") },
                    label = { Text("Drive") },
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Map, contentDescription = "Camera Map") },
                    label = { Text("Camera Map") },
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Bookmark, contentDescription = "My Spots") },
                    label = { Text("My Spots") },
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") },
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
        ) {
            when (selectedTab) {
                0 -> DriveScreen(
                    state = sessionState,
                    cameraCount = cameraBundle.cameras.size,
                    useMetric = userSettings.useMetricUnits,
                    onStartLive = onStartLiveSession,
                    onStartSynthetic = onStartSyntheticReplay,
                    onMinimizeFloating = onMinimizeToFloatingGauge,
                    onQuickMarkSpot = onQuickMarkSpot,
                    onStop = onStopSession,
                    onStopAndExit = onStopAndExit,
                )
                1 -> CameraMapScreen(
                    bundle = cameraBundle,
                    spots = spots,
                    includeCommunitySpotsDefault = userSettings.includeCommunitySpots,
                    useMetric = userSettings.useMetricUnits,
                )
                2 -> MySpotsScreen(
                    spots = spots,
                    currentLocation = currentLocation,
                    onAddSpot = onAddSpot,
                    onToggleSpot = onToggleSpot,
                    onToggleSpotSharing = onToggleSpotSharing,
                    onDeleteSpot = onDeleteSpot,
                )
                3 -> SettingsScreen(
                    sessionState = sessionState,
                    cameraBundle = cameraBundle,
                    userSettings = userSettings,
                    onToggleCommunitySpots = onToggleCommunitySpots,
                    onToggleVoiceAlerts = onToggleVoiceAlerts,
                    onSelectVoiceProfile = onSelectVoiceProfile,
                    onSelectWarningLeadSeconds = onSelectWarningLeadSeconds,
                    onSelectSpeedThresholdOffsetMph = onSelectSpeedThresholdOffsetMph,
                    onToggleOnlyAlertWhenOverThreshold = onToggleOnlyAlertWhenOverThreshold,
                    onToggleMetricUnits = onToggleMetricUnits,
                    onSelectAutoStopMinutes = onSelectAutoStopMinutes,
                    onTestVoiceAlert = onTestVoiceAlert,
                )
            }
        }
    }
}

@Composable
private fun DriveScreen(
    state: DrivingSessionState,
    cameraCount: Int,
    useMetric: Boolean,
    onStartLive: () -> Unit,
    onStartSynthetic: () -> Unit,
    onMinimizeFloating: () -> Unit,
    onQuickMarkSpot: () -> Unit,
    onStop: () -> Unit,
    onStopAndExit: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "Road Shield Logo",
                    modifier = Modifier.size(44.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "ROAD SHIELD",
                        color = RoadShieldColors.AccentGlow,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.5.sp,
                    )
                    Text(
                        text = if (state.isActive) "● Active · ${state.gpsPowerMode}" else "● Ready",
                        color = if (state.isActive) RoadShieldColors.StatusActive else RoadShieldColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            OutlinedButton(onClick = onStopAndExit) {
                Text("Exit", color = RoadShieldColors.TextPrimary, fontSize = 13.sp)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            val alert = state.activeAlert
            val ringAccent = when {
                alert?.isSpeedEscalated == true -> RoadShieldColors.AlertOverSpeed
                alert?.sourceType == AlertSourceType.VERIFIED_CAMERA -> RoadShieldColors.AlertCamera
                alert?.sourceType == AlertSourceType.MY_SPOT -> RoadShieldColors.AlertMySpot
                state.isActive -> RoadShieldColors.AccentPrimary
                else -> RoadShieldColors.BorderSubtle
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(216.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(ringAccent.copy(alpha = 0.22f), RoadShieldColors.Surface),
                        ),
                        shape = CircleShape,
                    )
                    .border(2.5.dp, ringAccent, CircleShape),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${UnitsFormatter.speedValue(state.speedMps, useMetric)}",
                        color = RoadShieldColors.TextPrimary,
                        fontSize = 74.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = UnitsFormatter.speedUnitLabel(useMetric),
                        color = RoadShieldColors.AccentGlow,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.5.sp,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "${state.gpsStatus} · $cameraCount Bay Area cameras",
                color = RoadShieldColors.TextSecondary,
                fontSize = 12.sp,
            )

            Spacer(Modifier.height(18.dp))

            if (alert != null) {
                val accent = when {
                    alert.isSpeedEscalated -> RoadShieldColors.AlertOverSpeed
                    alert.sourceType == AlertSourceType.VERIFIED_CAMERA -> RoadShieldColors.AlertCamera
                    alert.sourceType == AlertSourceType.MY_SPOT -> RoadShieldColors.AlertMySpot
                    else -> RoadShieldColors.AccentPrimary
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = RoadShieldColors.SurfaceElevated),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, accent, RoundedCornerShape(16.dp)),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = if (alert.isSpeedEscalated) "OVER LIMIT · ${alert.title}" else alert.title,
                            color = accent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${alert.subtitle} · ${UnitsFormatter.formatDistance(alert.distanceMeters, useMetric)} ahead",
                            color = RoadShieldColors.TextPrimary,
                            fontSize = 14.sp,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.isActive) {
                Button(
                    onClick = onQuickMarkSpot,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(" Quick Mark Spot (1-Tap)", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onMinimizeFloating,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Floating Gauge")
                    }
                    OutlinedButton(
                        onClick = onStop,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("End Session")
                    }
                }
            } else {
                Button(
                    onClick = onStartLive,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) {
                    Text("Start Driving Session", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onMinimizeFloating,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Start & Minimize (Floating Gauge)")
                }
                TextButton(
                    onClick = onStartSynthetic,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Run Synthetic Bay Area Drive (Offline Test)", color = RoadShieldColors.TextSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CameraMapScreen(
    bundle: CameraBundleInfo,
    spots: List<MySpotEntity>,
    includeCommunitySpotsDefault: Boolean,
    useMetric: Boolean,
) {
    var filter by remember { mutableStateOf("all") }
    var showCommunity by remember(includeCommunitySpotsDefault) { mutableStateOf(includeCommunitySpotsDefault) }
    var showDecommissioned by remember { mutableStateOf(false) }
    var showMap by remember { mutableStateOf(true) }

    val filtered = remember(bundle.cameras, bundle.decommissionedCameras, filter, showDecommissioned) {
        val active = when (filter) {
            "speed" -> bundle.cameras.filter { it.category == "fixed_speed" }
            "red_light" -> bundle.cameras.filter { it.category == "red_light" }
            else -> bundle.cameras
        }
        if (showDecommissioned) active + bundle.decommissionedCameras else active
    }
    val mapSpots = remember(spots, showCommunity) {
        spots.filter { it.enabled && (showCommunity || !it.isCommunityContributed) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text("Camera Map", color = RoadShieldColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${filtered.size} verified Bay Area cameras",
                    color = RoadShieldColors.TextSecondary,
                    fontSize = 12.sp,
                )
            }
            TextButton(onClick = { showMap = !showMap }) {
                Text(if (showMap) "List View" else "Map View")
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterChip(selected = filter == "all", onClick = { filter = "all" }, label = { Text("All (${bundle.cameras.size})") })
            FilterChip(selected = filter == "speed", onClick = { filter = "speed" }, label = { Text("Speed") })
            FilterChip(selected = filter == "red_light", onClick = { filter = "red_light" }, label = { Text("Red Light") })
            FilterChip(
                selected = showCommunity,
                onClick = { showCommunity = !showCommunity },
                label = { Text("Community (${spots.count { it.isCommunityContributed && it.enabled }})") },
            )
            FilterChip(
                selected = showDecommissioned,
                onClick = { showDecommissioned = !showDecommissioned },
                label = { Text("Decommissioned (${bundle.decommissionedCameras.size})") },
            )
        }

        Spacer(Modifier.height(10.dp))

        if (showMap) {
            BayAreaCameraMapView(
                cameras = filtered,
                spots = mapSpots,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Camera data: SFMTA / DataSF (${bundle.releaseVersion}) · Basemap © OpenStreetMap contributors",
                color = RoadShieldColors.TextSecondary,
                fontSize = 11.sp,
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { cam ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = RoadShieldColors.Surface),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                text = cam.roadName ?: cam.municipality,
                                color = RoadShieldColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                            )
                            val speedLabel = cam.postedSpeedLimitMph?.let {
                                " · ${UnitsFormatter.speedLimitValue(it, useMetric)} ${UnitsFormatter.speedUnitLabel(useMetric)}"
                            } ?: ""
                            val dirLabel = cam.enforcedBearingDeg?.let { " · ${it.toInt()}°" } ?: ""
                            Text(
                                text = "${cam.category.replace('_', ' ')}$speedLabel$dirLabel · ${cam.sourceId}",
                                color = RoadShieldColors.TextSecondary,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MySpotsScreen(
    spots: List<MySpotEntity>,
    currentLocation: Pair<Double, Double>?,
    onAddSpot: (MySpotEntity) -> Unit,
    onToggleSpot: (String, Boolean) -> Unit,
    onToggleSpotSharing: (String, Boolean) -> Unit,
    onDeleteSpot: (String) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var spotFilter by remember { mutableStateOf("mine") }
    val ownSpots = remember(spots) { spots.filter { !it.isCommunityContributed } }
    val communitySpots = remember(spots) { spots.filter { it.isCommunityContributed } }
    val visibleSpots = if (spotFilter == "mine") ownSpots else communitySpots
    val canAdd = FreeTierPolicy.canAddSpot(ownSpots.size, isPremium = false)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text("My Spots", color = RoadShieldColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${ownSpots.size} personal · ${communitySpots.size} community · auto-deduped (100m)",
                    color = RoadShieldColors.TextSecondary,
                    fontSize = 12.sp,
                )
            }
            Button(
                onClick = { showAddDialog = true },
                enabled = canAdd,
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(" Add")
            }
        }

        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = spotFilter == "mine",
                onClick = { spotFilter = "mine" },
                label = { Text("My Spots (${ownSpots.size})") },
            )
            FilterChip(
                selected = spotFilter == "community",
                onClick = { spotFilter = "community" },
                label = { Text("Community Pool (${communitySpots.size})") },
            )
        }

        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(visibleSpots, key = { it.id }) { spot ->
                val isShared = spot.sharingVisibility == "SHARED_COMMUNITY"
                Card(
                    colors = CardDefaults.cardColors(containerColor = RoadShieldColors.Surface),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(spot.name, color = RoadShieldColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                                if (!spot.comment.isNullOrBlank()) {
                                    Text(
                                        text = spot.comment,
                                        color = RoadShieldColors.TextSecondary,
                                        fontSize = 12.sp,
                                    )
                                }
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%s · %.5f, %.5f",
                                        if (isShared) "Shared anonymously" else "Private",
                                        spot.latitude,
                                        spot.longitude,
                                    ),
                                    color = if (isShared) RoadShieldColors.AccentPrimary else RoadShieldColors.TextSecondary,
                                    fontSize = 12.sp,
                                )
                            }
                            Switch(
                                checked = spot.enabled,
                                onCheckedChange = { onToggleSpot(spot.id, it) },
                            )
                            IconButton(onClick = { onDeleteSpot(spot.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = RoadShieldColors.TextSecondary)
                            }
                        }
                        if (!spot.isCommunityContributed) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Help other drivers (share anonymously)",
                                    color = RoadShieldColors.TextSecondary,
                                    fontSize = 12.sp,
                                )
                                Switch(
                                    checked = isShared,
                                    onCheckedChange = { onToggleSpotSharing(spot.id, it) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        val defaultLat = currentLocation?.first ?: 37.77490
        val defaultLon = currentLocation?.second ?: -122.41940
        var name by remember { mutableStateOf("Personal Awareness Spot") }
        var comment by remember { mutableStateOf("") }
        var latText by remember { mutableStateOf(String.format(Locale.US, "%.5f", defaultLat)) }
        var lonText by remember { mutableStateOf(String.format(Locale.US, "%.5f", defaultLon)) }
        var shareWithCommunity by remember { mutableStateOf(true) }
        var showMapPicker by remember { mutableStateOf(false) }

        if (showMapPicker) {
            var pickedLat by remember { mutableStateOf(latText.toDoubleOrNull() ?: defaultLat) }
            var pickedLon by remember { mutableStateOf(lonText.toDoubleOrNull() ?: defaultLon) }
            AlertDialog(
                onDismissRequest = { showMapPicker = false },
                title = { Text("Tap Map to Drop Pin") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = String.format(Locale.US, "Selected: %.5f, %.5f", pickedLat, pickedLon),
                            color = RoadShieldColors.AccentPrimary,
                            fontSize = 12.sp,
                        )
                        SpotPinPickerMapView(
                            initialLat = pickedLat,
                            initialLon = pickedLon,
                            onLocationSelected = { lat, lon ->
                                pickedLat = lat
                                pickedLon = lon
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            latText = String.format(Locale.US, "%.5f", pickedLat)
                            lonText = String.format(Locale.US, "%.5f", pickedLon)
                            showMapPicker = false
                        },
                    ) { Text("Use Pin Location") }
                },
                dismissButton = {
                    TextButton(onClick = { showMapPicker = false }) { Text("Cancel") }
                },
            )
        } else {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add My Spot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (currentLocation != null) "Pre-filled from your live GPS" else "Tap Pick on Map or enter coordinates",
                        color = RoadShieldColors.AccentPrimary,
                        fontSize = 12.sp,
                    )
                    OutlinedButton(
                        onClick = { showMapPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null)
                        Text(" Pick Location on Map")
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Spot Name") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Note (optional)") },
                        placeholder = { Text("e.g., School zone or radar") },
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = latText,
                            onValueChange = { latText = it },
                            label = { Text("Lat") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = lonText,
                            onValueChange = { lonText = it },
                            label = { Text("Lon") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Share with other drivers", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                "On by default (anonymized). Turn off to keep this spot private.",
                                color = RoadShieldColors.TextSecondary,
                                fontSize = 12.sp,
                            )
                        }
                        Switch(
                            checked = shareWithCommunity,
                            onCheckedChange = { shareWithCommunity = it },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val lat = latText.toDoubleOrNull() ?: defaultLat
                        val lon = lonText.toDoubleOrNull() ?: defaultLon
                        onAddSpot(
                            MySpotEntity(
                                id = "spot-${UUID.randomUUID().toString().take(8)}",
                                name = name.ifBlank { "Saved Spot" },
                                latitude = lat,
                                longitude = lon,
                                category = "general_awareness",
                                comment = comment.trim().ifBlank { null },
                                sharingVisibility = if (shareWithCommunity) "SHARED_COMMUNITY" else "PRIVATE",
                                isCommunityContributed = false,
                                alertRadiusMeters = 400,
                                enforcedBearingDeg = null,
                                enabled = true,
                                customVoicePrompt = null,
                                createdAtMs = System.currentTimeMillis(),
                            ),
                        )
                        showAddDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            },
        )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsScreen(
    sessionState: DrivingSessionState,
    cameraBundle: CameraBundleInfo,
    userSettings: UserSettings,
    onToggleCommunitySpots: (Boolean) -> Unit,
    onToggleVoiceAlerts: (Boolean) -> Unit,
    onSelectVoiceProfile: (String) -> Unit,
    onSelectWarningLeadSeconds: (Int) -> Unit,
    onSelectSpeedThresholdOffsetMph: (Int) -> Unit,
    onToggleOnlyAlertWhenOverThreshold: (Boolean) -> Unit,
    onToggleMetricUnits: (Boolean) -> Unit,
    onSelectAutoStopMinutes: (Int) -> Unit,
    onTestVoiceAlert: () -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Settings", color = RoadShieldColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoadShieldColors.Surface, RoundedCornerShape(12.dp))
                    .padding(14.dp),
            ) {
                Text("Units (Speed & Distance)", color = RoadShieldColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(
                        selected = !userSettings.useMetricUnits,
                        onClick = { onToggleMetricUnits(false) },
                        label = { Text("US (MPH / mi)") },
                    )
                    FilterChip(
                        selected = userSettings.useMetricUnits,
                        onClick = { onToggleMetricUnits(true) },
                        label = { Text("Metric (KM/H / km)") },
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoadShieldColors.Surface, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Voice Alerts & Audio Ducking", color = RoadShieldColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text("Temporarily ducks music/podcasts during alerts", color = RoadShieldColors.TextSecondary, fontSize = 12.sp)
                }
                Switch(checked = userSettings.voiceAlertsEnabled, onCheckedChange = onToggleVoiceAlerts)
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoadShieldColors.Surface, RoundedCornerShape(12.dp))
                    .padding(14.dp),
            ) {
                Text("Alert Voice", color = RoadShieldColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    VoiceProfile.entries.forEach { profile ->
                        FilterChip(
                            selected = userSettings.voiceProfileId == profile.id,
                            onClick = { onSelectVoiceProfile(profile.id) },
                            label = { Text(profile.label) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onTestVoiceAlert,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Test Selected Voice (Audio Ducking)")
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoadShieldColors.Surface, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Community Awareness Spots", color = RoadShieldColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text("Hear opt-in anonymized spots shared by other drivers", color = RoadShieldColors.TextSecondary, fontSize = 12.sp)
                }
                Switch(checked = userSettings.includeCommunitySpots, onCheckedChange = onToggleCommunitySpots)
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoadShieldColors.Surface, RoundedCornerShape(12.dp))
                    .padding(14.dp),
            ) {
                Text("Warning Lead Time", color = RoadShieldColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(12 to "12s Standard", 18 to "18s Balanced", 25 to "25s Early").forEach { (sec, label) ->
                        FilterChip(
                            selected = userSettings.warningLeadSeconds == sec,
                            onClick = { onSelectWarningLeadSeconds(sec) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoadShieldColors.Surface, RoundedCornerShape(12.dp))
                    .padding(14.dp),
            ) {
                Text("Speed Alert Threshold (+MPH over limit)", color = RoadShieldColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Text("Default +8 mph gives a safe buffer below CA's 11 mph AB 645 trigger", color = RoadShieldColors.TextSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(0 to "+0", 5 to "+5", 8 to "+8", 10 to "+10").forEach { (offset, label) ->
                        FilterChip(
                            selected = userSettings.speedThresholdOffsetMph == offset,
                            onClick = { onSelectSpeedThresholdOffsetMph(offset) },
                            label = { Text(label) },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Quiet when under speed threshold", color = RoadShieldColors.TextSecondary, fontSize = 12.sp)
                    Switch(
                        checked = userSettings.onlyAlertWhenOverSpeedThreshold,
                        onCheckedChange = onToggleOnlyAlertWhenOverThreshold,
                    )
                }
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoadShieldColors.Surface, RoundedCornerShape(12.dp))
                    .padding(14.dp),
            ) {
                Text("Auto-Stop When Parked", color = RoadShieldColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Text("Automatically stops GPS & notifies you if stationary", color = RoadShieldColors.TextSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(10 to "10 min", 15 to "15 min", 30 to "30 min", 0 to "Never").forEach { (mins, label) ->
                        FilterChip(
                            selected = userSettings.autoStopParkedMinutes == mins,
                            onClick = { onSelectAutoStopMinutes(mins) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }
        item {
            SettingRow(
                "Verified Camera Database",
                "${cameraBundle.cameras.size} Bay Area cameras · ${cameraBundle.releaseVersion}",
            )
        }
        item {
            SettingRow("Privacy", "100% local-first. Zero continuous GPS upload. My Spots private by default.")
        }
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(RoadShieldColors.Surface, RoundedCornerShape(12.dp))
            .padding(14.dp),
    ) {
        Text(title, color = RoadShieldColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Text(subtitle, color = RoadShieldColors.TextSecondary, fontSize = 13.sp)
    }
}
