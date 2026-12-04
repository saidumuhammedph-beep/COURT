import SwiftUI

struct AiCoachView: View {
    @Environment(CourtPulseStore.self) private var store
    @State private var inputText: String = ""
    @State private var showSkillQuizSheet: Bool = false

    private let quickPrompts = [
        "Find me a padel match tonight around level 3.0",
        "Which open match fits my rating best?",
        "Give me 3 net-play drills for padel doubles"
    ]

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                ScrollViewReader { proxy in
                    ScrollView {
                        LazyVStack(alignment: .leading, spacing: 14) {
                            quickPromptBar

                            ForEach(store.chatMessages) { msg in
                                chatBubble(msg)
                                    .id(msg.id)
                            }
                        }
                        .padding(16)
                    }
                    .onChange(of: store.chatMessages.count) { _, _ in
                        if let last = store.chatMessages.last {
                            withAnimation { proxy.scrollTo(last.id, anchor: .bottom) }
                        }
                    }
                }

                composerBar
            }
            .background(Color.courtSurface.ignoresSafeArea())
            .navigationTitle("AI Coach")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        showSkillQuizSheet = true
                    } label: {
                        Label("Skill Quiz", systemImage: "slider.horizontal.3")
                            .font(.caption.bold())
                    }
                }
            }
            .sheet(isPresented: $showSkillQuizSheet) {
                OnboardingView(isRetakeSheet: true) {
                    showSkillQuizSheet = false
                }
            }
        }
    }

    private var quickPromptBar: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(quickPrompts, id: \.self) { prompt in
                    Button {
                        store.sendCoachQuery(prompt)
                    } label: {
                        Label(prompt, systemImage: "sparkles")
                            .font(.caption.bold())
                            .foregroundStyle(Color.courtNavy)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 8)
                            .background(Color.courtCard, in: Capsule())
                            .overlay(Capsule().stroke(Color.courtBorder, lineWidth: 1))
                    }
                    .disabled(store.isStreamingChat)
                }
            }
        }
    }

    private func chatBubble(_ msg: AiChatMessage) -> some View {
        VStack(alignment: msg.fromUser ? .trailing : .leading, spacing: 8) {
            HStack {
                if msg.fromUser { Spacer(minLength: 44) }

                VStack(alignment: .leading, spacing: 6) {
                    if msg.text.isEmpty && msg.streaming {
                        ProgressView()
                            .tint(Color.courtNavy)
                    } else {
                        Text(msg.text)
                            .font(.subheadline)
                            .foregroundStyle(msg.fromUser ? .white : Color.courtNavy)
                    }
                }
                .padding(14)
                .background(
                    msg.fromUser ? Color.courtNavy : Color.courtCard,
                    in: RoundedRectangle(cornerRadius: 16, style: .continuous)
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 16, style: .continuous)
                        .stroke(msg.fromUser ? Color.clear : Color.courtBorder, lineWidth: 1)
                )

                if !msg.fromUser { Spacer(minLength: 24) }
            }

            // Embedded clickable live Match recommendations
            if !msg.recommendedMatchIds.isEmpty {
                ForEach(msg.recommendedMatchIds, id: \.self) { matchId in
                    if let match = store.matches.first(where: { $0.id == matchId }) {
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

            // Embedded clickable live Club recommendations
            if !msg.recommendedClubIds.isEmpty {
                ForEach(msg.recommendedClubIds, id: \.self) { clubId in
                    if let club = store.clubs.first(where: { $0.id == clubId }) {
                        ClubBannerCard(
                            club: club,
                            isFavorite: store.favoriteClubIds.contains(club.stableId),
                            onToggleFavorite: { store.toggleFavoriteClub(club.stableId) },
                            onSelect: { store.selectedTab = .book }
                        )
                    }
                }
            }
        }
    }

    private var composerBar: some View {
        HStack(spacing: 10) {
            TextField("Ask AI Coach for matches or tips...", text: $inputText, axis: .vertical)
                .lineLimit(1...3)
                .padding(.horizontal, 14)
                .padding(.vertical, 10)
                .background(Color.courtSurface, in: RoundedRectangle(cornerRadius: 20))

            Button {
                let text = inputText
                inputText = ""
                store.sendCoachQuery(text)
            } label: {
                Image(systemName: store.isStreamingChat ? "hourglass" : "arrow.up.circle.fill")
                    .font(.system(size: 32))
                    .foregroundStyle(inputText.trimmingCharacters(in: .whitespaces).isEmpty ? Color.courtBorder : Color.courtNavy)
            }
            .disabled(inputText.trimmingCharacters(in: .whitespaces).isEmpty || store.isStreamingChat)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 10)
        .background(Color.courtCard)
        .overlay(alignment: .top) { Divider() }
    }
}
