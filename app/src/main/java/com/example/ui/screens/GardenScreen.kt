package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoCameraBack
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.CareLog
import com.example.data.CareType
import com.example.data.PhotoMemory
import com.example.data.PlantHealthStatus
import com.example.data.PlantProfile
import com.example.data.PlantScan
import com.example.data.UiState
import com.example.media.PhotoStorageManager
import com.example.ui.theme.Charcoal
import com.example.ui.theme.Coral
import com.example.ui.theme.CoralDeep
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.Cream
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.EarthSoft
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.Mint
import com.example.ui.theme.MintSoft
import com.example.ui.theme.SageGreen
import com.example.ui.theme.Sunlight
import com.example.ui.theme.SunlightDeep
import com.example.ui.theme.SunlightSoft
import com.example.viewmodel.PlantVisionViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun GardenScreen(
    viewModel: PlantVisionViewModel,
    selectedPlantId: String?,
    onSelectPlant: (String?) -> Unit,
    onScanPlant: (PlantProfile) -> Unit,
    onOpenPhotoBoothForPlant: (PlantProfile) -> Unit,
    showAddDialogInitially: Boolean,
    onAddDialogConsumed: () -> Unit
) {
    val plantsState by viewModel.plantsState.collectAsStateWithLifecycle()
    val scansState by viewModel.scansState.collectAsStateWithLifecycle()
    val careLogsState by viewModel.careLogsState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.photoMemoriesState.collectAsStateWithLifecycle()
    val todayTasks by viewModel.todayCareTasks.collectAsStateWithLifecycle()

    val plants = (plantsState as? UiState.Success)?.data.orEmpty()
    val scans = (scansState as? UiState.Success)?.data.orEmpty()
    val careLogs = (careLogsState as? UiState.Success)?.data.orEmpty()
    val memories = (memoriesState as? UiState.Success)?.data.orEmpty()

    var activeSegment by remember { mutableIntStateOf(0) } // 0 = My Garden, 1 = Care Planner
    var showAddPlantDialog by remember(showAddDialogInitially) { mutableStateOf(showAddDialogInitially) }
    var plantToEdit by remember { mutableStateOf<PlantProfile?>(null) }

    val activePlant = remember(selectedPlantId, plants) {
        selectedPlantId?.let { id -> plants.firstOrNull { it.id == id } }
    }

    if (activePlant != null) {
        PlantDetailView(
            plant = activePlant,
            scans = scans.filter { it.plantId == activePlant.id },
            careLogs = careLogs.filter { it.plantId == activePlant.id },
            memories = memories.filter { it.plantId == activePlant.id },
            viewModel = viewModel,
            onBack = { onSelectPlant(null) },
            onEdit = { plantToEdit = activePlant },
            onScan = { onScanPlant(activePlant) },
            onOpenPhotoBooth = { onOpenPhotoBoothForPlant(activePlant) },
            onDeleted = { onSelectPlant(null) }
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Cream),
            contentAlignment = Alignment.TopCenter
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 920.dp)
            ) {
                val isWide = maxWidth >= 600.dp
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "My Garden",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ForestGreen
                                )
                                Text(
                                    text = "${plants.size} plant${if (plants.size == 1) "" else "s"} • Mindful care planner",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { showAddPlantDialog = true },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("garden_add_plant_button")
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Plant")
                            }
                        }
                    }

                    item {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = activeSegment == 0,
                                onClick = { activeSegment = 0 },
                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                modifier = Modifier.testTag("garden_tab_plants")
                            ) {
                                Text("My Plants (${plants.size})")
                            }
                            SegmentedButton(
                                selected = activeSegment == 1,
                                onClick = { activeSegment = 1 },
                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                modifier = Modifier.testTag("garden_tab_care_planner")
                            ) {
                                Text("Care Planner (${todayTasks.size})")
                            }
                        }
                    }

                    if (activeSegment == 0) {
                        if (plantsState is UiState.Loading) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = ForestGreen)
                                }
                            }
                        } else if (plants.isEmpty()) {
                            item {
                                SoftEmptyCard(
                                    icon = Icons.Rounded.Eco,
                                    title = "Plant your first profile",
                                    body = "Register your houseplants to track soil-check schedules, growth photos, AI scan histories, and personal notes.",
                                    actionText = "Add First Plant (+30 XP)",
                                    onAction = { showAddPlantDialog = true }
                                )
                            }
                        } else {
                            val rows = if (isWide) plants.chunked(2) else plants.chunked(1)
                            items(rows) { rowPlants ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowPlants.forEach { plant ->
                                        GardenPlantCard(
                                            plant = plant,
                                            onClick = { onSelectPlant(plant.id) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (isWide && rowPlants.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        // CARE PLANNER TAB
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MintSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Spa, null, tint = ForestGreen)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "PlantVision AI never tells you to water strictly by calendar days. Always check actual soil moisture by hand first.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ForestGreen
                                    )
                                }
                            }
                        }

                        if (todayTasks.isEmpty()) {
                            item {
                                SoftEmptyCard(
                                    icon = Icons.Rounded.CheckCircle,
                                    title = "All caught up on soil checks",
                                    body = if (plants.isEmpty()) {
                                        "Add plants to your garden to see personalized care suggestions here."
                                    } else {
                                        "Tap any plant to log misting, pruning, or a +40 XP Weekly Plant Review."
                                    }
                                )
                            }
                        } else {
                            items(todayTasks, key = { "${it.plant.id}_${it.careType.code}" }) { task ->
                                PlannerTaskRow(
                                    task = task,
                                    onLogWater = {
                                        viewModel.logCareActivity(
                                            plant = task.plant,
                                            careType = task.careType,
                                            soilObservation = "Checked top 2 inches — ready for care",
                                            notes = "Logged via Care Planner"
                                        )
                                    },
                                    onLogSoilStillMoist = {
                                        viewModel.logCareActivity(
                                            plant = task.plant,
                                            careType = CareType.SOIL_CHECK,
                                            soilObservation = "Soil still slightly moist — held off watering",
                                            notes = "Mindful check avoided overwatering"
                                        )
                                    },
                                    onOpenPlant = { onSelectPlant(task.plant.id) }
                                )
                            }
                        }

                        // Completed Care History
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Recent Care History",
                                style = MaterialTheme.typography.titleLarge,
                                color = ForestGreen
                            )
                        }

                        if (careLogs.isEmpty()) {
                            item {
                                Text(
                                    text = "Completed watering, soil checks, fertilizing, and weekly reviews appear here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(careLogs.take(12), key = { it.id }) { log ->
                                CareLogRowCard(log = log)
                            }
                        }
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }

    if (showAddPlantDialog) {
        PlantEditorDialog(
            initialPlant = null,
            onDismiss = {
                showAddPlantDialog = false
                onAddDialogConsumed()
            },
            onSave = { name, species, sci, loc, waterDays, fertDays, soilGuide, notes, photoPath ->
                viewModel.addPlant(
                    name = name,
                    species = species,
                    scientificName = sci,
                    location = loc,
                    wateringIntervalDays = waterDays,
                    fertilizingIntervalDays = fertDays,
                    soilCheckGuidance = soilGuide,
                    notes = notes,
                    mainPhotoPath = photoPath
                )
                showAddPlantDialog = false
                onAddDialogConsumed()
            }
        )
    }

    plantToEdit?.let { editing ->
        PlantEditorDialog(
            initialPlant = editing,
            onDismiss = { plantToEdit = null },
            onSave = { name, species, sci, loc, waterDays, fertDays, soilGuide, notes, photoPath ->
                viewModel.updatePlant(
                    plantId = editing.id,
                    name = name,
                    species = species,
                    scientificName = sci,
                    location = loc,
                    wateringIntervalDays = waterDays,
                    fertilizingIntervalDays = fertDays,
                    soilCheckGuidance = soilGuide,
                    notes = notes,
                    mainPhotoPath = photoPath
                )
                plantToEdit = null
            }
        )
    }
}

