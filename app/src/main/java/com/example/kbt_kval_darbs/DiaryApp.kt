package com.example.kbt_kval_darbs

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kbt_kval_darbs.ui.viewmodels.DiaryContent
import com.example.kbt_kval_darbs.ui.viewmodels.DiaryAction
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalResources
import androidx.compose.runtime.rememberCoroutineScope
import com.example.kbt_kval_darbs.ui.navigation.AppDestinations
import com.example.kbt_kval_darbs.ui.screens.CompleteEntryScreen
import com.example.kbt_kval_darbs.ui.screens.HomeScreen
import com.example.kbt_kval_darbs.ui.screens.ImportPreviewDialog
import com.example.kbt_kval_darbs.ui.screens.NewEntryScreen
import com.example.kbt_kval_darbs.ui.screens.OneTimePopup
import com.example.kbt_kval_darbs.ui.screens.SettingsScreen
import com.example.kbt_kval_darbs.ui.screens.StoredEntriesScreen
import com.example.kbt_kval_darbs.ui.screens.StatisticsScreen
import com.example.kbt_kval_darbs.ui.screens.EntriesTab
import com.example.kbt_kval_darbs.ui.viewmodels.CbtViewModel
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.saveable.rememberSaveableStateHolder

@Composable
fun KBT_Kval_DarbsApp(
    viewModel: CbtViewModel,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRemindersChange: (Boolean) -> Unit = {}
) {
    var destination by rememberSaveable { mutableStateOf(AppDestinations.HOME) }
    var activeEntryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var scrollToEntryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var requestedTab by rememberSaveable { mutableStateOf(EntriesTab.ALL) }
    val needsDiary = activeEntryId != null || destination == AppDestinations.COMPLETE ||
        destination == AppDestinations.STORED || destination == AppDestinations.STATISTICS
    val content = if (needsDiary) viewModel.content.collectAsStateWithLifecycle().value
        else DiaryContent.Loading
    val action by viewModel.action.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val showWelcome by viewModel.showWelcomePopup.collectAsStateWithLifecycle()
    val working = action == DiaryAction.Working || (action as? DiaryAction.Saved)?.reflectionEntry != null
    val entries = (content as? DiaryContent.Ready)?.entries.orEmpty()
    val activeEntry = activeEntryId?.let { id -> entries.firstOrNull { it.id == id } }
    val routeState = rememberSaveableStateHolder()
    val editorKey = when (destination) {
        AppDestinations.NEW, AppDestinations.COMPLETE -> "${destination.name}:${activeEntryId ?: "new"}"
        else -> null
    }
    var editorDirty by rememberSaveable { mutableStateOf(false) }
    var discardNavigation by remember { mutableStateOf<(() -> Unit)?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val snackbarScope = rememberCoroutineScope()

    fun clearEditor() {
        editorKey?.let(routeState::removeState)
        editorDirty = false
    }

    fun navigate(next: AppDestinations, entryId: Long? = null, resetEntriesTab: Boolean = false) {
        if (working || (next == destination && entryId == activeEntryId && !resetEntriesTab)) return
        val leave = {
            clearEditor()
            if (resetEntriesTab) requestedTab = EntriesTab.ALL
            activeEntryId = entryId
            destination = next
        }
        if (editorKey != null && editorDirty) discardNavigation = leave else leave()
    }

    fun goBack() = navigate(
        if (activeEntryId != null) AppDestinations.STORED else AppDestinations.HOME
    )

    BackHandler(enabled = destination != AppDestinations.HOME || working, onBack = ::goBack)
    LaunchedEffect(action, content) {
        when (val result = action) {
            is DiaryAction.Saved -> {
                val reflectionEntry = result.reflectionEntry
                if (reflectionEntry != null) {
                    if (content != DiaryContent.Unavailable && reflectionEntry !in entries) return@LaunchedEffect
                    clearEditor()
                    activeEntryId = result.id
                    destination = AppDestinations.COMPLETE
                    viewModel.acknowledgeAction()
                    return@LaunchedEffect
                }
                clearEditor()
                activeEntryId = null
                requestedTab = EntriesTab.ALL
                routeState.removeState("entries")
                scrollToEntryId = result.id
                destination = AppDestinations.STORED
                viewModel.acknowledgeAction()
            }
            is DiaryAction.Feedback -> {
                val message = if (result.count == null) resources.getString(result.message)
                else resources.getString(result.message, result.count)
                viewModel.acknowledgeAction()
                snackbarScope.launch { snackbar.showSnackbar(message) }
            }
            else -> Unit
        }
    }

    discardNavigation?.let { leave ->
        AlertDialog(
            onDismissRequest = { discardNavigation = null },
            title = { Text(stringResource(R.string.discard_draft_title)) },
            text = { Text(stringResource(R.string.discard_draft_message)) },
            confirmButton = {
                TextButton(onClick = {
                    discardNavigation = null
                    leave()
                }) { Text(stringResource(R.string.discard_draft)) }
            },
            dismissButton = {
                TextButton(onClick = { discardNavigation = null }) {
                    Text(stringResource(R.string.keep_editing))
                }
            }
        )
    }

    val preview = action as? DiaryAction.ImportPreview
    if (preview != null) {
        ImportPreviewDialog(
            entries = preview.entries,
            onCancel = { viewModel.cancelImport(preview) },
            onConfirm = { viewModel.confirmImport(preview) }
        )
    }

    OneTimePopup(showDialog = showWelcome, onDismiss = { viewModel.setWelcomeVisible(false) })

    val screen: @Composable () -> Unit = {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = { if (working) LinearProgressIndicator(Modifier.fillMaxWidth()) }
        ) { innerPadding ->
            val modifier = Modifier.padding(innerPadding)
            if (needsDiary && content !is DiaryContent.Ready) {
                DiaryStatus(modifier, content == DiaryContent.Loading, R.string.diary_load_failed, R.string.retry_action, viewModel::retry)
            } else if ((activeEntryId != null || destination == AppDestinations.COMPLETE) && activeEntry == null) {
                DiaryStatus(modifier, false, R.string.diary_entry_missing, R.string.nav_entries) { navigate(AppDestinations.STORED) }
            } else {
                when (destination) {
                    AppDestinations.HOME -> HomeScreen(
                        modifier = modifier,
                        onNavigateToNewEntry = { navigate(AppDestinations.NEW) },
                        onNavigateToFinishEntries = {
                            routeState.removeState("entries")
                            requestedTab = EntriesTab.PENDING
                            navigate(AppDestinations.STORED)
                        },
                        onNavigateToEntries = {
                            routeState.removeState("entries")
                            requestedTab = EntriesTab.ALL
                            navigate(AppDestinations.STORED)
                        },
                        onNavigateToSettings = { navigate(AppDestinations.SETTINGS) },
                        onNavigateToStatistics = { navigate(AppDestinations.STATISTICS) }
                    )
                    AppDestinations.NEW -> routeState.SaveableStateProvider(checkNotNull(editorKey)) {
                        NewEntryScreen(
                            modifier = modifier,
                            entryToEdit = activeEntry,
                            onBack = ::goBack,
                            onSave = { viewModel.saveEntry(it) },
                            onSaveAndContinue = { viewModel.saveEntry(it, openReflection = true) },
                            onDirtyChanged = { editorDirty = it },
                            isSaving = working,
                            showBodyAreas = settings.showBodyAreas,
                            defaultAnxiety = settings.defaultAnxiety
                        )
                    }
                    AppDestinations.COMPLETE -> activeEntry?.let {
                        routeState.SaveableStateProvider(checkNotNull(editorKey)) {
                            CompleteEntryScreen(
                                modifier = modifier,
                                entry = it,
                                onBack = ::goBack,
                                onComplete = { entry -> viewModel.saveEntry(entry) },
                                onEditCapture = { navigate(AppDestinations.NEW, it.id) },
                                onDirtyChanged = { editorDirty = it },
                                isSaving = working
                            )
                        }
                    }
                    AppDestinations.STORED -> routeState.SaveableStateProvider("entries") {
                        StoredEntriesScreen(
                            modifier = modifier,
                            entries = entries,
                            scrollToEntryId = scrollToEntryId,
                            initialTab = requestedTab,
                            onOpenEntry = {
                                navigate(AppDestinations.COMPLETE, it.id)
                            },
                            onNewEntry = { navigate(AppDestinations.NEW) },
                            onDelete = viewModel::deleteEntry,
                            onScrollFinished = { scrollToEntryId = null }
                        )
                    }
                    AppDestinations.STATISTICS -> StatisticsScreen(modifier, entries)
                    AppDestinations.SETTINGS -> SettingsScreen(
                        modifier = modifier,
                        settings = settings,
                        onUpdateSettings = viewModel::updateSettings,
                        onRemindersChange = onRemindersChange,
                        onResetWelcome = { viewModel.setWelcomeVisible(true) },
                        onExport = onExport,
                        onImport = onImport,
                        onDeleteAllData = viewModel::deleteAllEntries
                    )
                }
            }
        }
    }

    if (destination == AppDestinations.HOME) {
        screen()
    } else {
        NavigationSuiteScaffold(
            navigationSuiteItems = {
                AppDestinations.entries.filter { it.showInNavBar }.forEach { destinationItem ->
                    item(
                        icon = {
                            Icon(painterResource(destinationItem.icon), stringResource(destinationItem.labelRes), Modifier.size(24.dp))
                        },
                        alwaysShowLabel = false,
                        selected = destinationItem == destination,
                        onClick = {
                            navigate(destinationItem, resetEntriesTab = destinationItem == AppDestinations.STORED)
                        }
                    )
                }
            }
        ) {
            screen()
        }
    }
}

@Composable
private fun DiaryStatus(
    modifier: Modifier,
    loading: Boolean,
    message: Int,
    action: Int,
    onAction: () -> Unit
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (loading) {
            CircularProgressIndicator()
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(message), modifier = Modifier.padding(16.dp))
                Button(onClick = onAction) { Text(stringResource(action)) }
            }
        }
    }
}
