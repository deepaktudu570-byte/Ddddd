package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Fixture
import com.example.data.model.FixtureStatus
import com.example.ui.UiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyClubState
import com.example.ui.components.StatusTag
import com.example.ui.theme.DrawAmber
import com.example.ui.theme.MatchLiveRed
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VibrantPitch
import java.util.Calendar

@Composable
fun FixturesScreen(
    fixturesState: UiState<List<Fixture>>,
    isAdminUnlocked: Boolean,
    onSaveFixture: (Fixture, () -> Unit) -> Unit,
    onDeleteFixture: (String) -> Unit,
    onRemindFixture: (Fixture) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf("Schedule List", "Fixture Calendar")
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedDateFilter by remember { mutableStateOf<String?>(null) }
    var editingFixture by remember { mutableStateOf<Fixture?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Fixture?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (isAdminUnlocked) {
                FloatingActionButton(
                    onClick = {
                        editingFixture = null
                        showFormDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_fixture_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Fixture")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(title) }
                        )
                    }
                }

                when (fixturesState) {
                    is UiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        EmptyClubState(
                            title = "Could not load fixtures",
                            subtitle = fixturesState.message,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    is UiState.Success -> {
                        val fixtures = fixturesState.data
                        val displayed = if (selectedTab == 1 && selectedDateFilter != null) {
                            fixtures.filter { it.matchDate == selectedDateFilter }
                        } else {
                            fixtures
                        }

                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (selectedTab == 1) {
                                item {
                                    FixtureMonthCalendar(
                                        fixtures = fixtures,
                                        selectedDate = selectedDateFilter,
                                        onSelectDate = { date ->
                                            selectedDateFilter = if (selectedDateFilter == date) null else date
                                        }
                                    )
                                }
                            }

                            if (displayed.isEmpty()) {
                                item {
                                    EmptyClubState(
                                        title = if (selectedDateFilter != null) "No Fixtures on $selectedDateFilter" else "No Fixtures Scheduled",
                                        subtitle = "Upcoming match dates, venues, and tournament schedules appear here.",
                                        actionLabel = if (selectedDateFilter != null) {
                                            "Show All Dates"
                                        } else if (isAdminUnlocked) {
                                            "Create Fixture"
                                        } else null,
                                        onAction = if (selectedDateFilter != null) {
                                            { selectedDateFilter = null }
                                        } else if (isAdminUnlocked) {
                                            {
                                                editingFixture = null
                                                showFormDialog = true
                                            }
                                        } else null
                                    )
                                }
                            } else {
                                items(displayed, key = { it.id }) { fixture ->
                                    FixtureCard(
                                        fixture = fixture,
                                        isAdminUnlocked = isAdminUnlocked,
                                        onRemind = { onRemindFixture(fixture) },
                                        onEdit = {
                                            editingFixture = fixture
                                            showFormDialog = true
                                        },
                                        onDelete = { pendingDelete = fixture }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        FixtureFormDialog(
            initial = editingFixture,
            onSave = { f -> onSaveFixture(f) { showFormDialog = false } },
            onDismiss = { showFormDialog = false }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Fixture",
            message = "Remove fixture vs ${target.opponent} on ${target.matchDate}?",
            onConfirm = {
                onDeleteFixture(target.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun FixtureMonthCalendar(
    fixtures: List<Fixture>,
    selectedDate: String?,
    onSelectDate: (String) -> Unit
) {
    val initialCal = remember { Calendar.getInstance() }
    var currentYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var currentMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }

    val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val fixtureDates = remember(fixtures) { fixtures.map { it.matchDate }.toSet() }

    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, currentYear)
        set(Calendar.MONTH, currentMonth)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sun

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (currentMonth == 0) {
                        currentMonth = 11
                        currentYear -= 1
                    } else {
                        currentMonth -= 1
                    }
                }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Month")
                }
                Text(
                    text = "${monthNames[currentMonth]} $currentYear",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = {
                    if (currentMonth == 11) {
                        currentMonth = 0
                        currentYear += 1
                    } else {
                        currentMonth += 1
                    }
                }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Month")
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))

            val totalCells = firstDayOffset + daysInMonth
            val rows = (totalCells + 6) / 7
            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val dayNum = r * 7 + c - firstDayOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val dateStr = "%04d-%02d-%02d".format(currentYear, currentMonth + 1, dayNum)
                            val hasMatch = dateStr in fixtureDates
                            val isSelected = selectedDate == dateStr
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> VibrantPitch
                                            hasMatch -> MaterialTheme.colorScheme.primaryContainer
                                            else -> androidx.compose.ui.graphics.Color.Transparent
                                        }
                                    )
                                    .border(
                                        width = if (hasMatch && !isSelected) 1.dp else 0.dp,
                                        color = if (hasMatch && !isSelected) VibrantPitch else androidx.compose.ui.graphics.Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectDate(dateStr) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) PitchBlack else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (hasMatch || isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FixtureCard(
    fixture: Fixture,
    isAdminUnlocked: Boolean,
    onRemind: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (badgeBg, badgeFg) = when (fixture.status) {
        FixtureStatus.SCHEDULED.name -> VibrantPitch.copy(alpha = 0.22f) to VibrantPitch
        FixtureStatus.POSTPONED.name -> DrawAmber to PitchBlack
        FixtureStatus.CANCELLED.name -> MatchLiveRed to PureWhite
        else -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fixture_card_${fixture.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = fixture.tournament.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusTag(text = fixture.status, containerColor = badgeBg, contentColor = badgeFg)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "S.D.Y.C Uparsholi vs ${fixture.opponent}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Stadium,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${fixture.matchDate} • ${fixture.matchTime} • ${fixture.venue}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!fixture.notes.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = fixture.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onRemind) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Remind Me")
                }
                if (isAdminUnlocked) {
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_fixture_${fixture.id}")) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Fixture")
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_fixture_${fixture.id}")) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete Fixture",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FixtureFormDialog(
    initial: Fixture?,
    onSave: (Fixture) -> Unit,
    onDismiss: () -> Unit
) {
    var opponent by remember { mutableStateOf(initial?.opponent ?: "") }
    var matchDate by remember { mutableStateOf(initial?.matchDate ?: "2026-12-28") }
    var matchTime by remember { mutableStateOf(initial?.matchTime ?: "15:30") }
    var venue by remember { mutableStateOf(initial?.venue ?: "Uparsholi Stadium") }
    var tournament by remember { mutableStateOf(initial?.tournament ?: "District Invitational Cup") }
    var status by remember { mutableStateOf(initial?.status ?: FixtureStatus.SCHEDULED.name) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Fixture" else "Update Fixture") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = opponent,
                    onValueChange = { opponent = it },
                    label = { Text("Opponent Team *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = matchDate,
                        onValueChange = { matchDate = it },
                        label = { Text("Date (YYYY-MM-DD) *") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = matchTime,
                        onValueChange = { matchTime = it },
                        label = { Text("Time *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it },
                    label = { Text("Match Venue *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tournament,
                    onValueChange = { tournament = it },
                    label = { Text("Tournament Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Status", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FixtureStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st.name,
                            onClick = { status = st.name },
                            label = { Text(st.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Fixture(
                            id = initial?.id ?: "",
                            opponent = opponent.trim(),
                            matchDate = matchDate.trim(),
                            matchTime = matchTime.trim(),
                            venue = venue.trim(),
                            tournament = tournament.trim(),
                            status = status,
                            notes = notes.trim().takeIf { it.isNotEmpty() },
                            createdAt = initial?.createdAt
                        )
                    )
                },
                enabled = opponent.trim().isNotEmpty() &&
                    matchDate.trim().isNotEmpty() &&
                    matchTime.trim().isNotEmpty() &&
                    venue.trim().isNotEmpty() &&
                    tournament.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_fixture_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
