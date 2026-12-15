package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCameraBack
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PhotoBoothStyle
import com.example.data.PhotoMemory
import com.example.data.PlantProfile
import com.example.data.UiState
import com.example.media.PhotoStorageManager
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.Coral
import com.example.ui.theme.CoralDeep
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.Cream
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.Mint
import com.example.ui.theme.SageGreen
import com.example.ui.theme.Sunlight
import com.example.ui.theme.SunlightDeep
import com.example.ui.theme.SunlightSoft
import com.example.viewmodel.PhotoBoothUiState
import com.example.viewmodel.PlantVisionViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun MemoriesAndPhotoBoothScreen(
    viewModel: PlantVisionViewModel,
    openPhotoBoothInitially: Boolean,
    preselectedPlantForBooth: PlantProfile?,
    onInitialArgsConsumed: () -> Unit,
    onNavigateToScan: () -> Unit,
    onNavigateToGarden: () -> Unit
) {
    var activeMode by remember(openPhotoBoothInitially) {
        mutableIntStateOf(if (openPhotoBoothInitially) 1 else 0)
    }

    LaunchedEffect(openPhotoBoothInitially) {
        if (openPhotoBoothInitially) {
            activeMode = 1
            onInitialArgsConsumed()
        }
    }

    val backgroundColor = if (activeMode == 1) CharcoalSurface else Cream

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
        ) {
            // Mode Switcher Bar
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = activeMode == 0,
                        onClick = { activeMode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("memories_mode_gallery")
                    ) {
                        Text("Plant Memories")
                    }
                    SegmentedButton(
                        selected = activeMode == 1,
                        onClick = { activeMode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("memories_mode_photobooth")
                    ) {
                        Text("Cinematic Photo Booth")
                    }
                }
            }

            if (activeMode == 0) {
                PlantMemoriesGalleryContent(
                    viewModel = viewModel,
                    onOpenPhotoBooth = { activeMode = 1 }
                )
            } else {
                CinematicPhotoBoothContent(
                    viewModel = viewModel,
                    preselectedPlant = preselectedPlantForBooth,
                    onViewInMemories = {
                        viewModel.resetPhotoBoothState()
                        activeMode = 0
                    },
                    onEarnTokensViaScan = onNavigateToScan,
                    onEarnTokensViaCare = onNavigateToGarden
                )
            }
        }
    }
}

