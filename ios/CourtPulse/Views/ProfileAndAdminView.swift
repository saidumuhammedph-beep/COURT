import SwiftUI

struct ProfileAndAdminView: View {
    @Environment(CourtPulseStore.self) private var store

    @State private var showRetakeSkill: Bool = false
    @State private var showDeleteConfirm: Bool = false

    private var isManagerMode: Bool {
        store.profile?.clubManagerMode ?? false
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    roleSwitcherCard

                    if isManagerMode {
                        ClubAdminDashboardSection()
                    } else {
                        playerProfileSection
                    }
                }
                .padding(16)
            }
            .background(Color.courtSurface.ignoresSafeArea())
            .navigationTitle(isManagerMode ? "Club Admin" : "Profile")
            .sheet(isPresented: $showRetakeSkill) {
                OnboardingView(isRetakeSheet: true) {
                    showRetakeSkill = false
                }
            }
            .confirmationDialog(
                "Delete your CourtPulse account permanently?",
                isPresented: $showDeleteConfirm,
                titleVisibility: .visible
            ) {
                Button("Delete Account", role: .destructive) {
                    store.deleteAccount()
                }
                Button("Cancel", role: .cancel) {}
            } message: {
                Text("This permanently deletes your player profile and Firebase Auth account as required by App Store account privacy guidelines.")
            }
        }
    }

    private var roleSwitcherCard: some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text("WORKSPACE MODE")
                    .font(.caption2.bold())
                    .foregroundStyle(Color.courtMuted)
                Text(isManagerMode ? "Club Admin Dashboard" : "Player Profile")
                    .font(.subheadline.bold())
                    .foregroundStyle(Color.courtNavy)
            }
            Spacer()
            Toggle("", isOn: Binding(
                get: { isManagerMode },
                set: { store.toggleClubManagerMode($0) }
            ))
            .labelsHidden()
            .tint(Color.courtNavy)
        }
        .padding(14)
        .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(Color.courtBorder, lineWidth: 1))
    }

    private var playerProfileSection: some View {
        VStack(alignment: .leading, spacing: 16) {
            if let profile = store.profile {
                VStack(alignment: .leading, spacing: 14) {
                    HStack(spacing: 14) {
                        Circle()
                            .fill(Color.neonLime)
                            .frame(width: 56, height: 56)
                            .overlay(
                                Text(String(profile.displayName.prefix(2)).uppercased())
                                    .font(.title3.bold())
                                    .foregroundStyle(Color.courtNavy)
                            )

                        VStack(alignment: .leading, spacing: 3) {
                            Text(profile.displayName)
                                .font(.title3.bold())
                                .foregroundStyle(.white)
                            Text("\(profile.sportEnum.displayName) • \(profile.styleEnum.displayName) • \(profile.location)")
                                .font(.caption)
                                .foregroundStyle(.white.opacity(0.8))
                        }
                        Spacer()
                    }

                    PlaytomicLevelScaleBar(rating: profile.skillLevel, lightOnDark: true)

                    if let insight = profile.skillInsight, !insight.isEmpty {
                        Text(insight)
                            .font(.caption)
                            .foregroundStyle(.white.opacity(0.85))
                    }

                    Button {
                        showRetakeSkill = true
                    } label: {
                        Label("Recalibrate Skill Level / Retake AI Quiz", systemImage: "sparkles")
                            .font(.caption.bold())
                            .foregroundStyle(Color.courtNavy)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                            .background(Color.neonLime, in: RoundedRectangle(cornerRadius: 12))
                    }
                }
                .padding(18)
                .background(Color.courtNavy, in: RoundedRectangle(cornerRadius: 20))

                // W/L Stats Grid
                HStack(spacing: 12) {
                    statCard(label: "Wins", value: "\(profile.wins)", color: Color.courtSuccess)
                    statCard(label: "Losses", value: "\(profile.losses)", color: Color.courtDanger)
                    statCard(label: "Win Rate", value: "\(profile.winRatePercent)%", color: Color.courtNavy)
                }

                // Match History
                VStack(alignment: .leading, spacing: 10) {
                    Text("Match History")
                        .font(.headline)
                        .foregroundStyle(Color.courtNavy)

                    if store.matchHistory.isEmpty {
                        Text("Complete a match and log the score to build your verified rating history.")
                            .font(.caption)
                            .foregroundStyle(Color.courtMuted)
                            .padding(14)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 14))
                    } else {
                        ForEach(store.matchHistory) { item in
                            HStack {
                                VStack(alignment: .leading, spacing: 3) {
                                    Text("\(item.clubName) • \(item.sportEnum.displayName)")
                                        .font(.subheadline.bold())
                                        .foregroundStyle(Color.courtNavy)
                                    Text("\(item.dateLabel) • Score: \(item.scoreSummary)")
                                        .font(.caption)
                                        .foregroundStyle(Color.courtMuted)
                                    Text(item.aiFeedback)
                                        .font(.caption2)
                                        .foregroundStyle(Color.courtMuted)
                                }
                                Spacer()
                                VStack(alignment: .trailing, spacing: 2) {
                                    Text(item.outcome)
                                        .font(.caption.bold())
                                        .foregroundStyle(item.outcome == "WIN" ? Color.courtSuccess : Color.courtDanger)
                                    Text(String(format: "%+.2f", item.ratingDelta))
                                        .font(.caption2.bold())
                                        .foregroundStyle(Color.courtNavy)
                                }
                            }
                            .padding(12)
                            .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 14))
                            .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.courtBorder, lineWidth: 1))
                        }
                    }
                }
            }

            // Account Actions (App Store Guideline 5.1.1(v) compliant)
            VStack(spacing: 10) {
                Button("Sign Out") {
                    store.signOut()
                }
                .font(.subheadline.bold())
                .foregroundStyle(Color.courtNavy)
                .frame(maxWidth: .infinity)
                .frame(height: 48)
                .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 14))
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.courtBorder, lineWidth: 1))

                Button("Delete Account", role: .destructive) {
                    showDeleteConfirm = true
                }
                .font(.caption.bold())
                .padding(.top, 4)
            }
        }
    }

    private func statCard(label: String, value: String, color: Color) -> some View {
        VStack(spacing: 4) {
            Text(value)
                .font(.system(.title2, design: .rounded, weight: .black))
                .foregroundStyle(color)
            Text(label)
                .font(.caption)
                .foregroundStyle(Color.courtMuted)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 14)
        .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 14))
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.courtBorder, lineWidth: 1))
    }
}

