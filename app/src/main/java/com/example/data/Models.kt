package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SportType(val displayName: String) {
    PADEL("Padel"),
    TENNIS("Tennis"),
    PICKLEBALL("Pickleball");

    companion object {
        fun fromRaw(raw: String?): SportType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PADEL
    }
}

enum class PlayStyle(val displayName: String, val subtitle: String) {
    COMPETITIVE("Competitive", "Match-play focus & ranking climb"),
    TACTICAL("Tactical", "Placement, lobs & patient rallies"),
    SOCIAL("Social", "Fun rallies & meeting local players"),
    AGGRESSIVE("Aggressive", "Fast net rushes & power overheads");

    companion object {
        fun fromRaw(raw: String?): PlayStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMPETITIVE
    }
}

enum class MatchType(val displayName: String) {
    OPEN("Open Match"),
    PRIVATE("Private Court");

    companion object {
        fun fromRaw(raw: String?): MatchType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

enum class MatchStatus(val displayName: String) {
    UPCOMING("Upcoming"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): MatchStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UPCOMING
    }
}

enum class PaymentStatus(val displayName: String) {
    PAID("Paid"),
    PENDING("Pending");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class TimeWindow(val label: String, val startHour: Int, val endHour: Int) {
    ALL("All Day", 7, 22),
    MORNING("Morning", 7, 11),
    AFTERNOON("Afternoon", 12, 16),
    EVENING("Evening", 17, 22)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val preferredSport: String = SportType.PADEL.name,
    val location: String = "Austin, TX",
    val playStyle: String = PlayStyle.COMPETITIVE.name,
    val skillLevel: Double = 3.0,
    val skillTier: String = "Intermediate",
    val skillInsight: String? = null,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val onboardingCompleted: Boolean = false,
    val clubManagerMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val sportEnum: SportType get() = SportType.fromRaw(preferredSport)
    val styleEnum: PlayStyle get() = PlayStyle.fromRaw(playStyle)
    val totalMatches: Long get() = wins + losses
    val winRatePercent: Int
        get() = if (totalMatches == 0L) 0 else ((wins * 100.0) / totalMatches).toInt()
}

@Keep
@IgnoreExtraProperties
data class MatchHistoryEntry(
    @DocumentId val id: String = "",
    val matchId: String = "",
    val clubName: String = "",
    val sport: String = SportType.PADEL.name,
    val dateLabel: String = "",
    val scoreSummary: String = "",
    val outcome: String = "WIN",
    val ratingBefore: Double = 3.0,
    val ratingAfter: Double = 3.0,
    val aiFeedback: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val sportEnum: SportType get() = SportType.fromRaw(sport)
    val ratingDelta: Double get() = ratingAfter - ratingBefore
}

@Keep
@IgnoreExtraProperties
data class CourtInfo(
    val courtId: String = "",
    val name: String = "",
    val sport: String = SportType.PADEL.name,
    val surface: String = "Panoramic Glass",
    val indoor: Boolean = true,
    val hourlyRate: Double = 60.0,
    val blockedSlots: List<String> = emptyList()
) {
    val sportEnum: SportType get() = SportType.fromRaw(sport)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "courtId" to courtId,
        "name" to name,
        "sport" to sport,
        "surface" to surface,
        "indoor" to indoor,
        "hourlyRate" to hourlyRate,
        "blockedSlots" to blockedSlots
    )
}

@Keep
@IgnoreExtraProperties
data class Club(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val city: String = "",
    val address: String = "",
    val sports: List<String> = emptyList(),
    val rating: Double = 4.8,
    val distanceKm: Double = 2.0,
    val imageKey: String = "padel",
    val amenities: List<String> = emptyList(),
    val courts: List<CourtInfo> = emptyList(),
    val visibility: String = "PUBLIC",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val minHourlyRate: Double
        get() = courts.minOfOrNull { it.hourlyRate } ?: 0.0
}

@Keep
@IgnoreExtraProperties
data class MatchPlayer(
    val uid: String = "",
    val name: String = "",
    val skillLevel: Double = 3.0,
    val paymentStatus: String = PaymentStatus.PENDING.name
) {
    val paymentEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "name" to name,
        "skillLevel" to skillLevel,
        "paymentStatus" to paymentStatus
    )
}

@Keep
@IgnoreExtraProperties
data class CourtMatch(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val clubName: String = "",
    val courtId: String = "",
    val courtName: String = "",
    val sport: String = SportType.PADEL.name,
    val dateKey: String = "",
    val startHour: Long = 18L,
    val durationMinutes: Long = 90L,
    val matchType: String = MatchType.OPEN.name,
    val status: String = MatchStatus.UPCOMING.name,
    val minSkill: Double = 2.5,
    val maxSkill: Double = 3.5,
    val maxPlayers: Long = 4L,
    val totalPrice: Double = 60.0,
    val pricePerPlayer: Double = 15.0,
    val hostUid: String = "",
    val participantUids: List<String> = emptyList(),
    val players: List<MatchPlayer> = emptyList(),
    val scoreSummary: String? = null,
    val winnerSide: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val sportEnum: SportType get() = SportType.fromRaw(sport)
    val matchTypeEnum: MatchType get() = MatchType.fromRaw(matchType)
    val statusEnum: MatchStatus get() = MatchStatus.fromRaw(status)
    val openSpots: Int get() = (maxPlayers.toInt() - players.size).coerceAtLeast(0)
    val paidCount: Int get() = players.count { it.paymentEnum == PaymentStatus.PAID }
    val collectedAmount: Double get() = paidCount * pricePerPlayer
}

data class DateOption(
    val dateKey: String,
    val dayShort: String,
    val dayNumber: String,
    val fullLabel: String
)

data class AiMatchRecommendation(
    val matchId: String,
    val compatibilityPercent: Int,
    val headline: String,
    val reasoning: String
)

data class SkillEstimateResult(
    val skillLevel: Double,
    val skillTier: String,
    val insight: String,
    val strength: String,
    val focusArea: String
)

data class PostMatchRatingResult(
    val newSkillLevel: Double,
    val delta: Double,
    val skillTier: String,
    val feedback: String
)

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val recommendedMatchIds: List<String> = emptyList(),
    val recommendedClubIds: List<String> = emptyList(),
    val streaming: Boolean = false
)

data class SkillQuizQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun formatHourSlot(hour: Int): String {
    val normalized = hour.coerceIn(0, 23)
    val suffix = if (normalized < 12) "AM" else "PM"
    val h12 = when {
        normalized == 0 -> 12
        normalized > 12 -> normalized - 12
        else -> normalized
    }
    return "$h12:00 $suffix"
}

fun skillTierForRating(rating: Double): String = when {
    rating < 2.0 -> "Rookie"
    rating < 3.0 -> "Club Player"
    rating < 4.0 -> "Intermediate+"
    rating < 5.0 -> "Advanced"
    rating < 6.0 -> "Competitive Pro"
    else -> "Elite Tour"
}
