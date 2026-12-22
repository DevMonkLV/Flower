package com.example.kbt_kval_darbs.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.kbt_kval_darbs.R
import com.example.kbt_kval_darbs.data.models.CbtEntry
import com.example.kbt_kval_darbs.ui.components.diaryDate

@Composable
internal fun ImportPreviewDialog(
    entries: List<CbtEntry>,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.import_preview_title)) },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "summary", contentType = "summary") {
                    Text(stringResource(R.string.import_preview_summary, entries.size))
                }
                itemsIndexed(entries, key = { index, _ -> index }, contentType = { _, _ -> "entry" }) { index, entry ->
                    ImportPreviewEntry(index, entry)
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.import_preview_confirm)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun ImportPreviewEntry(index: Int, entry: CbtEntry) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.import_preview_entry, index + 1, diaryDate(entry.createdAt)),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                stringResource(if (entry.isPending) R.string.pending_tab else R.string.completed_tab),
                style = MaterialTheme.typography.labelMedium
            )
            ImportField(R.string.what_happening_label, entry.situation)
            ImportField(R.string.what_afraid_label, entry.prediction)
            ImportField(R.string.initial_anxiety_level, entry.initialAnxiety.toString())
            ImportField(R.string.body_area_optional, entry.bodyParts.map { stringResource(it.labelRes) }.joinToString())
            ImportField(R.string.how_did_you_respond, entry.safetyBehaviors.map { stringResource(it.labelRes) }.joinToString())
            ImportField(R.string.other_behavior_detail, entry.otherBehavior)
            ImportField(R.string.what_actually_happened_label, entry.actualOutcome)
            ImportField(R.string.what_did_you_learn_label, entry.learnedLesson)
            if (!entry.isPending) ImportField(R.string.current_anxiety_level, entry.finalAnxiety.toString())
            entry.completedAt?.let { ImportField(R.string.import_preview_completed_at, diaryDate(it)) }
        }
    }
}

@Composable
private fun ImportField(label: Int, value: String) {
    if (value.isBlank()) return
    Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
    val preview = if (value.length > 2_000) value.take(2_000) + "…" else value
    Text(preview, style = MaterialTheme.typography.bodyMedium)
}
