import AuthenticationServices
import SwiftUI

struct WelcomeAuthView: View {
    @Environment(CourtPulseStore.self) private var store

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [Color.courtNavy, Color.courtNavyLight, Color.courtNavy],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            .ignoresSafeArea()

            VStack(spacing: 24) {
                Spacer()

                VStack(spacing: 14) {
                    ZStack {
                        Circle()
                            .fill(Color.neonLime.opacity(0.16))
                            .frame(width: 92, height: 92)
                        Image(systemName: "figure.racquetball")
                            .font(.system(size: 42, weight: .bold))
                            .foregroundStyle(Color.neonLime)
                    }

                    Text("CourtPulse")
                        .font(.system(size: 38, weight: .black, design: .rounded))
                        .foregroundStyle(.white)

                    Text("Book padel, tennis & pickleball courts in seconds. Join balanced 2v2 open matches and split costs seamlessly.")
                        .font(.subheadline)
                        .foregroundStyle(.white.opacity(0.78))
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 24)
                }

                VStack(spacing: 10) {
                    featurePill(icon: "calendar.badge.clock", text: "Real-time club court booking & instant slots")
                    featurePill(icon: "person.2.fill", text: "2v2 Open Matches with 1.0–7.0 skill matching")
                    featurePill(icon: "sparkles", text: "Gemini AI Matchmaker & Skill Coach")
                }
                .padding(.horizontal, 24)

                Spacer()

                if let error = store.errorBanner {
                    Text(error)
                        .font(.caption)
                        .foregroundStyle(.white)
                        .padding(12)
                        .frame(maxWidth: .infinity)
                        .background(Color.courtDanger.opacity(0.9), in: RoundedRectangle(cornerRadius: 12))
                        .padding(.horizontal, 24)
                }

                VStack(spacing: 12) {
                    // Required by Apple App Store Review Guideline 4.8 alongside Google Sign-In
                    SignInWithAppleButton(.continue) { request in
                        store.authService.prepareAppleRequest(request)
                    } onCompletion: { result in
                        store.completeAppleSignIn(result)
                    }
                    .signInWithAppleButtonStyle(.white)
                    .frame(height: 52)
                    .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                    .disabled(store.isAuthBusy)

                    Button {
                        store.signInWithGoogle()
                    } label: {
                        HStack(spacing: 10) {
                            Image(systemName: "globe")
                                .font(.headline)
                            Text("Continue with Google")
                                .font(.system(.headline, design: .rounded, weight: .bold))
                        }
                        .foregroundStyle(Color.courtNavy)
                        .frame(maxWidth: .infinity)
                        .frame(height: 52)
                        .background(Color.neonLime, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                    }
                    .disabled(store.isAuthBusy)

                    if store.isAuthBusy {
                        ProgressView()
                            .tint(Color.neonLime)
                            .padding(.top, 4)
                    }
                }
                .padding(.horizontal, 24)
                .padding(.bottom, 28)
            }
        }
    }

    private func featurePill(icon: String, text: String) -> some View {
        HStack(spacing: 12) {
            Image(systemName: icon)
                .foregroundStyle(Color.neonLime)
                .frame(width: 24)
            Text(text)
                .font(.footnote.weight(.medium))
                .foregroundStyle(.white.opacity(0.92))
            Spacer()
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 10)
        .background(.white.opacity(0.08), in: RoundedRectangle(cornerRadius: 12))
    }
}

// MARK: - Onboarding & Skill Estimator Quiz

struct OnboardingView: View {
    @Environment(CourtPulseStore.self) private var store
    var isRetakeSheet: Bool = false
    var onFinished: (() -> Void)? = nil

