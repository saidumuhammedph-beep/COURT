import SwiftUI

struct MatchesView: View {
    @Environment(CourtPulseStore.self) private var store
    @State private var selectedSegment: Int = 0
    @State private var selectedMatchForDetail: CourtMatch?

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                Picker("Match Filter", selection: $selectedSegment) {
                    Text("Available (\(store.upcomingOpenMatches.count))").tag(0)
                    Text("My Matches (\(store.myMatches.count))").tag(1)
                }
                .pickerStyle(.segmented)
                .padding(16)

                ScrollView {
                    LazyVStack(spacing: 14) {
                        let list = selectedSegment == 0 ? store.upcomingOpenMatches : store.myMatches
                        if list.isEmpty {
                            ContentUnavailableView(
                                selectedSegment == 0 ? "No Open Matches" : "No Matches Yet",
                                systemImage: "sportscourt",
                                description: Text("Book a court from the Book tab to start a public Open Match or private game.")
                            )
                            .padding(.top, 40)
                        } else {
                            ForEach(list) { match in
                                MatchSummaryCard(
                                    match: match,
                                    onSelect: { selectedMatchForDetail = match },
                                    onQuickJoin: {
                                        if let uid = store.currentUser?.uid, !match.participantUids.contains(uid) {
                                            store.joinMatch(match)
                                        } else {
                                            selectedMatchForDetail = match
                                        }
                                    }
                                )
                            }
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.bottom, 20)
                }
            }
            .background(Color.courtSurface.ignoresSafeArea())
            .navigationTitle("Matches")
            .onChange(of: store.activeMatchId) { _, newId in
                if let newId, let match = store.matches.first(where: { $0.id == newId }) {
                    selectedMatchForDetail = match
                    store.activeMatchId = nil
                }
            }
            .sheet(item: $selectedMatchForDetail) { match in
                MatchRoomDetailSheet(matchId: match.stableId)
                    .presentationDetents([.large])
            }
        }
    }
}

// MARK: - 2v2 Match Room, 4-Way Split Payment & Result Logging

struct MatchRoomDetailSheet: View {
    @Environment(CourtPulseStore.self) private var store
    @Environment(\.dismiss) private var dismiss

    let matchId: String

    @State private var showSplitCheckout: Bool = false
    @State private var showLogResult: Bool = false
    @State private var resultWon: Bool = true
    @State private var scoreInput: String = "6-4, 6-3"
    @State private var isSavingResult: Bool = false

    private var liveMatch: CourtMatch? {
        store.matches.first { $0.stableId == matchId }
    }

