import SwiftUI

struct MainTabView: View {
    @Environment(CourtPulseStore.self) private var store

    var body: some View {
        @Bindable var store = store

        ZStack(alignment: .top) {
            TabView(selection: $store.selectedTab) {
                HomeView()
                    .tabItem { Label("Home", systemImage: "house.fill") }
                    .tag(AppTab.home)

                BookClubView()
                    .tabItem { Label("Book", systemImage: "calendar.badge.plus") }
                    .tag(AppTab.book)

                MatchesView()
                    .tabItem { Label("Matches", systemImage: "person.2.fill") }
                    .tag(AppTab.matches)

                AiCoachView()
                    .tabItem { Label("AI Coach", systemImage: "sparkles") }
                    .tag(AppTab.aiCoach)

                ProfileAndAdminView()
                    .tabItem { Label("Profile", systemImage: "person.crop.circle.fill") }
                    .tag(AppTab.profile)
            }
            .tint(Color.courtNavy)

            if let toast = store.toastMessage {
                Text(toast)
                    .font(.caption.bold())
                    .foregroundStyle(Color.courtNavy)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                    .background(Color.neonLime, in: Capsule())
                    .shadow(color: .black.opacity(0.18), radius: 8, y: 4)
                    .padding(.top, 8)
                    .transition(.move(edge: .top).combined(with: .opacity))
                    .animation(.spring(duration: 0.3), value: store.toastMessage)
            }
        }
        .alert("Notice", isPresented: Binding(
            get: { store.errorBanner != nil },
            set: { if !$0 { store.errorBanner = nil } }
        )) {
            Button("OK", role: .cancel) { store.errorBanner = nil }
        } message: {
            Text(store.errorBanner ?? "")
        }
    }
}
