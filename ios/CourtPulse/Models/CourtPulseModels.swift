import Foundation
import FirebaseFirestore

// MARK: - Shared Domain Enums (Byte-for-byte compatible with Android & firestore.rules)

enum SportType: String, CaseIterable, Codable, Identifiable {
    case padel = "PADEL"
    case tennis = "TENNIS"
    case pickleball = "PICKLEBALL"

    var id: String { rawValue }

    var displayName: String {
        switch self {
        case .padel: return "Padel"
        case .tennis: return "Tennis"
        case .pickleball: return "Pickleball"
        }
    }

    var systemIcon: String {
        switch self {
        case .padel: return "figure.racquetball"
        case .tennis: return "tennis.racket"
        case .pickleball: return "figure.pickleball"
        }
    }

    static func fromRaw(_ raw: String?) -> SportType {
        guard let raw else { return .padel }
        return SportType(rawValue: raw.uppercased()) ?? .padel
    }
}

enum PlayStyle: String, CaseIterable, Codable, Identifiable {
    case competitive = "COMPETITIVE"
    case tactical = "TACTICAL"
    case social = "SOCIAL"
    case aggressive = "AGGRESSIVE"

    var id: String { rawValue }

    var displayName: String {
        switch self {
        case .competitive: return "Competitive"
        case .tactical: return "Tactical"
        case .social: return "Social"
        case .aggressive: return "Aggressive"
        }
    }

    var subtitle: String {
        switch self {
        case .competitive: return "Match-play focus & ranking climb"
        case .tactical: return "Placement, lobs & patient rallies"
        case .social: return "Fun rallies & meeting local players"
        case .aggressive: return "Fast net rushes & power overheads"
        }
    }

    static func fromRaw(_ raw: String?) -> PlayStyle {
        guard let raw else { return .competitive }
        return PlayStyle(rawValue: raw.uppercased()) ?? .competitive
    }
}

enum MatchType: String, CaseIterable, Codable, Identifiable {
    case open = "OPEN"
    case privateCourt = "PRIVATE"

    var id: String { rawValue }

    var displayName: String {
        switch self {
        case .open: return "Open Match"
        case .privateCourt: return "Private Court"
        }
    }

    static func fromRaw(_ raw: String?) -> MatchType {
        guard let raw else { return .open }
        return MatchType(rawValue: raw.uppercased()) ?? .open
    }
}

enum MatchStatus: String, CaseIterable, Codable {
    case upcoming = "UPCOMING"
    case completed = "COMPLETED"
    case cancelled = "CANCELLED"

    var displayName: String {
        switch self {
        case .upcoming: return "Upcoming"
        case .completed: return "Completed"
        case .cancelled: return "Cancelled"
        }
    }

    static func fromRaw(_ raw: String?) -> MatchStatus {
        guard let raw else { return .upcoming }
        return MatchStatus(rawValue: raw.uppercased()) ?? .upcoming
    }
}

enum PaymentStatus: String, CaseIterable, Codable {
    case paid = "PAID"
    case pending = "PENDING"

    var displayName: String {
        switch self {
        case .paid: return "Paid"
        case .pending: return "Pending"
        }
    }

    static func fromRaw(_ raw: String?) -> PaymentStatus {
        guard let raw else { return .pending }
        return PaymentStatus(rawValue: raw.uppercased()) ?? .pending
    }
}

enum TimeWindow: String, CaseIterable, Identifiable {
    case all = "All Day"
    case morning = "Morning"
    case afternoon = "Afternoon"
    case evening = "Evening"

    var id: String { rawValue }

    var hourRange: ClosedRange<Int> {
        switch self {
        case .all: return 7...22
        case .morning: return 7...11
        case .afternoon: return 12...16
        case .evening: return 17...22
        }
    }
}

// MARK: - Firestore Entities

struct UserProfile: Identifiable, Codable, Equatable {
    @DocumentID var id: String?
    var userId: String = ""
    var displayName: String = ""
    var email: String?
    var preferredSport: String = SportType.padel.rawValue
    var location: String = "Austin, TX"
    var playStyle: String = PlayStyle.competitive.rawValue
    var skillLevel: Double = 3.0
    var skillTier: String = "Intermediate+"
    var skillInsight: String?
    var wins: Int = 0
    var losses: Int = 0
    var onboardingCompleted: Bool = false
    var clubManagerMode: Bool = false
    @ServerTimestamp var createdAt: Timestamp?
    @ServerTimestamp var updatedAt: Timestamp?

