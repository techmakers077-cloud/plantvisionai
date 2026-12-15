package com.example.data

import android.content.Context
import android.util.Log
import com.example.ai.PlantDoctorAnalysis
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val GUEST_TAG = "LocalGuestRepo"
private const val GUEST_UID = "guest_local"
private const val GUEST_STATE_FILE = "plantvision_guest_state.json"

/**
 * Fully functional on-device Guest Mode repository.
 * Persists guest plants, scans, care logs, XP, Plant Tokens, achievements, and photo memories
 * in app-private local storage without making unauthenticated Firestore calls.
 */
class LocalGuestRepository(context: Context) : PlantVisionDataSource {

    private val stateFile = File(context.applicationContext.filesDir, GUEST_STATE_FILE)
    private val mutex = Mutex()

    private val _profile = MutableStateFlow<UserProfile?>(null)
    private val _plants = MutableStateFlow<List<PlantProfile>>(emptyList())
    private val _scans = MutableStateFlow<List<PlantScan>>(emptyList())
    private val _careLogs = MutableStateFlow<List<CareLog>>(emptyList())
    private val _xpTransactions = MutableStateFlow<List<XpTransaction>>(emptyList())
    private val _tokenTransactions = MutableStateFlow<List<TokenTransaction>>(emptyList())
    private val _achievements = MutableStateFlow<List<UserAchievement>>(emptyList())
    private val _photoMemories = MutableStateFlow<List<PhotoMemory>>(emptyList())

    private var loadedFromDisk = false

    private fun todayKey(): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    private fun weekKey(): String =
        SimpleDateFormat("yyyy_ww", Locale.US).format(Date())