@Composable
private fun GardenPlantCard(
    plant: PlantProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = PlantHealthStatus.fromCode(plant.healthStatus)
    val badgeBg = when (status) {
        PlantHealthStatus.HEALTHY -> Mint
        PlantHealthStatus.WATCH -> SunlightSoft
        PlantHealthStatus.ATTENTION -> CoralSoft
        PlantHealthStatus.UNKNOWN -> EarthSoft
    }
    val badgeFg = when (status) {
        PlantHealthStatus.HEALTHY -> ForestGreen
        PlantHealthStatus.WATCH -> SunlightDeep
        PlantHealthStatus.ATTENTION -> CoralDeep
        PlantHealthStatus.UNKNOWN -> Charcoal
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CreamElevated),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("garden_plant_card_${plant.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MintSoft),
                contentAlignment = Alignment.Center
            ) {
                if (plant.mainPhotoPath.isNotBlank() && File(plant.mainPhotoPath).exists()) {
                    AsyncImage(
                        model = File(plant.mainPhotoPath),
                        contentDescription = plant.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Eco, null, tint = SageGreen, modifier = Modifier.size(34.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = plant.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = ForestGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(shape = RoundedCornerShape(99.dp), color = badgeBg) {
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = plant.species,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Schedule, null, tint = SageGreen, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Check soil every ${plant.wateringIntervalDays}d • ${plant.location}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Charcoal.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PlannerTaskRow(
    task: com.example.data.CareTaskItem,
    onLogWater: () -> Unit,
    onLogSoilStillMoist: () -> Unit,
    onOpenPlant: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CreamElevated,
        border = BorderStroke(1.dp, if (task.overdue) Sunlight else Mint),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPlant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WaterDrop, null, tint = ForestGreen)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(task.headline, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                    Text(task.dueUrgency, style = MaterialTheme.typography.labelSmall, color = SunlightDeep)
                }
            }
            Text(
                text = task.soilCheckPrompt,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onLogWater,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Soil Dry — ${task.careType.label}", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onLogSoilStillMoist,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SageGreen),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Still Moist — Skip", style = MaterialTheme.typography.labelSmall, color = ForestGreen)
                }
            }
        }
    }
}

