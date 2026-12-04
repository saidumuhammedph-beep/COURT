import SwiftUI

// MARK: - Playtomic-Inspired CourtPulse iOS Palette

extension Color {
    static let courtNavy = Color(red: 11/255, green: 22/255, blue: 44/255)        // #0B162C
    static let courtNavyLight = Color(red: 22/255, green: 37/255, blue: 68/255)  // #162544
    static let neonLime = Color(red: 200/255, green: 255/255, blue: 46/255)      // #C8FF2E
    static let neonLimeDark = Color(red: 144/255, green: 196/255, blue: 10/255)  // #90C40A
    static let courtSurface = Color(red: 244/255, green: 246/255, blue: 250/255) // #F4F6FA
    static let courtCard = Color.white
    static let courtMuted = Color(red: 100/255, green: 116/255, blue: 139/255)   // #64748B
    static let courtBorder = Color(red: 226/255, green: 232/255, blue: 240/255)  // #E2E8F0
    static let courtBlueAccent = Color(red: 37/255, green: 99/255, blue: 235/255)
    static let courtSuccess = Color(red: 16/255, green: 185/255, blue: 129/255)
    static let courtWarning = Color(red: 245/255, green: 158/255, blue: 11/255)
    static let courtDanger = Color(red: 239/255, green: 68/255, blue: 68/255)
}

// MARK: - Playtomic 1.0–7.0 Level Scale Bar

struct PlaytomicLevelScaleBar: View {
    let rating: Double
    var lightOnDark: Bool = false

    private var normalizedProgress: Double {
        min(max((rating - 1.0) / 6.0, 0.0), 1.0)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Text("SKILL LEVEL")
                    .font(.system(.caption2, design: .rounded, weight: .bold))
                    .foregroundStyle(lightOnDark ? Color.white.opacity(0.7) : Color.courtMuted)
                Spacer()
                Text(String(format: "%.2f / 7.0", rating))
                    .font(.system(.subheadline, design: .rounded, weight: .heavy))
                    .foregroundStyle(lightOnDark ? Color.neonLime : Color.courtNavy)
            }

            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Capsule()
                        .fill(lightOnDark ? Color.white.opacity(0.16) : Color.courtBorder)
                        .frame(height: 8)
                    Capsule()
                        .fill(
                            LinearGradient(
                                colors: [Color.neonLime, Color.courtSuccess],
                                startPoint: .leading,
                                endPoint: .trailing
                            )
                        )
                        .frame(width: max(12, geo.size.width * normalizedProgress), height: 8)
                }
            }
            .frame(height: 8)

            HStack {
                Text("1.0 Rookie")
                Spacer()
                Text("3.5 Interm.")
                Spacer()
                Text("7.0 Pro")
            }
            .font(.system(size: 10, weight: .semibold, design: .rounded))
            .foregroundStyle(lightOnDark ? Color.white.opacity(0.55) : Color.courtMuted)
        }
    }
}

// MARK: - Playtomic 2v2 Team A vs Team B Court Roster

struct PlaytomicTeamCourtRoster: View {
    let match: CourtMatch
    var onTapOpenSpot: (() -> Void)? = nil

    private var slots: [MatchPlayer?] {
        let count = max(match.maxPlayers, 2)
        return (0..<count).map { index in
            index < match.players.count ? match.players[index] : nil
        }
    }

    var body: some View {
        let half = max(1, slots.count / 2)
        let teamA = Array(slots.prefix(half))
        let teamB = Array(slots.dropFirst(half))

        HStack(spacing: 12) {
            teamColumn(title: "TEAM A", members: teamA)

            VStack(spacing: 4) {
                Rectangle()
                    .fill(Color.courtBorder)
                    .frame(width: 1, height: 22)
                Text("VS")
                    .font(.system(size: 10, weight: .black, design: .rounded))
                    .foregroundStyle(Color.courtNavy)
                    .padding(.horizontal, 6)
                    .padding(.vertical, 3)
                    .background(Color.neonLime, in: Capsule())
                Rectangle()
                    .fill(Color.courtBorder)
                    .frame(width: 1, height: 22)
            }

            teamColumn(title: "TEAM B", members: teamB)
        }
        .padding(12)
        .background(Color.courtSurface, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .stroke(Color.courtBorder, lineWidth: 1)
        )
    }

