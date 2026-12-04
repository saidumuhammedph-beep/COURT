# CourtPulse for iPhone (Native SwiftUI)

This directory contains the complete native iOS SwiftUI implementation of **CourtPulse**, wired to share the exact same Firebase project, named Firestore database, security rules, and Gemini AI Coach backend as the Android app.

## Shared Firebase Backend Details

- **Firebase Project ID**: `gen-lang-client-0210639881`
- **Named Firestore Database ID**: `ai-studio-android-courtmat-24d410f6-1576-4faa-9d71-597581d4f2c9`
- **Shared Collections**: `/users/{uid}`, `/users/{uid}/matchHistory/{id}`, `/clubs/{clubId}`, `/matches/{matchId}`

> **AI Billing Prerequisite**: Ensure prepayment credits are active for project `gen-lang-client-0210639881` at [https://ai.studio/projects](https://ai.studio/projects) so Firebase AI Logic (Gemini Coach, Matchmaker, and Skill Estimator) responds live on both iPhone and Android.

---

## Step 1: Register the iOS App in Firebase Console

1. Open [Firebase Console](https://console.firebase.google.com/) and select project **`gen-lang-client-0210639881`**.
2. Click **Add app -> iOS**:
   - **Apple Bundle ID**: `com.courtpulse.ios` (or your own bundle ID from Apple Developer).
   - **App nickname**: `CourtPulse iOS`
3. Download **`GoogleService-Info.plist`** and place it inside `ios/CourtPulse/Resources/GoogleService-Info.plist`.
4. Go to **Authentication -> Sign-in method**:
   - Confirm **Google** is enabled.
   - Enable **Apple** (required for App Store Review Guideline 4.8 alongside Google Sign-In).
5. Go to **App Check -> Apps**:
   - Register your iOS app with **App Attest** (for TestFlight & App Store builds).
   - For Xcode Simulator testing, add a **Debug token** printed in Xcode's console on first launch.

---

## Step 2: Open in Xcode on macOS

### Option A — One-Command Project Generation (Recommended with XcodeGen)

```bash
brew install xcodegen
cd ios
xcodegen generate
open CourtPulse.xcodeproj
```

### Option B — Create Directly in Xcode (No XcodeGen Required)

1. Open **Xcode 16+** -> **File -> New -> Project -> iOS App** (`Interface: SwiftUI`, `Language: Swift`, `Bundle Identifier: com.courtpulse.ios`, `Minimum Deployments: iOS 17.0`).
2. Drag the `ios/CourtPulse/` source folder and `GoogleService-Info.plist` into the Xcode target.
3. Add **Swift Package Dependencies** (`Project -> Package Dependencies -> +`):
   - `https://github.com/firebase/firebase-ios-sdk` -> Select `FirebaseAuth`, `FirebaseFirestore`, `FirebaseAppCheck`, `FirebaseAILogic`.
   - `https://github.com/google/GoogleSignIn-iOS` -> Select `GoogleSignIn` and `GoogleSignInSwift`.
4. Copy the venue images from `app/src/main/res/drawable-nodpi/` (`img_welcome_hero.jpg`, `img_club_padel.jpg`, `img_club_tennis.jpg`, `img_club_pickleball.jpg`, `ic_courtpulse_icon.jpg`) into Xcode's `Assets.xcassets`.

---

## Step 3: Signing, Capabilities & URL Scheme

In Xcode under **Target -> Signing & Capabilities**:

1. Select your **Apple Developer Team** and set Bundle Identifier to match Firebase.
2. Click **+ Capability** and add:
   - **Sign in with Apple**
   - **App Attest**
   - **Apple Pay** *(optional, when enabling live Stripe PaymentSheet)*
3. Under **Target -> Info -> URL Types**, click **+** and set **URL Schemes** to the `REVERSED_CLIENT_ID` value found inside your `GoogleService-Info.plist` (required for Google Sign-In callback).

---

## Step 4: Ship to TestFlight & Apple App Store

1. Select **Any iOS Device (arm64)** as the run destination.
2. Run **Product -> Archive**, then click **Distribute App -> App Store Connect -> Upload**.
3. In **App Store Connect**:
   - Enable **TestFlight** internal/external testing to invite beta players on iPhone.
   - Complete **App Privacy** disclosures (Name, Email, User ID linked to account).
   - Provide App Review demo notes and upload iPhone 6.7" and 6.1" screenshots.
   - Submit for **App Store Review** (Sign in with Apple and in-app Account Deletion in Profile are already built in).
