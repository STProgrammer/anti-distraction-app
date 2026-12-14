package app.intentional.pause.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.intentional.pause.core.WarningOptions

private enum class Editor { Countdown, Initial, Interval, Reminder }

@Composable fun WarningSettings(value: WarningOptions, save: (WarningOptions) -> Unit, back: () -> Unit) {
    var editor by rememberSaveable { mutableStateOf<Editor?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IconButton(back) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back to settings") }
        Text("Warnings & Reminders", style = MaterialTheme.typography.headlineMedium)
        Panel {
            Text("Before opening", style = MaterialTheme.typography.titleLarge)
            SettingRow(Icons.Outlined.HourglassEmpty, "Countdown", "${value.countdownSeconds} seconds", { editor = Editor.Countdown })
            HorizontalDivider()
            SettingRow(Icons.Outlined.Edit, "Initial warning text", value.initialText.take(100), { editor = Editor.Initial })
        }
        Panel {
            Text("During a session", style = MaterialTheme.typography.titleLarge)
            SettingRow(Icons.Outlined.Schedule, "Periodic reminders", "Check in after active use", trailing = {
                Switch(value.reminders, { save(value.copy(reminders = it)) }, Modifier.semantics { contentDescription = "Periodic reminders" })
            })
            HorizontalDivider()
            SettingRow(Icons.Outlined.Timer, "Reminder interval", "${value.intervalMinutes} min of active use", { editor = Editor.Interval })
            HorizontalDivider()
            SettingRow(Icons.Outlined.Edit, "Reminder text", value.reminderText.take(100), { editor = Editor.Reminder })
        }
    }
    editor?.let { field ->
        if (field == Editor.Initial || field == Editor.Reminder) {
            WarningMessageEditor(field == Editor.Initial, value, save) { editor = null }
            return@let
        }
        val countdown = field == Editor.Countdown
        val title = if (countdown) "Countdown" else "Reminder interval"
        val original = (if (countdown) value.countdownSeconds else value.intervalMinutes).toString()
        val range = if (countdown) WarningOptions.COUNTDOWN_RANGE else WarningOptions.INTERVAL_RANGE
        var draft by rememberSaveable(field) { mutableStateOf(original) }
        val valid = draft.toIntOrNull()?.let { it in range } == true
        AlertDialog(onDismissRequest = { editor = null }, title = { Text(title) }, text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(draft, { draft = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (countdown) "Seconds" else "Minutes") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = !valid, supportingText = {
                        Text(if (countdown) "0–120 seconds. Choose 0 for no countdown." else "1–180 minutes. Time on warning screens is excluded.")
                    })
            }
        }, confirmButton = {
            TextButton(enabled = valid, onClick = {
                save(if (countdown) value.copy(countdownSeconds = draft.toInt()) else value.copy(intervalMinutes = draft.toInt()))
                editor = null
            }) { Text("Save") }
        }, dismissButton = { TextButton({ editor = null }) { Text("Cancel") } })
    }
}
