package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class SproutMood(val code: String, val label: String) {
    IDLE("idle", "Calm & Breathing"),
    HAPPY("happy", "Happy"),
    CURIOUS("curious", "Curious"),
    THINKING("thinking", "Thinking"),
    CELEBRATING("celebrating", "Celebrating"),
    CONCERNED("concerned", "Concerned"),
    SLEEPING("sleeping", "Resting"),
    ENCOURAGING("encouraging", "Encouraging");

    companion object {
        fun fromCode(raw: String?): SproutMood =
            entries.firstOrNull { it.code == raw } ?: IDLE
    }
}

enum class PlantHealthStatus(val code: String, val label: String) {
    HEALTHY("healthy", "Thriving"),
    WATCH("watch", "Monitor"),
    ATTENTION("attention", "Needs Care"),
    UNKNOWN("unknown", "Not Scanned");

    companion object {
        fun fromCode(raw: String?): PlantHealthStatus =
            entries.firstOrNull { it.code == raw } ?: UNKNOWN
    }
}

enum class ScanStage(
    val index: Int,
    val title: String,
    val subtitle: String,
    val tip: String
) {
    TOP_LEAVES(
        index = 0,
        title = "Top Leaves",
        subtitle = "Capture overall leaf condition",
        tip = "Hold camera 15-25 cm above sunlit leaves with even light."
    ),
    LEAF_UNDERSIDE(
        index = 1,
        title = "Leaf Underside",
        subtitle = "Check for pests, spots & marks",
        tip = "Gently tilt one leaf to reveal the veins and underside clearly."
    ),
    SOIL(
        index = 2,
        title = "Soil Surface",
        subtitle = "Examine visible soil appearance",
        tip = "Aim down into the pot to show soil texture and top layer."
    ),
    WHOLE_PLANT(
        index = 3,
        title = "Whole Plant",
        subtitle = "Capture full structure & posture",
        tip = "Step back slightly so the entire canopy and pot are framed."
    )
}

enum class CareType(val code: String, val label: String, val xpReward: Long, val tokenReward: Long) {
    WATER("water", "Watered", 15L, 15L),
    FERTILIZE("fertilize", "Fertilized", 15L, 20L),
    MIST("mist", "Misted Foliage", 15L, 10L),
    PRUNE("prune", "Pruned", 15L, 15L),
    REPOT("repot", "Repotted", 20L, 25L),
    SOIL_CHECK("soil_check", "Soil Check", 15L, 15L),
    WEEKLY_REVIEW("weekly_review", "Weekly Plant Review", 40L, 35L);

    companion object {
        fun fromCode(raw: String?): CareType =
            entries.firstOrNull { it.code == raw } ?: WATER
    }
}

