package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.GoogleAuthHelper
import com.example.data.local.ClubSettingsState
import com.example.ui.ClubSyncStatus
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.theme.DrawAmber
import com.example.ui.theme.MatchLiveRed
import com.example.ui.theme.VibrantPitch
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminLoginScreen(
    currentUser: FirebaseUser?,
    isAdminUnlocked: Boolean,
    isBusy: Boolean,
    onUnlockWithPassword: (String, (Boolean, String?) -> Unit) -> Unit,
    onChangePassword: (String, String, (Boolean, String) -> Unit) -> Unit,
    onExportBackup: ((String) -> Unit) -> Unit,
    onLockAdmin: () -> Unit,
    onSignOut: () -> Unit,
    onMessage: (String) -> Unit,
    onOpenAiStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isGoogleSigningIn by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }

    val isOwnerGoogle = GoogleAuthHelper.isVerifiedOwner(currentUser)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 32.dp),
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
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = VibrantPitch,
                            modifier = Modifier.size(34.dp)
                        )
                        Column {
                            Text("Admin Access Control", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = if (isAdminUnlocked) {
                                    "Admin Mode Active — Full club edit control enabled"
                                } else {
                                    "View-only mode is open to all members. Only the club owner can unlock Admin editing."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (isAdminUnlocked) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, VibrantPitch.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VibrantPitch)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Verified Admin: ${currentUser?.email ?: GoogleAuthHelper.OWNER_EMAIL}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                "You can now add, edit, upload photos, and delete items across Members, All Games, Money Collection, All Fixtures, Gallery, Announcements, Contact Us, and About Our Club.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = onOpenAiStudio,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_admin_ai_studio_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Open AI Design & App Studio")
                            }

                            OutlinedButton(
                                onClick = { showChangePasswordDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("change_admin_password_button")
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Change Admin Password")
                            }

                            OutlinedButton(
                                onClick = {
                                    onExportBackup { json ->
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_SUBJECT, "S.D.Y.C Uparsholi Backup")
                                            putExtra(Intent.EXTRA_TEXT, json)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Export Club Backup"))
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("export_backup_button")
                            ) {
                                Icon(Icons.Filled.Backup, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Export Club Data Backup (JSON)")
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onLockAdmin,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Lock Admin")
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Logout")
                                }
                            }
                        }
                    }
                }
            } else {
                // Step 1: Google Sign-In
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Step 1: Verify Club Owner Google Account", style = MaterialTheme.typography.titleMedium)

                            if (currentUser == null) {
                                Text(
                                    "Sign in with your Google account (${GoogleAuthHelper.OWNER_EMAIL}) to authenticate cloud write access.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        isGoogleSigningIn = true
                                        errorText = null
                                        GoogleAuthHelper.onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onAuthSuccess = { user ->
                                                isGoogleSigningIn = false
                                                if (!GoogleAuthHelper.isVerifiedOwner(user)) {
                                                    errorText = "Signed in as ${user.email}. Only ${GoogleAuthHelper.OWNER_EMAIL} has Admin permissions."
                                                }
                                            },
                                            onAuthError = { msg ->
                                                isGoogleSigningIn = false
                                                errorText = msg
                                            },
                                            onAuthCancelled = {
                                                isGoogleSigningIn = false
                                            }
                                        )
                                    },
                                    enabled = !isGoogleSigningIn,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("google_sign_in_button")
                                ) {
                                    if (isGoogleSigningIn) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Signing in...")
                                    } else {
                                        Icon(Icons.Filled.Shield, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Sign in with Google")
                                    }
                                }
                            } else if (!isOwnerGoogle) {
                                Text(
                                    "Signed in as ${currentUser.email ?: "Unknown"}. Only the verified club owner (${GoogleAuthHelper.OWNER_EMAIL}) can access Admin controls.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MatchLiveRed
                                )
                                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                                    Text("Sign Out & Switch Account")
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VibrantPitch)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Verified Owner: ${currentUser.email}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = VibrantPitch
                                    )
                                }
                            }
                        }
                    }
                }

                // Step 2: Admin Password
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Step 2: Enter Admin Password", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = {
                                    passwordInput = it
                                    errorText = null
                                },
                                label = { Text("Admin Password") },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Toggle Password Visibility"
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_password_input")
                            )

                            if (!errorText.isNullOrBlank()) {
                                Text(
                                    text = errorText!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MatchLiveRed
                                )
                            }

                            Button(
                                onClick = {
                                    errorText = null
                                    onUnlockWithPassword(passwordInput) { ok, err ->
                                        if (!ok) errorText = err
                                    }
                                },
                                enabled = isOwnerGoogle && passwordInput.isNotEmpty() && !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("unlock_admin_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Unlock Admin Panel")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            onChangePassword = { current, next, onDone ->
                onChangePassword(current, next) { ok, msg ->
                    onMessage(msg)
                    if (ok) onDone()
                }
            },
            onDismiss = { showChangePasswordDialog = false }
        )
    }
}