    var body: some View {
        NavigationStack {
            Group {
                if let match = liveMatch {
                    let uid = store.currentUser?.uid ?? ""
                    let isJoined = match.participantUids.contains(uid)
                    let myPlayer = match.players.first { $0.uid == uid }

                    ScrollView {
                        VStack(alignment: .leading, spacing: 18) {
                            // Header Card
                            VStack(alignment: .leading, spacing: 8) {
                                HStack {
                                    Label(match.sportEnum.displayName, systemImage: match.sportEnum.systemIcon)
                                        .font(.caption.bold())
                                        .padding(.horizontal, 10)
                                        .padding(.vertical, 5)
                                        .background(Color.neonLime, in: Capsule())
                                        .foregroundStyle(Color.courtNavy)
                                    Spacer()
                                    Text(match.statusEnum.displayName.uppercased())
                                        .font(.caption2.bold())
                                        .foregroundStyle(.white.opacity(0.8))
                                }

                                Text(match.clubName)
                                    .font(.system(.title2, design: .rounded, weight: .heavy))
                                    .foregroundStyle(.white)
                                Text("\(match.courtName) • \(match.dateKey) • \(formatHourSlot(match.startHour)) (\(match.durationMinutes)m)")
                                    .font(.subheadline)
                                    .foregroundStyle(.white.opacity(0.8))
                                Text(String(format: "Target Skill: %.1f – %.1f • $%.2f / player", match.minSkill, match.maxSkill, match.pricePerPlayer))
                                    .font(.caption.bold())
                                    .foregroundStyle(Color.neonLime)
                            }
                            .padding(18)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(Color.courtNavy, in: RoundedRectangle(cornerRadius: 18))

                            // Playtomic 2v2 Court Roster
                            VStack(alignment: .leading, spacing: 10) {
                                Text("2v2 Court Roster (\(match.players.count)/\(match.maxPlayers))")
                                    .font(.headline)
                                    .foregroundStyle(Color.courtNavy)

                                PlaytomicTeamCourtRoster(
                                    match: match,
                                    onTapOpenSpot: (!isJoined && match.openSpots > 0) ? { store.joinMatch(match) } : nil
                                )
                            }

                            // 4-Way Split Payments Tracker
                            VStack(alignment: .leading, spacing: 12) {
                                HStack {
                                    Text("Split Payments")
                                        .font(.headline)
                                        .foregroundStyle(Color.courtNavy)
                                    Spacer()
                                    Text(String(format: "$%.0f / $%.0f collected", match.collectedAmount, match.totalPrice))
                                        .font(.caption.bold())
                                        .foregroundStyle(Color.courtSuccess)
                                }

                                ProgressView(value: Double(match.paidCount), total: Double(max(1, match.maxPlayers)))
                                    .tint(Color.courtSuccess)

                                ForEach(match.players) { player in
                                    HStack {
                                        VStack(alignment: .leading, spacing: 2) {
                                            Text(player.uid == uid ? "\(player.name) (You)" : player.name)
                                                .font(.subheadline.bold())
                                                .foregroundStyle(Color.courtNavy)
                                            Text(String(format: "Level %.1f • $%.2f share", player.skillLevel, match.pricePerPlayer))
                                                .font(.caption)
                                                .foregroundStyle(Color.courtMuted)
                                        }
                                        Spacer()
                                        if player.paymentEnum == .paid {
                                            Label("Paid", systemImage: "checkmark.seal.fill")
                                                .font(.caption.bold())
                                                .foregroundStyle(Color.courtSuccess)
                                        } else {
                                            Button(player.uid == uid ? "Pay Share" : "Mark Paid") {
                                                if player.uid == uid {
                                                    showSplitCheckout = true
                                                } else {
                                                    store.confirmSplitPayment(match: match, targetUid: player.uid)
                                                }
                                            }
                                            .font(.caption.bold())
                                            .padding(.horizontal, 12)
                                            .padding(.vertical, 6)
                                            .background(Color.neonLime, in: Capsule())
                                            .foregroundStyle(Color.courtNavy)
                                        }
                                    }
                                    .padding(10)
                                    .background(Color.courtSurface, in: RoundedRectangle(cornerRadius: 12))
                                }
                            }
                            .padding(16)
                            .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 18))
                            .overlay(RoundedRectangle(cornerRadius: 18).stroke(Color.courtBorder, lineWidth: 1))

                            // Action Controls
                            if match.statusEnum == .upcoming {
                                VStack(spacing: 10) {
                                    if !isJoined && match.openSpots > 0 {
                                        Button {
                                            store.joinMatch(match)
                                        } label: {
                                            Text("Join Open Spot (\(String(format: "$%.2f", match.pricePerPlayer)))")
                                                .font(.system(.headline, design: .rounded, weight: .bold))
                                                .foregroundStyle(Color.courtNavy)
                                                .frame(maxWidth: .infinity)
                                                .frame(height: 52)
                                                .background(Color.neonLime, in: RoundedRectangle(cornerRadius: 14))
                                        }
                                    } else if isJoined {
                                        if myPlayer?.paymentEnum == .pending {
                                            Button {
                                                showSplitCheckout = true
                                            } label: {
                                                Label(String(format: "Pay My Share ($%.2f) • Apple Pay / Card", match.pricePerPlayer), systemImage: "apple.logo")
                                                    .font(.system(.headline, design: .rounded, weight: .bold))
                                                    .foregroundStyle(.white)
                                                    .frame(maxWidth: .infinity)
                                                    .frame(height: 52)
                                                    .background(Color.courtNavy, in: RoundedRectangle(cornerRadius: 14))
                                            }
                                        }

                                        Button {
                                            showLogResult = true
                                        } label: {
                                            Label("Log Match Result & Update Rating", systemImage: "trophy.fill")
                                                .font(.subheadline.bold())
                                                .foregroundStyle(Color.courtNavy)
                                                .frame(maxWidth: .infinity)
                                                .frame(height: 48)
                                                .background(Color.neonLime, in: RoundedRectangle(cornerRadius: 14))
                                        }

                                        if match.players.count > 1 {
                                            Button("Leave Match", role: .destructive) {
                                                store.leaveMatch(match)
                                            }
                                            .font(.subheadline.bold())
                                            .padding(.top, 4)
                                        }
                                    }
                                }
                            } else if let score = match.scoreSummary {
                                HStack {
                                    Label("Final Score: \(score)", systemImage: "trophy.fill")
                                        .font(.subheadline.bold())
                                        .foregroundStyle(Color.courtNavy)
                                    Spacer()
                                }
                                .padding(14)
                                .background(Color.neonLime.opacity(0.35), in: RoundedRectangle(cornerRadius: 12))
                            }
                        }
                        .padding(16)
                    }
                    .background(Color.courtSurface.ignoresSafeArea())
                    .sheet(isPresented: $showSplitCheckout) {
                        splitCheckoutSheet(match: match, uid: uid)
                            .presentationDetents([.medium])
                    }
                    .sheet(isPresented: $showLogResult) {
                        logResultSheet(match: match)
                            .presentationDetents([.medium])
                    }
                } else {
                    ProgressView("Loading match...")
                }
            }
            .navigationTitle("Match Room")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }
                }
            }
        }
    }

    private func splitCheckoutSheet(match: CourtMatch, uid: String) -> some View {
        NavigationStack {
            VStack(spacing: 18) {
                Image(systemName: "creditcard.fill")
                    .font(.system(size: 40))
                    .foregroundStyle(Color.courtNavy)
                Text("4-Way Split Checkout")
                    .font(.title3.bold())
                Text("\(match.clubName) • \(match.courtName)")
                    .font(.subheadline)
                    .foregroundStyle(Color.courtMuted)
                Text(String(format: "$%.2f", match.pricePerPlayer))
                    .font(.system(size: 36, weight: .black, design: .rounded))
                    .foregroundStyle(Color.courtNavy)
                Text("Stripe PaymentSheet & Apple Pay ready — confirming now records your paid split status immediately in Firestore.")
                    .font(.caption)
                    .foregroundStyle(Color.courtMuted)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal)

                Button {
                    store.confirmSplitPayment(match: match, targetUid: uid)
                    showSplitCheckout = false
                } label: {
                    Label("Confirm Split Payment", systemImage: "checkmark.circle.fill")
                        .font(.headline)
                        .foregroundStyle(Color.courtNavy)
                        .frame(maxWidth: .infinity)
                        .frame(height: 52)
                        .background(Color.neonLime, in: RoundedRectangle(cornerRadius: 14))
                }
                .padding(.horizontal)
            }
            .padding()
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Close") { showSplitCheckout = false }
                }
            }
        }
    }

    private func logResultSheet(match: CourtMatch) -> some View {
        NavigationStack {
            Form {
                Section("Match Outcome") {
                    Picker("Result", selection: $resultWon) {
                        Text("Win").tag(true)
                        Text("Loss").tag(false)
                    }
                    .pickerStyle(.segmented)

                    TextField("Set Score (e.g. 6-4, 6-3)", text: $scoreInput)
                }

                Section {
                    Button {
                        Task {
                            isSavingResult = true
                            let ok = await store.logMatchResult(
                                match: match,
                                won: resultWon,
                                scoreSummary: scoreInput,
                                useAiRecalibration: true
                            )
                            isSavingResult = false
                            if ok { showLogResult = false }
                        }
                    } label: {
                        Label("Save & AI Recalculate Rating", systemImage: "sparkles")
                            .font(.headline)
                    }
                    .disabled(isSavingResult)

                    Button {
                        Task {
                            isSavingResult = true
                            let ok = await store.logMatchResult(
                                match: match,
                                won: resultWon,
                                scoreSummary: scoreInput,
                                useAiRecalibration: false
                            )
                            isSavingResult = false
                            if ok { showLogResult = false }
                        }
                    } label: {
                        Text("Save Score Only (Standard ELO)")
                    }
                    .disabled(isSavingResult)
                }
            }
            .navigationTitle("Log Match Result")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { showLogResult = false }
                }
            }
        }
    }
}
