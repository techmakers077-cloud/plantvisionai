package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.PlantProfile
import com.example.data.PlantScan
import com.example.data.ScanStage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "PlantDoctorService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class PlantDoctorAnalysis(
    val identifiedSpecies: String,
    val scientificName: String,
    val confidencePercent: Long,
    val lowConfidence: Boolean,
    val overallStatus: String,
    val leafCondition: String,
    val yellowingObservation: String,
    val visibleDamage: String,
    val soilAppearance: String,
    val detectedCategories: List<String>,
    val possibleSymptoms: List<String>,
    val suggestedNextSteps: List<String>,
    val cautionNote: String,
    val recommendedWateringDays: Long,
    val recommendedFertilizingDays: Long,
    val soilCheckGuidance: String
)

data class CareAdviceResult(
    val headline: String,
    val soilCheckInstruction: String,
    val careTips: List<String>,
    val cautionNote: String
)

data class GrowthComparisonResult(
    val summary: String,
    val visibleChanges: List<String>,
    val nextCareFocus: String
)

class PlantDoctorService {

    private val plantReportSchema = Schema.obj(
        properties = mapOf(
            "identifiedSpecies" to Schema.string(description = "Common plant name or 'Uncertain plant' if unclear"),
            "scientificName" to Schema.string(description = "Scientific binomial name if reasonably identifiable, otherwise empty string"),
            "confidencePercent" to Schema.integer(description = "Confidence score from 0 to 100 based strictly on visual evidence"),
            "lowConfidence" to Schema.boolean(description = "True if image is unclear, blurry, too dark, not a plant, or confidence < 65"),
            "overallStatus" to Schema.enumeration(
                values = listOf("healthy", "watch", "attention", "retake_needed"),
                description = "Overall visual condition status"
            ),
            "leafCondition" to Schema.string(description = "Concise visual observation of top and overall leaf appearance"),
            "yellowingObservation" to Schema.string(description = "Specific observation of any visible chlorosis or yellowing"),
            "visibleDamage" to Schema.string(description = "Visible tears, spots, pests, webbing, or wilting on tops/undersides"),
            "soilAppearance" to Schema.string(description = "Strictly visual description of surface soil (e.g., dry-looking, dark/moist-looking, or not visible). NEVER claim to measure actual moisture, nutrients, pH, or root health."),
            "detectedCategories" to Schema.array(
                items = Schema.enumeration(
                    values = listOf(
                        "Healthy leaves",
                        "Yellowing leaves",
                        "Wilted leaves",
                        "Brown spots",
                        "Damaged leaves",
                        "Dry-looking soil",
                        "Moist-looking soil"
                    )
                ),
                description = "Applicable visual categories observed in the photos"
            ),
            "possibleSymptoms" to Schema.array(
                items = Schema.string(),
                description = "Up to 4 cautious, non-definitive possible visual symptoms"
            ),
            "suggestedNextSteps" to Schema.array(
                items = Schema.string(),
                description = "Up to 4 practical, gentle next steps always encouraging physical soil checks before watering"
            ),
            "cautionNote" to Schema.string(description = "Honest disclaimer noting visual limitations and never claiming definitive diagnosis or moisture/pH measurement"),
            "recommendedWateringDays" to Schema.integer(description = "Typical soil-check interval in days (between 2 and 30)"),
            "recommendedFertilizingDays" to Schema.integer(description = "Typical growing-season fertilizing interval in days (between 14 and 90)"),
            "soilCheckGuidance" to Schema.string(description = "Short species-specific instruction on how to check soil by hand before watering")
        )
    )

