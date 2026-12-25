package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ConfigProfile
import com.example.viewmodel.LauncherViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun SavedConfigProfilesSectionCard(
    viewModel: LauncherViewModel,
    statusMessage: Pair<Boolean, String>?,
    onStatusMessage: (Pair<Boolean, String>?) -> Unit,
    onRequestSaveProfile: () -> Unit,
    onRequestDeleteProfile: (ConfigProfile) -> Unit
) {
    val savedProfiles by viewModel.savedProfiles.collectAsStateWithLifecycle()

    val dateFormatter = remember {
        SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
    }

    SettingsDropdownSectionCard(
        title = "Saved Profiles",
        subtitle = "Save, switch between, update, or remove full launcher configurations",
        icon = Icons.Outlined.Bookmarks,
        sectionTag = "misc_saved_profiles_section"
    ) {
        Button(
            onClick = onRequestSaveProfile,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("misc_save_profile_button")
        ) {
            Icon(Icons.Outlined.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Current as Profile")
        }

        statusMessage?.let { (isError, message) ->
            Spacer(modifier = Modifier.height(10.dp))
            MiscStatusBanner(
                message = message,
                isError = isError,
                testTag = "misc_profile_status_banner"
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (savedProfiles.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("misc_saved_profiles_empty")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkAdded,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "No saved profiles yet",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Save your current layout, theme, dock, drawer, and gestures to switch back anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("misc_saved_profiles_list")
            ) {
                savedProfiles.forEach { profile ->
                    val savedLabel = remember(profile.savedAtMs) {
                        if (profile.savedAtMs > 0L) {
                            "Saved ${dateFormatter.format(Date(profile.savedAtMs))}"
                        } else {
                            "Saved configuration"
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("misc_profile_row_${profile.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = savedLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            FilledTonalButton(
                                onClick = {
                                    viewModel.applyConfigProfile(profile.id) { result ->
                                        onStatusMessage(
                                            result.fold(
                                                onSuccess = { name -> false to "Loaded profile \"$name\"." },
                                                onFailure = { err -> true to (err.message ?: "Could not load profile.") }
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("misc_profile_apply_${profile.id}")
                            ) {
                                Text("Load")
                            }
                            IconButton(
                                onClick = {
                                    viewModel.overwriteConfigProfile(profile.id) { updated ->
                                        onStatusMessage(
                                            if (updated) {
                                                false to "Updated profile \"${profile.name}\"."
                                            } else {
                                                true to "Could not update profile."
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("misc_profile_update_${profile.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Update ${profile.name} with current configuration",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { onRequestDeleteProfile(profile) },
                                modifier = Modifier.testTag("misc_profile_delete_${profile.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete ${profile.name}",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SaveConfigProfileDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    BackHandler(onBack = onDismiss)
    var profileNameInput by remember { mutableStateOf("") }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.50f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 420.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("misc_save_profile_dialog")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Save Profile",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Snapshots your entire Still setup including home layout, dock, drawer, folders, appearance, and gestures.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = profileNameInput,
                    onValueChange = { profileNameInput = it },
                    placeholder = { Text("e.g. Work Setup") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("misc_save_profile_name_input")
                )
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        enabled = profileNameInput.isNotBlank(),
                        onClick = { onSave(profileNameInput.trim()) },
                        modifier = Modifier.testTag("misc_save_profile_confirm_button")
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
internal fun DeleteConfigProfileDialog(
    profile: ConfigProfile,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.50f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 420.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Delete Profile?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Remove \"${profile.name}\" from your saved profiles? This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = onConfirmDelete,
                        modifier = Modifier.testTag("misc_delete_profile_confirm_button")
                    ) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
internal fun BackupImportSectionCard(
    viewModel: LauncherViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var isWorking by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            isWorking = true
            viewModel.exportFullBackupJson { result ->
                result.fold(
                    onSuccess = { json ->
                        scope.launch {
                            val writeResult = withContext(Dispatchers.IO) {
                                runCatching {
                                    context.contentResolver.openOutputStream(uri)?.use { out ->
                                        out.write(json.toByteArray(Charsets.UTF_8))
                                    } ?: error("Could not open destination file.")
                                }
                            }
                            isWorking = false
                            statusMessage = writeResult.fold(
                                onSuccess = { false to "Backup exported successfully." },
                                onFailure = { err -> true to (err.message ?: "Failed to write backup file.") }
                            )
                        }
                    },
                    onFailure = { err ->
                        isWorking = false
                        statusMessage = true to (err.message ?: "Failed to create backup.")
                    }
                )
            }
        }
    )

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            isWorking = true
            scope.launch {
                val readResult = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: error("Could not read selected file.")
                    }
                }
                readResult.fold(
                    onSuccess = { rawJson ->
                        viewModel.importFullBackupJson(rawJson) { importResult ->
                            isWorking = false
                            statusMessage = importResult.fold(
                                onSuccess = { count -> false to "Imported configuration ($count settings restored)." },
                                onFailure = { err -> true to (err.message ?: "Invalid backup file.") }
                            )
                        }
                    },
                    onFailure = { err ->
                        isWorking = false
                        statusMessage = true to (err.message ?: "Failed to read backup file.")
                    }
                )
            }
        }
    )

    SettingsDropdownSectionCard(
        title = "Backup & Import",
        subtitle = "Export or restore your entire Still configuration and saved profiles as JSON",
        icon = Icons.Outlined.FileUpload,
        sectionTag = "misc_backup_import_section"
    ) {
        Text(
            text = "Includes all home pages, dock, drawer layout, folders, appearance, gestures, and saved profiles.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            enabled = !isWorking,
            onClick = {
                val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                exportLauncher.launch("still-backup-$stamp.json")
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("misc_backup_export_button")
        ) {
            Icon(Icons.Outlined.FileUpload, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Backup Configuration")
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            enabled = !isWorking,
            onClick = {
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("misc_backup_import_button")
        ) {
            Icon(Icons.Outlined.FileDownload, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Import Configuration")
        }

        statusMessage?.let { (isError, message) ->
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(bottom = 10.dp)
            )
            MiscStatusBanner(
                message = message,
                isError = isError,
                testTag = "misc_backup_status_banner"
            )
        }
    }
}

@Composable
internal fun MiscStatusBanner(
    message: String,
    isError: Boolean,
    testTag: String
) {
    val containerColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircleOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
