import SwiftUI

struct BookSlotSelection: Identifiable {
    let club: Club
    let court: CourtInfo
    let dateKey: String
    let hour: Int
    var id: String { "\(club.stableId)_\(court.courtId)_\(dateKey)_\(hour)" }
}

struct BookClubView: View {
    @Environment(CourtPulseStore.self) private var store
    @State private var bookingSelection: BookSlotSelection?

    private let dateOptions = upcomingDateOptions(days: 7)

    var body: some View {
        @Bindable var store = store

        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    filterHeader(store: store)

                    if store.filteredClubs.isEmpty {
                        ContentUnavailableView(
                            "No Clubs Match Filters",
                            systemImage: "magnifyingglass",
                            description: Text("Try expanding your sport, max hourly price, or search term.")
                        )
                        .padding(.top, 24)
                    } else {
                        ForEach(store.filteredClubs) { club in
                            clubDiscoveryCard(club)
                        }
                    }
                }
                .padding(16)
            }
            .background(Color.courtSurface.ignoresSafeArea())
            .navigationTitle("Book a Court")
            .searchable(text: $store.searchQuery, prompt: "Search clubs or cities")
            .sheet(item: $bookingSelection) { selection in
                InstantBookingSheet(selection: selection)
                    .presentationDetents([.large])
            }
        }
    }

    private func filterHeader(store: CourtPulseStore) -> some View {
        @Bindable var bindableStore = store
        return VStack(alignment: .leading, spacing: 12) {
            // Sport chips
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    sportChip(title: "All Sports", selected: store.selectedSportFilter == nil) {
                        store.selectedSportFilter = nil
                    }
                    ForEach(SportType.allCases) { sport in
                        sportChip(title: sport.displayName, selected: store.selectedSportFilter == sport) {
                            store.selectedSportFilter = sport
                        }
                    }
                }
            }

            // Date strip
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(dateOptions) { option in
                        let active = store.selectedDateKey == option.dateKey
                        Button {
                            store.selectedDateKey = option.dateKey
                        } label: {
                            VStack(spacing: 2) {
                                Text(option.dayShort)
                                    .font(.system(size: 10, weight: .bold, design: .rounded))
                                Text(option.dayNumber)
                                    .font(.system(.subheadline, design: .rounded, weight: .heavy))
                            }
                            .frame(width: 52, height: 50)
                            .foregroundStyle(active ? Color.courtNavy : Color.courtMuted)
                            .background(active ? Color.neonLime : Color.courtCard, in: RoundedRectangle(cornerRadius: 12))
                            .overlay(
                                RoundedRectangle(cornerRadius: 12)
                                    .stroke(active ? Color.courtNavy : Color.courtBorder, lineWidth: 1)
                            )
                        }
                        .buttonStyle(.plain)
                    }
                }
            }

            // Time window & max price
            HStack(spacing: 10) {
                Picker("Window", selection: $bindableStore.selectedTimeWindow) {
                    ForEach(TimeWindow.allCases) { window in
                        Text(window.rawValue).tag(window)
                    }
                }
                .pickerStyle(.menu)
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(Color.courtCard, in: Capsule())

                HStack(spacing: 6) {
                    Text("Max $\(Int(store.maxHourlyPrice))/hr")
                        .font(.caption.bold())
                        .foregroundStyle(Color.courtNavy)
                    Slider(value: $bindableStore.maxHourlyPrice, in: 30...150, step: 10)
                        .tint(Color.courtNavy)
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 6)
                .background(Color.courtCard, in: Capsule())
            }
        }
    }

    private func sportChip(title: String, selected: Bool, action: @escaping () -> Void) -> some View {
        Button(title, action: action)
            .font(.system(.caption, design: .rounded, weight: .bold))
            .padding(.horizontal, 14)
            .padding(.vertical, 8)
            .foregroundStyle(selected ? Color.neonLime : Color.courtNavy)
            .background(selected ? Color.courtNavy : Color.courtCard, in: Capsule())
            .overlay(Capsule().stroke(Color.courtBorder, lineWidth: selected ? 0 : 1))
    }

    private func clubDiscoveryCard(_ club: Club) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            ClubBannerCard(
                club: club,
                isFavorite: store.favoriteClubIds.contains(club.stableId),
                onToggleFavorite: { store.toggleFavoriteClub(club.stableId) },
                onSelect: {}
            )

            let visibleCourts = club.courts.filter { court in
                store.selectedSportFilter == nil || court.sportEnum == store.selectedSportFilter
            }

            ForEach(visibleCourts) { court in
                VStack(alignment: .leading, spacing: 8) {
                    HStack {
                        Text("\(court.name) • \(court.surface)")
                            .font(.subheadline.bold())
                            .foregroundStyle(Color.courtNavy)
                        Spacer()
                        Text("$\(Int(court.hourlyRate))/hr")
                            .font(.caption.bold())
                            .foregroundStyle(Color.courtMuted)
                    }

                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(Array(store.selectedTimeWindow.hourRange), id: \.self) { hour in
                                let available = store.isSlotAvailable(
                                    club: club,
                                    court: court,
                                    dateKey: store.selectedDateKey,
                                    hour: hour
                                )
                                Button {
                                    bookingSelection = BookSlotSelection(
                                        club: club,
                                        court: court,
                                        dateKey: store.selectedDateKey,
                                        hour: hour
                                    )
                                } label: {
                                    VStack(spacing: 2) {
                                        Text(formatHourSlot(hour))
                                            .font(.system(.caption, design: .rounded, weight: .bold))
                                        Text(available ? "$\(Int(court.hourlyRate))" : "Booked")
                                            .font(.system(size: 10, weight: .semibold))
                                    }
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 8)
                                    .foregroundStyle(available ? Color.courtNavy : Color.courtMuted)
                                    .background(available ? Color.neonLime.opacity(0.35) : Color.courtSurface, in: RoundedRectangle(cornerRadius: 10))
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 10)
                                            .stroke(available ? Color.courtNavy.opacity(0.35) : Color.courtBorder, lineWidth: 1)
                                    )
                                }
                                .disabled(!available)
                                .buttonStyle(.plain)
                            }
                        }
                    }
                }
                .padding(12)
                .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 14))
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.courtBorder, lineWidth: 1))
            }
        }
    }
}

