package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.PlantHealthStatus
import com.example.data.PlantProfile
import com.example.data.ScanStage
import com.example.data.UiState
import com.example.ui.components.SproutMascot
import com.example.ui.theme.Charcoal
import com.example.ui.theme.Coral
import com.example.ui.theme.CoralDeep
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.Cream
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.Mint
import com.example.ui.theme.MintSoft
import com.example.ui.theme.SageGreen
import com.example.ui.theme.Sunlight
import com.example.ui.theme.SunlightDeep
import com.example.ui.theme.SunlightSoft
import com.example.viewmodel.PlantVisionViewModel
import com.example.viewmodel.ScannerAnalysisState
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScannerScreen(
    viewModel: PlantVisionViewModel,
    onPlantCreatedAndOpen: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val plantsState by viewModel.plantsState.collectAsStateWithLifecycle()
    val plants = (plantsState as? UiState.Success)?.data.orEmpty()
    val selectedStage by viewModel.selectedScanStage.collectAsStateWithLifecycle()
    val capturedStages by viewModel.capturedStages.collectAsStateWithLifecycle()
    val linkedPlant by viewModel.linkedPlantForScan.collectAsStateWithLifecycle()
    val analysisState by viewModel.scannerAnalysisState.collectAsStateWithLifecycle()
    val sproutMood by viewModel.sproutMood.collectAsStateWithLifecycle()
    val sproutMessage by viewModel.sproutMessage.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraAvailable by remember { mutableStateOf(true) }
    var isCapturing by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachStagePhotoFromUri(context, selectedStage, uri)
        }
    }

    LaunchedEffect(Unit) {
        if (capturedStages.isEmpty() && analysisState is ScannerAnalysisState.Idle) {
            viewModel.startScanningForPlant(linkedPlant)
        }
    }

    val currentCaptured = capturedStages[selectedStage]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "AI Plant Scanner",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ForestGreen
                    )
                    Text(
                        text = "4-stage guided visual inspection powered by Plant Doctor",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Sprout guidance strip
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MintSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SproutMascot(mood = sproutMood, size = 64.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = sproutMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = ForestGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // If analysis completed, show full AI Plant Doctor report
            if (analysisState is ScannerAnalysisState.Complete) {
                val complete = analysisState as ScannerAnalysisState.Complete
                item {
                    PlantDoctorReportCard(
                        complete = complete,
                        linkedPlant = linkedPlant,
                        onRetakeAll = { viewModel.resetScanner() },
                        onSaveAsNewPlant = {
                            val bestPhoto = complete.scan.wholePlantPhotoPath
                                .ifBlank { complete.scan.topLeafPhotoPath }
                            val mappedStatus = when (complete.analysis.overallStatus) {
                                "healthy" -> PlantHealthStatus.HEALTHY
                                "watch" -> PlantHealthStatus.WATCH
                                "attention" -> PlantHealthStatus.ATTENTION
                                else -> PlantHealthStatus.UNKNOWN
                            }
                            viewModel.addPlant(
                                name = complete.analysis.identifiedSpecies,
                                species = complete.analysis.identifiedSpecies,
                                scientificName = complete.analysis.scientificName,
                                location = "Bright Window",
                                wateringIntervalDays = complete.analysis.recommendedWateringDays,
                                fertilizingIntervalDays = complete.analysis.recommendedFertilizingDays,
                                soilCheckGuidance = complete.analysis.soilCheckGuidance,
                                notes = complete.analysis.leafCondition,
                                mainPhotoPath = bestPhoto,
                                healthStatus = mappedStatus,
                                onComplete = { newId ->
                                    viewModel.resetScanner()
                                    onPlantCreatedAndOpen(newId)
                                }
                            )
                        }
                    )
                }
            } else {
                // Plant link selector
                if (plants.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Inspecting:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = linkedPlant == null,
                                        onClick = { viewModel.setLinkedPlantForScan(null) },
                                        label = { Text("New / Unidentified Plant") }
                                    )
                                }
                                items(plants, key = { it.id }) { p ->
                                    FilterChip(
                                        selected = linkedPlant?.id == p.id,
                                        onClick = { viewModel.setLinkedPlantForScan(p) },
                                        label = { Text(p.name) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 4-Stage Guided Progress Bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Guided Capture Stages (${capturedStages.size}/4)",
                                style = MaterialTheme.typography.titleSmall,
                                color = ForestGreen
                            )
                            Text(
                                text = "Step ${selectedStage.index + 1} of 4",
                                style = MaterialTheme.typography.labelSmall,
                                color = SageGreen
                            )
                        }
                        LinearProgressIndicator(
                            progress = { capturedStages.size / 4f },
                            color = ForestGreen,
                            trackColor = Mint,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ScanStage.entries) { stage ->
                                val done = capturedStages.containsKey(stage)
                                val active = selectedStage == stage
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = when {
                                        active -> ForestGreen
                                        done -> Mint
                                        else -> CreamElevated
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) ForestGreen else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clickable { viewModel.selectScanStage(stage) }
                                        .testTag("scan_stage_${stage.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (done) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = if (active) Sunlight else ForestGreen,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(5.dp))
                                        }
                                        Text(
                                            text = "${stage.index + 1}. ${stage.title}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) CreamElevated else ForestGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Active Stage Guidance + CameraX / Captured Preview Card
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Charcoal),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "STEP ${selectedStage.index + 1} — ${selectedStage.title.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Sunlight,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = selectedStage.subtitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CreamElevated
                                    )
                                }
                                if (currentCaptured != null) {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = if (currentCaptured.quality.acceptable) Mint else CoralSoft
                                    ) {
                                        Text(
                                            text = currentCaptured.quality.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (currentCaptured.quality.acceptable) ForestGreen else CoralDeep,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = selectedStage.tip,
                                style = MaterialTheme.typography.bodySmall,
                                color = Cream.copy(alpha = 0.8f)
                            )

                            Spacer(Modifier.height(14.dp))

                            // Camera Viewport or Captured Image Preview
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF151B18)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (currentCaptured != null) {
                                    AsyncImage(
                                        model = File(currentCaptured.filePath),
                                        contentDescription = "Captured ${selectedStage.title}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (hasCameraPermission && cameraAvailable) {
                                    val imageCapture = remember {
                                        ImageCapture.Builder()
                                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                            .build()
                                    }

                                    CameraXLivePreview(
                                        imageCapture = imageCapture,
                                        onCameraUnavailable = { cameraAvailable = false },
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    // Framing guide overlay
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                    )

                                    // Shutter Button overlaid at bottom center
                                    Surface(
                                        shape = CircleShape,
                                        color = CreamElevated,
                                        border = BorderStroke(3.dp, Sunlight),
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 14.dp)
                                            .size(62.dp)
                                            .testTag("camera_shutter_button")
                                            .clickable(enabled = !isCapturing) {
                                                isCapturing = true
                                                val outDir = File(context.filesDir, "plant_photos").apply { mkdirs() }
                                                val outFile = File(
                                                    outDir,
                                                    "cam_${selectedStage.name.lowercase()}_${System.currentTimeMillis()}.jpg"
                                                )
                                                val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
                                                imageCapture.takePicture(
                                                    opts,
                                                    ContextCompat.getMainExecutor(context),
                                                    object : ImageCapture.OnImageSavedCallback {
                                                        override fun onImageSaved(res: ImageCapture.OutputFileResults) {
                                                            isCapturing = false
                                                            viewModel.attachStagePhotoFromFile(
                                                                selectedStage,
                                                                outFile.absolutePath
                                                            )
                                                        }

                                                        override fun onError(exc: ImageCaptureException) {
                                                            isCapturing = false
                                                            Log.e("ScannerCamera", "Capture failed", exc)
                                                            viewModel.showMessage("Camera capture failed — try Gallery upload.")
                                                        }
                                                    }
                                                )
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (isCapturing) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(24.dp),
                                                    color = ForestGreen,
                                                    strokeWidth = 2.5.dp
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.CameraAlt,
                                                    contentDescription = "Capture photo",
                                                    tint = ForestGreen,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Permission needed or camera unavailable fallback
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = null,
                                            tint = Sunlight,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Text(
                                            text = if (!hasCameraPermission) {
                                                "Enable camera for live guided scanning, or upload from Gallery"
                                            } else {
                                                "Live camera unavailable on this device — use Gallery upload below"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CreamElevated
                                        )
                                        if (!hasCameraPermission) {
                                            Button(
                                                onClick = {
                                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                                                modifier = Modifier.testTag("grant_camera_permission_button")
                                            ) {
                                                Text("Allow Camera Access", color = Charcoal)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Quality tip when captured
                            if (currentCaptured != null && !currentCaptured.quality.acceptable) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CoralSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.WarningAmber, null, tint = CoralDeep, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = currentCaptured.quality.suggestion,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoralDeep
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                            }

                            // Action row: Gallery Upload + Retake
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Cream.copy(alpha = 0.4f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CreamElevated),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("scanner_gallery_upload_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (currentCaptured != null) "Replace Photo" else "Gallery Upload")
                                }

                                if (currentCaptured != null) {
                                    OutlinedButton(
                                        onClick = { viewModel.removeStagePhoto(selectedStage) },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, Coral),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Coral),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("scanner_retake_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Retake")
                                    }
                                }
                            }
                        }
                    }
                }

                // Error from AI Plant Doctor
                if (analysisState is ScannerAnalysisState.Error) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CoralSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = (analysisState as ScannerAnalysisState.Error).message,
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralDeep,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                // Primary Analyze CTA
                item {
                    val isAnalyzing = analysisState is ScannerAnalysisState.Analyzing
                    Button(
                        onClick = { viewModel.runPlantDoctorAnalysis() },
                        enabled = capturedStages.isNotEmpty() && !isAnalyzing,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestGreen,
                            contentColor = CreamElevated
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("analyze_plant_doctor_button")
                    ) {
                        if (isAnalyzing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = CreamElevated,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Text("Analyzing with AI Plant Doctor...", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (capturedStages.size == 4) {
                                    "Analyze All 4 Stages with AI Plant Doctor"
                                } else {
                                    "Analyze ${capturedStages.size} Captured Photo${if (capturedStages.size == 1) "" else "s"}"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tip: Capturing all 4 stages (Top Leaves, Underside, Soil, Whole Plant) gives the most thorough visual observations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun CameraXLivePreview(
    imageCapture: ImageCapture,
    onCameraUnavailable: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, imageCapture) {
        val future = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var providerRef: ProcessCameraProvider? = null
        future.addListener(
            {
                try {
                    val provider = future.get()
                    providerRef = provider
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val selector = when {
                        provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                        provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                        else -> null
                    }
                    if (selector == null) {
                        onCameraUnavailable()
                        return@addListener
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                } catch (e: Exception) {
                    Log.w("CameraXPreview", "Camera bind failed", e)
                    onCameraUnavailable()
                }
            },
            executor
        )
        onDispose {
            providerRef?.unbindAll()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlantDoctorReportCard(
    complete: ScannerAnalysisState.Complete,
    linkedPlant: PlantProfile?,
    onRetakeAll: () -> Unit,
    onSaveAsNewPlant: () -> Unit
) {
    val report = complete.analysis
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = CreamElevated),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Confidence
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI PLANT DOCTOR REPORT",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = report.identifiedSpecies,
                        style = MaterialTheme.typography.headlineSmall,
                        color = ForestGreen
                    )
                    if (report.scientificName.isNotBlank()) {
                        Text(
                            text = report.scientificName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (report.lowConfidence) CoralSoft else Mint
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${report.confidencePercent}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (report.lowConfidence) CoralDeep else ForestGreen
                        )
                        Text(
                            text = "Confidence",
                            style = MaterialTheme.typography.labelSmall,
                            color = Charcoal
                        )
                    }
                }
            }

            // Reward banner (if earned)
            if (complete.xpEarned > 0 || complete.tokensEarned > 0) {
                Surface(shape = RoundedCornerShape(14.dp), color = SunlightSoft, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = SunlightDeep, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = buildString {
                                append("Earned +${complete.xpEarned} XP & +${complete.tokensEarned} Plant Tokens")
                                if (complete.unlockedAchievementTitle != null) {
                                    append(" • Milestone: ${complete.unlockedAchievementTitle}")
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = SunlightDeep
                        )
                    }
                }
            }

            // Low-confidence retake prompt
            if (report.lowConfidence) {
                Surface(shape = RoundedCornerShape(14.dp), color = CoralSoft, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WarningAmber, null, tint = CoralDeep)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Visual confidence is below 65%. Please retake clearer photographs in soft natural daylight before acting on these observations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralDeep
                        )
                    }
                }
            }

            // Detected Visual Categories
            if (report.detectedCategories.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    report.detectedCategories.forEach { cat ->
                        val isPositive = cat.contains("Healthy", ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (isPositive) Mint else SunlightSoft
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPositive) ForestGreen else SunlightDeep,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            ReportObservationBlock("Visible Leaf Condition", report.leafCondition)
            ReportObservationBlock("Yellowing Observations", report.yellowingObservation)
            ReportObservationBlock("Visible Damage / Underside", report.visibleDamage)
            ReportObservationBlock("Surface Soil Appearance", report.soilAppearance)

            if (report.possibleSymptoms.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Possible Visual Symptoms (Non-Definitive)", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                    report.possibleSymptoms.forEach { s ->
                        Text("• $s", style = MaterialTheme.typography.bodySmall, color = Charcoal)
                    }
                }
            }

            if (report.suggestedNextSteps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Suggested Next Steps", style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                    report.suggestedNextSteps.forEach { step ->
                        Text("• $step", style = MaterialTheme.typography.bodySmall, color = Charcoal)
                    }
                }
            }

            // Mandatory scientific honesty caution banner
            Surface(shape = RoundedCornerShape(14.dp), color = Cream, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Info, null, tint = SageGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = report.cautionNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (linkedPlant == null && !report.lowConfidence) {
                    Button(
                        onClick = onSaveAsNewPlant,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("save_scanned_plant_button")
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save to Garden")
                    }
                }
                OutlinedButton(
                    onClick = onRetakeAll,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ForestGreen),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("scan_another_button")
                ) {
                    Icon(Icons.Rounded.Refresh, null, tint = ForestGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (report.lowConfidence) "Retake Photos" else "New Scan", color = ForestGreen)
                }
            }
        }
    }
}

@Composable
private fun ReportObservationBlock(label: String, value: String) {
    Surface(shape = RoundedCornerShape(14.dp), color = Cream, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = SageGreen)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.bodySmall, color = Charcoal)
        }
    }
}
