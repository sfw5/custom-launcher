package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal fun SettingsScreen(
    preferences: Any,
    installedApps: List<Any>,
    externalIconPacks: List<Any>,
    externalIconMap: Map<String, Any>,
    viewModel: Any,
    initialTab: Any? = null,
    scrollToTheme: Boolean = false,
    initialSectionKey: String? = null,
    feedStatusSummary: String = "",
    onNavigateBack: () -> Unit = {}
) {}