@Composable
fun SettingsScreen(
    settings: ClubSettingsState,
    syncStatus: ClubSyncStatus,
    isAdminUnlocked: Boolean,
    hasNotificationPermission: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleNotifyMatches: (Boolean) -> Unit,
    onToggleNotifyFixtures: (Boolean) -> Unit,
    onToggleNotifyGallery: (Boolean) -> Unit,
    onToggleNotifyNotices: (Boolean) -> Unit,
    onToggleNotifyFinance: (Boolean) -> Unit,
    onChangePassword: (String, String, (Boolean, String) -> Unit) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showChangePwd by remember { mutableStateOf(false) }
    var permissionGranted by remember { mutableStateOf(hasNotificationPermission) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        onMessage(
            if (granted) "Club notifications enabled!" else "Notification permission denied."
        )
    }

    val lastSyncText = remember(syncStatus.lastSyncedEpochMs) {
        if (syncStatus.lastSyncedEpochMs <= 0L) {
            "Waiting for first cloud sync"
        } else {
            val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            "Last synced: ${fmt.format(Date(syncStatus.lastSyncedEpochMs))}"
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sync & Offline Cache Status
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Online & Offline Sync", style = MaterialTheme.typography.titleMedium)
                            ConnectionStatusPill(syncStatus = syncStatus)
                        }
                        Text(
                            text = lastSyncText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Club data is cached offline automatically so members can view schedules, squad details, and finances anytime. Admin changes sync automatically when online.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Appearance
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dark Stadium Theme", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Signature dark green, black & white club look",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = settings.darkMode, onCheckedChange = onToggleDarkMode)
                    }
                }
            }

            // Notifications
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = VibrantPitch)
                            Spacer(Modifier.width(8.dp))
                            Text("Club Notifications", style = MaterialTheme.typography.titleMedium)
                        }

                        if (!permissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = { notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Allow System Notifications")
                            }
                        }

                        SettingSwitchRow("New Match Announcements", settings.notifyMatches, onToggleNotifyMatches)
                        SettingSwitchRow("Upcoming Fixture Reminders", settings.notifyFixtures, onToggleNotifyFixtures)
                        SettingSwitchRow("New Gallery Photos", settings.notifyGallery, onToggleNotifyGallery)
                        SettingSwitchRow("Important Club Notices", settings.notifyNotices, onToggleNotifyNotices)
                        SettingSwitchRow("Money Collection Updates", settings.notifyFinance, onToggleNotifyFinance)
                    }
                }
            }

            // Admin Password Change (ONLY visible to unlocked Admin!)
            if (isAdminUnlocked) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = BorderStroke(1.dp, VibrantPitch.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Admin Security", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Only you can change the Admin password.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DrawAmber
                            )
                            Button(
                                onClick = { showChangePwd = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Change Admin Password")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChangePwd) {
        ChangePasswordDialog(
            onChangePassword = { curr, next, done ->
                onChangePassword(curr, next) { ok, msg ->
                    onMessage(msg)
                    if (ok) done()
                }
            },
            onDismiss = { showChangePwd = false }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ChangePasswordDialog(
    onChangePassword: (String, String, () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var currentPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Admin Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentPwd,
                    onValueChange = { currentPwd = it; localError = null },
                    label = { Text("Current Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPwd,
                    onValueChange = { newPwd = it; localError = null },
                    label = { Text("New Password (min 6 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPwd,
                    onValueChange = { confirmPwd = it; localError = null },
                    label = { Text("Confirm New Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                localError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MatchLiveRed)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    newPwd.length < 6 -> localError = "New password must be at least 6 characters."
                    newPwd != confirmPwd -> localError = "Passwords do not match."
                    else -> onChangePassword(currentPwd, newPwd, onDismiss)
                }
            }) {
                Text("Update Password")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