// MARK: - Club Admin Dashboard Section

struct ClubAdminDashboardSection: View {
    @Environment(CourtPulseStore.self) private var store

    @State private var selectedClubId: String = ""
    @State private var showAddCourtSheet: Bool = false
    @State private var newCourtName: String = ""
    @State private var newCourtSport: SportType = .padel
    @State private var newCourtSurface: String = "Panoramic Glass"
    @State private var newCourtRate: Double = 65.0
    @State private var newCourtIndoor: Bool = true

    private var managedClub: Club? {
        if let selected = store.clubs.first(where: { $0.id == selectedClubId }) {
            return selected
        }
        return store.clubs.first
    }

    private var todayKey: String {
        upcomingDateOptions(days: 1).first?.dateKey ?? ""
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            if let club = managedClub {
                HStack {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(club.name)
                            .font(.headline)
                            .foregroundStyle(Color.courtNavy)
                        Text("\(club.city) • \(club.courts.count) courts")
                            .font(.caption)
                            .foregroundStyle(Color.courtMuted)
                    }
                    Spacer()
                    Button {
                        showAddCourtSheet = true
                    } label: {
                        Label("Add Court", systemImage: "plus")
                            .font(.caption.bold())
                            .padding(.horizontal, 12)
                            .padding(.vertical, 8)
                            .background(Color.neonLime, in: Capsule())
                            .foregroundStyle(Color.courtNavy)
                    }
                }

                if store.clubs.count > 1 {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(store.clubs) { item in
                                let active = item.id == club.id
                                Button(item.name) {
                                    selectedClubId = item.id ?? ""
                                }
                                .font(.caption.bold())
                                .padding(.horizontal, 12)
                                .padding(.vertical, 6)
                                .background(active ? Color.courtNavy : Color.courtCard, in: Capsule())
                                .foregroundStyle(active ? Color.neonLime : Color.courtNavy)
                            }
                        }
                    }
                }

                // Courts Pricing & Blocked Slot Controls
                ForEach(club.courts) { court in
                    VStack(alignment: .leading, spacing: 10) {
                        HStack {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(court.name)
                                    .font(.subheadline.bold())
                                    .foregroundStyle(Color.courtNavy)
                                Text("\(court.sportEnum.displayName) • \(court.surface) • \(court.indoor ? "Indoor" : "Outdoor")")
                                    .font(.caption)
                                    .foregroundStyle(Color.courtMuted)
                            }
                            Spacer()
                            HStack(spacing: 6) {
                                Button("-") {
                                    store.updateCourtRate(club: club, courtId: court.courtId, newRate: court.hourlyRate - 5)
                                }
                                .frame(width: 28, height: 28)
                                .background(Color.courtSurface, in: Circle())

                                Text("$\(Int(court.hourlyRate))/hr")
                                    .font(.caption.bold())
                                    .foregroundStyle(Color.courtNavy)

                                Button("+") {
                                    store.updateCourtRate(club: club, courtId: court.courtId, newRate: court.hourlyRate + 5)
                                }
                                .frame(width: 28, height: 28)
                                .background(Color.neonLime, in: Circle())
                                .foregroundStyle(Color.courtNavy)
                            }
                        }

                        Text("Tap slots to block/unblock today (\(todayKey)):")
                            .font(.caption2)
                            .foregroundStyle(Color.courtMuted)

                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 6) {
                                ForEach([9, 11, 13, 15, 17, 19, 21], id: \.self) { hour in
                                    let blocked = court.blockedSlots.contains("\(todayKey)_\(hour)")
                                    Button {
                                        store.toggleBlockedSlot(club: club, courtId: court.courtId, dateKey: todayKey, hour: hour)
                                    } label: {
                                        Text(blocked ? "\(formatHourSlot(hour)) ✕" : formatHourSlot(hour))
                                            .font(.caption2.bold())
                                            .padding(.horizontal, 10)
                                            .padding(.vertical, 6)
                                            .background(blocked ? Color.courtDanger.opacity(0.18) : Color.courtSurface, in: Capsule())
                                            .foregroundStyle(blocked ? Color.courtDanger : Color.courtNavy)
                                    }
                                    .buttonStyle(.plain)
                                }
                            }
                        }
                    }
                    .padding(14)
                    .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 16))
                    .overlay(RoundedRectangle(cornerRadius: 16).stroke(Color.courtBorder, lineWidth: 1))
                }

                // Daily Bookings Summary
                let clubBookings = store.matches.filter { $0.clubId == club.id && $0.statusEnum == .upcoming }
                VStack(alignment: .leading, spacing: 8) {
                    Text("Upcoming Club Bookings (\(clubBookings.count))")
                        .font(.headline)
                        .foregroundStyle(Color.courtNavy)

                    if clubBookings.isEmpty {
                        Text("No active bookings for this venue yet.")
                            .font(.caption)
                            .foregroundStyle(Color.courtMuted)
                    } else {
                        ForEach(clubBookings) { booking in
                            HStack {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text("\(booking.courtName) • \(booking.dateKey) \(formatHourSlot(booking.startHour))")
                                        .font(.caption.bold())
                                        .foregroundStyle(Color.courtNavy)
                                    Text("\(booking.matchTypeEnum.displayName) • \(booking.players.count)/\(booking.maxPlayers) players")
                                        .font(.caption2)
                                        .foregroundStyle(Color.courtMuted)
                                }
                                Spacer()
                                Text(String(format: "$%.0f", booking.totalPrice))
                                    .font(.subheadline.bold())
                                    .foregroundStyle(Color.courtSuccess)
                            }
                            .padding(12)
                            .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 12))
                        }
                    }
                }
                .sheet(isPresented: $showAddCourtSheet) {
                    NavigationStack {
                        Form {
                            TextField("Court Name (e.g. Center Court 3)", text: $newCourtName)
                            Picker("Sport", selection: $newCourtSport) {
                                ForEach(SportType.allCases) { sport in
                                    Text(sport.displayName).tag(sport)
                                }
                            }
                            TextField("Surface", text: $newCourtSurface)
                            Toggle("Indoor Court", isOn: $newCourtIndoor)
                            Stepper("Hourly Rate: $\(Int(newCourtRate))/hr", value: $newCourtRate, in: 20...200, step: 5)
                        }
                        .navigationTitle("Add Court")
                        .navigationBarTitleDisplayMode(.inline)
                        .toolbar {
                            ToolbarItem(placement: .cancellationAction) {
                                Button("Cancel") { showAddCourtSheet = false }
                            }
                            ToolbarItem(placement: .confirmationAction) {
                                Button("Add") {
                                    let name = newCourtName.trimmingCharacters(in: .whitespacesAndNewlines)
                                    store.addCourt(
                                        to: club,
                                        name: name.isEmpty ? "Court \(club.courts.count + 1)" : name,
                                        sport: newCourtSport,
                                        surface: newCourtSurface,
                                        indoor: newCourtIndoor,
                                        hourlyRate: newCourtRate
                                    )
                                    newCourtName = ""
                                    showAddCourtSheet = false
                                }
                            }
                        }
                    }
                    .presentationDetents([.medium])
                }
            } else {
                ContentUnavailableView("No Clubs Loaded", systemImage: "building.2")
            }
        }
    }
}
