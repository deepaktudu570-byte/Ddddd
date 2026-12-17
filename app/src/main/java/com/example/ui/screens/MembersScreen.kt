package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.Member
import com.example.data.model.MemberPosition
import com.example.ui.UiState
import com.example.ui.components.ClubPhotoImage
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyClubState
import com.example.ui.components.StatusTag
import com.example.ui.theme.VibrantPitch
import com.example.util.ImageCodec
import kotlinx.coroutines.launch

@Composable
fun MembersScreen(
    membersState: UiState<List<Member>>,
    isAdminUnlocked: Boolean,
    onSaveMember: (Member, () -> Unit) -> Unit,
    onDeleteMember: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedPosition by remember { mutableStateOf<String>("All") }
    var editingMember by remember { mutableStateOf<Member?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Member?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (isAdminUnlocked) {
                FloatingActionButton(
                    onClick = {
                        editingMember = null
                        showFormDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_member_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Member")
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
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("member_search_input"),
                    placeholder = { Text("Search members by name, jersey # or role") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
                Spacer(Modifier.height(10.dp))

                val positions = listOf("All") + MemberPosition.entries.map { it.label }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    positions.forEach { pos ->
                        FilterChip(
                            selected = selectedPosition == pos,
                            onClick = { selectedPosition = pos },
                            label = { Text(pos) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                when (membersState) {
                    is UiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        EmptyClubState(
                            title = "Could not load squad",
                            subtitle = membersState.message
                        )
                    }
                    is UiState.Success -> {
                        val filtered = membersState.data.filter { member ->
                            val matchesPos = selectedPosition == "All" ||
                                member.position.equals(selectedPosition, ignoreCase = true)
                            val q = searchQuery.trim()
                            val matchesQuery = q.isEmpty() ||
                                member.name.contains(q, ignoreCase = true) ||
                                member.jerseyNumber.toString().contains(q) ||
                                (member.roleNote?.contains(q, ignoreCase = true) == true)
                            matchesPos && matchesQuery
                        }

                        if (filtered.isEmpty()) {
                            EmptyClubState(
                                title = if (membersState.data.isEmpty()) "No Squad Members Yet" else "No Matching Members",
                                subtitle = if (membersState.data.isEmpty()) {
                                    "Club squad members added by the Admin will sync here for everyone."
                                } else {
                                    "Try clearing your search or position filter."
                                },
                                actionLabel = if (isAdminUnlocked && membersState.data.isEmpty()) "Add First Member" else null,
                                onAction = if (isAdminUnlocked) {
                                    {
                                        editingMember = null
                                        showFormDialog = true
                                    }
                                } else null
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filtered, key = { it.id }) { member ->
                                    MemberCard(
                                        member = member,
                                        isAdminUnlocked = isAdminUnlocked,
                                        onCall = {
                                            if (member.phone.isNotBlank()) {
                                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${member.phone}"))
                                                context.startActivity(intent)
                                            }
                                        },
                                        onEdit = {
                                            editingMember = member
                                            showFormDialog = true
                                        },
                                        onDelete = { pendingDelete = member }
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
        MemberFormDialog(
            initial = editingMember,
            onSave = { member ->
                onSaveMember(member) { showFormDialog = false }
            },
            onDismiss = { showFormDialog = false }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Remove Member",
            message = "Remove ${target.name} (#${target.jerseyNumber}) from S.D.Y.C Uparsholi squad?",
            onConfirm = {
                onDeleteMember(target.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun MemberCard(
    member: Member,
    isAdminUnlocked: Boolean,
    onCall: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("member_card_${member.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box {
                ClubPhotoImage(
                    photoBase64 = member.photoBase64,
                    photoUrl = member.photoUrl,
                    contentDescription = "${member.name} portrait",
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                )
                Surface(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    shape = CircleShape,
                    color = VibrantPitch
                ) {
                    Text(
                        text = "#${member.jerseyNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = member.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!member.roleNote.isNullOrBlank()) {
                        StatusTag(
                            text = member.roleNote,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${member.position}${if (!member.active) " • Inactive" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (member.phone.isNotBlank()) {
                    Text(
                        text = member.phone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!member.email.isNullOrBlank()) {
                    Text(
                        text = member.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (member.phone.isNotBlank()) {
                    IconButton(onClick = onCall) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Call ${member.name}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (isAdminUnlocked) {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_member_${member.id}")) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit Member")
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_member_${member.id}")) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Delete Member",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberFormDialog(
    initial: Member?,
    onSave: (Member) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var jerseyText by remember { mutableStateOf((initial?.jerseyNumber ?: 10L).toString()) }
    var position by remember { mutableStateOf(initial?.position ?: MemberPosition.Midfielder.label) }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var roleNote by remember { mutableStateOf(initial?.roleNote ?: "") }
    var photoBase64 by remember { mutableStateOf(initial?.photoBase64) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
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
        title = {
            Text(
                text = if (initial == null) "Add Squad Member" else "Edit Member",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ClubPhotoImage(
                        photoBase64 = photoBase64,
                        photoUrl = initial?.photoUrl,
                        contentDescription = "Member preview",
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                    )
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
                        Text(if (isCompressing) "Processing..." else "Pick Photo")
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = jerseyText,
                        onValueChange = { jerseyText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Jersey #") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = roleNote,
                        onValueChange = { roleNote = it },
                        label = { Text("Badge (e.g. Captain)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                }

                Text("Position", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MemberPosition.entries.forEach { pos ->
                        FilterChip(
                            selected = position == pos.label,
                            onClick = { position = pos.label },
                            label = { Text(pos.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active Squad Member", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val jersey = jerseyText.toLongOrNull()?.coerceIn(0L, 99L) ?: 0L
                    onSave(
                        Member(
                            id = initial?.id ?: "",
                            name = name.trim(),
                            jerseyNumber = jersey,
                            position = position,
                            phone = phone.trim(),
                            email = email.trim().takeIf { it.isNotEmpty() },
                            roleNote = roleNote.trim().takeIf { it.isNotEmpty() },
                            photoBase64 = photoBase64,
                            photoUrl = initial?.photoUrl,
                            joinedDate = initial?.joinedDate,
                            active = active,
                            createdAt = initial?.createdAt
                        )
                    )
                },
                enabled = name.trim().isNotEmpty() && !isCompressing,
                modifier = Modifier.testTag("save_member_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
