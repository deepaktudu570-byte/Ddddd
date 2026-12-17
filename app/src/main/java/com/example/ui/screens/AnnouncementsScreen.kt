package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.ui.UiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyClubState
import com.example.ui.components.StatusTag

@Composable
fun AnnouncementsScreen(
    announcementsState: UiState<List<Announcement>>,
    isAdminUnlocked: Boolean,
    onSaveAnnouncement: (Announcement, () -> Unit) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = listOf("All") + AnnouncementCategory.entries.map { it.name }
    var selectedCategory by remember { mutableStateOf("All") }
    var editingAnnouncement by remember { mutableStateOf<Announcement?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Announcement?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (isAdminUnlocked) {
                FloatingActionButton(
                    onClick = {
                        editingAnnouncement = null
                        showFormDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_announcement_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Post Announcement")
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                when (announcementsState) {
                    is UiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        EmptyClubState(
                            title = "Could not load announcements",
                            subtitle = announcementsState.message
                        )
                    }
                    is UiState.Success -> {
                        val filtered = announcementsState.data.filter {
                            selectedCategory == "All" || it.category.equals(selectedCategory, ignoreCase = true)
                        }
                        if (filtered.isEmpty()) {
                            EmptyClubState(
                                title = "No Announcements Yet",
                                subtitle = "Important club notices, match updates, and club documents posted by Admin appear here.",
                                actionLabel = if (isAdminUnlocked) "Post Notice" else null,
                                onAction = if (isAdminUnlocked) {
                                    {
                                        editingAnnouncement = null
                                        showFormDialog = true
                                    }
                                } else null
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filtered, key = { it.id }) { notice ->
                                    AnnouncementCard(
                                        notice = notice,
                                        isAdminUnlocked = isAdminUnlocked,
                                        onEdit = {
                                            editingAnnouncement = notice
                                            showFormDialog = true
                                        },
                                        onDelete = { pendingDelete = notice }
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
        AnnouncementFormDialog(
            initial = editingAnnouncement,
            onSave = { a -> onSaveAnnouncement(a) { showFormDialog = false } },
            onDismiss = { showFormDialog = false }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Announcement",
            message = "Delete notice '${target.title}'?",
            onConfirm = {
                onDeleteAnnouncement(target.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun AnnouncementCard(
    notice: Announcement,
    isAdminUnlocked: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("announcement_card_${notice.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(
            width = 1.dp,
            color = if (notice.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                if (isAdminUnlocked) {
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_announcement_${notice.id}")) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Announcement")
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_announcement_${notice.id}")) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete Announcement",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = notice.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = notice.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!notice.attachmentName.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = notice.attachmentName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (!notice.attachmentText.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = notice.attachmentText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementFormDialog(
    initial: Announcement?,
    onSave: (Announcement) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var body by remember { mutableStateOf(initial?.body ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: AnnouncementCategory.NOTICE.name) }
    var pinned by remember { mutableStateOf(initial?.pinned ?: false) }
    var attachmentName by remember { mutableStateOf(initial?.attachmentName ?: "") }
    var attachmentText by remember { mutableStateOf(initial?.attachmentText ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Post Announcement" else "Edit Announcement") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnnouncementCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat.name,
                            onClick = { category = cat.name },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Announcement Message *") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pin to top of feed", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
                OutlinedTextField(
                    value = attachmentName,
                    onValueChange = { attachmentName = it },
                    label = { Text("Document / Circular Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = attachmentText,
                    onValueChange = { attachmentText = it },
                    label = { Text("Document Notes / Link (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Announcement(
                            id = initial?.id ?: "",
                            title = title.trim(),
                            body = body.trim(),
                            category = category,
                            pinned = pinned,
                            attachmentName = attachmentName.trim().takeIf { it.isNotEmpty() },
                            attachmentText = attachmentText.trim().takeIf { it.isNotEmpty() },
                            createdAt = initial?.createdAt
                        )
                    )
                },
                enabled = title.trim().isNotEmpty() && body.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_announcement_button")
            ) {
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
