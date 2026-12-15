package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CareAdviceResult
import com.example.ai.GrowthComparisonResult
import com.example.ai.PlantDoctorAnalysis
import com.example.ai.PlantDoctorService
import com.example.data.CareLog
import com.example.data.CareTaskItem
import com.example.data.CareType
import com.example.data.InsufficientTokensException
import com.example.data.PhotoBoothStyle
import com.example.data.PhotoMemory
import com.example.data.PlantHealthStatus
import com.example.data.PlantProfile
import com.example.data.PlantScan
import com.example.data.PlantVisionDataSource
import com.example.data.ScanStage
import com.example.data.SproutMood
import com.example.data.TokenTransaction
import com.example.data.UiState
import com.example.data.UserAchievement
import com.example.data.UserProfile
import com.example.data.XpTransaction
import com.example.media.ImageQualityReport
import com.example.media.PhotoBoothCompositor
import com.example.media.PhotoStorageManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "PlantVisionVM"
private const val STOP_TIMEOUT_MS = 5000L

data class CapturedStagePhoto(
    val stage: ScanStage,
    val filePath: String,
    val quality: ImageQualityReport
)

sealed interface ScannerAnalysisState {
    data object Idle : ScannerAnalysisState
    data object Analyzing : ScannerAnalysisState
    data class Complete(
        val scan: PlantScan,
        val analysis: PlantDoctorAnalysis,
        val xpEarned: Long,
        val tokensEarned: Long,
        val deduplicated: Boolean,
        val unlockedAchievementTitle: String?
    ) : ScannerAnalysisState
    data class Error(val message: String) : ScannerAnalysisState
}

sealed interface PhotoBoothUiState {
    data object Idle : PhotoBoothUiState
    data object RenderingPreview : PhotoBoothUiState
    data object ProcessingPurchase : PhotoBoothUiState
    data class InsufficientBalance(val currentBalance: Long, val required: Long) : PhotoBoothUiState
    data class Created(val memoryId: String, val editedPath: String, val unlockedTitle: String?) : PhotoBoothUiState
    data class Error(val message: String) : PhotoBoothUiState
}

