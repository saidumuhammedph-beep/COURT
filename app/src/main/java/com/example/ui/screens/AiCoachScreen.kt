package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AiChatMessage
import com.example.data.AiMatchRecommendation
import com.example.data.Club
import com.example.data.CourtMatch
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatHourSlot
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.SkillBadge
import com.example.ui.components.SportBadge
import com.example.ui.theme.AthleticMist
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepCourtNavy
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NavyCardSurface
import com.example.ui.theme.NeonCourtLime
import com.example.ui.theme.StatusPaidEmerald

@Composable
fun AiCoachScreen(
    profile: UserProfile,
    clubs: List<Club>,
    openMatches: List<CourtMatch>,
    chatMessages: List<AiChatMessage>,
    chatBusy: Boolean,
    chatError: String?,
    matchmakerState: UiState<List<AiMatchRecommendation>>?,
    onSendChat: (String) -> Unit,
    onRunMatchmaker: () -> Unit,
    onLaunchSkillQuiz: () -> Unit,
    onOpenMatchDetail: (CourtMatch) -> Unit,
    onJoinMatch: (CourtMatch) -> Unit,
    onJumpToBookClub: () -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0=Chat, 1=Matchmaker, 2=Skill Estimator

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AthleticMist)
    ) {
        // Dark Navy AI Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepCourtNavy)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(NeonCourtLime),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI Coach",
                        tint = DeepCourtNavy,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "AI COACH & MATCHMAKER",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrispWhite
                    )
                    Text(
                        text = "Powered by Gemini · Live court & match intelligence",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCourtLime
                    )
                }
            }

            // 3-way Mode Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ElevatedNavy)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Coach Chat", "Matchmaker", "Skill Lab").forEachIndexed { idx, label ->
                    val selected = mode == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                mode = idx
                                if (idx == 1 && matchmakerState == null) {
                                    onRunMatchmaker()
                                }
                            }
                            .testTag("ai_mode_tab_$idx"),
                        color = if (selected) NeonCourtLime else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) DeepCourtNavy else CrispWhite.copy(alpha = 0.82f)
                            )
                        }
                    }
                }
            }
        }

        when (mode) {
            0 -> AiChatPane(
                profile = profile,
                clubs = clubs,
                openMatches = openMatches,
                messages = chatMessages,
                chatBusy = chatBusy,
                chatError = chatError,
                onSend = onSendChat,
                onOpenMatchDetail = onOpenMatchDetail,
                onJoinMatch = onJoinMatch,
                onJumpToBookClub = onJumpToBookClub
            )
            1 -> AiMatchmakerPane(
                profile = profile,
                openMatches = openMatches,
                matchmakerState = matchmakerState,
                onRunMatchmaker = onRunMatchmaker,
                onOpenMatchDetail = onOpenMatchDetail,
                onJoinMatch = onJoinMatch
            )
            2 -> AiSkillLabPane(
                profile = profile,
                onLaunchSkillQuiz = onLaunchSkillQuiz
            )
        }
    }
}

