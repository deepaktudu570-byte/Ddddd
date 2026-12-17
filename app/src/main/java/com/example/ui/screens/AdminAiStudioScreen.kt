package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.AiDesignProposal
import com.example.data.model.ClubDesignConfig
import com.example.ui.AdminAiUiState
import com.example.ui.UiState
import com.example.ui.theme.MatchLiveRed
import java.io.InputStream

private enum class AiStudioMode(val label: String) {
    DESIGN_AND_MODEL("Design & App Model"),
    ADVISOR_CHAT("Club Advisor Chat")
}

@Composable
fun AdminAiStudioScreen(
    isAdminUnlocked: Boolean,
    clubDesignState: UiState<ClubDesignConfig>,
    aiUiState: AdminAiUiState,
    isBusy: Boolean,
    onRunDesignBuilder: (String, Bitmap?) -> Unit,
    onRunAdvisorChat: (String, Bitmap?) -> Unit,
    onApplyProposal: (AiDesignProposal) -> Unit,
    onResetDesign: () -> Unit,
    onClearAiState: () -> Unit,
    onNavigateToAdminLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isAdminUnlocked) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.widthIn(max = 460.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MatchLiveRed.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Locked",
                        tint = MatchLiveRed,
                        modifier = Modifier.size(44.dp)
                    )
                    Text("Admin-Only AI Studio", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Only the verified Club Admin can access AI to redesign the app or modify club models.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onNavigateToAdminLogin,
                        modifier = Modifier.testTag("ai_locked_admin_login_button")
                    ) {
                        Text("Go to Admin Login")
                    }
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val currentDesign = (clubDesignState as? UiState.Success)?.data ?: ClubDesignConfig()

    var mode by remember { mutableStateOf(AiStudioMode.DESIGN_AND_MODEL) }
    var promptText by remember { mutableStateOf("") }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedBitmap = decodeSampledBitmap(context.contentResolver.openInputStream(uri))
        }
    }

    val quickPrompts = remember(mode) {
        if (mode == AiStudioMode.DESIGN_AND_MODEL) {
            listOf(
                "Golden Championship Theme" to "Give the app a royal gold & obsidian championship dark theme with 24dp rounded cards, bold ATHLETIC typography, and hero badge 'CHAMPIONS 2026'.",
                "Neon Pitch Tactical Look" to "Switch to an electric emerald and tactical jet-black look with TECH_MONO typography, LIST layout on home, and compact 14dp corners.",
                "Daylight Minimalist" to "Design a clean bright white & forest green LIGHT theme with MODERN typography, subtle borders, and updated welcome tagline.",
                "Draft Match Notice" to "Draft a pinned MATCH announcement reminding players to arrive 45 minutes early with full green-and-white kit.",
                "Refresh About & Rules" to "Upgrade the About Club introduction, vision & mission, and club rules & regulations to sound like an elite community football institution."
            )
        } else {
            listOf(
                "Season Training Plan" to "Create a 4-week fitness and passing training schedule for our semi-pro local squad at S.D.Y.C Uparsholi.",
                "Money Collection Ideas" to "Suggest transparent monthly dues and sponsorship tiers to grow our net club fund cleanly.",
                "Tournament Strategy" to "What UI/UX improvements or matchday features should we highlight first for members?"
            )
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Banner
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "AI Studio",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Admin AI Design Studio", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Instruct AI to redesign themes, colors, layouts, club profiles, notices & fixtures — synced live to every member.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Current Live Design Snapshot + Quick Reset
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Live App Model & Theme", style = MaterialTheme.typography.titleMedium)
                            }
                            OutlinedButton(
                                onClick = onResetDesign,
                                enabled = !isBusy,
                                modifier = Modifier.testTag("ai_reset_design_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Reset Default", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reset Default")
                            }
                        }
                        ColorSwatchesRow(config = currentDesign)
                        Text(
                            text = "Layout: ${currentDesign.homeLayoutStyle} • Font: ${currentDesign.typographyStyle} • Radius: ${currentDesign.cardCornerRadiusDp}dp • Hero: ${currentDesign.heroBannerHeightDp}dp",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Mode Toggle + Prompt Composer
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AiStudioMode.entries.forEach { itemMode ->
                                FilterChip(
                                    selected = mode == itemMode,
                                    onClick = { mode = itemMode },
                                    label = { Text(itemMode.label) },
                                    modifier = Modifier.testTag("ai_mode_${itemMode.name}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickPrompts.forEach { (label, fullPrompt) ->
                                AssistChip(
                                    onClick = { promptText = fullPrompt },
                                    label = { Text(label) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            label = {
                                Text(
                                    if (mode == AiStudioMode.DESIGN_AND_MODEL) {
                                        "Describe app design, layout, or club model changes..."
                                    } else {
                                        "Ask AI anything about club management or football..."
                                    }
                                )
                            },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_prompt_input")
                        )

                        if (selectedBitmap != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    bitmap = selectedBitmap!!.asImageBitmap(),
                                    contentDescription = "Attached Reference Photo",
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Text(
                                    "Reference photo attached for AI analysis",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { selectedBitmap = null }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove Photo")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    imagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("ai_attach_image_button")
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Attach Photo", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ref Photo")
                            }

                            Button(
                                onClick = {
                                    if (mode == AiStudioMode.DESIGN_AND_MODEL) {
                                        onRunDesignBuilder(promptText, selectedBitmap)
                                    } else {
                                        onRunAdvisorChat(promptText, selectedBitmap)
                                    }
                                },
                                enabled = promptText.isNotBlank() && aiUiState !is AdminAiUiState.Working && !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_generate_button")
                            ) {
                                Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (mode == AiStudioMode.DESIGN_AND_MODEL) "Generate & Preview" else "Ask AI")
                            }
                        }
                    }
                }
            }

            // Active AI Output / Proposal / Stream / Error
            item {
                when (val state = aiUiState) {
                    AdminAiUiState.Idle -> Unit

                    is AdminAiUiState.Working -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                    Text(state.statusText, style = MaterialTheme.typography.titleMedium)
                                }
                                if (state.streamedText.isNotBlank()) {
                                    Text(
                                        text = state.streamedText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    is AdminAiUiState.ProposalReady -> {
                        AiProposalPreviewCard(
                            proposal = state.proposal,
                            isBusy = isBusy,
                            onApply = { onApplyProposal(state.proposal) },
                            onDiscard = onClearAiState
                        )
                    }

                    is AdminAiUiState.ChatReply -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("AI Advisor Response", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    IconButton(onClick = onClearAiState) {
                                        Icon(Icons.Filled.Close, contentDescription = "Close")
                                    }
                                }
                                Text(
                                    text = state.answerText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    is AdminAiUiState.Error -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, MatchLiveRed)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MatchLiveRed,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onClearAiState) {
                                    Icon(Icons.Filled.Close, contentDescription = "Dismiss")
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
private fun AiProposalPreviewCard(
    proposal: AiDesignProposal,
    isBusy: Boolean,
    onApply: () -> Unit,
    onDiscard: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("AI Proposal Ready to Apply", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            Text(
                text = proposal.assistantSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            proposal.updatedDesign?.let { d ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Theme & Layout Patch", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        ColorSwatchesRow(config = d)
                        Text(
                            text = "Style: ${d.typographyStyle} • Home: ${d.homeLayoutStyle} • Corners: ${d.cardCornerRadiusDp}dp • Badge: \"${d.heroBadgeText}\"",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            proposal.updatedClubInfo?.let { info ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Club Profile & About Update", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text("Name: ${info.clubName}", style = MaterialTheme.typography.bodySmall)
                        Text("Welcome: ${info.welcomeMessage}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            proposal.draftAnnouncement?.let { notice ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("New Announcement (${notice.category})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(notice.title, style = MaterialTheme.typography.titleSmall)
                        Text(notice.body, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            proposal.draftFixture?.let { fixture ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("New Fixture", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "vs ${fixture.opponent} • ${fixture.matchDate} ${fixture.matchTime} @ ${fixture.venue} (${fixture.tournament})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            proposal.draftGame?.let { game ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("New Game Record (${game.status})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "SDYC ${game.homeScore} - ${game.awayScore} ${game.opponent} • ${game.matchDate} @ ${game.venue}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDiscard,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Discard")
                }
                Button(
                    onClick = onApply,
                    enabled = !isBusy && proposal.hasAnyChanges(),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("ai_apply_proposal_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Apply Live to App")
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchesRow(config: ClubDesignConfig) {
    val swatches = listOf(
        "Primary" to config.primaryColorHex,
        "Secondary" to config.secondaryColorHex,
        "Accent" to config.accentColorHex,
        "Dark Bg" to config.darkBackgroundHex,
        "Surface" to config.darkSurfaceHex
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        swatches.forEach { (label, hex) ->
            val parsed = remember(hex) {
                try {
                    Color(android.graphics.Color.parseColor(hex))
                } catch (_: Exception) {
                    Color.Gray
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(parsed)
                )
                Text(label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private fun decodeSampledBitmap(stream: InputStream?): Bitmap? {
    if (stream == null) return null
    return try {
        stream.use { input ->
            val bytes = input.readBytes()
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            var sampleSize = 1
            while (opts.outWidth / sampleSize > 1024 || opts.outHeight / sampleSize > 1024) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
        }
    } catch (_: Exception) {
        null
    }
}
