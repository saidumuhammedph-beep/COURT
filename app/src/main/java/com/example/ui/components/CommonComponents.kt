package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CourtMatch
import com.example.data.DateOption
import com.example.data.MatchPlayer
import com.example.data.MatchStatus
import com.example.data.MatchType
import com.example.data.PaymentStatus
import com.example.data.SportType
import com.example.data.formatHourSlot
import com.example.ui.theme.AthleticMist
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepCourtNavy
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonCourtLime
import com.example.ui.theme.PadelCyan
import com.example.ui.theme.PadelCyanSoft
import com.example.ui.theme.PickleballCoral
import com.example.ui.theme.PickleballCoralSoft
import com.example.ui.theme.StatusBlockedRose
import com.example.ui.theme.StatusBlockedSoft
import com.example.ui.theme.StatusPaidEmerald
import com.example.ui.theme.StatusPaidSoft
import com.example.ui.theme.StatusPendingAmber
import com.example.ui.theme.StatusPendingSoft
import com.example.ui.theme.TennisAmber
import com.example.ui.theme.TennisAmberSoft

fun clubBannerRes(imageKey: String): Int = when (imageKey.lowercase()) {
    "tennis" -> R.drawable.img_club_tennis
    "pickleball" -> R.drawable.img_club_pickleball
    else -> R.drawable.img_club_padel
}

fun sportAccentColor(sport: SportType): Color = when (sport) {
    SportType.PADEL -> PadelCyan
    SportType.TENNIS -> TennisAmber
    SportType.PICKLEBALL -> PickleballCoral
}

fun sportSoftColor(sport: SportType): Color = when (sport) {
    SportType.PADEL -> PadelCyanSoft
    SportType.TENNIS -> TennisAmberSoft
    SportType.PICKLEBALL -> PickleballCoralSoft
}

@Composable
fun SportBadge(
    sport: SportType,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = sportSoftColor(sport),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(sportAccentColor(sport))
            )
            Text(
                text = sport.displayName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = DeepCourtNavy,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SkillBadge(
    label: String,
    darkStyle: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = if (darkStyle) DeepCourtNavy else NeonCourtLime,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (darkStyle) NeonCourtLime else DeepCourtNavy,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/**
 * Playtomic-inspired visual 1.0 - 7.0 Skill Level Scale with tick labels and active rating marker.
 */
@Composable
fun PlaytomicLevelScaleBar(
    skillLevel: Double,
    darkBackground: Boolean = true,
    modifier: Modifier = Modifier
) {
    val fraction = ((skillLevel - 1.0) / 6.0).toFloat().coerceIn(0f, 1f)
    val trackColor = if (darkBackground) Color.White.copy(alpha = 0.16f) else BorderHairline
    val labelColor = if (darkBackground) CrispWhite.copy(alpha = 0.65f) else InkSecondary

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
        ) {
            val cy = size.height / 2f
            val pad = 7.dp.toPx()
            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
            val markerX = pad + usableW * fraction

            // Background rail
            drawLine(
                color = trackColor,
                start = Offset(pad, cy),
                end = Offset(size.width - pad, cy),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Filled rating progress
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(PadelCyan, NeonCourtLime)
                ),
                start = Offset(pad, cy),
                end = Offset(markerX, cy),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Rating thumb halo + dot
            drawCircle(
                color = DeepCourtNavy,
                radius = 8.dp.toPx(),
                center = Offset(markerX, cy)
            )
            drawCircle(
                color = NeonCourtLime,
                radius = 5.5.dp.toPx(),
                center = Offset(markerX, cy)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("1.0 Beg", "3.0 Int", "5.0 Adv", "7.0 Pro").forEach { tick ->
                Text(
                    text = tick,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
fun DatePill(
    option: DateOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("date_pill_${option.dateKey}"),
        color = if (selected) NeonCourtLime else ElevatedNavy,
        shape = RoundedCornerShape(14.dp),
        border = if (selected) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = option.dayShort.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) DeepCourtNavy else Color.White.copy(alpha = 0.72f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = option.dayNumber,
                style = MaterialTheme.typography.headlineMedium,
                color = if (selected) DeepCourtNavy else CrispWhite
            )
        }
    }
}

/**
 * Iconic Playtomic 2 vs 2 Player Grid:
 * Left Team (slots 0 & 1) | VS Divider | Right Team (slots 2 & 3)
 * Filled spots show avatar + overlaid Playtomic skill badge; empty spots show dashed "+ Available".
 */
@Composable
fun PlaytomicTeamCourtRoster(
    players: List<MatchPlayer>,
    maxPlayers: Int = 4,
    currentUserId: String,
    darkSurface: Boolean = false,
    onOpenSpotClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val slotCount = maxPlayers.coerceIn(2, 4)
    val leftSlots = if (slotCount >= 4) listOf(0, 1) else listOf(0)
    val rightSlots = if (slotCount >= 4) listOf(2, 3) else listOf(1)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Team A
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top
        ) {
            leftSlots.forEach { idx ->
                PlaytomicPlayerSlotNode(
                    player = players.getOrNull(idx),
                    isCurrentUser = players.getOrNull(idx)?.uid == currentUserId,
                    darkSurface = darkSurface,
                    onEmptyClick = onOpenSpotClick
                )
            }
        }

        // Playtomic center vertical net / VS divider
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(16.dp)
                    .background(if (darkSurface) Color.White.copy(alpha = 0.2f) else BorderHairline)
            )
            Surface(
                color = if (darkSurface) Color.White.copy(alpha = 0.14f) else AthleticMist,
                shape = CircleShape
            ) {
                Text(
                    text = "VS",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (darkSurface) NeonCourtLime else InkSecondary,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(16.dp)
                    .background(if (darkSurface) Color.White.copy(alpha = 0.2f) else BorderHairline)
            )
        }

        // Team B
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top
        ) {
            rightSlots.forEach { idx ->
                PlaytomicPlayerSlotNode(
                    player = players.getOrNull(idx),
                    isCurrentUser = players.getOrNull(idx)?.uid == currentUserId,
                    darkSurface = darkSurface,
                    onEmptyClick = onOpenSpotClick
                )
            }
        }
    }
}