@Composable
private fun PlantMemoriesGalleryContent(
    viewModel: PlantVisionViewModel,
    onOpenPhotoBooth: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val memoriesState by viewModel.photoMemoriesState.collectAsStateWithLifecycle()
    val plantsState by viewModel.plantsState.collectAsStateWithLifecycle()
    val growthState by viewModel.growthComparisonState.collectAsStateWithLifecycle()

    val memories = (memoriesState as? UiState.Success)?.data.orEmpty()
    val plants = (plantsState as? UiState.Success)?.data.orEmpty()

    var filterType by remember { mutableStateOf("ALL") } // ALL, BOOTH, ORIGINAL
    var filterPlantId by remember { mutableStateOf<String?>(null) }
    var viewingMemory by remember { mutableStateOf<PhotoMemory?>(null) }
    var memoryToDelete by remember { mutableStateOf<PhotoMemory?>(null) }

    val quickGrowthPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val selectedPlant = filterPlantId?.let { id -> plants.firstOrNull { it.id == id } } ?: plants.firstOrNull()
            viewModel.saveOriginalGrowthPhoto(
                context = context,
                plant = selectedPlant,
                uri = uri,
                caption = "Growth photo • ${selectedPlant?.name ?: "My Garden"}"
            )
        }
    }

    val filtered = remember(memories, filterType, filterPlantId) {
        memories.filter { m ->
            val matchType = when (filterType) {
                "BOOTH" -> m.photoBoothCreation
                "ORIGINAL" -> !m.photoBoothCreation
                else -> true
            }
            val matchPlant = filterPlantId == null || m.plantId == filterPlantId
            matchType && matchPlant
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Plant Memories", style = MaterialTheme.typography.headlineMedium, color = ForestGreen)
                    Text(
                        text = "Originals are always preserved separately from Photo Booth keepsakes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        quickGrowthPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("add_growth_memory_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Photo")
                }
            }
        }

        // Filter Chips: Type + Plant Albums
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterType == "ALL" && filterPlantId == null,
                        onClick = { filterType = "ALL"; filterPlantId = null },
                        label = { Text("All (${memories.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterType == "BOOTH",
                        onClick = { filterType = if (filterType == "BOOTH") "ALL" else "BOOTH" },
                        label = { Text("Photo Booth") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterType == "ORIGINAL",
                        onClick = { filterType = if (filterType == "ORIGINAL") "ALL" else "ORIGINAL" },
                        label = { Text("Originals") }
                    )
                }
                items(plants, key = { it.id }) { p ->
                    FilterChip(
                        selected = filterPlantId == p.id,
                        onClick = { filterPlantId = if (filterPlantId == p.id) null else p.id },
                        label = { Text(p.name) }
                    )
                }
            }
        }

        // Before & After AI Growth Comparison Banner when 2+ photos exist
        if (filtered.size >= 2) {
            item {
                val oldest = filtered.last()
                val newest = filtered.first()
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Mint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Compare, null, tint = ForestGreen)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Before & After Growth Study", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                                Text(
                                    text = "Compare ${oldest.dateLabel} vs ${newest.dateLabel} with AI Plant Doctor",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Charcoal
                                )
                            }
                            Button(
                                onClick = { viewModel.compareGrowthMemories(oldest, newest) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen)
                            ) {
                                Text("Compare", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        when (val gs = growthState) {
                            is UiState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ForestGreen)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Comparing visible growth...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            is UiState.Error -> {
                                Text(gs.message, style = MaterialTheme.typography.bodySmall, color = CoralDeep)
                            }
                            is UiState.Success -> {
                                Surface(shape = RoundedCornerShape(12.dp), color = CreamElevated, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(gs.data.summary, style = MaterialTheme.typography.bodySmall, color = ForestGreen)
                                        gs.data.visibleChanges.forEach { change ->
                                            Text("• $change", style = MaterialTheme.typography.bodySmall, color = Charcoal)
                                        }
                                        Text("Next Focus: ${gs.data.nextCareFocus}", style = MaterialTheme.typography.labelSmall, color = SageGreen)
                                    }
                                }
                            }
                            null -> Unit
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                SoftEmptyCard(
                    icon = Icons.Rounded.PhotoCameraBack,
                    title = "Your botanical photo archive awaits",
                    body = "Save growth snapshots from your gallery or step into the Cinematic Photo Booth to frame your real plants in 6 studio compositions.",
                    actionText = "Open Cinematic Photo Booth",
                    onAction = onOpenPhotoBooth
                )
            }
        } else {
            val rows = filtered.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { mem ->
                        MemoryGridCard(
                            memory = mem,
                            onClick = { viewingMemory = mem },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    // Full Memory Viewer Dialog (Toggle Keepsake vs Original, Export, Share, Delete)
    viewingMemory?.let { mem ->
        var showOriginal by remember(mem.id) { mutableStateOf(!mem.photoBoothCreation || mem.editedPhotoPath.isBlank()) }
        val activePath = if (showOriginal) mem.originalPhotoPath else mem.editedPhotoPath.ifBlank { mem.originalPhotoPath }
        AlertDialog(
            onDismissRequest = { viewingMemory = null },
            containerColor = Charcoal,
            title = {
                Column {
                    Text(mem.plantName, style = MaterialTheme.typography.titleLarge, color = CreamElevated)
                    Text(
                        text = "${mem.dateLabel} • ${PhotoBoothStyle.fromCode(mem.styleCode)?.title ?: "Original Photo"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Sunlight
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(CharcoalSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        if (File(activePath).exists()) {
                            AsyncImage(
                                model = File(activePath),
                                contentDescription = mem.plantName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text("Photo file stored on capture device", color = Cream.copy(alpha = 0.7f))
                        }
                    }

                    if (mem.photoBoothCreation && mem.editedPhotoPath.isNotBlank()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !showOriginal,
                                onClick = { showOriginal = false },
                                label = { Text("Studio Keepsake") }
                            )
                            FilterChip(
                                selected = showOriginal,
                                onClick = { showOriginal = true },
                                label = { Text("Preserved Original") }
                            )
                        }
                    }

                    if (mem.caption.isNotBlank()) {
                        Text(mem.caption, style = MaterialTheme.typography.bodySmall, color = Cream)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    PhotoStorageManager.exportToGallery(context, activePath, mem.plantName)
                                        .onSuccess { msg -> viewModel.showMessage(msg) }
                                        .onFailure { err -> viewModel.showMessage(err.localizedMessage ?: "Export failed") }
                                }
                            },
                            border = BorderStroke(1.dp, Sunlight),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, null, tint = Sunlight, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save", color = Sunlight, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = PhotoStorageManager.createShareIntent(context, activePath, mem.caption)
                                if (intent != null) {
                                    context.startActivity(android.content.Intent.createChooser(intent, "Share Plant Memory"))
                                } else {
                                    viewModel.showMessage("Photo file not found on device.")
                                }
                            },
                            border = BorderStroke(1.dp, Mint),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Share, null, tint = Mint, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share", color = Mint, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingMemory = null }) {
                    Text("Close", color = CreamElevated)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        memoryToDelete = mem
                        viewingMemory = null
                    }
                ) {
                    Icon(Icons.Rounded.Delete, null, tint = Coral, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = Coral)
                }
            }
        )
    }

    memoryToDelete?.let { mem ->
        AlertDialog(
            onDismissRequest = { memoryToDelete = null },
            containerColor = CreamElevated,
            title = { Text("Delete Photo Memory?", color = ForestGreen) },
            text = { Text("Remove this memory for ${mem.plantName} from your archive?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePhotoMemory(mem)
                        memoryToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Coral)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { memoryToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MemoryGridCard(
    memory: PhotoMemory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayPath = if (memory.editedPhotoPath.isNotBlank() && File(memory.editedPhotoPath).exists()) {
        memory.editedPhotoPath
    } else {
        memory.originalPhotoPath
    }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Charcoal),
        modifier = modifier
            .aspectRatio(0.82f)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (displayPath.isNotBlank() && File(displayPath).exists()) {
                AsyncImage(
                    model = File(displayPath),
                    contentDescription = memory.plantName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (memory.photoBoothCreation) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Sunlight.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "STUDIO",
                        style = MaterialTheme.typography.labelSmall,
                        color = Charcoal,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Charcoal.copy(alpha = 0.88f)))
                    )
                    .padding(10.dp)
            ) {
                Column {
                    Text(
                        text = memory.plantName,
                        style = MaterialTheme.typography.titleSmall,
                        color = CreamElevated,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = memory.dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Sunlight
                    )
                }
            }
        }
    }
}

