package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.ClubDesignConfig
import com.example.data.model.ClubInfo
import com.example.data.model.Fixture
import com.example.data.model.FixtureStatus
import com.example.data.model.Game
import com.example.data.model.GameStatus
import com.example.data.model.HomeLayoutStyle
import com.example.data.model.Member
import com.example.ui.ClubSyncStatus
import com.example.ui.MoneySummary
import com.example.ui.UiState
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.StatusTag
import com.example.ui.theme.ClubEmerald
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.DrawAmber
import com.example.ui.theme.LocalClubDesignConfig
import com.example.ui.theme.MatchLiveRed
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VibrantPitch
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HomeScreen(
    clubInfoState: UiState<ClubInfo>,
    membersState: UiState<List<Member>>,
    gamesState: UiState<List<Game>>,
    fixturesState: UiState<List<Fixture>>,
    moneySummary: MoneySummary,
    announcementsState: UiState<List<Announcement>>,
    syncStatus: ClubSyncStatus,
    onNavigateToMembers: () -> Unit,
    onNavigateToGames: () -> Unit,
    onNavigateToMoney: () -> Unit,
    onNavigateToFixtures: () -> Unit,
    onNavigateToAnnouncements: () -> Unit,
    onNavigateToGallery: () -> Unit,
    onRemindFixture: (Fixture) -> Unit,
    modifier: Modifier = Modifier
) {
    val design = LocalClubDesignConfig.current
    val clubInfo = (clubInfoState as? UiState.Success)?.data ?: ClubInfo()
    val members = (membersState as? UiState.Success)?.data ?: emptyList()
    val games = (gamesState as? UiState.Success)?.data ?: emptyList()
    val fixtures = (fixturesState as? UiState.Success)?.data ?: emptyList()
    val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()

    val upcomingFixture = fixtures.firstOrNull {
        it.status == FixtureStatus.SCHEDULED.name || it.status == FixtureStatus.POSTPONED.name
    }
    val liveOrRecentGames = games.sortedWith(
        compareBy<Game> { if (it.status == GameStatus.LIVE.name) 0 else 1 }
            .thenByDescending { it.matchDate }
    ).take(6)

    val currencyFmt = NumberFormat.getNumberInstance(Locale("en", "IN"))
    val borderWidth = design.cardBorderWidthDp.toInt().dp
    val layoutStyle = HomeLayoutStyle.fromRaw(design.homeLayoutStyle)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(if (layoutStyle == HomeLayoutStyle.COMPACT) 12.dp else 18.dp)
        ) {
            // 1. Official Club Stadium Hero Banner
            if (design.showHeroBanner) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(design.heroBannerHeightDp.toInt().dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_stadium_banner_1797511545509),
                            contentDescription = "S.D.Y.C Uparsholi Home Stadium",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            PitchBlack.copy(alpha = 0.45f),
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                            MaterialTheme.colorScheme.background
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ConnectionStatusPill(syncStatus = syncStatus)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.24f)
                                ) {
                                    Text(
                                        text = design.heroBadgeText.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_club_logo_1797511546368),
                                    contentDescription = "S.D.Y.C Uparsholi Club Crest",
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(MaterialTheme.shapes.medium),
                                    contentScale = ContentScale.Crop
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = clubInfo.clubName.ifBlank { "S.D.Y.C Uparsholi" }.uppercase(),
                                        style = MaterialTheme.typography.displayMedium,
                                        color = PureWhite,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = clubInfo.welcomeMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PureWhite.copy(alpha = 0.88f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Four Main Club Options (GRID, LIST, or COMPACT)
            if (design.showQuickCards) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = design.commandCenterTitle.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(10.dp))

                        if (layoutStyle == HomeLayoutStyle.LIST) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HomeOptionListRow(
                                    title = design.membersCardTitle,
                                    metric = "${members.size} Squad",
                                    subtitle = "Roster & contacts",
                                    icon = Icons.Filled.Groups,
                                    accent = MaterialTheme.colorScheme.primary,
                                    borderWidthDp = design.cardBorderWidthDp,
                                    testTag = "card_members",
                                    onClick = onNavigateToMembers
                                )
                                HomeOptionListRow(
                                    title = design.gamesCardTitle,
                                    metric = "${games.size} Matches",
                                    subtitle = "Scores & photos",
                                    icon = Icons.Filled.SportsSoccer,
                                    accent = PureWhite,
                                    borderWidthDp = design.cardBorderWidthDp,
                                    testTag = "card_games",
                                    onClick = onNavigateToGames
                                )
                                HomeOptionListRow(
                                    title = design.moneyCardTitle,
                                    metric = "₹${currencyFmt.format(moneySummary.netClubFund.toLong())}",
                                    subtitle = "Net club fund",
                                    icon = Icons.Filled.AccountBalanceWallet,
                                    accent = MaterialTheme.colorScheme.primary,
                                    borderWidthDp = design.cardBorderWidthDp,
                                    testTag = "card_money",
                                    onClick = onNavigateToMoney
                                )
                                HomeOptionListRow(
                                    title = design.fixturesCardTitle,
                                    metric = "${fixtures.count { it.status == FixtureStatus.SCHEDULED.name }} Upcoming",
                                    subtitle = "Schedule & calendar",
                                    icon = Icons.Filled.CalendarMonth,
                                    accent = MaterialTheme.colorScheme.tertiary,
                                    borderWidthDp = design.cardBorderWidthDp,
                                    testTag = "card_fixtures",
                                    onClick = onNavigateToFixtures
                                )
                            }
                        } else {
                            val pad = if (layoutStyle == HomeLayoutStyle.COMPACT) 12.dp else 16.dp
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HomeOptionCard(
                                    title = design.membersCardTitle,
                                    metric = "${members.size} Squad",
                                    subtitle = "Roster & contacts",
                                    icon = Icons.Filled.Groups,
                                    accent = MaterialTheme.colorScheme.primary,
                                    borderWidthDp = design.cardBorderWidthDp,
                                    innerPaddingDp = pad,
                                    testTag = "card_members",
                                    onClick = onNavigateToMembers,
                                    modifier = Modifier.weight(1f)
                                )
                                HomeOptionCard(
                                    title = design.gamesCardTitle,
                                    metric = "${games.size} Matches",
                                    subtitle = "Scores & photos",
                                    icon = Icons.Filled.SportsSoccer,
                                    accent = PureWhite,
                                    borderWidthDp = design.cardBorderWidthDp,
                                    innerPaddingDp = pad,
                                    testTag = "card_games",
                                    onClick = onNavigateToGames,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HomeOptionCard(
                                    title = design.moneyCardTitle,
                                    metric = "₹${currencyFmt.format(moneySummary.netClubFund.toLong())}",
                                    subtitle = "Net club fund",
                                    icon = Icons.Filled.AccountBalanceWallet,
                                    accent = MaterialTheme.colorScheme.primary,
                                    borderWidthDp = design.cardBorderWidthDp,
                                    innerPaddingDp = pad,
                                    testTag = "card_money",
                                    onClick = onNavigateToMoney,
                                    modifier = Modifier.weight(1f)
                                )
                                HomeOptionCard(
                                    title = design.fixturesCardTitle,
                                    metric = "${fixtures.count { it.status == FixtureStatus.SCHEDULED.name }} Upcoming",
                                    subtitle = "Schedule & calendar",
                                    icon = Icons.Filled.CalendarMonth,
                                    accent = MaterialTheme.colorScheme.tertiary,
                                    borderWidthDp = design.cardBorderWidthDp,
                                    innerPaddingDp = pad,
                                    testTag = "card_fixtures",
                                    onClick = onNavigateToFixtures,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Upcoming Match Spotlight
            if (design.showUpcomingMatch) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "NEXT UPCOMING MATCH",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(onClick = onNavigateToFixtures) {
                                Text("View Fixtures")
                            }
                        }
                        if (upcomingFixture != null) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToFixtures() },
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                border = if (design.cardBorderWidthDp > 0) {
                                    BorderStroke(borderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                } else null
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusTag(
                                            text = upcomingFixture.tournament.uppercase(),
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.primary
                                        )
                                        StatusTag(
                                            text = upcomingFixture.status,
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = "S.D.Y.C Uparsholi vs ${upcomingFixture.opponent}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Stadium,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${upcomingFixture.matchDate} • ${upcomingFixture.matchTime} • ${upcomingFixture.venue}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = { onRemindFixture(upcomingFixture) },
                                        modifier = Modifier.testTag("home_fixture_reminder_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.NotificationsActive,
                                            contentDescription = "Set Reminder",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Send Match Reminder")
                                    }
                                }
                            }
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = if (design.cardBorderWidthDp > 0) BorderStroke(borderWidth, MaterialTheme.colorScheme.outline) else null
                            ) {
                                Text(
                                    text = "No upcoming fixtures scheduled yet. Open All Fixtures to check the match calendar.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Recent Match Results
            if (design.showRecentResults) {
                item {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RECENT MATCH RESULTS",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(onClick = onNavigateToGames) {
                                Text("All Games")
                            }
                        }
                        if (liveOrRecentGames.isEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = if (design.cardBorderWidthDp > 0) BorderStroke(borderWidth, MaterialTheme.colorScheme.outline) else null
                            ) {
                                Text(
                                    text = "No match results recorded yet. Recent scores and match updates appear here automatically.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(liveOrRecentGames, key = { it.id }) { game ->
                                    RecentGameChipCard(game = game, borderWidthDp = design.cardBorderWidthDp, onClick = onNavigateToGames)
                                }
                            }
                        }
                    }
                }
            }

            // 5. Latest Club News & Announcements
            if (design.showAnnouncements) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CLUB NEWS & ANNOUNCEMENTS",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(onClick = onNavigateToAnnouncements) {
                                Text("View All")
                            }
                        }
                        if (announcements.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = if (design.cardBorderWidthDp > 0) BorderStroke(borderWidth, MaterialTheme.colorScheme.outline) else null
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Campaign,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "No club announcements posted yet. Notices from the Admin will sync here immediately.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                announcements.take(3).forEach { notice ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onNavigateToAnnouncements() },
                                        shape = MaterialTheme.shapes.medium,
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                        border = if (design.cardBorderWidthDp > 0) BorderStroke(borderWidth, MaterialTheme.colorScheme.outline) else null
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                StatusTag(
                                                    text = notice.category,
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                if (notice.pinned) {
                                                    Icon(
                                                        imageVector = Icons.Filled.PushPin,
                                                        contentDescription = "Pinned",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = notice.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = notice.body,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Quick Gallery Teaser Strip
            if (design.showGalleryStrip) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable { onNavigateToGallery() },
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = if (design.cardBorderWidthDp > 0) BorderStroke(borderWidth, MaterialTheme.colorScheme.outline) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_match_action_1797511546861),
                                contentDescription = "Club Photo Gallery",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(MaterialTheme.shapes.medium),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CLUB PHOTO GALLERY",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tournaments, match highlights, celebrations & team photos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = "Open Gallery",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeOptionCard(
    title: String,
    metric: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    borderWidthDp: Long,
    innerPaddingDp: androidx.compose.ui.unit.Dp,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = if (borderWidthDp > 0) BorderStroke(borderWidthDp.toInt().dp, MaterialTheme.colorScheme.outline) else null
    ) {
        Column(
            modifier = Modifier.padding(innerPaddingDp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = metric,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeOptionListRow(
    title: String,
    metric: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    borderWidthDp: Long,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = if (borderWidthDp > 0) BorderStroke(borderWidthDp.toInt().dp, MaterialTheme.colorScheme.outline) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = metric,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecentGameChipCard(game: Game, borderWidthDp: Long, onClick: () -> Unit) {
    val result = game.computedResultLabel()
    val badgeBg = when (result) {
        "LIVE" -> MatchLiveRed
        "WIN" -> MaterialTheme.colorScheme.primary
        "DRAW" -> MaterialTheme.colorScheme.tertiary
        "LOSS" -> MatchLiveRed.copy(alpha = 0.75f)
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val badgeFg = if (result == "WIN" || result == "DRAW") PitchBlack else PureWhite

    Card(
        modifier = Modifier
            .width(236.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = if (borderWidthDp > 0) BorderStroke(borderWidthDp.toInt().dp, MaterialTheme.colorScheme.outline) else null
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = game.matchDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusTag(text = result, containerColor = badgeBg, contentColor = badgeFg)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "SDYC ${game.homeScore} - ${game.awayScore} ${game.opponent}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${game.venue}${game.tournament?.let { " • $it" } ?: ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
