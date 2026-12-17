package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ClubInfo
import com.example.ui.UiState
import com.example.ui.theme.ClubEmerald
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VibrantPitch

private fun openUrlSafe(context: Context, rawUrl: String, onError: (String) -> Unit) {
    val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://") ||
        rawUrl.startsWith("tel:") || rawUrl.startsWith("mailto:") || rawUrl.startsWith("geo:")
    ) {
        rawUrl
    } else {
        "https://$rawUrl"
    }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
    } catch (_: Exception) {
        onError("No application available to open link.")
    }
}

@Composable
fun ContactUsScreen(
    clubInfoState: UiState<ClubInfo>,
    isAdminUnlocked: Boolean,
    onSaveClubInfo: (ClubInfo, () -> Unit) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val info = (clubInfoState as? UiState.Success)?.data ?: ClubInfo()
    var showEditDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (isAdminUnlocked) {
                FloatingActionButton(
                    onClick = { showEditDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("edit_contact_fab")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit Contact Details")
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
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
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_club_logo_1797511546368),
                                contentDescription = "Club Crest",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column {
                                Text(info.clubName, style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "Official Club Contact Desk",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                item {
                    InfoSectionCard(
                        icon = Icons.Filled.Person,
                        title = "Contact Person",
                        body = info.contactPerson.ifBlank { "Club Secretary — S.D.Y.C Uparsholi" }
                    )
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Direct Channels", style = MaterialTheme.typography.titleMedium)

                            if (info.mobileNumber.isNotBlank()) {
                                Button(
                                    onClick = { openUrlSafe(context, "tel:${info.mobileNumber}", onMessage) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("call_club_button")
                                ) {
                                    Icon(Icons.Filled.Call, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Call ${info.mobileNumber}")
                                }
                            } else {
                                Text(
                                    "Mobile number not set yet (Admin can add in Contact Edit).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val waSource = info.whatsappNumber.ifBlank { info.mobileNumber }
                            val waDigits = waSource.filter { it.isDigit() }
                            if (waDigits.isNotEmpty()) {
                                Button(
                                    onClick = { openUrlSafe(context, "https://wa.me/$waDigits", onMessage) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ClubEmerald,
                                        contentColor = PureWhite
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("whatsapp_club_button")
                                ) {
                                    Icon(Icons.Filled.Chat, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Contact on WhatsApp")
                                }
                            }

                            if (info.email.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { openUrlSafe(context, "mailto:${info.email}", onMessage) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("email_club_button")
                                ) {
                                    Icon(Icons.Filled.Email, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(info.email)
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = VibrantPitch)
                                Spacer(Modifier.width(8.dp))
                                Text("Club Ground & Location", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = info.locationName.ifBlank { "Uparsholi Football Ground" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (info.mapsUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { openUrlSafe(context, info.mapsUrl, onMessage) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Map, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Open in Google Maps")
                                }
                            }
                        }
                    }
                }

                if (info.facebookUrl.isNotBlank() || info.instagramUrl.isNotBlank() || info.youtubeUrl.isNotBlank()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Public, contentDescription = null, tint = VibrantPitch)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Social Media Links", style = MaterialTheme.typography.titleMedium)
                                }
                                if (info.facebookUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { openUrlSafe(context, info.facebookUrl, onMessage) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Facebook Page") }
                                }
                                if (info.instagramUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { openUrlSafe(context, info.instagramUrl, onMessage) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Instagram Profile") }
                                }
                                if (info.youtubeUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { openUrlSafe(context, info.youtubeUrl, onMessage) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("YouTube Channel") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditContactDialog(
            initial = info,
            onSave = { updated -> onSaveClubInfo(updated) { showEditDialog = false } },
            onDismiss = { showEditDialog = false }
        )
    }
}

@Composable
fun AboutClubScreen(
    clubInfoState: UiState<ClubInfo>,
    isAdminUnlocked: Boolean,
    onSaveClubInfo: (ClubInfo, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val info = (clubInfoState as? UiState.Success)?.data ?: ClubInfo()
    var showEditDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (isAdminUnlocked) {
                FloatingActionButton(
                    onClick = { showEditDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("edit_about_fab")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit About Club")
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_club_logo_1797511546368),
                                contentDescription = "S.D.Y.C Uparsholi Crest",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column {
                                Text(info.clubName, style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "Heritage, Pride & Football Excellence",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                item {
                    InfoSectionCard(Icons.Filled.Info, "Club Introduction", info.introduction)
                }
                item {
                    InfoSectionCard(Icons.Filled.HistoryEdu, "Club History", info.history)
                }
                item {
                    InfoSectionCard(Icons.Filled.EmojiEvents, "Club Achievements", info.achievements)
                }
                item {
                    InfoSectionCard(Icons.Filled.SportsSoccer, "Tournament Participation", info.tournaments)
                }
                item {
                    InfoSectionCard(Icons.Filled.MilitaryTech, "Awards & Trophies", info.awards)
                }
            }
        }
    }

    if (showEditDialog) {
        EditAboutDialog(
            initial = info,
            onSave = { updated -> onSaveClubInfo(updated) { showEditDialog = false } },
            onDismiss = { showEditDialog = false }
        )
    }
}

@Composable
fun MoreInfoScreen(
    clubInfoState: UiState<ClubInfo>,
    isAdminUnlocked: Boolean,
    onSaveClubInfo: (ClubInfo, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val info = (clubInfoState as? UiState.Success)?.data ?: ClubInfo()
    var showEditDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (isAdminUnlocked) {
                FloatingActionButton(
                    onClick = { showEditDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("edit_more_info_fab")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit Club Rules & Vision")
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    InfoSectionCard(
                        icon = Icons.Filled.Flag,
                        title = "Vision & Mission",
                        body = info.visionAndMission
                    )
                }
                item {
                    InfoSectionCard(
                        icon = Icons.Filled.Gavel,
                        title = "Club Rules & Regulations",
                        body = info.rulesAndRegulations
                    )
                }
                item {
                    InfoSectionCard(
                        icon = Icons.Filled.Info,
                        title = "Home Welcome Banner Message",
                        body = info.welcomeMessage
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        EditMoreInfoDialog(
            initial = info,
            onSave = { updated -> onSaveClubInfo(updated) { showEditDialog = false } },
            onDismiss = { showEditDialog = false }
        )
    }
}

@Composable
private fun InfoSectionCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = VibrantPitch, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = body.ifBlank { "No details added yet." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditContactDialog(
    initial: ClubInfo,
    onSave: (ClubInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var clubName by remember { mutableStateOf(initial.clubName) }
    var contactPerson by remember { mutableStateOf(initial.contactPerson) }
    var mobile by remember { mutableStateOf(initial.mobileNumber) }
    var whatsapp by remember { mutableStateOf(initial.whatsappNumber) }
    var email by remember { mutableStateOf(initial.email) }
    var location by remember { mutableStateOf(initial.locationName) }
    var mapsUrl by remember { mutableStateOf(initial.mapsUrl) }
    var facebook by remember { mutableStateOf(initial.facebookUrl) }
    var instagram by remember { mutableStateOf(initial.instagramUrl) }
    var youtube by remember { mutableStateOf(initial.youtubeUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Contact Details") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(clubName, { clubName = it }, label = { Text("Club Name") }, singleLine = true)
                OutlinedTextField(contactPerson, { contactPerson = it }, label = { Text("Contact Person") }, singleLine = true)
                OutlinedTextField(mobile, { mobile = it }, label = { Text("Mobile Number") }, singleLine = true)
                OutlinedTextField(whatsapp, { whatsapp = it }, label = { Text("WhatsApp Number") }, singleLine = true)
                OutlinedTextField(email, { email = it }, label = { Text("Email Address") }, singleLine = true)
                OutlinedTextField(location, { location = it }, label = { Text("Ground / Location Name") }, singleLine = true)
                OutlinedTextField(mapsUrl, { mapsUrl = it }, label = { Text("Google Maps URL") }, singleLine = true)
                OutlinedTextField(facebook, { facebook = it }, label = { Text("Facebook URL") }, singleLine = true)
                OutlinedTextField(instagram, { instagram = it }, label = { Text("Instagram URL") }, singleLine = true)
                OutlinedTextField(youtube, { youtube = it }, label = { Text("YouTube URL") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        clubName = clubName,
                        contactPerson = contactPerson,
                        mobileNumber = mobile,
                        whatsappNumber = whatsapp,
                        email = email,
                        locationName = location,
                        mapsUrl = mapsUrl,
                        facebookUrl = facebook,
                        instagramUrl = instagram,
                        youtubeUrl = youtube
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditAboutDialog(
    initial: ClubInfo,
    onSave: (ClubInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var introduction by remember { mutableStateOf(initial.introduction) }
    var history by remember { mutableStateOf(initial.history) }
    var achievements by remember { mutableStateOf(initial.achievements) }
    var tournaments by remember { mutableStateOf(initial.tournaments) }
    var awards by remember { mutableStateOf(initial.awards) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit About Our Club") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(introduction, { introduction = it }, label = { Text("Club Introduction") }, minLines = 2, maxLines = 4)
                OutlinedTextField(history, { history = it }, label = { Text("Club History") }, minLines = 2, maxLines = 5)
                OutlinedTextField(achievements, { achievements = it }, label = { Text("Achievements") }, minLines = 2, maxLines = 4)
                OutlinedTextField(tournaments, { tournaments = it }, label = { Text("Tournaments") }, minLines = 2, maxLines = 4)
                OutlinedTextField(awards, { awards = it }, label = { Text("Awards & Trophies") }, minLines = 2, maxLines = 4)
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        introduction = introduction,
                        history = history,
                        achievements = achievements,
                        tournaments = tournaments,
                        awards = awards
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditMoreInfoDialog(
    initial: ClubInfo,
    onSave: (ClubInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var vision by remember { mutableStateOf(initial.visionAndMission) }
    var rules by remember { mutableStateOf(initial.rulesAndRegulations) }
    var welcome by remember { mutableStateOf(initial.welcomeMessage) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Rules & Vision") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(vision, { vision = it }, label = { Text("Vision & Mission") }, minLines = 3, maxLines = 5)
                OutlinedTextField(rules, { rules = it }, label = { Text("Club Rules & Regulations") }, minLines = 3, maxLines = 6)
                OutlinedTextField(welcome, { welcome = it }, label = { Text("Home Welcome Message") }, minLines = 2, maxLines = 3)
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        visionAndMission = vision,
                        rulesAndRegulations = rules,
                        welcomeMessage = welcome
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
