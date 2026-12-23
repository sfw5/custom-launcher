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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal data class SectionPresetItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentHex: Long,
    val selected: Boolean,
    val icon: ImageVector? = null,
    val isClearPreview: Boolean = false,
    val isOutlinePreview: Boolean = false,
    val isSolidPreview: Boolean = false,
    val cornerDp: Int = 10,
    val onClick: () -> Unit
)

@Composable
internal fun SectionPresetStrip(
    presets: List<SectionPresetItem>,
    rowTag: String,
    title: String = "Presets",
    showBottomDivider: Boolean = true,
    showPreviewBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (title.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.1.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(rowTag)
        ) {
            items(presets, key = { it.id }) { preset ->
                val accent = Color(preset.accentHex)
                val previewCorner = preset.cornerDp.coerceIn(4, 16).dp
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (preset.selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (preset.selected) 2.dp else 1.dp,
                        color = if (preset.selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        }
                    ),
                    modifier = Modifier
                        .width(114.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { preset.onClick() }
                        .testTag("${rowTag}_${preset.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(if (showPreviewBar) 9.dp else 11.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (showPreviewBar) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                accent.copy(alpha = 0.36f),
                                                accent.copy(alpha = 0.14f)
                                            )
                                        )
                                    )
                                    .padding(5.dp)
                            ) {
                                val chipFill = when {
                                    preset.isClearPreview -> Color.Transparent
                                    preset.isOutlinePreview -> Color.Transparent
                                    preset.isSolidPreview -> MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                                    else -> Color.White.copy(alpha = 0.42f)
                                }
                                val chipBorder = when {
                                    preset.isClearPreview -> Color.White.copy(alpha = 0.25f)
                                    preset.isOutlinePreview -> Color.White.copy(alpha = 0.9f)
                                    preset.isSolidPreview -> accent.copy(alpha = 0.45f)
                                    else -> Color.White.copy(alpha = 0.65f)
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .fillMaxWidth(0.74f)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(previewCorner))
                                        .background(chipFill)
                                        .border(
                                            width = if (preset.isOutlinePreview) 1.4.dp else 0.8.dp,
                                            color = chipBorder,
                                            shape = RoundedCornerShape(previewCorner)
                                        )
                                ) {
                                    if (preset.icon != null) {
                                        Icon(
                                            imageVector = preset.icon,
                                            contentDescription = null,
                                            tint = if (preset.isSolidPreview) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                Color.White
                                            },
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }

                                if (preset.selected) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "Selected preset ${preset.title}",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (!showPreviewBar && preset.selected) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .padding(start = 4.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Selected preset ${preset.title}",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = preset.subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (showBottomDivider) {
            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(
                modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        }
    }
}

@Composable
internal fun PresetControlledSection(
    rowTag: String,
    presets: List<SectionPresetItem>,
    activePresetId: String?,
    onSelectPreset: (SectionPresetItem) -> Unit,
    onDisablePreset: () -> Unit,
    title: String = "Presets",
    showPreviewBar: Boolean = true,
    showPresetListOnly: Boolean = false,
    onTogglePresetListOnly: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
    customizationContent: @Composable ColumnScope.() -> Unit
) {
    val activePreset = presets.firstOrNull { it.id == activePresetId }
    val resolvedPresets = presets.map { item ->
        val isSelected = item.id == activePresetId
        item.copy(
            selected = isSelected,
            onClick = {
                if (isSelected) {
                    onDisablePreset()
                } else {
                    onSelectPreset(item)
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(200))
    ) {
        if (onTogglePresetListOnly != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.1.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable { onTogglePresetListOnly(!showPresetListOnly) }
                        .padding(horizontal = 6.dp)
                        .testTag("${rowTag}_list_toggle")
                ) {
                    Text(
                        text = "Preset list",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = showPresetListOnly,
                        onCheckedChange = null
                    )
                }
            }
        }

        if (showPresetListOnly) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${rowTag}_list")
            ) {
                resolvedPresets.forEach { preset ->
                    val accent = Color(preset.accentHex)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (preset.selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (preset.selected) 2.dp else 1.dp,
                            color = if (preset.selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { preset.onClick() }
                            .testTag("${rowTag}_list_${preset.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accent.copy(alpha = 0.25f))
                                    .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            ) {
                                if (preset.icon != null) {
                                    Icon(
                                        imageVector = preset.icon,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (preset.selected) "${preset.subtitle} · Active (tap to disable)" else preset.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (preset.selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Selected preset ${preset.title}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            SectionPresetStrip(
                presets = resolvedPresets,
                rowTag = rowTag,
                title = if (onTogglePresetListOnly != null) "" else title,
                showBottomDivider = activePreset == null,
                showPreviewBar = showPreviewBar
            )
        }

        if (activePreset != null && !showPresetListOnly) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${rowTag}_minimized_notice")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${activePreset.title} preset active · Tap preset again to disable & customize",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = activePreset == null && !showPresetListOnly,
            enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(160)),
            exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(120))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${rowTag}_customization_content"),
                content = customizationContent
            )
        }
    }
}
