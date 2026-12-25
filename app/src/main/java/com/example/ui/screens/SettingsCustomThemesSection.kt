package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.LauncherPreferences
import com.example.model.SavedCustomTheme
import com.example.model.ThemeMode
import com.example.model.TypographyPreset
import com.example.viewmodel.LauncherViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun SavedCustomThemesSectionCard(
    viewModel: LauncherViewModel,
    previewingThemeId: String?,
    statusMessage: Pair<Boolean, String>?,
    onPreviewTheme: (SavedCustomTheme) -> Unit,
    onApplyTheme: (SavedCustomTheme) -> Unit,
    onUpdateTheme: (SavedCustomTheme) -> Unit,
    onRequestSaveTheme: () -> Unit,
    onRequestDeleteTheme: (SavedCustomTheme) -> Unit
) {
    val savedThemes by viewModel.savedCustomThemes.collectAsStateWithLifecycle()
    val dateFormatter = remember {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    }

    SettingsDropdownSectionCard(
        title = "Saved Custom Themes",
        subtitle = if (savedThemes.isEmpty()) {
            "Save your current look to reuse anytime without changing home apps"
        } else {
            val countLabel = if (savedThemes.size == 1) "1 saved theme" else "${savedThemes.size} saved themes"
            "$countLabel · Tap a theme to preview live above"
        },
        icon = Icons.Outlined.ColorLens,
        sectionTag = "saved_custom_themes_section",
        initialExpanded = false
    ) {
        Button(
            onClick = onRequestSaveTheme,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_custom_theme_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Save,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Current Theme")
        }

        statusMessage?.let { (isError, message) ->
            Spacer(modifier = Modifier.height(10.dp))
            MiscStatusBanner(
                message = message,
                isError = isError,
                testTag = "custom_theme_status_banner"
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (savedThemes.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saved_custom_themes_empty")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "No saved custom themes yet",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Save your surfaces, colors, typography, wallpaper, and backdrops to switch looks without touching your home apps or layout.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saved_custom_themes_list")
            ) {
                savedThemes.forEach { theme ->
                    val isPreviewing = previewingThemeId == theme.id
                    val savedDateText = remember(theme.savedAtMs) {
                        if (theme.savedAtMs > 0L) dateFormatter.format(Date(theme.savedAtMs)) else null
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isPreviewing) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (isPreviewing) 2.dp else 1.dp,
                            color = if (isPreviewing) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onPreviewTheme(theme) }
                            .testTag("saved_theme_card_${theme.id}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            SavedThemePreviewSwatchBanner(
                                accentHex = theme.previewAccentHex,
                                surfaceHex = theme.previewSurfaceHex,
                                borderHex = theme.previewBorderHex,
                                textHex = theme.previewTextHex,
                                cornerDp = theme.previewCornerDp,
                                opacity = theme.previewOpacity,
                                blurDp = theme.previewBlurDp,
                                showBorder = theme.previewShowBorder,
                                typographyPreset = theme.previewTypographyPreset,
                                textBold = theme.previewTextBold,
                                textShadow = theme.previewTextShadow,
                                textHighContrast = theme.previewTextHighContrast,
                                isDarkTheme = theme.previewThemeMode == ThemeMode.DARK,
                                isPreviewing = isPreviewing
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = theme.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(theme.summarySubtitle())
                                            if (!savedDateText.isNullOrBlank()) {
                                                append(" · ")
                                                append(savedDateText)
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                FilledTonalButton(
                                    onClick = { onApplyTheme(theme) },
                                    modifier = Modifier.testTag("saved_theme_apply_${theme.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Apply")
                                }

                                IconButton(
                                    onClick = { onUpdateTheme(theme) },
                                    modifier = Modifier.testTag("saved_theme_update_${theme.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = "Update ${theme.name} with current theme",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onRequestDeleteTheme(theme) },
                                    modifier = Modifier.testTag("saved_theme_delete_${theme.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete ${theme.name}",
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
}

@Composable
internal fun SavedThemePreviewSwatchBanner(
    accentHex: Long,
    surfaceHex: Long?,
    borderHex: Long?,
    textHex: Long?,
    cornerDp: Int,
    opacity: Float,
    blurDp: Float,
    showBorder: Boolean,
    typographyPreset: TypographyPreset,
    textBold: Boolean,
    textShadow: Boolean,
    textHighContrast: Boolean,
    isDarkTheme: Boolean,
    isPreviewing: Boolean = false
) {
    val accent = Color(accentHex)
    val corner = (cornerDp / 3f).roundToInt().coerceIn(5, 14).dp
    val previewFontFamily = presetPreviewFontFamily(typographyPreset)
    val previewTextColor = textHex?.let { Color(it) } ?: Color.White
    val isClear = opacity <= 0.05f
    val isSolid = opacity >= 0.85f && blurDp <= 1f

    val chipFill = when {
        isClear -> Color.White.copy(alpha = 0.16f)
        surfaceHex != null -> Color(surfaceHex).copy(alpha = opacity.coerceIn(0.24f, 0.94f))
        isDarkTheme -> Color(0xFF161A20L).copy(alpha = opacity.coerceIn(0.32f, 0.90f))
        isSolid -> MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        else -> Color.White.copy(alpha = opacity.coerceIn(0.26f, 0.86f))
    }
    val chipBorderColor = when {
        !showBorder -> Color.Transparent
        borderHex != null -> Color(borderHex).copy(alpha = 0.85f)
        isDarkTheme -> accent.copy(alpha = 0.78f)
        else -> accent.copy(alpha = 0.55f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
                Brush.linearGradient(
                    colors = if (isDarkTheme) {
                        listOf(Color(0xFF11151BL), accent.copy(alpha = 0.48f))
                    } else {
                        listOf(accent.copy(alpha = 0.45f), accent.copy(alpha = 0.18f))
                    }
                )
            )
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(corner))
                        .background(chipFill)
                        .then(
                            if (chipBorderColor != Color.Transparent) {
                                Modifier.border(
                                    width = 0.9.dp,
                                    color = chipBorderColor,
                                    shape = RoundedCornerShape(corner)
                                )
                            } else {
                                Modifier
                            }
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(corner))
                        .background(chipFill)
                        .then(
                            if (chipBorderColor != Color.Transparent) {
                                Modifier.border(
                                    width = 0.9.dp,
                                    color = chipBorderColor,
                                    shape = RoundedCornerShape(corner)
                                )
                            } else {
                                Modifier
                            }
                        )
                )
            }

            if (isPreviewing) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Preview",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            val samplePillBg = when {
                textHighContrast && previewTextColor.luminance() > 0.5f -> Color.Black.copy(alpha = 0.72f)
                textHighContrast -> Color.White.copy(alpha = 0.88f)
                isDarkTheme -> Color.Black.copy(alpha = 0.48f)
                previewTextColor.luminance() > 0.65f -> Color.Black.copy(alpha = 0.30f)
                else -> Color.White.copy(alpha = 0.68f)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(samplePillBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Aa",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = previewFontFamily,
                        fontWeight = if (textBold) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 15.sp,
                        shadow = if (textShadow) {
                            Shadow(
                                color = Color.Black.copy(alpha = 0.55f),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 3f
                            )
                        } else {
                            Shadow.None
                        }
                    ),
                    color = previewTextColor,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SaveCustomThemeDialog(
    preferences: LauncherPreferences,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    BackHandler(onBack = onDismiss)
    var themeNameInput by remember { mutableStateOf("") }
    val quickSuggestions = remember {
        listOf("Morning Frost", "Midnight Glass", "Warm Paper", "Minimal Slate")
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.48f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .imePadding()
            .padding(24.dp)
            .testTag("save_custom_theme_dialog")
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(22.dp)
            ) {
                Text(
                    text = "Save Custom Theme",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                SavedThemePreviewSwatchBanner(
                    accentHex = preferences.accentPalette.swatchHex,
                    surfaceHex = preferences.universalBackgroundColorHex
                        ?: preferences.dockBackgroundColorHex
                        ?: preferences.searchBarColorHex,
                    borderHex = preferences.universalBackgroundBorderColorHex
                        ?: preferences.dockBorderColorHex,
                    textHex = preferences.themeTextColorHex,
                    cornerDp = preferences.universalBackgroundCornerRadiusDp,
                    opacity = if (preferences.universalBackgroundEnabled) preferences.universalBackgroundOpacity else 0f,
                    blurDp = if (preferences.universalBackgroundEnabled) preferences.universalBackgroundBlurDp else 0f,
                    showBorder = preferences.universalBackgroundShowBorder,
                    typographyPreset = preferences.typographyPreset,
                    textBold = preferences.themeTextBold,
                    textShadow = preferences.themeTextShadowEnabled,
                    textHighContrast = preferences.themeTextHighContrast,
                    isDarkTheme = preferences.themeMode == ThemeMode.DARK
                )

                Text(
                    text = "Captures your colors, surfaces, borders, text style, wallpaper, icon pack, dock, search bar, and drawer backdrop.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = themeNameInput,
                    onValueChange = { if (it.length <= 40) themeNameInput = it },
                    label = { Text("Theme Name") },
                    placeholder = { Text("e.g. Frosted Dawn") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_custom_theme_name_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickSuggestions.forEach { suggestion ->
                        SuggestionChip(
                            onClick = { themeNameInput = suggestion },
                            label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("save_custom_theme_cancel_button")
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(themeNameInput.trim().ifBlank { "Custom Theme" })
                        },
                        modifier = Modifier.testTag("save_custom_theme_confirm_button")
                    ) {
                        Text("Save Theme")
                    }
                }
            }
        }
    }
}

@Composable
internal fun DeleteCustomThemeDialog(
    theme: SavedCustomTheme,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.48f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(24.dp)
            .testTag("delete_custom_theme_dialog")
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(22.dp)
            ) {
                Text(
                    text = "Delete Custom Theme?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Remove \"${theme.name}\" from your saved custom themes? Your current launcher appearance will stay unchanged.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("delete_custom_theme_cancel_button")
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onConfirmDelete,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.testTag("delete_custom_theme_confirm_button")
                    ) {
                        Text("Delete")
                    }
                }
            }
        }
    }
}
