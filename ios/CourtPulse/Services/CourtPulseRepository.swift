import FirebaseAuth
import FirebaseFirestore
import Foundation

final class CourtPulseRepository {
    /// Shared named Firestore database matching Android's `firebase_applet_config.xml`.
    static let sharedDatabaseID = "ai-studio-android-courtmat-24d410f6-1576-4faa-9d71-597581d4f2c9"

    private let db: Firestore
    private var listeners: [ListenerRegistration] = []

    init() {
        self.db = Firestore.firestore(database: Self.sharedDatabaseID)
    }

    func detachAllListeners() {
        listeners.forEach { $0.remove() }
        listeners.removeAll()
    }

    // MARK: - Profile & Match History Listeners

    func observeUserProfile(uid: String, onChange: @escaping (UserProfile?) -> Void) {
        let reg = db.collection("users").document(uid).addSnapshotListener { snapshot, error in
            if let error {
                print("[CourtPulseRepository] Profile listener error: \(error.localizedDescription)")
                return
            }
            guard let snapshot, snapshot.exists else {
                onChange(nil)
                return
            }
            onChange(try? snapshot.data(as: UserProfile.self))
        }
        listeners.append(reg)
    }

    func observeMatchHistory(uid: String, onChange: @escaping ([MatchHistoryEntry]) -> Void) {
        let reg = db.collection("users").document(uid).collection("matchHistory")
            .order(by: "createdAt", descending: true)
            .addSnapshotListener { snapshot, error in
                if let error {
                    print("[CourtPulseRepository] History listener error: \(error.localizedDescription)")
                    return
                }
                let entries = snapshot?.documents.compactMap { try? $0.data(as: MatchHistoryEntry.self) } ?? []
                onChange(entries)
            }
        listeners.append(reg)
    }

    func observeClubs(onChange: @escaping ([Club]) -> Void) {
        let reg = db.collection("clubs")
            .whereField("visibility", isEqualTo: "PUBLIC")
            .whereField("status", isEqualTo: "ACTIVE")
            .addSnapshotListener { snapshot, error in
                if let error {
                    print("[CourtPulseRepository] Clubs listener error: \(error.localizedDescription)")
                    return
                }
                let clubs = (snapshot?.documents.compactMap { try? $0.data(as: Club.self) } ?? [])
                    .sorted { $0.distanceKm < $1.distanceKm }
                onChange(clubs)
            }
        listeners.append(reg)
    }

    /// Uses two scoped listeners matching `firestore.rules` (OPEN matches + matches where user is a participant).
    func observeMatches(uid: String, onChange: @escaping ([CourtMatch]) -> Void) {
        var openMatchesById: [String: CourtMatch] = [:]
        var userMatchesById: [String: CourtMatch] = [:]

        func emitMerged() {
            var merged = openMatchesById
            for (k, v) in userMatchesById { merged[k] = v }
            let sorted = merged.values.sorted { lhs, rhs in
                if lhs.dateKey != rhs.dateKey { return lhs.dateKey < rhs.dateKey }
                return lhs.startHour < rhs.startHour
            }
            onChange(sorted)
        }

        let openReg = db.collection("matches")
            .whereField("matchType", isEqualTo: MatchType.open.rawValue)
            .addSnapshotListener { snapshot, error in
                if let error {
                    print("[CourtPulseRepository] Open matches listener error: \(error.localizedDescription)")
                    return
                }
                openMatchesById = Dictionary(
                    uniqueKeysWithValues: (snapshot?.documents.compactMap { doc -> (String, CourtMatch)? in
                        guard let match = try? doc.data(as: CourtMatch.self) else { return nil }
                        return (doc.documentID, match)
                    } ?? [])
                )
                emitMerged()
            }

        let mineReg = db.collection("matches")
            .whereField("participantUids", arrayContains: uid)
            .addSnapshotListener { snapshot, error in
                if let error {
                    print("[CourtPulseRepository] User matches listener error: \(error.localizedDescription)")
                    return
                }
                userMatchesById = Dictionary(
                    uniqueKeysWithValues: (snapshot?.documents.compactMap { doc -> (String, CourtMatch)? in
                        guard let match = try? doc.data(as: CourtMatch.self) else { return nil }
                        return (doc.documentID, match)
                    } ?? [])
                )
                emitMerged()
            }

        listeners.append(contentsOf: [openReg, mineReg])
    }

    // MARK: - Profile Mutations

