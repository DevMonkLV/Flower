package com.example.kbt_kval_darbs.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.kbt_kval_darbs.R
import com.example.kbt_kval_darbs.ui.components.diaryDate
import com.example.kbt_kval_darbs.data.models.Body
import com.example.kbt_kval_darbs.data.models.CbtEntry
import com.example.kbt_kval_darbs.ui.components.AnxietySlider
import com.example.kbt_kval_darbs.ui.components.BodySelector
import com.example.kbt_kval_darbs.ui.components.DiaryTextField
import com.example.kbt_kval_darbs.ui.components.StepperHeader
import kotlin.math.roundToInt

@Composable
fun NewEntryScreen(
    modifier: Modifier = Modifier,
    entryToEdit: CbtEntry? = null,
    onBack: () -> Unit,
    onSave: (CbtEntry) -> Unit,
    onSaveAndContinue: (CbtEntry) -> Unit,
    onDirtyChanged: (Boolean) -> Unit,
    isSaving: Boolean = false,
    showBodyAreas: Boolean = true,
    defaultAnxiety: Int = 50
) {
    var situation by rememberSaveable(entryToEdit?.id) {
        mutableStateOf(entryToEdit?.situation ?: "")
    }

    var prediction by rememberSaveable(entryToEdit?.id) {
        mutableStateOf(entryToEdit?.prediction ?: "")
    }

    var selectedPartNames by rememberSaveable(entryToEdit?.id) {
        mutableStateOf(ArrayList(entryToEdit?.bodyParts.orEmpty().map { it.name }))
    }
    val selectedParts = selectedPartNames.map(Body::valueOf).toSet()

    var initialAnxiety by rememberSaveable(entryToEdit?.id) {
        mutableFloatStateOf(entryToEdit?.initialAnxiety?.toFloat() ?: defaultAnxiety.toFloat())
    }

    val dirty = situation != entryToEdit?.situation.orEmpty() ||
        prediction != entryToEdit?.prediction.orEmpty() ||
        selectedParts != entryToEdit?.bodyParts.orEmpty() ||
        initialAnxiety.roundToInt() != (entryToEdit?.initialAnxiety ?: defaultAnxiety)
    SideEffect { onDirtyChanged(dirty) }

    val isFormValid = !isSaving && (situation.isNotBlank() || prediction.isNotBlank() || selectedParts.isNotEmpty())

    val createdAt = rememberSaveable(entryToEdit?.id) { entryToEdit?.createdAt ?: System.currentTimeMillis() }
    val canContinue = entryToEdit?.isPending == true
    fun capture(): CbtEntry {
        val original = entryToEdit ?: CbtEntry(situation = "", prediction = "", createdAt = createdAt)
        return original.copy(
            situation = situation.trim(),
            prediction = prediction.trim(),
            initialAnxiety = initialAnxiety.roundToInt(),
            bodyParts = selectedParts
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        StepperHeader(
            currentStep = 1,
            title = stringResource(if (entryToEdit == null) R.string.nav_new_entry else R.string.edit_entry_title),
            onBackClick = onBack,
            onSaveAndCloseClick = if (isFormValid) ({ onSave(capture()) }) else null
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DiaryTextField(
                minLines = 2,
                value = situation,
                onValueChange = { situation = it },
                label = { Text(stringResource(R.string.what_happening_label)) },
                enabled = !isSaving
            )
            DiaryTextField(
                minLines = 2,
                value = prediction,
                onValueChange = { prediction = it },
                label = { Text(stringResource(R.string.what_afraid_label)) },
                enabled = !isSaving
            )

            AnxietySlider(
                title = stringResource(R.string.anxiety_level_now),
                value = initialAnxiety,
                onValueChange = { initialAnxiety = it }
            )

            if (showBodyAreas || entryToEdit?.bodyParts?.isNotEmpty() == true) BodySelector(
                selectedParts = selectedParts,
                enabled = !isSaving,
                onPartClick = { part ->
                    selectedPartNames = ArrayList(
                        if (part.name in selectedPartNames) selectedPartNames - part.name else selectedPartNames + part.name
                    )
                }
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_clock),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.date_and_time),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = diaryDate(createdAt),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Button(
                enabled = isFormValid,
                onClick = { if (canContinue) onSaveAndContinue(capture()) else onSave(capture()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(26.dp)
            ) {
                Text(
                    text = stringResource(if (canContinue) R.string.save_and_return_to_reflection else R.string.save_entry),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }

        }
    }
}
