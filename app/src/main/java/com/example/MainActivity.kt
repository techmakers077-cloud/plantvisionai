package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.PlantDoctorService
import com.example.data.LocalGuestRepository
import com.example.data.PlantProfile
import com.example.data.PlantVisionDataSource
import com.example.data.PlantVisionRepository
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GardenScreen
import com.example.ui.screens.MemoriesAndPhotoBoothScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalMuted
import com.example.ui.theme.Cream
import com.example.ui.theme.CreamElevated
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.Mint
import com.example.ui.theme.MintSoft
import com.example.ui.theme.PlantVisionTheme
import com.example.viewmodel.PlantVisionViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Initialize Firebase App Check BEFORE setContent, ViewModels, or any Firebase call
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            PlantVisionTheme {
                PlantVisionRoot()
            }
        }
    }
}

private enum class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    SCAN("scan", "Scan", Icons.Rounded.CameraAlt, Icons.Outlined.CameraAlt, "nav_scan"),
    GARDEN("garden", "Garden", Icons.Rounded.Eco, Icons.Outlined.Eco, "nav_garden"),
    MEMORIES("memories", "Memories", Icons.Rounded.PhotoLibrary, Icons.Outlined.PhotoLibrary, "nav_memories"),
    REWARDS("rewards", "Rewards", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_rewards"),
    PROFILE("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

@Composable
private fun PlantVisionRoot() {
    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            isGuestMode = false
        }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                PlantVisionShell(
                    sessionKey = user.uid,
                    userId = user.uid,
                    initialDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Plant Keeper",
                    initialEmail = user.email.orEmpty(),
                    initialPhotoUrl = user.photoUrl?.toString(),
                    isGuestMode = false,
                    onExitGuestMode = {}
                )
            }
        }
        isGuestMode -> {
            key("guest_local") {
                PlantVisionShell(
                    sessionKey = "guest_local",
                    userId = "guest_local",
                    initialDisplayName = "Guest Gardener",
                    initialEmail = "Guest Mode • Saved on device",
                    initialPhotoUrl = null,
                    isGuestMode = true,
                    onExitGuestMode = { isGuestMode = false }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = { isGuestMode = false },
                onContinueAsGuest = { isGuestMode = true }
            )
        }
    }
}

