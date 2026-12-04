import AuthenticationServices
import FirebaseAuth
import Foundation
import Observation

enum AppTab: Int, Hashable {
    case home, book, matches, aiCoach, profile
}

@MainActor
@Observable
final class CourtPulseStore {
    // Services
    let authService = AuthService()
    let repository = CourtPulseRepository()
    let aiService = AiCoachService()

    // Navigation & Global UI
    var selectedTab: AppTab = .home
    var activeMatchId: String?
    var toastMessage: String?
    var errorBanner: String?
    var isAuthBusy: Bool = false

    // Session & Live Firestore State
    var currentUser: User?
    var profile: UserProfile?
    var matchHistory: [MatchHistoryEntry] = []
    var clubs: [Club] = []
    var matches: [CourtMatch] = []
    var favoriteClubIds: Set<String> = []

    // Book Discovery Filters
    var searchQuery: String = ""
    var selectedSportFilter: SportType? = nil
    var selectedDateKey: String = upcomingDateOptions().first?.dateKey ?? ""
    var selectedTimeWindow: TimeWindow = .all
    var maxHourlyPrice: Double = 120.0

    // AI State
    var aiRecommendations: [AiMatchRecommendation] = []
    var isLoadingMatchmaker: Bool = false
    var aiErrorMessage: String?
    var chatMessages: [AiChatMessage] = [
        AiChatMessage(
            id: "welcome",
            fromUser: false,
            text: "Hey! I'm your CourtPulse AI Coach. Ask me to find tonight's best padel, tennis, or pickleball open matches, or ask for quick tactical tips."
        )
    ]
    var isStreamingChat: Bool = false

    private var authStateHandle: AuthStateDidChangeListenerHandle?

    init() {
        authStateHandle = Auth.auth().addStateDidChangeListener { [weak self] _, user in
            Task { @MainActor [weak self] in
                guard let self else { return }
                self.handleAuthChange(user)
            }
        }
    }

    var isSignedIn: Bool { currentUser != nil }
    var needsOnboarding: Bool { isSignedIn && (profile?.onboardingCompleted == false) }

    var upcomingOpenMatches: [CourtMatch] {
        matches.filter { $0.matchTypeEnum == .open && $0.statusEnum == .upcoming }
    }

    var myMatches: [CourtMatch] {
        guard let uid = currentUser?.uid else { return [] }
        return matches.filter { $0.participantUids.contains(uid) || $0.hostUid == uid }
    }

    var filteredClubs: [Club] {
        clubs.filter { club in
            let matchesSearch = searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ||
                club.name.localizedCaseInsensitiveContains(searchQuery) ||
                club.city.localizedCaseInsensitiveContains(searchQuery)
            let matchesSport = selectedSportFilter == nil || club.sports.contains(selectedSportFilter!.rawValue)
            let matchesPrice = club.minHourlyRate <= maxHourlyPrice
            return matchesSearch && matchesSport && matchesPrice
        }
    }

    // MARK: - Auth Lifecycle

    private func handleAuthChange(_ user: User?) {
        repository.detachAllListeners()
        currentUser = user
        guard let user else {
            profile = nil
            matchHistory = []
            clubs = []
            matches = []
            return
        }

        Task {
            try? await repository.ensureUserProfile(user: user)
            await repository.seedSampleDataIfNeeded(
                uid: user.uid,
                displayName: user.displayName ?? "Court Player"
            )
            repository.observeUserProfile(uid: user.uid) { [weak self] prof in
                Task { @MainActor in self?.profile = prof }
            }
            repository.observeMatchHistory(uid: user.uid) { [weak self] items in
                Task { @MainActor in self?.matchHistory = items }
            }
            repository.observeClubs { [weak self] clubList in
                Task { @MainActor in self?.clubs = clubList }
            }
            repository.observeMatches(uid: user.uid) { [weak self] matchList in
                Task { @MainActor in self?.matches = matchList }
            }
        }
    }

    func completeAppleSignIn(_ result: Result<ASAuthorization, Error>) {
        isAuthBusy = true
        errorBanner = nil
        Task {
            defer { isAuthBusy = false }
            do {
                let auth = try result.get()
                _ = try await authService.signInWithApple(authorization: auth)
                showToast("Signed in with Apple")
            } catch {
                errorBanner = error.localizedDescription
            }
        }
    }

    func signInWithGoogle() {
        isAuthBusy = true
        errorBanner = nil
        Task {
            defer { isAuthBusy = false }
            do {
                _ = try await authService.signInWithGoogle()
                showToast("Signed in with Google")
            } catch {
                errorBanner = error.localizedDescription
            }
        }
    }

    func signOut() {
        do {
            try authService.signOut()
            showToast("Signed out")
        } catch {
            errorBanner = error.localizedDescription
        }
    }

    func deleteAccount() {
        guard let uid = currentUser?.uid else { return }
        Task {
            do {
                try await repository.deleteUserProfileDocument(uid: uid)
                try await authService.deleteCurrentAccount()
                showToast("Account deleted")
            } catch {
                errorBanner = "Delete account failed (you may need to sign in again first): \(error.localizedDescription)"
            }
        }
    }

