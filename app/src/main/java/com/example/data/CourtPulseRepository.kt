package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

class CourtPulseRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    fun generateUpcomingDates(daysCount: Int = 7): List<DateOption> {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayShortFmt = SimpleDateFormat("EEE", Locale.US)
        val dayNumFmt = SimpleDateFormat("d", Locale.US)
        val fullFmt = SimpleDateFormat("EEE, MMM d", Locale.US)
        val cal = Calendar.getInstance()
        return (0 until daysCount).map { offset ->
            val copy = cal.clone() as Calendar
            copy.add(Calendar.DAY_OF_YEAR, offset)
            val date = copy.time
            val label = when (offset) {
                0 -> "Today"
                1 -> "Tomorrow"
                else -> dayShortFmt.format(date)
            }
            DateOption(
                dateKey = keyFmt.format(date),
                dayShort = label,
                dayNumber = dayNumFmt.format(date),
                fullLabel = if (offset == 0) "Today, ${fullFmt.format(date).substringAfter(", ")}" else fullFmt.format(date)
            )
        }
    }

    // --- USER PROFILE & MATCH HISTORY ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return@flow
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatchHistory(uid: String): Flow<List<MatchHistoryEntry>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return@flow
        val path = "users/$uid/matchHistory"
        emitAll(
            db.collection("users").document(uid).collection("matchHistory")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureInitialProfile(displayName: String?, email: String?): Result<UserProfile> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(id = uid, userId = uid)
                return Result.success(existing)
            }
            val safeName = displayName?.trim()?.take(80)?.ifBlank { "Court Player" } ?: "Court Player"
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "displayName" to safeName,
                "email" to email?.trim()?.take(160)?.ifBlank { null },
                "preferredSport" to SportType.PADEL.name,
                "location" to "Austin, TX",
                "playStyle" to PlayStyle.COMPETITIVE.name,
                "skillLevel" to 3.0,
                "skillTier" to skillTierForRating(3.0),
                "skillInsight" to "Complete your AI Skill Quiz for a calibrated rating.",
                "wins" to 0L,
                "losses" to 0L,
                "onboardingCompleted" to false,
                "clubManagerMode" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            val created = UserProfile(
                id = uid,
                userId = uid,
                displayName = safeName,
                email = email,
                preferredSport = SportType.PADEL.name,
                location = "Austin, TX",
                playStyle = PlayStyle.COMPETITIVE.name,
                skillLevel = 3.0,
                skillTier = skillTierForRating(3.0),
                skillInsight = "Complete your AI Skill Quiz for a calibrated rating.",
                wins = 0L,
                losses = 0L,
                onboardingCompleted = false,
                clubManagerMode = false
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOnboardingAndSkill(
        displayName: String,
        preferredSport: SportType,
        location: String,
        playStyle: PlayStyle,
        skillLevel: Double,
        skillTier: String,
        skillInsight: String
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val clampedSkill = ((skillLevel.coerceIn(1.0, 7.0)) * 100.0).roundToInt() / 100.0
            val cleanName = displayName.trim().take(80).ifBlank { "Court Player" }
            val cleanLocation = location.trim().take(100).ifBlank { "Austin, TX" }
            val cleanTier = skillTier.trim().take(50).ifBlank { skillTierForRating(clampedSkill) }
            val cleanInsight = skillInsight.trim().take(400)

            val snap = docRef.get().await()
            if (snap.exists()) {
                val updatePayload = mapOf(
                    "displayName" to cleanName,
                    "preferredSport" to preferredSport.name,
                    "location" to cleanLocation,
                    "playStyle" to playStyle.name,
                    "skillLevel" to clampedSkill,
                    "skillTier" to cleanTier,
                    "skillInsight" to cleanInsight,
                    "onboardingCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to auth.currentUser?.email?.trim()?.take(160)?.ifBlank { null },
                    "preferredSport" to preferredSport.name,
                    "location" to cleanLocation,
                    "playStyle" to playStyle.name,
                    "skillLevel" to clampedSkill,
                    "skillTier" to cleanTier,
                    "skillInsight" to cleanInsight,
                    "wins" to 0L,
                    "losses" to 0L,
                    "onboardingCompleted" to true,
                    "clubManagerMode" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSkillRating(
        skillLevel: Double,
        skillTier: String,
        skillInsight: String
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val clampedSkill = ((skillLevel.coerceIn(1.0, 7.0)) * 100.0).roundToInt() / 100.0
            db.collection("users").document(uid).update(
                mapOf(
                    "skillLevel" to clampedSkill,
                    "skillTier" to skillTier.trim().take(50).ifBlank { skillTierForRating(clampedSkill) },
                    "skillInsight" to skillInsight.trim().take(400),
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

    suspend fun updateProfilePreferences(
        preferredSport: SportType,
        location: String,
        playStyle: PlayStyle
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredSport" to preferredSport.name,
                    "location" to location.trim().take(100).ifBlank { "Austin, TX" },
                    "playStyle" to playStyle.name,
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

    suspend fun setClubManagerMode(enabled: Boolean): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "clubManagerMode" to enabled,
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

    // --- CLUBS & COURTS ---

    fun observeClubs(): Flow<List<Club>> = flow {
        val uid = requireUserId()
        val path = "clubs"
        emitAll(
            db.collection("clubs")
                .whereEqualTo("visibility", "PUBLIC")
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Club::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.distanceKm }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createClub(
        name: String,
        city: String,
        address: String,
        sport: SportType,
        firstCourtName: String,
        hourlyRate: Double,
        indoor: Boolean
    ): Result<String> {
        var path = "clubs"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.length >= 2) { "Club name must be at least 2 characters." }
            val docRef = db.collection("clubs").document()
            path = docRef.path
            val imageKey = when (sport) {
                SportType.PADEL -> "padel"
                SportType.TENNIS -> "tennis"
                SportType.PICKLEBALL -> "pickleball"
            }
            val firstCourt = CourtInfo(
                courtId = "court_${System.currentTimeMillis() % 100000}",
                name = firstCourtName.trim().take(80).ifBlank { "Court 1" },
                sport = sport.name,
                surface = if (sport == SportType.PADEL) "Panoramic Glass" else "Pro Cushion Hard",
                indoor = indoor,
                hourlyRate = hourlyRate.coerceIn(10.0, 400.0),
                blockedSlots = emptyList()
            )
            val payload = mapOf(
                "ownerUid" to uid,
                "name" to cleanName,
                "city" to city.trim().take(80).ifBlank { "Austin, TX" },
                "address" to address.trim().take(160).ifBlank { "100 Racquet Way" },
                "sports" to listOf(sport.name),
                "rating" to 4.9,
                "distanceKm" to 1.2,
                "imageKey" to imageKey,
                "amenities" to listOf("Pro Shop", "Showers", "LED Floodlights"),
                "courts" to listOf(firstCourt.toFirestoreMap()),
                "visibility" to "PUBLIC",
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCourtToClub(club: Club, newCourt: CourtInfo): Result<Unit> {
        val path = "clubs/${club.id}"
        return try {
            requireUserId()
            require(club.courts.size < 20) { "Maximum of 20 courts per club reached." }
            val updatedCourts = (club.courts + newCourt).map { it.toFirestoreMap() }
            val updatedSports = (club.sports + newCourt.sport).distinct().take(3)
            db.collection("clubs").document(club.id).update(
                mapOf(
                    "courts" to updatedCourts,
                    "sports" to updatedSports,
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

    suspend fun updateCourtRate(club: Club, courtId: String, newRate: Double): Result<Unit> {
        val path = "clubs/${club.id}"
        return try {
            requireUserId()
            val clampedRate = newRate.coerceIn(10.0, 400.0)
            val updatedCourts = club.courts.map { court ->
                if (court.courtId == courtId) court.copy(hourlyRate = clampedRate).toFirestoreMap()
                else court.toFirestoreMap()
            }
            db.collection("clubs").document(club.id).update(
                mapOf(
                    "courts" to updatedCourts,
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

    suspend fun toggleBlockSlot(club: Club, courtId: String, dateKey: String, hour: Int): Result<Unit> {
        val path = "clubs/${club.id}"
        return try {
            requireUserId()
            val slotKey = "${dateKey}_$hour"
            val updatedCourts = club.courts.map { court ->
                if (court.courtId == courtId) {
                    val nextBlocked = if (slotKey in court.blockedSlots) {
                        court.blockedSlots - slotKey
                    } else {
                        (court.blockedSlots + slotKey).takeLast(60)
                    }
                    court.copy(blockedSlots = nextBlocked).toFirestoreMap()
                } else {
                    court.toFirestoreMap()
                }
            }
            db.collection("clubs").document(club.id).update(
                mapOf(
                    "courts" to updatedCourts,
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

    // --- MATCHES & SPLIT PAYMENTS ---

    fun observeOpenMatches(): Flow<List<CourtMatch>> = flow {
        val uid = requireUserId()
        val path = "matches"
        emitAll(
            db.collection("matches")
                .whereEqualTo("matchType", MatchType.OPEN.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CourtMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<CourtMatch> { it.dateKey }.thenBy { it.startHour })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyMatches(uid: String): Flow<List<CourtMatch>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return@flow
        val path = "matches"
        emitAll(
            db.collection("matches")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CourtMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<CourtMatch> { it.dateKey }.thenBy { it.startHour })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createMatch(
        club: Club,
        court: CourtInfo,
        dateKey: String,
        startHour: Int,
        durationMinutes: Int,
        matchType: MatchType,
        minSkill: Double,
        maxSkill: Double,
        hostProfile: UserProfile,
        payHostShareNow: Boolean
    ): Result<String> {
        var path = "matches"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("matches").document()
            path = docRef.path
            val durationFactor = durationMinutes / 60.0
            val totalPrice = ((court.hourlyRate * durationFactor) * 100.0).roundToInt() / 100.0
            val maxPlayers = 4
            val pricePerPlayer = ((totalPrice / maxPlayers) * 100.0).roundToInt() / 100.0
            val safeMin = minSkill.coerceIn(1.0, 7.0)
            val safeMax = maxSkill.coerceIn(safeMin, 7.0)

            val hostSlot = MatchPlayer(
                uid = uid,
                name = hostProfile.displayName.ifBlank { "You" },
                skillLevel = hostProfile.skillLevel,
                paymentStatus = if (payHostShareNow) PaymentStatus.PAID.name else PaymentStatus.PENDING.name
            )
            val payload = mapOf(
                "clubId" to club.id,
                "clubName" to club.name,
                "courtId" to court.courtId,
                "courtName" to court.name,
                "sport" to court.sport,
                "dateKey" to dateKey,
                "startHour" to startHour.toLong(),
                "durationMinutes" to durationMinutes.toLong(),
                "matchType" to matchType.name,
                "status" to MatchStatus.UPCOMING.name,
                "minSkill" to safeMin,
                "maxSkill" to safeMax,
                "maxPlayers" to maxPlayers.toLong(),
                "totalPrice" to totalPrice,
                "pricePerPlayer" to pricePerPlayer,
                "hostUid" to uid,
                "participantUids" to listOf(uid),
                "players" to listOf(hostSlot.toFirestoreMap()),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinOpenMatch(match: CourtMatch, profile: UserProfile): Result<Unit> {
        val path = "matches/${match.id}"
        return try {
            val uid = requireUserId()
            require(match.statusEnum == MatchStatus.UPCOMING) { "This match is no longer open." }
            require(uid !in match.participantUids) { "You have already joined this match." }
            require(match.participantUids.size < match.maxPlayers.toInt()) { "This match is already full." }

            val newPlayer = MatchPlayer(
                uid = uid,
                name = profile.displayName.ifBlank { "Player" },
                skillLevel = profile.skillLevel,
                paymentStatus = PaymentStatus.PENDING.name
            )
            val updatedUids = match.participantUids + uid
            val updatedPlayers = (match.players + newPlayer).map { it.toFirestoreMap() }

            db.collection("matches").document(match.id).update(
                mapOf(
                    "participantUids" to updatedUids,
                    "players" to updatedPlayers,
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

    suspend fun leaveMatch(match: CourtMatch): Result<Unit> {
        val path = "matches/${match.id}"
        return try {
            val uid = requireUserId()
            val updatedUids = match.participantUids.filter { it != uid }
            require(updatedUids.isNotEmpty()) { "Cancel the booking instead of leaving as the last player." }
            val updatedPlayers = match.players.filter { it.uid != uid }.map { it.toFirestoreMap() }
            db.collection("matches").document(match.id).update(
                mapOf(
                    "participantUids" to updatedUids,
                    "players" to updatedPlayers,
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

    suspend fun markPlayerPaid(match: CourtMatch, targetUid: String): Result<Unit> {
        val path = "matches/${match.id}"
        return try {
            requireUserId()
            val updatedPlayers = match.players.map { player ->
                if (player.uid == targetUid) {
                    player.copy(paymentStatus = PaymentStatus.PAID.name).toFirestoreMap()
                } else {
                    player.toFirestoreMap()
                }
            }
            db.collection("matches").document(match.id).update(
                mapOf(
                    "players" to updatedPlayers,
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

    suspend fun completeMatchAndRecordHistory(
        match: CourtMatch,
        profile: UserProfile,
        won: Boolean,
        scoreSummary: String,
        ratingResult: PostMatchRatingResult
    ): Result<Unit> {
        val matchPath = "matches/${match.id}"
        return try {
            val uid = requireUserId()
            val cleanScore = scoreSummary.trim().take(60).ifBlank { if (won) "6-4, 6-3" else "4-6, 3-6" }
            val outcome = if (won) "WIN" else "LOSS"

            // 1. Complete match document if still upcoming
            if (match.statusEnum == MatchStatus.UPCOMING) {
                db.collection("matches").document(match.id).update(
                    mapOf(
                        "status" to MatchStatus.COMPLETED.name,
                        "scoreSummary" to cleanScore,
                        "winnerSide" to if (won) "${profile.displayName}'s Side" else "Opponents",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 2. Write user matchHistory record
            val historyRef = db.collection("users").document(uid).collection("matchHistory").document()
            val clampedNewRating = ((ratingResult.newSkillLevel.coerceIn(1.0, 7.0)) * 100.0).roundToInt() / 100.0
            historyRef.set(
                mapOf(
                    "matchId" to match.id,
                    "clubName" to match.clubName,
                    "sport" to match.sport,
                    "dateLabel" to match.dateKey,
                    "scoreSummary" to cleanScore,
                    "outcome" to outcome,
                    "ratingBefore" to profile.skillLevel,
                    "ratingAfter" to clampedNewRating,
                    "aiFeedback" to ratingResult.feedback.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 3. Update player profile W/L & new AI skill rating
            db.collection("users").document(uid).update(
                mapOf(
                    "wins" to (profile.wins + if (won) 1L else 0L),
                    "losses" to (profile.losses + if (!won) 1L else 0L),
                    "skillLevel" to clampedNewRating,
                    "skillTier" to ratingResult.skillTier.trim().take(50).ifBlank { skillTierForRating(clampedNewRating) },
                    "skillInsight" to ratingResult.feedback.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, matchPath)
            Result.failure(e)
        }
    }

    suspend fun cancelMatch(match: CourtMatch): Result<Unit> {
        val path = "matches/${match.id}"
        return try {
            requireUserId()
            db.collection("matches").document(match.id).update(
                mapOf(
                    "status" to MatchStatus.CANCELLED.name,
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

    // --- IDEMPOTENT SAMPLE DATA SEEDER FOR IMMEDIATE TESTING ---

    suspend fun seedDemoDataIfEmpty(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val existingClubs = db.collection("clubs")
                .whereEqualTo("visibility", "PUBLIC")
                .whereEqualTo("status", "ACTIVE")
                .limit(1)
                .get()
                .await()

            if (!existingClubs.isEmpty) {
                return Result.success(Unit)
            }

            val dates = generateUpcomingDates(3)
            val today = dates[0].dateKey
            val tomorrow = dates[1].dateKey

            val sampleClubs = listOf(
                "club_verve_padel" to mapOf(
                    "ownerUid" to uid,
                    "name" to "Verve Padel Club",
                    "city" to "Austin, TX",
                    "address" to "420 Congress Ave, Downtown",
                    "sports" to listOf(SportType.PADEL.name, SportType.PICKLEBALL.name),
                    "rating" to 4.9,
                    "distanceKm" to 1.4,
                    "imageKey" to "padel",
                    "amenities" to listOf("Panoramic Glass", "Pro Shop", "Cold Plunge", "Espresso Bar"),
                    "courts" to listOf(
                        CourtInfo("verve_p1", "Panoramic Center 1", SportType.PADEL.name, "WPT Blue Turf", true, 64.0, listOf("${today}_12")).toFirestoreMap(),
                        CourtInfo("verve_p2", "Panoramic Glass 2", SportType.PADEL.name, "WPT Blue Turf", true, 60.0, emptyList()).toFirestoreMap(),
                        CourtInfo("verve_pk1", "Rooftop Pickle 1", SportType.PICKLEBALL.name, "Pro Cushion", false, 44.0, emptyList()).toFirestoreMap()
                    ),
                    "visibility" to "PUBLIC",
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "club_harborline_tennis" to mapOf(
                    "ownerUid" to uid,
                    "name" to "Harborline Racquet & Tennis",
                    "city" to "Austin, TX",
                    "address" to "1180 Lakeshore Blvd",
                    "sports" to listOf(SportType.TENNIS.name, SportType.PADEL.name),
                    "rating" to 4.8,
                    "distanceKm" to 2.7,
                    "imageKey" to "tennis",
                    "amenities" to listOf("LED Stadium Lights", "Stringing Desk", "Locker Rooms"),
                    "courts" to listOf(
                        CourtInfo("harbor_t1", "Championship Hard 1", SportType.TENNIS.name, "Laykold Cushion", false, 52.0, listOf("${today}_15")).toFirestoreMap(),
                        CourtInfo("harbor_t2", "Indoor Clay 2", SportType.TENNIS.name, "Red Hybrid Clay", true, 68.0, emptyList()).toFirestoreMap(),
                        CourtInfo("harbor_p1", "Lakeside Padel 3", SportType.PADEL.name, "Black Pro Turf", false, 56.0, emptyList()).toFirestoreMap()
                    ),
                    "visibility" to "PUBLIC",
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "club_apex_pickleball" to mapOf(
                    "ownerUid" to uid,
                    "name" to "Apex Pickleball Social",
                    "city" to "Austin, TX",
                    "address" to "890 East 6th St",
                    "sports" to listOf(SportType.PICKLEBALL.name),
                    "rating" to 4.7,
                    "distanceKm" to 3.1,
                    "imageKey" to "pickleball",
                    "amenities" to listOf("12 Dedicated Courts", "Craft Kitchen", "Paddle Rental", "Free Parking"),
                    "courts" to listOf(
                        CourtInfo("apex_pk1", "Show Court A", SportType.PICKLEBALL.name, "Tournament Acrylic", true, 40.0, emptyList()).toFirestoreMap(),
                        CourtInfo("apex_pk2", "Terrace Court B", SportType.PICKLEBALL.name, "Outdoor Cushion", false, 32.0, emptyList()).toFirestoreMap()
                    ),
                    "visibility" to "PUBLIC",
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "club_solstice_glass" to mapOf(
                    "ownerUid" to uid,
                    "name" to "Solstice Glass Arena",
                    "city" to "Austin, TX",
                    "address" to "2350 South Lamar",
                    "sports" to listOf(SportType.PADEL.name, SportType.TENNIS.name),
                    "rating" to 4.9,
                    "distanceKm" to 4.2,
                    "imageKey" to "padel",
                    "amenities" to listOf("Climate Controlled", "AI Match Replay", "Recovery Lounge"),
                    "courts" to listOf(
                        CourtInfo("sol_p1", "Arena Glass 1", SportType.PADEL.name, "Pro Mondo Turf", true, 72.0, emptyList()).toFirestoreMap(),
                        CourtInfo("sol_t1", "Covered Hard 1", SportType.TENNIS.name, "DecoTurf", true, 60.0, emptyList()).toFirestoreMap()
                    ),
                    "visibility" to "PUBLIC",
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Write clubs first so matches satisfy exists(/clubs/$(clubId))
            sampleClubs.forEach { (clubId, payload) ->
                db.collection("clubs").document(clubId).set(payload).await()
            }

            // Seed realistic open matches so user can browse, filter, join, split-pay, and query via AI immediately
            val sampleMatches = listOf(
                "match_seed_padel_tonight" to mapOf(
                    "clubId" to "club_verve_padel",
                    "clubName" to "Verve Padel Club",
                    "courtId" to "verve_p1",
                    "courtName" to "Panoramic Center 1",
                    "sport" to SportType.PADEL.name,
                    "dateKey" to today,
                    "startHour" to 19L,
                    "durationMinutes" to 90L,
                    "matchType" to MatchType.OPEN.name,
                    "status" to MatchStatus.UPCOMING.name,
                    "minSkill" to 2.5,
                    "maxSkill" to 3.5,
                    "maxPlayers" to 4L,
                    "totalPrice" to 96.0,
                    "pricePerPlayer" to 24.0,
                    "hostUid" to uid,
                    "participantUids" to listOf(uid, "seed_mateo", "seed_sofia"),
                    "players" to listOf(
                        MatchPlayer(
                            uid,
                            auth.currentUser?.displayName?.trim()?.take(40)?.ifBlank { "You" } ?: "You",
                            3.1,
                            PaymentStatus.PENDING.name
                        ).toFirestoreMap(),
                        MatchPlayer("seed_mateo", "Mateo V.", 3.0, PaymentStatus.PAID.name).toFirestoreMap(),
                        MatchPlayer("seed_sofia", "Sofia R.", 3.2, PaymentStatus.PAID.name).toFirestoreMap()
                    ),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "match_seed_padel_open_2" to mapOf(
                    "clubId" to "club_solstice_glass",
                    "clubName" to "Solstice Glass Arena",
                    "courtId" to "sol_p1",
                    "courtName" to "Arena Glass 1",
                    "sport" to SportType.PADEL.name,
                    "dateKey" to today,
                    "startHour" to 20L,
                    "durationMinutes" to 60L,
                    "matchType" to MatchType.OPEN.name,
                    "status" to MatchStatus.UPCOMING.name,
                    "minSkill" to 2.8,
                    "maxSkill" to 3.8,
                    "maxPlayers" to 4L,
                    "totalPrice" to 72.0,
                    "pricePerPlayer" to 18.0,
                    "hostUid" to uid,
                    "participantUids" to listOf("seed_elena", "seed_liam"),
                    "players" to listOf(
                        MatchPlayer("seed_elena", "Elena M.", 3.3, PaymentStatus.PAID.name).toFirestoreMap(),
                        MatchPlayer("seed_liam", "Liam K.", 3.1, PaymentStatus.PENDING.name).toFirestoreMap()
                    ),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "match_seed_tennis_dusk" to mapOf(
                    "clubId" to "club_harborline_tennis",
                    "clubName" to "Harborline Racquet & Tennis",
                    "courtId" to "harbor_t1",
                    "courtName" to "Championship Hard 1",
                    "sport" to SportType.TENNIS.name,
                    "dateKey" to today,
                    "startHour" to 18L,
                    "durationMinutes" to 90L,
                    "matchType" to MatchType.OPEN.name,
                    "status" to MatchStatus.UPCOMING.name,
                    "minSkill" to 3.5,
                    "maxSkill" to 4.5,
                    "maxPlayers" to 4L,
                    "totalPrice" to 78.0,
                    "pricePerPlayer" to 19.5,
                    "hostUid" to uid,
                    "participantUids" to listOf("seed_marcus", "seed_chloe"),
                    "players" to listOf(
                        MatchPlayer("seed_marcus", "Marcus D.", 4.1, PaymentStatus.PAID.name).toFirestoreMap(),
                        MatchPlayer("seed_chloe", "Chloe T.", 3.8, PaymentStatus.PAID.name).toFirestoreMap()
                    ),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "match_seed_pickle_evening" to mapOf(
                    "clubId" to "club_apex_pickleball",
                    "clubName" to "Apex Pickleball Social",
                    "courtId" to "apex_pk1",
                    "courtName" to "Show Court A",
                    "sport" to SportType.PICKLEBALL.name,
                    "dateKey" to today,
                    "startHour" to 18L,
                    "durationMinutes" to 60L,
                    "matchType" to MatchType.OPEN.name,
                    "status" to MatchStatus.UPCOMING.name,
                    "minSkill" to 2.0,
                    "maxSkill" to 3.2,
                    "maxPlayers" to 4L,
                    "totalPrice" to 40.0,
                    "pricePerPlayer" to 10.0,
                    "hostUid" to uid,
                    "participantUids" to listOf("seed_maya", "seed_noah"),
                    "players" to listOf(
                        MatchPlayer("seed_maya", "Maya P.", 2.6, PaymentStatus.PAID.name).toFirestoreMap(),
                        MatchPlayer("seed_noah", "Noah S.", 2.9, PaymentStatus.PENDING.name).toFirestoreMap()
                    ),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "match_seed_padel_tomorrow" to mapOf(
                    "clubId" to "club_verve_padel",
                    "clubName" to "Verve Padel Club",
                    "courtId" to "verve_p2",
                    "courtName" to "Panoramic Glass 2",
                    "sport" to SportType.PADEL.name,
                    "dateKey" to tomorrow,
                    "startHour" to 10L,
                    "durationMinutes" to 90L,
                    "matchType" to MatchType.OPEN.name,
                    "status" to MatchStatus.UPCOMING.name,
                    "minSkill" to 3.0,
                    "maxSkill" to 4.2,
                    "maxPlayers" to 4L,
                    "totalPrice" to 90.0,
                    "pricePerPlayer" to 22.5,
                    "hostUid" to uid,
                    "participantUids" to listOf("seed_diego", "seed_hannah"),
                    "players" to listOf(
                        MatchPlayer("seed_diego", "Diego F.", 3.6, PaymentStatus.PAID.name).toFirestoreMap(),
                        MatchPlayer("seed_hannah", "Hannah B.", 3.4, PaymentStatus.PAID.name).toFirestoreMap()
                    ),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            sampleMatches.forEach { (matchId, payload) ->
                db.collection("matches").document(matchId).set(payload).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "clubs")
            Result.failure(e)
        }
    }
}
