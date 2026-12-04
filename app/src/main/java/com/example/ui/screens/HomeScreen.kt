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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AiMatchRecommendation
import com.example.data.Club
import com.example.data.CourtMatch
import com.example.data.MatchStatus
import com.example.data.SportType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.ClubMiniBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.MatchSummaryCard
import com.example.ui.components.PlaytomicLevelScaleBar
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
import com.example.ui.theme.PadelCyan
import com.example.ui.theme.PadelCyanSoft

@Composable
fun HomeScreen(
    profile: UserProfile,
    clubsState: UiState<List<Club>>,
    openMatchesState: UiState<List<CourtMatch>>,
    myMatchesState: UiState<List<CourtMatch>>,
    matchmakerState: UiState<List<AiMatchRecommendation>>?,
    onNavigateToBook: (SportType?) -> Unit,
    onNavigateToMatches: () -> Unit,
    onNavigateToAiCoach: () -> Unit,
    onLaunchSkillQuiz: () -> Unit,
    onRunAiMatchmaker: () -> Unit,
    onOpenMatchDetail: (CourtMatch) -> Unit,
    onJoinMatch: (CourtMatch) -> Unit
) {
    var selectedQuickSport by remember { mutableStateOf<SportType?>(null) }

    val openMatches = ((openMatchesState as? UiState.Success)?.data.orEmpty())
        .filter { it.statusEnum == MatchStatus.UPCOMING }
        .filter { selectedQuickSport == null || it.sportEnum == selectedQuickSport }

    val myUpcoming = ((myMatchesState as? UiState.Success)?.data.orEmpty())
        .filter { it.statusEnum == MatchStatus.UPCOMING }

    val clubs = ((clubsState as? UiState.Success)?.data.orEmpty())
        .filter { selectedQuickSport == null || selectedQuickSport!!.name in it.sports }

    val topAiPick = (matchmakerState as? UiState.Success)?.data?.firstOrNull()
    val topAiMatch = topAiPick?.let { rec -> openMatches.firstOrNull { it.id == rec.matchId } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AthleticMist),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Playtomic-style Dark Navy Player & Level Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(DeepCourtNavy, ElevatedNavy)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PLAY YOUR PERFECT MATCH",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCourtLime
                            )
                            Text(
                                text = "Hi, ${profile.displayName.substringBefore(" ")}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = CrispWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Location",
                                    tint = NeonCourtLime,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${profile.location} · ${profile.sportEnum.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrispWhite.copy(alpha = 0.78f)
                                )
                            }
                        }

                        // Calibrated Playtomic Level Pill
                        Surface(
                            color = NeonCourtLime,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onLaunchSkillQuiz)
                                .testTag("home_skill_badge")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "LEVEL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepCourtNavy
                                )
                                Text(
                                    text = "%.2f".format(profile.skillLevel),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = DeepCourtNavy
                                )
                            }
                        }
                    }

                    // Playtomic 1.0 - 7.0 Level Progress Track + Record
                    Surface(
                        color = NavyCardSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${profile.skillTier} · ${profile.wins}W–${profile.losses}L",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CrispWhite
                                )
                                Text(
                                    text = "${myUpcoming.size} Upcoming",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCourtLime
                                )
                            }
                            PlaytomicLevelScaleBar(
                                skillLevel = profile.skillLevel,
                                darkBackground = true
                            )
                        }
                    }

                    // Quick Sport Switcher
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val options: List<SportType?> = listOf(null) + SportType.entries
                        items(options) { sport ->
                            val selected = selectedQuickSport == sport
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { selectedQuickSport = sport }
                                    .testTag("home_sport_filter_${sport?.name?.lowercase() ?: "all"}"),
                                color = if (selected) NeonCourtLime else NavyCardSurface,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = sport?.displayName ?: "All Sports",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) DeepCourtNavy else CrispWhite,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Playtomic Signature 2x2 Quick Action Tiles
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlaytomicQuickActionTile(
                        title = "Book a court",
                        subtitle = "Instant club slots",
                        icon = Icons.Default.CalendarMonth,
                        iconBg = DeepCourtNavy,
                        iconTint = NeonCourtLime,
                        onClick = { onNavigateToBook(selectedQuickSport) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_tile_book_court")
                    )
                    PlaytomicQuickActionTile(
                        title = "Open matches",
                        subtitle = "2v2 at your level",
                        icon = Icons.Default.Groups,
                        iconBg = PadelCyanSoft,
                        iconTint = PadelCyan,
                        onClick = onNavigateToMatches,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_tile_open_matches")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlaytomicQuickActionTile(
                        title = "AI Matchmaker",
                        subtitle = "Smart compatibility",
                        icon = Icons.Default.AutoAwesome,
                        iconBg = NeonCourtLime,
                        iconTint = DeepCourtNavy,
                        onClick = onNavigateToAiCoach,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_tile_ai_coach")
                    )
                    PlaytomicQuickActionTile(
                        title = "Skill level",
                        subtitle = "Calibrate ${"%.1f".format(profile.skillLevel)} rating",
                        icon = Icons.Default.TrendingUp,
                        iconBg = ElevatedNavy,
                        iconTint = CrispWhite,
                        onClick = onLaunchSkillQuiz,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_tile_skill_quiz")
                    )
                }
            }
        }

        // 3. AI Matchmaker Spotlight Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DeepCourtNavy)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(NeonCourtLime),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI Matchmaker",
                                    tint = DeepCourtNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "AI MATCHMAKER PICK",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonCourtLime
                                )
                                Text(
                                    text = "Calibrated for Lvl ${"%.2f".format(profile.skillLevel)} · ${profile.styleEnum.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrispWhite.copy(alpha = 0.72f)
                                )
                            }
                        }
                        if (topAiPick != null) {
                            Surface(
                                color = NeonCourtLime,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${topAiPick.compatibilityPercent}% FIT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepCourtNavy,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    when {
                        matchmakerState is UiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = NeonCourtLime,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Scanning live courts & open matches with Gemini...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CrispWhite.copy(alpha = 0.85f)
                                )
                            }
                        }
                        topAiPick != null && topAiMatch != null -> {
                            Text(
                                text = "${topAiPick.headline} — ${topAiMatch.clubName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispWhite
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = topAiPick.reasoning,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrispWhite.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onOpenMatchDetail(topAiMatch) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("home_ai_pick_open"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCourtLime,
                                    contentColor = DeepCourtNavy
                                )
                            ) {
                                Text("View & Join Match", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        matchmakerState is UiState.Error -> {
                            ErrorBannerCard(
                                message = matchmakerState.message,
                                onRetry = onRunAiMatchmaker
                            )
                        }
                        else -> {
                            Text(
                                text = "Let Gemini scan live open matches and rank your most balanced 2v2 games tonight.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrispWhite.copy(alpha = 0.82f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onRunAiMatchmaker,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("home_run_matchmaker_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonCourtLime,
                                        contentColor = DeepCourtNavy
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Find My Best Match", style = MaterialTheme.typography.labelLarge)
                                }
                                Button(
                                    onClick = onNavigateToAiCoach,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("home_open_ai_chat_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NavyCardSurface,
                                        contentColor = CrispWhite
                                    )
                                ) {
                                    Text("Ask AI", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Your Upcoming Bookings & Matches
        if (myUpcoming.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    title = "YOUR NEXT MATCH",
                    actionLabel = "See All",
                    onAction = onNavigateToMatches
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(myUpcoming, key = { it.id }) { match ->
                        Box(modifier = Modifier.width(324.dp)) {
                            MatchSummaryCard(
                                match = match,
                                currentUserId = profile.userId,
                                onCardClick = { onOpenMatchDetail(match) },
                                onQuickActionClick = { onOpenMatchDetail(match) },
                                quickActionLabel = "Split Payments & Match Room"
                            )
                        }
                    }
                }
            }
        }

        // 5. Open Matches For Your Level (Playtomic 2v2 Cards)
        item {
            SectionHeaderRow(
                title = "OPEN MATCHES FOR YOU",
                actionLabel = "Browse All",
                onAction = onNavigateToMatches
            )
        }

        when (openMatchesState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = DeepCourtNavy)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        ErrorBannerCard(message = openMatchesState.message)
                    }
                }
            }
            is UiState.Success -> {
                val joinable = openMatches.filter { profile.userId !in it.participantUids && it.openSpots > 0 }.take(3)
                if (joinable.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            EmptyStateCard(
                                title = "No open spots in this filter",
                                subtitle = "Book a court and open it to players at your level.",
                                actionLabel = "Book a Court",
                                onAction = { onNavigateToBook(selectedQuickSport) }
                            )
                        }
                    }
                } else {
                    items(joinable, key = { it.id }) { match ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                        ) {
                            MatchSummaryCard(
                                match = match,
                                currentUserId = profile.userId,
                                onCardClick = { onOpenMatchDetail(match) },
                                onQuickActionClick = { onJoinMatch(match) },
                                quickActionLabel = "Join Open Spot · $${"%.0f".format(match.pricePerPlayer)}"
                            )
                        }
                    }
                }
            }
        }

        // 6. Clubs Near You Carousel
        item {
            SectionHeaderRow(
                title = "CLUBS NEAR YOU",
                actionLabel = "All Clubs",
                onAction = { onNavigateToBook(selectedQuickSport) }
            )
        }

        item {
            when (clubsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = DeepCourtNavy)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        ErrorBannerCard(message = clubsState.message)
                    }
                }
                is UiState.Success -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(clubs, key = { it.id }) { club ->
                            Card(
                                modifier = Modifier
                                    .width(272.dp)
                                    .clickable { onNavigateToBook(selectedQuickSport) }
                                    .testTag("home_club_card_${club.id}"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = CrispWhite),
                                border = BorderStroke(1.dp, BorderHairline),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column {
                                    ClubMiniBanner(
                                        imageKey = club.imageKey,
                                        clubName = club.name,
                                        city = club.city,
                                        rating = club.rating,
                                        distanceKm = club.distanceKm,
                                        minHourlyRate = club.minHourlyRate
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            club.sports.take(2).forEach { sp ->
                                                SportBadge(SportType.fromRaw(sp))
                                            }
                                        }
                                        Text(
                                            text = "${club.courts.size} court${if (club.courts.size == 1) "" else "s"}",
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
}

@Composable
private fun PlaytomicQuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CrispWhite),
        border = BorderStroke(1.dp, BorderHairline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 14.dp, top = 20.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = DeepCourtNavy
        )
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onAction),
            color = Color.Transparent
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = InkSecondary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = actionLabel,
                    tint = InkSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
