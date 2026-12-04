package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AiChatMessage
import com.example.data.AiCoachRepository
import com.example.data.AiMatchRecommendation
import com.example.data.Club
import com.example.data.CourtInfo
import com.example.data.CourtMatch
import com.example.data.CourtPulseRepository
import com.example.data.DateOption
import com.example.data.MatchHistoryEntry
import com.example.data.MatchStatus
import com.example.data.MatchType
import com.example.data.PlayStyle
import com.example.data.PostMatchRatingResult
import com.example.data.SkillEstimateResult
import com.example.data.SportType
import com.example.data.TimeWindow
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BookingFilters(
    val sport: SportType? = null, // null = All Sports
    val dateKey: String = "",
    val timeWindow: TimeWindow = TimeWindow.ALL,
    val maxHourlyPrice: Double = 100.0
)

data class MatchFilters(
    val sport: SportType? = null,
    val onlyMyLevel: Boolean = false
)

class CourtPulseViewModel(
    application: Application,
    val userId: String,
    private val repository: CourtPulseRepository = CourtPulseRepository(application),
    private val aiRepository: AiCoachRepository = AiCoachRepository()
) : AndroidViewModel(application) {

    val upcomingDates: List<DateOption> = repository.generateUpcomingDates(7)

    private val _bookingFilters = MutableStateFlow(
        BookingFilters(dateKey = upcomingDates.firstOrNull()?.dateKey.orEmpty())
    )
    val bookingFilters: StateFlow<BookingFilters> = _bookingFilters.asStateFlow()

    private val _matchFilters = MutableStateFlow(MatchFilters())
    val matchFilters: StateFlow<MatchFilters> = _matchFilters.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    // Profile stream
    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(userId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load player profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // Match history stream
    val matchHistoryState: StateFlow<UiState<List<MatchHistoryEntry>>> = repository.observeMatchHistory(userId)
        .map<List<MatchHistoryEntry>, UiState<List<MatchHistoryEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load match history"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // Clubs stream
    val clubsState: StateFlow<UiState<List<Club>>> = repository.observeClubs()
        .map<List<Club>, UiState<List<Club>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load nearby clubs"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // Open matches stream
    val openMatchesState: StateFlow<UiState<List<CourtMatch>>> = repository.observeOpenMatches()
        .map<List<CourtMatch>, UiState<List<CourtMatch>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load open matches"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // My matches stream
    val myMatchesState: StateFlow<UiState<List<CourtMatch>>> = repository.observeMyMatches(userId)
        .map<List<CourtMatch>, UiState<List<CourtMatch>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load your matches"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // Combined unique active matches for slot occupancy checks
    val allKnownMatches: StateFlow<List<CourtMatch>> = combine(openMatchesState, myMatchesState) { openSt, mySt ->
        val openList = (openSt as? UiState.Success)?.data.orEmpty()
        val myList = (mySt as? UiState.Success)?.data.orEmpty()
        (openList + myList).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- AI STATE ---
    private val _skillQuizState = MutableStateFlow<UiState<SkillEstimateResult>?>(null)
    val skillQuizState: StateFlow<UiState<SkillEstimateResult>?> = _skillQuizState.asStateFlow()

    private val _matchmakerState = MutableStateFlow<UiState<List<AiMatchRecommendation>>?>(null)
    val matchmakerState: StateFlow<UiState<List<AiMatchRecommendation>>?> = _matchmakerState.asStateFlow()

    private val _postMatchRatingResult = MutableStateFlow<PostMatchRatingResult?>(null)
    val postMatchRatingResult: StateFlow<PostMatchRatingResult?> = _postMatchRatingResult.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            AiChatMessage(
                id = "welcome_coach",
                fromUser = false,
                text = "Hey! I'm your CourtPulse AI Coach. Ask me to find an open padel, tennis, or pickleball match tonight around your skill level, or get tactical tips."
            )
        )
    )
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _chatBusy = MutableStateFlow(false)
    val chatBusy: StateFlow<Boolean> = _chatBusy.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    init {
        bootstrapSessionData()
    }

    private fun bootstrapSessionData() {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser ?: return@launch
            repository.ensureInitialProfile(user.displayName, user.email)
            repository.seedDemoDataIfEmpty()
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearPostMatchResult() {
        _postMatchRatingResult.value = null
    }

    fun resetSkillQuizState() {
        _skillQuizState.value = null
    }

    // --- FILTER MUTATIONS ---

    fun setBookingSportFilter(sport: SportType?) {
        _bookingFilters.update { it.copy(sport = sport) }
    }

    fun setBookingDateFilter(dateKey: String) {
        _bookingFilters.update { it.copy(dateKey = dateKey) }
    }

    fun setBookingTimeWindow(window: TimeWindow) {
        _bookingFilters.update { it.copy(timeWindow = window) }
    }

    fun setBookingMaxPrice(price: Double) {
        _bookingFilters.update { it.copy(maxHourlyPrice = price) }
    }

    fun setMatchSportFilter(sport: SportType?) {
        _matchFilters.update { it.copy(sport = sport) }
    }

    fun toggleMatchOnlyMyLevel() {
        _matchFilters.update { it.copy(onlyMyLevel = !it.onlyMyLevel) }
    }

    // --- SLOT AVAILABILITY COMPUTATION ---

    fun availableHoursForCourt(
        club: Club,
        court: CourtInfo,
        dateKey: String,
        window: TimeWindow,
        matches: List<CourtMatch>
    ): List<Int> {
        val bookedHours = matches
            .filter {
                it.clubId == club.id &&
                    it.courtId == court.courtId &&
                    it.dateKey == dateKey &&
                    it.statusEnum == MatchStatus.UPCOMING
            }
            .map { it.startHour.toInt() }
            .toSet()

        return (window.startHour..window.endHour).filter { hour ->
            val slotKey = "${dateKey}_$hour"
            hour !in bookedHours && slotKey !in court.blockedSlots
        }
    }

    // --- ONBOARDING & AI SKILL ESTIMATOR ---

    fun evaluateSkillQuiz(
        sport: SportType,
        playStyle: PlayStyle,
        answers: Map<String, String>
    ) {
        viewModelScope.launch {
            _skillQuizState.value = UiState.Loading
            val result = aiRepository.estimateSkillFromQuiz(sport, playStyle, answers)
            result.onSuccess { estimate ->
                _skillQuizState.value = UiState.Success(estimate)
            }.onFailure { err ->
                _skillQuizState.value = UiState.Error(err.message ?: "Skill estimation failed.")
            }
        }
    }

    fun completeOnboarding(
        displayName: String,
        preferredSport: SportType,
        location: String,
        playStyle: PlayStyle,
        estimate: SkillEstimateResult
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.saveOnboardingAndSkill(
                displayName = displayName,
                preferredSport = preferredSport,
                location = location,
                playStyle = playStyle,
                skillLevel = estimate.skillLevel,
                skillTier = estimate.skillTier,
                skillInsight = estimate.insight
            )
            _actionBusy.value = false
            res.onSuccess {
                _skillQuizState.value = null
                _snackbarMessage.value = "Welcome to CourtPulse! Rating set to ${"%.2f".format(estimate.skillLevel)}."
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Could not save onboarding profile."
            }
        }
    }

    fun applyRetakenSkillEstimate(estimate: SkillEstimateResult) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.updateSkillRating(
                skillLevel = estimate.skillLevel,
                skillTier = estimate.skillTier,
                skillInsight = estimate.insight
            )
            _actionBusy.value = false
            res.onSuccess {
                _skillQuizState.value = null
                _snackbarMessage.value = "Skill rating updated to ${"%.2f".format(estimate.skillLevel)} (${estimate.skillTier})."
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Failed to update skill rating."
            }
        }
    }

    fun updateProfilePreferences(sport: SportType, location: String, playStyle: PlayStyle) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.updateProfilePreferences(sport, location, playStyle)
            _actionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Player preferences updated."
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Could not update preferences."
            }
        }
    }

    fun setClubManagerMode(enabled: Boolean) {
        viewModelScope.launch {
            val res = repository.setClubManagerMode(enabled)
            res.onFailure {
                _snackbarMessage.value = it.message ?: "Failed to switch mode."
            }
        }
    }

    // --- BOOKING & MATCHES ---

    fun bookCourt(
        club: Club,
        court: CourtInfo,
        dateKey: String,
        startHour: Int,
        durationMinutes: Int,
        matchType: MatchType,
        minSkill: Double,
        maxSkill: Double,
        payHostShareNow: Boolean,
        onBooked: (String) -> Unit = {}
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.createMatch(
                club = club,
                court = court,
                dateKey = dateKey,
                startHour = startHour,
                durationMinutes = durationMinutes,
                matchType = matchType,
                minSkill = minSkill,
                maxSkill = maxSkill,
                hostProfile = profile,
                payHostShareNow = payHostShareNow
            )
            _actionBusy.value = false
            res.onSuccess { matchId ->
                _snackbarMessage.value = if (matchType == MatchType.OPEN) {
                    "Open match created at ${club.name}!"
                } else {
                    "Private court booked at ${club.name}!"
                }
                onBooked(matchId)
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Booking failed."
            }
        }
    }

    fun joinOpenMatch(match: CourtMatch) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.joinOpenMatch(match, profile)
            _actionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "You joined ${match.clubName}! Pay your share in Split Payments."
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Unable to join match."
            }
        }
    }

    fun leaveMatch(match: CourtMatch) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.leaveMatch(match)
            _actionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Left match at ${match.clubName}."
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Unable to leave match."
            }
        }
    }

    fun payShareForPlayer(match: CourtMatch, targetUid: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.markPlayerPaid(match, targetUid)
            _actionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Split payment confirmed ($${"%.2f".format(match.pricePerPlayer)})!"
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Payment update failed."
            }
        }
    }

    fun cancelMatch(match: CourtMatch) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.cancelMatch(match)
            _actionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Booking cancelled."
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Cancellation failed."
            }
        }
    }

    fun logMatchResultWithAiRating(match: CourtMatch, won: Boolean, scoreSummary: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val aiRes = aiRepository.recalibrateSkillAfterMatch(profile, match, won, scoreSummary)
            aiRes.onSuccess { ratingResult ->
                val saveRes = repository.completeMatchAndRecordHistory(
                    match = match,
                    profile = profile,
                    won = won,
                    scoreSummary = scoreSummary,
                    ratingResult = ratingResult
                )
                _actionBusy.value = false
                saveRes.onSuccess {
                    _postMatchRatingResult.value = ratingResult
                    val sign = if (ratingResult.delta >= 0) "+" else ""
                    _snackbarMessage.value = "Match logged! AI updated rating to ${"%.2f".format(ratingResult.newSkillLevel)} ($sign${"%.2f".format(ratingResult.delta)})."
                }.onFailure {
                    _snackbarMessage.value = it.message ?: "Failed to save match result."
                }
            }.onFailure { err ->
                _actionBusy.value = false
                _snackbarMessage.value = err.message ?: "AI Skill recalibration failed."
            }
        }
    }

    fun logMatchResultManual(match: CourtMatch, won: Boolean, scoreSummary: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val neutralRating = PostMatchRatingResult(
                newSkillLevel = profile.skillLevel,
                delta = 0.0,
                skillTier = profile.skillTier,
                feedback = "Match score saved to your history without AI skill recalibration."
            )
            val saveRes = repository.completeMatchAndRecordHistory(
                match = match,
                profile = profile,
                won = won,
                scoreSummary = scoreSummary,
                ratingResult = neutralRating
            )
            _actionBusy.value = false
            saveRes.onSuccess {
                _snackbarMessage.value = "Match result saved (${if (won) "Win" else "Loss"} · $scoreSummary)."
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Failed to save match result."
            }
        }
    }

    // --- AI MATCHMAKER & ASSISTANT CHAT ---

    fun runAiMatchmaker() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val openMatches = ((openMatchesState.value as? UiState.Success)?.data.orEmpty())
            .filter { it.statusEnum == MatchStatus.UPCOMING && it.openSpots > 0 }
        viewModelScope.launch {
            _matchmakerState.value = UiState.Loading
            val res = aiRepository.recommendOpenMatches(profile, openMatches)
            res.onSuccess { recs ->
                _matchmakerState.value = UiState.Success(recs)
            }.onFailure { err ->
                _matchmakerState.value = UiState.Error(err.message ?: "AI Matchmaker failed.")
            }
        }
    }

    fun sendChatMessage(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank() || _chatBusy.value) return
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val clubs = (clubsState.value as? UiState.Success)?.data.orEmpty()
        val openMatches = ((openMatchesState.value as? UiState.Success)?.data.orEmpty())
            .filter { it.statusEnum == MatchStatus.UPCOMING }

        val userMsg = AiChatMessage(
            id = "u_${System.currentTimeMillis()}",
            fromUser = true,
            text = trimmed
        )
        val assistantId = "a_${System.currentTimeMillis() + 1}"
        val historySnapshot = _chatMessages.value

        _chatError.value = null
        _chatMessages.value = _chatMessages.value + userMsg + AiChatMessage(
            id = assistantId,
            fromUser = false,
            text = "",
            streaming = true
        )

        viewModelScope.launch {
            _chatBusy.value = true
            try {
                var latestRaw = ""
                aiRepository.streamCoachReply(
                    userQuery = trimmed,
                    profile = profile,
                    clubs = clubs,
                    openMatches = openMatches,
                    recentHistory = historySnapshot
                ).collect { partial ->
                    latestRaw = partial
                    val parsed = parseCoachTags(partial, openMatches, clubs)
                    _chatMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantId) {
                                msg.copy(
                                    text = parsed.cleanText,
                                    recommendedMatchIds = parsed.matchIds,
                                    recommendedClubIds = parsed.clubIds,
                                    streaming = true
                                )
                            } else msg
                        }
                    }
                }
                val finalParsed = parseCoachTags(latestRaw, openMatches, clubs)
                _chatMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == assistantId) {
                            msg.copy(
                                text = finalParsed.cleanText.ifBlank { "I found matching options below." },
                                recommendedMatchIds = finalParsed.matchIds,
                                recommendedClubIds = finalParsed.clubIds,
                                streaming = false
                            )
                        } else msg
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _chatError.value = "AI Coach timed out after 60 seconds. Please retry."
                _chatMessages.update { it.filterNot { msg -> msg.id == assistantId } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val raw = e.localizedMessage
                _chatError.value = if (raw != null && (raw.contains("prepayment credits", ignoreCase = true) || raw.contains("billing", ignoreCase = true))) {
                    "Gemini AI prepayment credits are depleted for this project. Top up credits at https://ai.studio/projects and retry."
                } else {
                    raw ?: "AI Coach could not respond right now."
                }
                _chatMessages.update { it.filterNot { msg -> msg.id == assistantId } }
            } finally {
                _chatBusy.value = false
            }
        }
    }

    private data class ParsedCoachResponse(
        val cleanText: String,
        val matchIds: List<String>,
        val clubIds: List<String>
    )

    private fun parseCoachTags(
        raw: String,
        openMatches: List<CourtMatch>,
        clubs: List<Club>
    ): ParsedCoachResponse {
        val validMatchIds = openMatches.map { it.id }.toSet()
        val validClubIds = clubs.map { it.id }.toSet()
        val foundMatchIds = mutableListOf<String>()
        val foundClubIds = mutableListOf<String>()
        val keptLines = mutableListOf<String>()

        raw.lines().forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith("MATCH_IDS:", ignoreCase = true) -> {
                    trimmed.substringAfter(":")
                        .split(",")
                        .map { it.trim().removePrefix("[MATCH:").removeSuffix("]") }
                        .filter { it in validMatchIds }
                        .forEach { foundMatchIds.add(it) }
                }
                trimmed.startsWith("CLUB_IDS:", ignoreCase = true) -> {
                    trimmed.substringAfter(":")
                        .split(",")
                        .map { it.trim().removePrefix("[CLUB:").removeSuffix("]") }
                        .filter { it in validClubIds }
                        .forEach { foundClubIds.add(it) }
                }
                else -> keptLines.add(line)
            }
        }
        return ParsedCoachResponse(
            cleanText = keptLines.joinToString("\n").trim(),
            matchIds = foundMatchIds.distinct(),
            clubIds = foundClubIds.distinct()
        )
    }

    // --- CLUB ADMIN DASHBOARD ACTIONS ---

    fun addCourt(
        club: Club,
        courtName: String,
        sport: SportType,
        surface: String,
        indoor: Boolean,
        hourlyRate: Double
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val newCourt = CourtInfo(
                courtId = "court_${System.currentTimeMillis() % 100000}",
                name = courtName.trim().take(80).ifBlank { "Court ${club.courts.size + 1}" },
                sport = sport.name,
                surface = surface.trim().take(50).ifBlank { "Pro Surface" },
                indoor = indoor,
                hourlyRate = hourlyRate.coerceIn(10.0, 400.0),
                blockedSlots = emptyList()
            )
            val res = repository.addCourtToClub(club, newCourt)
            _actionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Added ${newCourt.name} to ${club.name}."
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Failed to add court."
            }
        }
    }

    fun updateCourtHourlyRate(club: Club, courtId: String, newRate: Double) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.updateCourtRate(club, courtId, newRate)
            _actionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Hourly rate updated to $${newRate.toInt()}/hr."
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Failed to update rate."
            }
        }
    }

    fun toggleBlockedSlot(club: Club, courtId: String, dateKey: String, hour: Int) {
        viewModelScope.launch {
            val res = repository.toggleBlockSlot(club, courtId, dateKey, hour)
            res.onSuccess {
                val slotKey = "${dateKey}_$hour"
                val wasBlocked = club.courts.firstOrNull { it.courtId == courtId }?.blockedSlots?.contains(slotKey) == true
                _snackbarMessage.value = if (wasBlocked) "Slot unblocked." else "Slot blocked for club use."
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Failed to update slot block."
            }
        }
    }

    fun createNewClub(
        name: String,
        city: String,
        address: String,
        sport: SportType,
        firstCourtName: String,
        hourlyRate: Double,
        indoor: Boolean
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.createClub(name, city, address, sport, firstCourtName, hourlyRate, indoor)
            _actionBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Club '$name' created and live!"
            }.onFailure {
                _snackbarMessage.value = it.message ?: "Failed to create club."
            }
        }
    }

    class Factory(
        private val application: Application,
        private val userId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CourtPulseViewModel(application, userId) as T
        }
    }
}