    func ensureUserProfile(user: User) async throws {
        let ref = db.collection("users").document(user.uid)
        let snap = try await ref.getDocument()
        guard !snap.exists else { return }

        let displayName = (user.displayName?.trimmingCharacters(in: .whitespacesAndNewlines)).flatMap { $0.isEmpty ? nil : $0 } ?? "Court Player"
        var payload: [String: Any] = [
            "userId": user.uid,
            "displayName": displayName,
            "preferredSport": SportType.padel.rawValue,
            "location": "Austin, TX",
            "playStyle": PlayStyle.competitive.rawValue,
            "skillLevel": 3.0,
            "skillTier": skillTierForRating(3.0),
            "wins": 0,
            "losses": 0,
            "onboardingCompleted": false,
            "clubManagerMode": false,
            "createdAt": FieldValue.serverTimestamp(),
            "updatedAt": FieldValue.serverTimestamp()
        ]
        if let email = user.email, !email.isEmpty {
            payload["email"] = email
        }
        try await ref.setData(payload)
    }

    func saveOnboardingAndSkill(
        uid: String,
        displayName: String,
        email: String?,
        sport: SportType,
        location: String,
        playStyle: PlayStyle,
        skillLevel: Double,
        skillTier: String,
        skillInsight: String?
    ) async throws {
        let clampedRating = min(max(skillLevel, 1.0), 7.0)
        let cleanName = displayName.trimmingCharacters(in: .whitespacesAndNewlines)
        let cleanLocation = location.trimmingCharacters(in: .whitespacesAndNewlines)
        let ref = db.collection("users").document(uid)
        let snap = try await ref.getDocument()

        if snap.exists {
            var update: [String: Any] = [
                "displayName": cleanName.isEmpty ? "Court Player" : String(cleanName.prefix(80)),
                "preferredSport": sport.rawValue,
                "location": cleanLocation.isEmpty ? "Austin, TX" : String(cleanLocation.prefix(100)),
                "playStyle": playStyle.rawValue,
                "skillLevel": clampedRating,
                "skillTier": String(skillTier.prefix(50)),
                "onboardingCompleted": true,
                "updatedAt": FieldValue.serverTimestamp()
            ]
            if let skillInsight, !skillInsight.isEmpty {
                update["skillInsight"] = String(skillInsight.prefix(400))
            }
            try await ref.updateData(update)
        } else {
            var create: [String: Any] = [
                "userId": uid,
                "displayName": cleanName.isEmpty ? "Court Player" : String(cleanName.prefix(80)),
                "preferredSport": sport.rawValue,
                "location": cleanLocation.isEmpty ? "Austin, TX" : String(cleanLocation.prefix(100)),
                "playStyle": playStyle.rawValue,
                "skillLevel": clampedRating,
                "skillTier": String(skillTier.prefix(50)),
                "wins": 0,
                "losses": 0,
                "onboardingCompleted": true,
                "clubManagerMode": false,
                "createdAt": FieldValue.serverTimestamp(),
                "updatedAt": FieldValue.serverTimestamp()
            ]
            if let email, !email.isEmpty { create["email"] = email }
            if let skillInsight, !skillInsight.isEmpty { create["skillInsight"] = String(skillInsight.prefix(400)) }
            try await ref.setData(create)
        }
    }

    func setClubManagerMode(uid: String, enabled: Bool) async throws {
        try await db.collection("users").document(uid).updateData([
            "clubManagerMode": enabled,
            "updatedAt": FieldValue.serverTimestamp()
        ])
    }

    func deleteUserProfileDocument(uid: String) async throws {
        try await db.collection("users").document(uid).delete()
    }

    // MARK: - Matches & Split Payments (Atomic Transactions)

    func createMatch(
        club: Club,
        court: CourtInfo,
        dateKey: String,
        startHour: Int,
        durationMinutes: Int,
        matchType: MatchType,
        minSkill: Double,
        maxSkill: Double,
        maxPlayers: Int,
        hostProfile: UserProfile
    ) async throws -> String {
        guard let clubId = club.id else { throw NSError(domain: "CourtPulse", code: 400, userInfo: [NSLocalizedDescriptionKey: "Invalid club ID."]) }
        let totalPrice = max(10.0, court.hourlyRate * (Double(durationMinutes) / 60.0))
        let splitCount = max(2, min(4, maxPlayers))
        let perPlayer = ((totalPrice / Double(splitCount)) * 100.0).rounded() / 100.0

        let hostPlayer = MatchPlayer(
            uid: hostProfile.userId,
            name: hostProfile.displayName,
            skillLevel: hostProfile.skillLevel,
            paymentStatus: PaymentStatus.paid.rawValue
        )

        let docRef = db.collection("matches").document()
        let payload: [String: Any] = [
            "clubId": clubId,
            "clubName": club.name,
            "courtId": court.courtId,
            "courtName": court.name,
            "sport": court.sport,
            "dateKey": dateKey,
            "startHour": startHour,
            "durationMinutes": durationMinutes,
            "matchType": matchType.rawValue,
            "status": MatchStatus.upcoming.rawValue,
            "minSkill": min(max(minSkill, 1.0), 7.0),
            "maxSkill": min(max(max(minSkill, maxSkill), 1.0), 7.0),
            "maxPlayers": splitCount,
            "totalPrice": totalPrice,
            "pricePerPlayer": perPlayer,
            "hostUid": hostProfile.userId,
            "participantUids": [hostProfile.userId],
            "players": [hostPlayer.toFirestoreMap()],
            "createdAt": FieldValue.serverTimestamp(),
            "updatedAt": FieldValue.serverTimestamp()
        ]
        try await docRef.setData(payload)
        return docRef.documentID
    }

