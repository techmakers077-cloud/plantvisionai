package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCameraBack
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.SproutMood
import com.example.data.UiState
import com.example.firebase.onGoogleSignInClicked
import com.example.firebase.signOutUser
import com.example.ui.components.SproutMascot
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalMuted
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
import com.example.ui.theme.SunlightDeep
import com.example.ui.theme.SunlightSoft
import com.example.viewmodel.PlantVisionViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: PlantVisionViewModel,
    onExitGuestMode: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val plantsState by viewModel.plantsState.collectAsStateWithLifecycle()
    val scansState by viewModel.scansState.collectAsStateWithLifecycle()
    val careLogsState by viewModel.careLogsState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.photoMemoriesState.collectAsStateWithLifecycle()
    val sproutMood by viewModel.sproutMood.collectAsStateWithLifecycle()
    val sproutMessage by viewModel.sproutMessage.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val plantsCount = (plantsState as? UiState.Success)?.data?.size ?: 0
    val scansCount = (scansState as? UiState.Success)?.data?.size ?: 0
    val careCount = (careLogsState as? UiState.Success)?.data?.size ?: 0
    val boothCount = ((memoriesState as? UiState.Success)?.data.orEmpty()).count { it.photoBoothCreation }

    var displayName by remember { mutableStateOf("") }
    var remindersEnabled by remember { mutableStateOf(true) }
    var weeklyReviewEnabled by remember { mutableStateOf(true) }
    var initializedFields by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var isSigningInGoogle by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        if (profile != null && !initializedFields) {
            displayName = profile.displayName
            remindersEnabled = profile.remindersEnabled
            weeklyReviewEnabled = profile.weeklyReviewEnabled
            initializedFields = true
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
                .widthIn(max = 840.dp)
                .testTag("profile_scroll_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "profile_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (viewModel.isGuestMode) "Guest Gardener" else "Botanist Profile",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ForestGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (viewModel.isGuestMode) {
                            "Exploring PlantVision AI in Guest Mode — your garden is saved locally on this device."
                        } else {
                            "Personalize your conservatory, meet Sprout, and manage care preferences."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = CharcoalMuted
                    )
                }
            }

            if (viewModel.isGuestMode) {
                item(key = "guest_upgrade_card") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = SunlightSoft),
                        border = BorderStroke(1.dp, SunlightDeep.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guest_sync_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudUpload,
                                    contentDescription = null,
                                    tint = SunlightDeep,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Guest Mode Active",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Charcoal,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "All features including the 4-stage AI Plant Doctor, Sprout, Care Planner, and Photo Booth work in Guest Mode. Sign in with Google anytime for cloud backup across devices.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Charcoal
                            )
                            Button(
                                onClick = {
                                    isSigningInGoogle = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = { isSigningInGoogle = false },
                                        onAuthError = { msg ->
                                            isSigningInGoogle = false
                                            viewModel.showMessage(msg)
                                        },
                                        scope = scope,
                                        onAuthCancelled = { isSigningInGoogle = false }
                                    )
                                },
                                enabled = !isSigningInGoogle,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ForestGreen,
                                    contentColor = CreamElevated
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_google_sign_in_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isSigningInGoogle) "Signing in..." else "Sign in with Google",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // 1. Account & Real Garden Stats Card
            item(key = "account_card") {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = CreamElevated),
                    border = BorderStroke(1.dp, Mint),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = ForestGreen,
                                modifier = Modifier.size(62.dp)
                            ) {
                                if (!profile?.photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = profile?.photoUrl,
                                        contentDescription = "Profile avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        val initial = (profile?.displayName ?: "P").firstOrNull()?.uppercase() ?: "P"
                                        Text(
                                            text = initial,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = CreamElevated,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.displayName ?: "Plant Keeper",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ForestGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = profile?.email?.ifBlank { "Google Account Synced" } ?: "Google Account Synced",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CharcoalMuted
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${profile?.xpBalance ?: 0L} XP  •  ${profile?.tokenBalance ?: 0L} Plant Tokens",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SageGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(color = Mint)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GardenStatPill(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.Eco,
                                value = "$plantsCount",
                                label = "Plants"
                            )
                            GardenStatPill(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.CameraAlt,
                                value = "$scansCount",
                                label = "Scans"
                            )
                            GardenStatPill(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.WaterDrop,
                                value = "$careCount",
                                label = "Care Logs"
                            )
                            GardenStatPill(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.PhotoCameraBack,
                                value = "$boothCount",
                                label = "Keepsakes"
                            )
                        }
                    }
                }
            }

            // 2. Interactive Sprout Character Mood Studio (All 8 States Live)
            item(key = "sprout_studio") {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MintSoft),
                    border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_sprout_studio")
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Meet Sprout",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ForestGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap any mood to preview Sprout's 8 animated reactions",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CharcoalMuted
                                )
                            }
                        }

                        SproutMascot(
                            mood = sproutMood,
                            size = 152.dp,
                            onTap = { viewModel.onSproutTapped() }
                        )

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CreamElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "\"$sproutMessage\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Charcoal,
                                modifier = Modifier.padding(14.dp)
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SproutMood.entries.forEach { mood ->
                                val selected = sproutMood == mood
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        viewModel.setSproutReaction(
                                            mood = mood,
                                            message = defaultMoodLine(mood),
                                            persist = true
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = mood.label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ForestGreen,
                                        selectedLabelColor = CreamElevated,
                                        containerColor = CreamElevated,
                                        labelColor = Charcoal
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .testTag("sprout_mood_${mood.code}")
                                )
                            }
                        }
                    }
                }
            }

            // 3. Editable Preferences
            item(key = "preferences_card") {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = CreamElevated),
                    border = BorderStroke(1.dp, Mint),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Care Preferences",
                                style = MaterialTheme.typography.titleMedium,
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_display_name_input")
                        )

                        PreferenceToggleRow(
                            title = "Soil-Check Care Reminders",
                            subtitle = "Highlight plants due for a finger-test soil check on your Dashboard",
                            checked = remindersEnabled,
                            onCheckedChange = { remindersEnabled = it },
                            tag = "toggle_reminders"
                        )

                        PreferenceToggleRow(
                            title = "Weekly Plant Review Prompts",
                            subtitle = "Encourage mindful weekly leaf & growth reviews (+40 XP)",
                            checked = weeklyReviewEnabled,
                            onCheckedChange = { weeklyReviewEnabled = it },
                            tag = "toggle_weekly_review"
                        )

                        Button(
                            onClick = {
                                viewModel.savePreferences(
                                    displayName = displayName.trim().ifBlank { profile?.displayName ?: "Plant Keeper" },
                                    remindersEnabled = remindersEnabled,
                                    weeklyReviewEnabled = weeklyReviewEnabled
                                )
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForestGreen,
                                contentColor = CreamElevated
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("save_preferences_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isSaving) "Saving..." else "Save Preferences")
                        }
                    }
                }
            }

            // 4. Honest AI & Architecture Note
            item(key = "botanical_honesty_note") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = EarthSoft.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, Earth.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = ForestGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "PlantVision AI — Honest Care Philosophy",
                                style = MaterialTheme.typography.titleSmall,
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "PlantVision AI runs natively on Android with CameraX, Cloud Firestore sync, and multimodal AI visual inspection. Cameras observe visible leaf and surface cues only — they cannot measure actual soil moisture, nutrients, pH, or hidden root health. Always confirm soil moisture by hand before watering.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Charcoal
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Spa,
                                contentDescription = null,
                                tint = SageGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "PlantVision AI • Grow smarter. Care deeper.",
                                style = MaterialTheme.typography.labelSmall,
                                color = ForestGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 5. Sign Out / Exit Guest Mode
            item(key = "sign_out_section") {
                OutlinedButton(
                    onClick = { showSignOutDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Coral),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("profile_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (viewModel.isGuestMode) "Exit Guest Mode" else "Sign Out of PlantVision AI",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = {
                Text(
                    text = if (viewModel.isGuestMode) "Return to Welcome Screen?" else "Sign Out?",
                    fontWeight = FontWeight.Bold,
                    color = ForestGreen
                )
            },
            text = {
                Text(
                    text = if (viewModel.isGuestMode) {
                        "Your local guest garden will stay saved on this device if you continue as guest again, or you can sign in with Google."
                    } else {
                        "Your plants, scan history, XP, and Plant Tokens remain safely synced in your account whenever you sign back in."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        if (viewModel.isGuestMode) {
                            onExitGuestMode()
                        } else {
                            signOutUser(credentialManager = credentialManager, scope = scope)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralDeep, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) {
                    Text(if (viewModel.isGuestMode) "Exit Guest" else "Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Stay")
                }
            }
        )
    }
}

@Composable
private fun GardenStatPill(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MintSoft.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = ForestGreen,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = ForestGreen,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CharcoalMuted
            )
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = Charcoal,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CharcoalMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CreamElevated,
                checkedTrackColor = ForestGreen
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

private fun defaultMoodLine(mood: SproutMood): String = when (mood) {
    SproutMood.IDLE -> "Breathing in calm morning sunlight across your botanical shelf."
    SproutMood.HAPPY -> "Your leafy companions look so cared for today!"
    SproutMood.CURIOUS -> "Ooh, what's under that leaf? Let's inspect closely together!"
    SproutMood.THINKING -> "Studying leaf posture, veins, and soil texture carefully..."
    SproutMood.CELEBRATING -> "Woohoo! New growth, fresh scan, and thriving roots deserve a dance!"
    SproutMood.CONCERNED -> "Hmm, let's check the soil by hand and look for any hidden spots."
    SproutMood.SLEEPING -> "Shhh... resting gently while your plants recharge overnight."
    SproutMood.ENCOURAGING -> "You've got this! Small, steady care habits grow lush indoor jungles."
}