@Composable
private fun AiChatPane(
    profile: UserProfile,
    clubs: List<Club>,
    openMatches: List<CourtMatch>,
    messages: List<AiChatMessage>,
    chatBusy: Boolean,
    chatError: String?,
    onSend: (String) -> Unit,
    onOpenMatchDetail: (CourtMatch) -> Unit,
    onJoinMatch: (CourtMatch) -> Unit,
    onJumpToBookClub: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickPrompts = listOf(
        "Find me a padel match tonight around level ${"%.1f".format(profile.skillLevel)}",
        "Any open pickleball matches under $15 per player?",
        "Which tennis courts are available near me?",
        "Give me 3 drills to reach level ${"%.1f".format((profile.skillLevel + 0.5).coerceAtMost(7.0))}"
    )

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPrompts) { prompt ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !chatBusy) { onSend(prompt) }
                                .testTag("ai_quick_prompt"),
                            color = CrispWhite,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderHairline)
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepCourtNavy,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.fromUser) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        color = if (msg.fromUser) DeepCourtNavy else CrispWhite,
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (msg.fromUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.fromUser) 4.dp else 18.dp
                        ),
                        border = if (msg.fromUser) null else BorderStroke(1.dp, BorderHairline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (msg.streaming && msg.text.isBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = DeepCourtNavy,
                                        strokeWidth = 2.dp
                                    )
                                    Text("Scanning live courts & matches...", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                }
                            } else {
                                Text(
                                    text = if (msg.streaming) "${msg.text}▌" else msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.fromUser) CrispWhite else InkPrimary
                                )
                            }
                        }
                    }

                    // Inline interactive Match Cards recommended by AI Coach
                    if (!msg.fromUser && msg.recommendedMatchIds.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        msg.recommendedMatchIds.forEach { mId ->
                            val match = openMatches.firstOrNull { it.id == mId }
                            if (match != null) {
                                InlineAiMatchCard(
                                    match = match,
                                    isParticipant = profile.userId in match.participantUids,
                                    onInspect = { onOpenMatchDetail(match) },
                                    onJoin = { onJoinMatch(match) }
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }

                    // Inline interactive Club Cards recommended by AI Coach
                    if (!msg.fromUser && msg.recommendedClubIds.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        msg.recommendedClubIds.forEach { cId ->
                            val club = clubs.firstOrNull { it.id == cId }
                            if (club != null) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onJumpToBookClub() },
                                    color = DeepCourtNavy,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(club.name, style = MaterialTheme.typography.titleSmall, color = CrispWhite)
                                            Text("${club.city} · From $${club.minHourlyRate.toInt()}/hr", style = MaterialTheme.typography.bodySmall, color = NeonCourtLime)
                                        }
                                        Surface(color = NeonCourtLime, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                "Book Slot",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DeepCourtNavy,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }
                }
            }

            if (chatError != null) {
                item {
                    ErrorBannerCard(message = chatError)
                }
            }
        }

        // Chat Input Bar
        Surface(
            color = CrispWhite,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, BorderHairline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask: Find me a padel match tonight around 3.0...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DeepCourtNavy,
                        unfocusedBorderColor = BorderHairline
                    )
                )
                IconButton(
                    onClick = {
                        val toSend = inputText.trim()
                        if (toSend.isNotBlank()) {
                            inputText = ""
                            onSend(toSend)
                        }
                    },
                    enabled = inputText.isNotBlank() && !chatBusy,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (inputText.isNotBlank() && !chatBusy) NeonCourtLime else AthleticMist)
                        .testTag("ai_chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = DeepCourtNavy
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineAiMatchCard(
    match: CourtMatch,
    isParticipant: Boolean,
    onInspect: () -> Unit,
    onJoin: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CrispWhite),
        border = BorderStroke(1.5.dp, DeepCourtNavy)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SportBadge(match.sportEnum)
                    SkillBadge("LVL ${"%.1f".format(match.minSkill)}–${"%.1f".format(match.maxSkill)}")
                }
                Text(match.clubName, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                Text(
                    "${match.dateKey} · ${formatHourSlot(match.startHour.toInt())} · ${match.players.size}/${match.maxPlayers} joined",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            Button(
                onClick = { if (!isParticipant && match.openSpots > 0) onJoin() else onInspect() },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCourtLime, contentColor = DeepCourtNavy),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (!isParticipant && match.openSpots > 0) "Join $${"%.0f".format(match.pricePerPlayer)}" else "Details",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun AiMatchmakerPane(
    profile: UserProfile,
    openMatches: List<CourtMatch>,
    matchmakerState: UiState<List<AiMatchRecommendation>>?,
    onRunMatchmaker: () -> Unit,
    onOpenMatchDetail: (CourtMatch) -> Unit,
    onJoinMatch: (CourtMatch) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = DeepCourtNavy)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("MATCHING PROFILE", style = MaterialTheme.typography.labelSmall, color = NeonCourtLime)
                        Text(
                            "${profile.sportEnum.displayName} · Level ${"%.2f".format(profile.skillLevel)} · ${profile.styleEnum.displayName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = CrispWhite
                        )
                    }
                    Button(
                        onClick = onRunMatchmaker,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCourtLime, contentColor = DeepCourtNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("refresh_matchmaker_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Rank", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        when (matchmakerState) {
            null -> {
                item {
                    EmptyStateCard(
                        title = "AI Matchmaker Ready",
                        subtitle = "Tap Rank to let Gemini analyze your skill level, style, and live open spots.",
                        actionLabel = "Run AI Matchmaker",
                        onAction = onRunMatchmaker
                    )
                }
            }
            is UiState.Loading -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = CrispWhite),
                        border = BorderStroke(1.dp, BorderHairline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = DeepCourtNavy)
                            Text("Gemini is ranking your best open matches...", style = MaterialTheme.typography.titleSmall, color = DeepCourtNavy)
                        }
                    }
                }
            }
            is UiState.Error -> {
                item {
                    ErrorBannerCard(message = matchmakerState.message, onRetry = onRunMatchmaker)
                }
            }
            is UiState.Success -> {
                if (matchmakerState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No open matches available to rank",
                            subtitle = "Create a new open match in Book or Matches to get started."
                        )
                    }
                } else {
                    items(matchmakerState.data, key = { it.matchId }) { rec ->
                        val match = openMatches.firstOrNull { it.id == rec.matchId }
                        if (match != null) {
                            val isParticipant = profile.userId in match.participantUids
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenMatchDetail(match) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = CrispWhite),
                                border = BorderStroke(1.5.dp, DeepCourtNavy)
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
                                        Surface(color = DeepCourtNavy, shape = RoundedCornerShape(10.dp)) {
                                            Text(
                                                text = "${rec.compatibilityPercent}% COMPATIBLE",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = NeonCourtLime,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                        SportBadge(match.sportEnum)
                                    }
                                    Text(rec.headline, style = MaterialTheme.typography.titleMedium, color = DeepCourtNavy)
                                    Text(rec.reasoning, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                                    Text(
                                        text = "${match.clubName} · ${match.dateKey} at ${formatHourSlot(match.startHour.toInt())} · Lvl ${"%.1f".format(match.minSkill)}–${"%.1f".format(match.maxSkill)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkPrimary
                                    )
                                    Button(
                                        onClick = { if (!isParticipant && match.openSpots > 0) onJoinMatch(match) else onOpenMatchDetail(match) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isParticipant) DeepCourtNavy else NeonCourtLime,
                                            contentColor = if (isParticipant) NeonCourtLime else DeepCourtNavy
                                        )
                                    ) {
                                        Text(
                                            text = if (!isParticipant && match.openSpots > 0) "Join Recommended Match · $${"%.0f".format(match.pricePerPlayer)}" else "View Match Details",
                                            style = MaterialTheme.typography.labelLarge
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
}

@Composable
private fun AiSkillLabPane(
    profile: UserProfile,
    onLaunchSkillQuiz: () -> Unit
) {
    val levelProgress = ((profile.skillLevel - 1.0) / 6.0).toFloat().coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DeepCourtNavy)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("COURTPULSE RATING", style = MaterialTheme.typography.labelSmall, color = NeonCourtLime)
                            Text("%.2f / 7.00".format(profile.skillLevel), style = MaterialTheme.typography.displayMedium, color = CrispWhite)
                            Text(profile.skillTier.uppercase(), style = MaterialTheme.typography.titleSmall, color = NeonCourtLime)
                        }
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(NavyCardSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.TrendingUp, contentDescription = "Progression", tint = NeonCourtLime, modifier = Modifier.size(28.dp))
                        }
                    }

                    LinearProgressIndicator(
                        progress = { levelProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = NeonCourtLime,
                        trackColor = NavyCardSurface
                    )

                    if (!profile.skillInsight.isNullOrBlank()) {
                        Text(
                            text = profile.skillInsight,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrispWhite.copy(alpha = 0.86f)
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CrispWhite),
                border = BorderStroke(1.dp, BorderHairline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("AI Skill Calibration Quiz", style = MaterialTheme.typography.titleMedium, color = DeepCourtNavy)
                    Text(
                        "Improved your volley consistency or switched sports? Retake the 5-question Gemini calibration quiz anytime to refresh your 1.0–7.0 level.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    Button(
                        onClick = onLaunchSkillQuiz,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("ai_lab_retake_quiz_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCourtLime, contentColor = DeepCourtNavy)
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retake AI Skill Estimator Quiz", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CrispWhite),
                border = BorderStroke(1.dp, BorderHairline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Automatic Post-Match Adjustments", style = MaterialTheme.typography.titleMedium, color = DeepCourtNavy)
                    Text(
                        "Every time you log a match score from the Matches tab, Gemini evaluates your opponent skill range and set margin to shift your rating automatically and record a coaching note in your Profile.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Current Career Record: ${profile.wins}W – ${profile.losses}L (${profile.winRatePercent}% win rate)",
                        style = MaterialTheme.typography.labelLarge,
                        color = StatusPaidEmerald
                    )
                }
            }
        }
    }
}
