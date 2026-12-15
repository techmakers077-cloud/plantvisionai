package com.example.data

import android.content.Context
import com.example.R
import com.example.ai.PlantDoctorAnalysis
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class InsufficientTokensException(val currentBalance: Long, val required: Long) :
    IllegalStateException("Need $required Plant Tokens, currently have $currentBalance.")

data class RewardOutcome(
    val xpEarned: Long,
    val tokensEarned: Long,
    val deduplicated: Boolean,
    val unlockedAchievement: AchievementSpec? = null
)

class PlantVisionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : PlantVisionDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun todayKey(): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    private fun weekKey(): String =
        SimpleDateFormat("yyyy_ww", Locale.US).format(Date())

    private fun displayDateLabel(): String =
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())

    // --- REALTIME OBSERVATION FLOWS ---

    override fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error -> logAndRethrowStreamError(error, OperationType.GET, path, userId) }
        )
    }

    override fun observePlants(userId: String): Flow<List<PlantProfile>> = flow {
        val path = "users/$userId/plants"
        emitAll(
            userDoc(userId).collection("plants")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlantProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    override fun observeScans(userId: String): Flow<List<PlantScan>> = flow {
        val path = "users/$userId/scans"
        emitAll(
            userDoc(userId).collection("scans")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlantScan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    override fun observeCareLogs(userId: String): Flow<List<CareLog>> = flow {
        val path = "users/$userId/care_logs"
        emitAll(
            userDoc(userId).collection("care_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CareLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    override fun observeXpTransactions(userId: String): Flow<List<XpTransaction>> = flow {
        val path = "users/$userId/xp_transactions"
        emitAll(
            userDoc(userId).collection("xp_transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(XpTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    override fun observeTokenTransactions(userId: String): Flow<List<TokenTransaction>> = flow {
        val path = "users/$userId/token_transactions"
        emitAll(
            userDoc(userId).collection("token_transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TokenTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    override fun observeAchievements(userId: String): Flow<List<UserAchievement>> = flow {
        val path = "users/$userId/achievements"
        emitAll(
            userDoc(userId).collection("achievements")
                .orderBy("unlockedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserAchievement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    override fun observePhotoMemories(userId: String): Flow<List<PhotoMemory>> = flow {
        val path = "users/$userId/photo_memories"
        emitAll(
            userDoc(userId).collection("photo_memories")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PhotoMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    private fun logAndRethrowStreamError(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // --- PROFILE INITIALIZATION & UPDATES ---

    override suspend fun ensureUserProfile(
        displayName: String,
        email: String,
        photoUrl: String?
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Plant Keeper" }.take(80)
                val safeEmail = email.trim().take(160)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to photoUrl?.take(500),
                    "xpBalance" to 0L,
                    "tokenBalance" to 50L,
                    "totalScans" to 0L,
                    "totalCareActions" to 0L,
                    "totalPhotoCreations" to 0L,
                    "mascotMood" to SproutMood.ENCOURAGING.code,
                    "mascotMessage" to "Hi $safeName! I'm Sprout. Let's scan or add your first plant.",
                    "remindersEnabled" to true,
                    "weeklyReviewEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()

                val welcomeTxRef = ref.collection("token_transactions").document("welcome_seed_grant")
                welcomeTxRef.set(
                    mapOf(
                        "userId" to uid,
                        "direction" to "earn",
                        "reason" to "Welcome Botanical Seed Grant",
                        "amount" to 50L,
                        "balanceAfter" to 50L,
                        "referenceId" to "onboarding",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateUserPreferences(
        displayName: String,
        remindersEnabled: Boolean,
        weeklyReviewEnabled: Boolean
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifBlank { "Plant Keeper" }.take(80)
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "displayName" to safeName,
                    "remindersEnabled" to remindersEnabled,
                    "weeklyReviewEnabled" to weeklyReviewEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateMascotState(mood: SproutMood, message: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "mascotMood" to mood.code,
                    "mascotMessage" to message.take(280),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PLANTS CRUD ---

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
    ): Result<Pair<String, RewardOutcome>> {
        var path = "users/unauthenticated/plants"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().take(80)
            val safeSpecies = species.trim().take(120)
            require(safeName.isNotEmpty()) { "Plant name is required." }
            require(safeSpecies.isNotEmpty()) { "Species name is required." }

            val plantRef = userDoc(uid).collection("plants").document()
            path = plantRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to safeName,
                "species" to safeSpecies,
                "scientificName" to scientificName.trim().take(120),
                "location" to location.trim().ifBlank { "Bright Window" }.take(80),
                "healthStatus" to healthStatus.code,
                "wateringIntervalDays" to wateringIntervalDays.coerceIn(1L, 90L),
                "fertilizingIntervalDays" to fertilizingIntervalDays.coerceIn(7L, 180L),
                "soilCheckGuidance" to soilCheckGuidance.trim()
                    .ifBlank { "Feel the top 2 inches of soil by hand before watering." }
                    .take(400),
                "notes" to notes.trim().take(1000),
                "mainPhotoPath" to mainPhotoPath.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            plantRef.set(payload).await()

            val isFirstPlant = existingPlantCount == 0
            val reward = awardDedupedReward(
                uid = uid,
                dedupKey = if (isFirstPlant) "first_plant" else "add_plant_${todayKey()}_${plantRef.id.take(8)}",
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
                    existingPlantCount + 1 >= 3 -> AchievementCatalog.all.first { it.code == "growing_sanctuary" }
                    else -> null
                }
            )
            Result.success(plantRef.id to reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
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
    ): Result<Unit> {
        var path = "users/unauthenticated/plants/$plantId"
        return try {
            val uid = requireUserId()
            require(plantId.isNotBlank()) { "Plant ID cannot be blank." }
            val ref = userDoc(uid).collection("plants").document(plantId)
            path = ref.path
            ref.update(
                mapOf(
                    "name" to name.trim().ifBlank { "My Plant" }.take(80),
                    "species" to species.trim().ifBlank { "Houseplant" }.take(120),
                    "scientificName" to scientificName.trim().take(120),
                    "location" to location.trim().take(80),
                    "wateringIntervalDays" to wateringIntervalDays.coerceIn(1L, 90L),
                    "fertilizingIntervalDays" to fertilizingIntervalDays.coerceIn(7L, 180L),
                    "soilCheckGuidance" to soilCheckGuidance.trim().take(400),
                    "notes" to notes.trim().take(1000),
                    "mainPhotoPath" to mainPhotoPath.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deletePlant(plantId: String): Result<Unit> {
        var path = "users/unauthenticated/plants/$plantId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("plants").document(plantId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- AI PLANT SCAN PERSISTENCE ---

    override suspend fun saveScanReport(
        analysis: PlantDoctorAnalysis,
        plantId: String,
        plantName: String,
        stagePaths: Map<ScanStage, String>,
        previousScanCount: Long
    ): Result<Pair<PlantScan, RewardOutcome>> {
        var path = "users/unauthenticated/scans"
        return try {
            val uid = requireUserId()
            val scanRef = userDoc(uid).collection("scans").document()
            path = scanRef.path

            val safePlantName = plantName.ifBlank { analysis.identifiedSpecies }.take(80)
            val payload = mapOf(
                "userId" to uid,
                "plantId" to plantId.take(128),
                "plantName" to safePlantName,
                "identifiedSpecies" to analysis.identifiedSpecies.take(120),
                "confidencePercent" to analysis.confidencePercent.coerceIn(0L, 100L),
                "lowConfidence" to analysis.lowConfidence,
                "overallStatus" to analysis.overallStatus,
                "leafCondition" to analysis.leafCondition.take(400),
                "yellowingObservation" to analysis.yellowingObservation.take(300),
                "visibleDamage" to analysis.visibleDamage.take(300),
                "soilAppearance" to analysis.soilAppearance.take(300),
                "detectedCategories" to analysis.detectedCategories.take(10),
                "possibleSymptoms" to analysis.possibleSymptoms.take(10),
                "suggestedNextSteps" to analysis.suggestedNextSteps.take(10),
                "cautionNote" to analysis.cautionNote.take(300),
                "topLeafPhotoPath" to (stagePaths[ScanStage.TOP_LEAVES] ?: "").take(500),
                "undersidePhotoPath" to (stagePaths[ScanStage.LEAF_UNDERSIDE] ?: "").take(500),
                "soilPhotoPath" to (stagePaths[ScanStage.SOIL] ?: "").take(500),
                "wholePlantPhotoPath" to (stagePaths[ScanStage.WHOLE_PLANT] ?: "").take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
            scanRef.set(payload).await()

            // Update linked plant profile if one was chosen
            if (plantId.isNotBlank() && !analysis.lowConfidence) {
                val mappedStatus = when (analysis.overallStatus) {
                    "healthy" -> PlantHealthStatus.HEALTHY.code
                    "watch" -> PlantHealthStatus.WATCH.code
                    "attention" -> PlantHealthStatus.ATTENTION.code
                    else -> PlantHealthStatus.UNKNOWN.code
                }
                val plantUpdate = mutableMapOf<String, Any>(
                    "healthStatus" to mappedStatus,
                    "lastScannedAt" to FieldValue.serverTimestamp(),
                    "soilCheckGuidance" to analysis.soilCheckGuidance.take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val bestPhoto = stagePaths[ScanStage.WHOLE_PLANT]
                    ?: stagePaths[ScanStage.TOP_LEAVES]
                if (!bestPhoto.isNullOrBlank()) {
                    plantUpdate["mainPhotoPath"] = bestPhoto.take(500)
                }
                userDoc(uid).collection("plants").document(plantId).update(plantUpdate).await()
            }

            // Do not reward low-confidence/blurry scans with XP farming
            val reward = if (analysis.lowConfidence) {
                updateMascotState(
                    SproutMood.CONCERNED,
                    "Those photos were a little unclear. Let's try again in soft natural light!"
                )
                RewardOutcome(xpEarned = 0L, tokensEarned = 0L, deduplicated = true)
            } else {
                val isFirstScan = previousScanCount == 0L
                val plantSlug = plantId.ifBlank { analysis.identifiedSpecies.lowercase().replace(Regex("[^a-z0-9]"), "").take(24) }
                awardDedupedReward(
                    uid = uid,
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

            val savedScan = PlantScan(
                id = scanRef.id,
                userId = uid,
                plantId = plantId,
                plantName = safePlantName,
                identifiedSpecies = analysis.identifiedSpecies,
                confidencePercent = analysis.confidencePercent,
                lowConfidence = analysis.lowConfidence,
                overallStatus = analysis.overallStatus,
                leafCondition = analysis.leafCondition,
                yellowingObservation = analysis.yellowingObservation,
                visibleDamage = analysis.visibleDamage,
                soilAppearance = analysis.soilAppearance,
                detectedCategories = analysis.detectedCategories,
                possibleSymptoms = analysis.possibleSymptoms,
                suggestedNextSteps = analysis.suggestedNextSteps,
                cautionNote = analysis.cautionNote,
                topLeafPhotoPath = stagePaths[ScanStage.TOP_LEAVES] ?: "",
                undersidePhotoPath = stagePaths[ScanStage.LEAF_UNDERSIDE] ?: "",
                soilPhotoPath = stagePaths[ScanStage.SOIL] ?: "",
                wholePlantPhotoPath = stagePaths[ScanStage.WHOLE_PLANT] ?: ""
            )

            Result.success(savedScan to reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- CARE LOGGING ---

    override suspend fun logCareActivity(
        plant: PlantProfile,
        careType: CareType,
        soilObservation: String,
        notes: String,
        previousCareCount: Long
    ): Result<RewardOutcome> {
        var path = "users/unauthenticated/care_logs"
        return try {
            val uid = requireUserId()
            val dedupKey = if (careType == CareType.WEEKLY_REVIEW) {
                "weekly_review_${weekKey()}_${plant.id.take(16)}"
            } else {
                "care_${careType.code}_${todayKey()}_${plant.id.take(20)}"
            }
            val actionType = if (careType == CareType.WEEKLY_REVIEW) "weekly_review" else "care_activity"

            val achievement = when {
                careType == CareType.WEEKLY_REVIEW -> AchievementCatalog.all.first { it.code == "weekly_steward" }
                previousCareCount + 1 >= 3 -> AchievementCatalog.all.first { it.code == "mindful_caretaker" }
                else -> null
            }

            val reward = awardDedupedReward(
                uid = uid,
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

            val logRef = userDoc(uid).collection("care_logs").document()
            path = logRef.path
            logRef.set(
                mapOf(
                    "userId" to uid,
                    "plantId" to plant.id,
                    "plantName" to plant.name.take(80),
                    "careType" to careType.code,
                    "soilObservation" to soilObservation.trim().take(200),
                    "notes" to notes.trim().take(400),
                    "xpAwarded" to reward.xpEarned,
                    "tokensAwarded" to reward.tokensEarned,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val plantPatch = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (careType == CareType.WATER) {
                plantPatch["lastWateredAt"] = FieldValue.serverTimestamp()
            } else if (careType == CareType.FERTILIZE) {
                plantPatch["lastFertilizedAt"] = FieldValue.serverTimestamp()
            }
            userDoc(uid).collection("plants").document(plant.id).update(plantPatch).await()

            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- PLANT MEMORIES & TRANSACTIONAL 100-TOKEN PHOTO BOOTH ---

    override suspend fun saveGrowthPhotoMemory(
        plantId: String,
        plantName: String,
        originalPhotoPath: String,
        caption: String
    ): Result<RewardOutcome> {
        var path = "users/unauthenticated/photo_memories"
        return try {
            val uid = requireUserId()
            val memRef = userDoc(uid).collection("photo_memories").document()
            path = memRef.path
            memRef.set(
                mapOf(
                    "userId" to uid,
                    "plantId" to plantId.take(128),
                    "plantName" to plantName.ifBlank { "My Plant" }.take(80),
                    "caption" to caption.trim().take(240),
                    "styleCode" to "original",
                    "originalPhotoPath" to originalPhotoPath.take(500),
                    "editedPhotoPath" to "",
                    "photoBoothCreation" to false,
                    "tokenCost" to 0L,
                    "dateLabel" to displayDateLabel(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val slug = plantId.ifBlank { "garden" }.take(20)
            val reward = awardDedupedReward(
                uid = uid,
                dedupKey = "growth_${todayKey()}_$slug",
                actionType = "growth_photo",
                description = "Saved growth memory for ${plantName.ifBlank { "your plant" }}",
                xpAmount = 15L,
                tokenAmount = 15L,
                mascotMood = SproutMood.HAPPY,
                mascotMessage = "What a lovely snapshot! Saved safely to Plant Memories."
            )
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomic, recoverable 100-token Photo Booth transaction:
     * Image compositing happens BEFORE this transaction; if balance < 100 or write fails,
     * zero tokens are deducted and caller removes the temp file.
     */
    override suspend fun purchasePhotoBoothCreation(
        plantId: String,
        plantName: String,
        style: PhotoBoothStyle,
        originalPhotoPath: String,
        editedPhotoPath: String,
        caption: String
    ): Result<Pair<String, AchievementSpec?>> {
        var path = "users/unauthenticated/photo_memories"
        return try {
            val uid = requireUserId()
            val cost = PhotoBoothStyle.TOKEN_COST
            val userRef = userDoc(uid)
            val memRef = userRef.collection("photo_memories").document()
            val tokenTxRef = userRef.collection("token_transactions").document("booth_${memRef.id}")
            val studioAch = AchievementCatalog.all.first { it.code == "studio_botanist" }
            val achRef = userRef.collection("achievements").document(studioAch.code)
            path = memRef.path

            val unlockedSpec = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val currentTokens = (userSnap.getLong("tokenBalance") ?: 0L)
                val currentXp = (userSnap.getLong("xpBalance") ?: 0L)
                val currentCreations = (userSnap.getLong("totalPhotoCreations") ?: 0L)

                if (currentTokens < cost) {
                    throw InsufficientTokensException(currentTokens, cost)
                }

                val achSnap = tx.get(achRef)
                val newlyUnlocked = !achSnap.exists()
                val bonusTokens = if (newlyUnlocked) studioAch.tokenBonus else 0L
                val bonusXp = if (newlyUnlocked) studioAch.xpBonus else 0L
                val afterSpend = currentTokens - cost
                val finalTokens = afterSpend + bonusTokens

                tx.update(
                    userRef,
                    mapOf(
                        "tokenBalance" to finalTokens,
                        "xpBalance" to (currentXp + bonusXp),
                        "totalPhotoCreations" to (currentCreations + 1L),
                        "mascotMood" to SproutMood.CELEBRATING.code,
                        "mascotMessage" to "Studio masterpiece created for ${plantName.ifBlank { "your plant" }}!",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    tokenTxRef,
                    mapOf(
                        "userId" to uid,
                        "direction" to "spend",
                        "reason" to "Photo Booth: ${style.title} (${plantName.ifBlank { "Plant" }})",
                        "amount" to cost,
                        "balanceAfter" to afterSpend,
                        "referenceId" to memRef.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    memRef,
                    mapOf(
                        "userId" to uid,
                        "plantId" to plantId.take(128),
                        "plantName" to plantName.ifBlank { "My Plant" }.take(80),
                        "caption" to caption.trim().take(240),
                        "styleCode" to style.code,
                        "originalPhotoPath" to originalPhotoPath.take(500),
                        "editedPhotoPath" to editedPhotoPath.take(500),
                        "photoBoothCreation" to true,
                        "tokenCost" to cost,
                        "dateLabel" to displayDateLabel(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                if (newlyUnlocked) {
                    tx.set(
                        achRef,
                        mapOf(
                            "userId" to uid,
                            "code" to studioAch.code,
                            "title" to studioAch.title,
                            "description" to studioAch.description,
                            "xpBonus" to studioAch.xpBonus,
                            "tokenBonus" to studioAch.tokenBonus,
                            "unlockedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val bonusTxRef = userRef.collection("token_transactions").document("ach_${studioAch.code}")
                    tx.set(
                        bonusTxRef,
                        mapOf(
                            "userId" to uid,
                            "direction" to "earn",
                            "reason" to "Milestone Bonus: ${studioAch.title}",
                            "amount" to studioAch.tokenBonus,
                            "balanceAfter" to finalTokens,
                            "referenceId" to studioAch.code,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    studioAch
                } else {
                    null
                }
            }.await()

            Result.success(memRef.id to unlockedSpec)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deletePhotoMemory(memoryId: String): Result<Unit> {
        var path = "users/unauthenticated/photo_memories/$memoryId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("photo_memories").document(memoryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ATOMIC DEDUPLICATED REWARD ENGINE ---

    private suspend fun awardDedupedReward(
        uid: String,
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
        val safeDedupId = dedupKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val userRef = userDoc(uid)
        val xpTxRef = userRef.collection("xp_transactions").document(safeDedupId)
        val tokenTxRef = userRef.collection("token_transactions").document("tok_${safeDedupId}_${UUID.randomUUID().toString().take(6)}")
        val achRef = achievementToCheck?.let { userRef.collection("achievements").document(it.code) }

        return db.runTransaction { tx ->
            val userSnap = tx.get(userRef)
            val existingXpTx = tx.get(xpTxRef)
            val achSnap = achRef?.let { tx.get(it) }

            val currentXp = userSnap.getLong("xpBalance") ?: 0L
            val currentTokens = userSnap.getLong("tokenBalance") ?: 0L
            val currentScans = userSnap.getLong("totalScans") ?: 0L
            val currentCare = userSnap.getLong("totalCareActions") ?: 0L

            val alreadyClaimed = existingXpTx.exists()
            val earnedXp = if (alreadyClaimed) 0L else xpAmount
            val earnedTokens = if (alreadyClaimed) 0L else tokenAmount

            val newlyUnlockedAch = if (achievementToCheck != null && achSnap != null && !achSnap.exists()) {
                achievementToCheck
            } else {
                null
            }

            val totalXpGain = earnedXp + (newlyUnlockedAch?.xpBonus ?: 0L)
            val totalTokenGain = earnedTokens + (newlyUnlockedAch?.tokenBonus ?: 0L)
            val newXp = currentXp + totalXpGain
            val newTokens = currentTokens + totalTokenGain

            val userUpdates = mutableMapOf<String, Any>(
                "xpBalance" to newXp,
                "tokenBalance" to newTokens,
                "mascotMood" to mascotMood.code,
                "mascotMessage" to mascotMessage.take(280),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (incrementScans) userUpdates["totalScans"] = currentScans + 1L
            if (incrementCare) userUpdates["totalCareActions"] = currentCare + 1L

            tx.update(userRef, userUpdates)

            if (!alreadyClaimed && earnedXp > 0L) {
                tx.set(
                    xpTxRef,
                    mapOf(
                        "userId" to uid,
                        "actionType" to actionType,
                        "description" to description.take(160),
                        "amount" to earnedXp,
                        "dedupKey" to safeDedupId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (!alreadyClaimed && earnedTokens > 0L) {
                tx.set(
                    tokenTxRef,
                    mapOf(
                        "userId" to uid,
                        "direction" to "earn",
                        "reason" to description.take(160),
                        "amount" to earnedTokens,
                        "balanceAfter" to (currentTokens + earnedTokens),
                        "referenceId" to safeDedupId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (newlyUnlockedAch != null && achRef != null) {
                tx.set(
                    achRef,
                    mapOf(
                        "userId" to uid,
                        "code" to newlyUnlockedAch.code,
                        "title" to newlyUnlockedAch.title,
                        "description" to newlyUnlockedAch.description,
                        "xpBonus" to newlyUnlockedAch.xpBonus,
                        "tokenBonus" to newlyUnlockedAch.tokenBonus,
                        "unlockedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (newlyUnlockedAch.tokenBonus > 0L) {
                    val achTokRef = userRef.collection("token_transactions").document("ach_${newlyUnlockedAch.code}")
                    tx.set(
                        achTokRef,
                        mapOf(
                            "userId" to uid,
                            "direction" to "earn",
                            "reason" to "Achievement Unlocked: ${newlyUnlockedAch.title}",
                            "amount" to newlyUnlockedAch.tokenBonus,
                            "balanceAfter" to newTokens,
                            "referenceId" to newlyUnlockedAch.code,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            RewardOutcome(
                xpEarned = totalXpGain,
                tokensEarned = totalTokenGain,
                deduplicated = alreadyClaimed,
                unlockedAchievement = newlyUnlockedAch
            )
        }.await()
    }
}