@Composable
private fun CareLogRowCard(log: CareLog) {
    val dateStr = remember(log.createdAt) {
        SimpleDateFormat("MMM d • h:mm a", Locale.US).format(log.createdAt?.toDate() ?: Date())
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CreamElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.CheckCircle, null, tint = SageGreen, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${CareType.fromCode(log.careType).label} • ${log.plantName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreen
                )
                if (log.soilObservation.isNotBlank()) {
                    Text(
                        text = log.soilObservation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (log.xpAwarded > 0) {
                    Text("+${log.xpAwarded} XP", style = MaterialTheme.typography.labelSmall, color = SageGreen)
                }
            }
        }
    }
}

@Composable
private fun PlantDetailView(
    plant: PlantProfile,
    scans: List<PlantScan>,
    careLogs: List<CareLog>,
    memories: List<PhotoMemory>,
    viewModel: PlantVisionViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onScan: () -> Unit,
    onOpenPhotoBooth: () -> Unit,
    onDeleted: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val careAdviceState by viewModel.careAdviceState.collectAsStateWithLifecycle()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCareDialog by remember { mutableStateOf(false) }
    var observationText by remember { mutableStateOf("") }

    val growthPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.saveOriginalGrowthPhoto(
                context = context,
                plant = plant,
                uri = uri,
                caption = "Growth check-in for ${plant.name}"
            )
        }
    }

    val addedDate = remember(plant.createdAt) {
        SimpleDateFormat("MMMM d, yyyy", Locale.US).format(plant.createdAt?.toDate() ?: Date())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("plant_detail_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Garden", tint = ForestGreen)
                    }
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("plant_detail_edit")) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit plant", tint = ForestGreen)
                        }
                        IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("plant_detail_delete")) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove plant", tint = CoralDeep)
                        }
                    }
                }
            }

            // Plant Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = CreamElevated),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .background(MintSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            if (plant.mainPhotoPath.isNotBlank() && File(plant.mainPhotoPath).exists()) {
                                AsyncImage(
                                    model = File(plant.mainPhotoPath),
                                    contentDescription = plant.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.Eco, null, tint = SageGreen, modifier = Modifier.size(64.dp))
                            }
                        }
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(plant.name, style = MaterialTheme.typography.headlineMedium, color = ForestGreen)
                            Text(
                                text = buildString {
                                    append(plant.species)
                                    if (plant.scientificName.isNotBlank()) append(" • ${plant.scientificName}")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = SageGreen
                            )
                            Text(
                                text = "Location: ${plant.location} • Added $addedDate",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onScan,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scan", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { showCareDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, ForestGreen),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.WaterDrop, null, tint = ForestGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Log Care", color = ForestGreen, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = onOpenPhotoBooth,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Charcoal),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.PhotoCameraBack, null, tint = Charcoal, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Care Schedule & AI Care Advisor Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CreamElevated,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Care Schedule & AI Advisor", style = MaterialTheme.typography.titleMedium, color = ForestGreen)
                        Text(
                            text = "Soil-check rhythm: Every ${plant.wateringIntervalDays} days • Fertilizing: Every ${plant.fertilizingIntervalDays} days",
                            style = MaterialTheme.typography.bodySmall,
                            color = Charcoal
                        )
                        Surface(shape = RoundedCornerShape(12.dp), color = MintSoft, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = plant.soilCheckGuidance,
                                style = MaterialTheme.typography.bodySmall,
                                color = ForestGreen,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        if (plant.notes.isNotBlank()) {
                            Text("Personal Notes: ${plant.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        OutlinedTextField(
                            value = observationText,
                            onValueChange = { observationText = it.take(180) },
                            label = { Text("Ask AI Care Advisor (e.g. 'soil feels cool, leaves curling')") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.requestAiCareAdvice(plant, observationText) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SageGreen, contentColor = Charcoal),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Get AI Advice", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.logCareActivity(
                                        plant = plant,
                                        careType = CareType.WEEKLY_REVIEW,
                                        soilObservation = "Completed weekly foliage, pest & soil check",
                                        notes = observationText
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Weekly Review (+40 XP)", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        when (val advice = careAdviceState) {
                            is UiState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ForestGreen)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Consulting AI Care Advisor...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            is UiState.Error -> {
                                Text(advice.message, style = MaterialTheme.typography.bodySmall, color = CoralDeep)
                            }
                            is UiState.Success -> {
                                Surface(shape = RoundedCornerShape(14.dp), color = SunlightSoft, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(advice.data.headline, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                                        Text("Soil Check: ${advice.data.soilCheckInstruction}", style = MaterialTheme.typography.bodySmall, color = Charcoal)
                                        advice.data.careTips.forEach { tip ->
                                            Text("• $tip", style = MaterialTheme.typography.bodySmall, color = Charcoal)
                                        }
                                        Text(advice.data.cautionNote, style = MaterialTheme.typography.labelSmall, color = SunlightDeep)
                                    }
                                }
                            }
                            null -> Unit
                        }
                    }
                }
            }

            // Growth Timeline
            item {
                SectionHeaderRow(
                    title = "Growth Timeline (${memories.size})",
                    actionLabel = "+ Growth Photo",
                    onActionClick = {
                        growthPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
                Spacer(Modifier.height(8.dp))
                if (memories.isEmpty()) {
                    Text(
                        text = "Add periodic growth photos (+15 XP) to watch ${plant.name}'s visual progress over time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(memories, key = { it.id }) { mem ->
                            val path = mem.editedPhotoPath.ifBlank { mem.originalPhotoPath }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.width(120.dp).height(145.dp)
                            ) {
                                Box(Modifier.fillMaxSize()) {
                                    if (File(path).exists()) {
                                        AsyncImage(
                                            model = File(path),
                                            contentDescription = mem.caption,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Surface(
                                        color = Charcoal.copy(alpha = 0.72f),
                                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                    ) {
                                        Text(
                                            text = mem.dateLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CreamElevated,
                                            modifier = Modifier.padding(6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Scan History
            item {
                Text("AI Scan History (${scans.size})", style = MaterialTheme.typography.titleMedium, color = ForestGreen)
            }
            if (scans.isEmpty()) {
                item {
                    Text(
                        text = "No guided scans linked to ${plant.name} yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(scans, key = { it.id }) { scan ->
                    Surface(shape = RoundedCornerShape(16.dp), color = CreamElevated, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${scan.identifiedSpecies} (${scan.confidencePercent}% match)",
                                style = MaterialTheme.typography.titleSmall,
                                color = ForestGreen
                            )
                            Text(scan.leafCondition, style = MaterialTheme.typography.bodySmall, color = Charcoal)
                            Text("Soil appearance: ${scan.soilAppearance}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Care History
            item {
                Text("Care Log History (${careLogs.size})", style = MaterialTheme.typography.titleMedium, color = ForestGreen)
            }
            if (careLogs.isEmpty()) {
                item {
                    Text(
                        text = "No care activities logged yet for ${plant.name}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(careLogs.take(10), key = { it.id }) { log ->
                    CareLogRowCard(log = log)
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CreamElevated,
            title = { Text("Remove ${plant.name}?", color = ForestGreen) },
            text = { Text("This removes ${plant.name} from My Garden. Past scans and memories remain safely in your archive.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deletePlant(plant.id, plant.name, onComplete = onDeleted)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Coral)
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showCareDialog) {
        var selectedType by remember { mutableStateOf(CareType.WATER) }
        var soilObs by remember { mutableStateOf("Top 2 inches felt dry") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCareDialog = false },
            containerColor = CreamElevated,
            title = { Text("Log Care for ${plant.name}", color = ForestGreen) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CareType.entries) { type ->
                            val active = selectedType == type
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) ForestGreen else Cream,
                                modifier = Modifier.clickable { selectedType = type }
                            ) {
                                Text(
                                    text = type.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) CreamElevated else Charcoal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = soilObs,
                        onValueChange = { soilObs = it.take(180) },
                        label = { Text("Soil observation") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(350) },
                        label = { Text("Care notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCareDialog = false
                        viewModel.logCareActivity(plant, selectedType, soilObs, notes)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                ) { Text("Save (+${selectedType.xpReward} XP)") }
            },
            dismissButton = {
                TextButton(onClick = { showCareDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun PlantEditorDialog(
    initialPlant: PlantProfile?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        species: String,
        scientificName: String,
        location: String,
        wateringDays: Long,
        fertilizingDays: Long,
        soilGuidance: String,
        notes: String,
        photoPath: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initialPlant?.name ?: "") }
    var species by remember { mutableStateOf(initialPlant?.species ?: "") }
    var scientificName by remember { mutableStateOf(initialPlant?.scientificName ?: "") }
    var location by remember { mutableStateOf(initialPlant?.location ?: "Bright Window") }
    var wateringDays by remember { mutableFloatStateOf((initialPlant?.wateringIntervalDays ?: 7L).toFloat()) }
    var fertilizingDays by remember { mutableFloatStateOf((initialPlant?.fertilizingIntervalDays ?: 30L).toFloat()) }
    var soilGuidance by remember {
        mutableStateOf(
            initialPlant?.soilCheckGuidance
                ?: "Check the top 2 inches of soil by hand — water only when dry."
        )
    }
    var notes by remember { mutableStateOf(initialPlant?.notes ?: "") }
    var photoPath by remember { mutableStateOf(initialPlant?.mainPhotoPath ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    PhotoStorageManager.copyUriToPermanentStorage(context, uri, "plant_profile")
                }.onSuccess { path ->
                    photoPath = path
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamElevated,
        title = {
            Text(
                text = if (initialPlant == null) "Add New Plant" else "Edit ${initialPlant.name}",
                style = MaterialTheme.typography.titleLarge,
                color = ForestGreen
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoPath.isBlank()) "Choose Plant Photo (Optional)" else "Photo Selected • Change")
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80); errorMsg = null },
                    label = { Text("Plant Name *") },
                    placeholder = { Text("e.g., Monstera Mae") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("plant_name_input")
                )
                OutlinedTextField(
                    value = species,
                    onValueChange = { species = it.take(120); errorMsg = null },
                    label = { Text("Species *") },
                    placeholder = { Text("e.g., Monstera Deliciosa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("plant_species_input")
                )
                OutlinedTextField(
                    value = scientificName,
                    onValueChange = { scientificName = it.take(120) },
                    label = { Text("Scientific Name (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it.take(80) },
                    label = { Text("Location") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Soil-Check Rhythm: Every ${wateringDays.roundToLong()} days",
                    style = MaterialTheme.typography.labelMedium,
                    color = ForestGreen
                )
                Slider(
                    value = wateringDays,
                    onValueChange = { wateringDays = it },
                    valueRange = 2f..30f
                )

                Text(
                    text = "Fertilizing Rhythm: Every ${fertilizingDays.roundToLong()} days",
                    style = MaterialTheme.typography.labelMedium,
                    color = ForestGreen
                )
                Slider(
                    value = fertilizingDays,
                    onValueChange = { fertilizingDays = it },
                    valueRange = 14f..90f
                )

                OutlinedTextField(
                    value = soilGuidance,
                    onValueChange = { soilGuidance = it.take(400) },
                    label = { Text("Soil Check Guidance") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(900) },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = CoralDeep)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank() || species.isBlank()) {
                        errorMsg = "Please enter both a plant name and species."
                    } else {
                        onSave(
                            name.trim(),
                            species.trim(),
                            scientificName.trim(),
                            location.trim().ifBlank { "Bright Window" },
                            wateringDays.roundToLong(),
                            fertilizingDays.roundToLong(),
                            soilGuidance.trim(),
                            notes.trim(),
                            photoPath
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                modifier = Modifier.testTag("save_plant_confirm_button")
            ) {
                Text(if (initialPlant == null) "Add Plant" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