    private fun displayDateLabel(): String =
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())

    private fun nowTs(): Timestamp = Timestamp.now()

    override fun observeUserProfile(userId: String): Flow<UserProfile?> = _profile.asStateFlow()
    override fun observePlants(userId: String): Flow<List<PlantProfile>> = _plants.asStateFlow()
    override fun observeScans(userId: String): Flow<List<PlantScan>> = _scans.asStateFlow()
    override fun observeCareLogs(userId: String): Flow<List<CareLog>> = _careLogs.asStateFlow()
    override fun observeXpTransactions(userId: String): Flow<List<XpTransaction>> = _xpTransactions.asStateFlow()
    override fun observeTokenTransactions(userId: String): Flow<List<TokenTransaction>> = _tokenTransactions.asStateFlow()
    override fun observeAchievements(userId: String): Flow<List<UserAchievement>> = _achievements.asStateFlow()
    override fun observePhotoMemories(userId: String): Flow<List<PhotoMemory>> = _photoMemories.asStateFlow()

    override suspend fun ensureUserProfile(
        displayName: String,
        email: String,
        photoUrl: String?
    ): Result<Unit> = mutex.withLock {
        runCatching {
            if (!loadedFromDisk) {
                loadFromDiskLocked()
                loadedFromDisk = true
            }
            if (_profile.value == null) {
                val safeName = displayName.trim().ifBlank { "Guest Gardener" }.take(80)
                val now = nowTs()
                _profile.value = UserProfile(
                    id = GUEST_UID,
                    userId = GUEST_UID,
                    displayName = safeName,
                    email = "Guest Mode • Saved on device",
                    photoUrl = null,
                    xpBalance = 0L,
                    tokenBalance = 50L,
                    totalScans = 0L,
                    totalCareActions = 0L,
                    totalPhotoCreations = 0L,
                    mascotMood = SproutMood.ENCOURAGING.code,
                    mascotMessage = "Hi $safeName! I'm Sprout. Let's scan or add your first plant.",
                    remindersEnabled = true,
                    weeklyReviewEnabled = true,
                    createdAt = now,
                    updatedAt = now
                )
                _tokenTransactions.value = listOf(
                    TokenTransaction(
                        id = "welcome_seed_grant",
                        userId = GUEST_UID,
                        direction = "earn",
                        reason = "Welcome Botanical Seed Grant",
                        amount = 50L,
                        balanceAfter = 50L,
                        referenceId = "onboarding",
                        createdAt = now
                    )
                )
                persistToDiskLocked()
            }
        }
    }

    override suspend fun updateUserPreferences(
        displayName: String,
        remindersEnabled: Boolean,
        weeklyReviewEnabled: Boolean
    ): Result<Unit> = mutex.withLock {
        runCatching {
            val current = _profile.value ?: return@runCatching
            _profile.value = current.copy(
                displayName = displayName.trim().ifBlank { "Guest Gardener" }.take(80),
                remindersEnabled = remindersEnabled,
                weeklyReviewEnabled = weeklyReviewEnabled,
                updatedAt = nowTs()
            )
            persistToDiskLocked()
        }
    }

    override suspend fun updateMascotState(mood: SproutMood, message: String): Result<Unit> = mutex.withLock {
        runCatching {
            val current = _profile.value ?: return@runCatching
            _profile.value = current.copy(
                mascotMood = mood.code,
                mascotMessage = message.take(280),
                updatedAt = nowTs()
            )
            persistToDiskLocked()
        }
    }

    override suspend fun addPlant(
        name: String,
        species: String,
        scientificName: String,
        location: String,
        wateringIntervalDays: Long,
        fertilizingIntervalDays: Long,
        soilCheckGuidance: String,
        notes: String,
        mainPhotoPath: String,
        healthStatus: PlantHealthStatus,
        existingPlantCount: Int
    ): Result<Pair<String, RewardOutcome>> = mutex.withLock {
        runCatching {
            val safeName = name.trim().take(80)
            val safeSpecies = species.trim().take(120)
            require(safeName.isNotEmpty()) { "Plant name is required." }
            require(safeSpecies.isNotEmpty()) { "Species name is required." }

            val plantId = "plant_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val now = nowTs()
            val plant = PlantProfile(
                id = plantId,
                userId = GUEST_UID,
                name = safeName,
                species = safeSpecies,
                scientificName = scientificName.trim().take(120),
                location = location.trim().ifBlank { "Bright Window" }.take(80),
                healthStatus = healthStatus.code,
                wateringIntervalDays = wateringIntervalDays.coerceIn(1L, 90L),
                fertilizingIntervalDays = fertilizingIntervalDays.coerceIn(7L, 180L),
                soilCheckGuidance = soilCheckGuidance.trim()
                    .ifBlank { "Feel the top 2 inches of soil by hand before watering." }
                    .take(400),
                notes = notes.trim().take(1000),
                mainPhotoPath = mainPhotoPath.take(500),
                createdAt = now,
                updatedAt = now
            )
            val beforeCount = _plants.value.size
            _plants.value = listOf(plant) + _plants.value

            val isFirstPlant = beforeCount == 0
            val reward = awardDedupedRewardLocked(
                dedupKey = if (isFirstPlant) "first_plant" else "add_plant_${todayKey()}_${plantId.take(10)}",
                actionType = if (isFirstPlant) "first_plant" else "growth_photo",
                description = if (isFirstPlant) {
                    "Registered your first plant: $safeName"
                } else {
                    "Added $safeName to My Garden"
                },
                xpAmount = if (isFirstPlant) 30L else 15L,
                tokenAmount = if (isFirstPlant) 30L else 15L,
                mascotMood = SproutMood.CELEBRATING,
                mascotMessage = "Welcome home, $safeName! Your garden is growing beautifully.",
                achievementToCheck = when {
                    isFirstPlant -> AchievementCatalog.all.first { it.code == "first_sprout" }
                    beforeCount + 1 >= 3 -> AchievementCatalog.all.first { it.code == "growing_sanctuary" }
                    else -> null
                }
            )
            persistToDiskLocked()
            plantId to reward
        }
    }

    override suspend fun updatePlant(
        plantId: String,
        name: String,
        species: String,
        scientificName: String,
        location: String,
        wateringIntervalDays: Long,
        fertilizingIntervalDays: Long,
        soilCheckGuidance: String,
        notes: String,
        mainPhotoPath: String
    ): Result<Unit> = mutex.withLock {
        runCatching {
            val now = nowTs()
            _plants.value = _plants.value.map { plant ->
                if (plant.id == plantId) {
                    plant.copy(
                        name = name.trim().ifBlank { "My Plant" }.take(80),
                        species = species.trim().ifBlank { "Houseplant" }.take(120),
                        scientificName = scientificName.trim().take(120),
                        location = location.trim().take(80),
                        wateringIntervalDays = wateringIntervalDays.coerceIn(1L, 90L),
                        fertilizingIntervalDays = fertilizingIntervalDays.coerceIn(7L, 180L),
                        soilCheckGuidance = soilCheckGuidance.trim().take(400),
                        notes = notes.trim().take(1000),
                        mainPhotoPath = mainPhotoPath.take(500),
                        updatedAt = now
                    )
                } else {
                    plant
                }
            }
            persistToDiskLocked()
        }
    }

    override suspend fun deletePlant(plantId: String): Result<Unit> = mutex.withLock {
        runCatching {
            _plants.value = _plants.value.filterNot { it.id == plantId }
            persistToDiskLocked()
        }
    }

    override suspend fun saveScanReport(
        analysis: PlantDoctorAnalysis,
        plantId: String,
        plantName: String,
        stagePaths: Map<ScanStage, String>,
        previousScanCount: Long
    ): Result<Pair<PlantScan, RewardOutcome>> = mutex.withLock {
        runCatching {
            val now = nowTs()
            val scanId = "scan_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val safePlantName = plantName.ifBlank { analysis.identifiedSpecies }.take(80)

            val savedScan = PlantScan(
                id = scanId,
                userId = GUEST_UID,
                plantId = plantId.take(128),
                plantName = safePlantName,
                identifiedSpecies = analysis.identifiedSpecies.take(120),
                confidencePercent = analysis.confidencePercent.coerceIn(0L, 100L),
                lowConfidence = analysis.lowConfidence,
                overallStatus = analysis.overallStatus,
                leafCondition = analysis.leafCondition.take(400),
                yellowingObservation = analysis.yellowingObservation.take(300),
                visibleDamage = analysis.visibleDamage.take(300),
                soilAppearance = analysis.soilAppearance.take(300),
                detectedCategories = analysis.detectedCategories.take(10),
                possibleSymptoms = analysis.possibleSymptoms.take(10),
                suggestedNextSteps = analysis.suggestedNextSteps.take(10),
                cautionNote = analysis.cautionNote.take(300),
                topLeafPhotoPath = (stagePaths[ScanStage.TOP_LEAVES] ?: "").take(500),
                undersidePhotoPath = (stagePaths[ScanStage.LEAF_UNDERSIDE] ?: "").take(500),
                soilPhotoPath = (stagePaths[ScanStage.SOIL] ?: "").take(500),
                wholePlantPhotoPath = (stagePaths[ScanStage.WHOLE_PLANT] ?: "").take(500),
                createdAt = now
            )
            _scans.value = listOf(savedScan) + _scans.value

            if (plantId.isNotBlank() && !analysis.lowConfidence) {
                val mappedStatus = when (analysis.overallStatus) {
                    "healthy" -> PlantHealthStatus.HEALTHY.code
                    "watch" -> PlantHealthStatus.WATCH.code
                    "attention" -> PlantHealthStatus.ATTENTION.code
                    else -> PlantHealthStatus.UNKNOWN.code
                }
                val bestPhoto = stagePaths[ScanStage.WHOLE_PLANT] ?: stagePaths[ScanStage.TOP_LEAVES]
                _plants.value = _plants.value.map { plant ->
                    if (plant.id == plantId) {
                        plant.copy(
                            healthStatus = mappedStatus,
                            lastScannedAt = now,
                            soilCheckGuidance = analysis.soilCheckGuidance.take(400),
                            mainPhotoPath = bestPhoto?.takeIf { it.isNotBlank() }?.take(500) ?: plant.mainPhotoPath,
                            updatedAt = now
                        )
                    } else {
                        plant
                    }
                }
            }

            val reward = if (analysis.lowConfidence) {
                _profile.value = _profile.value?.copy(
                    mascotMood = SproutMood.CONCERNED.code,
                    mascotMessage = "Those photos were a little unclear. Let's try again in soft natural light!",
                    updatedAt = now
                )
                RewardOutcome(xpEarned = 0L, tokensEarned = 0L, deduplicated = true)
            } else {
                val isFirstScan = (_profile.value?.totalScans ?: 0L) == 0L
                val plantSlug = plantId.ifBlank {
                    analysis.identifiedSpecies.lowercase().replace(Regex("[^a-z0-9]"), "").take(24)
                }
                awardDedupedRewardLocked(
                    dedupKey = if (isFirstScan) "first_scan" else "scan_${todayKey()}_$plantSlug",
                    actionType = if (isFirstScan) "first_scan" else "regular_scan",
                    description = if (isFirstScan) {
                        "Completed your first guided scan (${analysis.identifiedSpecies})"
                    } else {
                        "Guided plant checkup for $safePlantName"
                    },
                    xpAmount = if (isFirstScan) 50L else 20L,
                    tokenAmount = if (isFirstScan) 40L else 25L,
                    incrementScans = true,
                    mascotMood = if (analysis.overallStatus == "attention") SproutMood.CONCERNED else SproutMood.CELEBRATING,
                    mascotMessage = if (analysis.overallStatus == "attention") {
                        "I spotted a few signs on $safePlantName — let's review the care steps together."
                    } else {
                        "Scan complete! $safePlantName looks well cared for."
                    },
                    achievementToCheck = if (isFirstScan) {
                        AchievementCatalog.all.first { it.code == "botanical_detective" }
                    } else {
                        null
                    }
                )
            }

            persistToDiskLocked()
            savedScan to reward
        }
    }

    override suspend fun logCareActivity(
        plant: PlantProfile,
        careType: CareType,
        soilObservation: String,
        notes: String,
        previousCareCount: Long
    ): Result<RewardOutcome> = mutex.withLock {
        runCatching {
            val now = nowTs()
            val dedupKey = if (careType == CareType.WEEKLY_REVIEW) {
                "weekly_review_${weekKey()}_${plant.id.take(16)}"
            } else {
                "care_${careType.code}_${todayKey()}_${plant.id.take(20)}"
            }
            val actionType = if (careType == CareType.WEEKLY_REVIEW) "weekly_review" else "care_activity"
            val currentCare = _profile.value?.totalCareActions ?: 0L
            val achievement = when {
                careType == CareType.WEEKLY_REVIEW -> AchievementCatalog.all.first { it.code == "weekly_steward" }
                currentCare + 1 >= 3 -> AchievementCatalog.all.first { it.code == "mindful_caretaker" }
                else -> null
            }

            val reward = awardDedupedRewardLocked(
                dedupKey = dedupKey,
                actionType = actionType,
                description = "${careType.label} — ${plant.name}",
                xpAmount = careType.xpReward,
                tokenAmount = careType.tokenReward,
                incrementCare = true,
                mascotMood = SproutMood.HAPPY,
                mascotMessage = "Lovely care! ${plant.name} appreciates your mindful attention.",
                achievementToCheck = achievement
            )

            val log = CareLog(
                id = "care_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                userId = GUEST_UID,
                plantId = plant.id,
                plantName = plant.name.take(80),
                careType = careType.code,
                soilObservation = soilObservation.trim().take(200),
                notes = notes.trim().take(400),
                xpAwarded = reward.xpEarned,
                tokensAwarded = reward.tokensEarned,
                createdAt = now
            )
            _careLogs.value = listOf(log) + _careLogs.value

            _plants.value = _plants.value.map { item ->
                if (item.id == plant.id) {
                    item.copy(
                        lastWateredAt = if (careType == CareType.WATER) now else item.lastWateredAt,
                        lastFertilizedAt = if (careType == CareType.FERTILIZE) now else item.lastFertilizedAt,
                        updatedAt = now
                    )
                } else {
                    item
                }
            }

            persistToDiskLocked()
            reward
        }
    }

    override suspend fun saveGrowthPhotoMemory(
        plantId: String,
        plantName: String,
        originalPhotoPath: String,
        caption: String
    ): Result<RewardOutcome> = mutex.withLock {
        runCatching {
            val now = nowTs()
            val memory = PhotoMemory(
                id = "mem_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                userId = GUEST_UID,
                plantId = plantId.take(128),
                plantName = plantName.ifBlank { "My Plant" }.take(80),
                caption = caption.trim().take(240),
                styleCode = "original",
                originalPhotoPath = originalPhotoPath.take(500),
                editedPhotoPath = "",
                photoBoothCreation = false,
                tokenCost = 0L,
                dateLabel = displayDateLabel(),
                createdAt = now
            )
            _photoMemories.value = listOf(memory) + _photoMemories.value

            val slug = plantId.ifBlank { "garden" }.take(20)
            val reward = awardDedupedRewardLocked(
                dedupKey = "growth_${todayKey()}_$slug",
                actionType = "growth_photo",
                description = "Saved growth memory for ${plantName.ifBlank { "your plant" }}",
                xpAmount = 15L,
                tokenAmount = 15L,
                mascotMood = SproutMood.HAPPY,
                mascotMessage = "What a lovely snapshot! Saved safely to Plant Memories."
            )
            persistToDiskLocked()
            reward
        }
    }

    override suspend fun purchasePhotoBoothCreation(
        plantId: String,
        plantName: String,
        style: PhotoBoothStyle,
        originalPhotoPath: String,
        editedPhotoPath: String,
        caption: String
    ): Result<Pair<String, AchievementSpec?>> = mutex.withLock {
        runCatching {
            val cost = PhotoBoothStyle.TOKEN_COST
            val current = _profile.value ?: throw IllegalStateException("Guest profile unavailable.")
            if (current.tokenBalance < cost) {
                throw InsufficientTokensException(current.tokenBalance, cost)
            }

            val now = nowTs()
            val memId = "booth_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val studioAch = AchievementCatalog.all.first { it.code == "studio_botanist" }
            val alreadyHasAch = _achievements.value.any { it.code == studioAch.code }
            val newlyUnlocked = !alreadyHasAch
            val bonusTokens = if (newlyUnlocked) studioAch.tokenBonus else 0L
            val bonusXp = if (newlyUnlocked) studioAch.xpBonus else 0L
            val afterSpend = current.tokenBalance - cost
            val finalTokens = afterSpend + bonusTokens

            _profile.value = current.copy(
                tokenBalance = finalTokens,
                xpBalance = current.xpBalance + bonusXp,
                totalPhotoCreations = current.totalPhotoCreations + 1L,
                mascotMood = SproutMood.CELEBRATING.code,
                mascotMessage = "Studio masterpiece created for ${plantName.ifBlank { "your plant" }}!",
                updatedAt = now
            )

            val newTokenTxs = mutableListOf(
                TokenTransaction(
                    id = "booth_$memId",
                    userId = GUEST_UID,
                    direction = "spend",
                    reason = "Photo Booth: ${style.title} (${plantName.ifBlank { "Plant" }})",
                    amount = cost,
                    balanceAfter = afterSpend,
                    referenceId = memId,
                    createdAt = now
                )
            )

            if (newlyUnlocked) {
                _achievements.value = listOf(
                    UserAchievement(
                        id = studioAch.code,
                        userId = GUEST_UID,
                        code = studioAch.code,
                        title = studioAch.title,
                        description = studioAch.description,
                        xpBonus = studioAch.xpBonus,
                        tokenBonus = studioAch.tokenBonus,
                        unlockedAt = now
                    )
                ) + _achievements.value

                newTokenTxs.add(
                    0,
                    TokenTransaction(
                        id = "ach_${studioAch.code}",
                        userId = GUEST_UID,
                        direction = "earn",
                        reason = "Milestone Bonus: ${studioAch.title}",
                        amount = studioAch.tokenBonus,
                        balanceAfter = finalTokens,
                        referenceId = studioAch.code,
                        createdAt = now
                    )
                )
            }

            _tokenTransactions.value = newTokenTxs + _tokenTransactions.value

            val memory = PhotoMemory(
                id = memId,
                userId = GUEST_UID,
                plantId = plantId.take(128),
                plantName = plantName.ifBlank { "My Plant" }.take(80),
                caption = caption.trim().take(240),
                styleCode = style.code,
                originalPhotoPath = originalPhotoPath.take(500),
                editedPhotoPath = editedPhotoPath.take(500),
                photoBoothCreation = true,
                tokenCost = cost,
                dateLabel = displayDateLabel(),
                createdAt = now
            )
            _photoMemories.value = listOf(memory) + _photoMemories.value

            persistToDiskLocked()
            memId to (if (newlyUnlocked) studioAch else null)
        }
    }

    override suspend fun deletePhotoMemory(memoryId: String): Result<Unit> = mutex.withLock {
        runCatching {
            _photoMemories.value = _photoMemories.value.filterNot { it.id == memoryId }
            persistToDiskLocked()
        }
    }

    private fun awardDedupedRewardLocked(
        dedupKey: String,
        actionType: String,
        description: String,
        xpAmount: Long,
        tokenAmount: Long,
        incrementScans: Boolean = false,
        incrementCare: Boolean = false,
        mascotMood: SproutMood,
        mascotMessage: String,
        achievementToCheck: AchievementSpec? = null
    ): RewardOutcome {
        val now = nowTs()
        val safeDedupId = dedupKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val current = _profile.value ?: UserProfile(id = GUEST_UID, userId = GUEST_UID)

        val alreadyClaimed = _xpTransactions.value.any { it.id == safeDedupId || it.dedupKey == safeDedupId }
        val earnedXp = if (alreadyClaimed) 0L else xpAmount
        val earnedTokens = if (alreadyClaimed) 0L else tokenAmount

        val newlyUnlockedAch = if (
            achievementToCheck != null &&
            _achievements.value.none { it.code == achievementToCheck.code }
        ) {
            achievementToCheck
        } else {
            null
        }

        val totalXpGain = earnedXp + (newlyUnlockedAch?.xpBonus ?: 0L)
        val totalTokenGain = earnedTokens + (newlyUnlockedAch?.tokenBonus ?: 0L)
        val newXp = current.xpBalance + totalXpGain
        val newTokens = current.tokenBalance + totalTokenGain

        _profile.value = current.copy(
            xpBalance = newXp,
            tokenBalance = newTokens,
            totalScans = current.totalScans + if (incrementScans) 1L else 0L,
            totalCareActions = current.totalCareActions + if (incrementCare) 1L else 0L,
            mascotMood = mascotMood.code,
            mascotMessage = mascotMessage.take(280),
            updatedAt = now
        )

        if (!alreadyClaimed && earnedXp > 0L) {
            _xpTransactions.value = listOf(
                XpTransaction(
                    id = safeDedupId,
                    userId = GUEST_UID,
                    actionType = actionType,
                    description = description.take(160),
                    amount = earnedXp,
                    dedupKey = safeDedupId,
                    createdAt = now
                )
            ) + _xpTransactions.value
        }

        val addedTokens = mutableListOf<TokenTransaction>()
        if (!alreadyClaimed && earnedTokens > 0L) {
            addedTokens.add(
                TokenTransaction(
                    id = "tok_${safeDedupId}_${UUID.randomUUID().toString().take(6)}",
                    userId = GUEST_UID,
                    direction = "earn",
                    reason = description.take(160),
                    amount = earnedTokens,
                    balanceAfter = current.tokenBalance + earnedTokens,
                    referenceId = safeDedupId,
                    createdAt = now
                )
            )
        }

        if (newlyUnlockedAch != null) {
            _achievements.value = listOf(
                UserAchievement(
                    id = newlyUnlockedAch.code,
                    userId = GUEST_UID,
                    code = newlyUnlockedAch.code,
                    title = newlyUnlockedAch.title,
                    description = newlyUnlockedAch.description,
                    xpBonus = newlyUnlockedAch.xpBonus,
                    tokenBonus = newlyUnlockedAch.tokenBonus,
                    unlockedAt = now
                )
            ) + _achievements.value

            if (newlyUnlockedAch.tokenBonus > 0L) {
                addedTokens.add(
                    0,
                    TokenTransaction(
                        id = "ach_${newlyUnlockedAch.code}",
                        userId = GUEST_UID,
                        direction = "earn",
                        reason = "Achievement Unlocked: ${newlyUnlockedAch.title}",
                        amount = newlyUnlockedAch.tokenBonus,
                        balanceAfter = newTokens,
                        referenceId = newlyUnlockedAch.code,
                        createdAt = now
                    )
                )
            }
        }

        if (addedTokens.isNotEmpty()) {
            _tokenTransactions.value = addedTokens + _tokenTransactions.value
        }

        return RewardOutcome(
            xpEarned = totalXpGain,
            tokensEarned = totalTokenGain,
            deduplicated = alreadyClaimed,
            unlockedAchievement = newlyUnlockedAch
        )
    }

    // --- LOCAL JSON PERSISTENCE ---

    private suspend fun persistToDiskLocked(): Unit = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject()
            _profile.value?.let { p ->
                root.put("profile", JSONObject().apply {
                    put("displayName", p.displayName)
                    put("email", p.email)
                    put("xpBalance", p.xpBalance)
                    put("tokenBalance", p.tokenBalance)
                    put("totalScans", p.totalScans)
                    put("totalCareActions", p.totalCareActions)
                    put("totalPhotoCreations", p.totalPhotoCreations)
                    put("mascotMood", p.mascotMood)
                    put("mascotMessage", p.mascotMessage)
                    put("remindersEnabled", p.remindersEnabled)
                    put("weeklyReviewEnabled", p.weeklyReviewEnabled)
                    put("createdAtMs", p.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                    put("updatedAtMs", p.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
                })
            }

            root.put("plants", JSONArray().apply {
                _plants.value.forEach { plant ->
                    put(JSONObject().apply {
                        put("id", plant.id)
                        put("name", plant.name)
                        put("species", plant.species)
                        put("scientificName", plant.scientificName)
                        put("location", plant.location)
                        put("healthStatus", plant.healthStatus)
                        put("wateringIntervalDays", plant.wateringIntervalDays)
                        put("fertilizingIntervalDays", plant.fertilizingIntervalDays)
                        put("soilCheckGuidance", plant.soilCheckGuidance)
                        put("notes", plant.notes)
                        put("mainPhotoPath", plant.mainPhotoPath)
                        put("lastWateredAtMs", plant.lastWateredAt?.toDate()?.time ?: -1L)
                        put("lastFertilizedAtMs", plant.lastFertilizedAt?.toDate()?.time ?: -1L)
                        put("lastScannedAtMs", plant.lastScannedAt?.toDate()?.time ?: -1L)
                        put("createdAtMs", plant.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                        put("updatedAtMs", plant.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
                    })
                }
            })

            root.put("scans", JSONArray().apply {
                _scans.value.forEach { scan ->
                    put(JSONObject().apply {
                        put("id", scan.id)
                        put("plantId", scan.plantId)
                        put("plantName", scan.plantName)
                        put("identifiedSpecies", scan.identifiedSpecies)
                        put("confidencePercent", scan.confidencePercent)
                        put("lowConfidence", scan.lowConfidence)
                        put("overallStatus", scan.overallStatus)
                        put("leafCondition", scan.leafCondition)
                        put("yellowingObservation", scan.yellowingObservation)
                        put("visibleDamage", scan.visibleDamage)
                        put("soilAppearance", scan.soilAppearance)
                        put("detectedCategories", JSONArray(scan.detectedCategories))
                        put("possibleSymptoms", JSONArray(scan.possibleSymptoms))
                        put("suggestedNextSteps", JSONArray(scan.suggestedNextSteps))
                        put("cautionNote", scan.cautionNote)
                        put("topLeafPhotoPath", scan.topLeafPhotoPath)
                        put("undersidePhotoPath", scan.undersidePhotoPath)
                        put("soilPhotoPath", scan.soilPhotoPath)
                        put("wholePlantPhotoPath", scan.wholePlantPhotoPath)
                        put("createdAtMs", scan.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                    })
                }
            })

            root.put("careLogs", JSONArray().apply {
                _careLogs.value.forEach { log ->
                    put(JSONObject().apply {
                        put("id", log.id)
                        put("plantId", log.plantId)
                        put("plantName", log.plantName)
                        put("careType", log.careType)
                        put("soilObservation", log.soilObservation)
                        put("notes", log.notes)
                        put("xpAwarded", log.xpAwarded)
                        put("tokensAwarded", log.tokensAwarded)
                        put("createdAtMs", log.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                    })
                }
            })

            root.put("xpTransactions", JSONArray().apply {
                _xpTransactions.value.forEach { tx ->
                    put(JSONObject().apply {
                        put("id", tx.id)
                        put("actionType", tx.actionType)
                        put("description", tx.description)
                        put("amount", tx.amount)
                        put("dedupKey", tx.dedupKey)
                        put("createdAtMs", tx.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                    })
                }
            })

            root.put("tokenTransactions", JSONArray().apply {
                _tokenTransactions.value.forEach { tx ->
                    put(JSONObject().apply {
                        put("id", tx.id)
                        put("direction", tx.direction)
                        put("reason", tx.reason)
                        put("amount", tx.amount)
                        put("balanceAfter", tx.balanceAfter)
                        put("referenceId", tx.referenceId)
                        put("createdAtMs", tx.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                    })
                }
            })

            root.put("achievements", JSONArray().apply {
                _achievements.value.forEach { ach ->
                    put(JSONObject().apply {
                        put("id", ach.id)
                        put("code", ach.code)
                        put("title", ach.title)
                        put("description", ach.description)
                        put("xpBonus", ach.xpBonus)
                        put("tokenBonus", ach.tokenBonus)
                        put("unlockedAtMs", ach.unlockedAt?.toDate()?.time ?: System.currentTimeMillis())
                    })
                }
            })

            root.put("photoMemories", JSONArray().apply {
                _photoMemories.value.forEach { mem ->
                    put(JSONObject().apply {
                        put("id", mem.id)
                        put("plantId", mem.plantId)
                        put("plantName", mem.plantName)
                        put("caption", mem.caption)
                        put("styleCode", mem.styleCode)
                        put("originalPhotoPath", mem.originalPhotoPath)
                        put("editedPhotoPath", mem.editedPhotoPath)
                        put("photoBoothCreation", mem.photoBoothCreation)
                        put("tokenCost", mem.tokenCost)
                        put("dateLabel", mem.dateLabel)
                        put("createdAtMs", mem.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                    })
                }
            })

            val tmp = File(stateFile.parentFile, "${stateFile.name}.tmp")
            tmp.writeText(root.toString())
            if (!tmp.renameTo(stateFile)) {
                stateFile.writeText(root.toString())
                tmp.delete()
            }
        } catch (e: Exception) {
            Log.w(GUEST_TAG, "Failed to persist guest state locally", e)
        }
    }

    private suspend fun loadFromDiskLocked() = withContext(Dispatchers.IO) {
        if (!stateFile.exists()) return@withContext
        try {
            val root = JSONObject(stateFile.readText())
            root.optJSONObject("profile")?.let { p ->
                _profile.value = UserProfile(
                    id = GUEST_UID,
                    userId = GUEST_UID,
                    displayName = p.optString("displayName", "Guest Gardener"),
                    email = p.optString("email", "Guest Mode • Saved on device"),
                    photoUrl = null,
                    xpBalance = p.optLong("xpBalance", 0L),
                    tokenBalance = p.optLong("tokenBalance", 50L),
                    totalScans = p.optLong("totalScans", 0L),
                    totalCareActions = p.optLong("totalCareActions", 0L),
                    totalPhotoCreations = p.optLong("totalPhotoCreations", 0L),
                    mascotMood = p.optString("mascotMood", SproutMood.ENCOURAGING.code),
                    mascotMessage = p.optString("mascotMessage", "Welcome back to your garden!"),
                    remindersEnabled = p.optBoolean("remindersEnabled", true),
                    weeklyReviewEnabled = p.optBoolean("weeklyReviewEnabled", true),
                    createdAt = tsFromMs(p.optLong("createdAtMs", -1L)),
                    updatedAt = tsFromMs(p.optLong("updatedAtMs", -1L))
                )
            }

            root.optJSONArray("plants")?.let { arr ->
                _plants.value = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    PlantProfile(
                        id = o.optString("id"),
                        userId = GUEST_UID,
                        name = o.optString("name"),
                        species = o.optString("species"),
                        scientificName = o.optString("scientificName"),
                        location = o.optString("location", "Bright Window"),
                        healthStatus = o.optString("healthStatus", PlantHealthStatus.UNKNOWN.code),
                        wateringIntervalDays = o.optLong("wateringIntervalDays", 7L),
                        fertilizingIntervalDays = o.optLong("fertilizingIntervalDays", 30L),
                        soilCheckGuidance = o.optString("soilCheckGuidance"),
                        notes = o.optString("notes"),
                        mainPhotoPath = o.optString("mainPhotoPath"),
                        lastWateredAt = tsFromMs(o.optLong("lastWateredAtMs", -1L)),
                        lastFertilizedAt = tsFromMs(o.optLong("lastFertilizedAtMs", -1L)),
                        lastScannedAt = tsFromMs(o.optLong("lastScannedAtMs", -1L)),
                        createdAt = tsFromMs(o.optLong("createdAtMs", -1L)),
                        updatedAt = tsFromMs(o.optLong("updatedAtMs", -1L))
                    )
                }
            }

            root.optJSONArray("scans")?.let { arr ->
                _scans.value = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    PlantScan(
                        id = o.optString("id"),
                        userId = GUEST_UID,
                        plantId = o.optString("plantId"),
                        plantName = o.optString("plantName"),
                        identifiedSpecies = o.optString("identifiedSpecies"),
                        confidencePercent = o.optLong("confidencePercent", 0L),
                        lowConfidence = o.optBoolean("lowConfidence", false),
                        overallStatus = o.optString("overallStatus", "healthy"),
                        leafCondition = o.optString("leafCondition"),
                        yellowingObservation = o.optString("yellowingObservation"),
                        visibleDamage = o.optString("visibleDamage"),
                        soilAppearance = o.optString("soilAppearance"),
                        detectedCategories = o.optJSONArray("detectedCategories").toStringList(),
                        possibleSymptoms = o.optJSONArray("possibleSymptoms").toStringList(),
                        suggestedNextSteps = o.optJSONArray("suggestedNextSteps").toStringList(),
                        cautionNote = o.optString("cautionNote"),
                        topLeafPhotoPath = o.optString("topLeafPhotoPath"),
                        undersidePhotoPath = o.optString("undersidePhotoPath"),
                        soilPhotoPath = o.optString("soilPhotoPath"),
                        wholePlantPhotoPath = o.optString("wholePlantPhotoPath"),
                        createdAt = tsFromMs(o.optLong("createdAtMs", -1L))
                    )
                }
            }

            root.optJSONArray("careLogs")?.let { arr ->
                _careLogs.value = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    CareLog(
                        id = o.optString("id"),
                        userId = GUEST_UID,
                        plantId = o.optString("plantId"),
                        plantName = o.optString("plantName"),
                        careType = o.optString("careType", CareType.WATER.code),
                        soilObservation = o.optString("soilObservation"),
                        notes = o.optString("notes"),
                        xpAwarded = o.optLong("xpAwarded", 0L),
                        tokensAwarded = o.optLong("tokensAwarded", 0L),
                        createdAt = tsFromMs(o.optLong("createdAtMs", -1L))
                    )
                }
            }

            root.optJSONArray("xpTransactions")?.let { arr ->
                _xpTransactions.value = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    XpTransaction(
                        id = o.optString("id"),
                        userId = GUEST_UID,
                        actionType = o.optString("actionType", "care_activity"),
                        description = o.optString("description"),
                        amount = o.optLong("amount", 0L),
                        dedupKey = o.optString("dedupKey"),
                        createdAt = tsFromMs(o.optLong("createdAtMs", -1L))
                    )
                }
            }

            root.optJSONArray("tokenTransactions")?.let { arr ->
                _tokenTransactions.value = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    TokenTransaction(
                        id = o.optString("id"),
                        userId = GUEST_UID,
                        direction = o.optString("direction", "earn"),
                        reason = o.optString("reason"),
                        amount = o.optLong("amount", 0L),
                        balanceAfter = o.optLong("balanceAfter", 0L),
                        referenceId = o.optString("referenceId"),
                        createdAt = tsFromMs(o.optLong("createdAtMs", -1L))
                    )
                }
            }

            root.optJSONArray("achievements")?.let { arr ->
                _achievements.value = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    UserAchievement(
                        id = o.optString("id"),
                        userId = GUEST_UID,
                        code = o.optString("code"),
                        title = o.optString("title"),
                        description = o.optString("description"),
                        xpBonus = o.optLong("xpBonus", 0L),
                        tokenBonus = o.optLong("tokenBonus", 0L),
                        unlockedAt = tsFromMs(o.optLong("unlockedAtMs", -1L))
                    )
                }
            }

            root.optJSONArray("photoMemories")?.let { arr ->
                _photoMemories.value = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    PhotoMemory(
                        id = o.optString("id"),
                        userId = GUEST_UID,
                        plantId = o.optString("plantId"),
                        plantName = o.optString("plantName"),
                        caption = o.optString("caption"),
                        styleCode = o.optString("styleCode", "original"),
                        originalPhotoPath = o.optString("originalPhotoPath"),
                        editedPhotoPath = o.optString("editedPhotoPath"),
                        photoBoothCreation = o.optBoolean("photoBoothCreation", false),
                        tokenCost = o.optLong("tokenCost", 0L),
                        dateLabel = o.optString("dateLabel"),
                        createdAt = tsFromMs(o.optLong("createdAtMs", -1L))
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(GUEST_TAG, "Failed to read persisted guest state; starting fresh", e)
        }
    }

    private fun tsFromMs(ms: Long): Timestamp? =
        if (ms > 0L) Timestamp(Date(ms)) else null

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotEmpty() } }
    }
}
