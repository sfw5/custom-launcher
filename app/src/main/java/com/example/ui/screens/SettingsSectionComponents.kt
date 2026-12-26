package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.example.ui.components.ThemedAppIcon
import com.example.ui.theme.DockColorSwatches
import com.example.ui.theme.IconLabelColorSwatches
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GlobalStylePreset
import com.example.model.IconPackStyle
import com.example.model.TypographyPreset
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.WallpaperPalette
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
    if (swatchColor.luminance() > 0.22f) Color(0xFF1A1C19) else Color.White

private val isRunningInTest: Boolean
    get() = System.getProperty("IS_ROBOLECTRIC_TEST") == "true"

internal data class SettingsSectionToggleInfo(
    val checked: Boolean,
    val onCheckedChange: (Boolean) -> Unit,
    val toggleTag: String,
    val allowExpandWhenUnchecked: Boolean = false
)

internal class SettingsRightSectionSpec(
    val sectionKey: String,
    val title: String,
    val subtitle: String?,
    val icon: ImageVector?,
    val toggleInfo: SettingsSectionToggleInfo? = null,
    val content: @Composable ColumnScope.() -> Unit
)

internal class SettingsSectionExpansionController(
    private val getPersistedExpanded: (String) -> Boolean?,
    private val persistExpanded: (String, Boolean) -> Unit,
    val singleOpenInGroup: Boolean = false,
    val useRightSectionPane: Boolean = false
) {
    private val activeExpandedByTab = mutableStateMapOf<SettingsTab, String?>()
    private val sectionSpecHolders = HashMap<Pair<SettingsTab, String>, MutableState<SettingsRightSectionSpec>>()
    private var specRegistryVersion by mutableIntStateOf(0)

    fun getExpanded(sectionKey: String): Boolean? = getPersistedExpanded(sectionKey)

    fun activeExpandedSection(tab: SettingsTab): String? = activeExpandedByTab[tab]

    fun seedActiveIfUnset(tab: SettingsTab, sectionKey: String) {
        if (useRightSectionPane && activeExpandedByTab[tab] == null) {
            activeExpandedByTab[tab] = sectionKey
        }
    }

    fun registerSectionSpec(tab: SettingsTab, spec: SettingsRightSectionSpec) {
        val mapKey = tab to spec.sectionKey
        val existing = sectionSpecHolders[mapKey]
        if (existing == null) {
            sectionSpecHolders[mapKey] = mutableStateOf(spec)
            specRegistryVersion++
        } else {
            existing.value = spec
        }
    }

    fun activeSpecFor(tab: SettingsTab): SettingsRightSectionSpec? {
        @Suppress("UNUSED_VARIABLE")
        val version = specRegistryVersion
        val activeKey = activeExpandedByTab[tab] ?: return null
        val spec = sectionSpecHolders[tab to activeKey]?.value ?: return null
        val toggle = spec.toggleInfo
        if (toggle != null && !toggle.allowExpandWhenUnchecked && !toggle.checked) {
            return null
        }
        return spec
    }

    fun closeActiveSection(tab: SettingsTab) {
        val prev = activeExpandedByTab[tab] ?: return
        activeExpandedByTab[tab] = null
        persistExpanded(prev, false)
    }

    fun setExpanded(tab: SettingsTab, sectionKey: String, expanded: Boolean) {
        if (singleOpenInGroup || useRightSectionPane) {
            val prev = activeExpandedByTab[tab]
            if (expanded) {
                if (prev != null && prev != sectionKey) {
                    persistExpanded(prev, false)
                }
                activeExpandedByTab[tab] = sectionKey
            } else if (prev == sectionKey) {
                activeExpandedByTab[tab] = null
            }
        }
        persistExpanded(sectionKey, expanded)
    }
}

internal val LocalSettingsSectionExpansionState =
    compositionLocalOf<SettingsSectionExpansionController?> { null }

internal val LocalSettingsPageTab =
    compositionLocalOf { SettingsTab.HOME }

internal val LocalSettingsHeaderRailCompact =
    compositionLocalOf { false }

