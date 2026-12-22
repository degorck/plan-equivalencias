package mx.positivo.plandeequivalentes.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import mx.positivo.plandeequivalentes.R
import mx.positivo.plandeequivalentes.data.SettingsRepository
import mx.positivo.plandeequivalentes.data.db.AllocationWithFood
import mx.positivo.plandeequivalentes.data.db.FoodItemEntity
import mx.positivo.plandeequivalentes.data.db.SlotWithFood
import mx.positivo.plandeequivalentes.domain.Macro
import mx.positivo.plandeequivalentes.domain.SlotCalc
import mx.positivo.plandeequivalentes.domain.calcDay
import mx.positivo.plandeequivalentes.domain.foodMatchesSearch
import mx.positivo.plandeequivalentes.domain.formatAmount

private data class DayRowUi(
    val name: String,
    val detail: String,
    val kcal: Double,
    val isPlaceholder: Boolean,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayScreen(
    dayIndex: Int,
    slots: List<SlotWithFood>,
    allocations: List<AllocationWithFood>,
    disabledTemplateGroups: Set<String>,
    onBack: () -> Unit,
    onAllocationsSelected: (dayIndex: Int, meal: String, groupId: String, assignments: List<Pair<String, Double>>) -> Unit,
    loadFoods: suspend (groupId: String) -> List<FoodItemEntity>,
) {
    val disabledGroups = remember(disabledTemplateGroups) {
        disabledTemplateGroups.mapNotNull { key ->
            val parts = key.split("|")
            if (parts.size == 2) parts[0] to parts[1] else null
        }.toSet()
    }
    val day = remember(slots, allocations, disabledGroups, dayIndex) { calcDay(dayIndex, slots, allocations, disabledGroups) }
    var editing by remember { mutableStateOf<SlotCalc?>(null) }

    editing?.let { slotCalc ->
        FoodPickerDialog(
            slot = slotCalc,
            loadFoods = loadFoods,
            onDismiss = { editing = null },
            onSave = { assignments ->
                onAllocationsSelected(dayIndex, slotCalc.slot.meal, slotCalc.slot.groupId, assignments)
                editing = null
            }
        )
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(dayName(dayIndex)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null) } }
        )
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { DayTotalsCard(day.totals) }
            items(day.meals, key = { it.meal }) { meal ->
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(mealLabel(meal.meal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        MacroRow(meal.totals)
                        Spacer(Modifier.height(8.dp))
                        meal.slots.forEachIndexed { slotIndex, sc ->
                            val disabled = SettingsRepository.templateGroupKey(sc.slot.meal, sc.slot.groupId) in disabledTemplateGroups
                            if (slotIndex > 0) Spacer(Modifier.height(12.dp))
                            Text(
                                sc.slot.groupName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.alpha(if (disabled) 0.5f else 1f).semantics { heading() }.padding(bottom = 2.dp),
                            )
                            val placeholder = stringResource(R.string.equivalent_placeholder)
                            val portionsWord = stringResource(R.string.portions)
                            val rows = mutableListOf<DayRowUi>()
                            if (sc.allocations.isEmpty()) {
                                rows += DayRowUi(
                                    name = placeholder,
                                    detail = "${formatAmount(sc.slot.portions)} $portionsWord",
                                    kcal = sc.macros.kcal,
                                    isPlaceholder = true,
                                )
                            } else {
                                sc.allocations.forEach { alloc ->
                                    rows += DayRowUi(
                                        name = alloc.allocation.foodName,
                                        detail = "${formatAmount(alloc.effectivePortions)} $portionsWord · ${formatAmount(alloc.quantity)} ${alloc.allocation.unit}",
                                        kcal = alloc.macros.kcal,
                                        isPlaceholder = false,
                                    )
                                }
                                if (sc.remainderPortions > 1e-9) {
                                    rows += DayRowUi(
                                        name = placeholder,
                                        detail = "${formatAmount(sc.remainderPortions)} $portionsWord",
                                        kcal = sc.remainderMacros.kcal,
                                        isPlaceholder = true,
                                    )
                                }
                            }
                            rows.forEach { row ->
                                Row(
                                    Modifier.fillMaxWidth().alpha(if (disabled) 0.5f else 1f).clickable(enabled = !disabled) { editing = sc }.padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(row.name, fontWeight = if (row.isPlaceholder) FontWeight.Normal else FontWeight.Medium,
                                            fontStyle = if (row.isPlaceholder) FontStyle.Italic else FontStyle.Normal)
                                        Text(row.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${formatAmount(row.kcal)} kcal", style = MaterialTheme.typography.bodySmall)
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class PickerStep { Select, Distribute }

@Composable
internal fun SelectedFoodsSummary(
    selectedFoods: List<Pair<String, String>>,
    onDeselectFood: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth().testTag("selected_foods_summary")) {
        Text(
            text = if (selectedFoods.isEmpty()) {
                stringResource(R.string.no_selected_foods)
            } else {
                pluralStringResource(R.plurals.selected_foods_count, selectedFoods.size, selectedFoods.size)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (selectedFoods.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                selectedFoods.forEach { (id, name) ->
                    val removeLabel = stringResource(R.string.remove_selected_food, name)
                    Surface(
                        onClick = { onDeselectFood(id) },
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .semantics(mergeDescendants = true) { contentDescription = removeLabel }
                            .testTag("selected_food_pill_$id"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodPickerDialog(
    slot: SlotCalc,
    loadFoods: suspend (groupId: String) -> List<FoodItemEntity>,
    onDismiss: () -> Unit,
    onSave: (List<Pair<String, Double>>) -> Unit,
) {
    var options by remember(slot.slot.groupId) { mutableStateOf<List<FoodItemEntity>>(emptyList()) }
    LaunchedEffect(slot.slot.groupId) { options = loadFoods(slot.slot.groupId) }
    var step by remember(slot.slot.id) { mutableStateOf(PickerStep.Select) }
    var selectedIds by remember(slot.slot.id) {
        mutableStateOf(slot.allocations.map { it.allocation.foodItemId }.toSet())
    }
    var searchQuery by remember(slot.slot.id) { mutableStateOf("") }
    var amounts by remember(slot.slot.id) {
        mutableStateOf(slot.allocations.associate { it.allocation.foodItemId to formatAmount(it.assignedPortions) })
    }

    fun parsedAmount(foodItemId: String): Double? {
        val text = (amounts[foodItemId] ?: "0").trim()
        if (text.isEmpty()) return 0.0
        return text.replace(',', '.').toDoubleOrNull()
    }

    val hasExistingAssignments = slot.allocations.isNotEmpty()
    val canContinue = selectedIds.isNotEmpty() || hasExistingAssignments
    val filteredOptions = options.filter { foodMatchesSearch(it.name, searchQuery) }
    val selectedOptions = options.filter { it.id in selectedIds }
    val entries = selectedOptions.map { item -> item to parsedAmount(item.id) }
    val assignedTotal = entries.sumOf { it.second ?: 0.0 }
    val valid = options.isNotEmpty() &&
        entries.all { it.second != null && it.second!! >= 0.0 } &&
        assignedTotal <= slot.slot.portions + 1e-9

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.select_food)) },
        text = {
            Column {
                when (step) {
                    PickerStep.Select -> {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.fillMaxWidth().testTag("food_search"),
                            singleLine = true,
                            label = { Text(stringResource(R.string.search_foods)) },
                        )
                        Spacer(Modifier.height(8.dp))
                        SelectedFoodsSummary(
                            selectedFoods = selectedOptions.map { it.id to it.name },
                            onDeselectFood = { selectedIds = selectedIds - it },
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                            items(filteredOptions, key = { it.id }) { item ->
                                val selected = item.id in selectedIds
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .testTag("food_option_${item.id}")
                                        .selectable(selected = selected, role = Role.Checkbox) {
                                            selectedIds = if (selected) selectedIds - item.id else selectedIds + item.id
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(checked = selected, onCheckedChange = null)
                                    Column(Modifier.weight(1f)) {
                                        Text(item.name)
                                        Text("${formatAmount(item.portionAmount)} ${item.unit}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    PickerStep.Distribute -> {
                        Text(
                            stringResource(
                                R.string.slot_assignments_summary,
                                formatAmount(assignedTotal.coerceAtLeast(0.0)),
                                formatAmount(slot.slot.portions),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                            items(selectedOptions, key = { it.id }) { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(item.name)
                                        Text("${formatAmount(item.portionAmount)} ${item.unit}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedTextField(
                                        value = amounts[item.id] ?: "0",
                                        onValueChange = { amounts = amounts + (item.id to it) },
                                        modifier = Modifier.width(88.dp),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        label = { Text(stringResource(R.string.portions_label)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (step) {
                PickerStep.Select -> {
                    TextButton(enabled = canContinue, onClick = { step = PickerStep.Distribute }) {
                        Text(stringResource(R.string.continue_step))
                    }
                }
                PickerStep.Distribute -> {
                    TextButton(
                        enabled = valid,
                        onClick = {
                            onSave(entries.mapNotNull { (item, amount) ->
                                if (amount != null && amount > 0.0) item.id to amount else null
                            })
                        },
                    ) { Text(stringResource(R.string.save)) }
                }
            }
        },
        dismissButton = {
            when (step) {
                PickerStep.Select -> {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                }
                PickerStep.Distribute -> {
                    Row {
                        TextButton(onClick = { step = PickerStep.Select }) {
                            Text(stringResource(R.string.back_action))
                        }
                        TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    }
                }
            }
        },
    )
}

@Composable
fun DayTotalsCard(t: Macro) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Total del día", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            MacroRow(t)
        }
    }
}

@Composable
fun MacroRow(t: Macro) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        MacroPill("Kcal", formatAmount(t.kcal))
        MacroPill("Prot", formatAmount(t.protein) + " g")
        MacroPill("Líp", formatAmount(t.lipids) + " g")
        MacroPill("Carb", formatAmount(t.carbs) + " g")
    }
}

@Composable
fun mealLabel(meal: String): String = when (meal) {
    "Desayuno" -> stringResource(R.string.meal_desayuno)
    "Almuerzo" -> stringResource(R.string.meal_almuerzo)
    "Comida" -> stringResource(R.string.meal_comida)
    "Colación" -> stringResource(R.string.meal_colacion)
    "Cena" -> stringResource(R.string.meal_cena)
    else -> meal
}