    @State private var displayName: String = ""
    @State private var location: String = "Austin, TX"
    @State private var selectedSport: SportType = .padel
    @State private var selectedStyle: PlayStyle = .competitive
    @State private var sliderSkill: Double = 3.0
    @State private var showAiQuiz: Bool = false
    @State private var quizAnswers: [String: String] = [:]
    @State private var isEvaluatingQuiz: Bool = false
    @State private var aiResult: SkillEstimateResult?
    @State private var quizError: String?
    @State private var isSaving: Bool = false

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    if !showAiQuiz {
                        profileSetupSection
                    } else {
                        aiSkillQuizSection
                    }
                }
                .padding(20)
            }
            .background(Color.courtSurface.ignoresSafeArea())
            .navigationTitle(isRetakeSheet ? "Skill Calibration" : "Player Setup")
            .navigationBarTitleDisplayMode(.large)
            .toolbar {
                if isRetakeSheet {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Close") { onFinished?() }
                    }
                }
            }
            .onAppear {
                if let p = store.profile {
                    displayName = p.displayName.isEmpty ? (store.currentUser?.displayName ?? "") : p.displayName
                    location = p.location.isEmpty ? "Austin, TX" : p.location
                    selectedSport = p.sportEnum
                    selectedStyle = p.styleEnum
                    sliderSkill = p.skillLevel
                } else {
                    displayName = store.currentUser?.displayName ?? ""
                }
            }
        }
    }

    private var profileSetupSection: some View {
        VStack(alignment: .leading, spacing: 18) {
            VStack(alignment: .leading, spacing: 10) {
                Text("PLAYER DETAILS")
                    .font(.caption.bold())
                    .foregroundStyle(Color.courtMuted)

                TextField("Your Name", text: $displayName)
                    .textFieldStyle(.roundedBorder)
                TextField("City / Neighborhood", text: $location)
                    .textFieldStyle(.roundedBorder)
            }
            .padding(16)
            .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 16))

            VStack(alignment: .leading, spacing: 10) {
                Text("PREFERRED SPORT")
                    .font(.caption.bold())
                    .foregroundStyle(Color.courtMuted)

                Picker("Sport", selection: $selectedSport) {
                    ForEach(SportType.allCases) { sport in
                        Text(sport.displayName).tag(sport)
                    }
                }
                .pickerStyle(.segmented)

                Text("PLAY STYLE")
                    .font(.caption.bold())
                    .foregroundStyle(Color.courtMuted)
                    .padding(.top, 6)

                ForEach(PlayStyle.allCases) { style in
                    Button {
                        selectedStyle = style
                    } label: {
                        HStack {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(style.displayName)
                                    .font(.subheadline.bold())
                                    .foregroundStyle(Color.courtNavy)
                                Text(style.subtitle)
                                    .font(.caption)
                                    .foregroundStyle(Color.courtMuted)
                            }
                            Spacer()
                            Image(systemName: selectedStyle == style ? "checkmark.circle.fill" : "circle")
                                .foregroundStyle(selectedStyle == style ? Color.courtNavy : Color.courtBorder)
                        }
                        .padding(12)
                        .background(
                            selectedStyle == style ? Color.neonLime.opacity(0.25) : Color.courtSurface,
                            in: RoundedRectangle(cornerRadius: 12)
                        )
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(16)
            .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 16))

            VStack(alignment: .leading, spacing: 12) {
                PlaytomicLevelScaleBar(rating: sliderSkill)
                Slider(value: $sliderSkill, in: 1.0...7.0, step: 0.1)
                    .tint(Color.courtNavy)
                    .sensoryFeedback(.selection, trigger: Int(sliderSkill * 10))

                HStack(spacing: 8) {
                    ForEach([("Beginner", 1.8), ("Club", 2.8), ("Interm+", 3.6), ("Adv", 4.8)], id: \.0) { preset in
                        Button(preset.0) {
                            sliderSkill = preset.1
                        }
                        .font(.caption.bold())
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .background(Color.courtSurface, in: Capsule())
                        .foregroundStyle(Color.courtNavy)
                    }
                }
            }
            .padding(16)
            .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 16))

            Button {
                Task {
                    isSaving = true
                    let ok = await store.saveOnboarding(
                        displayName: displayName,
                        sport: selectedSport,
                        location: location,
                        playStyle: selectedStyle,
                        skillLevel: sliderSkill,
                        skillTier: skillTierForRating(sliderSkill),
                        skillInsight: "Calibrated via Playtomic 1.0–7.0 level selector."
                    )
                    isSaving = false
                    if ok { onFinished?() }
                }
            } label: {
                HStack {
                    if isSaving { ProgressView().tint(Color.courtNavy) }
                    Text("Save & Enter CourtPulse")
                        .font(.system(.headline, design: .rounded, weight: .bold))
                }
                .foregroundStyle(Color.courtNavy)
                .frame(maxWidth: .infinity)
                .frame(height: 52)
                .background(Color.neonLime, in: RoundedRectangle(cornerRadius: 14))
            }
            .disabled(isSaving)

            Button {
                showAiQuiz = true
            } label: {
                Label("Or Take 5-Question AI Skill Estimator Quiz", systemImage: "sparkles")
                    .font(.subheadline.bold())
                    .foregroundStyle(Color.courtNavy)
                    .frame(maxWidth: .infinity)
                    .frame(height: 48)
                    .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 14))
                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.courtBorder, lineWidth: 1))
            }
        }
    }

    private var aiSkillQuizSection: some View {
        VStack(alignment: .leading, spacing: 16) {
            HStack {
                Button {
                    showAiQuiz = false
                } label: {
                    Label("Back to Level Slider", systemImage: "chevron.left")
                        .font(.subheadline.bold())
                }
                Spacer()
                Text("\(quizAnswers.count)/\(defaultSkillQuizQuestions.count) answered")
                    .font(.caption.bold())
                    .foregroundStyle(Color.courtMuted)
            }

            ForEach(defaultSkillQuizQuestions) { question in
                VStack(alignment: .leading, spacing: 10) {
                    Text(question.prompt)
                        .font(.subheadline.bold())
                        .foregroundStyle(Color.courtNavy)

                    ForEach(question.options, id: \.self) { option in
                        let selected = quizAnswers[question.prompt] == option
                        Button {
                            quizAnswers[question.prompt] = option
                        } label: {
                            HStack {
                                Text(option)
                                    .font(.footnote)
                                    .foregroundStyle(Color.courtNavy)
                                    .multilineTextAlignment(.leading)
                                Spacer()
                                Image(systemName: selected ? "checkmark.circle.fill" : "circle")
                                    .foregroundStyle(selected ? Color.courtNavy : Color.courtBorder)
                            }
                            .padding(10)
                            .background(
                                selected ? Color.neonLime.opacity(0.3) : Color.courtSurface,
                                in: RoundedRectangle(cornerRadius: 10)
                            )
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(14)
                .background(Color.courtCard, in: RoundedRectangle(cornerRadius: 16))
            }

            if let quizError {
                Text(quizError)
                    .font(.caption)
                    .foregroundStyle(.white)
                    .padding(12)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(Color.courtDanger, in: RoundedRectangle(cornerRadius: 12))
            }

            if let aiResult {
                VStack(alignment: .leading, spacing: 10) {
                    Text("GEMINI AI CALIBRATION")
                        .font(.caption.bold())
                        .foregroundStyle(Color.neonLime)
                    PlaytomicLevelScaleBar(rating: aiResult.skillLevel, lightOnDark: true)
                    Text(aiResult.insight)
                        .font(.footnote)
                        .foregroundStyle(.white.opacity(0.9))
                    Text("Strength: \(aiResult.strength)")
                        .font(.caption.bold())
                        .foregroundStyle(Color.neonLime)
                    Text("Focus Area: \(aiResult.focusArea)")
                        .font(.caption)
                        .foregroundStyle(.white.opacity(0.75))

                    Button("Apply Rating & Continue") {
                        Task {
                            let ok = await store.saveOnboarding(
                                displayName: displayName,
                                sport: selectedSport,
                                location: location,
                                playStyle: selectedStyle,
                                skillLevel: aiResult.skillLevel,
                                skillTier: aiResult.skillTier,
                                skillInsight: aiResult.insight
                            )
                            if ok { onFinished?() }
                        }
                    }
                    .font(.headline)
                    .foregroundStyle(Color.courtNavy)
                    .frame(maxWidth: .infinity)
                    .frame(height: 48)
                    .background(Color.neonLime, in: RoundedRectangle(cornerRadius: 12))
                    .padding(.top, 6)
                }
                .padding(16)
                .background(Color.courtNavy, in: RoundedRectangle(cornerRadius: 16))
            } else {
                Button {
                    Task {
                        isEvaluatingQuiz = true
                        quizError = nil
                        do {
                            aiResult = try await store.aiService.estimateSkillFromQuiz(
                                sport: selectedSport,
                                playStyle: selectedStyle,
                                answers: quizAnswers
                            )
                        } catch {
                            quizError = "AI Skill Estimator failed: \(error.localizedDescription). You can go back and set your level manually anytime."
                        }
                        isEvaluatingQuiz = false
                    }
                } label: {
                    HStack {
                        if isEvaluatingQuiz { ProgressView().tint(Color.courtNavy) }
                        Text("Estimate My Skill Rating with AI")
                            .font(.system(.headline, design: .rounded, weight: .bold))
                    }
                    .foregroundStyle(Color.courtNavy)
                    .frame(maxWidth: .infinity)
                    .frame(height: 52)
                    .background(
                        quizAnswers.count == defaultSkillQuizQuestions.count ? Color.neonLime : Color.courtBorder,
                        in: RoundedRectangle(cornerRadius: 14)
                    )
                }
                .disabled(quizAnswers.count < defaultSkillQuizQuestions.count || isEvaluatingQuiz)
            }
        }
    }
}