    var sportEnum: SportType { SportType.fromRaw(preferredSport) }
    var styleEnum: PlayStyle { PlayStyle.fromRaw(playStyle) }
    var totalMatches: Int { wins + losses }
    var winRatePercent: Int {
        totalMatches == 0 ? 0 : Int((Double(wins) * 100.0) / Double(totalMatches))
    }
}

struct MatchHistoryEntry: Identifiable, Codable, Equatable {
    @DocumentID var id: String?
    var matchId: String = ""
    var clubName: String = ""
    var sport: String = SportType.padel.rawValue
    var dateLabel: String = ""
    var scoreSummary: String = ""
    var outcome: String = "WIN"
    var ratingBefore: Double = 3.0
    var ratingAfter: Double = 3.0
    var aiFeedback: String = ""
    @ServerTimestamp var createdAt: Timestamp?

    var sportEnum: SportType { SportType.fromRaw(sport) }
    var ratingDelta: Double { ratingAfter - ratingBefore }
}

struct CourtInfo: Identifiable, Codable, Equatable, Hashable {
    var courtId: String = ""
    var name: String = ""
    var sport: String = SportType.padel.rawValue
    var surface: String = "Panoramic Glass"
    var indoor: Bool = true
    var hourlyRate: Double = 60.0
    var blockedSlots: [String] = []

    var id: String { courtId }
    var sportEnum: SportType { SportType.fromRaw(sport) }

    func toFirestoreMap() -> [String: Any] {
        [
            "courtId": courtId,
            "name": name,
            "sport": sport,
            "surface": surface,
            "indoor": indoor,
            "hourlyRate": hourlyRate,
            "blockedSlots": blockedSlots
        ]
    }
}

struct Club: Identifiable, Codable, Equatable {
    @DocumentID var id: String?
    var ownerUid: String = ""
    var name: String = ""
    var city: String = ""
    var address: String = ""
    var sports: [String] = []
    var rating: Double = 4.8
    var distanceKm: Double = 2.0
    var imageKey: String = "padel"
    var amenities: [String] = []
    var courts: [CourtInfo] = []
    var visibility: String = "PUBLIC"
    var status: String = "ACTIVE"
    @ServerTimestamp var createdAt: Timestamp?
    @ServerTimestamp var updatedAt: Timestamp?

    var stableId: String { id ?? name }
    var minHourlyRate: Double {
        courts.map(\.hourlyRate).min() ?? 0.0
    }
}

struct MatchPlayer: Identifiable, Codable, Equatable, Hashable {
    var uid: String = ""
    var name: String = ""
    var skillLevel: Double = 3.0
    var paymentStatus: String = PaymentStatus.pending.rawValue

    var id: String { uid }
    var paymentEnum: PaymentStatus { PaymentStatus.fromRaw(paymentStatus) }

    func toFirestoreMap() -> [String: Any] {
        [
            "uid": uid,
            "name": name,
            "skillLevel": skillLevel,
            "paymentStatus": paymentStatus
        ]
    }
}

struct CourtMatch: Identifiable, Codable, Equatable {
    @DocumentID var id: String?
    var clubId: String = ""
    var clubName: String = ""
    var courtId: String = ""
    var courtName: String = ""
    var sport: String = SportType.padel.rawValue
    var dateKey: String = ""
    var startHour: Int = 18
    var durationMinutes: Int = 90
    var matchType: String = MatchType.open.rawValue
    var status: String = MatchStatus.upcoming.rawValue
    var minSkill: Double = 2.5
    var maxSkill: Double = 3.5
    var maxPlayers: Int = 4
    var totalPrice: Double = 60.0
    var pricePerPlayer: Double = 15.0
    var hostUid: String = ""
    var participantUids: [String] = []
    var players: [MatchPlayer] = []
    var scoreSummary: String?
    var winnerSide: String?
    @ServerTimestamp var createdAt: Timestamp?
    @ServerTimestamp var updatedAt: Timestamp?

    var stableId: String { id ?? "\(clubId)_\(courtId)_\(dateKey)_\(startHour)" }
    var sportEnum: SportType { SportType.fromRaw(sport) }
    var matchTypeEnum: MatchType { MatchType.fromRaw(matchType) }
    var statusEnum: MatchStatus { MatchStatus.fromRaw(status) }
    var openSpots: Int { max(0, maxPlayers - players.count) }
    var paidCount: Int { players.filter { $0.paymentEnum == .paid }.count }
    var collectedAmount: Double { Double(paidCount) * pricePerPlayer }
}

// MARK: - UI & AI Support Types

struct DateOption: Identifiable, Equatable {
    let dateKey: String
    let dayShort: String
    let dayNumber: String
    let fullLabel: String
    var id: String { dateKey }
}

