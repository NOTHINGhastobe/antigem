package ai.antigem.ui.settings.components

import ai.antigem.i18n.L
import ai.antigem.ui.settings.search.LocalSettingsSearchNav
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

/** Keep fields, launchers and effects in the visit. Only rendering belongs in a recyclable item. */
internal class SettingsFormScope {
    class Part(val key: String, val type: String, val keys: List<String>, val body: @Composable () -> Unit)
    val parts = mutableListOf<Part>()

    fun part(key: String, type: String, vararg keys: String, body: @Composable () -> Unit) {
        parts.add(Part(key, type, keys.toList(), body))
    }
}

@Composable
internal fun SettingsForm(
    actions: (@Composable () -> Unit)? = null,
    build: SettingsFormScope.() -> Unit
) {
    val parts = SettingsFormScope().apply(build).parts
    val nav = LocalSettingsSearchNav.current
    val target = nav?.target
    val index = if (target == null) -1 else parts.indexOfFirst { target.row in it.keys }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = index.coerceAtLeast(0))
    if (nav != null && target != null && ai.antigem.ui.settings.LocalSettingsReady.current) LaunchedEffect(target, index) {
        if (index >= 0) state.scrollToItem(index)
        else if (nav.target == target) nav.missing(target)
    }
    Column(Modifier.fillMaxSize()) {
        SettingsList(Modifier.weight(1f), state) {
            items(parts, key = { it.key }, contentType = { it.type }) { part ->
                Column(Modifier.fillMaxWidth().padding(bottom = SettingsGap)) { part.body() }
            }
        }
        if (actions != null) Surface(Modifier.fillMaxWidth(), tonalElevation = 2.dp) {
            Box(Modifier.navigationBarsPadding().padding(SettingsGap)) { actions() }
        }
    }
}

@Composable
internal fun SettingsSlider(
    title: String, value: Float, range: ClosedFloatingPointRange<Float>, steps: Int,
    format: (Float) -> String, onChange: (Float) -> Unit, onReset: (() -> Unit)? = null,
    onFinished: (() -> Unit)? = null
) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Text(format(value), color = MaterialTheme.colorScheme.primary)
            if (onReset != null) TextButton(onClick = onReset) { Text(L.settings.dialog.reset) }
        }
        Slider(value, onValueChange = onChange, valueRange = range, steps = steps, onValueChangeFinished = onFinished,
            modifier = Modifier.semantics {
                contentDescription = title
                stateDescription = format(value)
            })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(format(range.start), style = MaterialTheme.typography.labelSmall)
            Text(format(range.endInclusive), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
internal fun SettingsField(
    label: String, value: String, modifier: Modifier = Modifier, secret: Boolean = false,
    number: Boolean = false, error: String? = null, example: String? = null, changed: (String) -> Unit
) {
    OutlinedTextField(
        value, changed, modifier, singleLine = true, label = { Text(label) },
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = when {
            secret -> KeyboardType.Password
            number -> KeyboardType.Number
            else -> KeyboardType.Text
        }),
        isError = error != null,
        supportingText = if (error != null || example != null) ({ Text(error ?: example.orEmpty()) }) else null
    )
}
