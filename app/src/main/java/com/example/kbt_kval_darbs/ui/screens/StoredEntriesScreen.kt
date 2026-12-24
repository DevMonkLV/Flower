package com.example.kbt_kval_darbs.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.imePadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kbt_kval_darbs.R
import com.example.kbt_kval_darbs.ui.components.diaryDate
import com.example.kbt_kval_darbs.data.models.CbtEntry
import com.example.kbt_kval_darbs.ui.theme.CompletedGreenContainer
import com.example.kbt_kval_darbs.ui.theme.CompletedGreenText
import com.example.kbt_kval_darbs.ui.theme.LeafGreen
import com.example.kbt_kval_darbs.ui.theme.PendingYellowContainer
import com.example.kbt_kval_darbs.ui.theme.PendingYellowText

enum class EntriesTab { ALL, PENDING, COMPLETED }

internal fun filterEntries(entries: List<CbtEntry>, tab: EntriesTab, searchQuery: String): List<CbtEntry> {
    val query = searchQuery.trim()
    return entries.filter { entry ->
        val matchesTab = when (tab) {
            EntriesTab.ALL -> true
            EntriesTab.PENDING -> entry.isPending
            EntriesTab.COMPLETED -> !entry.isPending
        }
        matchesTab && (query.isEmpty() ||
            entry.situation.contains(query, ignoreCase = true) ||
            entry.prediction.contains(query, ignoreCase = true) ||
            entry.otherBehavior.contains(query, ignoreCase = true) ||
            entry.actualOutcome.contains(query, ignoreCase = true) ||
            entry.learnedLesson.contains(query, ignoreCase = true))
    }
}

private sealed interface EntryListRow {
    data class Section(val title: Int) : EntryListRow
    data class Entry(val value: CbtEntry) : EntryListRow
}

