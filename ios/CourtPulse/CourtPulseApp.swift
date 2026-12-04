import FirebaseAppCheck
import FirebaseCore
import GoogleSignIn
import SwiftUI

final class CourtPulseAppCheckProviderFactory: NSObject, AppCheckProviderFactory {
    func createProvider(with app: FirebaseApp) -> (any AppCheckProvider)? {
        #if targetEnvironment(simulator) || DEBUG
        return AppCheckDebugProvider(app: app)
        #else
        return AppAttestProvider(app: app)
        #endif
    }
}

@main
struct CourtPulseApp: App {
    @State private var store: CourtPulseStore

    init() {
        // Configure Firebase App Check BEFORE FirebaseApp.configure()
        AppCheck.setAppCheckProviderFactory(CourtPulseAppCheckProviderFactory())
        FirebaseApp.configure()
        _store = State(initialValue: CourtPulseStore())
    }

    var body: some Scene {
        WindowGroup {
            Group {
                if !store.isSignedIn {
                    WelcomeAuthView()
                } else if store.needsOnboarding {
                    OnboardingView()
                } else {
                    MainTabView()
                }
            }
            .environment(store)
            .onOpenURL { url in
                GIDSignIn.sharedInstance.handle(url)
            }
        }
    }
}