@Composable
private fun CinematicPhotoBoothContent(
    viewModel: PlantVisionViewModel,
    preselectedPlant: PlantProfile?,
    onViewInMemories: () -> Unit,
    onEarnTokensViaScan: () -> Unit,
    onEarnTokensViaCare: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val plantsState by viewModel.plantsState.collectAsStateWithLifecycle()
    val tokenBalance by viewModel.currentTokens.collectAsStateWithLifecycle()
    val boothState by viewModel.photoBoothState.collectAsStateWithLifecycle()
    val previewBitmap by viewModel.boothPreviewBitmap.collectAsStateWithLifecycle()

    val plants = (plantsState as? UiState.Success)?.data.orEmpty()

    var selectedPlant by remember(preselectedPlant, plants) {
        mutableStateOf(preselectedPlant ?: plants.firstOrNull())
    }
    var customPlantName by remember(selectedPlant) {
        mutableStateOf(selectedPlant?.name ?: "")
    }
    var primaryPhotoPath by remember(selectedPlant) {
        mutableStateOf(selectedPlant?.mainPhotoPath?.takeIf { File(it).exists() } ?: "")
    }
    var secondaryPhotoPath by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf(PhotoBoothStyle.MODERN_CINEMATIC) }
    var caption by remember { mutableStateOf("") }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val primaryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    PhotoStorageManager.copyUriToPermanentStorage(context, uri, "booth_src")
                }.onSuccess { path ->
                    primaryPhotoPath = path
                }
            }
        }
    }

    val secondaryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    PhotoStorageManager.copyUriToPermanentStorage(context, uri, "booth_then")
                }.onSuccess { path ->
                    secondaryPhotoPath = path
                }
            }
        }
    }

    // Regenerate real composited preview whenever inputs change
    LaunchedEffect(primaryPhotoPath, secondaryPhotoPath, selectedStyle, customPlantName, caption) {
        if (primaryPhotoPath.isNotBlank() && File(primaryPhotoPath).exists()) {
            viewModel.generateBoothPreview(
                style = selectedStyle,
                primaryPhotoPath = primaryPhotoPath,
                secondaryPhotoPath = secondaryPhotoPath.takeIf { it.isNotBlank() },
                plantName = customPlantName.ifBlank { selectedPlant?.name ?: "My Plant" },
                caption = caption
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Luxury Dark Charcoal Studio Header Banner
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Charcoal),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(160.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_photobooth_studio_1797174079278),
                        contentDescription = "Cinematic botanical photography studio",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(CharcoalSurface.copy(alpha = 0.92f), CharcoalSurface.copy(alpha = 0.35f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Sunlight.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Sunlight.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Toll, null, tint = Sunlight, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "$tokenBalance Tokens • 100 / Creation",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Sunlight
                                )
                            }
                        }
                        Text(
                            text = "Cinematic Photo Booth",
                            style = MaterialTheme.typography.headlineSmall,
                            color = CreamElevated
                        )
                        Text(
                            text = "Authentic editorial framing — your real plant stays 100% untouched.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Cream.copy(alpha = 0.82f)
                        )
                    }
                }
            }
        }

        // Insufficient Balance Studio Screen
        if (boothState is PhotoBoothUiState.InsufficientBalance) {
            val ins = boothState as PhotoBoothUiState.InsufficientBalance
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CharcoalElevated,
                    border = BorderStroke(1.dp, Sunlight.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("photobooth_insufficient_balance_card")
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, null, tint = Sunlight)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Need ${ins.required - ins.currentBalance} More Plant Tokens",
                                style = MaterialTheme.typography.titleLarge,
                                color = CreamElevated
                            )
                        }
                        Text(
                            text = "Each Cinematic Photo Booth keepsake costs ${ins.required} Plant Tokens. Your current balance is ${ins.currentBalance} Tokens. Earn more by caring for your garden!",
                            style = MaterialTheme.typography.bodySmall,
                            color = Cream.copy(alpha = 0.82f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    viewModel.resetPhotoBoothState()
                                    onEarnTokensViaScan()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Sunlight, contentColor = Charcoal),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Guided Scan (+25-40)")
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.resetPhotoBoothState()
                                    onEarnTokensViaCare()
                                },
                                border = BorderStroke(1.dp, Mint),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Log Care (+15-35)", color = Mint)
                            }
                        }
                    }
                }
            }
        }

        // Created Success Celebration
        if (boothState is PhotoBoothUiState.Created) {
            val created = boothState as PhotoBoothUiState.Created
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ForestGreen,
                    border = BorderStroke(1.dp, Sunlight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Keepsake Saved to Plant Memories!", style = MaterialTheme.typography.titleLarge, color = Sunlight)
                        Text(
                            text = buildString {
                                append("Your original photo was preserved separately and your new studio print is ready to save or share.")
                                if (created.unlockedTitle != null) {
                                    append(" Milestone unlocked: ${created.unlockedTitle}!")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CreamElevated
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        PhotoStorageManager.exportToGallery(
                                            context,
                                            created.editedPath,
                                            customPlantName.ifBlank { "PlantVision" }
                                        ).onSuccess { viewModel.showMessage(it) }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Sunlight, contentColor = Charcoal),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Download")
                            }
                            OutlinedButton(
                                onClick = onViewInMemories,
                                border = BorderStroke(1.dp, CreamElevated),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("View Gallery", color = CreamElevated)
                            }
                        }
                    }
                }
            }
        }

        // Step 1: Select Plant
        item {
            Text("1. Select Plant", style = MaterialTheme.typography.titleMedium, color = CreamElevated)
            Spacer(Modifier.height(8.dp))
            if (plants.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(plants, key = { it.id }) { p ->
                        val active = selectedPlant?.id == p.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) Sunlight else CharcoalElevated,
                            modifier = Modifier.clickable {
                                selectedPlant = p
                                customPlantName = p.name
                                if (p.mainPhotoPath.isNotBlank() && File(p.mainPhotoPath).exists()) {
                                    primaryPhotoPath = p.mainPhotoPath
                                }
                            }
                        ) {
                            Text(
                                text = p.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Charcoal else CreamElevated,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            OutlinedTextField(
                value = customPlantName,
                onValueChange = { customPlantName = it.take(60) },
                label = { Text("Plant Title on Print", color = Cream.copy(alpha = 0.7f)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = CreamElevated,
                    unfocusedTextColor = CreamElevated,
                    focusedBorderColor = Sunlight,
                    unfocusedBorderColor = Cream.copy(alpha = 0.3f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Step 2: Select Real Plant Photo(s)
        item {
            Text("2. Choose Your Real Plant Photo", style = MaterialTheme.typography.titleMedium, color = CreamElevated)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        primaryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(1.dp, Sunlight),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("photobooth_pick_photo_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, null, tint = Sunlight, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (primaryPhotoPath.isBlank()) "Pick Plant Photo" else "Change Photo",
                        color = Sunlight
                    )
                }

                if (selectedStyle.requiresTwoPhotos) {
                    OutlinedButton(
                        onClick = {
                            secondaryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        border = BorderStroke(1.dp, Mint),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                    ) {
                        Text(
                            text = if (secondaryPhotoPath.isBlank()) "Pick 'Then' Photo" else "Change 'Then'",
                            color = Mint
                        )
                    }
                }
            }
        }

        // Step 3: Select Composition Style
        item {
            Text("3. Choose Studio Composition", style = MaterialTheme.typography.titleMedium, color = CreamElevated)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(PhotoBoothStyle.entries) { style ->
                    val active = selectedStyle == style
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) ForestGreen else CharcoalElevated,
                        border = BorderStroke(
                            1.2.dp,
                            if (active) Sunlight else Cream.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .width(188.dp)
                            .clickable { selectedStyle = style }
                            .testTag("photobooth_style_${style.code}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = style.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (active) Sunlight else CreamElevated
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = style.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Cream.copy(alpha = 0.72f),
                                maxLines = 2
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(120) },
                label = { Text("Optional Studio Caption", color = Cream.copy(alpha = 0.7f)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = CreamElevated,
                    unfocusedTextColor = CreamElevated,
                    focusedBorderColor = Sunlight,
                    unfocusedBorderColor = Cream.copy(alpha = 0.3f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Step 4: Live Studio Preview
        item {
            Text("4. Live Studio Preview", style = MaterialTheme.typography.titleMedium, color = CreamElevated)
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Charcoal),
                contentAlignment = Alignment.Center
            ) {
                when {
                    boothState is PhotoBoothUiState.RenderingPreview -> {
                        CircularProgressIndicator(color = Sunlight)
                    }
                    previewBitmap != null -> {
                        Image(
                            bitmap = previewBitmap!!.asImageBitmap(),
                            contentDescription = "Photo Booth studio preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(12.dp)
                        )
                    }
                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoCameraBack, null, tint = Sunlight.copy(alpha = 0.7f), modifier = Modifier.size(44.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Select a plant photo above to preview your ${selectedStyle.title} studio print.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Cream.copy(alpha = 0.75f)
                            )
                        }
                    }
                }
            }
        }

        if (boothState is PhotoBoothUiState.Error) {
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = CoralSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = (boothState as PhotoBoothUiState.Error).message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralDeep,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Step 5: Purchase & Generate Button
        item {
            val isProcessing = boothState is PhotoBoothUiState.ProcessingPurchase
            Button(
                onClick = {
                    if (tokenBalance < PhotoBoothStyle.TOKEN_COST) {
                        viewModel.confirmPhotoBoothPurchase(
                            context = context,
                            plantId = selectedPlant?.id ?: "",
                            plantName = customPlantName.ifBlank { selectedPlant?.name ?: "My Plant" },
                            style = selectedStyle,
                            originalPhotoPath = primaryPhotoPath,
                            secondaryPhotoPath = secondaryPhotoPath.takeIf { it.isNotBlank() },
                            caption = caption
                        )
                    } else {
                        showConfirmDialog = true
                    }
                },
                enabled = primaryPhotoPath.isNotBlank() && !isProcessing,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Sunlight,
                    contentColor = Charcoal
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("photobooth_create_purchase_button")
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Charcoal, strokeWidth = 2.5.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Developing Studio Keepsake...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Create & Save Keepsake • 100 Plant Tokens", style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = Charcoal,
            title = { Text("Confirm Photo Booth Purchase", color = CreamElevated) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Create '${selectedStyle.title}' keepsake for ${customPlantName.ifBlank { "My Plant" }}?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Cream
                    )
                    Surface(shape = RoundedCornerShape(12.dp), color = CharcoalElevated, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Cost: 100 Plant Tokens", style = MaterialTheme.typography.titleSmall, color = Sunlight)
                            Text("Current Balance: $tokenBalance Tokens", style = MaterialTheme.typography.bodySmall, color = Cream)
                            Text("Balance After: ${tokenBalance - 100L} Tokens", style = MaterialTheme.typography.bodySmall, color = Mint)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        viewModel.confirmPhotoBoothPurchase(
                            context = context,
                            plantId = selectedPlant?.id ?: "",
                            plantName = customPlantName.ifBlank { selectedPlant?.name ?: "My Plant" },
                            style = selectedStyle,
                            originalPhotoPath = primaryPhotoPath,
                            secondaryPhotoPath = secondaryPhotoPath.takeIf { it.isNotBlank() },
                            caption = caption
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Sunlight, contentColor = Charcoal),
                    modifier = Modifier.testTag("confirm_100_token_purchase_button")
                ) {
                    Text("Confirm (-100 Tokens)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel", color = Cream)
                }
            }
        )
    }
}
