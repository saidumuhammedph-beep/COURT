import SwiftUI

struct HomeView: View {
    @Environment(CourtPulseStore.self) private var store

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    heroHeaderCard
                    quickActionGrid
                    aiMatchmakerCard
                    if let nextMatch = store.myMatches.first(where: { $0.statusEnum == .upcoming }) {
                        nextMatchSection(nextMatch)
                    }
                    clubsNearYouSection
                    openMatchesFeedSection
                }
                .padding(16)
            }
            .background(Color.courtSurface.ignoresSafeArea())
            .navigationTitle("CourtPulse")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        store.selectedTab = .profile
                    } label: {
                        HStack(spacing: 4) {
                            Image(systemName: "chart.line.uptrend.xyaxis")
                            Text(String(format: "%.2f", store.profile?.skillLevel ?? 3.0))
                        }
                        .font(.system(.caption, design: .rounded, weight: .bold))
                        .foregroundStyle(Color.courtNavy)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 5)
                        .background(Color.neonLime, in: Capsule())
                    }
                }
            }
        }
    }

    private var heroHeaderCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text("READY TO PLAY, \((store.profile?.displayName.split(separator: " ").first ?? "PLAYER").uppercased())?")
                        .font(.system(.caption, design: .rounded, weight: .bold))
                        .foregroundStyle(Color.neonLime)
                    Text("\(store.profile?.sportEnum.displayName ?? "Padel") • \(store.profile?.location ?? "Austin, TX")")
                        .font(.system(.title3, design: .rounded, weight: .heavy))
                        .foregroundStyle(.white)
                }
                Spacer()
                Text(store.profile?.skillTier ?? "Intermediate+")
                    .font(.caption.bold())
                    .foregroundStyle(.white)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 5)
                    .background(.white.opacity(0.14), in: Capsule())
            }

            PlaytomicLevelScaleBar(rating: store.profile?.skillLevel ?? 3.0, lightOnDark: true)
        }
        .padding(18)
        .background(
            LinearGradient(
                colors: [Color.courtNavy, Color.courtNavyLight],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            ),
            in: RoundedRectangle(cornerRadius: 20, style: .continuous)
        )
    }

    private var quickActionGrid: some View {
        LazyVGrid(columns: [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)], spacing: 12) {
            quickTile(title: "Book a Court", subtitle: "\(store.clubs.count) nearby clubs", icon: "calendar.badge.plus", accent: Color.neonLime) {
                store.selectedTab = .book
            }
            quickTile(title: "Open Matches", subtitle: "\(store.upcomingOpenMatches.count) live games", icon: "person.2.fill", accent: Color.courtBlueAccent) {
                store.selectedTab = .matches
            }
            quickTile(title: "AI Coach", subtitle: "Smart match finder", icon: "sparkles", accent: Color.courtSuccess) {
                store.selectedTab = .aiCoach
            }
            quickTile(title: "Club Admin", subtitle: "Courts & pricing", icon: "building.2.fill", accent: Color.courtWarning) {
                store.toggleClubManagerMode(true)
                store.selectedTab = .profile
            }
        }
    }

    private func quickTile(title: String, subtitle: String, icon: String, accent: Color, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 10) {
                Image(systemName: icon)
                    .font(.title3.bold())
                    .foregroundStyle(accent == Color.neonLime ? Color.courtNavy : .white)
                    .frame(width: 40, height: 40)
                    .background(accent, in: RoundedRectangle(cornerRadius: 12, style: .continuous))

                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .font(.system(.subheadline, design: .rounded, weight: .bold))
                        .foregroundStyle(Color.courtNavy)
                    Text(subtitle)
                        .font(.caption)
                        .foregroundStyle(Color.courtMuted)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(14)
            .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(Color.courtBorder, lineWidth: 1))
        }
        .buttonStyle(.plain)
    }

    private var aiMatchmakerCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Label("AI Matchmaker Spotlight", systemImage: "sparkles")
                    .font(.system(.subheadline, design: .rounded, weight: .bold))
                    .foregroundStyle(Color.courtNavy)
                Spacer()
                Button(store.isLoadingMatchmaker ? "Scanning..." : "Scan Matches") {
                    store.refreshAiMatchmaker()
                }
                .font(.caption.bold())
                .foregroundStyle(Color.courtNavy)
                .padding(.horizontal, 12)
                .padding(.vertical, 6)
                .background(Color.neonLime, in: Capsule())
                .disabled(store.isLoadingMatchmaker)
            }

            if let err = store.aiErrorMessage {
                Text(err)
                    .font(.caption)
                    .foregroundStyle(Color.courtDanger)
            } else if let top = store.aiRecommendations.first,
                      let match = store.matches.first(where: { $0.id == top.matchId }) {
                Button {
                    store.activeMatchId = match.id
                    store.selectedTab = .matches
                } label: {
                    VStack(alignment: .leading, spacing: 6) {
                        HStack {
                            Text("\(top.compatibilityPercent)% FIT")
                                .font(.caption2.bold())
                                .padding(.horizontal, 8)
                                .padding(.vertical, 3)
                                .background(Color.courtNavy, in: Capsule())
                                .foregroundStyle(Color.neonLime)
                            Text(top.headline)
                                .font(.subheadline.bold())
                                .foregroundStyle(Color.courtNavy)
                        }
                        Text(top.reasoning)
                            .font(.caption)
                            .foregroundStyle(Color.courtMuted)
                            .multilineTextAlignment(.leading)
                    }
                    .padding(12)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(Color.courtSurface, in: RoundedRectangle(cornerRadius: 12))
                }
                .buttonStyle(.plain)
            } else {
                Text("Tap Scan Matches to rank open games by your \(String(format: "%.2f", store.profile?.skillLevel ?? 3.0)) rating and play style.")
                    .font(.caption)
                    .foregroundStyle(Color.courtMuted)
            }
        }
        .padding(16)
        .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).stroke(Color.courtBorder, lineWidth: 1))
    }

    private func nextMatchSection(_ match: CourtMatch) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("Your Next Match")
                .font(.system(.headline, design: .rounded, weight: .bold))
                .foregroundStyle(Color.courtNavy)

            MatchSummaryCard(match: match) {
                store.activeMatchId = match.id
                store.selectedTab = .matches
            }
        }
    }

    private var clubsNearYouSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text("Clubs Near You")
                    .font(.system(.headline, design: .rounded, weight: .bold))
                    .foregroundStyle(Color.courtNavy)
                Spacer()
                Button("See All") { store.selectedTab = .book }
                    .font(.caption.bold())
            }

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 12) {
                    ForEach(store.clubs) { club in
                        ClubBannerCard(
                            club: club,
                            isFavorite: store.favoriteClubIds.contains(club.stableId),
                            onToggleFavorite: { store.toggleFavoriteClub(club.stableId) },
                            onSelect: { store.selectedTab = .book }
                        )
                        .frame(width: 240)
                    }
                }
            }
        }
    }

    private var openMatchesFeedSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text("Open Matches")
                    .font(.system(.headline, design: .rounded, weight: .bold))
                    .foregroundStyle(Color.courtNavy)
                Spacer()
                Button("Browse All") { store.selectedTab = .matches }
                    .font(.caption.bold())
            }

            if store.upcomingOpenMatches.isEmpty {
                Text("No open matches yet. Book a court and publish an Open Match to invite players!")
                    .font(.caption)
                    .foregroundStyle(Color.courtMuted)
                    .padding(16)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 14))
            } else {
                ForEach(store.upcomingOpenMatches.prefix(3)) { match in
                    MatchSummaryCard(
                        match: match,
                        onSelect: {
                            store.activeMatchId = match.id
                            store.selectedTab = .matches
                        },
                        onQuickJoin: {
                            store.joinMatch(match)
                        }
                    )
                }
            }
        }
    }
}
