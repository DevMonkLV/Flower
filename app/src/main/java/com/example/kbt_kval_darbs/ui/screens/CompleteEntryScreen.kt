package com.example.kbt_kval_darbs.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kbt_kval_darbs.R
import com.example.kbt_kval_darbs.ui.components.diaryDate
import com.example.kbt_kval_darbs.data.models.CbtEntry
import com.example.kbt_kval_darbs.data.models.SafetyBehavior
import com.example.kbt_kval_darbs.ui.components.AnxietySlider
import com.example.kbt_kval_darbs.ui.components.StepperHeader
import com.example.kbt_kval_darbs.ui.components.DiaryTextField
import com.example.kbt_kval_darbs.ui.theme.CompletedGreenContainer
import com.example.kbt_kval_darbs.ui.theme.CompletedGreenText
import com.example.kbt_kval_darbs.ui.theme.LeafGreen
import com.example.kbt_kval_darbs.ui.theme.PendingYellowContainer
import com.example.kbt_kval_darbs.ui.theme.PendingYellowText
import kotlin.math.roundToInt

@Composable
fun CompleteEntryScreen(
    modifier: Modifier = Modifier,
    entry: CbtEntry,
    onBack: () -> Unit,
    onComplete: (CbtEntry) -> Unit,
    onEditCapture: () -> Unit,
    onDirtyChanged: (Boolean) -> Unit,
    isSaving: Boolean = false
) {
    var selectedBehaviorNames by rememberSaveable(entry.id) {
        mutableStateOf(ArrayList(entry.safetyBehaviors.map { it.name }))
    }
    val selectedBehaviors = selectedBehaviorNames.map(SafetyBehavior::valueOf).toSet()

    var otherBehavior by rememberSaveable(entry.id) { mutableStateOf(entry.otherBehavior) }

    var actualOutcome by rememberSaveable(entry.id) {
        mutableStateOf(entry.actualOutcome)
    }

    var learnedLesson by rememberSaveable(entry.id) {
        mutableStateOf(entry.learnedLesson)
    }

    val savedRating = if (entry.isPending) entry.initialAnxiety else entry.finalAnxiety
    var finalAnxiety by rememberSaveable(entry.id) {
        mutableFloatStateOf(savedRating.toFloat())
    }

    var ratingConfirmed by rememberSaveable(entry.id) { mutableStateOf(!entry.isPending) }
    val dirty = selectedBehaviors != entry.safetyBehaviors ||
        otherBehavior != entry.otherBehavior || actualOutcome != entry.actualOutcome ||
        learnedLesson != entry.learnedLesson || ratingConfirmed != !entry.isPending ||
        finalAnxiety.roundToInt() != savedRating
    SideEffect { onDirtyChanged(dirty) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        StepperHeader(
            currentStep = 2,
            title = stringResource(if (entry.isPending) R.string.complete_entry_title else R.string.edit_reflection),
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))

            // Initial Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(LeafGreen.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_flower_mark),
                                    contentDescription = null,
                                    tint = LeafGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = diaryDate(entry.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val status = if (entry.isPending) R.string.pending_badge else R.string.completed_entry_status
                        val statusBackground = if (entry.isPending) PendingYellowContainer else CompletedGreenContainer
                        val statusForeground = if (entry.isPending) PendingYellowText else CompletedGreenText
                        Text(
                            text = stringResource(status),
                            modifier = Modifier
                                .widthIn(max = 136.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(statusBackground)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            color = statusForeground,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }

                    if (entry.situation.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.what_happened),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = entry.situation,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (entry.prediction.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.what_afraid_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = entry.prediction,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.initial_anxiety_level),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.anxiety_score, entry.initialAnxiety),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    TextButton(
                        enabled = !isSaving,
                        onClick = onEditCapture
                    ) {
                        Text(stringResource(R.string.edit_capture))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // How did you respond? Checkboxes
            Text(
                text = stringResource(R.string.how_did_you_respond),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Start)
            )
            Text(
                text = stringResource(R.string.select_all_apply),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SafetyBehavior.entries.forEach { behavior ->
                        val isChecked = behavior in selectedBehaviors
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(value = isChecked, role = Role.Checkbox) {
                                    selectedBehaviorNames = ArrayList(
                                        if (it) selectedBehaviorNames + behavior.name else selectedBehaviorNames - behavior.name
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(behavior.labelRes),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // What actually happened?
            if (SafetyBehavior.OTHER in selectedBehaviors) {
                DiaryTextField(
                    value = otherBehavior,
                    onValueChange = { otherBehavior = it },
                    label = { Text(stringResource(R.string.other_behavior_detail)) },
                    enabled = !isSaving
                )
            }

            DiaryTextField(
                value = actualOutcome,
                onValueChange = { actualOutcome = it },
                label = { Text(stringResource(R.string.what_actually_happened_label), fontWeight = FontWeight.SemiBold) },
                placeholder = { Text(stringResource(R.string.what_actually_happened_hint), fontSize = 12.sp) },
                enabled = !isSaving,
                minLines = 3
            )

            Spacer(Modifier.height(16.dp))

            // What did you learn?
            DiaryTextField(
                value = learnedLesson,
                onValueChange = { learnedLesson = it },
                label = { Text(stringResource(R.string.what_did_you_learn_label), fontWeight = FontWeight.SemiBold) },
                placeholder = { Text(stringResource(R.string.what_did_you_learn_hint), fontSize = 12.sp) },
                enabled = !isSaving,
                minLines = 3
            )

            Spacer(Modifier.height(20.dp))

            // Current anxiety level slider
            AnxietySlider(
                title = stringResource(R.string.current_anxiety_level),
                value = finalAnxiety,
                onValueChange = {
                    if (it.roundToInt() != finalAnxiety.roundToInt()) ratingConfirmed = false
                    finalAnxiety = it
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                    value = ratingConfirmed,
                    enabled = !isSaving,
                    role = Role.Checkbox,
                    onValueChange = { ratingConfirmed = it }
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = ratingConfirmed, onCheckedChange = null, enabled = !isSaving)
                Text(stringResource(R.string.confirm_final_anxiety, finalAnxiety.roundToInt()))
            }
            Text(
                stringResource(R.string.confirm_final_anxiety_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))

            // Mark as completed primary button
            Button(
                enabled = !isSaving && ratingConfirmed,
                onClick = {
                    val updatedEntry = entry.copy(
                        safetyBehaviors = selectedBehaviors,
                        otherBehavior = if (SafetyBehavior.OTHER in selectedBehaviors) otherBehavior.trim() else "",
                        actualOutcome = actualOutcome,
                        learnedLesson = learnedLesson,
                        finalAnxiety = finalAnxiety.roundToInt(),
                        isPending = false,
                        completedAt = if (entry.isPending) System.currentTimeMillis() else entry.completedAt
                    )
                    onComplete(updatedEntry)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    text = stringResource(if (entry.isPending) R.string.mark_as_completed else R.string.save_setting),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