    // MARK: - Onboarding & Profile Actions

    func saveOnboarding(
        displayName: String,
        sport: SportType,
        location: String,
        playStyle: PlayStyle,
        skillLevel: Double,
        skillTier: String,
        skillInsight: String?
    ) async -> Bool {
        guard let user = currentUser else { return false }
        do {
            try await repository.saveOnboardingAndSkill(
                uid: user.uid,
                displayName: displayName,
                email: user.email,
                sport: sport,
                location: location,
                playStyle: playStyle,
                skillLevel: skillLevel,
                skillTier: skillTier,
                skillInsight: skillInsight
            )
            showToast("Profile calibrated at \(String(format: "%.2f", skillLevel))")
            return true
        } catch {
            errorBanner = error.localizedDescription
            return false
        }
    }

    func toggleClubManagerMode(_ enabled: Bool) {
        guard let uid = currentUser?.uid else { return }
        Task {
            do {
                try await repository.setClubManagerMode(uid: uid, enabled: enabled)
            } catch {
                errorBanner = error.localizedDescription
            }
        }
    }

    func toggleFavoriteClub(_ clubId: String) {
        if favoriteClubIds.contains(clubId) {
            favoriteClubIds.remove(clubId)
        } else {
            favoriteClubIds.insert(clubId)
        }
    }

    // MARK: - Booking, Matches & Split Payments

    func isSlotAvailable(club: Club, court: CourtInfo, dateKey: String, hour: Int) -> Bool {
        let blockKey = "\(dateKey)_\(hour)"
        if court.blockedSlots.contains(blockKey) { return false }
        let conflict = matches.contains { match in
            match.statusEnum == .upcoming &&
            match.clubId == club.id &&
            match.courtId == court.courtId &&
            match.dateKey == dateKey &&
            match.startHour == hour
        }
        return !conflict
    }

    func bookCourt(
        club: Club,
        court: CourtInfo,
        dateKey: String,
        startHour: Int,
        durationMinutes: Int,
        matchType: MatchType,
        minSkill: Double,
        maxSkill: Double,
        maxPlayers: Int
    ) async -> String? {
        guard let profile else { return nil }
        do {
            let newId = try await repository.createMatch(
                club: club,
                court: court,
                dateKey: dateKey,
                startHour: startHour,
                durationMinutes: durationMinutes,
                matchType: matchType,
                minSkill: minSkill,
                maxSkill: maxSkill,
                maxPlayers: maxPlayers,
                hostProfile: profile
            )
            showToast("\(matchType.displayName) booked at \(club.name)")
            activeMatchId = newId
            selectedTab = .matches
            return newId
        } catch {
            errorBanner = error.localizedDescription
            return nil
        }
    }

    func joinMatch(_ match: CourtMatch) {
        guard let id = match.id, let profile else { return }
        Task {
            do {
                try await repository.joinOpenMatch(matchId: id, profile: profile)
                showToast("Joined match! Complete your split payment when ready.")
            } catch {
                errorBanner = error.localizedDescription
            }
        }
    }

    func leaveMatch(_ match: CourtMatch) {
        guard let id = match.id, let uid = currentUser?.uid else { return }
        Task {
            do {
                try await repository.leaveMatch(matchId: id, uid: uid)
                showToast("Left match roster")
            } catch {
                errorBanner = error.localizedDescription
            }
        }
    }

    func confirmSplitPayment(match: CourtMatch, targetUid: String) {
        guard let id = match.id else { return }
        Task {
            do {
                try await repository.markPlayerPaid(matchId: id, targetUid: targetUid)
                showToast("Split payment marked as Paid")
            } catch {
                errorBanner = error.localizedDescription
            }
        }
    }

    func logMatchResult(
        match: CourtMatch,
        won: Bool,
        scoreSummary: String,
        useAiRecalibration: Bool
    ) async -> Bool {
        guard let profile else { return false }
        var newLevel = profile.skillLevel
        var newTier = profile.skillTier
        var feedback = won ? "Match victory recorded cleanly." : "Match result recorded — keep building consistency."

        if useAiRecalibration {
            do {
                let aiResult = try await aiService.recalibrateSkillAfterMatch(
                    profile: profile,
                    match: match,
                    won: won,
                    scoreSummary: scoreSummary
                )
                newLevel = aiResult.newSkillLevel
                newTier = aiResult.skillTier
                feedback = aiResult.feedback
            } catch {
                errorBanner = "AI recalibration unavailable (\(error.localizedDescription)). Use 'Save Score Only' to record immediately."
                return false
            }
        } else {
            let delta = won ? 0.08 : -0.05
            newLevel = min(max(profile.skillLevel + delta, 1.0), 7.0)
            newTier = skillTierForRating(newLevel)
        }

        do {
            try await repository.completeMatchAndLogResult(
                match: match,
                profile: profile,
                won: won,
                scoreSummary: scoreSummary,
                newSkillLevel: newLevel,
                newSkillTier: newTier,
                aiFeedback: feedback
            )
            showToast("Result saved • New rating \(String(format: "%.2f", newLevel))")
            return true
        } catch {
            errorBanner = error.localizedDescription
            return false
        }
    }

