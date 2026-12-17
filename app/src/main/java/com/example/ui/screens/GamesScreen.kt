package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Game
import com.example.data.model.GameStatus
import com.example.ui.UiState
import com.example.ui.components.ClubPhotoImage
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyClubState
import com.example.ui.components.StatusTag
import com.example.ui.theme.DrawAmber
import com.example.ui.theme.MatchLiveRed
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VibrantPitch
import com.example.util.ImageCodec
import kotlinx.coroutines.launch

@Composable
fun GamesScreen(
    gamesState: UiState<List<Game>>,
    isAdminUnlocked: Boolean,
    onSaveGame: (Game, () -> Unit) -> Unit,
    onDeleteGame: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf("All", "Live", "Upcoming", "Completed")
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingGame by remember { mutableStateOf<Game?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Game?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (isAdminUnlocked) {
                FloatingActionButton(
                    onClick = {
                        editingGame = null
                        showFormDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_game_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Match")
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
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title) }
                        )
                    }
                }

                when (gamesState) {
                    is UiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        EmptyClubState(
                            title = "Could not load matches",
                            subtitle = gamesState.message,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    is UiState.Success -> {
                        val filtered = gamesState.data.filter { game ->
                            when (selectedTab) {
                                1 -> game.status == GameStatus.LIVE.name
                                2 -> game.status == GameStatus.UPCOMING.name
                                3 -> game.status == GameStatus.COMPLETED.name
                                else -> true
                            }
                        }

                        if (filtered.isEmpty()) {
                            EmptyClubState(
                                title = "No ${tabs[selectedTab]} Games",
                                subtitle = "Match history, live scores, and match photos published by Admin appear here.",
                                actionLabel = if (isAdminUnlocked) "Add Match Record" else null,
                                onAction = if (isAdminUnlocked) {
                                    {
                                        editingGame = null
                                        showFormDialog = true
                                    }
                                } else null,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filtered, key = { it.id }) { game ->
                                    GameMatchCard(
                                        game = game,
                                        isAdminUnlocked = isAdminUnlocked,
                                        onEdit = {
                                            editingGame = game
                                            showFormDialog = true
                                        },
                                        onDelete = { pendingDelete = game }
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
        GameFormDialog(
            initial = editingGame,
            onSave = { game -> onSaveGame(game) { showFormDialog = false } },
            onDismiss = { showFormDialog = false }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Match Record",
            message = "Delete match vs ${target.opponent} (${target.matchDate})?",
            onConfirm = {
                onDeleteGame(target.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun GameMatchCard(
    game: Game,
    isAdminUnlocked: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val result = game.computedResultLabel()
    val badgeBg = when (result) {
        "LIVE" -> MatchLiveRed
        "WIN" -> VibrantPitch
        "DRAW" -> DrawAmber
        "LOSS" -> MatchLiveRed.copy(alpha = 0.8f)
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val badgeFg = if (result == "WIN" || result == "DRAW") PitchBlack else PureWhite

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_card_${game.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            if (!game.photoBase64.isNullOrBlank()) {
                ClubPhotoImage(
                    photoBase64 = game.photoBase64,
                    photoUrl = null,
                    contentDescription = "Match photo vs ${game.opponent}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                )
            }
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = listOfNotNull(game.tournament?.takeIf { it.isNotBlank() }, game.matchDate).joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatusTag(text = result, containerColor = badgeBg, contentColor = badgeFg)
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "S.D.Y.C Uparsholi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (game.status == GameStatus.UPCOMING.name) "VS" else "${game.homeScore}  :  ${game.awayScore}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    Text(
                        text = game.opponent,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))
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
                        text = "${game.venue}${game.matchTime?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!game.scorers.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Goalscorers: ${game.scorers}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (!game.notes.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = game.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isAdminUnlocked) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_game_${game.id}")) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Match")
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_game_${game.id}")) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete Match",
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
private fun GameFormDialog(
    initial: Game?,
    onSave: (Game) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var opponent by remember { mutableStateOf(initial?.opponent ?: "") }
    var matchDate by remember { mutableStateOf(initial?.matchDate ?: "2026-12-20") }
    var matchTime by remember { mutableStateOf(initial?.matchTime ?: "16:00") }
    var venue by remember { mutableStateOf(initial?.venue ?: "Uparsholi Ground") }
    var tournament by remember { mutableStateOf(initial?.tournament ?: "") }
    var status by remember { mutableStateOf(initial?.status ?: GameStatus.COMPLETED.name) }
    var homeScoreText by remember { mutableStateOf((initial?.homeScore ?: 0L).toString()) }
    var awayScoreText by remember { mutableStateOf((initial?.awayScore ?: 0L).toString()) }
    var scorers by remember { mutableStateOf(initial?.scorers ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var photoBase64 by remember { mutableStateOf(initial?.photoBase64) }
    var isCompressing by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isCompressing = true
                ImageCodec.compressUriToBase64(context, uri).onSuccess { encoded ->
                    photoBase64 = encoded
                }
                isCompressing = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Match Record" else "Update Match") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!photoBase64.isNullOrBlank()) {
                    ClubPhotoImage(
                        photoBase64 = photoBase64,
                        photoUrl = null,
                        contentDescription = "Selected match photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isCompressing
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isCompressing) "Processing..." else "Upload Match Photo")
                }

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
                        label = { Text("Time") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it },
                    label = { Text("Venue *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = tournament,
                    onValueChange = { tournament = it },
                    label = { Text("Tournament") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Match Status", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st.name,
                            onClick = { status = st.name },
                            label = { Text(st.label) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = homeScoreText,
                        onValueChange = { homeScoreText = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("S.D.Y.C Score") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = awayScoreText,
                        onValueChange = { awayScoreText = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Opponent Score") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = scorers,
                    onValueChange = { scorers = it },
                    label = { Text("Goalscorers (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Match Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Game(
                            id = initial?.id ?: "",
                            opponent = opponent.trim(),
                            matchDate = matchDate.trim(),
                            matchTime = matchTime.trim().takeIf { it.isNotEmpty() },
                            venue = venue.trim(),
                            tournament = tournament.trim().takeIf { it.isNotEmpty() },
                            status = status,
                            homeScore = homeScoreText.toLongOrNull()?.coerceIn(0L, 99L) ?: 0L,
                            awayScore = awayScoreText.toLongOrNull()?.coerceIn(0L, 99L) ?: 0L,
                            scorers = scorers.trim().takeIf { it.isNotEmpty() },
                            notes = notes.trim().takeIf { it.isNotEmpty() },
                            photoBase64 = photoBase64,
                            createdAt = initial?.createdAt
                        )
                    )
                },
                enabled = opponent.trim().isNotEmpty() && matchDate.trim().isNotEmpty() && venue.trim().isNotEmpty() && !isCompressing,
                modifier = Modifier.testTag("save_game_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
