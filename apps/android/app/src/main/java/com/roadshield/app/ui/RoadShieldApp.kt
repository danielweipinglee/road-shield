package com.roadshield.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roadshield.app.data.MySpotEntity
import com.roadshield.app.data.SyntheticVerticalSliceFixtures
import com.roadshield.app.engine.AlertSourceType
import com.roadshield.app.engine.FreeTierPolicy
import com.roadshield.app.service.DrivingSessionState
import java.util.UUID

@Composable
fun RoadShieldApp(
    sessionState: DrivingSessionState,
    spots: List<MySpotEntity>,
    onStartLiveSession: () -> Unit,
    onStartSyntheticReplay: () -> Unit,
    onStopSession: () -> Unit,
    onAddSpot: (MySpotEntity) -> Unit,
    onToggleSpot: (String, Boolean) -> Unit,
    onToggleSpotSharing: (String, Boolean) -> Unit,
    onDeleteSpot: (String) -> Unit,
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
                    onStartLive = onStartLiveSession,
                    onStartSynthetic = onStartSyntheticReplay,
                    onStop = onStopSession,
                )
                1 -> CameraMapScreen()
                2 -> MySpotsScreen(
                    spots = spots,
                    onAddSpot = onAddSpot,
                    onToggleSpot = onToggleSpot,
                    onToggleSpotSharing = onToggleSpotSharing,
                    onDeleteSpot = onDeleteSpot,
                )
                3 -> SettingsScreen(sessionState = sessionState)
            }
        }
    }
}

@Composable
private fun DriveScreen(
    state: DrivingSessionState,
    onStartLive: () -> Unit,
    onStartSynthetic: () -> Unit,
    onStop: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = "ROAD SHIELD",
                color = RoadShieldColors.AccentPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (state.isActive) "Driving session active" else "Protection on standby",
                color = if (state.isActive) RoadShieldColors.StatusActive else RoadShieldColors.TextSecondary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "${state.gpsStatus} · ${state.dbStatus}",
                color = RoadShieldColors.TextSecondary,
                fontSize = 13.sp,
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "${state.speedMph}",
                color = RoadShieldColors.TextPrimary,
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "MPH",
                color = RoadShieldColors.TextSecondary,
                fontSize = 16.sp,
                letterSpacing = 2.sp,
            )

            Spacer(Modifier.height(24.dp))

            val alert = state.activeAlert
            if (alert != null) {
                val accent = if (alert.sourceType == AlertSourceType.VERIFIED_CAMERA) {
                    RoadShieldColors.AlertCamera
                } else {
                    RoadShieldColors.AlertMySpot
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = RoadShieldColors.SurfaceElevated),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, accent, RoundedCornerShape(16.dp)),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(alert.title, color = accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${alert.subtitle} · ${alert.distanceMeters.toInt()}m ahead",
                            color = RoadShieldColors.TextPrimary,
                            fontSize = 14.sp,
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.isActive) {
                Button(
                    onClick = onStop,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoadShieldColors.SurfaceElevated),
                ) {
                    Text("End Session", color = RoadShieldColors.TextPrimary, fontSize = 16.sp)
                }
            } else {
                Button(
                    onClick = onStartLive,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Text("Start Driving Session", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onStartSynthetic,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Run Synthetic Bay Area Drive (Offline Test)")
                }
            }
        }
    }
}

@Composable
private fun CameraMapScreen() {
    Column(modifier = Modifier.fillMaxSize()) {
        Text("Camera Map", color = RoadShieldColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            text = "Phase 2 Synthetic Fixtures · Bay Area verified feed connects in Phase 3",
            color = RoadShieldColors.TextSecondary,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(SyntheticVerticalSliceFixtures.cameras) { cam ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = RoadShieldColors.Surface),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = cam.roadName ?: cam.municipality,
                            color = RoadShieldColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                        )
                        Text(
                            text = "${cam.category} · ${cam.operationalStatus} · Source: ${cam.sourceId}",
                            color = RoadShieldColors.TextSecondary,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MySpotsScreen(
    spots: List<MySpotEntity>,
    onAddSpot: (MySpotEntity) -> Unit,
    onToggleSpot: (String, Boolean) -> Unit,
    onToggleSpotSharing: (String, Boolean) -> Unit,
    onDeleteSpot: (String) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val ownSpotsCount = spots.count { !it.isCommunityContributed }
    val canAdd = FreeTierPolicy.canAddSpot(ownSpotsCount, isPremium = false)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("My Spots", color = RoadShieldColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "$ownSpotsCount of ${FreeTierPolicy.MAX_FREE_MY_SPOTS} saved · Private by default (opt-in sharing)",
                    color = RoadShieldColors.TextSecondary,
                    fontSize = 13.sp,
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

        if (!canAdd) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Free tier limit reached (5 spots). Existing spots are preserved; upgrade to Premium for unlimited My Spots.",
                color = RoadShieldColors.AlertMySpot,
                fontSize = 13.sp,
            )
        }

        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(spots, key = { it.id }) { spot ->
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
                                    text = "${if (isShared) "Shared anonymously" else "Private"} · ${spot.alertRadiusMeters}m radius",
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
        var name by remember { mutableStateOf("Personal Awareness Spot") }
        var comment by remember { mutableStateOf("") }
        var shareWithCommunity by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add My Spot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Spot Name") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Comment / Safety Note (optional)") },
                        maxLines = 2,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Share with other drivers", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                "Off (Private) by default. Shared spots are anonymized.",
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
                        onAddSpot(
                            MySpotEntity(
                                id = "spot-${UUID.randomUUID().toString().take(8)}",
                                name = name.ifBlank { "Saved Spot" },
                                latitude = 37.78100,
                                longitude = -122.44000,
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

@Composable
private fun SettingsScreen(sessionState: DrivingSessionState) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Settings", color = RoadShieldColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Card(
            colors = CardDefaults.cardColors(containerColor = RoadShieldColors.SurfaceElevated),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Road Shield Premium", color = RoadShieldColors.AccentPrimary, fontWeight = FontWeight.Bold)
                Text("\$2.99/mo or \$24.99/yr · 14-day free trial", color = RoadShieldColors.TextPrimary, fontSize = 15.sp)
                Text(
                    "Unlimited My Spots, custom warning distances, encrypted cloud backup. Zero ads.",
                    color = RoadShieldColors.TextSecondary,
                    fontSize = 13.sp,
                )
            }
        }
        SettingRow("Audio Coexistence", "Transient ducking (AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)")
        SettingRow("Background Protection", if (sessionState.isActive) "Active (Foreground Service)" else "Idle")
        SettingRow("Privacy", "100% local-first. Zero continuous GPS upload.")
        SettingRow("Database Status", sessionState.dbStatus)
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
