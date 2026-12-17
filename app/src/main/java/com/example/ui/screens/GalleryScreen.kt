package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.GalleryAlbum
import com.example.data.model.GalleryPhoto
import com.example.ui.UiState
import com.example.ui.components.ClubPhotoImage
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyClubState
import com.example.ui.components.StatusTag
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.util.ImageCodec
import kotlinx.coroutines.launch

@Composable
fun GalleryScreen(
    galleryState: UiState<List<GalleryPhoto>>,
    isAdminUnlocked: Boolean,
    onSavePhoto: (GalleryPhoto, () -> Unit) -> Unit,
    onDeletePhoto: (String) -> Unit,
    onDownloadPhoto: (GalleryPhoto) -> Unit,
    modifier: Modifier = Modifier
) {
    val albums = listOf("All") + GalleryAlbum.entries.map { it.label }
    var selectedAlbum by remember { mutableStateOf("All") }
    var showUploadDialog by remember { mutableStateOf(false) }
    var viewingPhoto by remember { mutableStateOf<GalleryPhoto?>(null) }
    var pendingDelete by remember { mutableStateOf<GalleryPhoto?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (isAdminUnlocked) {
                FloatingActionButton(
                    onClick = { showUploadDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("upload_photo_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Upload Club Photo")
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
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    albums.forEach { album ->
                        FilterChip(
                            selected = selectedAlbum == album,
                            onClick = { selectedAlbum = album },
                            label = { Text(album) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                when (galleryState) {
                    is UiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        EmptyClubState(
                            title = "Could not load gallery",
                            subtitle = galleryState.message
                        )
                    }
                    is UiState.Success -> {
                        val filtered = galleryState.data.filter { photo ->
                            selectedAlbum == "All" || photo.album.equals(selectedAlbum, ignoreCase = true)
                        }
                        if (filtered.isEmpty()) {
                            EmptyClubState(
                                title = if (selectedAlbum == "All") "Gallery Is Empty" else "No Photos in $selectedAlbum",
                                subtitle = "Tournaments, match action shots, celebrations, and team photos uploaded by Admin appear here.",
                                actionLabel = if (isAdminUnlocked) "Upload Photo" else null,
                                onAction = if (isAdminUnlocked) {
                                    { showUploadDialog = true }
                                } else null
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 156.dp),
                                contentPadding = PaddingValues(bottom = 96.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filtered, key = { it.id }) { photo ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.95f)
                                            .testTag("gallery_card_${photo.id}")
                                            .clickable { viewingPhoto = photo },
                                        shape = MaterialTheme.shapes.large,
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            ClubPhotoImage(
                                                photoBase64 = photo.photoBase64,
                                                photoUrl = photo.photoUrl,
                                                contentDescription = photo.title,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            colors = listOf(
                                                                Color.Transparent,
                                                                PitchBlack.copy(alpha = 0.85f)
                                                            )
                                                        )
                                                    )
                                            )
                                            StatusTag(
                                                text = photo.album,
                                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(8.dp)
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(10.dp)
                                            ) {
                                                Text(
                                                    text = photo.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = PureWhite,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (!photo.takenDate.isNullOrBlank()) {
                                                    Text(
                                                        text = photo.takenDate,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = PureWhite.copy(alpha = 0.78f)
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
    }

    viewingPhoto?.let { photo ->
        Dialog(
            onDismissRequest = { viewingPhoto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = PitchBlack
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusTag(
                            text = photo.album,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row {
                            IconButton(onClick = { onDownloadPhoto(photo) }) {
                                Icon(Icons.Filled.Download, contentDescription = "Download Photo", tint = PureWhite)
                            }
                            if (isAdminUnlocked) {
                                IconButton(onClick = {
                                    pendingDelete = photo
                                    viewingPhoto = null
                                }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Photo", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            IconButton(onClick = { viewingPhoto = null }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close Viewer", tint = PureWhite)
                            }
                        }
                    }

                    ClubPhotoImage(
                        photoBase64 = photo.photoBase64,
                        photoUrl = photo.photoUrl,
                        contentDescription = photo.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    )

                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(photo.title, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                        if (!photo.caption.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(photo.caption, style = MaterialTheme.typography.bodyMedium, color = PureWhite.copy(alpha = 0.8f))
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onDownloadPhoto(photo) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save Photo to Device")
                        }
                    }
                }
            }
        }
    }

    if (showUploadDialog) {
        GalleryUploadDialog(
            onSave = { photo -> onSavePhoto(photo) { showUploadDialog = false } },
            onDismiss = { showUploadDialog = false }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Gallery Photo",
            message = "Remove '${target.title}' from the club gallery?",
            onConfirm = {
                onDeletePhoto(target.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun GalleryUploadDialog(
    onSave: (GalleryPhoto) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var album by remember { mutableStateOf(GalleryAlbum.MATCHES.label) }
    var caption by remember { mutableStateOf("") }
    var takenDate by remember { mutableStateOf("2026-12-17") }
    var photoUrl by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf<String?>(null) }
    var isCompressing by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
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
        title = { Text("Upload Club Photo") },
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
                        contentDescription = "Selected photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !isCompressing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isCompressing) "Compressing..." else "Select Photo from Device")
                }

                OutlinedTextField(
                    value = photoUrl,
                    onValueChange = { photoUrl = it },
                    label = { Text("Or Image URL (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Photo Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Album", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GalleryAlbum.entries.forEach { alb ->
                        FilterChip(
                            selected = album == alb.label,
                            onClick = { album = alb.label },
                            label = { Text(alb.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = takenDate,
                    onValueChange = { takenDate = it },
                    label = { Text("Date") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Caption (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        GalleryPhoto(
                            title = title.trim(),
                            album = album,
                            caption = caption.trim().takeIf { it.isNotEmpty() },
                            photoBase64 = photoBase64,
                            photoUrl = photoUrl.trim().takeIf { it.isNotEmpty() },
                            takenDate = takenDate.trim().takeIf { it.isNotEmpty() }
                        )
                    )
                },
                enabled = title.trim().isNotEmpty() && (!photoBase64.isNullOrBlank() || photoUrl.trim().isNotEmpty()) && !isCompressing,
                modifier = Modifier.testTag("save_gallery_button")
            ) {
                Text("Upload")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
