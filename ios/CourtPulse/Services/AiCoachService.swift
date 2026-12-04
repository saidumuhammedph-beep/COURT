import FirebaseAILogic
import Foundation

final class AiCoachService {
    static let modelName = "gemini-3.8-flash"

    private let ai = FirebaseAI.firebaseAI(backend: .googleAI())

    private lazy var skillQuizModel: GenerativeModel = {
        let schema = Schema.object(properties: [
            "skillLevel": .double(description: "Calibrated racket sports rating between 1.0 and 7.0"),
            "skillTier": .string(description: "Short tier label like Rookie, Club Player, Intermediate+, Advanced, Competitive Pro"),
            "insight": .string(description: "Concise 1-2 sentence assessment of the player's current level"),
            "strength": .string(description: "Primary on-court strength in 4-8 words"),
            "focusArea": .string(description: "Top technical focus area in 4-8 words")
        ])
        return ai.generativeModel(
            modelName: Self.modelName,
            generationConfig: GenerationConfig(
                responseMIMEType: "application/json",
                responseSchema: schema
            )
        )
    }()

    private lazy var postMatchModel: GenerativeModel = {
        let schema = Schema.object(properties: [
            "newSkillLevel": .double(description: "Updated rating between 1.0 and 7.0"),
            "delta": .double(description: "Rating change, positive for gains and negative for drops"),
            "skillTier": .string(description: "Updated tier label"),
            "feedback": .string(description: "Concise 1-2 sentence coaching explanation of the rating shift")
        ])
        return ai.generativeModel(
            modelName: Self.modelName,
            generationConfig: GenerationConfig(
                responseMIMEType: "application/json",
                responseSchema: schema
            )
        )
    }()

    private lazy var matchmakerModel: GenerativeModel = {
        let itemSchema = Schema.object(properties: [
            "matchId": .string(description: "Exact matchId from the provided list"),
            "compatibilityPercent": .integer(description: "Compatibility score from 65 to 99"),
            "headline": .string(description: "Punchy 3-6 word headline like Prime Evening Padel Fit"),
            "reasoning": .string(description: "1-2 concise sentences explaining skill, sport, and pace fit")
        ])
        let schema = Schema.object(properties: [
            "recommendations": .array(items: itemSchema, description: "Top 1 to 3 ranked open matches for this player")
        ])
        return ai.generativeModel(
            modelName: Self.modelName,
            generationConfig: GenerationConfig(
                responseMIMEType: "application/json",
                responseSchema: schema
            )
        )
    }()

    private lazy var chatModel: GenerativeModel = {
        ai.generativeModel(modelName: Self.modelName)
    }()

    func estimateSkillFromQuiz(
        sport: SportType,
        playStyle: PlayStyle,
        answers: [String: String]
    ) async throws -> SkillEstimateResult {
        let formatted = answers.map { "- \($0.key): \($0.value)" }.joined(separator: "\n")
        let prompt = """
        You are an expert racket sports rating certifier (Playtomic 1.0–7.0 scale) for \(sport.displayName).
        Evaluate this player's onboarding assessment and return a realistic calibrated skill rating.
        Play style: \(playStyle.displayName) (\(playStyle.subtitle))
        Quiz responses:
        \(formatted)
        Scale guide: 1.0-1.9 Beginner, 2.0-2.9 Club Player, 3.0-3.9 Intermediate+, 4.0-4.9 Advanced, 5.0-5.9 Competitive Pro, 6.0-7.0 Elite Tour.
        Return precise 2-decimal skillLevel (e.g. 3.25).
        """
        let response = try await skillQuizModel.generateContent(prompt)
        guard let raw = response.text, let data = raw.data(using: .utf8) else {
            throw NSError(domain: "AiCoachService", code: 500, userInfo: [NSLocalizedDescriptionKey: "AI returned an empty skill estimate."])
        }
        let decoded = try JSONDecoder().decode(SkillEstimateResult.self, from: data)
        let clamped = min(max(decoded.skillLevel, 1.0), 7.0)
        return SkillEstimateResult(
            skillLevel: clamped,
            skillTier: decoded.skillTier.isEmpty ? skillTierForRating(clamped) : decoded.skillTier,
            insight: decoded.insight,
            strength: decoded.strength,
            focusArea: decoded.focusArea
        )
    }

    func recalibrateSkillAfterMatch(
        profile: UserProfile,
        match: CourtMatch,
        won: Bool,
        scoreSummary: String
    ) async throws -> PostMatchRatingResult {
        let avgLevel = (match.minSkill + match.maxSkill) / 2.0
        let prompt = """
        You are a racket sports ELO / Playtomic rating engine (1.0–7.0 scale).
        Calculate the player's updated rating after this \(match.sportEnum.displayName) match.
        Current rating: \(String(format: "%.2f", profile.skillLevel)) (\(profile.skillTier))
        Career W-L: \(profile.wins)-\(profile.losses)
        Match level range: \(String(format: "%.1f", match.minSkill))-\(String(format: "%.1f", match.maxSkill)) (avg \(String(format: "%.2f", avgLevel)))
        Outcome: \(won ? "WIN" : "LOSS")
        Score: \(scoreSummary)
        Rules: A single match adjusts rating realistically by 0.04 to 0.25.
        """
        let response = try await postMatchModel.generateContent(prompt)
        guard let raw = response.text, let data = raw.data(using: .utf8) else {
            throw NSError(domain: "AiCoachService", code: 500, userInfo: [NSLocalizedDescriptionKey: "AI returned an empty post-match rating."])
        }
        let decoded = try JSONDecoder().decode(PostMatchRatingResult.self, from: data)
        let clamped = min(max(decoded.newSkillLevel, 1.0), 7.0)
        return PostMatchRatingResult(
            newSkillLevel: clamped,
            delta: decoded.delta,
            skillTier: decoded.skillTier.isEmpty ? skillTierForRating(clamped) : decoded.skillTier,
            feedback: decoded.feedback
        )
    }