struct AiMatchRecommendation: Identifiable, Equatable, Codable {
    let matchId: String
    let compatibilityPercent: Int
    let headline: String
    let reasoning: String
    var id: String { matchId }
}

struct SkillEstimateResult: Equatable, Codable {
    let skillLevel: Double
    let skillTier: String
    let insight: String
    let strength: String
    let focusArea: String
}

struct PostMatchRatingResult: Equatable, Codable {
    let newSkillLevel: Double
    let delta: Double
    let skillTier: String
    let feedback: String
}

struct AiChatMessage: Identifiable, Equatable {
    let id: String
    let fromUser: Boolean
    var text: String
    var recommendedMatchIds: [String] = []
    var recommendedClubIds: [String] = []
    var streaming: Bool = false
}

typealias Boolean = Bool

struct SkillQuizQuestion: Identifiable {
    let id: String
    let prompt: String
    let options: [String]
}

// MARK: - Formatting & Domain Helpers

func formatHourSlot(_ hour: Int) -> String {
    let normalized = min(max(hour, 0), 23)
    let suffix = normalized < 12 ? "AM" : "PM"
    let h12: Int
    switch normalized {
    case 0: h12 = 12
    case 13...23: h12 = normalized - 12
    default: h12 = normalized
    }
    return "\(h12):00 \(suffix)"
}

func skillTierForRating(_ rating: Double) -> String {
    switch rating {
    case ..<2.0: return "Rookie"
    case ..<3.0: return "Club Player"
    case ..<4.0: return "Intermediate+"
    case ..<5.0: return "Advanced"
    case ..<6.0: return "Competitive Pro"
    default: return "Elite Tour"
    }
}

func upcomingDateOptions(days: Int = 7) -> [DateOption] {
    let calendar = Calendar.current
    let today = Date()
    let keyFormatter = DateFormatter()
    keyFormatter.dateFormat = "yyyy-MM-dd"
    let dayShortFormatter = DateFormatter()
    dayShortFormatter.dateFormat = "EEE"
    let dayNumFormatter = DateFormatter()
    dayNumFormatter.dateFormat = "d"
    let fullFormatter = DateFormatter()
    fullFormatter.dateFormat = "EEE, MMM d"

    return (0..<days).compactMap { offset in
        guard let date = calendar.date(byAdding: .day, value: offset, to: today) else { return nil }
        let label = offset == 0 ? "Today" : (offset == 1 ? "Tomorrow" : fullFormatter.string(from: date))
        return DateOption(
            dateKey: keyFormatter.string(from: date),
            dayShort: offset == 0 ? "TOD" : dayShortFormatter.string(from: date).uppercased(),
            dayNumber: dayNumFormatter.string(from: date),
            fullLabel: label
        )
    }
}

let defaultSkillQuizQuestions: [SkillQuizQuestion] = [
    SkillQuizQuestion(
        id: "experience",
        prompt: "How long have you been playing racket sports regularly?",
        options: [
            "Just starting out (< 6 months)",
            "6 months – 2 years recreational",
            "2 – 5 years club play",
            "5+ years competitive / tournament play"
        ]
    ),
    SkillQuizQuestion(
        id: "rally",
        prompt: "In a typical rally, how consistent are your groundstrokes?",
        options: [
            "Still working on keeping 3–4 balls in play",
            "Steady medium-pace rallies, occasional unforced errors",
            "Reliable depth & direction under pressure",
            "Heavy pace, spin control & tactical point construction"
        ]
    ),
    SkillQuizQuestion(
        id: "net_glass",
        prompt: "How comfortable are you at the net (and off the glass in padel / kitchen in pickleball)?",
        options: [
            "Prefer staying back; net exchanges feel rushed",
            "Basic volleys; learning lob defense & transitions",
            "Confident taking the net, crisp volleys & controlled lobs",
            "Dominate the net with bandejas, drops, and counter-attacks"
        ]
    ),
    SkillQuizQuestion(
        id: "serve_return",
        prompt: "How would you rate your serve and return reliability?",
        options: [
            "Focused on getting serves cleanly into the box",
            "Consistent first serves with basic placement",
            "Targeted serves with spin and deep returns",
            "Weaponized serves & aggressive return-and-rush patterns"
        ]
    ),
    SkillQuizQuestion(
        id: "match_pace",
        prompt: "What kind of matches do you feel best competing in?",
        options: [
            "Relaxed beginner clinics & friendly intro games",
            "Social club matches with balanced rallies",
            "Competitive league & ranked open matches",
            "High-intensity open tournaments & top-flight ladders"
        ]
    )
]
