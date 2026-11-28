package com.example.data.ai

import android.util.Log
import com.example.data.model.BreedMatchRecommendation
import com.example.data.model.BreedSuggestionAnalysis
import com.example.data.model.GeminiCompatibilityInsight
import com.example.data.model.NearbyPetCandidate
import com.example.data.model.PetActivityLog
import com.example.data.model.PetProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

object GeminiPlaydateAdvisor {
    private const val TAG = "GeminiPlaydateAdvisor"

    private val breedSuggestionSchema = Schema.obj(
        properties = mapOf(
            "petName" to Schema.string("The pet name analyzed"),
            "analyzedEnergy" to Schema.string("Summary of pet's energy and stamina profile"),
            "analyzedPlayStyleSummary" to Schema.string("Summary of how this pet plays and interacts"),
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "breedName" to Schema.string("Dog breed name that complements this pet"),
                        "compatibilityScore" to Schema.integer("Compatibility score between 70 and 99"),
                        "complementaryReason" to Schema.string("Why this breed matches energy and temperament"),
                        "sharedPlayStyles" to Schema.array(
                            items = Schema.string(),
                            description = "Activities and play styles they both excel at"
                        ),
                        "idealParkSetting" to Schema.string("Ideal park layout or setting for this playdate"),
                        "introductionTip" to Schema.string("Actionable first-introduction tip for owners")
                    )
                ),
                description = "List of 4 to 6 compatible dog breeds for playdates"
            )
        )
    )

    private val compatibilitySchema = Schema.obj(
        properties = mapOf(
            "targetPetId" to Schema.string("ID of the target pet"),
            "score" to Schema.integer("Compatibility score between 60 and 99"),
            "headline" to Schema.string("Catchy playdate headline"),
            "summary" to Schema.string("Personalized explanation of why these two pets are a great match"),
            "matchedTraits" to Schema.array(
                items = Schema.string(),
                description = "Key matched traits or complementary strengths"
            ),
            "meetupTip" to Schema.string("Practical safety or introduction advice for their playdate")
        )
    )

    private val breedModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = breedSuggestionSchema
            }
        )
    }

    private val compatibilityModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = compatibilitySchema
            }
        )
    }

    suspend fun suggestCompatibleBreeds(
        pet: PetProfile,
        recentLogs: List<PetActivityLog>
    ): BreedSuggestionAnalysis {
        val petName = pet.name.ifBlank { "My Dog" }
        val breed = pet.breed.ifBlank { "Mixed Breed" }
        val size = pet.size
        val energy = pet.energyLevel
        val ageYears = pet.resolvedAgeYears()
        val activities = pet.activities.joinToString(", ").ifBlank { "Off-Leash Play, Fetch" }
        val playStyles = pet.favoredPlayStyles.joinToString(", ").ifBlank { "Chase, Fetch" }
        val bio = pet.bio.ifBlank { "Friendly neighborhood pup looking for park buddies." }

        val logsSummary = if (recentLogs.isNotEmpty()) {
            val avgDuration = recentLogs.map { it.durationMinutes }.average().toInt()
            val topActivity = recentLogs.groupBy { it.activityType }.maxByOrNull { it.value.size }?.key ?: "Walk"
            "Logged recent activities: top activity $topActivity, average session ${avgDuration}m across ${recentLogs.size} logs."
        } else {
            "No activity logs recorded yet."
        }

        val prompt = """
            You are an expert canine behavioral specialist and dog playdate coordinator.
            Analyze the following dog's activity levels, energy profile, and temperament data:
            - Name: $petName
            - Breed: $breed
            - Age: $ageYears years
            - Size: $size
            - Energy Level: $energy
            - Favorite Activities: $activities
            - Favored Play Styles: $playStyles
            - Bio / Greeting Style: $bio
            - Activity History: $logsSummary

            Suggest 4 to 6 specific dog breeds that have complementary temperaments, matching energy tiers, and harmonious play styles for safe, fun park playdates with $petName. Include realistic compatibility scores (70-99), clear behavioral reasons, shared play styles, ideal park settings (e.g. fenced lawn, perimeter trail, double-gated run), and a safety introduction tip.
        """.trimIndent()

        return try {
            val response = withTimeout(60_000L) {
                breedModel.generateContent(prompt)
            }
            val jsonText = response.text ?: throw IllegalStateException("Gemini returned empty response.")
            val root = JSONObject(jsonText)
            val recommendationsArray = root.optJSONArray("recommendations") ?: org.json.JSONArray()
            val recommendations = mutableListOf<BreedMatchRecommendation>()
            for (i in 0 until recommendationsArray.length()) {
                val item = recommendationsArray.getJSONObject(i)
                val stylesArray = item.optJSONArray("sharedPlayStyles") ?: org.json.JSONArray()
                val styles = (0 until stylesArray.length()).map { stylesArray.getString(it) }
                recommendations.add(
                    BreedMatchRecommendation(
                        breedName = item.optString("breedName", "Friendly Breed"),
                        compatibilityScore = item.optInt("compatibilityScore", 88).coerceIn(60, 99),
                        complementaryReason = item.optString("complementaryReason", "Matches energy and greeting style."),
                        sharedPlayStyles = styles.ifEmpty { listOf("Off-Leash Play", "Chase") },
                        idealParkSetting = item.optString("idealParkSetting", "Fenced open lawn"),
                        introductionTip = item.optString("introductionTip", "Start with a 5-minute parallel walk.")
                    )
                )
            }

            BreedSuggestionAnalysis(
                petName = root.optString("petName", petName),
                analyzedEnergy = root.optString("analyzedEnergy", "$energy energy profile"),
                analyzedPlayStyleSummary = root.optString("analyzedPlayStyleSummary", "Enjoys $playStyles with friendly peers."),
                recommendations = recommendations
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini breed suggestion timed out", e)
            throw IllegalStateException("Breed compatibility analysis timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini breed suggestion failed", e)
            throw e
        }
    }

    suspend fun analyzePetCompatibility(
        myPet: PetProfile?,
        targetPet: NearbyPetCandidate
    ): GeminiCompatibilityInsight {
        val myName = myPet?.name?.ifBlank { "My Dog" } ?: "My Dog"
        val myBreed = myPet?.breed?.ifBlank { "Mixed Breed" } ?: "Friendly Pup"
        val myEnergy = myPet?.energyLevel ?: "MODERATE"
        val myActivities = myPet?.activities?.joinToString(", ") ?: "Off-Leash Play"
        val myPlayStyles = myPet?.favoredPlayStyles?.joinToString(", ") ?: "Chase, Fetch"
        val myBio = myPet?.bio ?: "Excited for park playdates."

        val targetName = targetPet.name
        val targetBreed = targetPet.breed
        val targetEnergy = targetPet.energyLevel.name
        val targetActivities = targetPet.activities.joinToString(", ")
        val targetPlayStyles = targetPet.favoredPlayStyles.joinToString(", ")
        val targetBio = targetPet.bio

        val prompt = """
            You are a certified pet matchmaker.
            Analyze the compatibility between these two dogs for a local park playdate:
            Dog 1:
            - Name: $myName ($myBreed, age: ${myPet?.resolvedAgeYears() ?: 2}y)
            - Energy: $myEnergy
            - Activities: $myActivities
            - Favored Play Styles: $myPlayStyles
            - Bio: $myBio

            Dog 2:
            - Name: $targetName ($targetBreed, age: ${targetPet.ageYears}y)
            - Energy: $targetEnergy
            - Activities: $targetActivities
            - Favored Play Styles: $targetPlayStyles
            - Bio: $targetBio

            Target Pet ID: ${targetPet.id}

            Provide a realistic compatibility score (60-99), a punchy headline, a personalized summary explaining why their play styles & energy complement each other, key matched traits, and practical meetup advice.
        """.trimIndent()

        return try {
            val response = withTimeout(60_000L) {
                compatibilityModel.generateContent(prompt)
            }
            val jsonText = response.text ?: throw IllegalStateException("Gemini returned empty response.")
            val root = JSONObject(jsonText)
            val traitsArray = root.optJSONArray("matchedTraits") ?: org.json.JSONArray()
            val traits = (0 until traitsArray.length()).map { traitsArray.getString(it) }

            GeminiCompatibilityInsight(
                targetPetId = root.optString("targetPetId", targetPet.id),
                score = root.optInt("score", 90).coerceIn(60, 99),
                headline = root.optString("headline", "High Energy & Shared Play Style"),
                summary = root.optString("summary", "Both pups share complementary energy and play styles."),
                matchedTraits = traits.ifEmpty { listOf("Shared Energy", "Compatible Play Style") },
                meetupTip = root.optString("meetupTip", "Begin with a short parallel walk along the park perimeter.")
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini compatibility analysis timed out", e)
            throw IllegalStateException("Compatibility analysis timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini compatibility analysis failed", e)
            throw e
        }
    }
}