    func recommendOpenMatches(
        profile: UserProfile,
        openMatches: [CourtMatch]
    ) async throws -> [AiMatchRecommendation] {
        guard !openMatches.isEmpty else { return [] }
        let catalog = openMatches.compactMap { match -> String? in
            guard let id = match.id else { return nil }
            return "matchId=\(id) | sport=\(match.sport) | club=\(match.clubName) | date=\(match.dateKey) at \(formatHourSlot(match.startHour)) | skill=\(match.minSkill)-\(match.maxSkill) | spots=\(match.players.count)/\(match.maxPlayers) | splitPrice=$\(String(format: "%.2f", match.pricePerPlayer))"
        }.joined(separator: "\n")

        let prompt = """
        You are CourtPulse's AI Matchmaker. Rank the best open matches (up to 3) for this player.
        Player: \(profile.displayName)
        Preferred Sport: \(profile.sportEnum.displayName)
        Skill Level: \(String(format: "%.2f", profile.skillLevel)) (\(profile.skillTier))
        Play Style: \(profile.styleEnum.displayName) (\(profile.styleEnum.subtitle))
        Location: \(profile.location)

        Available Open Matches:
        \(catalog)

        Only return matchIds that appear verbatim above.
        """
        struct Wrapper: Codable { let recommendations: [AiMatchRecommendation] }
        let response = try await matchmakerModel.generateContent(prompt)
        guard let raw = response.text, let data = raw.data(using: .utf8) else { return [] }
        let decoded = try JSONDecoder().decode(Wrapper.self, from: data)
        let validIds = Set(openMatches.compactMap(\.id))
        return decoded.recommendations.filter { validIds.contains($0.matchId) }
    }

    func streamCoachReply(
        userQuery: String,
        profile: UserProfile,
        clubs: [Club],
        openMatches: [CourtMatch],
        recentHistory: [AiChatMessage]
    ) -> AsyncThrowingStream<String, Error> {
        AsyncThrowingStream { continuation in
            Task {
                do {
                    let matchesContext = openMatches.isEmpty ? "No open matches currently listed." : openMatches.compactMap { m -> String? in
                        guard let id = m.id else { return nil }
                        return "- [MATCH:\(id)] \(m.sportEnum.displayName) at \(m.clubName) (\(m.courtName)), \(m.dateKey) \(formatHourSlot(m.startHour)), level \(m.minSkill)-\(m.maxSkill), \(m.players.count)/\(m.maxPlayers) players, $\(Int(m.pricePerPlayer))/player"
                    }.joined(separator: "\n")

                    let clubsContext = clubs.compactMap { c -> String? in
                        guard let id = c.id else { return nil }
                        let courts = c.courts.map { "\($0.name) (\($0.sport), $\(Int($0.hourlyRate))/hr)" }.joined(separator: "; ")
                        return "- [CLUB:\(id)] \(c.name) in \(c.city) (\(c.distanceKm)km, rating \(c.rating)): \(courts)"
                    }.joined(separator: "\n")

                    let historyContext = recentHistory.suffix(4).map {
                        "\($0.fromUser ? "Player" : "AI Coach"): \($0.text)"
                    }.joined(separator: "\n")

                    let prompt = """
                    You are CourtPulse AI Coach — an energetic, concise racket sports concierge and tactical coach for Padel, Tennis, and Pickleball.
                    Player Profile: \(profile.displayName), Level \(String(format: "%.2f", profile.skillLevel)) (\(profile.skillTier)), Preferred Sport: \(profile.sportEnum.displayName), Style: \(profile.styleEnum.displayName), Location: \(profile.location).

                    Live Open Matches right now:
                    \(matchesContext)

                    Live Nearby Clubs:
                    \(clubsContext)

                    Recent conversation:
                    \(historyContext)

                    Player's request: "\(userQuery)"

                    Instructions:
                    1. Answer helpfully and concisely (3-5 crisp sentences max) using ONLY the live matches and clubs above when recommending slots.
                    2. Whenever you recommend specific open matches, append their exact tags at the very end on a new line: MATCH_IDS:id1,id2
                    3. Whenever you recommend specific clubs, append their exact tags at the very end on a new line: CLUB_IDS:clubId1
                    4. Keep tone athletic, direct, and actionable.
                    """

                    var accumulated = ""
                    let stream = try chatModel.generateContentStream(prompt)
                    for try await chunk in stream {
                        if let text = chunk.text, !text.isEmpty {
                            accumulated += text
                            continuation.yield(accumulated)
                        }
                    }
                    continuation.finish()
                } catch {
                    continuation.finish(throwing: error)
                }
            }
        }
    }
}
