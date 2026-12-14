package app.intentional.pause.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.intentional.pause.core.StyledBody
import app.intentional.pause.core.WarningOptions

internal fun StyledBody.annotated() = buildAnnotatedString {
    append(text)
    var start = 0
    while (start < minOf(text.length, styles.length)) {
        val bits = styleAt(start)
        var end = start + 1
        while (end < styles.length && end < text.length && styleAt(end) == bits) end++
        if (bits != 0) addStyle(SpanStyle(
            fontWeight = if (bits and StyledBody.BOLD != 0) FontWeight.Bold else null,
            fontStyle = if (bits and StyledBody.ITALIC != 0) FontStyle.Italic else null,
            textDecoration = if (bits and StyledBody.UNDERLINE != 0) TextDecoration.Underline else null,
        ), start, end)
        start = end
    }
}

@Composable internal fun WarningMessageEditor(
    initial: Boolean, value: WarningOptions, onSave: (WarningOptions) -> Unit, close: () -> Unit,
) {
    val original = if (initial) value.initialBody else value.reminderBody
    var headline by rememberSaveable { mutableStateOf(if (initial) value.initialHeadline else value.reminderHeadline) }
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(original.text)) }
    var styles by rememberSaveable { mutableStateOf(original.styles) }
    var typing by rememberSaveable { mutableIntStateOf(0) }
    val focus = remember { FocusRequester() }
    val body = StyledBody(field.text, styles)
    val selection = field.selection
    val start = selection.min
    val end = selection.max

    AlertDialog(onDismissRequest = close, title = { Text(if (initial) "Initial warning" else "Periodic reminder") }, text = {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(headline, { headline = it }, Modifier.fillMaxWidth().testTag("warningHeadline"), singleLine = true,
                textStyle = MaterialTheme.typography.titleLarge, label = { Text("Headline") })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Body", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                @Composable fun Toggle(bit: Int, icon: ImageVector, name: String) {
                    val checked = if (selection.collapsed) typing and bit != 0 else body.hasStyle(bit, start, end)
                    FilledIconToggleButton(checked = checked, onCheckedChange = {
                        if (selection.collapsed) typing = typing xor bit
                        else {
                            val updated = body.toggle(bit, start, end)
                            styles = updated.styles
                            typing = updated.styleAt(start)
                        }
                        focus.requestFocus()
                    }) { Icon(icon, name) }
                }
                Toggle(StyledBody.BOLD, Icons.Outlined.FormatBold, "Bold")
                Toggle(StyledBody.ITALIC, Icons.Outlined.FormatItalic, "Italic")
                Toggle(StyledBody.UNDERLINE, Icons.Outlined.FormatUnderlined, "Underline")
            }
            OutlinedTextField(value = field, onValueChange = { next ->
                if (next.text != field.text) {
                    val active = if (selection.collapsed) typing else body.styleAt(start)
                    val updated = body.edited(next.text, minOf(start, next.selection.min), active)
                    styles = updated.styles
                    typing = if (next.text.length < field.text.length && next.selection.min <= start)
                        updated.styleAt(next.selection.min - 1) else active
                } else if (next.selection != selection) {
                    typing = body.styleAt(if (next.selection.collapsed) next.selection.start - 1 else next.selection.min)
                }
                field = next
            }, modifier = Modifier.fillMaxWidth().height(136.dp).focusRequester(focus).testTag("warningBody"),
                placeholder = { Text("Warning message") },
                visualTransformation = remember(styles) { VisualTransformation { input ->
                    val styled = StyledBody(input.text, styles).annotated()
                    TransformedText(buildAnnotatedString {
                        append(input)
                        styled.spanStyles.forEach { addStyle(it.item, it.start, it.end) }
                    }, OffsetMapping.Identity)
                } })
            if (!initial) Text("Use [your choice] for your answer and [app] for the app name.", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = {
                headline = if (initial) WarningOptions.INITIAL_HEADLINE else WarningOptions.REMINDER_HEADLINE
                field = TextFieldValue(if (initial) WarningOptions.INITIAL_TEXT else WarningOptions.REMINDER_TEXT)
                styles = ""
                typing = 0
            }) { Text("Reset to default") }
        }
    }, confirmButton = {
        TextButton(enabled = headline.isNotBlank() && field.text.isNotBlank(), onClick = {
            onSave(if (initial) value.copy(initialHeadline = headline.trim(), initialText = field.text, initialStyles = styles)
                else value.copy(reminderHeadline = headline.trim(), reminderText = field.text, reminderStyles = styles))
            close()
        }) { Text("Save") }
    }, dismissButton = { TextButton(onClick = close) { Text("Cancel") } })
}