    func joinOpenMatch(matchId: String, profile: UserProfile) async throws {
        let ref = db.collection("matches").document(matchId)
        _ = try await db.runTransaction { transaction, errorPointer in
            let snap: DocumentSnapshot
            do {
                snap = try transaction.getDocument(ref)
            } catch let fetchError as NSError {
                errorPointer?.pointee = fetchError
                return nil
            }
            guard let match = try? snap.data(as: CourtMatch.self) else { return nil }
            guard match.statusEnum == .upcoming,
                  match.matchTypeEnum == .open,
                  !match.participantUids.contains(profile.userId),
                  match.players.count < match.maxPlayers else {
                errorPointer?.pointee = NSError(
                    domain: "CourtPulse",
                    code: 409,
                    userInfo: [NSLocalizedDescriptionKey: "This match is already full or unavailable."]
                )
                return nil
            }

            var updatedUids = match.participantUids
            updatedUids.append(profile.userId)

            var updatedPlayers = match.players
            updatedPlayers.append(
                MatchPlayer(
                    uid: profile.userId,
                    name: profile.displayName,
                    skillLevel: profile.skillLevel,
                    paymentStatus: PaymentStatus.pending.rawValue
                )
            )

            transaction.updateData([
                "participantUids": updatedUids,
                "players": updatedPlayers.map { $0.toFirestoreMap() },
                "updatedAt": FieldValue.serverTimestamp()
            ], forDocument: ref)
            return nil
        }
    }

    func leaveMatch(matchId: String, uid: String) async throws {
        let ref = db.collection("matches").document(matchId)
        _ = try await db.runTransaction { transaction, errorPointer in
            let snap: DocumentSnapshot
            do {
                snap = try transaction.getDocument(ref)
            } catch let fetchError as NSError {
                errorPointer?.pointee = fetchError
                return nil
            }
            guard let match = try? snap.data(as: CourtMatch.self) else { return nil }
            let remainingUids = match.participantUids.filter { $0 != uid }
            guard !remainingUids.isEmpty else {
                errorPointer?.pointee = NSError(
                    domain: "CourtPulse",
                    code: 400,
                    userInfo: [NSLocalizedDescriptionKey: "You are the last player in this match. Cancel it instead."]
                )
                return nil
            }
            let remainingPlayers = match.players.filter { $0.uid != uid }
            transaction.updateData([
                "participantUids": remainingUids,
                "players": remainingPlayers.map { $0.toFirestoreMap() },
                "updatedAt": FieldValue.serverTimestamp()
            ], forDocument: ref)
            return nil
        }
    }

    func markPlayerPaid(matchId: String, targetUid: String) async throws {
        let ref = db.collection("matches").document(matchId)
        _ = try await db.runTransaction { transaction, errorPointer in
            let snap: DocumentSnapshot
            do {
                snap = try transaction.getDocument(ref)
            } catch let fetchError as NSError {
                errorPointer?.pointee = fetchError
                return nil
            }
            guard let match = try? snap.data(as: CourtMatch.self) else { return nil }
            let updatedPlayers = match.players.map { player -> MatchPlayer in
                var copy = player
                if copy.uid == targetUid {
                    copy.paymentStatus = PaymentStatus.paid.rawValue
                }
                return copy
            }
            transaction.updateData([
                "players": updatedPlayers.map { $0.toFirestoreMap() },
                "updatedAt": FieldValue.serverTimestamp()
            ], forDocument: ref)
            return nil
        }
    }