    private func teamColumn(title: String, members: [MatchPlayer?]) -> some View {
        VStack(spacing: 8) {
            Text(title)
                .font(.system(size: 10, weight: .bold, design: .rounded))
                .foregroundStyle(Color.courtMuted)

            HStack(spacing: 10) {
                ForEach(Array(members.enumerated()), id: \.offset) { _, player in
                    if let player {
                        filledSpot(player: player)
                    } else {
                        openSpot()
                    }
                }
            }
        }
        .frame(maxWidth: .infinity)
    }

    private func filledSpot(player: MatchPlayer) -> some View {
        let initials = player.name
            .split(separator: " ")
            .prefix(2)
            .compactMap(\.first)
            .map(String.init)
            .joined()
            .uppercased()

        return VStack(spacing: 4) {
            ZStack(alignment: .bottomTrailing) {
                Circle()
                    .fill(Color.courtNavy)
                    .frame(width: 44, height: 44)
                    .overlay(
                        Text(initials.isEmpty ? "P" : initials)
                            .font(.system(.subheadline, design: .rounded, weight: .bold))
                            .foregroundStyle(.white)
                    )

                Text(String(format: "%.1f", player.skillLevel))
                    .font(.system(size: 9, weight: .black, design: .rounded))
                    .foregroundStyle(Color.courtNavy)
                    .padding(.horizontal, 5)
                    .padding(.vertical, 2)
                    .background(Color.neonLime, in: Capsule())
                    .offset(x: 4, y: 2)
            }

            Text(player.name.split(separator: " ").first.map(String.init) ?? player.name)
                .font(.system(size: 11, weight: .semibold))
                .foregroundStyle(Color.courtNavy)
                .lineLimit(1)
        }
        .frame(width: 58)
    }

    private func openSpot() -> some View {
        Button {
            onTapOpenSpot?()
        } label: {
            VStack(spacing: 4) {
                Circle()
                    .strokeBorder(style: StrokeStyle(lineWidth: 1.5, dash: [4, 3]))
                    .foregroundStyle(Color.courtBlueAccent)
                    .frame(width: 44, height: 44)
                    .overlay(
                        Image(systemName: "plus")
                            .font(.system(size: 16, weight: .bold))
                            .foregroundStyle(Color.courtBlueAccent)
                    )

                Text("Available")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(Color.courtBlueAccent)
                    .lineLimit(1)
            }
            .frame(width: 58)
        }
        .buttonStyle(.plain)
        .disabled(onTapOpenSpot == nil)
    }
}

// MARK: - Reusable Playtomic Match Summary Card

struct MatchSummaryCard: View {
    let match: CourtMatch
    var onSelect: () -> Void
    var onQuickJoin: (() -> Void)? = nil