@Composable
private fun PlaytomicPlayerSlotNode(
    player: MatchPlayer?,
    isCurrentUser: Boolean,
    darkSurface: Boolean,
    onEmptyClick: (() -> Unit)?
) {
    val nameColor = if (darkSurface) CrispWhite else InkPrimary
    val mutedColor = if (darkSurface) CrispWhite.copy(alpha = 0.65f) else InkSecondary

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(66.dp)
    ) {
        if (player != null) {
            val isPaid = player.paymentEnum == PaymentStatus.PAID
            val initials = player.name.split(" ")
                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                .take(2)
                .joinToString("")
                .ifBlank { "P" }

            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier.height(54.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isCurrentUser) NeonCourtLime else if (darkSurface) ElevatedNavy else DeepCourtNavy)
                        .border(
                            width = 2.dp,
                            color = if (isPaid) StatusPaidEmerald else StatusPendingAmber,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isCurrentUser) DeepCourtNavy else CrispWhite
                    )
                }

                // Signature Playtomic overlapping level pill under avatar
                Surface(
                    color = if (darkSurface) NeonCourtLime else DeepCourtNavy,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.5.dp, if (darkSurface) DeepCourtNavy else CrispWhite)
                ) {
                    Text(
                        text = "%.1f".format(player.skillLevel),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (darkSurface) DeepCourtNavy else NeonCourtLime,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (isCurrentUser) "You" else player.name.substringBefore(" "),
                style = MaterialTheme.typography.labelSmall,
                color = nameColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        } else {
            // Iconic Playtomic dashed "+ Available" spot
            val dashColor = if (darkSurface) NeonCourtLime.copy(alpha = 0.65f) else PadelCyan
            Box(
                modifier = Modifier
                    .height(54.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .let { mod ->
                            if (onEmptyClick != null) mod.clickable(onClick = onEmptyClick) else mod
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(44.dp)) {
                        drawCircle(
                            color = if (darkSurface) Color.White.copy(alpha = 0.06f) else PadelCyanSoft.copy(alpha = 0.45f)
                        )
                        drawCircle(
                            color = dashColor,
                            style = Stroke(
                                width = 1.6.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Available spot",
                        tint = dashColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "Available",
                style = MaterialTheme.typography.labelSmall,
                color = mutedColor,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Playtomic-style Open & Private Match Card featuring the iconic 2v2 Team Grid,
 * level range pill, club footer, 4-way split progress, and instant Join / Pay CTA.
 */
@Composable
fun MatchSummaryCard(
    match: CourtMatch,
    currentUserId: String,
    onCardClick: () -> Unit,
    onQuickActionClick: (() -> Unit)? = null,
    quickActionLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val isParticipant = currentUserId in match.participantUids
    val myPlayerSlot = match.players.firstOrNull { it.uid == currentUserId }
    val canQuickJoin = !isParticipant && match.openSpots > 0 && match.statusEnum == MatchStatus.UPCOMING
    val splitRatio = if (match.maxPlayers > 0) {
        match.paidCount.toFloat() / match.maxPlayers.toFloat()
    } else 0f

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("match_card_${match.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CrispWhite),
        border = BorderStroke(1.dp, BorderHairline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Playtomic Top Strip: Date/Time + Sport & Level Range
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${match.dateKey} · ${formatHourSlot(match.startHour.toInt())}",
                        style = MaterialTheme.typography.titleSmall,
                        color = DeepCourtNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${match.durationMinutes} min · ${if (match.matchTypeEnum == MatchType.OPEN) "Competitive Open" else "Private Court"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SportBadge(match.sportEnum)
                    SkillBadge("${"%.1f".format(match.minSkill)}–${"%.1f".format(match.maxSkill)}")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Iconic Playtomic 2 vs 2 Player Roster
            PlaytomicTeamCourtRoster(
                players = match.players,
                maxPlayers = match.maxPlayers.toInt(),
                currentUserId = currentUserId,
                onOpenSpotClick = if (canQuickJoin && onQuickActionClick != null) onQuickActionClick else onCardClick
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = BorderHairline)
            Spacer(modifier = Modifier.height(12.dp))

            // Playtomic Club Footer + Split Status + Price
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (match.matchTypeEnum == MatchType.OPEN) Icons.Default.Public else Icons.Default.Lock,
                            contentDescription = match.matchTypeEnum.displayName,
                            tint = if (match.matchTypeEnum == MatchType.OPEN) PadelCyan else InkSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = match.clubName,
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${match.courtName} · ${match.paidCount}/${match.maxPlayers} paid",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$${"%.0f".format(match.pricePerPlayer)}/player",
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepCourtNavy
                    )
                    if (isParticipant && myPlayerSlot != null) {
                        val paid = myPlayerSlot.paymentEnum == PaymentStatus.PAID
                        Text(
                            text = if (paid) "Paid ✓" else "Pay pending",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (paid) StatusPaidEmerald else StatusPendingAmber
                        )
                    } else if (match.openSpots > 0 && match.statusEnum == MatchStatus.UPCOMING) {
                        Text(
                            text = "${match.openSpots} open spot${if (match.openSpots == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PadelCyan
                        )
                    } else {
                        Text(
                            text = match.statusEnum.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { splitRatio.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = StatusPaidEmerald,
                trackColor = Color(0xFFE2E8F0)
            )

            if (onQuickActionClick != null && quickActionLabel != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onQuickActionClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("match_quick_action_${match.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isParticipant) DeepCourtNavy else NeonCourtLime,
                        contentColor = if (isParticipant) NeonCourtLime else DeepCourtNavy
                    )
                ) {
                    Text(
                        text = quickActionLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun ErrorBannerCard(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StatusBlockedSoft),
        border = BorderStroke(1.dp, StatusBlockedRose.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = "Error",
                tint = StatusBlockedRose
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = InkPrimary,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepCourtNavy,
                        contentColor = CrispWhite
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Retry", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CrispWhite),
        border = BorderStroke(1.dp, BorderHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(DeepCourtNavy),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SportsTennis,
                    contentDescription = title,
                    tint = NeonCourtLime,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCourtLime,
                        contentColor = DeepCourtNavy
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun ClubMiniBanner(
    imageKey: String,
    clubName: String,
    city: String,
    rating: Double,
    distanceKm: Double,
    minHourlyRate: Double? = null,
    modifier: Modifier = Modifier
) {
    var favorited by remember(clubName) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(144.dp)
            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
    ) {
        Image(
            painter = painterResource(id = clubBannerRes(imageKey)),
            contentDescription = clubName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeepCourtNavy.copy(alpha = 0.22f),
                            Color.Transparent,
                            DeepCourtNavy.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        // Top-left Playtomic Favorite Heart toggle
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .size(36.dp)
                .clip(CircleShape)
                .clickable { favorited = !favorited },
            color = DeepCourtNavy.copy(alpha = 0.72f),
            shape = CircleShape
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (favorited) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (favorited) "Remove favorite club" else "Favorite club",
                    tint = if (favorited) NeonCourtLime else CrispWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Top-right Rating + Starting Price pills
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (minHourlyRate != null && minHourlyRate > 0) {
                Surface(
                    color = NeonCourtLime,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "From $${minHourlyRate.toInt()}/hr",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepCourtNavy,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Surface(
                color = DeepCourtNavy.copy(alpha = 0.88f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "★ ${"%.1f".format(rating)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonCourtLime,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = clubName,
                style = MaterialTheme.typography.titleMedium,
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
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "$city · ${"%.1f".format(distanceKm)} km",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrispWhite.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PaymentStatusPill(status: PaymentStatus) {
    val paid = status == PaymentStatus.PAID
    Surface(
        color = if (paid) StatusPaidSoft else StatusPendingSoft,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (paid) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Paid",
                    tint = StatusPaidEmerald,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = status.displayName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = if (paid) StatusPaidEmerald else StatusPendingAmber
            )
        }
    }
}
