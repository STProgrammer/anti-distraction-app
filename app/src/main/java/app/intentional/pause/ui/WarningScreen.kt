package app.intentional.pause.ui

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.intentional.pause.data.Answer
import app.intentional.pause.core.WarningOptions
import app.intentional.pause.core.StyledBody
import kotlinx.coroutines.delay

private val warningBody = Color(0xFFE4DAD9)
private val warningLine = Color(0xFF453231)

@Composable fun WarningScreen(
    appName: String, answers: List<Answer>, text: String, unlockAt: Long,
    onContinue: (String) -> Unit, onLeave: () -> Unit,
    headline: String = WarningOptions.INITIAL_HEADLINE, styles: String = "",
) {
    var selected by remember(appName, answers) { mutableStateOf<String?>(null) }
    fun remaining() = (unlockAt - SystemClock.elapsedRealtime()).coerceAtLeast(0)
    val seconds by produceState((remaining() + 999) / 1000, unlockAt) {
        while (true) {
            val ms = remaining()
            value = (ms + 999) / 1000
            if (ms == 0L) break
            delay((ms - 1) % 1000 + 1)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val sideBySide = maxWidth > maxHeight && maxWidth >= 530.dp
        val intro: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                WarningLabel(appName)
                Text(headline, color = AlertRed, style = MaterialTheme.typography.headlineLarge)
                Text(remember(text, styles) { StyledBody(text, styles).annotated() }, color = warningBody, style = MaterialTheme.typography.bodyLarge)
            }
        }
        val choices: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier.padding(horizontal = 16.dp)) {
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Why are you opening this app?", Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.titleMedium, color = Color.White)
                    answers.forEach { answer ->
                        val checked = answer.id == selected
                        val enabled = seconds == 0L
                        Surface(
                            modifier = Modifier.fillMaxWidth().selectable(checked, enabled = enabled, role = Role.RadioButton, onClick = { selected = answer.id }),
                            shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, if (checked) AlertRed else warningLine),
                            color = if (checked) Color(0xFF351C1C) else Color(0xFF151313),
                        ) {
                            Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(checked, null, enabled = enabled, colors = RadioButtonDefaults.colors(selectedColor = AlertRed,
                                    unselectedColor = Color.LightGray, disabledUnselectedColor = Color.Gray))
                                Spacer(Modifier.width(12.dp))
                                Text(answer.label, color = if (enabled) Color.White else Color(0xFFAB9F9E), style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
                HorizontalDivider(Modifier.padding(top = 6.dp), color = warningLine)
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onLeave, Modifier.weight(1f)) { Text("Leave this app", color = warningBody) }
                    WarningButton(if (seconds > 0) "Wait ${seconds}s" else "Continue", Modifier.weight(1f),
                        enabled = seconds == 0L && selected != null) { selected?.let(onContinue) }
                }
            }
        }
        if (sideBySide) Row(Modifier.fillMaxSize()) {
            intro(Modifier.weight(0.52f).fillMaxHeight())
            VerticalDivider(color = warningLine)
            choices(Modifier.weight(0.48f).fillMaxHeight())
        } else Column(Modifier.fillMaxSize()) {
            intro(Modifier.fillMaxWidth().weight(0.52f))
            HorizontalDivider(color = warningLine)
            choices(Modifier.fillMaxWidth().weight(0.48f))
        }
    }
}

@Composable private fun WarningLabel(appName: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Outlined.WarningAmber, null, Modifier.size(28.dp), tint = AlertRed)
        Text(appName, style = MaterialTheme.typography.labelLarge, color = warningBody)
    }
}

@Composable private fun WarningButton(label: String, modifier: Modifier, enabled: Boolean = true, action: () -> Unit) {
    Button(action, modifier.heightIn(min = 50.dp), enabled = enabled, shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AlertRed, contentColor = Color.Black,
            disabledContainerColor = Color(0xFF2D2626), disabledContentColor = Color(0xFFB7A9A8))) { Text(label) }
}

@Composable fun ReminderScreen(appName: String, message: String, onYes: () -> Unit, onNo: () -> Unit,
    headline: String = WarningOptions.REMINDER_HEADLINE, styles: String = "") {
    Column(Modifier.fillMaxSize().background(Color.Black).padding(horizontal = 22.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)) {
            WarningLabel(appName)
            Text(headline, style = MaterialTheme.typography.headlineLarge, color = AlertRed)
            Text(remember(message, styles) { StyledBody(message, styles).annotated() }, style = MaterialTheme.typography.titleLarge, color = warningBody)
        }
        HorizontalDivider(color = warningLine)
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onNo, Modifier.weight(1f).heightIn(min = 50.dp), shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AlertRed)) { Text("No", color = AlertRed) }
            WarningButton("Yes", Modifier.weight(1f), action = onYes)
        }
    }
}