enum class PhotoBoothStyle(
    val code: String,
    val title: String,
    val subtitle: String,
    val requiresTwoPhotos: Boolean = false
) {
    MODERN_CINEMATIC(
        code = "modern_cinematic",
        title = "Modern Cinematic",
        subtitle = "Widescreen matte letterbox & warm shadows"
    ),
    FOUR_FRAME_STRIP(
        code = "four_frame_strip",
        title = "4-Frame Photo Strip",
        subtitle = "Classic vertical studio booth strip"
    ),
    BOTANICAL_EDITORIAL(
        code = "botanical_editorial",
        title = "Botanical Editorial",
        subtitle = "Warm cream conservatory plate & specimen frame"
    ),
    FILM_INSPIRED(
        code = "film_inspired",
        title = "35mm Film Frame",
        subtitle = "Analog sprocket frame with warm amber grain"
    ),
    MINIMALIST_STUDIO(
        code = "minimalist_studio",
        title = "Minimalist Studio",
        subtitle = "Gallery portrait mat with crisp museum typography"
    ),
    GROWTH_COMPARISON(
        code = "growth_comparison",
        title = "Growth Comparison",
        subtitle = "Side-by-side Then & Now botanical study",
        requiresTwoPhotos = true
    );

    companion object {
        const val TOKEN_COST = 100L
        fun fromCode(raw: String?): PhotoBoothStyle? =
            entries.firstOrNull { it.code == raw }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Plant Keeper",
    val email: String = "",
    val photoUrl: String? = null,
    val xpBalance: Long = 0L,
    val tokenBalance: Long = 50L,
    val totalScans: Long = 0L,
    val totalCareActions: Long = 0L,
    val totalPhotoCreations: Long = 0L,
    val mascotMood: String = SproutMood.ENCOURAGING.code,
    val mascotMessage: String = "Welcome back! Ready to check on your garden?",
    val remindersEnabled: Boolean = true,
    val weeklyReviewEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlantProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val species: String = "",
    val scientificName: String = "",
    val location: String = "Bright Window",
    val healthStatus: String = PlantHealthStatus.UNKNOWN.code,
    val wateringIntervalDays: Long = 7L,
    val fertilizingIntervalDays: Long = 30L,
    val soilCheckGuidance: String = "Feel the top 2 inches of soil before watering — only water when dry to the touch.",
    val notes: String = "",
    val mainPhotoPath: String = "",
    val lastWateredAt: Timestamp? = null,
    val lastFertilizedAt: Timestamp? = null,
    val lastScannedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlantScan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val plantId: String = "",
    val plantName: String = "",
    val identifiedSpecies: String = "",
    val confidencePercent: Long = 0L,
    val lowConfidence: Boolean = false,
    val overallStatus: String = "healthy",
    val leafCondition: String = "",
    val yellowingObservation: String = "",
    val visibleDamage: String = "",
    val soilAppearance: String = "",
    val detectedCategories: List<String> = emptyList(),
    val possibleSymptoms: List<String> = emptyList(),
    val suggestedNextSteps: List<String> = emptyList(),
    val cautionNote: String = "Visual AI observation only. Cameras cannot measure actual soil moisture, nutrients, pH, or root health.",
    val topLeafPhotoPath: String = "",
    val undersidePhotoPath: String = "",
    val soilPhotoPath: String = "",
    val wholePlantPhotoPath: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CareLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val plantId: String = "",
    val plantName: String = "",
    val careType: String = CareType.WATER.code,
    val soilObservation: String = "",
    val notes: String = "",
    val xpAwarded: Long = 0L,
    val tokensAwarded: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class XpTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actionType: String = "care_activity",
    val description: String = "",
    val amount: Long = 0L,
    val dedupKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TokenTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val direction: String = "earn",
    val reason: String = "",
    val amount: Long = 0L,
    val balanceAfter: Long = 0L,
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserAchievement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val title: String = "",
    val description: String = "",
    val xpBonus: Long = 0L,
    val tokenBonus: Long = 0L,
    @ServerTimestamp val unlockedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PhotoMemory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val plantId: String = "",
    val plantName: String = "",
    val caption: String = "",
    val styleCode: String = "original",
    val originalPhotoPath: String = "",
    val editedPhotoPath: String = "",
    val photoBoothCreation: Boolean = false,
    val tokenCost: Long = 0L,
    val dateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CareTaskItem(
    val plant: PlantProfile,
    val careType: CareType,
    val headline: String,
    val soilCheckPrompt: String,
    val dueUrgency: String,
    val overdue: Boolean
)

data class AchievementSpec(
    val code: String,
    val title: String,
    val description: String,
    val xpBonus: Long,
    val tokenBonus: Long
)

object AchievementCatalog {
    val all: List<AchievementSpec> = listOf(
        AchievementSpec(
            code = "first_sprout",
            title = "First Sprout",
            description = "Registered your first plant in My Garden",
            xpBonus = 20L,
            tokenBonus = 25L
        ),
        AchievementSpec(
            code = "botanical_detective",
            title = "Botanical Detective",
            description = "Completed your first guided 4-stage AI plant scan",
            xpBonus = 25L,
            tokenBonus = 30L
        ),
        AchievementSpec(
            code = "mindful_caretaker",
            title = "Mindful Caretaker",
            description = "Logged 3 soil-checked care activities",
            xpBonus = 30L,
            tokenBonus = 35L
        ),
        AchievementSpec(
            code = "growing_sanctuary",
            title = "Growing Sanctuary",
            description = "Nurture 3 or more plants in your personal garden",
            xpBonus = 35L,
            tokenBonus = 40L
        ),
        AchievementSpec(
            code = "studio_botanist",
            title = "Studio Botanist",
            description = "Created your first Cinematic Photo Booth keepsake",
            xpBonus = 30L,
            tokenBonus = 20L
        ),
        AchievementSpec(
            code = "weekly_steward",
            title = "Weekly Steward",
            description = "Completed a mindful weekly plant review",
            xpBonus = 25L,
            tokenBonus = 30L
        )
    )
}

data class XpMilestone(
    val targetXp: Long,
    val title: String,
    val gardenPerk: String
)

object XpMilestones {
    val all: List<XpMilestone> = listOf(
        XpMilestone(50L, "Seedling Keeper", "Wildflowers bloom along your garden shelf"),
        XpMilestone(150L, "Sunlit Gardener", "A monarch butterfly visits your conservatory"),
        XpMilestone(300L, "Botanical Curator", "Trailing sage vines frame your hero garden"),
        XpMilestone(600L, "Conservatory Steward", "Golden morning fireflies & full bloom")
    )
}
