package com.example.kbt_kval_darbs.ui.viewmodels

import android.content.SharedPreferences
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kbt_kval_darbs.R
import com.example.kbt_kval_darbs.data.models.CbtEntry
import com.example.kbt_kval_darbs.data.models.DIARY_FIELD_CHARACTER_LIMIT
import com.example.kbt_kval_darbs.data.models.hasOversizedText
import com.example.kbt_kval_darbs.data.transfer.DiaryCsvLimitException
import com.example.kbt_kval_darbs.data.repository.CbtRepository
import com.example.kbt_kval_darbs.data.models.DiarySettings
import com.example.kbt_kval_darbs.data.transfer.DiaryDocuments
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface DiaryContent {
    data object Loading : DiaryContent
    data object Unavailable : DiaryContent
    data class Ready(val entries: List<CbtEntry>) : DiaryContent
}

sealed interface DiaryAction {
    data object Idle : DiaryAction
    data object Working : DiaryAction
    data class ImportPreview(val entries: List<CbtEntry>) : DiaryAction
    data class Saved(val id: Long, val reflectionEntry: CbtEntry? = null) : DiaryAction
    data class Feedback(@param:StringRes val message: Int, val count: Int? = null) : DiaryAction
}

class CbtViewModel(
    private val repository: CbtRepository,
    private val prefs: SharedPreferences,
    private val documents: DiaryDocuments
) : ViewModel() {
    private val welcome = MutableStateFlow(prefs.getBoolean("show_welcome", true))
    val showWelcomePopup = welcome.asStateFlow()

    private val settingsState = MutableStateFlow(DiarySettings.readFrom(prefs))
    val settings = settingsState.asStateFlow()

    fun updateSettings(update: (DiarySettings) -> DiarySettings) {
        val updated = update(settingsState.value)
        updated.writeTo(prefs)
        settingsState.value = updated
    }

    private val reload = MutableStateFlow(0)
    @OptIn(ExperimentalCoroutinesApi::class)
    val content = reload.flatMapLatest {
        repository.allEntries.map<List<CbtEntry>, DiaryContent> { DiaryContent.Ready(it) }
            .onStart { emit(DiaryContent.Loading) }
            .catch { emit(DiaryContent.Unavailable) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DiaryContent.Loading)

    private val actionState = MutableStateFlow<DiaryAction>(DiaryAction.Idle)
    val action = actionState.asStateFlow()

    fun retry() {
        reload.value++
    }

    fun setWelcomeVisible(visible: Boolean) {
        prefs.edit().putBoolean("show_welcome", visible).apply()
        welcome.value = visible
    }

    fun saveEntry(entry: CbtEntry, openReflection: Boolean = false) = perform(R.string.diary_save_failed) {
        if (entry.hasOversizedText()) {
            return@perform DiaryAction.Feedback(R.string.diary_text_limit, DIARY_FIELD_CHARACTER_LIMIT)
        }
        require(entry.initialAnxiety in 0..100 && entry.finalAnxiety in 0..100)
        require(entry.situation.isNotBlank() || entry.prediction.isNotBlank() || entry.bodyParts.isNotEmpty())
        val id = if (entry.id == 0L) repository.insert(entry) else {
            repository.update(entry)
            entry.id
        }
        DiaryAction.Saved(id, entry.copy(id = id).takeIf { openReflection && it.isPending })
    }

    fun deleteEntry(id: Long) = perform(R.string.diary_delete_failed) {
        repository.delete(id)
        DiaryAction.Feedback(R.string.diary_entry_deleted)
    }

    fun deleteAllEntries() = perform(R.string.diary_delete_failed) {
        repository.deleteAll()
        DiaryAction.Feedback(R.string.diary_entries_deleted)
    }

    fun acknowledgeAction() {
        actionState.value = DiaryAction.Idle
    }

    private fun perform(
        @StringRes error: Int,
        expected: DiaryAction = DiaryAction.Idle,
        block: suspend () -> DiaryAction
    ) {
        if (!actionState.compareAndSet(expected, DiaryAction.Working)) return
        viewModelScope.launch {
            actionState.value = try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                DiaryAction.Feedback(error)
            }
        }
    }

    fun export(uri: Uri) = perform(R.string.diary_export_failed) {
        try {
            documents.export(uri)
            DiaryAction.Feedback(R.string.diary_exported)
        } catch (_: DiaryCsvLimitException) {
            DiaryAction.Feedback(R.string.diary_export_limit)
        }
    }

    fun previewImport(uri: Uri) = perform(R.string.diary_import_failed) {
        try {
            val records = documents.previewImport(uri)
            if (records.isEmpty()) DiaryAction.Feedback(R.string.import_preview_empty)
            else DiaryAction.ImportPreview(records)
        } catch (_: DiaryCsvLimitException) {
            DiaryAction.Feedback(R.string.diary_import_limit)
        }
    }

    fun cancelImport(preview: DiaryAction.ImportPreview) {
        actionState.compareAndSet(preview, DiaryAction.Idle)
    }

    fun confirmImport(preview: DiaryAction.ImportPreview) = perform(R.string.diary_import_failed, preview) {
        val count = repository.importMissing(preview.entries)
        DiaryAction.Feedback(R.string.diary_imported, count)
    }
}
