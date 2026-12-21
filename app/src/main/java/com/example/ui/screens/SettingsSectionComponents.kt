package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BackgroundProfile
import com.example.model.GlobalStylePreset
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val SettingsSurfaceColorSwatches = listOf(
    "Clear" to null,
    "Alabaster" to 0xFFF4F1EAL,
    "Charcoal" to 0xFF1F2220L,
    "Sage" to 0xFF548264L,
    "Slate" to 0xFF4A6F94L,
    "Clay" to 0xFFB55D45L,
    "Gold" to 0xFFC59B43L,
    "Plum" to 0xFF72649EL
)

private val SettingsBorderColorSwatches = listOf(
    "White" to 0xFFFFFFFFL,
    "Alabaster" to 0xFFF4F1EAL,
    "Ink" to 0xFF1F2220L,
    "Sage" to 0xFF548264L,
    "Slate" to 0xFF4A6F94L,
    "Clay" to 0xFFB55D45L,
    "Gold" to 0xFFC59B43L,
    "Plum" to 0xFF72649EL
)

private fun swatchCheckTint(swatchColor: Color): Color =
    if (swatchColor.luminance() > 0.22f) Color(0xFF1A1C19) else Color.White

private val isRunningInTest: Boolean
    get() = System.getProperty("IS_ROBOLECTRIC_TEST") == "true"