    private val careAdviceSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Friendly one-line care focus for today"),
            "soilCheckInstruction" to Schema.string(description = "How to physically test soil before deciding whether to water"),
            "careTips" to Schema.array(
                items = Schema.string(),
                description = "3 practical personalized care recommendations"
            ),
            "cautionNote" to Schema.string(description = "Reminder to adapt to indoor humidity, light, and actual soil feel")
        )
    )

    private val growthSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Warm 2-sentence visual comparison between the earlier and newer plant photo"),
            "visibleChanges" to Schema.array(
                items = Schema.string(),
                description = "Up to 3 observable visual changes in foliage, posture, or leaf count"
            ),
            "nextCareFocus" to Schema.string(description = "One gentle care focus for continued healthy growth")
        )
    )

    private val doctorSystemInstruction = content {
        text(
            """
            You are PlantVision AI's modular botanical vision analyst (Plant Doctor).
            Analyze the user's guided photographs across plant identification, visible leaf health,
            visible damage/pest indicators, and surface soil appearance.
            STRICT SCIENTIFIC HONESTY RULES:
            1. NEVER present uncertain predictions as definitive medical/botanical diagnoses. Use cautious language ("appears", "may suggest", "visible signs of").
            2. NEVER claim that a camera photograph can measure actual soil moisture, nutrients, pH, or hidden root health. Only describe how the surface looks ("dry-looking", "dark/moist-looking") and always advise physical finger-checking.
            3. If photos are blurry, too dark, obstructed, do not clearly show a plant, or your confidence is below 65%, set lowConfidence = true, overallStatus = "retake_needed", and politely ask for a clearer photo in natural light.
            4. Keep every response concise, calm, encouraging, and grounded only in what is genuinely visible in the provided image(s).
            """.trimIndent()
        )
    }

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        systemInstruction: Content? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstruction
    )

    private val primaryDoctorModel by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, plantReportSchema, doctorSystemInstruction)
    }
    private val fallbackDoctorModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, plantReportSchema, doctorSystemInstruction)
    }

    private val primaryCareModel by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, careAdviceSchema, doctorSystemInstruction)
    }
    private val fallbackCareModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, careAdviceSchema, doctorSystemInstruction)
    }

    private val primaryGrowthModel by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, growthSchema, doctorSystemInstruction)
    }
    private val fallbackGrowthModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, growthSchema, doctorSystemInstruction)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: Content
    ): String {
        val runStream: suspend (GenerativeModel) -> String = { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { runStream(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fallback) }
    }

    suspend fun analyzePlantStages(
        stageBitmaps: Map<ScanStage, Bitmap>,
        knownPlantName: String? = null,
        knownSpecies: String? = null
    ): PlantDoctorAnalysis {
        require(stageBitmaps.isNotEmpty()) { "At least one plant photograph is required for analysis." }

        val prompt = content {
            val contextHint = buildString {
                append("Analyze the guided plant inspection photographs below.")
                if (!knownPlantName.isNullOrBlank()) {
                    append(" User's plant name: $knownPlantName.")
                }
                if (!knownSpecies.isNullOrBlank()) {
                    append(" User believes species may be: $knownSpecies (verify visually).")
                }
                append(" Evaluate each captured stage carefully and return structured JSON.")
            }
            text(contextHint)

            ScanStage.entries.forEach { stage ->
                val bmp = stageBitmaps[stage]
                if (bmp != null) {
                    text("STAGE ${stage.index + 1} - ${stage.title} (${stage.subtitle}):")
                    image(bmp)
                }
            }
        }

        val rawJson = streamJsonWithFallback(primaryDoctorModel, fallbackDoctorModel, prompt)
        if (rawJson.isBlank()) {
            throw IllegalStateException("AI Plant Doctor returned an empty response.")
        }

        val json = JSONObject(rawJson)
        val confidence = json.optInt("confidencePercent", 50).toLong().coerceIn(0L, 100L)
        val lowConf = json.optBoolean("lowConfidence", confidence < 65L) || confidence < 65L
        val rawStatus = json.optString("overallStatus", if (lowConf) "retake_needed" else "healthy")
        val safeStatus = if (rawStatus in listOf("healthy", "watch", "attention", "retake_needed")) {
            if (lowConf) "retake_needed" else rawStatus
        } else {
            if (lowConf) "retake_needed" else "watch"
        }

        fun JSONObject.optStringList(key: String, max: Int = 10): List<String> {
            val arr = optJSONArray(key) ?: return emptyList()
            return (0 until minOf(arr.length(), max)).mapNotNull { i ->
                arr.optString(i).takeIf { it.isNotBlank() }
            }
        }

        return PlantDoctorAnalysis(
            identifiedSpecies = json.optString("identifiedSpecies", "Unidentified Plant").take(120).ifBlank { "Unidentified Plant" },
            scientificName = json.optString("scientificName", "").take(120),
            confidencePercent = confidence,
            lowConfidence = lowConf,
            overallStatus = safeStatus,
            leafCondition = json.optString("leafCondition", "Visible leaf texture reviewed.").take(400),
            yellowingObservation = json.optString("yellowingObservation", "No prominent yellowing noted.").take(300),
            visibleDamage = json.optString("visibleDamage", "No significant damage observed.").take(300),
            soilAppearance = json.optString("soilAppearance", "Soil surface was not clearly visible in this capture.").take(300),
            detectedCategories = json.optStringList("detectedCategories", 7),
            possibleSymptoms = json.optStringList("possibleSymptoms", 6),
            suggestedNextSteps = json.optStringList("suggestedNextSteps", 6).ifEmpty {
                listOf("Check the top 2 inches of soil by hand before watering.")
            },
            cautionNote = json.optString(
                "cautionNote",
                "Visual observations only — cameras cannot measure actual soil moisture, nutrients, pH, or root health."
            ).take(300),
            recommendedWateringDays = json.optInt("recommendedWateringDays", 7).toLong().coerceIn(2L, 30L),
            recommendedFertilizingDays = json.optInt("recommendedFertilizingDays", 30).toLong().coerceIn(14L, 90L),
            soilCheckGuidance = json.optString(
                "soilCheckGuidance",
                "Press a finger 1-2 inches into the potting mix before watering."
            ).take(400)
        )
    }

    suspend fun generateCareRecommendation(
        plant: PlantProfile,
        latestScan: PlantScan?,
        userObservation: String
    ): CareAdviceResult {
        val prompt = content {
            text(
                """
                Provide mindful, species-aware care guidance for this houseplant:
                - Name: ${plant.name}
                - Species: ${plant.species} (${plant.scientificName})
                - Location: ${plant.location}
                - Typical soil-check rhythm: every ${plant.wateringIntervalDays} days
                - Latest visible health status: ${plant.healthStatus}
                - Latest scan notes: ${latestScan?.leafCondition ?: "No scan yet"} / ${latestScan?.soilAppearance ?: "No soil photo yet"}
                - User's current observation: ${userObservation.ifBlank { "Routine check-in" }}
                Never tell the user to blindly water on a fixed schedule — always guide them to verify actual soil feel first.
                """.trimIndent()
            )
        }

        val rawJson = streamJsonWithFallback(primaryCareModel, fallbackCareModel, prompt)
        if (rawJson.isBlank()) {
            throw IllegalStateException("AI Care Advisor returned an empty response.")
        }
        val json = JSONObject(rawJson)
        val tipsArr = json.optJSONArray("careTips")
        val tips = if (tipsArr != null) {
            (0 until minOf(tipsArr.length(), 4)).mapNotNull { tipsArr.optString(it).takeIf { s -> s.isNotBlank() } }
        } else {
            emptyList()
        }

        return CareAdviceResult(
            headline = json.optString("headline", "Check soil and light balance for ${plant.name}"),
            soilCheckInstruction = json.optString("soilCheckInstruction", plant.soilCheckGuidance),
            careTips = tips.ifEmpty { listOf("Check the top 2 inches of soil before watering.") },
            cautionNote = json.optString("cautionNote", "Adjust watering based on indoor humidity, temperature, and season.")
        )
    }

    suspend fun comparePlantGrowth(
        plantName: String,
        earlierBitmap: Bitmap,
        laterBitmap: Bitmap,
        earlierDateLabel: String,
        laterDateLabel: String
    ): GrowthComparisonResult {
        val prompt = content {
            text("Compare the visible growth and posture of $plantName between $earlierDateLabel (Photo 1) and $laterDateLabel (Photo 2). Stay strictly grounded in visible differences.")
            text("Photo 1 ($earlierDateLabel):")
            image(earlierBitmap)
            text("Photo 2 ($laterDateLabel):")
            image(laterBitmap)
        }

        val rawJson = streamJsonWithFallback(primaryGrowthModel, fallbackGrowthModel, prompt)
        if (rawJson.isBlank()) {
            throw IllegalStateException("Growth comparison returned an empty response.")
        }
        val json = JSONObject(rawJson)
        val arr = json.optJSONArray("visibleChanges")
        val changes = if (arr != null) {
            (0 until minOf(arr.length(), 4)).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        } else {
            emptyList()
        }

        return GrowthComparisonResult(
            summary = json.optString("summary", "Both photos capture $plantName across time."),
            visibleChanges = changes,
            nextCareFocus = json.optString("nextCareFocus", "Continue checking soil moisture by hand and rotating for even light.")
        )
    }
}
