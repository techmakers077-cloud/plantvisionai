package com.example.data

import com.example.ai.PlantDoctorAnalysis
import kotlinx.coroutines.flow.Flow

interface PlantVisionDataSource {
    fun observeUserProfile(userId: String): Flow<UserProfile?>
    fun observePlants(userId: String): Flow<List<PlantProfile>>
    fun observeScans(userId: String): Flow<List<PlantScan>>
    fun observeCareLogs(userId: String): Flow<List<CareLog>>
    fun observeXpTransactions(userId: String): Flow<List<XpTransaction>>
    fun observeTokenTransactions(userId: String): Flow<List<TokenTransaction>>
    fun observeAchievements(userId: String): Flow<List<UserAchievement>>
    fun observePhotoMemories(userId: String): Flow<List<PhotoMemory>>

    suspend fun ensureUserProfile(
        displayName: String,
        email: String,
        photoUrl: String?
    ): Result<Unit>

    suspend fun updateUserPreferences(
        displayName: String,
        remindersEnabled: Boolean,
        weeklyReviewEnabled: Boolean
    ): Result<Unit>

    suspend fun updateMascotState(mood: SproutMood, message: String): Result<Unit>

    suspend fun addPlant(
        name: String,
        species: String,
        scientificName: String,
        location: String,
        wateringIntervalDays: Long,
        fertilizingIntervalDays: Long,
        soilCheckGuidance: String,
        notes: String,
        mainPhotoPath: String,
        healthStatus: PlantHealthStatus = PlantHealthStatus.UNKNOWN,
        existingPlantCount: Int
    ): Result<Pair<String, RewardOutcome>>

    suspend fun updatePlant(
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
    ): Result<Unit>

    suspend fun deletePlant(plantId: String): Result<Unit>

    suspend fun saveScanReport(
        analysis: PlantDoctorAnalysis,
        plantId: String,
        plantName: String,
        stagePaths: Map<ScanStage, String>,
        previousScanCount: Long
    ): Result<Pair<PlantScan, RewardOutcome>>

    suspend fun logCareActivity(
        plant: PlantProfile,
        careType: CareType,
        soilObservation: String,
        notes: String,
        previousCareCount: Long
    ): Result<RewardOutcome>

    suspend fun saveGrowthPhotoMemory(
        plantId: String,
        plantName: String,
        originalPhotoPath: String,
        caption: String
    ): Result<RewardOutcome>

    suspend fun purchasePhotoBoothCreation(
        plantId: String,
        plantName: String,
        style: PhotoBoothStyle,
        originalPhotoPath: String,
        editedPhotoPath: String,
        caption: String
    ): Result<Pair<String, AchievementSpec?>>

    suspend fun deletePhotoMemory(memoryId: String): Result<Unit>
}