    func completeMatchAndLogResult(
        match: CourtMatch,
        profile: UserProfile,
        won: Bool,
        scoreSummary: String,
        newSkillLevel: Double,
        newSkillTier: String,
        aiFeedback: String
    ) async throws {
        guard let matchId = match.id else { return }
        let batch = db.batch()

        let matchRef = db.collection("matches").document(matchId)
        batch.updateData([
            "status": MatchStatus.completed.rawValue,
            "scoreSummary": String(scoreSummary.prefix(60)),
            "winnerSide": won ? "Team A (\(profile.displayName))" : "Team B",
            "updatedAt": FieldValue.serverTimestamp()
        ], forDocument: matchRef)

        let userRef = db.collection("users").document(profile.userId)
        let clampedRating = min(max(newSkillLevel, 1.0), 7.0)
        batch.updateData([
            "skillLevel": clampedRating,
            "skillTier": String(newSkillTier.prefix(50)),
            "skillInsight": String(aiFeedback.prefix(400)),
            "wins": profile.wins + (won ? 1 : 0),
            "losses": profile.losses + (won ? 0 : 1),
            "updatedAt": FieldValue.serverTimestamp()
        ], forDocument: userRef)

        let historyRef = userRef.collection("matchHistory").document()
        batch.setData([
            "matchId": matchId,
            "clubName": match.clubName,
            "sport": match.sport,
            "dateLabel": "\(match.dateKey) • \(formatHourSlot(match.startHour))",
            "scoreSummary": String(scoreSummary.prefix(60)),
            "outcome": won ? "WIN" : "LOSS",
            "ratingBefore": profile.skillLevel,
            "ratingAfter": clampedRating,
            "aiFeedback": String(aiFeedback.prefix(400)),
            "createdAt": FieldValue.serverTimestamp()
        ], forDocument: historyRef)

        try await batch.commit()
    }

    // MARK: - Club Admin Mutations

    func updateClubCourts(clubId: String, updatedCourts: [CourtInfo]) async throws {
        let uniqueSports = Array(Set(updatedCourts.map(\.sport))).sorted()
        try await db.collection("clubs").document(clubId).updateData([
            "courts": updatedCourts.map { $0.toFirestoreMap() },
            "sports": uniqueSports.isEmpty ? [SportType.padel.rawValue] : uniqueSports,
            "updatedAt": FieldValue.serverTimestamp()
        ])
    }

    // MARK: - Sample Seeding (Only if Firestore is empty)

    func seedSampleDataIfNeeded(uid: String, displayName: String) async {
        do {
            let existingClubs = try await db.collection("clubs")
                .whereField("visibility", isEqualTo: "PUBLIC")
                .whereField("status", isEqualTo: "ACTIVE")
                .limit(to: 1)
                .getDocuments()
            guard existingClubs.documents.isEmpty else { return }

            let todayKey = upcomingDateOptions(days: 1).first?.dateKey ?? "2026-12-01"
            let clubId = "club_seed_apex_padel"
            let courts = [
                CourtInfo(courtId: "c1", name: "Panoramic Court 1", sport: SportType.padel.rawValue, surface: "Panoramic Glass", indoor: true, hourlyRate: 64.0, blockedSlots: ["\(todayKey)_13"]),
                CourtInfo(courtId: "c2", name: "Center Court 2", sport: SportType.padel.rawValue, surface: "WPT Mondo Turf", indoor: true, hourlyRate: 72.0, blockedSlots: [])
            ]
            try await db.collection("clubs").document(clubId).setData([
                "ownerUid": uid,
                "name": "Apex Padel & Social Club",
                "city": "Austin, TX",
                "address": "410 Congress Ave",
                "sports": [SportType.padel.rawValue],
                "rating": 4.9,
                "distanceKm": 1.8,
                "imageKey": "padel",
                "amenities": ["Pro Shop", "Showers", "Espresso Bar", "Free Parking"],
                "courts": courts.map { $0.toFirestoreMap() },
                "visibility": "PUBLIC",
                "status": "ACTIVE",
                "createdAt": FieldValue.serverTimestamp(),
                "updatedAt": FieldValue.serverTimestamp()
            ])

            let seededPlayers = [
                MatchPlayer(uid: uid, name: displayName, skillLevel: 3.1, paymentStatus: PaymentStatus.pending.rawValue),
                MatchPlayer(uid: "seed_player_maya", name: "Maya Lin", skillLevel: 3.3, paymentStatus: PaymentStatus.paid.rawValue)
            ]
            try await db.collection("matches").document("match_seed_padel_tonight").setData([
                "clubId": clubId,
                "clubName": "Apex Padel & Social Club",
                "courtId": "c1",
                "courtName": "Panoramic Court 1",
                "sport": SportType.padel.rawValue,
                "dateKey": todayKey,
                "startHour": 19,
                "durationMinutes": 90,
                "matchType": MatchType.open.rawValue,
                "status": MatchStatus.upcoming.rawValue,
                "minSkill": 2.5,
                "maxSkill": 3.8,
                "maxPlayers": 4,
                "totalPrice": 96.0,
                "pricePerPlayer": 24.0,
                "hostUid": uid,
                "participantUids": [uid, "seed_player_maya"],
                "players": seededPlayers.map { $0.toFirestoreMap() },
                "createdAt": FieldValue.serverTimestamp(),
                "updatedAt": FieldValue.serverTimestamp()
            ])
        } catch {
            print("[CourtPulseRepository] Seed skipped: \(error.localizedDescription)")
        }
    }
}
