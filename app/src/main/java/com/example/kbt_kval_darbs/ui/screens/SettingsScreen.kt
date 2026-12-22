package com.example.kbt_kval_darbs.ui.screens

import android.content.Intent
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.kbt_kval_darbs.R
import com.example.kbt_kval_darbs.data.models.DiarySettings
import com.example.kbt_kval_darbs.data.models.DiaryTheme
import com.example.kbt_kval_darbs.ui.components.LanguageSelector
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt

private enum class SettingsDialog { THEME, TIME, DEFAULT_ANXIETY, EXPORT, DELETE, ABOUT, PRIVACY }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    settings: DiarySettings,
    onUpdateSettings: ((DiarySettings) -> DiarySettings) -> Unit,
    onRemindersChange: (Boolean) -> Unit,
    onResetWelcome: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onDeleteAllData: () -> Unit
) {
    var dialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val time = LocalTime.of(settings.reminderMinutes / 60, settings.reminderMinutes % 60)
    val timeLabel = time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
    val feedbackSubject = stringResource(R.string.feedback_subject)
    val feedbackLabel = stringResource(R.string.send_feedback)

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(stringResource(R.string.settings_text), style = MaterialTheme.typography.headlineMedium)
        SettingsGroup(stringResource(R.string.section_appearance)) {
            SettingsAction(
                title = stringResource(R.string.theme_setting),
                detail = stringResource(settings.theme.label()),
                onClick = { dialog = SettingsDialog.THEME }
            )
            HorizontalDivider()
            Text(stringResource(R.string.languge_text), Modifier.padding(start = 16.dp, top = 12.dp))
            LanguageSelector(horizontalPadding = 16.dp)
        }
        SettingsGroup(stringResource(R.string.section_notifications)) {
            SettingsToggle(
                stringResource(R.string.reflection_reminders),
                settings.remindersEnabled,
                onRemindersChange,
                stringResource(R.string.reflection_reminders_sub)
            )
            HorizontalDivider()
            SettingsAction(stringResource(R.string.reminder_time), timeLabel) { dialog = SettingsDialog.TIME }
        }
        SettingsGroup(stringResource(R.string.section_diary)) {
            SettingsToggle(
                stringResource(R.string.body_area_setting),
                settings.showBodyAreas,
                { enabled -> onUpdateSettings { it.copy(showBodyAreas = enabled) } },
                detail = stringResource(R.string.body_area_setting_explanation)
            )
            HorizontalDivider()
            SettingsAction(
                stringResource(R.string.default_anxiety_setting),
                settings.defaultAnxiety.toString()
            ) { dialog = SettingsDialog.DEFAULT_ANXIETY }
        }
        SettingsGroup(stringResource(R.string.section_data)) {
            SettingsAction(stringResource(R.string.export_data)) { dialog = SettingsDialog.EXPORT }
            HorizontalDivider()
            SettingsAction(stringResource(R.string.import_csv), onClick = onImport)
            HorizontalDivider()
            SettingsAction(stringResource(R.string.delete_all_data)) { dialog = SettingsDialog.DELETE }
        }
        SettingsGroup(stringResource(R.string.section_about)) {
            SettingsAction(stringResource(R.string.about_app)) { dialog = SettingsDialog.ABOUT }
            HorizontalDivider()
            SettingsAction(stringResource(R.string.privacy_details)) { dialog = SettingsDialog.PRIVACY }
            HorizontalDivider()
            SettingsAction(stringResource(R.string.show_welcome_again), onClick = onResetWelcome)
            HorizontalDivider()
            SettingsAction(stringResource(R.string.support)) {
                val intent = Intent(Intent.ACTION_SENDTO, "mailto:cbtdiaryapp@gmail.com".toUri())
                    .putExtra(Intent.EXTRA_SUBJECT, feedbackSubject)
                context.startActivity(Intent.createChooser(intent, feedbackLabel))
            }
        }
    }

    val close = { dialog = null }
    when (dialog) {
        SettingsDialog.THEME -> AlertDialog(
            onDismissRequest = close,
            title = { Text(stringResource(R.string.theme_setting)) },
            text = {
                Column(Modifier.selectableGroup()) {
                    DiaryTheme.entries.forEach { theme ->
                        val select = {
                            onUpdateSettings { it.copy(theme = theme) }
                            close()
                        }
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(theme == settings.theme, role = Role.RadioButton, onClick = select)
                                .padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = theme == settings.theme, onClick = null)
                            Text(stringResource(theme.label()))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = close) { Text(stringResource(R.string.cancel)) } }
        )
        SettingsDialog.TIME -> {
            val state = rememberTimePickerState(time.hour, time.minute, DateFormat.is24HourFormat(context))
            SettingsConfirmation(R.string.reminder_time, R.string.save_setting, close, {
                onUpdateSettings { it.copy(reminderMinutes = state.hour * 60 + state.minute) }
                close()
            }) { TimeInput(state) }
        }
        SettingsDialog.DEFAULT_ANXIETY -> {
            var value by rememberSaveable { mutableIntStateOf(settings.defaultAnxiety) }
            SettingsConfirmation(R.string.default_anxiety_setting, R.string.save_setting, close, {
                onUpdateSettings { it.copy(defaultAnxiety = value) }
                close()
            }) {
                Column {
                    Text(value.toString())
                    Slider(value.toFloat(), { value = it.roundToInt() }, valueRange = 0f..100f)
                }
            }
        }
        SettingsDialog.EXPORT -> SettingsConfirmation(R.string.export_data, R.string.export_data, close, {
            close()
            onExport()
        }) { Text(stringResource(R.string.export_privacy_notice)) }
        SettingsDialog.DELETE -> SettingsConfirmation(R.string.delete_all_confirmation_title, R.string.delete_entry, close, {
            close()
            onDeleteAllData()
        }) { Text(stringResource(R.string.delete_all_confirmation_message)) }
        SettingsDialog.ABOUT -> AlertDialog(
            onDismissRequest = close,
            title = { Text(stringResource(R.string.about_app)) },
            text = { Text(stringResource(R.string.about_app_description)) },
            confirmButton = { TextButton(onClick = close) { Text(stringResource(R.string.ok)) } }
        )
        SettingsDialog.PRIVACY -> AlertDialog(
            onDismissRequest = close,
            title = { Text(stringResource(R.string.privacy_details)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.privacy_explanation))
                }
            },
            confirmButton = { TextButton(onClick = close) { Text(stringResource(R.string.ok)) } }
        )
        null -> Unit
    }
}

private fun DiaryTheme.label(): Int = when (this) {
    DiaryTheme.SYSTEM -> R.string.system_default
    DiaryTheme.LIGHT -> R.string.theme_light
    DiaryTheme.DARK -> R.string.theme_dark
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) { content() }
    }
}

@Composable
private fun SettingsAction(title: String, detail: String? = null, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = detail?.let { { Text(it) } },
        trailingContent = { Icon(painterResource(R.drawable.ic_chevron), contentDescription = null) },
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    )
}

@Composable
private fun SettingsToggle(title: String, checked: Boolean, change: (Boolean) -> Unit, detail: String? = null) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = detail?.let { { Text(it) } },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        modifier = Modifier.toggleable(checked, role = Role.Switch, onValueChange = change),
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    )
}

@Composable
private fun SettingsConfirmation(
    title: Int, confirm: Int, close: () -> Unit, accept: () -> Unit, content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(title)) },
        text = content,
        confirmButton = { TextButton(onClick = accept) { Text(stringResource(confirm)) } },
        dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.cancel)) } }
    )
}