class PlantVisionViewModel(
    private val repository: PlantVisionDataSource,
    private val plantDoctor: PlantDoctorService,
    val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String,
    initialPhotoUrl: String?,
    val isGuestMode: Boolean = false
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load $label."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("profile")

    val plantsState: StateFlow<UiState<List<PlantProfile>>> =
        repository.observePlants(currentUserId).toUiState("plants")

    val scansState: StateFlow<UiState<List<PlantScan>>> =
        repository.observeScans(currentUserId).toUiState("scans")

    val careLogsState: StateFlow<UiState<List<CareLog>>> =
        repository.observeCareLogs(currentUserId).toUiState("care logs")

    val xpTransactionsState: StateFlow<UiState<List<XpTransaction>>> =
        repository.observeXpTransactions(currentUserId).toUiState("XP history")

    val tokenTransactionsState: StateFlow<UiState<List<TokenTransaction>>> =
        repository.observeTokenTransactions(currentUserId).toUiState("token history")

    val achievementsState: StateFlow<UiState<List<UserAchievement>>> =
        repository.observeAchievements(currentUserId).toUiState("achievements")

    val photoMemoriesState: StateFlow<UiState<List<PhotoMemory>>> =
        repository.observePhotoMemories(currentUserId).toUiState("photo memories")

    val todayCareTasks: StateFlow<List<CareTaskItem>> = plantsState
        .map { state ->
            val plants = (state as? UiState.Success)?.data.orEmpty()
            computeCareTasks(plants)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // Reactive Sprout character state (locally responsive + synced with key events)
    private val _sproutMood = MutableStateFlow(SproutMood.ENCOURAGING)
    val sproutMood: StateFlow<SproutMood> = _sproutMood.asStateFlow()

    private val _sproutMessage = MutableStateFlow("Welcome back! Let's check in on your plants.")
    val sproutMessage: StateFlow<String> = _sproutMessage.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Guided 4-Stage Scanner State
    private val _selectedScanStage = MutableStateFlow(ScanStage.TOP_LEAVES)
    val selectedScanStage: StateFlow<ScanStage> = _selectedScanStage.asStateFlow()

    private val _capturedStages = MutableStateFlow<Map<ScanStage, CapturedStagePhoto>>(emptyMap())
    val capturedStages: StateFlow<Map<ScanStage, CapturedStagePhoto>> = _capturedStages.asStateFlow()

    private val _linkedPlantForScan = MutableStateFlow<PlantProfile?>(null)
    val linkedPlantForScan: StateFlow<PlantProfile?> = _linkedPlantForScan.asStateFlow()

    private val _scannerAnalysisState = MutableStateFlow<ScannerAnalysisState>(ScannerAnalysisState.Idle)
    val scannerAnalysisState: StateFlow<ScannerAnalysisState> = _scannerAnalysisState.asStateFlow()

    // AI Care Advisor & Growth Comparison State
    private val _careAdviceState = MutableStateFlow<UiState<CareAdviceResult>?>(null)
    val careAdviceState: StateFlow<UiState<CareAdviceResult>?> = _careAdviceState.asStateFlow()

    private val _growthComparisonState = MutableStateFlow<UiState<GrowthComparisonResult>?>(null)
    val growthComparisonState: StateFlow<UiState<GrowthComparisonResult>?> = _growthComparisonState.asStateFlow()

    // Cinematic Photo Booth State
    private val _photoBoothState = MutableStateFlow<PhotoBoothUiState>(PhotoBoothUiState.Idle)
    val photoBoothState: StateFlow<PhotoBoothUiState> = _photoBoothState.asStateFlow()

    private val _boothPreviewBitmap = MutableStateFlow<Bitmap?>(null)
    val boothPreviewBitmap: StateFlow<Bitmap?> = _boothPreviewBitmap.asStateFlow()

    // Action loading state
    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    // Combined summary for quick UI access
    val currentTokens: StateFlow<Long> = userProfileState
        .map { (it as? UiState.Success)?.data?.tokenBalance ?: 0L }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0L)

    val currentXp: StateFlow<Long> = userProfileState
        .map { (it as? UiState.Success)?.data?.xpBalance ?: 0L }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0L)

    val notificationsCount: StateFlow<Int> = combine(todayCareTasks, scansState) { tasks, scans ->
        val overdueTasks = tasks.count { it.overdue }
        val attentionScans = ((scans as? UiState.Success)?.data.orEmpty())
            .take(3)
            .count { it.overallStatus == "attention" }
        overdueTasks + attentionScans
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialDisplayName, initialEmail, initialPhotoUrl)
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (hour >= 22 || hour < 5) {
                setSproutReaction(
                    SproutMood.SLEEPING,
                    "Quiet evening in the conservatory. Most plants rest gently after dusk."
                )
            } else {
                val firstName = initialDisplayName.substringBefore(" ").ifBlank { "Friend" }
                setSproutReaction(
                    SproutMood.ENCOURAGING,
                    "Welcome back, $firstName! Tap Scan Plant or check your garden's soil today."
                )
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun setSproutReaction(mood: SproutMood, message: String, persist: Boolean = false) {
        _sproutMood.value = mood
        _sproutMessage.value = message
        if (persist) {
            viewModelScope.launch {
                repository.updateMascotState(mood, message)
            }
        }
    }

    fun onSproutTapped() {
        val plants = (plantsState.value as? UiState.Success)?.data.orEmpty()
        val tasks = todayCareTasks.value
        val nextMood: SproutMood
        val tip: String
        when {
            plants.isEmpty() -> {
                nextMood = SproutMood.ENCOURAGING
                tip = "Add your first leafy friend or tap Scan Plant so we can identify it together!"
            }
            tasks.any { it.overdue } -> {
                val plantName = tasks.first { it.overdue }.plant.name
                nextMood = SproutMood.CURIOUS
                tip = "Let's feel $plantName's soil together — a quick finger check prevents overwatering!"
            }
            _sproutMood.value == SproutMood.HAPPY -> {
                nextMood = SproutMood.IDLE
                tip = "Remember: rotating your pots a quarter turn each week keeps growth balanced."
            }
            else -> {
                nextMood = SproutMood.HAPPY
                tip = "You're caring for ${plants.size} plant${if (plants.size == 1) "" else "s"} with so much heart!"
            }
        }
        setSproutReaction(nextMood, tip)
    }

    // --- PLANT PROFILE ACTIONS ---

    fun addPlant(
        name: String,
        species: String,
        scientificName: String,
        location: String,
        wateringIntervalDays: Long,
        fertilizingIntervalDays: Long,
        soilCheckGuidance: String,
        notes: String,
        mainPhotoPath: String = "",
        healthStatus: PlantHealthStatus = PlantHealthStatus.UNKNOWN,
        onComplete: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val existingCount = (plantsState.value as? UiState.Success)?.data?.size ?: 0
            val result = repository.addPlant(
                name = name,
                species = species,
                scientificName = scientificName,
                location = location,
                wateringIntervalDays = wateringIntervalDays,
                fertilizingIntervalDays = fertilizingIntervalDays,
                soilCheckGuidance = soilCheckGuidance,
                notes = notes,
                mainPhotoPath = mainPhotoPath,
                healthStatus = healthStatus,
                existingPlantCount = existingCount
            )
            _isSaving.value = false
            result.onSuccess { (plantId, reward) ->
                setSproutReaction(
                    SproutMood.CELEBRATING,
                    "Hooray! $name is now part of your personal digital garden!"
                )
                val rewardMsg = buildString {
                    append("$name added to My Garden")
                    if (reward.xpEarned > 0 || reward.tokensEarned > 0) {
                        append(" (+${reward.xpEarned} XP, +${reward.tokensEarned} Tokens)")
                    }
                    if (reward.unlockedAchievement != null) {
                        append(" • Unlocked: ${reward.unlockedAchievement.title}!")
                    }
                }
                _snackbarMessage.value = rewardMsg
                onComplete(plantId)
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not save plant."
            }
        }
    }

    fun updatePlant(
        plantId: String,
        name: String,
        species: String,
        scientificName: String,
        location: String,
        wateringIntervalDays: Long,
        fertilizingIntervalDays: Long,
        soilCheckGuidance: String,
        notes: String,
        mainPhotoPath: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.updatePlant(
                plantId, name, species, scientificName, location,
                wateringIntervalDays, fertilizingIntervalDays, soilCheckGuidance, notes, mainPhotoPath
            )
            _isSaving.value = false
            res.onSuccess {
                setSproutReaction(SproutMood.HAPPY, "Updated $name's profile!")
                _snackbarMessage.value = "$name updated."
                onComplete()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to update plant."
            }
        }
    }

    fun deletePlant(plantId: String, plantName: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.deletePlant(plantId)
            _isSaving.value = false
            res.onSuccess {
                _snackbarMessage.value = "$plantName removed from My Garden."
                onComplete()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to remove plant."
            }
        }
    }

    // --- CARE PLANNER & LOGGING ---

    fun logCareActivity(
        plant: PlantProfile,
        careType: CareType,
        soilObservation: String,
        notes: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val prevCount = (userProfileState.value as? UiState.Success)?.data?.totalCareActions ?: 0L
            val res = repository.logCareActivity(plant, careType, soilObservation, notes, prevCount)
            _isSaving.value = false
            res.onSuccess { reward ->
                setSproutReaction(
                    SproutMood.HAPPY,
                    "Great job caring for ${plant.name}! Consistent soil checks build thriving plants."
                )
                val msg = if (reward.deduplicated) {
                    "${careType.label} logged for ${plant.name} (daily reward already claimed)."
                } else {
                    buildString {
                        append("${careType.label} logged (+${reward.xpEarned} XP, +${reward.tokensEarned} Tokens)")
                        if (reward.unlockedAchievement != null) {
                            append(" • Milestone: ${reward.unlockedAchievement.title}!")
                        }
                    }
                }
                _snackbarMessage.value = msg
                onComplete()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not log care activity."
            }
        }
    }

    fun requestAiCareAdvice(plant: PlantProfile, userObservation: String) {
        viewModelScope.launch {
            _careAdviceState.value = UiState.Loading
            setSproutReaction(SproutMood.THINKING, "Thinking through the best care plan for ${plant.name}...")
            try {
                val latestScan = ((scansState.value as? UiState.Success)?.data.orEmpty())
                    .firstOrNull { it.plantId == plant.id }
                val advice = plantDoctor.generateCareRecommendation(plant, latestScan, userObservation)
                _careAdviceState.value = UiState.Success(advice)
                setSproutReaction(SproutMood.ENCOURAGING, "Here is personalized care advice for ${plant.name}!")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Care advice timed out", e)
                _careAdviceState.value = UiState.Error("Care advisor timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Care advice failed", e)
                _careAdviceState.value = UiState.Error(e.localizedMessage ?: "Could not generate care advice.")
            }
        }
    }

    fun clearCareAdvice() {
        _careAdviceState.value = null
    }

    // --- GUIDED 4-STAGE SCANNER & AI PLANT DOCTOR ---

    fun startScanningForPlant(plant: PlantProfile?) {
        _linkedPlantForScan.value = plant
        _selectedScanStage.value = ScanStage.TOP_LEAVES
        _scannerAnalysisState.value = ScannerAnalysisState.Idle
        setSproutReaction(
            SproutMood.CURIOUS,
            if (plant != null) {
                "Ooh! Let's inspect ${plant.name} together — start with the top leaves."
            } else {
                "I'm curious! Capture all 4 angles so our AI Plant Doctor can inspect thoroughly."
            }
        )
    }

    fun selectScanStage(stage: ScanStage) {
        _selectedScanStage.value = stage
        setSproutReaction(SproutMood.CURIOUS, "Stage ${stage.index + 1}: ${stage.title} — ${stage.tip}")
    }

    fun setLinkedPlantForScan(plant: PlantProfile?) {
        _linkedPlantForScan.value = plant
    }

    fun attachStagePhotoFromUri(context: Context, stage: ScanStage, uri: Uri) {
        viewModelScope.launch {
            try {
                val path = PhotoStorageManager.copyUriToPermanentStorage(context, uri, "scan_${stage.name.lowercase()}")
                val bmp = withContext(Dispatchers.IO) { PhotoStorageManager.decodeBitmapFromPath(path, 768) }
                    ?: throw IllegalStateException("Could not decode image.")
                val quality = withContext(Dispatchers.Default) { PhotoStorageManager.evaluateImageQuality(bmp) }
                bmp.recycle()
                updateCapturedStage(stage, CapturedStagePhoto(stage, path, quality))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = e.localizedMessage ?: "Unable to load selected image."
            }
        }
    }

    fun attachStagePhotoFromFile(stage: ScanStage, filePath: String) {
        viewModelScope.launch {
            try {
                val bmp = withContext(Dispatchers.IO) { PhotoStorageManager.decodeBitmapFromPath(filePath, 768) }
                    ?: throw IllegalStateException("Could not decode captured photo.")
                val quality = withContext(Dispatchers.Default) { PhotoStorageManager.evaluateImageQuality(bmp) }
                bmp.recycle()
                updateCapturedStage(stage, CapturedStagePhoto(stage, filePath, quality))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = e.localizedMessage ?: "Unable to evaluate photo quality."
            }
        }
    }

    private fun updateCapturedStage(stage: ScanStage, captured: CapturedStagePhoto) {
        val updated = _capturedStages.value.toMutableMap()
        updated[stage] = captured
        _capturedStages.value = updated

        if (!captured.quality.acceptable) {
            setSproutReaction(
                SproutMood.CONCERNED,
                "${captured.quality.label}: ${captured.quality.suggestion}"
            )
        } else {
            val nextMissing = ScanStage.entries.firstOrNull { !updated.containsKey(it) }
            if (nextMissing != null) {
                _selectedScanStage.value = nextMissing
                setSproutReaction(
                    SproutMood.HAPPY,
                    "Crisp ${stage.title.lowercase()} photo! Next up: ${nextMissing.title}."
                )
            } else {
                setSproutReaction(
                    SproutMood.ENCOURAGING,
                    "All 4 guided angles captured! Tap Analyze with AI Plant Doctor."
                )
            }
        }
    }

    fun removeStagePhoto(stage: ScanStage) {
        val updated = _capturedStages.value.toMutableMap()
        updated.remove(stage)
        _capturedStages.value = updated
        _selectedScanStage.value = stage
    }

    fun resetScanner() {
        _capturedStages.value = emptyMap()
        _selectedScanStage.value = ScanStage.TOP_LEAVES
        _scannerAnalysisState.value = ScannerAnalysisState.Idle
    }

    fun runPlantDoctorAnalysis() {
        val stages = _capturedStages.value
        if (stages.isEmpty()) {
            _snackbarMessage.value = "Capture at least one plant photo first."
            return
        }

        viewModelScope.launch {
            _scannerAnalysisState.value = ScannerAnalysisState.Analyzing
            setSproutReaction(
                SproutMood.THINKING,
                "Examining leaves, undersides, soil surface, and posture with AI Plant Doctor..."
            )
            val bitmaps = mutableMapOf<ScanStage, Bitmap>()
            try {
                withContext(Dispatchers.IO) {
                    stages.forEach { (stage, photo) ->
                        PhotoStorageManager.decodeBitmapFromPath(photo.filePath, 1024)?.let {
                            bitmaps[stage] = it
                        }
                    }
                }
                if (bitmaps.isEmpty()) {
                    throw IllegalStateException("Could not load captured photos for analysis.")
                }

                val linked = _linkedPlantForScan.value
                val analysis = plantDoctor.analyzePlantStages(
                    stageBitmaps = bitmaps,
                    knownPlantName = linked?.name,
                    knownSpecies = linked?.species
                )

                val prevScans = (userProfileState.value as? UiState.Success)?.data?.totalScans ?: 0L
                val stagePaths = stages.mapValues { it.value.filePath }
                val saveResult = repository.saveScanReport(
                    analysis = analysis,
                    plantId = linked?.id ?: "",
                    plantName = linked?.name ?: analysis.identifiedSpecies,
                    stagePaths = stagePaths,
                    previousScanCount = prevScans
                )

                saveResult.onSuccess { (savedScan, reward) ->
                    if (analysis.lowConfidence) {
                        setSproutReaction(
                            SproutMood.CONCERNED,
                            "Confidence was ${analysis.confidencePercent}%. Let's retake a clearer photo in natural light."
                        )
                    } else if (analysis.overallStatus == "attention") {
                        setSproutReaction(
                            SproutMood.CONCERNED,
                            "I noticed a few areas to watch on ${savedScan.plantName}. Let's review the suggestions!"
                        )
                    } else {
                        setSproutReaction(
                            SproutMood.CELEBRATING,
                            "Scan finished! ${analysis.identifiedSpecies} (${analysis.confidencePercent}% visual match)."
                        )
                    }

                    _scannerAnalysisState.value = ScannerAnalysisState.Complete(
                        scan = savedScan,
                        analysis = analysis,
                        xpEarned = reward.xpEarned,
                        tokensEarned = reward.tokensEarned,
                        deduplicated = reward.deduplicated,
                        unlockedAchievementTitle = reward.unlockedAchievement?.title
                    )
                }.onFailure { err ->
                    _scannerAnalysisState.value = ScannerAnalysisState.Error(
                        err.localizedMessage ?: "Analysis completed but failed to save report."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Plant Doctor timed out", e)
                setSproutReaction(SproutMood.CONCERNED, "Analysis took longer than expected. Let's try once more.")
                _scannerAnalysisState.value = ScannerAnalysisState.Error("AI Plant Doctor timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Plant Doctor failed", e)
                setSproutReaction(SproutMood.CONCERNED, "Something interrupted the scan. Please retry.")
                _scannerAnalysisState.value = ScannerAnalysisState.Error(
                    e.localizedMessage ?: "AI Plant Doctor analysis failed."
                )
            } finally {
                bitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
            }
        }
    }

    // --- PLANT MEMORIES & GROWTH COMPARISON ---

    fun saveOriginalGrowthPhoto(
        context: Context,
        plant: PlantProfile?,
        uri: Uri,
        caption: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val savedPath = PhotoStorageManager.copyUriToPermanentStorage(context, uri, "memory")
                val res = repository.saveGrowthPhotoMemory(
                    plantId = plant?.id ?: "",
                    plantName = plant?.name ?: "My Garden",
                    originalPhotoPath = savedPath,
                    caption = caption
                )
                res.onSuccess { reward ->
                    setSproutReaction(SproutMood.HAPPY, "Growth photo saved to Plant Memories!")
                    _snackbarMessage.value = if (reward.xpEarned > 0) {
                        "Growth photo saved (+${reward.xpEarned} XP, +${reward.tokensEarned} Tokens)"
                    } else {
                        "Growth photo saved to Plant Memories."
                    }
                    onComplete()
                }.onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not save memory."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = e.localizedMessage ?: "Failed to import photo."
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun deletePhotoMemory(memory: PhotoMemory) {
        viewModelScope.launch {
            val res = repository.deletePhotoMemory(memory.id)
            res.onSuccess {
                _snackbarMessage.value = "Photo memory deleted."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not delete photo memory."
            }
        }
    }

    fun compareGrowthMemories(earlier: PhotoMemory, later: PhotoMemory) {
        viewModelScope.launch {
            _growthComparisonState.value = UiState.Loading
            setSproutReaction(SproutMood.THINKING, "Comparing ${earlier.plantName}'s growth over time...")
            var b1: Bitmap? = null
            var b2: Bitmap? = null
            try {
                withContext(Dispatchers.IO) {
                    b1 = PhotoStorageManager.decodeBitmapFromPath(earlier.originalPhotoPath, 768)
                    b2 = PhotoStorageManager.decodeBitmapFromPath(later.originalPhotoPath, 768)
                }
                val img1 = b1 ?: throw IllegalStateException("Earlier photo file is unavailable on this device.")
                val img2 = b2 ?: throw IllegalStateException("Later photo file is unavailable on this device.")
                val res = plantDoctor.comparePlantGrowth(
                    plantName = later.plantName,
                    earlierBitmap = img1,
                    laterBitmap = img2,
                    earlierDateLabel = earlier.dateLabel,
                    laterDateLabel = later.dateLabel
                )
                _growthComparisonState.value = UiState.Success(res)
                setSproutReaction(SproutMood.CELEBRATING, "Look how ${later.plantName} has progressed!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Growth comparison failed", e)
                _growthComparisonState.value = UiState.Error(e.localizedMessage ?: "Growth comparison failed.")
            } finally {
                b1?.recycle()
                b2?.recycle()
            }
        }
    }

    fun clearGrowthComparison() {
        _growthComparisonState.value = null
    }

    // --- CINEMATIC PHOTO BOOTH (100 PLANT TOKENS) ---

    fun generateBoothPreview(
        style: PhotoBoothStyle,
        primaryPhotoPath: String,
        secondaryPhotoPath: String?,
        plantName: String,
        caption: String,
        earlierDateLabel: String = "Earlier"
    ) {
        viewModelScope.launch {
            _photoBoothState.value = PhotoBoothUiState.RenderingPreview
            try {
                val rendered = withContext(Dispatchers.Default) {
                    val primary = PhotoStorageManager.decodeBitmapFromPath(primaryPhotoPath, 1024)
                        ?: throw IllegalStateException("Unable to open source photo.")
                    val secondary = secondaryPhotoPath?.takeIf { it.isNotBlank() }?.let {
                        PhotoStorageManager.decodeBitmapFromPath(it, 1024)
                    }
                    val dateLabel = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
                    val result = PhotoBoothCompositor.renderComposition(
                        style = style,
                        primaryPhoto = primary,
                        plantName = plantName,
                        dateLabel = dateLabel,
                        caption = caption,
                        secondaryPhoto = secondary,
                        earlierDateLabel = earlierDateLabel
                    )
                    primary.recycle()
                    secondary?.recycle()
                    result
                }
                _boothPreviewBitmap.value = rendered
                _photoBoothState.value = PhotoBoothUiState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _photoBoothState.value = PhotoBoothUiState.Error(e.localizedMessage ?: "Preview rendering failed.")
            }
        }
    }

    fun confirmPhotoBoothPurchase(
        context: Context,
        plantId: String,
        plantName: String,
        style: PhotoBoothStyle,
        originalPhotoPath: String,
        secondaryPhotoPath: String?,
        caption: String,
        earlierDateLabel: String = "Earlier"
    ) {
        viewModelScope.launch {
            val balance = currentTokens.value
            if (balance < PhotoBoothStyle.TOKEN_COST) {
                setSproutReaction(
                    SproutMood.ENCOURAGING,
                    "You're almost there! Complete a few care tasks or scans to earn ${PhotoBoothStyle.TOKEN_COST - balance} more Plant Tokens."
                )
                _photoBoothState.value = PhotoBoothUiState.InsufficientBalance(balance, PhotoBoothStyle.TOKEN_COST)
                return@launch
            }

            _photoBoothState.value = PhotoBoothUiState.ProcessingPurchase
            var savedEditedPath: String? = null
            try {
                // Step 1: Render full-resolution studio composition BEFORE deducting tokens
                val finalBitmap = withContext(Dispatchers.Default) {
                    val primary = PhotoStorageManager.decodeBitmapFromPath(originalPhotoPath, 1600)
                        ?: throw IllegalStateException("Source photograph could not be read.")
                    val secondary = secondaryPhotoPath?.takeIf { it.isNotBlank() }?.let {
                        PhotoStorageManager.decodeBitmapFromPath(it, 1600)
                    }
                    val dateLabel = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
                    val rendered = PhotoBoothCompositor.renderComposition(
                        style = style,
                        primaryPhoto = primary,
                        plantName = plantName,
                        dateLabel = dateLabel,
                        caption = caption,
                        secondaryPhoto = secondary,
                        earlierDateLabel = earlierDateLabel
                    )
                    primary.recycle()
                    secondary?.recycle()
                    rendered
                }

                savedEditedPath = PhotoStorageManager.saveBitmapToPermanentStorage(
                    context = context,
                    bitmap = finalBitmap,
                    folderName = "photobooth_keepsakes",
                    prefix = style.code
                )
                _boothPreviewBitmap.value = finalBitmap

                // Step 2: Atomic Firestore transaction validating balance >= 100 and saving memory
                val txResult = repository.purchasePhotoBoothCreation(
                    plantId = plantId,
                    plantName = plantName,
                    style = style,
                    originalPhotoPath = originalPhotoPath,
                    editedPhotoPath = savedEditedPath,
                    caption = caption
                )

                txResult.onSuccess { (memId, unlockedAch) ->
                    setSproutReaction(
                        SproutMood.CELEBRATING,
                        "Gorgeous studio keepsake saved to Plant Memories!"
                    )
                    _photoBoothState.value = PhotoBoothUiState.Created(
                        memoryId = memId,
                        editedPath = savedEditedPath,
                        unlockedTitle = unlockedAch?.title
                    )
                    _snackbarMessage.value = buildString {
                        append("Photo Booth keepsake created (-100 Tokens)")
                        if (unlockedAch != null) {
                            append(" • Unlocked: ${unlockedAch.title}!")
                        }
                    }
                }.onFailure { err ->
                    // Recover cleanly: delete unused rendered file if transaction rejected
                    savedEditedPath?.let { runCatching { File(it).delete() } }
                    if (err is InsufficientTokensException) {
                        _photoBoothState.value = PhotoBoothUiState.InsufficientBalance(
                            err.currentBalance,
                            err.required
                        )
                    } else {
                        _photoBoothState.value = PhotoBoothUiState.Error(
                            err.localizedMessage ?: "Purchase could not be completed. Zero tokens were deducted."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                savedEditedPath?.let { runCatching { File(it).delete() } }
                _photoBoothState.value = PhotoBoothUiState.Error(
                    e.localizedMessage ?: "Image processing failed. Zero tokens were deducted."
                )
            }
        }
    }

    fun resetPhotoBoothState() {
        _photoBoothState.value = PhotoBoothUiState.Idle
    }

    // --- PROFILE PREFERENCES ---

    fun savePreferences(displayName: String, remindersEnabled: Boolean, weeklyReviewEnabled: Boolean) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.updateUserPreferences(displayName, remindersEnabled, weeklyReviewEnabled)
            _isSaving.value = false
            res.onSuccess {
                _snackbarMessage.value = "Preferences saved."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to update preferences."
            }
        }
    }

    private fun computeCareTasks(plants: List<PlantProfile>): List<CareTaskItem> {
        val nowMs = System.currentTimeMillis()
        val tasks = mutableListOf<CareTaskItem>()
        for (plant in plants) {
            val lastWaterMs = plant.lastWateredAt?.toDate()?.time ?: plant.createdAt?.toDate()?.time ?: 0L
            val daysSinceWater = if (lastWaterMs > 0L) {
                TimeUnit.MILLISECONDS.toDays(nowMs - lastWaterMs).coerceAtLeast(0L)
            } else {
                plant.wateringIntervalDays
            }

            if (plant.lastWateredAt == null || daysSinceWater >= plant.wateringIntervalDays - 1L) {
                val overdue = plant.lastWateredAt != null && daysSinceWater >= plant.wateringIntervalDays
                val urgency = when {
                    plant.lastWateredAt == null -> "First soil check"
                    overdue -> "Check soil today (${daysSinceWater}d since last)"
                    else -> "Soil check tomorrow"
                }
                tasks.add(
                    CareTaskItem(
                        plant = plant,
                        careType = CareType.WATER,
                        headline = "Check soil for ${plant.name}",
                        soilCheckPrompt = plant.soilCheckGuidance.ifBlank {
                            "Check top 2 inches of soil by hand before watering."
                        },
                        dueUrgency = urgency,
                        overdue = overdue || plant.lastWateredAt == null
                    )
                )
            }

            val lastFertMs = plant.lastFertilizedAt?.toDate()?.time
            if (lastFertMs != null) {
                val daysSinceFert = TimeUnit.MILLISECONDS.toDays(nowMs - lastFertMs)
                if (daysSinceFert >= plant.fertilizingIntervalDays) {
                    tasks.add(
                        CareTaskItem(
                            plant = plant,
                            careType = CareType.FERTILIZE,
                            headline = "Consider feeding ${plant.name}",
                            soilCheckPrompt = "Only fertilize during active growth when soil is lightly moist.",
                            dueUrgency = "${daysSinceFert}d since last feeding",
                            overdue = true
                        )
                    )
                }
            }
        }
        return tasks.sortedByDescending { it.overdue }
    }
}
