package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "AiCoachRepository"

class AiCoachRepository {

    private val skillQuizSchema = Schema.obj(
        properties = mapOf(
            "skillLevel" to Schema.double(description = "Calibrated racket sports rating between 1.0 and 7.0"),
            "skillTier" to Schema.string(description = "Short tier label like Rookie, Club Player, Intermediate+, Advanced, Competitive Pro"),
            "insight" to Schema.string(description = "Concise 1-2 sentence assessment of the player's current level"),
            "strength" to Schema.string(description = "Primary on-court strength in 4-8 words"),
            "focusArea" to Schema.string(description = "Top technical focus area in 4-8 words")
        )
    )

    private val postMatchSchema = Schema.obj(
        properties = mapOf(
            "newSkillLevel" to Schema.double(description = "Updated rating between 1.0 and 7.0"),
            "delta" to Schema.double(description = "Rating change, positive for gains and negative for drops"),
            "skillTier" to Schema.string(description = "Updated tier label"),
            "feedback" to Schema.string(description = "Concise 1-2 sentence coaching explanation of the rating shift")
        )
    )

    private val matchmakerSchema = Schema.obj(
        properties = mapOf(
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "matchId" to Schema.string(description = "Exact matchId from the provided list"),
                        "compatibilityPercent" to Schema.integer(description = "Compatibility score from 65 to 99"),
                        "headline" to Schema.string(description = "Punchy 3-6 word headline like Prime Evening Padel Fit"),
                        "reasoning" to Schema.string(description = "1-2 concise sentences explaining skill, sport, and pace fit")
                    )
                ),
                description = "Top 1 to 3 ranked open matches for this player"
            )
        )
    )

    private val skillQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = skillQuizSchema
            }
        )
    }

    private val postMatchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = postMatchSchema
            }
        )
    }

    private val matchmakerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = matchmakerSchema
            }
        )
    }

    private val chatModel by lazy {
        Firebase.ai.generativeModel(modelName = "gemini-3.8-flash")
    }

    suspend fun estimateSkillFromQuiz(
        sport: SportType,
        playStyle: PlayStyle,
        answers: Map<String, String>
    ): Result<SkillEstimateResult> {
        return try {
            val formattedAnswers = answers.entries.joinToString("\n") { (q, a) -> "- $q: $a" }
            val prompt = """
                You are an expert racket sports rating certifier (Playtomic 1.0–7.0 scale) for ${sport.displayName}.
                Evaluate this player's onboarding assessment and return a realistic calibrated skill rating.
                Play style: ${playStyle.displayName} (${playStyle.subtitle})
                Quiz responses:
                $formattedAnswers
                Scale guide: 1.0-1.9 Beginner, 2.0-2.9 Club Player, 3.0-3.9 Intermediate/Intermediate+, 4.0-4.9 Advanced, 5.0-5.9 Competitive Pro, 6.0-7.0 Elite Tour.
                Return precise 2-decimal skillLevel (e.g. 3.25).
            """.trimIndent()

            val response = withTimeout(60_000L) {
                skillQuizModel.generateContent(prompt)
            }
            val rawJson = response.text ?: throw IllegalStateException("AI returned an empty skill estimate.")
            val json = JSONObject(rawJson)
            val rating = json.optDouble("skillLevel", 3.0).coerceIn(1.0, 7.0)
            Result.success(
                SkillEstimateResult(
                    skillLevel = rating,
                    skillTier = json.optString("skillTier", skillTierForRating(rating)),
                    insight = json.optString("insight", "Solid foundational rally control ready for club match play."),
                    strength = json.optString("strength", "Consistent baseline rallies"),
                    focusArea = json.optString("focusArea", "Net transition & lob depth")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Skill quiz evaluation timed out", e)
            Result.failure(Exception("AI Skill Estimator timed out after 60s. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Skill quiz evaluation failed", e)
            Result.failure(Exception(formatAiError(e, "Failed to estimate skill level.")))
        }
    }

    private fun formatAiError(e: Exception, fallback: String): String {
        val raw = e.localizedMessage ?: return fallback
        return if (raw.contains("prepayment credits", ignoreCase = true) || raw.contains("billing", ignoreCase = true)) {
            "Gemini AI prepayment credits are depleted for this project. Top up credits at https://ai.studio/projects, then tap Retry."
        } else {
            raw
        }
    }

    suspend fun recalibrateSkillAfterMatch(
        profile: UserProfile,
        match: CourtMatch,
        won: Boolean,
        scoreSummary: String
    ): Result<PostMatchRatingResult> {
        return try {
            val avgMatchLevel = (match.minSkill + match.maxSkill) / 2.0
            val prompt = """
                You are a racket sports ELO / Playtomic rating engine (1.0–7.0 scale).
                Calculate the player's updated rating after this ${match.sportEnum.displayName} match.
                Current rating: ${"%.2f".format(profile.skillLevel)} (${profile.skillTier})
                Career W-L: ${profile.wins}-${profile.losses}
                Match level range: ${"%.1f".format(match.minSkill)}-${"%.1f".format(match.maxSkill)} (avg ${"%.2f".format(avgMatchLevel)})
                Outcome: ${if (won) "WIN" else "LOSS"}
                Score: $scoreSummary
                Rules: A single match adjusts rating realistically by 0.04 to 0.25 (larger gain when beating higher-rated opponents, modest drop on close losses).
            """.trimIndent()

            val response = withTimeout(60_000L) {
                postMatchModel.generateContent(prompt)
            }
            val rawJson = response.text ?: throw IllegalStateException("AI returned an empty post-match rating.")
            val json = JSONObject(rawJson)
            val newLevel = json.optDouble("newSkillLevel", profile.skillLevel).coerceIn(1.0, 7.0)
            val delta = json.optDouble("delta", newLevel - profile.skillLevel)
            Result.success(
                PostMatchRatingResult(
                    newSkillLevel = newLevel,
                    delta = delta,
                    skillTier = json.optString("skillTier", skillTierForRating(newLevel)),
                    feedback = json.optString("feedback", "Rating adjusted based on opponent tier and set margin.")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Post-match rating timed out", e)
            Result.failure(Exception("AI rating update timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Post-match rating failed", e)
            Result.failure(Exception(formatAiError(e, "Failed to recalculate skill rating.")))
        }
    }

    suspend fun recommendOpenMatches(
        profile: UserProfile,
        openMatches: List<CourtMatch>
    ): Result<List<AiMatchRecommendation>> {
        if (openMatches.isEmpty()) return Result.success(emptyList())
        return try {
            val matchCatalog = openMatches.joinToString("\n") { m ->
                "matchId=${m.id} | sport=${m.sport} | club=${m.clubName} | date=${m.dateKey} at ${formatHourSlot(m.startHour.toInt())} | skill=${m.minSkill}-${m.maxSkill} | spots=${m.players.size}/${m.maxPlayers} | splitPrice=$${"%.2f".format(m.pricePerPlayer)}"
            }
            val prompt = """
                You are CourtPulse's AI Matchmaker. Rank the best open matches (up to 3) for this player.
                Player: ${profile.displayName}
                Preferred Sport: ${profile.sportEnum.displayName}
                Skill Level: ${"%.2f".format(profile.skillLevel)} (${profile.skillTier})
                Play Style: ${profile.styleEnum.displayName} (${profile.styleEnum.subtitle})
                Location: ${profile.location}

                Available Open Matches:
                $matchCatalog

                Only return matchIds that appear verbatim above.
            """.trimIndent()

            val response = withTimeout(60_000L) {
                matchmakerModel.generateContent(prompt)
            }
            val rawJson = response.text ?: throw IllegalStateException("AI Matchmaker returned empty response.")
            val json = JSONObject(rawJson)
            val arr = json.optJSONArray("recommendations")
            val validIds = openMatches.map { it.id }.toSet()
            val results = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.getJSONObject(i)
                        val id = item.optString("matchId")
                        if (id in validIds) {
                            add(
                                AiMatchRecommendation(
                                    matchId = id,
                                    compatibilityPercent = item.optInt("compatibilityPercent", 88).coerceIn(60, 99),
                                    headline = item.optString("headline", "Great Skill Match"),
                                    reasoning = item.optString("reasoning", "Fits your skill bracket and sport preference.")
                                )
                            )
                        }
                    }
                }
            }
            Result.success(results)
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Matchmaker timed out", e)
            Result.failure(Exception("AI Matchmaker timed out after 60s. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Matchmaker failed", e)
            Result.failure(Exception(formatAiError(e, "AI Matchmaker could not rank matches.")))
        }
    }

    fun streamCoachReply(
        userQuery: String,
        profile: UserProfile,
        clubs: List<Club>,
        openMatches: List<CourtMatch>,
        recentHistory: List<AiChatMessage>
    ): Flow<String> = flow {
        val matchesContext = if (openMatches.isEmpty()) {
            "No open matches currently listed."
        } else {
            openMatches.joinToString("\n") { m ->
                "- [MATCH:${m.id}] ${m.sportEnum.displayName} at ${m.clubName} (${m.courtName}), ${m.dateKey} ${formatHourSlot(m.startHour.toInt())}, level ${m.minSkill}-${m.maxSkill}, ${m.players.size}/${m.maxPlayers} players, $${"%.0f".format(m.pricePerPlayer)}/player"
            }
        }
        val clubsContext = clubs.joinToString("\n") { c ->
            val courtSummary = c.courts.joinToString("; ") { "${it.name} (${it.sport}, $${it.hourlyRate.toInt()}/hr)" }
            "- [CLUB:${c.id}] ${c.name} in ${c.city} (${c.distanceKm}km, rating ${c.rating}): $courtSummary"
        }
        val historyContext = recentHistory.takeLast(4).joinToString("\n") { msg ->
            "${if (msg.fromUser) "Player" else "AI Coach"}: ${msg.text}"
        }

        val prompt = """
            You are CourtPulse AI Coach — an energetic, concise racket sports concierge and tactical coach for Padel, Tennis, and Pickleball.
            Player Profile: ${profile.displayName}, Level ${"%.2f".format(profile.skillLevel)} (${profile.skillTier}), Preferred Sport: ${profile.sportEnum.displayName}, Style: ${profile.styleEnum.displayName}, Location: ${profile.location}.

            Live Open Matches right now:
            $matchesContext

            Live Nearby Clubs:
            $clubsContext

            Recent conversation:
            $historyContext

            Player's request: "$userQuery"

            Instructions:
            1. Answer helpfully and concisely (3-5 crisp sentences max) using ONLY the live matches and clubs above when recommending slots.
            2. Whenever you recommend specific open matches from the list, append their exact tags at the very end of your response on a new line like: MATCH_IDS:id1,id2
            3. Whenever you recommend specific clubs for booking a fresh court, append their exact tags at the very end on a new line like: CLUB_IDS:clubId1
            4. Keep tone athletic, direct, and actionable.
        """.trimIndent()

        val accumulated = StringBuilder()
        withTimeout(60_000L) {
            chatModel.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) {
                    accumulated.append(text)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("AI Coach returned an empty response.")
        }
    }
}

val DefaultSkillQuizQuestions = listOf(
    SkillQuizQuestion(
        id = "experience",
        prompt = "How long have you been playing racket sports regularly?",
        options = listOf(
            "Just starting out (< 6 months)",
            "6 months – 2 years recreational",
            "2 – 5 years club play",
            "5+ years competitive / tournament play"
        )
    ),
    SkillQuizQuestion(
        id = "rally",
        prompt = "In a typical rally, how consistent are your groundstrokes?",
        options = listOf(
            "Still working on keeping 3–4 balls in play",
            "Steady medium-pace rallies, occasional unforced errors",
            "Reliable depth & direction under pressure",
            "Heavy pace, spin control & tactical point construction"
        )
    ),
    SkillQuizQuestion(
        id = "net_glass",
        prompt = "How comfortable are you at the net (and off the glass in padel / kitchen in pickleball)?",
        options = listOf(
            "Prefer staying back; net exchanges feel rushed",
            "Basic volleys; learning lob defense & transitions",
            "Confident taking the net, crisp volleys & controlled lobs",
            "Dominate the net with bandejas, drops, and counter-attacks"
        )
    ),
    SkillQuizQuestion(
        id = "serve_return",
        prompt = "How would you rate your serve and return reliability?",
        options = listOf(
            "Focused on getting serves cleanly into the box",
            "Consistent first serves with basic placement",
            "Targeted serves with spin and deep returns",
            "Weaponized serves & aggressive return-and-rush patterns"
        )
    ),
    SkillQuizQuestion(
        id = "match_pace",
        prompt = "What kind of matches do you feel best competing in?",
        options = listOf(
            "Relaxed beginner clinics & friendly intro games",
            "Social club matches with balanced rallies",
            "Competitive league & ranked open matches",
            "High-intensity open tournaments & top-flight ladders"
        )
    )
)