@Composable
internal fun SettingsDropdownSectionCard(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    sectionTag: String? = null,
    initialExpanded: Boolean = isRunningInTest,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable(title, sectionTag) { mutableStateOf(initialExpanded) }
    LaunchedEffect(initialExpanded) {
        expanded = initialExpanded
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "section_chevron_rotation"
    )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .then(if (sectionTag != null) Modifier.testTag(sectionTag) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = tween(220))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { expanded = !expanded }
                    .then(
                        if (sectionTag != null) {
                            Modifier.testTag("${sectionTag}_header")
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.75f))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(chevronRotation)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(160)),
                exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(120))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 18.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsToggleDropdownCard(
    title: String,
    subtitle: String,
    icon: ImageVector? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    sectionTag: String,
    toggleTag: String,
    initialExpanded: Boolean = isRunningInTest && checked,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable(sectionTag) { mutableStateOf(initialExpanded) }
    var previousChecked by rememberSaveable(sectionTag) { mutableStateOf(checked) }
    LaunchedEffect(checked) {
        if (checked != previousChecked) {
            expanded = checked
            previousChecked = checked
        }
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "toggle_section_chevron_rotation"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .testTag(sectionTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = tween(220))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (checked) {
                                expanded = !expanded
                            } else {
                                onCheckedChange(true)
                            }
                        }
                        .padding(end = 10.dp)
                        .testTag("${sectionTag}_header"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (icon != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (checked) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.75f))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(19.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                    }
                }
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    modifier = Modifier.testTag(toggleTag)
                )
            }

            AnimatedVisibility(
                visible = checked && expanded,
                enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(160)),
                exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(120))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 18.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsSubheader(
    text: String,
    showTopDivider: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (showTopDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(top = 10.dp, bottom = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

private fun describeProfileStyle(profile: BackgroundProfile): String {
    val isClear = !profile.backgroundEnabled && !profile.showBorder
    val isOutline = profile.showBorder && (!profile.backgroundEnabled || (profile.opacity <= 0.01f && profile.blurDp <= 0.5f))
    val isFrosted = !isOutline && profile.backgroundEnabled && profile.blurDp > 0.5f
    val opacityPct = (profile.opacity.coerceIn(0f, 1f) * 100).roundToInt()
    return when {
        isClear -> "Clear · No background"
        isOutline -> "Outline · ${profile.cornerRadiusDp}dp corners"
        isFrosted -> "Frosted · $opacityPct% · ${profile.blurDp.roundToInt()}dp blur"
        else -> "Solid · $opacityPct% · ${profile.cornerRadiusDp}dp corners"
    }
}

internal fun matchesProfile(
    profile: BackgroundProfile,
    backgroundEnabled: Boolean,
    colorHex: Long?,
    opacity: Float,
    blurDp: Float,
    cornerRadiusDp: Int,
    showBorder: Boolean
): Boolean {
    return profile.backgroundEnabled == backgroundEnabled &&
        profile.colorHex == colorHex &&
        abs(profile.opacity - opacity) <= 0.03f &&
        abs(profile.blurDp - blurDp) <= 1.0f &&
        profile.cornerRadiusDp == cornerRadiusDp &&
        profile.showBorder == showBorder
}

@Composable
internal fun BackgroundProfileDropdown(
    profiles: List<BackgroundProfile>,
    matchingProfile: BackgroundProfile?,
    tagPrefix: String,
    onApplyProfile: (BackgroundProfile) -> Unit,
    onRequestSaveProfile: () -> Unit,
    onDeleteProfile: (String) -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (menuExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "profile_dropdown_arrow"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Background Profile",
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { menuExpanded = true }
                    .testTag("${tagPrefix}_profile_dropdown")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val previewColor = matchingProfile?.colorHex?.let { Color(it) }
                            ?: MaterialTheme.colorScheme.surfaceContainerHighest
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(previewColor)
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = matchingProfile?.name ?: "Select a profile",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = matchingProfile?.let { describeProfileStyle(it) }
                                    ?: "Choose a saved background profile or save current",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = "Open profiles menu",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(arrowRotation)
                    )
                }
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier
                    .width(290.dp)
                    .testTag("${tagPrefix}_profile_dropdown_menu")
            ) {
                profiles.forEach { profile ->
                    val isSelected = matchingProfile?.id == profile.id
                    val isCustom = profile.id.startsWith("profile_")
                    val swatchColor = profile.colorHex?.let { Color(it) }
                        ?: MaterialTheme.colorScheme.surfaceContainerHighest
                    DropdownMenuItem(
                        text = {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = describeProfileStyle(profile),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        leadingIcon = {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = CircleShape
                                    )
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Selected",
                                        tint = swatchCheckTint(swatchColor),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        },
                        trailingIcon = if (isCustom) {
                            {
                                IconButton(
                                    onClick = { onDeleteProfile(profile.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete ${profile.name}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        onClick = {
                            menuExpanded = false
                            onApplyProfile(profile)
                        }
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Save current as profile",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Save current as profile",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onRequestSaveProfile()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SurfaceBackgroundControls(
    backgroundEnabled: Boolean,
    colorHex: Long?,
    opacity: Float,
    blurDp: Float,
    cornerRadiusDp: Int,
    showBorder: Boolean,
    borderColorHex: Long?,
    borderWidthDp: Float,
    borderSubtitle: String,
    tagPrefix: String,
    enabled: Boolean = true,
    disabledNotice: String? = null,
    showProfiles: Boolean = false,
    profiles: List<BackgroundProfile> = emptyList(),
    onApplyProfile: (BackgroundProfile) -> Unit = {},
    onSaveProfile: (String) -> Unit = {},
    onDeleteProfile: (String) -> Unit = {},
    onApplyPreset: (
        backgroundEnabled: Boolean,
        opacity: Float,
        blurDp: Float,
        cornerRadiusDp: Int?,
        showBorder: Boolean,
        colorHex: Long?,
        updateColor: Boolean
    ) -> Unit,
    onSelectColorHex: (Long?) -> Unit,
    onChangeOpacity: (Float) -> Unit,
    onChangeBlurDp: (Float) -> Unit,
    onChangeCornerRadiusDp: (Int) -> Unit,
    onToggleBorder: (Boolean) -> Unit,
    onSelectBorderColorHex: (Long?) -> Unit,
    onChangeBorderWidthDp: (Float) -> Unit,
    onResetStyle: () -> Unit
) {
    val isClear = !backgroundEnabled && !showBorder
    val isOutline = showBorder && (!backgroundEnabled || (opacity <= 0.01f && blurDp <= 0.5f))
    val isSolid = !isOutline && backgroundEnabled && blurDp <= 0.5f
    val isFrosted = !isOutline && backgroundEnabled && blurDp > 0.5f
    val hasAnySurface = backgroundEnabled || isOutline

    var showSaveDialog by remember { mutableStateOf(false) }
    var profileNameInput by remember { mutableStateOf("") }

    if (showProfiles && profiles.isNotEmpty()) {
        val matchingProfile = remember(
            profiles,
            backgroundEnabled,
            colorHex,
            opacity,
            blurDp,
            cornerRadiusDp,
            showBorder
        ) {
            profiles.firstOrNull {
                matchesProfile(
                    profile = it,
                    backgroundEnabled = backgroundEnabled,
                    colorHex = colorHex,
                    opacity = opacity,
                    blurDp = blurDp,
                    cornerRadiusDp = cornerRadiusDp,
                    showBorder = showBorder
                )
            }
        }
        BackgroundProfileDropdown(
            profiles = profiles,
            matchingProfile = matchingProfile,
            tagPrefix = tagPrefix,
            onApplyProfile = onApplyProfile,
            onRequestSaveProfile = { showSaveDialog = true },
            onDeleteProfile = onDeleteProfile
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Background Profile") },
            text = {
                OutlinedTextField(
                    value = profileNameInput,
                    onValueChange = { profileNameInput = it },
                    placeholder = { Text("Profile name (e.g. Soft Glass)") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (profileNameInput.isNotBlank()) {
                            onSaveProfile(profileNameInput)
                            profileNameInput = ""
                            showSaveDialog = false
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (!enabled && !disabledNotice.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("${tagPrefix}_disabled_notice")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = disabledNotice,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
    ) {
        Text(
            text = "Background Style",
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.testTag("${tagPrefix}_preset_row")
        ) {
            FilterChip(
                selected = isFrosted,
                enabled = enabled,
                onClick = { onApplyPreset(true, 0.34f, 10f, 22, true, null, false) },
                label = { Text("Frosted") },
                modifier = Modifier.testTag("${tagPrefix}_preset_frosted")
            )
            FilterChip(
                selected = isSolid,
                enabled = enabled,
                onClick = { onApplyPreset(true, 1.0f, 0f, 18, true, 0xFFF4F1EAL, true) },
                label = { Text("Solid") },
                modifier = Modifier.testTag("${tagPrefix}_preset_solid")
            )
            FilterChip(
                selected = isOutline,
                enabled = enabled,
                onClick = { onApplyPreset(true, 0f, 0f, 22, true, null, false) },
                label = { Text("Outline") },
                modifier = Modifier.testTag("${tagPrefix}_preset_outline")
            )
            FilterChip(
                selected = isClear,
                enabled = enabled,
                onClick = { onApplyPreset(false, 0f, 0f, cornerRadiusDp, false, null, false) },
                label = { Text("Clear") },
                modifier = Modifier.testTag("${tagPrefix}_preset_clear")
            )
        }

        if (hasAnySurface) {
            if (!isOutline) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Background Color",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.testTag("${tagPrefix}_color_row")
                ) {
                    items(SettingsSurfaceColorSwatches) { (name, hex) ->
                        val selected = colorHex == hex
                        val swatchColor = hex?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceContainer
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = enabled) { onSelectColorHex(hex) }
                                .padding(4.dp)
                                .testTag("${tagPrefix}_color_${name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = name,
                                        tint = swatchCheckTint(swatchColor),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                SurfaceSliderLabel(
                    label = "Background Opacity",
                    valueText = "${(opacity.coerceIn(0f, 1f) * 100).roundToInt()}%"
                )
                Slider(
                    value = opacity.coerceIn(0f, 1f),
                    enabled = enabled,
                    onValueChange = onChangeOpacity,
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("${tagPrefix}_opacity_slider")
                )

                if (isFrosted) {
                    Spacer(modifier = Modifier.height(6.dp))
                    SurfaceSliderLabel(
                        label = "Frosted Blur",
                        valueText = "${blurDp.roundToInt()} dp"
                    )
                    Slider(
                        value = blurDp.coerceIn(1f, 24f),
                        enabled = enabled,
                        onValueChange = { onChangeBlurDp(it.coerceIn(1f, 24f)) },
                        valueRange = 1f..24f,
                        modifier = Modifier.testTag("${tagPrefix}_blur_slider")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            SurfaceSliderLabel(
                label = "Corner Radius",
                valueText = "$cornerRadiusDp dp"
            )
            Slider(
                value = cornerRadiusDp.coerceIn(0, 36).toFloat(),
                enabled = enabled,
                onValueChange = { onChangeCornerRadiusDp(it.roundToInt().coerceIn(0, 36)) },
                valueRange = 0f..36f,
                modifier = Modifier.testTag("${tagPrefix}_corner_radius_slider")
            )

            if (!isOutline) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = enabled) { onToggleBorder(!showBorder) }
                        .padding(vertical = 8.dp)
                        .testTag("${tagPrefix}_border_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                        Text(
                            text = "Border",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = borderSubtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Switch(
                        checked = showBorder,
                        enabled = enabled,
                        onCheckedChange = onToggleBorder
                    )
                }
            }

            if (isOutline || showBorder) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Border Color",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("${tagPrefix}_border_color_row")
                ) {
                    items(SettingsBorderColorSwatches) { (name, hex) ->
                        val isSameAsFill = isSolid && colorHex == hex
                        val selected = borderColorHex == hex && !isSameAsFill
                        val swatchColor = Color(hex)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .clip(CircleShape)
                                .alpha(if (isSameAsFill) 0.28f else 1f)
                                .background(swatchColor)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = CircleShape
                                )
                                .clickable(enabled = enabled && !isSameAsFill) { onSelectBorderColorHex(hex) }
                                .testTag("${tagPrefix}_border_color_${name.lowercase()}")
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Selected border color $name",
                                    tint = swatchCheckTint(swatchColor),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                SurfaceSliderLabel(
                    label = "Border Width",
                    valueText = "${String.format(Locale.US, "%.1f", borderWidthDp)} dp"
                )
                Slider(
                    value = borderWidthDp.coerceIn(0.5f, 5f),
                    enabled = enabled,
                    onValueChange = onChangeBorderWidthDp,
                    valueRange = 0.5f..5f,
                    modifier = Modifier.testTag("${tagPrefix}_border_width_slider")
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = onResetStyle,
                enabled = enabled,
                modifier = Modifier.testTag("${tagPrefix}_reset_button")
            ) {
                Text("Reset Style")
            }
        }
    }
}

@Composable
private fun SurfaceSliderLabel(
    label: String,
    valueText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
internal fun GlobalThemePresetRow(
    activePresetName: String?,
    onSelectPreset: (GlobalStylePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("global_theme_presets_row")
    ) {
        items(GlobalStylePreset.entries, key = { it.name }) { preset ->
            val selected = activePresetName == preset.name
            val accent = Color(preset.previewAccentHex)
            val corner = (preset.previewCornerDp / 3f).roundToInt().coerceIn(5, 14).dp
            val isSolidPreset = preset == GlobalStylePreset.MATTE_SOLID
            val isLowOpacityPreset = preset == GlobalStylePreset.FROSTED_CLEAR

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    }
                ),
                modifier = Modifier
                    .width(132.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectPreset(preset) }
                    .testTag("global_preset_${preset.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.36f),
                                        accent.copy(alpha = 0.14f)
                                    )
                                )
                            )
                            .padding(6.dp)
                    ) {
                        val chipFill = when {
                            isLowOpacityPreset -> Color.White.copy(alpha = 0.24f)
                            isSolidPreset -> MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            else -> Color.White.copy(alpha = 0.52f)
                        }
                        val chipBorderColor = when {
                            isLowOpacityPreset -> Color.White.copy(alpha = 0.85f)
                            preset == GlobalStylePreset.ROUNDED -> Color.Transparent
                            else -> accent.copy(alpha = 0.45f)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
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
                                                width = 0.8.dp,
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
                                                width = 0.8.dp,
                                                color = chipBorderColor,
                                                shape = RoundedCornerShape(corner)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                            )
                        }
                        if (selected) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Active background preset",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = preset.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = preset.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 14.5.sp
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