    // MARK: - Club Admin Actions

    func addCourt(to club: Club, name: String, sport: SportType, surface: String, indoor: Bool, hourlyRate: Double) {
        guard let clubId = club.id else { return }
        var courts = club.courts
        let newCourt = CourtInfo(
            courtId: "court_\(UUID().uuidString.prefix(6))",
            name: name,
            sport: sport.rawValue,
            surface: surface,
            indoor: indoor,
            hourlyRate: max(15.0, hourlyRate),
            blockedSlots: []
        )
        courts.append(newCourt)
        Task {
            do {
                try await repository.updateClubCourts(clubId: clubId, updatedCourts: courts)
                showToast("Added \(name)")
            } catch {
                errorBanner = error.localizedDescription
            }
        }
    }

    func updateCourtRate(club: Club, courtId: String, newRate: Double) {
        guard let clubId = club.id else { return }
        let updated = club.courts.map { court -> CourtInfo in
            var copy = court
            if copy.courtId == courtId { copy.hourlyRate = max(15.0, newRate) }
            return copy
        }
        Task {
            do {
                try await repository.updateClubCourts(clubId: clubId, updatedCourts: updated)
                showToast("Updated hourly rate to $\(Int(newRate))/hr")
            } catch {
                errorBanner = error.localizedDescription
            }
        }
    }

    func toggleBlockedSlot(club: Club, courtId: String, dateKey: String, hour: Int) {
        guard let clubId = club.id else { return }
        let slotKey = "\(dateKey)_\(hour)"
        let updated = club.courts.map { court -> CourtInfo in
            var copy = court
            if copy.courtId == courtId {
                if copy.blockedSlots.contains(slotKey) {
                    copy.blockedSlots.removeAll { $0 == slotKey }
                } else {
                    copy.blockedSlots.append(slotKey)
                }
            }
            return copy
        }
        Task {
            do {
                try await repository.updateClubCourts(clubId: clubId, updatedCourts: updated)
            } catch {
                errorBanner = error.localizedDescription
            }
        }
    }

    // MARK: - AI Matchmaker & Coach Chat

    func refreshAiMatchmaker() {
        guard let profile else { return }
        isLoadingMatchmaker = true
        aiErrorMessage = nil
        Task {
            defer { isLoadingMatchmaker = false }
            do {
                aiRecommendations = try await aiService.recommendOpenMatches(
                    profile: profile,
                    openMatches: upcomingOpenMatches
                )
            } catch {
                aiErrorMessage = error.localizedDescription
            }
        }
    }

    func sendCoachQuery(_ query: String) {
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, let profile, !isStreamingChat else { return }

        chatMessages.append(AiChatMessage(id: UUID().uuidString, fromUser: true, text: trimmed))
        let replyId = UUID().uuidString
        chatMessages.append(AiChatMessage(id: replyId, fromUser: false, text: "", streaming: true))
        isStreamingChat = true

        Task {
            defer { isStreamingChat = false }
            do {
                var latest = ""
                let stream = aiService.streamCoachReply(
                    userQuery: trimmed,
                    profile: profile,
                    clubs: clubs,
                    openMatches: upcomingOpenMatches,
                    recentHistory: chatMessages
                )
                for try await partial in stream {
                    latest = partial
                    updateBotMessage(id: replyId, rawText: partial, streaming: true)
                }
                updateBotMessage(id: replyId, rawText: latest, streaming: false)
            } catch {
                updateBotMessage(
                    id: replyId,
                    rawText: "I couldn't reach Gemini right now: \(error.localizedDescription)",
                    streaming: false
                )
            }
        }
    }

    private func updateBotMessage(id: String, rawText: String, streaming: Bool) {
        guard let idx = chatMessages.firstIndex(where: { $0.id == id }) else { return }
        var lines = rawText.components(separatedBy: .newlines)
        var matchIds: [String] = []
        var clubIds: [String] = []

        lines.removeAll { line in
            let trimmed = line.trimmingCharacters(in: .whitespaces)
            if trimmed.hasPrefix("MATCH_IDS:") {
                matchIds = trimmed.replacingOccurrences(of: "MATCH_IDS:", with: "")
                    .split(separator: ",").map { $0.trimmingCharacters(in: .whitespaces) }
                return true
            }
            if trimmed.hasPrefix("CLUB_IDS:") {
                clubIds = trimmed.replacingOccurrences(of: "CLUB_IDS:", with: "")
                    .split(separator: ",").map { $0.trimmingCharacters(in: .whitespaces) }
                return true
            }
            return false
        }

        chatMessages[idx].text = lines.joined(separator: "\n").trimmingCharacters(in: .whitespacesAndNewlines)
        chatMessages[idx].recommendedMatchIds = matchIds
        chatMessages[idx].recommendedClubIds = clubIds
        chatMessages[idx].streaming = streaming
    }

    func showToast(_ message: String) {
        toastMessage = message
        Task {
            try? await Task.sleep(for: .seconds(2.6))
            if toastMessage == message { toastMessage = nil }
        }
    }
}