@Composable
private fun PlantVisionShell(
    sessionKey: String,
    userId: String,
    initialDisplayName: String,
    initialEmail: String,
    initialPhotoUrl: String?,
    isGuestMode: Boolean,
    onExitGuestMode: () -> Unit
) {
    val viewModel: PlantVisionViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as Application
                val repository: PlantVisionDataSource = if (isGuestMode) {
                    LocalGuestRepository(app)
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    PlantVisionRepository(db = db, auth = Firebase.auth)
                }
                val plantDoctor = PlantDoctorService()
                PlantVisionViewModel(
                    repository = repository,
                    plantDoctor = plantDoctor,
                    currentUserId = userId,
                    initialDisplayName = initialDisplayName,
                    initialEmail = initialEmail,
                    initialPhotoUrl = initialPhotoUrl,
                    isGuestMode = isGuestMode
                )
            }
        }
    )

    var activeDestination by rememberSaveable { mutableStateOf(AppDestination.HOME) }
    var selectedGardenPlantId by rememberSaveable { mutableStateOf<String?>(null) }
    var openAddPlantOnGarden by rememberSaveable { mutableStateOf(false) }
    var openPhotoBoothOnMemories by rememberSaveable { mutableStateOf(false) }
    var boothPreselectedPlant by remember { mutableStateOf<PlantProfile?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
            viewModel.clearSnackbar()
        }
    }

    // Back press on secondary tabs returns smoothly to Home
    BackHandler(enabled = activeDestination != AppDestination.HOME) {
        activeDestination = AppDestination.HOME
    }

    val navigateToDestination: (AppDestination) -> Unit = { dest ->
        if (dest == AppDestination.SCAN && activeDestination != AppDestination.SCAN) {
            viewModel.startScanningForPlant(null)
        }
        if (dest != AppDestination.GARDEN) {
            selectedGardenPlantId = null
        }
        activeDestination = dest
    }

    val navigateToScanForPlant: (PlantProfile?) -> Unit = { plant ->
        viewModel.startScanningForPlant(plant)
        activeDestination = AppDestination.SCAN
    }

    val navigateToGardenPlant: (String) -> Unit = { plantId ->
        selectedGardenPlantId = plantId
        activeDestination = AppDestination.GARDEN
    }

    val navigateToPhotoBooth: (PlantProfile?) -> Unit = { plant ->
        boothPreselectedPlant = plant
        openPhotoBoothOnMemories = true
        activeDestination = AppDestination.MEMORIES
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
    ) {
        val useNavigationRail = maxWidth >= 680.dp

        if (useNavigationRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = CreamElevated,
                    contentColor = ForestGreen,
                    header = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .statusBarsPadding()
                                .padding(vertical = 12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = ForestGreen,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Spa,
                                        contentDescription = "PlantVision AI",
                                        tint = Mint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "PlantVision",
                                style = MaterialTheme.typography.labelSmall,
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    AppDestination.entries.forEach { dest ->
                        val selected = activeDestination == dest
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToDestination(dest) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = {
                                Text(
                                    text = dest.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ForestGreen,
                                selectedTextColor = ForestGreen,
                                indicatorColor = MintSoft,
                                unselectedIconColor = CharcoalMuted,
                                unselectedTextColor = CharcoalMuted
                            ),
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }

                Scaffold(
                    containerColor = Cream,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = ForestGreen,
                                contentColor = CreamElevated,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    PlantVisionScreenContent(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        activeDestination = activeDestination,
                        viewModel = viewModel,
                        selectedGardenPlantId = selectedGardenPlantId,
                        openAddPlantOnGarden = openAddPlantOnGarden,
                        openPhotoBoothOnMemories = openPhotoBoothOnMemories,
                        boothPreselectedPlant = boothPreselectedPlant,
                        onSelectGardenPlant = { selectedGardenPlantId = it },
                        onAddPlantConsumed = { openAddPlantOnGarden = false },
                        onMemoriesArgsConsumed = { openPhotoBoothOnMemories = false },
                        onNavigateToScan = navigateToScanForPlant,
                        onNavigateToGarden = { activeDestination = AppDestination.GARDEN },
                        onOpenPlantDetail = navigateToGardenPlant,
                        onNavigateToMemories = { openBooth ->
                            boothPreselectedPlant = null
                            openPhotoBoothOnMemories = openBooth
                            activeDestination = AppDestination.MEMORIES
                        },
                        onOpenPhotoBoothForPlant = navigateToPhotoBooth,
                        onNavigateToRewards = { activeDestination = AppDestination.REWARDS },
                        onNavigateToProfile = { activeDestination = AppDestination.PROFILE },
                        onOpenAddPlant = {
                            selectedGardenPlantId = null
                            openAddPlantOnGarden = true
                            activeDestination = AppDestination.GARDEN
                        },
                        onExitGuestMode = onExitGuestMode
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = Cream,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = ForestGreen,
                            contentColor = CreamElevated,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = CreamElevated,
                        tonalElevation = 3.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = activeDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToDestination(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                alwaysShowLabel = true,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ForestGreen,
                                    selectedTextColor = ForestGreen,
                                    indicatorColor = MintSoft,
                                    unselectedIconColor = CharcoalMuted,
                                    unselectedTextColor = CharcoalMuted
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                PlantVisionScreenContent(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    activeDestination = activeDestination,
                    viewModel = viewModel,
                    selectedGardenPlantId = selectedGardenPlantId,
                    openAddPlantOnGarden = openAddPlantOnGarden,
                    openPhotoBoothOnMemories = openPhotoBoothOnMemories,
                    boothPreselectedPlant = boothPreselectedPlant,
                    onSelectGardenPlant = { selectedGardenPlantId = it },
                    onAddPlantConsumed = { openAddPlantOnGarden = false },
                    onMemoriesArgsConsumed = { openPhotoBoothOnMemories = false },
                    onNavigateToScan = navigateToScanForPlant,
                    onNavigateToGarden = { activeDestination = AppDestination.GARDEN },
                    onOpenPlantDetail = navigateToGardenPlant,
                    onNavigateToMemories = { openBooth ->
                        boothPreselectedPlant = null
                        openPhotoBoothOnMemories = openBooth
                        activeDestination = AppDestination.MEMORIES
                    },
                    onOpenPhotoBoothForPlant = navigateToPhotoBooth,
                    onNavigateToRewards = { activeDestination = AppDestination.REWARDS },
                    onNavigateToProfile = { activeDestination = AppDestination.PROFILE },
                    onOpenAddPlant = {
                        selectedGardenPlantId = null
                        openAddPlantOnGarden = true
                        activeDestination = AppDestination.GARDEN
                    },
                    onExitGuestMode = onExitGuestMode
                )
            }
        }
    }
}

@Composable
private fun PlantVisionScreenContent(
    modifier: Modifier,
    activeDestination: AppDestination,
    viewModel: PlantVisionViewModel,
    selectedGardenPlantId: String?,
    openAddPlantOnGarden: Boolean,
    openPhotoBoothOnMemories: Boolean,
    boothPreselectedPlant: PlantProfile?,
    onSelectGardenPlant: (String?) -> Unit,
    onAddPlantConsumed: () -> Unit,
    onMemoriesArgsConsumed: () -> Unit,
    onNavigateToScan: (PlantProfile?) -> Unit,
    onNavigateToGarden: () -> Unit,
    onOpenPlantDetail: (String) -> Unit,
    onNavigateToMemories: (Boolean) -> Unit,
    onOpenPhotoBoothForPlant: (PlantProfile) -> Unit,
    onNavigateToRewards: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onOpenAddPlant: () -> Unit,
    onExitGuestMode: () -> Unit
) {
    Box(modifier = modifier) {
        when (activeDestination) {
            AppDestination.HOME -> DashboardScreen(
                viewModel = viewModel,
                onNavigateToScan = onNavigateToScan,
                onNavigateToGarden = onNavigateToGarden,
                onOpenPlantDetail = onOpenPlantDetail,
                onNavigateToMemories = onNavigateToMemories,
                onNavigateToRewards = onNavigateToRewards,
                onNavigateToProfile = onNavigateToProfile,
                onOpenAddPlant = onOpenAddPlant
            )

            AppDestination.SCAN -> ScannerScreen(
                viewModel = viewModel,
                onPlantCreatedAndOpen = onOpenPlantDetail
            )

            AppDestination.GARDEN -> GardenScreen(
                viewModel = viewModel,
                selectedPlantId = selectedGardenPlantId,
                onSelectPlant = onSelectGardenPlant,
                onScanPlant = onNavigateToScan,
                onOpenPhotoBoothForPlant = onOpenPhotoBoothForPlant,
                showAddDialogInitially = openAddPlantOnGarden,
                onAddDialogConsumed = onAddPlantConsumed
            )

            AppDestination.MEMORIES -> MemoriesAndPhotoBoothScreen(
                viewModel = viewModel,
                openPhotoBoothInitially = openPhotoBoothOnMemories,
                preselectedPlantForBooth = boothPreselectedPlant,
                onInitialArgsConsumed = onMemoriesArgsConsumed,
                onNavigateToScan = { onNavigateToScan(null) },
                onNavigateToGarden = onNavigateToGarden
            )

            AppDestination.REWARDS -> RewardsScreen(
                viewModel = viewModel,
                onOpenPhotoBooth = { onNavigateToMemories(true) }
            )

            AppDestination.PROFILE -> ProfileScreen(
                viewModel = viewModel,
                onExitGuestMode = onExitGuestMode
            )
        }
    }
}
