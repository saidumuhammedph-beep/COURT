package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.Club
import com.example.data.CourtInfo
import com.example.data.CourtMatch
import com.example.data.DateOption
import com.example.data.MatchHistoryEntry
import com.example.data.MatchStatus
import com.example.data.PlayStyle
import com.example.data.SportType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatHourSlot
import com.example.ui.components.DatePill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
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
import com.example.ui.theme.StatusBlockedRose
import com.example.ui.theme.StatusBlockedSoft
import com.example.ui.theme.StatusPaidEmerald
import com.example.ui.theme.StatusPaidSoft
import com.example.ui.theme.StatusPendingAmber

@Composable
fun ProfileScreen(
    profile: UserProfile,
    historyState: UiState<List<MatchHistoryEntry>>,
    onRetakeSkillQuiz: () -> Unit,
    onUpdatePreferences: (SportType, String, PlayStyle) -> Unit,
    onSwitchToClubAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AthleticMist),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Dark Navy Player Hero
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepCourtNavy)
                    .statusBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(NeonCourtLime),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = profile.displayName.take(2).uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = DeepCourtNavy
                            )
                        }
                        Column {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = CrispWhite
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = NeonCourtLime, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${profile.location} · ${profile.sportEnum.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrispWhite.copy(alpha = 0.8f)
                                )
                            }
                            Text(
                                text = "${profile.styleEnum.displayName} Style",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCourtLime
                            )
                        }
                    }
                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.testTag("profile_edit_preferences_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Preferences", tint = CrispWhite)
                    }
                }

                // 3 KPI tiles: Skill Level, W-L Record, Win Rate
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileMetricCard(
                        label = "SKILL LEVEL",
                        value = "%.2f".format(profile.skillLevel),
                        subtitle = profile.skillTier,
                        highlighted = true,
                        modifier = Modifier.weight(1f)
                    )
                    ProfileMetricCard(
                        label = "W / L RECORD",
                        value = "${profile.wins}–${profile.losses}",
                        subtitle = "${profile.totalMatches} logged",
                        highlighted = false,
                        modifier = Modifier.weight(1f)
                    )
                    ProfileMetricCard(
                        label = "WIN RATE",
                        value = "${profile.winRatePercent}%",
                        subtitle = "Verified",
                        highlighted = false,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Playtomic 1.0 - 7.0 Level Progression Scale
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
                                text = "PLAYTOMIC-STYLE LEVEL SCALE",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCourtLime
                            )
                            Text(
                                text = "${"%.2f".format(profile.skillLevel)} / 7.00",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrispWhite
                            )
                        }
                        PlaytomicLevelScaleBar(
                            skillLevel = profile.skillLevel,
                            darkBackground = true
                        )
                    }
                }
            }
        }

        // Workspace Role Switcher Card (Player <-> Club Manager Mode)
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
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
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NeonCourtLime),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = "Club Manager",
                                tint = DeepCourtNavy
                            )
                        }
                        Column {
                            Text("CLUB ADMIN DASHBOARD", style = MaterialTheme.typography.titleSmall, color = CrispWhite)
                            Text("Add courts, set prices, block slots & view daily bookings", style = MaterialTheme.typography.bodySmall, color = CrispWhite.copy(alpha = 0.74f))
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = onSwitchToClubAdmin,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCourtLime, contentColor = DeepCourtNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("profile_switch_to_admin_button")
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Open", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // AI Skill Calibration Card
        item {
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CrispWhite),
                border = BorderStroke(1.dp, BorderHairline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = DeepCourtNavy)
                        Text("AI Skill Insight", style = MaterialTheme.typography.titleMedium, color = DeepCourtNavy)
                    }
                    Text(
                        text = profile.skillInsight ?: "Complete the AI Skill Estimator Quiz for a custom scouting report.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    OutlinedButton(
                        onClick = onRetakeSkillQuiz,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_retake_quiz_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Retake AI Skill Estimator Quiz", style = MaterialTheme.typography.labelLarge, color = DeepCourtNavy)
                    }
                }
            }
        }

        // Match History Section
        item {
            Text(
                text = "MATCH HISTORY & RATING LOG",
                style = MaterialTheme.typography.headlineMedium,
                color = DeepCourtNavy,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp)
            )
        }

        when (historyState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        Text("Loading match history...", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        ErrorBannerCard(message = historyState.message)
                    }
                }
            }
            is UiState.Success -> {
                if (historyState.data.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            EmptyStateCard(
                                title = "No completed matches yet",
                                subtitle = "Open any upcoming match and tap 'Log Match Result' to track W/L and watch Gemini adjust your level."
                            )
                        }
                    }
                } else {
                    items(historyState.data, key = { it.id }) { entry ->
                        val isWin = entry.outcome == "WIN"
                        val sign = if (entry.ratingDelta >= 0) "+" else ""
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 5.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = CrispWhite),
                            border = BorderStroke(1.dp, BorderHairline)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = if (isWin) StatusPaidSoft else StatusBlockedSoft,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = entry.outcome,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isWin) StatusPaidEmerald else StatusBlockedRose,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        SportBadge(entry.sportEnum)
                                    }
                                    Text(
                                        text = "${"%.2f".format(entry.ratingBefore)} → ${"%.2f".format(entry.ratingAfter)} ($sign${"%.2f".format(entry.ratingDelta)})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (entry.ratingDelta >= 0) StatusPaidEmerald else StatusBlockedRose
                                    )
                                }
                                Text(
                                    text = "${entry.clubName} · ${entry.scoreSummary}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary
                                )
                                Text(
                                    text = entry.aiFeedback,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sign Out button
        item {
            Spacer(modifier = Modifier.height(18.dp))
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(50.dp)
                    .testTag("profile_sign_out_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StatusBlockedRose)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = StatusBlockedRose, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", style = MaterialTheme.typography.labelLarge, color = StatusBlockedRose)
            }
        }
    }

    if (showEditDialog) {
        var editSport by remember { mutableStateOf(profile.sportEnum) }
        var editLocation by remember { mutableStateOf(profile.location) }
        var editStyle by remember { mutableStateOf(profile.styleEnum) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = CrispWhite,
            title = { Text("Edit Player Profile", style = MaterialTheme.typography.titleLarge, color = DeepCourtNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editLocation,
                        onValueChange = { editLocation = it.take(100) },
                        label = { Text("Location") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Preferred Sport", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SportType.entries.forEach { sp ->
                            val sel = editSport == sp
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { editSport = sp },
                                color = if (sel) DeepCourtNavy else AthleticMist,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                    Text(sp.displayName, style = MaterialTheme.typography.labelSmall, color = if (sel) NeonCourtLime else InkPrimary)
                                }
                            }
                        }
                    }
                    Text("Play Style", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlayStyle.entries.take(2).forEach { st ->
                            val sel = editStyle == st
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { editStyle = st },
                                color = if (sel) DeepCourtNavy else AthleticMist,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                    Text(st.displayName, style = MaterialTheme.typography.labelSmall, color = if (sel) NeonCourtLime else InkPrimary)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlayStyle.entries.drop(2).forEach { st ->
                            val sel = editStyle == st
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { editStyle = st },
                                color = if (sel) DeepCourtNavy else AthleticMist,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                    Text(st.displayName, style = MaterialTheme.typography.labelSmall, color = if (sel) NeonCourtLime else InkPrimary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditDialog = false
                        onUpdatePreferences(editSport, editLocation, editStyle)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCourtLime, contentColor = DeepCourtNavy)
                ) {
                    Text("Save", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileMetricCard(
    label: String,
    value: String,
    subtitle: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = if (highlighted) NeonCourtLime else NavyCardSurface,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) DeepCourtNavy else CrispWhite.copy(alpha = 0.65f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = if (highlighted) DeepCourtNavy else CrispWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (highlighted) DeepCourtNavy.copy(alpha = 0.8f) else CrispWhite.copy(alpha = 0.7f)
            )
        }
    }
}

// =========================================================================
// CLUB ADMIN DASHBOARD (Add Courts, Set Hourly Prices, Block Slots, Ledger)
// =========================================================================

@Composable
fun ClubAdminDashboardScreen(
    currentUserId: String,
    clubs: List<Club>,
    allMatches: List<CourtMatch>,
    upcomingDates: List<DateOption>,
    onExitAdminMode: () -> Unit,
    onAddCourt: (Club, String, SportType, String, Boolean, Double) -> Unit,
    onUpdateCourtRate: (Club, String, Double) -> Unit,
    onToggleBlockSlot: (Club, String, String, Int) -> Unit,
    onCreateClub: (String, String, String, SportType, String, Double, Boolean) -> Unit
) {
    BackHandler { onExitAdminMode() }

    var selectedClubId by remember { mutableStateOf("") }
    var selectedDateKey by remember { mutableStateOf(upcomingDates.firstOrNull()?.dateKey.orEmpty()) }
    var showAddCourtDialog by remember { mutableStateOf(false) }
    var showCreateClubDialog by remember { mutableStateOf(false) }
    var editingRateCourt by remember { mutableStateOf<CourtInfo?>(null) }

    val selectedClub = clubs.firstOrNull { it.id == selectedClubId } ?: clubs.firstOrNull()
    val dailyBookings = remember(selectedClub, selectedDateKey, allMatches) {
        if (selectedClub == null) emptyList()
        else allMatches.filter {
            it.clubId == selectedClub.id &&
                it.dateKey == selectedDateKey &&
                it.statusEnum != MatchStatus.CANCELLED
        }.sortedBy { it.startHour }
    }

    val totalBlockedToday = selectedClub?.courts?.sumOf { court ->
        court.blockedSlots.count { it.startsWith("${selectedDateKey}_") }
    } ?: 0
    val dailyRevenue = dailyBookings.sumOf { it.totalPrice }
    val totalDailySlots = (selectedClub?.courts?.size ?: 0) * 14 // 8AM..9PM
    val utilizationPct = if (totalDailySlots > 0) {
        ((dailyBookings.size * 100.0) / totalDailySlots).toInt().coerceIn(0, 100)
    } else 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AthleticMist)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Dark Navy Admin Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepCourtNavy)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("CLUB ADMIN MODE", style = MaterialTheme.typography.labelSmall, color = NeonCourtLime)
                        Text("OPERATIONS HUB", style = MaterialTheme.typography.headlineLarge, color = CrispWhite)
                    }
                    Button(
                        onClick = onExitAdminMode,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCourtLime, contentColor = DeepCourtNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("admin_exit_to_player_button")
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Player Mode", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Club Selector + Add Club button
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(clubs, key = { it.id }) { club ->
                        val active = club.id == selectedClub?.id
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedClubId = club.id }
                                .testTag("admin_select_club_${club.id}"),
                            color = if (active) NeonCourtLime else NavyCardSurface,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = club.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) DeepCourtNavy else CrispWhite,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                    item {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showCreateClubDialog = true }
                                .testTag("admin_new_club_button"),
                            color = ElevatedNavy,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NeonCourtLime.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "New Club", tint = NeonCourtLime, modifier = Modifier.size(16.dp))
                                Text("New Club", style = MaterialTheme.typography.labelMedium, color = NeonCourtLime)
                            }
                        }
                    }
                }

                // Date Selector
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(upcomingDates, key = { it.dateKey }) { opt ->
                        DatePill(
                            option = opt,
                            selected = selectedDateKey == opt.dateKey,
                            onClick = { selectedDateKey = opt.dateKey }
                        )
                    }
                }
            }
        }

        if (selectedClub == null) {
            item {
                Box(modifier = Modifier.padding(20.dp)) {
                    EmptyStateCard(
                        title = "No clubs yet",
                        subtitle = "Create your first club to manage courts, pricing, and bookings.",
                        actionLabel = "Create Club",
                        onAction = { showCreateClubDialog = true }
                    )
                }
            }
        } else {
            // Daily KPI Cards
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminKpiTile("BOOKINGS", "${dailyBookings.size}", "Today", Modifier.weight(1f))
                    AdminKpiTile("REVENUE", "$${dailyRevenue.toInt()}", "Projected", Modifier.weight(1f))
                    AdminKpiTile("UTILIZATION", "$utilizationPct%", "${selectedClub.courts.size} courts", Modifier.weight(1f))
                    AdminKpiTile("BLOCKED", "$totalBlockedToday", "Slots", Modifier.weight(1f))
                }
            }

            // Courts & Pricing Manager + Interactive Slot Blocker Grid
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "COURTS & SLOT BLOCKER",
                        style = MaterialTheme.typography.headlineMedium,
                        color = DeepCourtNavy,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { showAddCourtDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCourtLime, contentColor = DeepCourtNavy),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("admin_add_court_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Court", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            items(selectedClub.courts, key = { it.courtId }) { court ->
                val bookedHours = dailyBookings
                    .filter { it.courtId == court.courtId }
                    .map { it.startHour.toInt() }
                    .toSet()

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(court.name, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                    SportBadge(court.sportEnum)
                                }
                                Text(
                                    text = "${if (court.indoor) "Indoor" else "Outdoor"} · ${court.surface}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { editingRateCourt = court }
                                    .testTag("admin_edit_rate_${court.courtId}"),
                                color = DeepCourtNavy,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "$${court.hourlyRate.toInt()}/hr",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NeonCourtLime
                                    )
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Rate", tint = NeonCourtLime, modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        Text(
                            text = "Tap any open hour to Block / Unblock for maintenance or coaching:",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )

                        // Interactive Slot Matrix (8 AM – 9 PM)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items((8..21).toList()) { hour ->
                                val slotKey = "${selectedDateKey}_$hour"
                                val isBooked = hour in bookedHours
                                val isBlocked = slotKey in court.blockedSlots

                                val bg = when {
                                    isBooked -> DeepCourtNavy
                                    isBlocked -> StatusBlockedSoft
                                    else -> AthleticMist
                                }
                                val fg = when {
                                    isBooked -> NeonCourtLime
                                    isBlocked -> StatusBlockedRose
                                    else -> InkPrimary
                                }
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !isBooked) {
                                            onToggleBlockSlot(selectedClub, court.courtId, selectedDateKey, hour)
                                        }
                                        .testTag("admin_slot_${court.courtId}_$hour"),
                                    color = bg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isBooked -> DeepCourtNavy
                                            isBlocked -> StatusBlockedRose
                                            else -> BorderHairline
                                        }
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(formatHourSlot(hour), style = MaterialTheme.typography.labelMedium, color = fg)
                                        Text(
                                            text = when {
                                                isBooked -> "BOOKED"
                                                isBlocked -> "BLOCKED"
                                                else -> "OPEN"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = fg.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Daily Bookings Ledger
            item {
                Text(
                    text = "DAILY BOOKINGS LEDGER ($selectedDateKey)",
                    style = MaterialTheme.typography.headlineMedium,
                    color = DeepCourtNavy,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp)
                )
            }

            if (dailyBookings.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        EmptyStateCard(
                            title = "No reservations on $selectedDateKey",
                            subtitle = "New player court bookings and open matches for ${selectedClub.name} appear here live."
                        )
                    }
                }
            } else {
                items(dailyBookings, key = { it.id }) { booking ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 5.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CrispWhite),
                        border = BorderStroke(1.dp, BorderHairline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "${formatHourSlot(booking.startHour.toInt())} · ${booking.courtName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepCourtNavy
                                )
                                Text(
                                    text = "${booking.matchTypeEnum.displayName} · ${booking.players.size}/${booking.maxPlayers} players · ${booking.durationMinutes}m",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$${"%.0f".format(booking.totalPrice)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DeepCourtNavy
                                )
                                Text(
                                    text = "${booking.paidCount}/${booking.maxPlayers} paid",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (booking.paidCount == booking.maxPlayers.toInt()) StatusPaidEmerald else StatusPendingAmber
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Court Dialog
    if (showAddCourtDialog && selectedClub != null) {
        var courtName by remember { mutableStateOf("Court ${selectedClub.courts.size + 1}") }
        var sport by remember { mutableStateOf(SportType.PADEL) }
        var surface by remember { mutableStateOf("Panoramic Glass Turf") }
        var rateText by remember { mutableStateOf("60") }
        var indoor by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddCourtDialog = false },
            containerColor = CrispWhite,
            title = { Text("Add Court to ${selectedClub.name}", style = MaterialTheme.typography.titleLarge, color = DeepCourtNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = courtName,
                        onValueChange = { courtName = it.take(80) },
                        label = { Text("Court Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_court_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SportType.entries.forEach { sp ->
                            val sel = sport == sp
                            Surface(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { sport = sp },
                                color = if (sel) DeepCourtNavy else AthleticMist,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                    Text(sp.displayName, style = MaterialTheme.typography.labelSmall, color = if (sel) NeonCourtLime else InkPrimary)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = surface,
                        onValueChange = { surface = it.take(50) },
                        label = { Text("Surface") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                        label = { Text("Hourly Rate ($ USD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_court_rate_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Indoor Court", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                        Switch(
                            checked = indoor,
                            onCheckedChange = { indoor = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = DeepCourtNavy, checkedTrackColor = NeonCourtLime)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val rate = rateText.toDoubleOrNull() ?: 60.0
                        showAddCourtDialog = false
                        onAddCourt(selectedClub, courtName, sport, surface, indoor, rate)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCourtLime, contentColor = DeepCourtNavy),
                    modifier = Modifier.testTag("confirm_add_court_button")
                ) {
                    Text("Add Court", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCourtDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Edit Hourly Rate Dialog
    val courtForRate = editingRateCourt
    if (courtForRate != null && selectedClub != null) {
        var rateInput by remember(courtForRate) { mutableStateOf(courtForRate.hourlyRate.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { editingRateCourt = null },
            containerColor = CrispWhite,
            title = { Text("Set Hourly Price", style = MaterialTheme.typography.titleLarge, color = DeepCourtNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${courtForRate.name} (${courtForRate.sportEnum.displayName})", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                    OutlinedTextField(
                        value = rateInput,
                        onValueChange = { rateInput = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                        label = { Text("Hourly Rate ($ USD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_rate_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = rateInput.toDoubleOrNull() ?: courtForRate.hourlyRate
                        editingRateCourt = null
                        onUpdateCourtRate(selectedClub, courtForRate.courtId, parsed)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCourtLime, contentColor = DeepCourtNavy),
                    modifier = Modifier.testTag("confirm_edit_rate_button")
                ) {
                    Text("Update Price", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRateCourt = null }) { Text("Cancel") }
            }
        )
    }

    // Create New Club Dialog
    if (showCreateClubDialog) {
        var clubName by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("Austin, TX") }
        var address by remember { mutableStateOf("") }
        var sport by remember { mutableStateOf(SportType.PADEL) }
        var firstCourt by remember { mutableStateOf("Center Court 1") }
        var rateText by remember { mutableStateOf("64") }

        AlertDialog(
            onDismissRequest = { showCreateClubDialog = false },
            containerColor = CrispWhite,
            title = { Text("Register New Club", style = MaterialTheme.typography.titleLarge, color = DeepCourtNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = clubName,
                        onValueChange = { clubName = it.take(100) },
                        label = { Text("Club Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it.take(80) },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it.take(160) },
                        label = { Text("Street Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SportType.entries.forEach { sp ->
                            val sel = sport == sp
                            Surface(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { sport = sp },
                                color = if (sel) DeepCourtNavy else AthleticMist,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text(sp.displayName, style = MaterialTheme.typography.labelSmall, color = if (sel) NeonCourtLime else InkPrimary)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = firstCourt,
                        onValueChange = { firstCourt = it.take(80) },
                        label = { Text("First Court Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                        label = { Text("Hourly Rate ($ USD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (clubName.trim().length >= 2) {
                            showCreateClubDialog = false
                            onCreateClub(
                                clubName.trim(),
                                city.trim(),
                                address.trim().ifBlank { "100 Racquet Way" },
                                sport,
                                firstCourt.trim(),
                                rateText.toDoubleOrNull() ?: 60.0,
                                true
                            )
                        }
                    },
                    enabled = clubName.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCourtLime, contentColor = DeepCourtNavy)
                ) {
                    Text("Create Club", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateClubDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminKpiTile(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CrispWhite),
        border = BorderStroke(1.dp, BorderHairline)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = DeepCourtNavy)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        }
    }
}
