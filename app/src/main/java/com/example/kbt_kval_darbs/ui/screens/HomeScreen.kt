package com.example.kbt_kval_darbs.ui.screens

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.kbt_kval_darbs.ui.components.FlowerNavDashboard

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onNavigateToNewEntry: () -> Unit,
    onNavigateToFinishEntries: () -> Unit,
    onNavigateToEntries: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToStatistics: () -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val availableHeight = maxHeight
        val topInset = (availableHeight * 0.05f).coerceIn(16.dp, 40.dp)
        Column(
            modifier = Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = topInset, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FlowerNavDashboard(
                availableHeight = availableHeight,
                onNewEntryClick = onNavigateToNewEntry,
                onFinishEntriesClick = onNavigateToFinishEntries,
                onEntriesClick = onNavigateToEntries,
                onSettingsClick = onNavigateToSettings,
                onStatisticsClick = onNavigateToStatistics
            )
        }
    }
}