    var body: some View {
        Button(action: onSelect) {
            VStack(alignment: .leading, spacing: 12) {
                HStack(alignment: .top) {
                    VStack(alignment: .leading, spacing: 3) {
                        HStack(spacing: 6) {
                            Label(match.sportEnum.displayName, systemImage: match.sportEnum.systemIcon)
                                .font(.system(.caption, design: .rounded, weight: .bold))
                                .padding(.horizontal, 8)
                                .padding(.vertical, 4)
                                .background(Color.courtNavy, in: Capsule())
                                .foregroundStyle(Color.neonLime)

                            Text(match.matchTypeEnum.displayName.uppercased())
                                .font(.system(size: 10, weight: .bold, design: .rounded))
                                .padding(.horizontal, 8)
                                .padding(.vertical, 4)
                                .background(Color.courtSurface, in: Capsule())
                                .foregroundStyle(Color.courtMuted)
                        }

                        Text(match.clubName)
                            .font(.system(.headline, design: .rounded, weight: .bold))
                            .foregroundStyle(Color.courtNavy)
                            .lineLimit(1)

                        Text("\(match.courtName) • \(match.dateKey) • \(formatHourSlot(match.startHour)) (\(match.durationMinutes)m)")
                            .font(.caption)
                            .foregroundStyle(Color.courtMuted)
                    }

                    Spacer()

                    VStack(alignment: .trailing, spacing: 2) {
                        Text(String(format: "$%.0f", match.pricePerPlayer))
                            .font(.system(.title3, design: .rounded, weight: .heavy))
                            .foregroundStyle(Color.courtNavy)
                        Text("per player")
                            .font(.caption2)
                            .foregroundStyle(Color.courtMuted)
                    }
                }

                PlaytomicTeamCourtRoster(match: match, onTapOpenSpot: onQuickJoin)

                HStack {
                    Label(
                        String(format: "Level %.1f – %.1f", match.minSkill, match.maxSkill),
                        systemImage: "chart.bar.fill"
                    )
                    .font(.system(.caption, design: .rounded, weight: .semibold))
                    .foregroundStyle(Color.courtNavy)

                    Spacer()

                    if match.openSpots > 0 && match.statusEnum == .upcoming {
                        Text("\(match.openSpots) spot\(match.openSpots == 1 ? "" : "s") open")
                            .font(.system(.caption, design: .rounded, weight: .bold))
                            .foregroundStyle(Color.courtSuccess)
                    } else {
                        Text(match.statusEnum == .completed ? "Completed" : "Full Roster")
                            .font(.system(.caption, design: .rounded, weight: .bold))
                            .foregroundStyle(Color.courtMuted)
                    }
                }
            }
            .padding(14)
            .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 18, style: .continuous)
                    .stroke(Color.courtBorder, lineWidth: 1)
            )
            .shadow(color: Color.courtNavy.opacity(0.05), radius: 8, y: 3)
        }
        .buttonStyle(.plain)
    }
}

// MARK: - Club Banner Card

struct ClubBannerCard: View {
    let club: Club
    let isFavorite: Bool
    var onToggleFavorite: () -> Void
    var onSelect: () -> Void

    private var gradientColors: [Color] {
        switch club.imageKey {
        case "tennis": return [Color.courtNavy, Color(red: 18/255, green: 92/255, blue: 70/255)]
        case "pickleball": return [Color.courtNavy, Color(red: 30/255, green: 64/255, blue: 140/255)]
        default: return [Color.courtNavy, Color.courtNavyLight]
        }
    }

    var body: some View {
        Button(action: onSelect) {
            VStack(alignment: .leading, spacing: 0) {
                ZStack(alignment: .topLeading) {
                    LinearGradient(colors: gradientColors, startPoint: .topLeading, endPoint: .bottomTrailing)
                        .frame(height: 108)
                        .overlay(alignment: .bottomTrailing) {
                            Image(systemName: club.imageKey == "tennis" ? "tennis.racket" : "figure.racquetball")
                                .font(.system(size: 56))
                                .foregroundStyle(.white.opacity(0.12))
                                .padding(12)
                        }

                    HStack {
                        Text(String(format: "From $%.0f/hr", club.minHourlyRate))
                            .font(.system(.caption, design: .rounded, weight: .bold))
                            .foregroundStyle(Color.courtNavy)
                            .padding(.horizontal, 10)
                            .padding(.vertical, 5)
                            .background(Color.neonLime, in: Capsule())

                        Spacer()

                        Button(action: onToggleFavorite) {
                            Image(systemName: isFavorite ? "heart.fill" : "heart")
                                .font(.system(size: 16, weight: .bold))
                                .foregroundStyle(isFavorite ? Color.courtDanger : .white)
                                .frame(width: 34, height: 34)
                                .background(.black.opacity(0.35), in: Circle())
                        }
                        .buttonStyle(.plain)
                    }
                    .padding(10)
                }

                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text(club.name)
                            .font(.system(.subheadline, design: .rounded, weight: .bold))
                            .foregroundStyle(Color.courtNavy)
                            .lineLimit(1)
                        Spacer()
                        Label(String(format: "%.1f", club.rating), systemImage: "star.fill")
                            .font(.system(.caption, design: .rounded, weight: .bold))
                            .foregroundStyle(Color.courtWarning)
                    }

                    Text("\(club.city) • \(String(format: "%.1f km", club.distanceKm)) • \(club.courts.count) courts")
                        .font(.caption)
                        .foregroundStyle(Color.courtMuted)
                        .lineLimit(1)
                }
                .padding(12)
            }
            .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .stroke(Color.courtBorder, lineWidth: 1)
            )
            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        }
        .buttonStyle(.plain)
    }
}