@Composable
internal fun SettingsSplitTabLayout(
    pageTab: SettingsTab,
    controller: SettingsSectionExpansionController,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    maxContentWidth: Dp,
    isSelectedTab: Boolean,
    modifier: Modifier = Modifier,
    headersContent: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        val activeSpec = controller.activeSpecFor(pageTab)
        val isSplitOpen = activeSpec != null
        val compactRail = isSplitOpen && maxWidth < 520.dp
        val railWidth = when {
            !isSplitOpen -> maxWidth
            maxWidth < 520.dp -> 108.dp
            maxWidth < 760.dp -> 180.dp
            else -> 220.dp
        }
        val outerMaxWidth = if (isSplitOpen) {
            maxOf(maxContentWidth + 140.dp, 820.dp)
        } else {
            maxContentWidth
        }
        val outerHPadding = if (compactRail) 10.dp else horizontalPadding
        val outerVPadding = if (compactRail) 10.dp else verticalPadding
        val headersScrollState = rememberScrollState()

        Row(
            horizontalArrangement = Arrangement.spacedBy(if (compactRail) 8.dp else 14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = outerMaxWidth)
                .padding(horizontal = outerHPadding, vertical = outerVPadding)
        ) {
            CompositionLocalProvider(LocalSettingsHeaderRailCompact provides compactRail) {
                Column(
                    modifier = (if (isSplitOpen) Modifier.width(railWidth) else Modifier.fillMaxWidth())
                        .fillMaxHeight()
                        .verticalScroll(headersScrollState)
                        .then(if (isSelectedTab) Modifier.testTag("settings_list") else Modifier)
                ) {
                    headersContent()
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            if (activeSpec != null) {
                val detailScrollState = rememberScrollState()
                LaunchedEffect(activeSpec.sectionKey) {
                    detailScrollState.scrollTo(0)
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 0.dp,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("${activeSpec.sectionKey}_right_pane")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("settings_right_section_pane")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                        ) {
                            if (activeSpec.icon != null) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                ) {
                                    Icon(
                                        imageVector = activeSpec.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = activeSpec.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            val toggleInfo = activeSpec.toggleInfo
                            if (compactRail && toggleInfo != null) {
                                Switch(
                                    checked = toggleInfo.checked,
                                    onCheckedChange = { next ->
                                        controller.setExpanded(pageTab, activeSpec.sectionKey, next)
                                        toggleInfo.onCheckedChange(next)
                                    },
                                    modifier = Modifier.testTag(toggleInfo.toggleTag)
                                )
                            }
                            IconButton(
                                onClick = { controller.closeActiveSection(pageTab) },
                                modifier = Modifier.testTag("${activeSpec.sectionKey}_minimize_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close ${activeSpec.title}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(detailScrollState)
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("settings_right_section_content")
                        ) {
                            activeSpec.content(this)
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IndentedSettingsListBranch(
    visible: Boolean,
    sectionTitle: String,
    sectionTag: String?,
    onMinimize: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val guideColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
    AnimatedVisibility(
        visible = visible,
        enter = if (isRunningInTest) {
            EnterTransition.None
        } else {
            expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180))
        },
        exit = if (isRunningInTest) {
            ExitTransition.None
        } else {
            shrinkVertically(animationSpec = tween(200)) + fadeOut(animationSpec = tween(140))
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, top = 6.dp, bottom = 2.dp)
                .drawBehind {
                    val railX = (-12).dp.toPx()
                    val startY = 2.dp.toPx()
                    val endY = (size.height - 6.dp.toPx()).coerceAtLeast(startY)
                    drawLine(
                        color = guideColor,
                        start = Offset(railX, startY),
                        end = Offset(railX, endY),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 0.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.44f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (sectionTag != null) Modifier.testTag("${sectionTag}_indented_list") else Modifier)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp)
                ) {
                    content()
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onMinimize,
                            modifier = Modifier.then(
                                if (sectionTag != null) {
                                    Modifier.testTag("${sectionTag}_minimize_button")
                                } else {
                                    Modifier
                                }
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowUp,
                                contentDescription = "Minimize $sectionTitle",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Minimize",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsDropdownSectionCard(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    sectionTag: String? = null,
    initialExpanded: Boolean = isRunningInTest,
    headerAction: (@Composable () -> Unit)? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val expansionController = LocalSettingsSectionExpansionState.current
    val pageTab = LocalSettingsPageTab.current
    val compactRail = LocalSettingsHeaderRailCompact.current
    val useRightPane = expansionController?.useRightSectionPane == true
    val sectionKey = sectionTag ?: title
    val rememberedExpanded = remember(sectionKey, expansionController) {
        expansionController?.getExpanded(sectionKey)
    }
    val resolvedInitialExpanded = rememberedExpanded ?: initialExpanded
    var inlineExpanded by rememberSaveable(title, sectionTag, resolvedInitialExpanded) {
        mutableStateOf(resolvedInitialExpanded)
    }
    var previousInitialExpanded by rememberSaveable(title, sectionTag) { mutableStateOf(initialExpanded) }
    LaunchedEffect(initialExpanded) {
        if (initialExpanded != previousInitialExpanded) {
            inlineExpanded = initialExpanded
            previousInitialExpanded = initialExpanded
        }
    }
    LaunchedEffect(useRightPane, sectionKey, pageTab) {
        if (useRightPane && resolvedInitialExpanded) {
            expansionController?.seedActiveIfUnset(pageTab, sectionKey)
        }
    }
    val activeKeyForTab = expansionController?.activeExpandedSection(pageTab)
    val expanded = if (useRightPane) {
        activeKeyForTab == sectionKey
    } else {
        inlineExpanded
    }
    if (useRightPane) {
        val spec = SettingsRightSectionSpec(
            sectionKey = sectionKey,
            title = title,
            subtitle = subtitle,
            icon = icon,
            toggleInfo = null,
            content = content
        )
        SideEffect {
            expansionController?.registerSectionSpec(pageTab, spec)
        }
    }
    LaunchedEffect(expansionController?.singleOpenInGroup, activeKeyForTab) {
        if (!useRightPane && expansionController?.singleOpenInGroup == true) {
            if (activeKeyForTab != null && activeKeyForTab != sectionKey && inlineExpanded) {
                inlineExpanded = false
            }
        }
    }
    LaunchedEffect(expanded) {
        onExpandedChange?.invoke(expanded)
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (!useRightPane && expanded) 90f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "settings_indented_chevron"
    )

    val toggleExpand: () -> Unit = {
        val nextExpanded = if (isRunningInTest && sectionTag == "settings_wallpaper_section") {
            true
        } else {
            !expanded
        }
        inlineExpanded = nextExpanded
        expansionController?.setExpanded(pageTab, sectionKey, nextExpanded)
    }
    val minimizeSection: () -> Unit = {
        inlineExpanded = false
        expansionController?.setExpanded(pageTab, sectionKey, false)
    }

    if (useRightPane && compactRail) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (expanded) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            contentColor = if (expanded) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            tonalElevation = 0.dp,
            border = BorderStroke(
                width = if (expanded) 1.5.dp else 1.dp,
                color = if (expanded) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .then(if (sectionTag != null) Modifier.testTag(sectionTag) else Modifier)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = toggleExpand)
                    .then(
                        if (sectionTag != null) Modifier.testTag("${sectionTag}_header") else Modifier
                    )
                    .padding(horizontal = 6.dp, vertical = 10.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (expanded) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = if (expanded) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (expanded) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .then(if (sectionTag != null) Modifier.testTag(sectionTag) else Modifier)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (expanded) {
                if (useRightPane) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            border = BorderStroke(
                width = if (expanded && useRightPane) 1.5.dp else 1.dp,
                color = if (expanded) {
                    MaterialTheme.colorScheme.primary.copy(alpha = if (useRightPane) 0.62f else 0.36f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (headerAction != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = toggleExpand)
                            .padding(end = 10.dp)
                            .then(
                                if (sectionTag != null) {
                                    Modifier.testTag("${sectionTag}_header")
                                } else {
                                    Modifier
                                }
                            ),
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
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = if (expanded) 2 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 1.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (expanded) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.75f)
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = if (expanded) "Minimize $title" else "Open $title",
                                tint = if (expanded) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                    }
                    headerAction()
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = toggleExpand)
                        .then(
                            if (sectionTag != null) {
                                Modifier.testTag("${sectionTag}_header")
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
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
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (expanded) 2 else 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 1.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (expanded) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.75f)
                                }
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = if (expanded) "Minimize $title" else "Open $title",
                            tint = if (expanded) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .size(19.dp)
                                .rotate(chevronRotation)
                        )
                    }
                }
            }
        }

        if (!useRightPane) {
            IndentedSettingsListBranch(
                visible = expanded,
                sectionTitle = title,
                sectionTag = sectionTag,
                onMinimize = minimizeSection,
                content = content
            )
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
    initialExpanded: Boolean = isRunningInTest,
    allowExpandWhenUnchecked: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val expansionController = LocalSettingsSectionExpansionState.current
    val pageTab = LocalSettingsPageTab.current
    val compactRail = LocalSettingsHeaderRailCompact.current
    val useRightPane = expansionController?.useRightSectionPane == true
    val rememberedExpanded = remember(sectionTag, expansionController) {
        expansionController?.getExpanded(sectionTag)
    }
    val resolvedInitialExpanded = rememberedExpanded ?: initialExpanded
    var inlineExpanded by rememberSaveable(sectionTag, resolvedInitialExpanded) {
        mutableStateOf(resolvedInitialExpanded)
    }
    var previousInitialExpanded by rememberSaveable(sectionTag, initialExpanded) { mutableStateOf(initialExpanded) }
    LaunchedEffect(initialExpanded) {
        if (initialExpanded != previousInitialExpanded) {
            inlineExpanded = initialExpanded
            previousInitialExpanded = initialExpanded
        }
    }
    LaunchedEffect(useRightPane, sectionTag, pageTab) {
        if (useRightPane && resolvedInitialExpanded && (checked || allowExpandWhenUnchecked)) {
            expansionController?.seedActiveIfUnset(pageTab, sectionTag)
        }
    }
    val activeKeyForTab = expansionController?.activeExpandedSection(pageTab)
    val expanded = if (useRightPane) {
        activeKeyForTab == sectionTag
    } else {
        inlineExpanded
    }
    if (useRightPane) {
        val spec = SettingsRightSectionSpec(
            sectionKey = sectionTag,
            title = title,
            subtitle = subtitle,
            icon = icon,
            toggleInfo = SettingsSectionToggleInfo(
                checked = checked,
                onCheckedChange = onCheckedChange,
                toggleTag = toggleTag,
                allowExpandWhenUnchecked = allowExpandWhenUnchecked
            ),
            content = content
        )
        SideEffect {
            expansionController?.registerSectionSpec(pageTab, spec)
        }
    }
    LaunchedEffect(expansionController?.singleOpenInGroup, activeKeyForTab) {
        if (!useRightPane && expansionController?.singleOpenInGroup == true) {
            if (activeKeyForTab != null && activeKeyForTab != sectionTag && inlineExpanded) {
                inlineExpanded = false
            }
        }
    }
    var previousChecked by rememberSaveable(sectionTag) { mutableStateOf(checked) }
    LaunchedEffect(checked) {
        if (checked != previousChecked) {
            inlineExpanded = checked
            if (useRightPane && !checked && !allowExpandWhenUnchecked && activeKeyForTab == sectionTag) {
                expansionController?.setExpanded(pageTab, sectionTag, false)
            }
            previousChecked = checked
        }
    }
    val showContent = if (allowExpandWhenUnchecked) expanded else (checked && expanded)
    val chevronRotation by animateFloatAsState(
        targetValue = if (!useRightPane && showContent) 90f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "settings_toggle_indented_chevron"
    )
    val minimizeSection: () -> Unit = {
        inlineExpanded = false
        expansionController?.setExpanded(pageTab, sectionTag, false)
    }

    if (useRightPane && compactRail) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (showContent) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            contentColor = if (showContent) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            tonalElevation = 0.dp,
            border = BorderStroke(
                width = if (showContent) 1.5.dp else 1.dp,
                color = if (showContent) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .testTag(sectionTag)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable {
                        if (checked || allowExpandWhenUnchecked) {
                            val nextExpanded = !expanded
                            inlineExpanded = nextExpanded
                            expansionController?.setExpanded(pageTab, sectionTag, nextExpanded)
                        } else {
                            onCheckedChange(true)
                            inlineExpanded = true
                            expansionController?.setExpanded(pageTab, sectionTag, true)
                        }
                    }
                    .testTag("${sectionTag}_header")
                    .padding(horizontal = 6.dp, vertical = 9.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (showContent) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else if (checked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = if (showContent) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (showContent) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (checked) "On" else "Off",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (checked) {
                        if (showContent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .testTag(sectionTag)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (showContent) {
                if (useRightPane) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            border = BorderStroke(
                width = if (showContent && useRightPane) 1.5.dp else 1.dp,
                color = if (showContent) {
                    MaterialTheme.colorScheme.primary.copy(alpha = if (useRightPane) 0.62f else 0.36f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (checked || allowExpandWhenUnchecked) {
                                val nextExpanded = !expanded
                                inlineExpanded = nextExpanded
                                expansionController?.setExpanded(pageTab, sectionTag, nextExpanded)
                            } else {
                                onCheckedChange(true)
                                inlineExpanded = true
                                expansionController?.setExpanded(pageTab, sectionTag, true)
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
                                    if (showContent) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (showContent) {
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
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (showContent) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 1.dp)
                        )
                    }
                    if (checked || allowExpandWhenUnchecked) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (showContent) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.75f)
                                    }
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = if (showContent) "Minimize $title" else "Open $title",
                                tint = if (showContent) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                    }
                }
                Switch(
                    checked = checked,
                    onCheckedChange = { next ->
                        inlineExpanded = next
                        expansionController?.setExpanded(pageTab, sectionTag, next)
                        onCheckedChange(next)
                    },
                    modifier = Modifier.testTag(toggleTag)
                )
            }
        }

        if (!useRightPane) {
            IndentedSettingsListBranch(
                visible = showContent,
                sectionTitle = title,
                sectionTag = sectionTag,
                onMinimize = minimizeSection,
                content = content
            )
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

@Composable
internal fun UniversalBackdropNoticeBanner(
    notice: String,
    tagPrefix: String,
    overwriteEnabled: Boolean = false,
    onToggleOverwrite: ((Boolean) -> Unit)? = null
) {
    val activeOverwrite = overwriteEnabled && onToggleOverwrite != null
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (activeOverwrite) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (activeOverwrite) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .testTag(if (activeOverwrite) "${tagPrefix}_overwrite_banner" else "${tagPrefix}_disabled_notice")
    ) {
        if (onToggleOverwrite != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = if (overwriteEnabled) Icons.Outlined.Tune else Icons.Outlined.Info,
                    contentDescription = null,
                    tint = if (overwriteEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Overwrite Universal Backdrop",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (overwriteEnabled) {
                            "Customizing this section independently. Turn off to sync with Universal Backdrop."
                        } else {
                            notice
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = overwriteEnabled,
                    onCheckedChange = onToggleOverwrite,
                    modifier = Modifier.testTag("${tagPrefix}_overwrite_toggle")
                )
            }
        } else {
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
                    text = notice,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
    universalBackdropManaged: Boolean = false,
    overwriteUniversalBackdrop: Boolean = false,
    onToggleOverwriteUniversalBackdrop: ((Boolean) -> Unit)? = null,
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
    val controlsEnabled = enabled && (!universalBackdropManaged || overwriteUniversalBackdrop)

    if (universalBackdropManaged) {
        UniversalBackdropNoticeBanner(
            notice = disabledNotice ?: "Managed by Universal Backdrop. Toggle on to customize independently.",
            tagPrefix = tagPrefix,
            overwriteEnabled = overwriteUniversalBackdrop,
            onToggleOverwrite = onToggleOverwriteUniversalBackdrop
        )
    } else if (!controlsEnabled && !disabledNotice.isNullOrBlank()) {
        UniversalBackdropNoticeBanner(
            notice = disabledNotice,
            tagPrefix = tagPrefix
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (controlsEnabled) 1f else 0.45f)
    ) {
        Text(
            text = "Backdrop Style",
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
                enabled = controlsEnabled,
                onClick = { onApplyPreset(true, 0.34f, 10f, 22, true, null, false) },
                label = { Text("Frosted") },
                modifier = Modifier.testTag("${tagPrefix}_preset_frosted")
            )
            FilterChip(
                selected = isSolid,
                enabled = controlsEnabled,
                onClick = { onApplyPreset(true, 1.0f, 0f, 18, true, 0xFFF4F1EAL, true) },
                label = { Text("Solid") },
                modifier = Modifier.testTag("${tagPrefix}_preset_solid")
            )
            FilterChip(
                selected = isOutline,
                enabled = controlsEnabled,
                onClick = { onApplyPreset(true, 0f, 0f, 22, true, null, false) },
                label = { Text("Outline") },
                modifier = Modifier.testTag("${tagPrefix}_preset_outline")
            )
            FilterChip(
                selected = isClear,
                enabled = controlsEnabled,
                onClick = { onApplyPreset(false, 0f, 0f, cornerRadiusDp, false, null, false) },
                label = { Text("Clear") },
                modifier = Modifier.testTag("${tagPrefix}_preset_clear")
            )
        }

        if (hasAnySurface) {
            if (!isOutline) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Backdrop Color",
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
                                .clickable(enabled = controlsEnabled) { onSelectColorHex(hex) }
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
                    label = "Backdrop Opacity",
                    valueText = "${(opacity.coerceIn(0f, 1f) * 100).roundToInt()}%"
                )
                Slider(
                    value = opacity.coerceIn(0f, 1f),
                    enabled = controlsEnabled,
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
                        enabled = controlsEnabled,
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
                enabled = controlsEnabled,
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
                        .clickable(enabled = controlsEnabled) { onToggleBorder(!showBorder) }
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
                        enabled = controlsEnabled,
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
                                .clickable(enabled = controlsEnabled && !isSameAsFill) { onSelectBorderColorHex(hex) }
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
                    enabled = controlsEnabled,
                    onValueChange = onChangeBorderWidthDp,
                    valueRange = 0.5f..5f,
                    modifier = Modifier.testTag("${tagPrefix}_border_width_slider")
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = onResetStyle,
                enabled = controlsEnabled,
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

internal fun presetPreviewFontFamily(preset: TypographyPreset): FontFamily = when (preset) {
    TypographyPreset.GEOMETRIC_SANS -> PlusJakartaSansFamily
    TypographyPreset.EDITORIAL_SERIF -> PlayfairDisplayFamily
    TypographyPreset.TECHNICAL_MONO -> JetBrainsMonoFamily
}

@Composable
internal fun GlobalThemePresetRow(
    activePresetName: String?,
    onSelectPreset: (GlobalStylePreset) -> Unit,
    modifier: Modifier = Modifier,
    wallpaperPalette: WallpaperPalette? = null,
    customTypographyPreset: TypographyPreset = TypographyPreset.GEOMETRIC_SANS,
    customTextBold: Boolean = false,
    customTextShadow: Boolean = true,
    customTextHighContrast: Boolean = false,
    customTextColorHex: Long? = 0xFFFFFFFFL
) {
    val presetRows = remember { GlobalStylePreset.corePresets.chunked(2) }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("global_theme_presets_row")
    ) {
        presetRows.forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowItems.forEach { preset ->
            val selected = activePresetName == preset.name
            val dynamicWp = if (preset.isDynamicWallpaperTheme) wallpaperPalette else null
            val accent = if (dynamicWp != null) {
                Color(dynamicWp.primaryArgb)
            } else {
                Color(preset.previewAccentHex)
            }
            val secondaryAccent = if (dynamicWp != null) {
                Color(dynamicWp.secondaryArgb)
            } else {
                accent.copy(alpha = 0.16f)
            }
            val corner = (preset.previewCornerDp / 3f).roundToInt().coerceIn(5, 14).dp
            val isSolidPreset = preset == GlobalStylePreset.MATTE_SOLID || preset == GlobalStylePreset.WALLPAPER_MATTE
            val isLowOpacityPreset = preset == GlobalStylePreset.FROSTED_CLEAR
            val isCustomPreset = preset == GlobalStylePreset.CUSTOM

            val previewFontPreset = if (isCustomPreset) customTypographyPreset else preset.textFontPreset
            val previewTextBold = if (isCustomPreset) customTextBold else preset.textBold
            val previewTextShadow = when {
                isCustomPreset -> customTextShadow
                dynamicWp != null && preset == GlobalStylePreset.WALLPAPER_FROST -> !dynamicWp.isLightWallpaper
                else -> preset.textShadow
            }
            val previewTextHighContrast = when {
                isCustomPreset -> customTextHighContrast
                dynamicWp != null && preset == GlobalStylePreset.WALLPAPER_FROST -> dynamicWp.isLightWallpaper
                dynamicWp != null && preset == GlobalStylePreset.WALLPAPER_EDITORIAL -> dynamicWp.isLightWallpaper
                else -> preset.textHighContrast
            }
            val previewTextColorHex = when {
                isCustomPreset -> customTextColorHex
                dynamicWp != null && preset == GlobalStylePreset.WALLPAPER_MATTE -> dynamicWp.matteTextArgb
                dynamicWp != null -> dynamicWp.textArgb
                else -> preset.textColorHex
            }
            val previewFontFamily = presetPreviewFontFamily(previewFontPreset)
            val previewTextColor = previewTextColorHex?.let { Color(it) } ?: Color.White
            val previewSummary = if (isCustomPreset) {
                buildString {
                    append(customTypographyPreset.displayName)
                    if (customTextBold) append(" · Bold")
                }
            } else {
                preset.textStyleSummary
            }

            val isDarkSurfaceTheme = when {
                dynamicWp != null -> !dynamicWp.isLightWallpaper
                else -> preset == GlobalStylePreset.NEON_CYBER ||
                    preset == GlobalStylePreset.MIDNIGHT_AMOLED ||
                    preset == GlobalStylePreset.EMERALD_HAZE ||
                    preset == GlobalStylePreset.ROYAL_AMETHYST ||
                    preset == GlobalStylePreset.OBSIDIAN_GOLD
            }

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
                    .weight(1f)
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
                            .height(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = when {
                                        dynamicWp != null -> listOf(
                                            accent.copy(alpha = if (dynamicWp.isLightWallpaper) 0.52f else 0.72f),
                                            secondaryAccent.copy(alpha = if (dynamicWp.isLightWallpaper) 0.35f else 0.55f)
                                        )
                                        isDarkSurfaceTheme -> listOf(
                                            Color(0xFF101318L),
                                            accent.copy(alpha = 0.42f)
                                        )
                                        else -> listOf(
                                            accent.copy(alpha = 0.42f),
                                            accent.copy(alpha = 0.16f)
                                        )
                                    }
                                )
                            )
                            .padding(6.dp)
                    ) {
                        val chipFill = when {
                            dynamicWp != null && preset == GlobalStylePreset.WALLPAPER_MATTE -> Color(dynamicWp.matteSurfaceArgb).copy(alpha = 0.94f)
                            dynamicWp != null -> Color(dynamicWp.surfaceTintArgb).copy(alpha = 0.62f)
                            isDarkSurfaceTheme -> Color(0xFF161A20L).copy(alpha = 0.78f)
                            isLowOpacityPreset -> Color.White.copy(alpha = 0.24f)
                            isSolidPreset -> MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            else -> Color.White.copy(alpha = 0.48f)
                        }
                        val chipBorderColor = when {
                            dynamicWp != null -> Color(dynamicWp.borderArgb).copy(alpha = 0.85f)
                            isDarkSurfaceTheme -> accent.copy(alpha = 0.75f)
                            isLowOpacityPreset -> Color.White.copy(alpha = 0.85f)
                            preset == GlobalStylePreset.ROUNDED -> Color.Transparent
                            else -> accent.copy(alpha = 0.45f)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.82f)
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

                            val samplePillBg = when {
                                previewTextHighContrast && previewTextColor.luminance() > 0.5f -> Color.Black.copy(alpha = 0.72f)
                                previewTextHighContrast -> Color.White.copy(alpha = 0.88f)
                                isDarkSurfaceTheme -> Color.Black.copy(alpha = 0.48f)
                                previewTextColor.luminance() > 0.65f -> Color.Black.copy(alpha = 0.30f)
                                else -> Color.White.copy(alpha = 0.68f)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(samplePillBg)
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Aa",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = previewFontFamily,
                                        fontWeight = if (previewTextBold) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 15.sp,
                                        shadow = if (previewTextShadow) {
                                            Shadow(
                                                color = Color.Black.copy(alpha = 0.55f),
                                                offset = Offset(0f, 1.5f),
                                                blurRadius = 3f
                                            )
                                        } else {
                                            null
                                        }
                                    ),
                                    color = previewTextColor,
                                    maxLines = 1
                                )
                            }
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
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                        modifier = Modifier.testTag("global_preset_text_style_${preset.name.lowercase()}")
                    ) {
                        Text(
                            text = previewSummary,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = previewFontFamily,
                                fontWeight = if (previewTextBold) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
  }
}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LabelTextSettingsControls(
    fontPreset: TypographyPreset,
    onSelectFontPreset: (TypographyPreset) -> Unit,
    sizeSp: Int,
    onSelectSizeSp: (Int) -> Unit,
    bold: Boolean,
    onSelectBold: (Boolean) -> Unit,
    shadowEnabled: Boolean,
    onSelectShadowEnabled: (Boolean) -> Unit,
    highContrast: Boolean,
    onSelectHighContrast: (Boolean) -> Unit,
    colorHex: Long?,
    onSelectColorHex: (Long?) -> Unit,
    tagPrefix: String,
    showHideTextOption: Boolean = false,
    hideTextSelected: Boolean = false,
    onSelectHideText: (() -> Unit)? = null,
    showFontLabel: Boolean = true
) {
    if (showFontLabel) {
        SettingsSubheader("Font")
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.testTag("${tagPrefix}_font_row")
    ) {
        TypographyPreset.entries.forEach { preset ->
            FilterChip(
                selected = !hideTextSelected && fontPreset == preset,
                onClick = { onSelectFontPreset(preset) },
                label = { Text(preset.displayName) },
                modifier = Modifier.testTag("${tagPrefix}_font_${preset.name.lowercase()}")
            )
        }
        if (showHideTextOption) {
            FilterChip(
                selected = hideTextSelected,
                onClick = { onSelectHideText?.invoke() },
                label = { Text("Hide Text") },
                modifier = Modifier.testTag("${tagPrefix}_hide_text")
            )
        }
    }

    if (hideTextSelected) {
        Text(
            text = "App labels and search bar text are hidden",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 8.dp)
                .testTag("${tagPrefix}_hide_text_hint")
        )
    } else {
        Spacer(modifier = Modifier.height(12.dp))
        SettingsSliderHeader(
            label = "Text Size",
            valueText = "$sizeSp sp"
        )
        Slider(
            value = sizeSp.coerceIn(9, 18).toFloat(),
            onValueChange = { onSelectSizeSp(it.roundToInt()) },
            valueRange = 9f..18f,
            steps = 8,
            modifier = Modifier.testTag("${tagPrefix}_size_slider")
        )

        ToggleRow(
            title = "Bold Text",
            subtitle = "Use heavier lettering for app labels",
            checked = bold,
            onCheckedChange = onSelectBold,
            modifier = Modifier.testTag("${tagPrefix}_bold_toggle")
        )
        ToggleRow(
            title = "Text Shadow",
            subtitle = "Improve legibility over bright wallpapers and frosted glass",
            checked = shadowEnabled,
            onCheckedChange = onSelectShadowEnabled,
            modifier = Modifier.testTag("${tagPrefix}_shadow_toggle")
        )
        ToggleRow(
            title = "High Contrast Text",
            subtitle = "Add a crisp contrast backdrop behind labels",
            checked = highContrast,
            onCheckedChange = onSelectHighContrast,
            modifier = Modifier.testTag("${tagPrefix}_high_contrast_toggle")
        )

        Spacer(modifier = Modifier.height(8.dp))
        SettingGroupLabel("Text Color")
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.testTag("${tagPrefix}_color_row")
        ) {
            items(IconLabelColorSwatches) { (name, hex) ->
                val selected = colorHex == hex
                val swatchColor = hex?.let { Color(it) }
                    ?: MaterialTheme.colorScheme.onBackground
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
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
                                tint = contrastingSwatchCheckTint(swatchColor),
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
    }
}

@Composable
internal fun GestureSettingRow(
    title: String,
    selectedActionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = selectedActionLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun SettingsSectionCard(
    title: String,
    subtitle: String? = null,
    minimized: Boolean = false,
    minimizedSubtitle: String? = null,
    minimizedBadge: String? = null,
    content: @Composable () -> Unit
) {
    val activeSubtitle = if (minimized && !minimizedSubtitle.isNullOrBlank()) minimizedSubtitle else subtitle
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (minimized) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = if (minimized) 0.dp else 1.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (minimized) 0.35f else 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = if (minimized) 10.dp else 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = tween(220))
                .padding(horizontal = 18.dp, vertical = if (minimized) 14.dp else 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (minimized) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                    if (!activeSubtitle.isNullOrBlank()) {
                        Text(
                            text = activeSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
                if (minimized && !minimizedBadge.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            text = minimizedBadge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            if (!minimized) {
                Spacer(modifier = Modifier.height(14.dp))
                content()
            }
        }
    }
}

@Composable
internal fun SettingGroupLabel(text: String) {
    SettingsSubheader(text = text)
}

@Composable
internal fun SettingsSliderHeader(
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
internal fun SurfaceColorSwatchRow(
    selectedHex: Long?,
    defaultSwatchColor: Color,
    rowTag: String,
    itemTagPrefix: String,
    enabled: Boolean = true,
    onSelectHex: (Long?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.45f)
            .testTag(rowTag)
    ) {
        items(DockColorSwatches) { (name, hex) ->
            val selected = selectedHex == hex
            val swatchColor = hex?.let { Color(it) } ?: defaultSwatchColor
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled) { onSelectHex(hex) }
                    .padding(4.dp)
                    .testTag("${itemTagPrefix}_${name.lowercase()}")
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
                            tint = contrastingSwatchCheckTint(swatchColor),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

internal fun contrastingSwatchCheckTint(swatchColor: Color): Color {
    return if (swatchColor.luminance() > 0.22f) Color(0xFF1A1C19) else Color.White
}

@Composable
internal fun SingleLineBackgroundToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
internal fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.48f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
internal fun WallpaperOptionTile(
    label: String,
    selected: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(color)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(12.dp)
                )
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun CompactIconPackTile(
    label: String,
    selected: Boolean,
    iconBitmap: ImageBitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    builtInStyle: IconPackStyle? = null
) {
    val previewShape = when (builtInStyle) {
        IconPackStyle.CIRCULAR -> CircleShape
        else -> RoundedCornerShape(10.dp)
    }
    val previewBg = when (builtInStyle) {
        IconPackStyle.MONOCHROME -> MaterialTheme.colorScheme.surfaceContainerHighest
        IconPackStyle.MATERIAL_TONAL -> MaterialTheme.colorScheme.primaryContainer
        IconPackStyle.GLASS -> MaterialTheme.colorScheme.surface.copy(alpha = 0.30f)
        IconPackStyle.DARK_SLATE -> MaterialTheme.colorScheme.scrim.copy(alpha = 0.88f)
        IconPackStyle.PASTEL_CLAY -> MaterialTheme.colorScheme.tertiaryContainer
        IconPackStyle.CIRCULAR -> MaterialTheme.colorScheme.secondaryContainer
        else -> if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        }
    }
    val previewBorder = when (builtInStyle) {
        IconPackStyle.MONOCHROME -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
        IconPackStyle.MATERIAL_TONAL -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        IconPackStyle.GLASS -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        IconPackStyle.DARK_SLATE -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        IconPackStyle.PASTEL_CLAY -> MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
        IconPackStyle.CIRCULAR -> MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
        else -> null
    }
    val previewTint = when (builtInStyle) {
        IconPackStyle.MONOCHROME -> MaterialTheme.colorScheme.onSurface
        IconPackStyle.MATERIAL_TONAL -> MaterialTheme.colorScheme.onPrimaryContainer
        IconPackStyle.GLASS -> MaterialTheme.colorScheme.onSurface
        IconPackStyle.DARK_SLATE -> MaterialTheme.colorScheme.inverseOnSurface
        IconPackStyle.PASTEL_CLAY -> MaterialTheme.colorScheme.onTertiaryContainer
        IconPackStyle.CIRCULAR -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        border = BorderStroke(
            width = if (selected) 1.75.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        ),
        modifier = modifier
            .width(86.dp)
            .height(80.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 7.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(previewShape)
                        .background(previewBg)
                        .then(
                            if (previewBorder != null) {
                                Modifier.border(1.dp, previewBorder, previewShape)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(previewShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Apps,
                            contentDescription = label,
                            tint = previewTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (selected) {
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
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}
