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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.example.data.CourtMatch
import com.example.data.MatchStatus
import com.example.data.MatchType
import com.example.data.PaymentStatus
import com.example.data.PostMatchRatingResult
import com.example.data.SportType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatHourSlot
import com.example.ui.MatchFilters
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.MatchSummaryCard
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.PlaytomicTeamCourtRoster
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
import com.example.ui.theme.StatusBlockedRose
import com.example.ui.theme.StatusPaidEmerald
import com.example.ui.theme.StatusPaidSoft
import com.example.ui.theme.StatusPendingAmber

@Composable
fun MatchesScreen(
    profile: UserProfile,
    openMatchesState: UiState<List<CourtMatch>>,
    myMatchesState: UiState<List<CourtMatch>>,
    filters: MatchFilters,
    onSportFilterChange: (SportType?) -> Unit,
    onToggleOnlyMyLevel: () -> Unit,
    onCreateMatchClick: () -> Unit,
    onOpenMatchDetail: (CourtMatch) -> Unit,
    onJoinMatch: (CourtMatch) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Open Matches, 1=My Matches

    Scaffold(
        containerColor = AthleticMist,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateMatchClick,
                containerColor = NeonCourtLime,
                contentColor = DeepCourtNavy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("create_match_fab"),
                icon = { Icon(Icons.Default.Add, contentDescription = "Create Match") },
                text = { Text("Create Match", style = MaterialTheme.typography.labelLarge) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Dark Navy Header with Segmented Tabs
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepCourtNavy)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "MATCHES & SPLIT PAY",
                    style = MaterialTheme.typography.headlineLarge,
                    color = CrispWhite
                )

                val openCount = ((openMatchesState as? UiState.Success)?.data.orEmpty())
                    .count { it.statusEnum == MatchStatus.UPCOMING }
                val myCount = ((myMatchesState as? UiState.Success)?.data.orEmpty()).size

                // Playtomic-style Segmented Control with live counts
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ElevatedNavy)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Available ($openCount)", "My Matches ($myCount)").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { selectedTab = idx }
                                .testTag("matches_tab_$idx"),
                            color = if (active) NeonCourtLime else Color.Transparent,
                            shape = RoundedCornerShape(11.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) DeepCourtNavy else CrispWhite.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                // Filter pills for Open Matches
                if (selectedTab == 0) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val sports: List<SportType?> = listOf(null) + SportType.entries
                        items(sports) { sport ->
                            val selected = filters.sport == sport
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onSportFilterChange(sport) },
                                color = if (selected) CrispWhite else NavyCardSurface,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = sport?.displayName ?: "All Sports",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) DeepCourtNavy else CrispWhite,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                        item {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onToggleOnlyMyLevel() }
                                    .testTag("matches_filter_my_level"),
                                color = if (filters.onlyMyLevel) NeonCourtLime else NavyCardSurface,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Fits My Level (${"%.1f".format(profile.skillLevel)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (filters.onlyMyLevel) DeepCourtNavy else CrispWhite,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            val activeState = if (selectedTab == 0) openMatchesState else myMatchesState
            when (activeState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = DeepCourtNavy)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.padding(20.dp)) {
                        ErrorBannerCard(message = activeState.message)
                    }
                }
                is UiState.Success -> {
                    val displayed = if (selectedTab == 0) {
                        activeState.data
                            .filter { it.statusEnum == MatchStatus.UPCOMING }
                            .filter { filters.sport == null || it.sportEnum == filters.sport }
                            .filter {
                                !filters.onlyMyLevel ||
                                    (profile.skillLevel >= it.minSkill - 0.3 && profile.skillLevel <= it.maxSkill + 0.3)
                            }
                    } else {
                        activeState.data
                    }

                    if (displayed.isEmpty()) {
                        Box(modifier = Modifier.padding(20.dp)) {
                            EmptyStateCard(
                                title = if (selectedTab == 0) "No open matches found" else "No booked matches yet",
                                subtitle = if (selectedTab == 0) {
                                    "Adjust your sport/skill filters or publish a new open match."
                                } else {
                                    "Book a court or join an open match to see your schedule and split payments here."
                                },
                                actionLabel = "Book a Court",
                                onAction = onCreateMatchClick
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(displayed, key = { it.id }) { match ->
                                val isParticipant = profile.userId in match.participantUids
                                val canJoin = !isParticipant && match.openSpots > 0 && match.statusEnum == MatchStatus.UPCOMING
                                MatchSummaryCard(
                                    match = match,
                                    currentUserId = profile.userId,
                                    onCardClick = { onOpenMatchDetail(match) },
                                    onQuickActionClick = {
                                        if (canJoin) onJoinMatch(match) else onOpenMatchDetail(match)
                                    },
                                    quickActionLabel = when {
                                        canJoin -> "Join Open Spot · $${"%.0f".format(match.pricePerPlayer)}"
                                        isParticipant && match.statusEnum == MatchStatus.UPCOMING -> "Split Payments & Log Score"
                                        else -> "View Match Details"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchDetailModalSheet(
    match: CourtMatch,
    profile: UserProfile,
    isBusy: Boolean,
    postMatchResult: PostMatchRatingResult?,
    onDismiss: () -> Unit,
    onJoinMatch: (CourtMatch) -> Unit,
    onLeaveMatch: (CourtMatch) -> Unit,
    onPayPlayerShare: (CourtMatch, String) -> Unit,
    onCancelMatch: (CourtMatch) -> Unit,
    onLogMatchResult: (CourtMatch, Boolean, String) -> Unit,
    onLogMatchResultManual: (CourtMatch, Boolean, String) -> Unit,
    onClearPostMatchResult: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showStripeCheckout by remember { mutableStateOf(false) }
    var showLogResultDialog by remember { mutableStateOf(false) }

    val isParticipant = profile.userId in match.participantUids
    val isHost = match.hostUid == profile.userId
    val mySlot = match.players.firstOrNull { it.uid == profile.userId }
    val splitRatio = if (match.maxPlayers > 0) match.paidCount.toFloat() / match.maxPlayers.toFloat() else 0f

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CrispWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SportBadge(match.sportEnum)
                    SkillBadge("LVL ${"%.1f".format(match.minSkill)}–${"%.1f".format(match.maxSkill)}")
                }
                Text(
                    text = match.statusEnum.displayName.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = when (match.statusEnum) {
                        MatchStatus.UPCOMING -> StatusPaidEmerald
                        MatchStatus.COMPLETED -> DeepCourtNavy
                        MatchStatus.CANCELLED -> StatusBlockedRose
                    }
                )
            }

            Column {
                Text(
                    text = match.clubName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = DeepCourtNavy
                )
                Text(
                    text = "${match.courtName} · ${match.dateKey} at ${formatHourSlot(match.startHour.toInt())} (${match.durationMinutes} min)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            }

            // Playtomic Signature 2v2 Doubles Match Court Board
            Surface(
                color = DeepCourtNavy,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "TEAM A",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCourtLime
                        )
                        Text(
                            text = "${match.players.size}/${match.maxPlayers} PLAYERS",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrispWhite.copy(alpha = 0.72f)
                        )
                        Text(
                            text = "TEAM B",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCourtLime
                        )
                    }
                    PlaytomicTeamCourtRoster(
                        players = match.players,
                        maxPlayers = match.maxPlayers.toInt(),
                        currentUserId = profile.userId,
                        darkSurface = true,
                        onOpenSpotClick = if (!isParticipant && match.openSpots > 0 && match.statusEnum == MatchStatus.UPCOMING) {
                            { onJoinMatch(match) }
                        } else null
                    )
                }
            }

            // AI Post-Match Rating Celebration Banner
            if (postMatchResult != null) {
                Surface(
                    color = DeepCourtNavy,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonCourtLime, modifier = Modifier.size(18.dp))
                            val sign = if (postMatchResult.delta >= 0) "+" else ""
                            Text(
                                text = "AI SKILL UPDATED: ${"%.2f".format(postMatchResult.newSkillLevel)} ($sign${"%.2f".format(postMatchResult.delta)})",
                                style = MaterialTheme.typography.titleSmall,
                                color = NeonCourtLime
                            )
                        }
                        Text(
                            text = postMatchResult.feedback,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrispWhite.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // SPLIT PAYMENTS UI CARD (Automatic 4-Way Cost Division)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = AthleticMist),
                border = BorderStroke(1.dp, BorderHairline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = "Split Payments",
                                tint = DeepCourtNavy
                            )
                            Column {
                                Text(
                                    text = "4-WAY SPLIT PAYMENTS",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepCourtNavy
                                )
                                Text(
                                    text = "Total $${"%.2f".format(match.totalPrice)} ÷ 4 = $${"%.2f".format(match.pricePerPlayer)} / player",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        Surface(
                            color = DeepCourtNavy,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "$${"%.0f".format(match.collectedAmount)} / $${"%.0f".format(match.totalPrice)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCourtLime,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { splitRatio.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = StatusPaidEmerald,
                        trackColor = BorderHairline
                    )

                    // 4 Player Roster & Individual Payment Status
                    for (slot in 0 until match.maxPlayers.toInt()) {
                        val p = match.players.getOrNull(slot)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CrispWhite)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (p != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(DeepCourtNavy),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = p.name.take(2).uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCourtLime
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (p.uid == profile.userId) "${p.name} (You)" else p.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = "Skill ${"%.2f".format(p.skillLevel)} · $${"%.2f".format(match.pricePerPlayer)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                }
                                PaymentStatusPill(p.paymentEnum)
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(AthleticMist),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("+", style = MaterialTheme.typography.titleMedium, color = InkSecondary)
                                    }
                                    Text(
                                        text = "Open Spot #${slot + 1}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkSecondary
                                    )
                                }
                                Text(
                                    text = "$${"%.2f".format(match.pricePerPlayer)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkSecondary
                                )
                            }
                        }
                    }

                    // Pay My Share button (Stripe-ready checkout modal)
                    if (match.statusEnum == MatchStatus.UPCOMING && mySlot != null && mySlot.paymentEnum == PaymentStatus.PENDING) {
                        Button(
                            onClick = { showStripeCheckout = true },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pay_my_share_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCourtLime,
                                contentColor = DeepCourtNavy
                            )
                        ) {
                            Icon(Icons.Default.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Pay My Share · $${"%.2f".format(match.pricePerPlayer)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Score summary if already completed
            if (!match.scoreSummary.isNullOrBlank()) {
                Surface(
                    color = StatusPaidSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = "Score", tint = StatusPaidEmerald)
                        Column {
                            Text("FINAL SCORE: ${match.scoreSummary}", style = MaterialTheme.typography.titleSmall, color = DeepCourtNavy)
                            match.winnerSide?.let {
                                Text("Winner: $it", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            }
                        }
                    }
                }
            }

            // Primary Action Buttons
            if (match.statusEnum == MatchStatus.UPCOMING) {
                if (!isParticipant && match.matchTypeEnum == MatchType.OPEN && match.openSpots > 0) {
                    Button(
                        onClick = { onJoinMatch(match) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("detail_join_match_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCourtLime,
                            contentColor = DeepCourtNavy
                        )
                    ) {
                        Text(
                            text = "Join Match (${match.openSpots} spot${if (match.openSpots == 1) "" else "s"} left)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                if (isParticipant) {
                    Button(
                        onClick = { showLogResultDialog = true },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("log_match_result_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepCourtNavy,
                            contentColor = NeonCourtLime
                        )
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Log Match Result & AI Rating", style = MaterialTheme.typography.labelLarge)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (match.participantUids.size > 1) {
                            OutlinedButton(
                                onClick = { onLeaveMatch(match) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("leave_match_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Leave Match", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        if (isHost) {
                            OutlinedButton(
                                onClick = { onCancelMatch(match) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("cancel_match_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, StatusBlockedRose)
                            ) {
                                Text(
                                    text = "Cancel Booking",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StatusBlockedRose
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    // Stripe-Ready Split Checkout Confirmation Dialog
    if (showStripeCheckout) {
        AlertDialog(
            onDismissRequest = { showStripeCheckout = false },
            containerColor = CrispWhite,
            title = {
                Text("Split Checkout (Stripe-Ready)", style = MaterialTheme.typography.titleLarge, color = DeepCourtNavy)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Confirm your 1/4 court share for ${match.clubName} (${match.courtName}).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    Surface(
                        color = AthleticMist,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Your Share (1 of 4)", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                                Text("$${"%.2f".format(match.pricePerPlayer)}", style = MaterialTheme.typography.titleMedium, color = DeepCourtNavy)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Payment Method", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                Text("Stripe Test Card •••• 4242", style = MaterialTheme.typography.labelMedium, color = InkPrimary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStripeCheckout = false
                        onPayPlayerShare(match, profile.userId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCourtLime, contentColor = DeepCourtNavy),
                    modifier = Modifier.testTag("confirm_stripe_pay_button")
                ) {
                    Text("Confirm $${"%.2f".format(match.pricePerPlayer)}", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStripeCheckout = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Post-Match Result & AI Skill Adjustment Dialog
    if (showLogResultDialog) {
        var won by remember { mutableStateOf(true) }
        var scoreInput by remember { mutableStateOf("6-4, 6-3") }

        AlertDialog(
            onDismissRequest = { showLogResultDialog = false },
            containerColor = CrispWhite,
            title = {
                Text("Log Match Result", style = MaterialTheme.typography.titleLarge, color = DeepCourtNavy)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Gemini AI Skill Estimator will automatically recalculate your 1.0–7.0 level based on your outcome, set score, and match tier.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(true to "WIN", false to "LOSS").forEach { (isWinOpt, label) ->
                            val selected = won == isWinOpt
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { won = isWinOpt }
                                    .testTag("result_outcome_${label.lowercase()}"),
                                color = if (selected) DeepCourtNavy else AthleticMist,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, if (selected) NeonCourtLime else BorderHairline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) NeonCourtLime else InkPrimary
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = scoreInput,
                        onValueChange = { scoreInput = it.take(60) },
                        label = { Text("Set Scores (e.g., 6-4, 6-3)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("result_score_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogResultDialog = false
                        onClearPostMatchResult()
                        onLogMatchResult(match, won, scoreInput)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCourtLime, contentColor = DeepCourtNavy),
                    modifier = Modifier.testTag("submit_match_result_button")
                ) {
                    Text("AI Recalculate", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { showLogResultDialog = false }) {
                        Text("Cancel")
                    }
                    TextButton(
                        onClick = {
                            showLogResultDialog = false
                            onClearPostMatchResult()
                            onLogMatchResultManual(match, won, scoreInput)
                        },
                        modifier = Modifier.testTag("submit_match_result_manual_button")
                    ) {
                        Text("Save Score Only", color = DeepCourtNavy)
                    }
                }
            }
        )
    }
}