@Composable
fun StoredEntriesScreen(
    modifier: Modifier = Modifier,
    entries: List<CbtEntry>,
    scrollToEntryId: Long? = null,
    initialTab: EntriesTab = EntriesTab.ALL,
    onOpenEntry: (CbtEntry) -> Unit,
    onNewEntry: () -> Unit,
    onDelete: (Long) -> Unit,
    onScrollFinished: () -> Unit
) {
    var selectedTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    var showSearchField by rememberSaveable { mutableStateOf(false) }
    var entryIdToDelete by rememberSaveable { mutableStateOf<Long?>(null) }

    if (entryIdToDelete != null) {
        AlertDialog(
            onDismissRequest = { entryIdToDelete = null },
            title = { Text(stringResource(R.string.delete_confirmation_title)) },
            text = { Text(stringResource(R.string.delete_confirmation_msg)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        entryIdToDelete?.let { onDelete(it) }
                        entryIdToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.delete_entry))
                }
            },
            dismissButton = {
                Button(onClick = { entryIdToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    val pendingCount = remember(entries) { entries.count { it.isPending } }
    val completedCount = remember(entries) { entries.count { !it.isPending } }

    val rows = key(entries, selectedTab, searchQuery) {
        produceState<List<EntryListRow>?>(null) {
            if (searchQuery.isNotBlank()) delay(120)
            value = withContext(Dispatchers.Default) {
                val matches = filterEntries(entries, selectedTab, searchQuery)
                if (selectedTab != EntriesTab.ALL) {
                    matches.map(EntryListRow::Entry)
                } else {
                    buildList {
                        for ((pending, title) in listOf(true to R.string.pending_tab, false to R.string.completed_tab)) {
                            val group = matches.filter { it.isPending == pending }
                            if (group.isNotEmpty()) {
                                add(EntryListRow.Section(title))
                                group.forEach { add(EntryListRow.Entry(it)) }
                            }
                        }
                    }
                }
            }
        }.value
    }
    val listState = rememberLazyListState()
    LaunchedEffect(scrollToEntryId, rows) {
        val target = scrollToEntryId ?: return@LaunchedEffect
        val index = rows?.indexOfFirst { it is EntryListRow.Entry && it.value.id == target } ?: return@LaunchedEffect
        if (index >= 0) {
            listState.scrollToItem(index)
            onScrollFinished()
        }
    }

    Column(modifier = modifier.fillMaxSize().imePadding()) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.nav_entries),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Row {
                IconButton(onClick = {
                    showSearchField = !showSearchField
                    if (!showSearchField) searchQuery = ""
                }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = stringResource(R.string.search_action),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        if (showSearchField) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.search_hint)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary)
            )
        }

        Spacer(Modifier.height(8.dp))

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTab == EntriesTab.ALL,
                onClick = { selectedTab = EntriesTab.ALL },
                label = { Text("${stringResource(R.string.filter_all)} (${entries.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )

            FilterChip(
                selected = selectedTab == EntriesTab.PENDING,
                onClick = { selectedTab = EntriesTab.PENDING },
                label = { Text("${stringResource(R.string.pending_tab)} ($pendingCount)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = Color.White
                )
            )

            FilterChip(
                selected = selectedTab == EntriesTab.COMPLETED,
                onClick = { selectedTab = EntriesTab.COMPLETED },
                label = { Text("${stringResource(R.string.completed_tab)} ($completedCount)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = Color.White
                )
            )
        }

        Spacer(Modifier.height(12.dp))

        if (rows == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (rows.isEmpty()) {
            val emptyMessage = when {
                entries.isEmpty() -> R.string.no_saved_entries
                searchQuery.isNotBlank() -> R.string.no_matching_entries
                selectedTab == EntriesTab.PENDING -> R.string.no_pending_entries
                else -> R.string.no_completed_entries
            }
            Box(Modifier.fillMaxSize().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(emptyMessage),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    when (emptyMessage) {
                        R.string.no_saved_entries -> Button(onClick = onNewEntry) {
                            Text(stringResource(R.string.nav_new_entry))
                        }
                        R.string.no_matching_entries -> Button(onClick = {
                            focusManager.clearFocus()
                            searchQuery = ""
                        }) {
                            Text(stringResource(R.string.clear_entry_search))
                        }
                        else -> Button(onClick = { selectedTab = EntriesTab.ALL }) {
                            Text(stringResource(R.string.view_all_entries))
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = rows,
                    key = { row ->
                        when (row) {
                            is EntryListRow.Section -> "section-${row.title}"
                            is EntryListRow.Entry -> row.value.id
                        }
                    },
                    contentType = { if (it is EntryListRow.Section) "section" else "entry" }
                ) { row ->
                    when (row) {
                        is EntryListRow.Section -> Text(
                            stringResource(row.title),
                            modifier = Modifier.semantics { heading() }.padding(vertical = 4.dp),
                            style = MaterialTheme.typography.titleMedium
                        )
                        is EntryListRow.Entry -> EntryCardItem(
                            entry = row.value,
                            onClick = { onOpenEntry(row.value) },
                            onDeleteClick = { entryIdToDelete = row.value.id }
                        )
                    }
                }
                item(key = "bottom", contentType = "spacing") { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun EntryCardItem(
    entry: CbtEntry,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val iconBgColor = if (entry.isPending) Color(0xFFEDE7FB) else Color(0xFFE4F7EC)
    val iconColor = if (entry.isPending) MaterialTheme.colorScheme.primary else LeafGreen

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circle Sprout Icon
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_flower_mark),
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            // Details Column
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.situation.takeIf { it.isNotBlank() } ?: stringResource(R.string.nav_new_entry),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(Modifier.width(6.dp))

                    if (entry.isPending) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(PendingYellowContainer)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.pending_badge),
                                color = PendingYellowText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(CompletedGreenContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check_circle),
                                contentDescription = stringResource(R.string.completed_entry_status),
                                tint = CompletedGreenText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                val preview = entry.prediction.ifBlank { entry.actualOutcome }
                if (!entry.isPending || preview.isNotBlank()) {
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = diaryDate(entry.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    )

                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.delete_entry),
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.width(4.dp))

            Icon(
                painter = painterResource(R.drawable.ic_chevron),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
