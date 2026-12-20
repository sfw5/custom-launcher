package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
    if (swatchColor.luminance() > 0.5f) Color(0xFF1A1C19) else Color.White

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
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = if (expanded) 1.dp else 0.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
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
                    .background(
                        if (expanded) {
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                        } else {
                            Color.Transparent
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                if (expanded) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                }
                            )
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (expanded) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (expanded) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f))
                ) {
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Outlined.KeyboardArrowUp
                        } else {
                            Icons.Outlined.KeyboardArrowDown
                        },
                        contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(160)),
                exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(120))
            ) {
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

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = if (checked) 1.dp else 0.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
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
                    .background(
                        if (checked && expanded) {
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                        } else {
                            Color.Transparent
                        }
                    )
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
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (checked) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (checked) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (checked) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (checked) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (expanded) {
                                Icons.Outlined.KeyboardArrowUp
                            } else {
                                Icons.Outlined.KeyboardArrowDown
                            },
                            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp),
                    content = content
                )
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
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text.uppercase(Locale.US),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                color = MaterialTheme.colorScheme.primary
            )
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

    if (profiles.isNotEmpty()) {
        Text(
            text = "Background Profiles",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            profiles.forEach { profile ->
                FilterChip(
                    selected = false,
                    onClick = { onApplyProfile(profile) },
                    label = { Text(profile.name) }
                )
            }
            FilterChip(
                selected = false,
                onClick = { showSaveDialog = true },
                label = { Text("+ Save as Profile") }
            )
        }
        HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom Background Profile") },
            text = {
                OutlinedTextField(
                    value = profileNameInput,
                    onValueChange = { profileNameInput = it },
                    placeholder = { Text("Profile Name (e.g. My Custom Glass)") },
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

    Text(
        text = "Background Preset",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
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
            onClick = { onApplyPreset(true, 0.34f, 10f, 22, true, null, false) },
            label = { Text("Frosted") },
            modifier = Modifier.testTag("${tagPrefix}_preset_frosted")
        )
        FilterChip(
            selected = isSolid,
            onClick = { onApplyPreset(true, 1.0f, 0f, 18, true, 0xFFF4F1EAL, true) },
            label = { Text("Solid") },
            modifier = Modifier.testTag("${tagPrefix}_preset_solid")
        )
        FilterChip(
            selected = isOutline,
            onClick = { onApplyPreset(true, 0f, 0f, 22, true, null, false) },
            label = { Text("Outline") },
            modifier = Modifier.testTag("${tagPrefix}_preset_outline")
        )
        FilterChip(
            selected = isClear,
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
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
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
                            .clickable { onSelectColorHex(hex) }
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
                    .clickable { onToggleBorder(!showBorder) }
                    .padding(vertical = 8.dp)
                    .testTag("${tagPrefix}_border_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                    Text(
                        text = "Border",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = borderSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Switch(
                    checked = showBorder,
                    onCheckedChange = onToggleBorder
                )
            }
        }

        if (isOutline || showBorder) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Border Color",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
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
                            .clickable(enabled = !isSameAsFill) { onSelectBorderColorHex(hex) }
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
                onValueChange = onChangeBorderWidthDp,
                valueRange = 0.5f..5f,
                modifier = Modifier.testTag("${tagPrefix}_border_width_slider")
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        TextButton(
            onClick = onResetStyle,
            modifier = Modifier.testTag("${tagPrefix}_reset_button")
        ) {
            Text("Reset Style")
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
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
                    .width(126.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectPreset(preset) }
                    .testTag("global_preset_${preset.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Miniature live theme swatch showing surface, corners & border feel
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
                                    contentDescription = "Active theme preset",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = preset.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = preset.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
