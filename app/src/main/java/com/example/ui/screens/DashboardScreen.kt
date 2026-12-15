package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoCameraBack
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.CareTaskItem
import com.example.data.CareType
import com.example.data.PhotoMemory
import com.example.data.PlantHealthStatus
import com.example.data.PlantProfile
import com.example.data.PlantScan
import com.example.data.SproutMood
import com.example.data.UiState
import com.example.data.UserAchievement
import com.example.data.UserProfile
import com.example.data.XpMilestones
import com.example.ui.components.EvolvingGardenBackdrop
import com.example.ui.components.SproutMascot
import com.example.ui.theme.Charcoal
import com.example.ui.theme.Coral
import com.example.ui.theme.CoralDeep
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.Cream
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.Earth
import com.example.ui.theme.EarthSoft
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.Mint
import com.example.ui.theme.MintSoft
import com.example.ui.theme.SageGreen
import com.example.ui.theme.Sunlight
import com.example.ui.theme.SunlightDeep
import com.example.ui.theme.SunlightSoft
import com.example.viewmodel.PlantVisionViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: PlantVisionViewModel,
    onNavigateToScan: (PlantProfile?) -> Unit,
    onNavigateToGarden: () -> Unit,
    onOpenPlantDetail: (String) -> Unit,
    onNavigateToMemories: (Boolean) -> Unit,
    onNavigateToRewards: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onOpenAddPlant: () -> Unit
) {
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val plantsState by viewModel.plantsState.collectAsStateWithLifecycle()
    val scansState by viewModel.scansState.collectAsStateWithLifecycle()
    val achievementsState by viewModel.achievementsState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.photoMemoriesState.collectAsStateWithLifecycle()
    val todayTasks by viewModel.todayCareTasks.collectAsStateWithLifecycle()
    val sproutMood by viewModel.sproutMood.collectAsStateWithLifecycle()
    val sproutMessage by viewModel.sproutMessage.collectAsStateWithLifecycle()
    val notificationsCount by viewModel.notificationsCount.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val plants = (plantsState as? UiState.Success)?.data.orEmpty()
    val scans = (scansState as? UiState.Success)?.data.orEmpty()
    val achievements = (achievementsState as? UiState.Success)?.data.orEmpty()
    val memories = (memoriesState as? UiState.Success)?.data.orEmpty()

    var showNotificationsSheet by remember { mutableStateOf(false) }
    var careTaskToComplete by remember { mutableStateOf<CareTaskItem?>(null) }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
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
                .widthIn(max = 900.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. DASHBOARD HEADER
            item {
                DashboardHeader(
                    greeting = greeting,
                    displayName = profile?.displayName?.substringBefore(" ") ?: "Keeper",
                    xpBalance = profile?.xpBalance ?: 0L,
                    tokenBalance = profile?.tokenBalance ?: 0L,
                    notificationsCount = notificationsCount,
                    onProfileClick = onNavigateToProfile,
                    onRewardsClick = onNavigateToRewards,
                    onNotificationsClick = { showNotificationsSheet = true }
                )
            }

            // Error banner if Firestore stream reports an issue
            if (profileState is UiState.Error) {
                item {
                    Surface(
                        color = CoralSoft,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = (profileState as UiState.Error).message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralDeep,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // 2. MAIN HERO: EVOLVING GARDEN + LARGE ANIMATED SPROUT + SCAN CTA
            item {
                DashboardHeroCard(
                    mood = sproutMood,
                    message = sproutMessage,
                    xpBalance = profile?.xpBalance ?: 0L,
                    plantCount = plants.size,
                    careActions = profile?.totalCareActions ?: 0L,
                    onSproutTap = { viewModel.onSproutTapped() },
                    onScanPlant = { onNavigateToScan(null) },
                    onAddPlant = onOpenAddPlant
                )
            }

            // 3. TODAY'S CARE TASKS
            item {
                SectionHeaderRow(
                    title = "Today's Care Tasks",
                    actionLabel = if (plants.isNotEmpty()) "Care Planner" else null,
                    onActionClick = onNavigateToGarden
                )
                Spacer(Modifier.height(10.dp))
                if (todayTasks.isEmpty()) {
                    SoftEmptyCard(
                        icon = Icons.Rounded.Spa,
                        title = if (plants.isEmpty()) "No care reminders yet" else "All soil checks are up to date",
                        body = if (plants.isEmpty()) {
                            "Add or scan a plant so Sprout can build a mindful soil-check rhythm for your garden."
                        } else {
                            "Your garden looks calm today. Remember to feel soil moisture by hand before watering."
                        },
                        actionText = if (plants.isEmpty()) "Add First Plant" else null,
                        onAction = if (plants.isEmpty()) onOpenAddPlant else null
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        todayTasks.take(3).forEach { task ->
                            CareTaskCard(
                                task = task,
                                onCompleteClick = { careTaskToComplete = task },
                                onCardClick = { onOpenPlantDetail(task.plant.id) }
                            )
                        }
                    }
                }
            }

            // 4. MY PLANTS
            item {
                SectionHeaderRow(
                    title = "My Plants (${plants.size})",
                    actionLabel = "View Garden",
                    onActionClick = onNavigateToGarden
                )
                Spacer(Modifier.height(10.dp))
                if (plants.isEmpty()) {
                    SoftEmptyCard(
                        icon = Icons.Rounded.LocalFlorist,
                        title = "Your digital conservatory is ready",
                        body = "Start by scanning a real plant with the AI Plant Doctor or adding a plant profile manually.",
                        actionText = "Scan or Add Plant",
                        onAction = onOpenAddPlant
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(plants.take(8), key = { it.id }) { plant ->
                            DashboardPlantCard(
                                plant = plant,
                                onClick = { onOpenPlantDetail(plant.id) }
                            )
                        }
                    }
                }
            }

            // 5. XP PROGRESS (NO PLAYER LEVELS) + PLANT TOKEN WALLET
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    XpProgressSummaryCard(
                        xpBalance = profile?.xpBalance ?: 0L,
                        onClick = onNavigateToRewards,
                        modifier = Modifier.weight(1f)
                    )
                    TokenWalletSummaryCard(
                        tokenBalance = profile?.tokenBalance ?: 0L,
                        onOpenPhotoBooth = { onNavigateToMemories(true) },
                        onOpenWallet = onNavigateToRewards,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 6. RECENT PLANT SCANS
            item {
                SectionHeaderRow(
                    title = "Recent Plant Scans",
                    actionLabel = "New Scan",
                    onActionClick = { onNavigateToScan(null) }
                )
                Spacer(Modifier.height(10.dp))
                if (scans.isEmpty()) {
                    SoftEmptyCard(
                        icon = Icons.Rounded.CameraAlt,
                        title = "No AI Plant Doctor reports yet",
                        body = "Capture top leaves, undersides, soil surface, and whole plant for a clear visual checkup.",
                        actionText = "Start Guided Scan",
                        onAction = { onNavigateToScan(null) }
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        scans.take(3).forEach { scan ->
                            RecentScanMiniCard(
                                scan = scan,
                                onClick = {
                                    if (scan.plantId.isNotBlank()) {
                                        onOpenPlantDetail(scan.plantId)
                                    } else {
                                        onNavigateToScan(null)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // 7. RECENT ACHIEVEMENTS
            item {
                SectionHeaderRow(
                    title = "Recent Achievements",
                    actionLabel = "All Milestones",
                    onActionClick = onNavigateToRewards
                )
                Spacer(Modifier.height(10.dp))
                if (achievements.isEmpty()) {
                    SoftEmptyCard(
                        icon = Icons.Rounded.EmojiEvents,
                        title = "First milestone waiting",
                        body = "Add a plant, complete a guided scan, or log mindful care to unlock botanical milestones and bonus Plant Tokens."
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(achievements.take(5), key = { it.id }) { ach ->
                            AchievementPillCard(achievement = ach, onClick = onNavigateToRewards)
                        }
                    }
                }
            }

            // 8. PLANT MEMORIES & CINEMATIC PHOTO BOOTH PREVIEW
            item {
                SectionHeaderRow(
                    title = "Plant Memories",
                    actionLabel = "Photo Booth",
                    onActionClick = { onNavigateToMemories(true) }
                )
                Spacer(Modifier.height(10.dp))
                if (memories.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Charcoal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToMemories(true) }
                            .testTag("dashboard_photobooth_promo")
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Sunlight.copy(alpha = 0.2f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoCameraBack,
                                        contentDescription = null,
                                        tint = Sunlight
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cinematic Photo Booth",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreamElevated
                                )
                                Text(
                                    text = "Frame your real plants in 6 editorial & 35mm studio styles • 100 Tokens",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Cream.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(memories.take(6), key = { it.id }) { mem ->
                            MemoryPreviewTile(
                                memory = mem,
                                onClick = { onNavigateToMemories(false) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Notifications bottom sheet
    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = CreamElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Garden Notifications",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ForestGreen
                )
                if (todayTasks.isEmpty() && scans.none { it.overallStatus == "attention" }) {
                    Text(
                        text = "Everything in your conservatory is calm and cared for right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    todayTasks.forEach { task ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MintSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.WaterDrop, null, tint = ForestGreen)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(task.headline, style = MaterialTheme.typography.titleSmall, color = ForestGreen)
                                    Text(task.soilCheckPrompt, style = MaterialTheme.typography.bodySmall, color = Charcoal)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Mindful soil-checked care completion dialog
    careTaskToComplete?.let { task ->
        QuickCareLogDialog(
            task = task,
            onDismiss = { careTaskToComplete = null },
            onConfirm = { careType, soilObs, notes ->
                viewModel.logCareActivity(
                    plant = task.plant,
                    careType = careType,
                    soilObservation = soilObs,
                    notes = notes
                )
                careTaskToComplete = null
            }
        )
    }
}

@Composable
private fun DashboardHeader(
    greeting: String,
    displayName: String,
    xpBalance: Long,
    tokenBalance: Long,
    notificationsCount: Int,
    onProfileClick: () -> Unit,
    onRewardsClick: () -> Unit,
    onNotificationsClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onProfileClick)
                    .testTag("dashboard_greeting_profile")
            ) {
                Text(
                    text = "$greeting,",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ForestGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // XP Pill
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Mint,
                    modifier = Modifier
                        .clickable(onClick = onRewardsClick)
                        .testTag("header_xp_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "XP balance",
                            tint = ForestGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "$xpBalance XP",
                            style = MaterialTheme.typography.labelMedium,
                            color = ForestGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Plant Token Pill
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = SunlightSoft,
                    border = BorderStroke(1.dp, Sunlight.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .clickable(onClick = onRewardsClick)
                        .testTag("header_token_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Toll,
                            contentDescription = "Plant Tokens",
                            tint = SunlightDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "$tokenBalance",
                            style = MaterialTheme.typography.labelMedium,
                            color = SunlightDeep,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("header_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (notificationsCount > 0) {
                                Badge(containerColor = Coral) {
                                    Text(notificationsCount.toString(), color = Color.White)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = "Notifications",
                            tint = ForestGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeroCard(
    mood: SproutMood,
    message: String,
    xpBalance: Long,
    plantCount: Int,
    careActions: Long,
    onSproutTap: () -> Unit,
    onScanPlant: () -> Unit,
    onAddPlant: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = CreamElevated),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            EvolvingGardenBackdrop(
                xpBalance = xpBalance,
                plantCount = plantCount,
                careActions = careActions,
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = ForestGreen.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "SPROUT • ${mood.label.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = message,
                            style = MaterialTheme.typography.titleMedium,
                            color = ForestGreen
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tap Sprout for a gentle botanical tip",
                            style = MaterialTheme.typography.labelSmall,
                            color = Charcoal.copy(alpha = 0.7f)
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    SproutMascot(
                        mood = mood,
                        size = 132.dp,
                        onTap = onSproutTap
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onScanPlant,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForestGreen,
                            contentColor = CreamElevated
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("hero_scan_plant_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Scan Plant", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onAddPlant,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, ForestGreen),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CreamElevated.copy(alpha = 0.85f),
                            contentColor = ForestGreen
                        ),
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("hero_add_plant_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun CareTaskCard(
    task: CareTaskItem,
    onCompleteClick: () -> Unit,
    onCardClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CreamElevated,
        tonalElevation = 1.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (task.overdue) Sunlight.copy(alpha = 0.7f) else Mint
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (task.overdue) SunlightSoft else MintSoft,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = if (task.overdue) SunlightDeep else ForestGreen
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.headline,
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreen
                )
                Text(
                    text = task.soilCheckPrompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = task.dueUrgency,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (task.overdue) SunlightDeep else SageGreen
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onCompleteClick,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("complete_care_task_${task.plant.id}")
            ) {
                Text("Log", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun DashboardPlantCard(
    plant: PlantProfile,
    onClick: () -> Unit
) {
    val status = PlantHealthStatus.fromCode(plant.healthStatus)
    val statusBg = when (status) {
        PlantHealthStatus.HEALTHY -> Mint
        PlantHealthStatus.WATCH -> SunlightSoft
        PlantHealthStatus.ATTENTION -> CoralSoft
        PlantHealthStatus.UNKNOWN -> EarthSoft
    }
    val statusFg = when (status) {
        PlantHealthStatus.HEALTHY -> ForestGreen
        PlantHealthStatus.WATCH -> SunlightDeep
        PlantHealthStatus.ATTENTION -> CoralDeep
        PlantHealthStatus.UNKNOWN -> Charcoal
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CreamElevated),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .width(168.dp)
            .clickable(onClick = onClick)
            .testTag("dashboard_plant_card_${plant.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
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
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = null,
                        tint = SageGreen,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = statusBg.copy(alpha = 0.94f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = plant.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = plant.species,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun XpProgressSummaryCard(
    xpBalance: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nextMilestone = XpMilestones.all.firstOrNull { xpBalance < it.targetXp }
        ?: XpMilestones.all.last()
    val progress = (xpBalance.toFloat() / nextMilestone.targetXp.toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MintSoft,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("dashboard_xp_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = ForestGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Cumulative XP", style = MaterialTheme.typography.labelMedium, color = ForestGreen)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "$xpBalance XP",
                style = MaterialTheme.typography.headlineSmall,
                color = ForestGreen
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = ForestGreen,
                trackColor = Mint,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Next: ${nextMilestone.title} (${nextMilestone.targetXp} XP)",
                style = MaterialTheme.typography.labelSmall,
                color = Charcoal.copy(alpha = 0.78f),
                maxLines = 2
            )
        }
    }
}

@Composable
private fun TokenWalletSummaryCard(
    tokenBalance: Long,
    onOpenPhotoBooth: () -> Unit,
    onOpenWallet: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SunlightSoft,
        modifier = modifier
            .clickable(onClick = onOpenWallet)
            .testTag("dashboard_wallet_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Toll, null, tint = SunlightDeep, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Plant Tokens", style = MaterialTheme.typography.labelMedium, color = SunlightDeep)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "$tokenBalance",
                style = MaterialTheme.typography.headlineSmall,
                color = Charcoal
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (tokenBalance >= 100L) "Ready for Photo Booth!" else "${100L - tokenBalance} more for Photo Booth",
                style = MaterialTheme.typography.labelSmall,
                color = SunlightDeep
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Open Studio ->",
                style = MaterialTheme.typography.labelSmall,
                color = ForestGreen,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onOpenPhotoBooth)
            )
        }
    }
}

@Composable
private fun RecentScanMiniCard(
    scan: PlantScan,
    onClick: () -> Unit
) {
    val dateStr = remember(scan.createdAt) {
        val d = scan.createdAt?.toDate() ?: Date()
        SimpleDateFormat("MMM d • h:mm a", Locale.US).format(d)
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CreamElevated,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (scan.lowConfidence) CoralSoft else Mint,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = null,
                        tint = if (scan.lowConfidence) CoralDeep else ForestGreen
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = scan.plantName.ifBlank { scan.identifiedSpecies },
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreen
                )
                Text(
                    text = "${scan.identifiedSpecies} • ${scan.confidencePercent}% visual match",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = dateStr,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AchievementPillCard(
    achievement: UserAchievement,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CreamElevated,
        border = BorderStroke(1.dp, Earth.copy(alpha = 0.5f)),
        modifier = Modifier
            .width(210.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = SunlightSoft,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = SunlightDeep, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = achievement.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "+${achievement.xpBonus} XP • +${achievement.tokenBonus} Tokens",
                    style = MaterialTheme.typography.labelSmall,
                    color = SageGreen
                )
            }
        }
    }
}

@Composable
private fun MemoryPreviewTile(
    memory: PhotoMemory,
    onClick: () -> Unit
) {
    val pathToShow = if (memory.editedPhotoPath.isNotBlank() && File(memory.editedPhotoPath).exists()) {
        memory.editedPhotoPath
    } else {
        memory.originalPhotoPath
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Charcoal),
        modifier = Modifier
            .width(136.dp)
            .height(164.dp)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (pathToShow.isNotBlank() && File(pathToShow).exists()) {
                AsyncImage(
                    model = File(pathToShow),
                    contentDescription = memory.plantName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Surface(
                color = Charcoal.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(
                        text = memory.plantName,
                        style = MaterialTheme.typography.labelMedium,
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
fun SectionHeaderRow(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = ForestGreen
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = SageGreen
                )
            }
        }
    }
}

@Composable
fun SoftEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CreamElevated,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintSoft,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = ForestGreen, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = ForestGreen)
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionText != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ForestGreen)
                ) {
                    Text(actionText, color = ForestGreen)
                }
            }
        }
    }
}

@Composable
private fun QuickCareLogDialog(
    task: CareTaskItem,
    onDismiss: () -> Unit,
    onConfirm: (CareType, String, String) -> Unit
) {
    var selectedType by remember { mutableStateOf(task.careType) }
    var soilObservation by remember { mutableStateOf("Top 2 inches felt dry") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamElevated,
        title = {
            Text(
                text = "Log Care • ${task.plant.name}",
                style = MaterialTheme.typography.titleLarge,
                color = ForestGreen
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = MintSoft) {
                    Text(
                        text = "Soil Check First: ${task.soilCheckPrompt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ForestGreen,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(CareType.WATER, CareType.SOIL_CHECK, CareType.FERTILIZE).forEach { type ->
                        val active = selectedType == type
                        Surface(
                            shape = RoundedCornerShape(12.dp),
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
                    value = soilObservation,
                    onValueChange = { soilObservation = it.take(180) },
                    label = { Text("What did the soil feel like?") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(350) },
                    label = { Text("Optional care notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedType, soilObservation, notes) },
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                modifier = Modifier.testTag("confirm_quick_care_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save (+${selectedType.xpReward} XP)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
