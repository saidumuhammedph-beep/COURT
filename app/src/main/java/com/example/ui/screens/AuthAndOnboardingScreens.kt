package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.DefaultSkillQuizQuestions
import com.example.data.PlayStyle
import com.example.data.SkillEstimateResult
import com.example.data.SportType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.data.skillTierForRating
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.PlaytomicLevelScaleBar
import com.example.ui.theme.AthleticMist
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepCourtNavy
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCourtLime
import com.example.ui.theme.PadelCyan
import kotlinx.coroutines.delay

@Composable
fun AuthWelcomeScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var checkingAutoSignIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        // Wait for the initial Activity frame & SurfaceSyncGroup transaction to settle before
        // starting Credential Manager IPC so first-frame rendering never stalls.
        withFrameNanos { }
        delay(250L)
        if (!isLoading) {
            checkingAutoSignIn = true
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    checkingAutoSignIn = false
                    onAuthSuccess()
                },
                onUnauthenticated = {
                    checkingAutoSignIn = false
                },
                scope = scope
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepCourtNavy)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_welcome_hero),
            contentDescription = "CourtPulse Hero",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to DeepCourtNavy.copy(alpha = 0.25f),
                            0.42f to DeepCourtNavy.copy(alpha = 0.88f),
                            0.62f to DeepCourtNavy
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Brand lockup
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NeonCourtLime),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsTennis,
                        contentDescription = "CourtPulse Logo",
                        tint = DeepCourtNavy,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = "COURTPULSE",
                    style = MaterialTheme.typography.headlineLarge,
                    color = CrispWhite
                )
            }

            Spacer(modifier = Modifier.height(170.dp))

            Column {
                Surface(
                    color = NeonCourtLime.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, NeonCourtLime.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "PADEL · TENNIS · PICKLEBALL",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCourtLime,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "BOOK COURTS.\nMATCH YOUR LEVEL.\nSPLIT THE COURT.",
                    style = MaterialTheme.typography.displayLarge,
                    color = CrispWhite
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Discover nearby clubs with live availability, join balanced open matches, split fees 4 ways, and get Gemini AI coaching.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CrispWhite.copy(alpha = 0.78f)
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Feature bullets
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WelcomeFeatureRow(
                        icon = Icons.Default.Bolt,
                        text = "Instant court slots & automatic 4-way split payments"
                    )
                    WelcomeFeatureRow(
                        icon = Icons.Default.Groups,
                        text = "Open matches calibrated on a 1.0–7.0 skill scale"
                    )
                    WelcomeFeatureRow(
                        icon = Icons.Default.AutoAwesome,
                        text = "AI Matchmaker, Skill Estimator & live Coach Chat"
                    )
                }

                if (authError != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    ErrorBannerCard(message = authError!!)
                }

                Spacer(modifier = Modifier.height(26.dp))

                Button(
                    onClick = {
                        authError = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                authError = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading && !checkingAutoSignIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCourtLime,
                        contentColor = DeepCourtNavy
                    )
                ) {
                    if (isLoading || checkingAutoSignIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = DeepCourtNavy,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (checkingAutoSignIn) "Checking session..." else "Signing in...",
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Text(
                            text = "Sign in with Google",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Continue",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(ElevatedNavy),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NeonCourtLime,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = CrispWhite.copy(alpha = 0.88f)
        )
    }
}

@Composable
fun OnboardingAndSkillQuizScreen(
    initialProfile: UserProfile,
    quizOnlyMode: Boolean,
    skillQuizState: UiState<SkillEstimateResult>?,
    isSaving: Boolean,
    onEvaluateQuiz: (SportType, PlayStyle, Map<String, String>) -> Unit,
    onCompleteOnboarding: (String, SportType, String, PlayStyle, SkillEstimateResult) -> Unit,
    onApplyRetake: (SkillEstimateResult) -> Unit,
    onDismissQuizOnly: () -> Unit
) {
    var step by remember { mutableIntStateOf(if (quizOnlyMode) 1 else 0) } // 0=Profile, 1=Quiz
    var displayName by remember { mutableStateOf(initialProfile.displayName.ifBlank { "Court Player" }) }
    var location by remember { mutableStateOf(initialProfile.location.ifBlank { "Austin, TX" }) }
    var preferredSport by remember { mutableStateOf(initialProfile.sportEnum) }
    var playStyle by remember { mutableStateOf(initialProfile.styleEnum) }
    var manualSkill by remember { mutableFloatStateOf(initialProfile.skillLevel.toFloat().coerceIn(1.0f, 7.0f)) }
    var showManualPicker by remember { mutableStateOf(false) }

    val answers = remember { mutableStateMapOf<String, String>() }
    var currentQuestionIdx by remember { mutableIntStateOf(0) }

    val questions = DefaultSkillQuizQuestions

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AthleticMist)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Dark Navy Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepCourtNavy)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (quizOnlyMode || step == 1) {
                        IconButton(
                            onClick = {
                                if (quizOnlyMode) onDismissQuizOnly()
                                else step = 0
                            },
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = CrispWhite
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(48.dp))
                    }

                    Text(
                        text = if (step == 0) "PLAYER SETUP" else "AI SKILL ESTIMATOR",
                        style = MaterialTheme.typography.headlineMedium,
                        color = NeonCourtLime
                    )

                    Spacer(modifier = Modifier.width(48.dp))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (step == 0) {
                        "Tell us your game so CourtPulse finds the right courts & players."
                    } else {
                        "Answer 5 quick questions — Gemini calibrates your 1.0–7.0 level."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrispWhite.copy(alpha = 0.8f)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (step == 0) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CrispWhite),
                    border = BorderStroke(1.dp, BorderHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Player Identity",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(80) },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_name_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = DeepCourtNavy,
                                unfocusedBorderColor = BorderHairline
                            )
                        )
                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it.take(100) },
                            label = { Text("City / Neighborhood") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_location_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = DeepCourtNavy,
                                unfocusedBorderColor = BorderHairline
                            )
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CrispWhite),
                    border = BorderStroke(1.dp, BorderHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Preferred Racket Sport",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SportType.entries.forEach { sport ->
                                val selected = preferredSport == sport
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { preferredSport = sport }
                                        .testTag("onboarding_sport_${sport.name.lowercase()}"),
                                    color = if (selected) DeepCourtNavy else AthleticMist,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (selected) NeonCourtLime else BorderHairline
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = sport.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) NeonCourtLime else InkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CrispWhite),
                    border = BorderStroke(1.dp, BorderHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Play Style",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        PlayStyle.entries.forEach { style ->
                            val selected = playStyle == style
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { playStyle = style }
                                    .testTag("onboarding_style_${style.name.lowercase()}"),
                                color = if (selected) DeepCourtNavy else AthleticMist,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) NeonCourtLime else BorderHairline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = style.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) NeonCourtLime else InkPrimary
                                        )
                                        Text(
                                            text = style.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selected) CrispWhite.copy(alpha = 0.78f) else InkSecondary
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = NeonCourtLime
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Playtomic Starting Level Quick Selector (1.0 - 7.0)
                val step0RoundedSkill = (Math.round(manualSkill * 10.0) / 10.0).coerceIn(1.0, 7.0)
                val step0Tier = skillTierForRating(step0RoundedSkill)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CrispWhite),
                    border = BorderStroke(1.dp, BorderHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Starting Skill Level",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "$step0Tier · 1.0–7.0 Playtomic Scale",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                            Surface(
                                color = DeepCourtNavy,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "%.1f".format(step0RoundedSkill),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = NeonCourtLime,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                        PlaytomicLevelScaleBar(
                            skillLevel = step0RoundedSkill,
                            darkBackground = false
                        )
                        Slider(
                            value = manualSkill,
                            onValueChange = { manualSkill = it },
                            valueRange = 1.0f..7.0f,
                            steps = 59,
                            colors = SliderDefaults.colors(
                                thumbColor = DeepCourtNavy,
                                activeTrackColor = DeepCourtNavy,
                                inactiveTrackColor = BorderHairline
                            ),
                            modifier = Modifier.testTag("onboarding_step0_skill_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                2.0f to "2.0 Beg",
                                3.0f to "3.0 Int",
                                4.0f to "4.0 Adv",
                                5.5f to "5.5 Pro"
                            ).forEach { (preset, label) ->
                                val active = kotlin.math.abs(manualSkill - preset) < 0.25f
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { manualSkill = preset },
                                    color = if (active) DeepCourtNavy else AthleticMist,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (active) NeonCourtLime else BorderHairline)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) NeonCourtLime else InkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val quickEstimate = SkillEstimateResult(
                            skillLevel = step0RoundedSkill,
                            skillTier = step0Tier,
                            insight = "Starting level set on the 1.0–7.0 scale. Run the AI Skill Estimator anytime from Home or Profile.",
                            strength = "Ready for level-matched open games",
                            focusArea = "Play open matches to fine-tune your rating"
                        )
                        onCompleteOnboarding(
                            displayName,
                            preferredSport,
                            location,
                            playStyle,
                            quickEstimate
                        )
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_enter_app_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCourtLime,
                        contentColor = DeepCourtNavy
                    )
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = DeepCourtNavy,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Start at Level ${"%.1f".format(step0RoundedSkill)} & Enter CourtPulse",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        showManualPicker = false
                        step = 1
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("onboarding_continue_to_quiz"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, DeepCourtNavy.copy(alpha = 0.35f))
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = DeepCourtNavy,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Or Calibrate with AI Skill Quiz (5 Qs)",
                        style = MaterialTheme.typography.labelLarge,
                        color = DeepCourtNavy
                    )
                }
            } else {
                // Step 1: AI Skill Estimator Quiz or Result
                when (skillQuizState) {
                    is UiState.Loading -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = DeepCourtNavy)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = NeonCourtLime,
                                    strokeWidth = 3.dp
                                )
                                Text(
                                    text = "GEMINI AI IS CALIBRATING YOUR LEVEL...",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = CrispWhite
                                )
                                Text(
                                    text = "Evaluating your ${preferredSport.displayName} rally depth, net game, and competitive profile on the 1.0–7.0 scale.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CrispWhite.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        val result = skillQuizState.data
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = DeepCourtNavy)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    color = NeonCourtLime.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "AI CERTIFIED LEVEL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCourtLime,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "%.2f".format(result.skillLevel),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = NeonCourtLime
                                )
                                Text(
                                    text = "${result.skillTier.uppercase()} · ${preferredSport.displayName.uppercase()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrispWhite
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = result.insight,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CrispWhite.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = CrispWhite),
                                border = BorderStroke(1.dp, BorderHairline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "TOP STRENGTH",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PadelCyan
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = result.strength,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary
                                    )
                                }
                            }
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = CrispWhite),
                                border = BorderStroke(1.dp, BorderHairline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "NEXT FOCUS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepCourtNavy
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = result.focusArea,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (quizOnlyMode) {
                                    onApplyRetake(result)
                                } else {
                                    onCompleteOnboarding(
                                        displayName,
                                        preferredSport,
                                        location,
                                        playStyle,
                                        result
                                    )
                                }
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("save_skill_rating_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCourtLime,
                                contentColor = DeepCourtNavy
                            )
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = DeepCourtNavy,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = if (quizOnlyMode) "Save New Skill Level" else "Lock In Rating & Enter CourtPulse",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    else -> {
                        if (skillQuizState is UiState.Error) {
                            ErrorBannerCard(
                                message = skillQuizState.message,
                                onRetry = {
                                    onEvaluateQuiz(preferredSport, playStyle, answers.toMap())
                                }
                            )
                        }

                        if (showManualPicker || skillQuizState is UiState.Error) {
                            val roundedSkill = (Math.round(manualSkill * 10.0) / 10.0).coerceIn(1.0, 7.0)
                            val tierLabel = skillTierForRating(roundedSkill)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = CrispWhite),
                                border = BorderStroke(1.5.dp, DeepCourtNavy.copy(alpha = 0.25f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "SET LEVEL MANUALLY",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = PadelCyan
                                            )
                                            Text(
                                                text = tierLabel,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = DeepCourtNavy
                                            )
                                        }
                                        Surface(
                                            color = DeepCourtNavy,
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(
                                                text = "%.1f".format(roundedSkill),
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = NeonCourtLime,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    PlaytomicLevelScaleBar(
                                        skillLevel = roundedSkill,
                                        darkBackground = false
                                    )
                                    Slider(
                                        value = manualSkill,
                                        onValueChange = { manualSkill = it },
                                        valueRange = 1.0f..7.0f,
                                        steps = 59,
                                        colors = SliderDefaults.colors(
                                            thumbColor = DeepCourtNavy,
                                            activeTrackColor = DeepCourtNavy,
                                            inactiveTrackColor = BorderHairline
                                        ),
                                        modifier = Modifier.testTag("manual_skill_slider")
                                    )
                                    Button(
                                        onClick = {
                                            val manualEstimate = SkillEstimateResult(
                                                skillLevel = roundedSkill,
                                                skillTier = tierLabel,
                                                insight = "Self-selected starting rating on the 1.0–7.0 scale. Retake the AI Skill Estimator anytime from Profile.",
                                                strength = "Self-calibrated starting level",
                                                focusArea = "Play open matches to dial in your rating"
                                            )
                                            if (quizOnlyMode) {
                                                onApplyRetake(manualEstimate)
                                            } else {
                                                onCompleteOnboarding(
                                                    displayName,
                                                    preferredSport,
                                                    location,
                                                    playStyle,
                                                    manualEstimate
                                                )
                                            }
                                        },
                                        enabled = !isSaving,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("confirm_manual_skill_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NeonCourtLime,
                                            contentColor = DeepCourtNavy
                                        )
                                    ) {
                                        if (isSaving) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = DeepCourtNavy,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Text(
                                                text = if (quizOnlyMode) {
                                                    "Save Level ${"%.1f".format(roundedSkill)}"
                                                } else {
                                                    "Start at Level ${"%.1f".format(roundedSkill)} & Enter CourtPulse"
                                                },
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                    if (showManualPicker || skillQuizState is UiState.Error) {
                                        TextButton(
                                            onClick = { showManualPicker = false },
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        ) {
                                            Text(
                                                text = if (skillQuizState is UiState.Error) {
                                                    "Tip: Top up AI Studio credits at ai.studio/projects to re-enable Gemini AI"
                                                } else {
                                                    "Or take the 5-question AI Skill Quiz"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!showManualPicker && skillQuizState !is UiState.Error) {
                            val q = questions[currentQuestionIdx]
                            val progress = (currentQuestionIdx + 1).toFloat() / questions.size.toFloat()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "QUESTION ${currentQuestionIdx + 1} OF ${questions.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkSecondary
                                )
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DeepCourtNavy
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = DeepCourtNavy,
                                trackColor = BorderHairline
                            )

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = CrispWhite),
                                border = BorderStroke(1.dp, BorderHairline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = q.prompt,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = InkPrimary
                                    )
                                    q.options.forEachIndexed { optIdx, optionText ->
                                        val selected = answers[q.prompt] == optionText
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    answers[q.prompt] = optionText
                                                }
                                                .testTag("quiz_option_${currentQuestionIdx}_$optIdx"),
                                            color = if (selected) DeepCourtNavy else AthleticMist,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                1.5.dp,
                                                if (selected) NeonCourtLime else BorderHairline
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = optionText,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = if (selected) CrispWhite else InkPrimary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (selected) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = "Selected",
                                                        tint = NeonCourtLime
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (currentQuestionIdx > 0) {
                                    OutlinedButton(
                                        onClick = { currentQuestionIdx-- },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Previous", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                                val currentAnswered = answers[q.prompt] != null
                                Button(
                                    onClick = {
                                        if (currentQuestionIdx < questions.lastIndex) {
                                            currentQuestionIdx++
                                        } else {
                                            onEvaluateQuiz(preferredSport, playStyle, answers.toMap())
                                        }
                                    },
                                    enabled = currentAnswered,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(52.dp)
                                        .testTag("quiz_next_or_submit_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonCourtLime,
                                        contentColor = DeepCourtNavy
                                    )
                                ) {
                                    Text(
                                        text = if (currentQuestionIdx < questions.lastIndex) "Next Question" else "Calculate My Level",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            if (skillQuizState !is UiState.Error) {
                                TextButton(
                                    onClick = { showManualPicker = true },
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .testTag("quiz_switch_to_manual_button")
                                ) {
                                    Text(
                                        text = "Skip AI quiz & pick starting level manually",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
