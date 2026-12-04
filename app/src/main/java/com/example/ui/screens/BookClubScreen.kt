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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.example.data.Club
import com.example.data.CourtInfo
import com.example.data.CourtMatch
import com.example.data.DateOption
import com.example.data.MatchType
import com.example.data.SportType
import com.example.data.TimeWindow
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatHourSlot
import com.example.ui.BookingFilters
import com.example.ui.components.ClubMiniBanner
import com.example.ui.components.DatePill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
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
import kotlin.math.roundToInt

private data class PendingSlotSelection(
    val club: Club,
    val court: CourtInfo,
    val dateKey: String,
    val startHour: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookClubScreen(
    profile: UserProfile,
    clubsState: UiState<List<Club>>,
    allMatches: List<CourtMatch>,
    upcomingDates: List<DateOption>,
    filters: BookingFilters,
    isBookingBusy: Boolean,
    availableHoursProvider: (Club, CourtInfo, String, TimeWindow, List<CourtMatch>) -> List<Int>,
    onSportChange: (SportType?) -> Unit,
    onDateChange: (String) -> Unit,
    onTimeWindowChange: (TimeWindow) -> Unit,
    onMaxPriceChange: (Double) -> Unit,
    onConfirmBooking: (
        club: Club,
        court: CourtInfo,
        dateKey: String,
        startHour: Int,
        durationMinutes: Int,
        matchType: MatchType,
        minSkill: Double,
        maxSkill: Double,
        payHostShareNow: Boolean,
        onBooked: (String) -> Unit
    ) -> Unit
) {
    var pendingSlot by remember { mutableStateOf<PendingSlotSelection?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val priceOptions = listOf(45.0, 60.0, 75.0, 100.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AthleticMist)
    ) {
        // Sticky Dark Navy Playtomic Filter Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepCourtNavy)
                .statusBarsPadding()
                .padding(top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BOOK A COURT",
                    style = MaterialTheme.typography.headlineLarge,
                    color = CrispWhite
                )
                Surface(
                    color = ElevatedNavy,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = profile.location,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCourtLime,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Playtomic-style Club Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(60) },
                placeholder = {
                    Text(
                        text = "Search clubs, courts, or neighborhoods...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrispWhite.copy(alpha = 0.55f)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search clubs",
                        tint = NeonCourtLime
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = CrispWhite.copy(alpha = 0.7f)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ElevatedNavy,
                    unfocusedContainerColor = ElevatedNavy,
                    focusedTextColor = CrispWhite,
                    unfocusedTextColor = CrispWhite,
                    focusedBorderColor = NeonCourtLime,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    cursorColor = NeonCourtLime
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("book_search_input")
            )

            // Sport filter pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sports: List<SportType?> = listOf(null) + SportType.entries
                items(sports) { sport ->
                    val selected = filters.sport == sport
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSportChange(sport) }
                            .testTag("book_filter_sport_${sport?.name?.lowercase() ?: "all"}"),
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

            // 7-day Date Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(upcomingDates, key = { it.dateKey }) { dateOpt ->
                    DatePill(
                        option = dateOpt,
                        selected = filters.dateKey == dateOpt.dateKey,
                        onClick = { onDateChange(dateOpt.dateKey) }
                    )
                }
            }

            // Time window & Price filter row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(TimeWindow.entries) { window ->
                    val selected = filters.timeWindow == window
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onTimeWindowChange(window) }
                            .testTag("book_time_${window.name.lowercase()}"),
                        color = if (selected) CrispWhite else ElevatedNavy,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = window.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) DeepCourtNavy else CrispWhite.copy(alpha = 0.8f),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                items(priceOptions) { maxP ->
                    val selected = filters.maxHourlyPrice == maxP
                    val label = if (maxP >= 100.0) "Any Price" else "≤ $${maxP.toInt()}/hr"
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onMaxPriceChange(maxP) }
                            .testTag("book_price_${maxP.toInt()}"),
                        color = if (selected) NeonCourtLime else ElevatedNavy,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) DeepCourtNavy else CrispWhite.copy(alpha = 0.8f),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Club List
        when (clubsState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = DeepCourtNavy)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.padding(20.dp)) {
                    ErrorBannerCard(message = clubsState.message)
                }
            }
            is UiState.Success -> {
                val trimmedQuery = searchQuery.trim().lowercase()
                val filteredClubs = clubsState.data.mapNotNull { club ->
                    val matchesSearch = trimmedQuery.isEmpty() ||
                        club.name.lowercase().contains(trimmedQuery) ||
                        club.city.lowercase().contains(trimmedQuery) ||
                        club.address.lowercase().contains(trimmedQuery) ||
                        club.courts.any { it.name.lowercase().contains(trimmedQuery) }
                    val matchingCourts = club.courts.filter { court ->
                        (filters.sport == null || court.sportEnum == filters.sport) &&
                            court.hourlyRate <= filters.maxHourlyPrice
                    }
                    if (!matchesSearch || matchingCourts.isEmpty()) null else club to matchingCourts
                }

                if (filteredClubs.isEmpty()) {
                    Box(modifier = Modifier.padding(20.dp)) {
                        EmptyStateCard(
                            title = "No courts match your filters",
                            subtitle = "Try clearing your search or expanding your max hourly rate.",
                            actionLabel = "Reset Filters",
                            onAction = {
                                searchQuery = ""
                                onSportChange(null)
                                onTimeWindowChange(TimeWindow.ALL)
                                onMaxPriceChange(100.0)
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(filteredClubs, key = { it.first.id }) { (club, matchingCourts) ->
                            ClubBookingCard(
                                club = club,
                                courts = matchingCourts,
                                dateKey = filters.dateKey,
                                timeWindow = filters.timeWindow,
                                allMatches = allMatches,
                                availableHoursProvider = availableHoursProvider,
                                onSlotClick = { court, hour ->
                                    pendingSlot = PendingSlotSelection(club, court, filters.dateKey, hour)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Instant Booking Bottom Sheet
    val slot = pendingSlot
    if (slot != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!isBookingBusy) pendingSlot = null },
            sheetState = sheetState,
            containerColor = CrispWhite,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            InstantBookingSheetContent(
                selection = slot,
                profile = profile,
                isBusy = isBookingBusy,
                onConfirm = { duration, matchType, minSkill, maxSkill, payNow ->
                    onConfirmBooking(
                        slot.club,
                        slot.court,
                        slot.dateKey,
                        slot.startHour,
                        duration,
                        matchType,
                        minSkill,
                        maxSkill,
                        payNow
                    ) {
                        pendingSlot = null
                    }
                }
            )
        }
    }
}

@Composable
private fun ClubBookingCard(
    club: Club,
    courts: List<CourtInfo>,
    dateKey: String,
    timeWindow: TimeWindow,
    allMatches: List<CourtMatch>,
    availableHoursProvider: (Club, CourtInfo, String, TimeWindow, List<CourtMatch>) -> List<Int>,
    onSlotClick: (CourtInfo, Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("club_booking_card_${club.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CrispWhite),
        border = BorderStroke(1.dp, BorderHairline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            ClubMiniBanner(
                imageKey = club.imageKey,
                clubName = club.name,
                city = club.address,
                rating = club.rating,
                distanceKm = club.distanceKm,
                minHourlyRate = club.minHourlyRate
            )

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Amenities row
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(club.amenities) { amenity ->
                        Surface(
                            color = AthleticMist,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = amenity,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                courts.forEachIndexed { idx, court ->
                    if (idx > 0) {
                        HorizontalDivider(color = BorderHairline)
                    }
                    val openHours = availableHoursProvider(club, court, dateKey, timeWindow, allMatches)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = court.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary
                                    )
                                    SportBadge(court.sportEnum)
                                }
                                Text(
                                    text = "${if (court.indoor) "Indoor" else "Outdoor"} · ${court.surface}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$${court.hourlyRate.toInt()}/hr",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DeepCourtNavy
                                )
                                Text(
                                    text = "$${"%.0f".format(court.hourlyRate / 4.0)}/player",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusPaidEmerald
                                )
                            }
                        }

                        if (openHours.isEmpty()) {
                            Text(
                                text = "Fully booked or blocked in this time window",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        } else {
                            val perPlayerEst = (court.hourlyRate / 4.0).roundToInt()
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(openHours) { hour ->
                                    Surface(
                                        modifier = Modifier
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSlotClick(court, hour) }
                                            .testTag("slot_${club.id}_${court.courtId}_$hour"),
                                        color = AthleticMist,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, DeepCourtNavy.copy(alpha = 0.22f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = formatHourSlot(hour),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = DeepCourtNavy
                                            )
                                            Text(
                                                text = "$$perPlayerEst/p",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StatusPaidEmerald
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
}

@Composable
private fun InstantBookingSheetContent(
    selection: PendingSlotSelection,
    profile: UserProfile,
    isBusy: Boolean,
    onConfirm: (Int, MatchType, Double, Double, Boolean) -> Unit
) {
    var durationMinutes by remember { mutableIntStateOf(90) }
    var matchType by remember { mutableStateOf(MatchType.OPEN) }
    val defaultMin = (profile.skillLevel - 0.5).coerceIn(1.0, 6.0).toFloat()
    val defaultMax = (profile.skillLevel + 0.5).coerceIn(defaultMin.toDouble() + 0.5, 7.0).toFloat()
    var skillRange by remember { mutableStateOf(defaultMin..defaultMax) }
    var payHostShareNow by remember { mutableStateOf(true) }

    val totalCost = ((selection.court.hourlyRate * (durationMinutes / 60.0)) * 100.0).roundToInt() / 100.0
    val splitCost = ((totalCost / 4.0) * 100.0).roundToInt() / 100.0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "INSTANT COURT BOOKING",
            style = MaterialTheme.typography.headlineMedium,
            color = DeepCourtNavy
        )

        // Summary header
        Surface(
            color = DeepCourtNavy,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = selection.club.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = CrispWhite
                )
                Text(
                    text = "${selection.court.name} · ${selection.court.sportEnum.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonCourtLime
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${selection.dateKey} at ${formatHourSlot(selection.startHour)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = CrispWhite
                )
            }
        }

        // Duration selection
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Duration",
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(60, 90).forEach { mins ->
                    val selected = durationMinutes == mins
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { durationMinutes = mins }
                            .testTag("booking_duration_$mins"),
                        color = if (selected) DeepCourtNavy else AthleticMist,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) NeonCourtLime else BorderHairline)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$mins min",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) NeonCourtLime else InkPrimary
                            )
                        }
                    }
                }
            }
        }

        // Open vs Private match toggle
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Booking Type",
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MatchType.entries.forEach { type ->
                    val selected = matchType == type
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { matchType = type }
                            .testTag("booking_type_${type.name.lowercase()}"),
                        color = if (selected) DeepCourtNavy else AthleticMist,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, if (selected) NeonCourtLime else BorderHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (type == MatchType.OPEN) Icons.Default.Public else Icons.Default.Lock,
                                contentDescription = type.displayName,
                                tint = if (selected) NeonCourtLime else InkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = type.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) CrispWhite else InkPrimary
                            )
                        }
                    }
                }
            }
        }

        // Skill range slider for Open Match
        if (matchType == MatchType.OPEN) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Required Skill Range",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    Text(
                        text = "${"%.1f".format(skillRange.start)} – ${"%.1f".format(skillRange.endInclusive)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = DeepCourtNavy
                    )
                }
                RangeSlider(
                    value = skillRange,
                    onValueChange = { skillRange = it },
                    valueRange = 1.0f..7.0f,
                    steps = 11,
                    colors = SliderDefaults.colors(
                        thumbColor = DeepCourtNavy,
                        activeTrackColor = DeepCourtNavy,
                        inactiveTrackColor = BorderHairline
                    )
                )
            }
        }

        // Automatic 4-Way Split Preview
        Surface(
            color = AthleticMist,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Court Total ($durationMinutes min)", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                    Text("$${"%.2f".format(totalCost)}", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("4-Player Automatic Split", style = MaterialTheme.typography.titleSmall, color = DeepCourtNavy)
                    Text("$${"%.2f".format(splitCost)} / player", style = MaterialTheme.typography.headlineMedium, color = StatusPaidEmerald)
                }
                HorizontalDivider(color = BorderHairline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pay my share now ($${"%.2f".format(splitCost)})", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                        Text("Stripe-ready split ledger updates instantly", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                    Switch(
                        checked = payHostShareNow,
                        onCheckedChange = { payHostShareNow = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DeepCourtNavy,
                            checkedTrackColor = NeonCourtLime
                        )
                    )
                }
            }
        }

        Button(
            onClick = {
                val minS = ((skillRange.start * 10.0).roundToInt() / 10.0)
                val maxS = ((skillRange.endInclusive * 10.0).roundToInt() / 10.0)
                onConfirm(durationMinutes, matchType, minS, maxS, payHostShareNow)
            },
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("confirm_instant_booking_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonCourtLime,
                contentColor = DeepCourtNavy
            )
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = DeepCourtNavy,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(imageVector = Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (matchType == MatchType.OPEN) "Confirm & Publish Open Match" else "Confirm Private Court",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