// MARK: - Instant Booking Sheet

struct InstantBookingSheet: View {
    @Environment(CourtPulseStore.self) private var store
    @Environment(\.dismiss) private var dismiss

    let selection: BookSlotSelection

    @State private var matchType: MatchType = .open
    @State private var durationMinutes: Int = 90
    @State private var maxPlayers: Int = 4
    @State private var minSkill: Double = 2.5
    @State private var maxSkill: Double = 3.8
    @State private var isSubmitting: Bool = false

    private var totalPrice: Double {
        selection.court.hourlyRate * (Double(durationMinutes) / 60.0)
    }

    private var splitPrice: Double {
        totalPrice / Double(maxPlayers)
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("Court & Slot") {
                    LabeledContent("Club", value: selection.club.name)
                    LabeledContent("Court", value: "\(selection.court.name) (\(selection.court.sportEnum.displayName))")
                    LabeledContent("Date & Time", value: "\(selection.dateKey) • \(formatHourSlot(selection.hour))")
                }

                Section("Booking Format") {
                    Picker("Type", selection: $matchType) {
                        ForEach(MatchType.allCases) { type in
                            Text(type.displayName).tag(type)
                        }
                    }
                    .pickerStyle(.segmented)

                    Picker("Duration", selection: $durationMinutes) {
                        Text("60 min").tag(60)
                        Text("90 min").tag(90)
                        Text("120 min").tag(120)
                    }
                    .pickerStyle(.segmented)

                    Picker("Players", selection: $maxPlayers) {
                        Text("Singles (2)").tag(2)
                        Text("Doubles (4)").tag(4)
                    }
                    .pickerStyle(.segmented)
                }

                if matchType == .open {
                    Section("Open Match Skill Range") {
                        VStack(alignment: .leading) {
                            Text(String(format: "Minimum Level: %.1f", minSkill))
                            Slider(value: $minSkill, in: 1.0...6.5, step: 0.1)
                        }
                        VStack(alignment: .leading) {
                            Text(String(format: "Maximum Level: %.1f", max(minSkill, maxSkill)))
                            Slider(value: $maxSkill, in: minSkill...7.0, step: 0.1)
                        }
                    }
                }

                Section("4-Way Split Payment Summary") {
                    LabeledContent("Total Court Fee", value: String(format: "$%.2f", totalPrice))
                    LabeledContent("Split per Player (\(maxPlayers)x)", value: String(format: "$%.2f", splitPrice))
                }

                Section {
                    Button {
                        Task {
                            isSubmitting = true
                            let created = await store.bookCourt(
                                club: selection.club,
                                court: selection.court,
                                dateKey: selection.dateKey,
                                startHour: selection.hour,
                                durationMinutes: durationMinutes,
                                matchType: matchType,
                                minSkill: minSkill,
                                maxSkill: max(minSkill, maxSkill),
                                maxPlayers: maxPlayers
                            )
                            isSubmitting = false
                            if created != nil { dismiss() }
                        }
                    } label: {
                        HStack {
                            Spacer()
                            if isSubmitting { ProgressView() }
                            Text("Confirm Instant Booking")
                                .font(.system(.headline, design: .rounded, weight: .bold))
                            Spacer()
                        }
                    }
                    .listRowBackground(Color.neonLime)
                    .foregroundStyle(Color.courtNavy)
                    .disabled(isSubmitting)
                }
            }
            .navigationTitle("Instant Booking")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
            }
        }
    }
}
