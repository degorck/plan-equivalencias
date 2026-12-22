package mx.positivo.plandeequivalentes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import mx.positivo.plandeequivalentes.R
import mx.positivo.plandeequivalentes.data.SettingsRepository
import mx.positivo.plandeequivalentes.data.db.SlotWithFood
import mx.positivo.plandeequivalentes.domain.MEAL_ORDER
import mx.positivo.plandeequivalentes.domain.calcTemplateDailyMacros

data class TemplateRow(
    val meal: String,
    val groupId: String,
    val groupName: String,
    val portions: Double,
    val disabled: Boolean,
)

internal data class PortionCommit(val value: Double, val text: String)

/** Parses a decimal portion, accepting comma or dot, and rejecting non-finite or negative values. */
private fun parsePortion(input: String): Double? {
    val value = input.replace(',', '.').toDoubleOrNull() ?: return null
    return if (value.isFinite() && value >= 0.0) value else null
}

/** Returns the value to persist, or null when the text is invalid or already equals the stored value. */
internal fun resolvePortionCommit(
    input: String,
    storedPortions: Double,
    disabled: Boolean,
): PortionCommit? {
    if (disabled) return null
    val value = parsePortion(input) ?: return null
    if (value == storedPortions) return null
    return PortionCommit(value, formatPortion(value))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateScreen(
    slots: List<SlotWithFood>,
    disabledTemplateGroups: Set<String>,
    onBack: () -> Unit,
    onPortionChange: (meal: String, groupId: String, portions: Double) -> Unit,
    onDisabledChange: (meal: String, groupId: String, disabled: Boolean) -> Unit,
) {
    val meals = remember(slots, disabledTemplateGroups) {
        val byMeal = slots.groupBy { it.meal }
        MEAL_ORDER.mapNotNull { meal ->
            val rows = byMeal[meal] ?: return@mapNotNull null
            val templateRows = rows.groupBy { it.groupId }.map { (_, groupSlots) ->
                val first = groupSlots.first()
                TemplateRow(
                    meal = meal,
                    groupId = first.groupId,
                    groupName = first.groupName,
                    portions = first.portions,
                    disabled = SettingsRepository.templateGroupKey(meal, first.groupId) in disabledTemplateGroups,
                )
            }.sortedBy { it.groupName }
            meal to templateRows
        }
    }

    val disabledPairs = remember(disabledTemplateGroups) {
        disabledTemplateGroups.mapNotNull { key ->
            val parts = key.split("|")
            if (parts.size == 2) parts[0] to parts[1] else null
        }.toSet()
    }
    val draftPortions = remember { mutableStateMapOf<Pair<String, String>, Double>() }
    val pendingPortions = remember { mutableStateMapOf<Pair<String, String>, Double>() }
    val totals = calcTemplateDailyMacros(slots, draftPortions.toMap(), disabledPairs)

    // Flush valid edits that were still being typed when the screen is left, so
    // neither the top-bar arrow nor system back can drop them.
    val currentOnPortionChange by rememberUpdatedState(onPortionChange)
    DisposableEffect(Unit) {
        onDispose {
            val pending = pendingPortions.toMap()
            pendingPortions.clear()
            pending.forEach { (key, value) ->
                currentOnPortionChange(key.first, key.second, value)
            }
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.template_title)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null) } }
        )
    }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DayTotalsCard(totals)
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(stringResource(R.string.template_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(meals, key = { it.first }) { (meal, rows) ->
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(mealLabel(meal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            rows.forEach { row ->
                                PortionRow(
                                    row = row,
                                    onPortionChange = onPortionChange,
                                    onDisabledChange = onDisabledChange,
                                    onPreviewChange = { mealKey, groupId, portions ->
                                        val key = mealKey to groupId
                                        if (portions == null) draftPortions.remove(key) else draftPortions[key] = portions
                                    },
                                    onPendingChange = { mealKey, groupId, portions ->
                                        val key = mealKey to groupId
                                        if (portions == null) pendingPortions.remove(key) else pendingPortions[key] = portions
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortionRow(
    row: TemplateRow,
    onPortionChange: (meal: String, groupId: String, portions: Double) -> Unit,
    onDisabledChange: (meal: String, groupId: String, disabled: Boolean) -> Unit,
    onPreviewChange: (meal: String, groupId: String, portions: Double?) -> Unit,
    onPendingChange: (meal: String, groupId: String, portions: Double?) -> Unit,
) {
    var text by remember(row.meal, row.groupId) { mutableStateOf(formatPortion(row.portions)) }
    var error by remember(row.meal, row.groupId) { mutableStateOf(false) }
    var lastCommitted by remember(row.meal, row.groupId) { mutableStateOf(row.portions) }
    var wasFocused by remember(row.meal, row.groupId) { mutableStateOf(false) }

    fun clearPending() = onPendingChange(row.meal, row.groupId, null)

    fun commit() {
        if (row.disabled) return
        val commit = resolvePortionCommit(text, lastCommitted, row.disabled)
        if (commit != null) {
            lastCommitted = commit.value
            text = commit.text
            error = false
            onPortionChange(row.meal, row.groupId, commit.value)
        } else {
            // Invalid or empty text is never saved; keep the error visible.
            error = parsePortion(text) == null
        }
        clearPending()
    }

    // Keep the field in sync when the external value changes (e.g. disabled forces 0),
    // but avoid clobbering in-progress edits that parse to the same numeric value.
    LaunchedEffect(row.portions, row.disabled, row.meal, row.groupId) {
        // Stored value changed (or this row left edit mode): drop pending/preview state.
        clearPending()
        onPreviewChange(row.meal, row.groupId, null)
        lastCommitted = row.portions
        val formatted = formatPortion(row.portions)
        val normalizedCurrent = text.replace(',', '.').toDoubleOrNull()
        if (normalizedCurrent != row.portions && text != formatted) {
            text = formatted
            error = false
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(row.groupName, modifier = Modifier.weight(1f))
        Checkbox(
            checked = row.disabled,
            onCheckedChange = { onDisabledChange(row.meal, row.groupId, it) },
        )
        Text(stringResource(R.string.template_group_off), style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.width(12.dp))
        OutlinedTextField(
            enabled = !row.disabled,
            value = text,
            onValueChange = { newText ->
                val filtered = filterDecimalInput(newText)
                text = filtered
                val value = parsePortion(filtered)
                error = value == null
                // Invalid or empty input keeps the last valid preview instead of clearing it.
                if (value != null) {
                    onPreviewChange(row.meal, row.groupId, value)
                    if (value != lastCommitted) {
                        onPendingChange(row.meal, row.groupId, value)
                    } else {
                        clearPending()
                    }
                } else {
                    clearPending()
                }
            },
            modifier = Modifier
                .width(96.dp)
                .onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                        wasFocused = true
                    } else if (wasFocused) {
                        commit()
                    }
                },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { commit() }),
            isError = error,
            label = { Text(stringResource(R.string.portions_label)) }
        )
    }
}

/** Accepts digits and at most one decimal separator (comma or dot), normalizing comma to dot. */
internal fun filterDecimalInput(input: String): String {
    val filtered = StringBuilder()
    var decimalSeparatorFound = false
    for (char in input) {
        when {
            char.isDigit() -> filtered.append(char)
            (char == '.' || char == ',') && !decimalSeparatorFound -> {
                filtered.append('.')
                decimalSeparatorFound = true
            }
            // reject second separator and any other char
        }
    }
    return filtered.toString()
}

private fun formatPortion(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}
