package mx.positivo.plandeequivalentes.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.positivo.plandeequivalentes.R
import mx.positivo.plandeequivalentes.data.db.AllocationWithFood
import mx.positivo.plandeequivalentes.data.db.SlotWithFood
import mx.positivo.plandeequivalentes.domain.MAX_DAY
import mx.positivo.plandeequivalentes.domain.MIN_DAY
import mx.positivo.plandeequivalentes.domain.SlotCalc
import mx.positivo.plandeequivalentes.domain.AllocationCalc
import mx.positivo.plandeequivalentes.domain.calcDay
import mx.positivo.plandeequivalentes.domain.formatAmount

private const val EPSILON = 1e-9

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanViewScreen(
    slots: List<SlotWithFood>,
    allocations: List<AllocationWithFood>,
    disabledTemplateGroups: Set<String>,
    includedDays: Set<Int>,
) {
    var selectedDay by remember { mutableIntStateOf(MIN_DAY) }
    val effectiveDay = selectedDay.takeIf { it in includedDays } ?: includedDays.minOrNull()
    val disabledGroups = remember(disabledTemplateGroups) {
        disabledTemplateGroups.mapNotNull { key ->
            val parts = key.split("|")
            if (parts.size == 2) parts[0] to parts[1] else null
        }.toSet()
    }
    val day = remember(slots, allocations, disabledGroups, effectiveDay) {
        effectiveDay?.let { calcDay(it, slots, allocations, disabledGroups) }
    }
    val portionsWord = stringResource(R.string.portions)

    val visibleMeals = day?.meals?.mapNotNull { meal ->
        val visibleSlots = meal.slots.mapNotNull { slotCalc: SlotCalc ->
            val visible = slotCalc.allocations.filter { it.effectivePortions > EPSILON }
            if (visible.isEmpty()) null else slotCalc to visible
        }
        if (visibleSlots.isEmpty()) null else meal to visibleSlots
    } ?: emptyList()

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.nav_plan_view)) }
        )
    }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (MIN_DAY..MAX_DAY).forEach { dayIndex ->
                    FilterChip(
                        selected = effectiveDay == dayIndex,
                        enabled = dayIndex in includedDays,
                        onClick = { selectedDay = dayIndex },
                        label = { Text(dayName(dayIndex)) },
                        modifier = Modifier.testTag("plan_view_day_$dayIndex"),
                    )
                }
            }
            if (effectiveDay == null) {
                Text(
                    stringResource(R.string.plan_view_no_included_days),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("plan_view_no_included"),
                )
            } else if (visibleMeals.isEmpty()) {
                Text(
                    stringResource(R.string.plan_view_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("plan_view_empty"),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    day?.totals?.let { totals -> item { DayTotalsCard(totals) } }
                    items(visibleMeals, key = { it.first.meal }) { (meal, visibleSlots) ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    mealLabel(meal.meal),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                MacroRow(meal.totals)
                                Spacer(Modifier.height(8.dp))
                                visibleSlots.forEachIndexed { slotIndex, (slotCalc, visibleAllocations) ->
                                    if (slotIndex > 0) Spacer(Modifier.height(12.dp))
                                    Text(
                                        slotCalc.slot.groupName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.semantics { heading() }.padding(bottom = 2.dp),
                                    )
                                    visibleAllocations.forEach { alloc: AllocationCalc ->
                                        Row(
                                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    alloc.allocation.foodName,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    "${formatAmount(alloc.effectivePortions)} $portionsWord · ${formatAmount(alloc.quantity)} ${alloc.allocation.unit}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                "${formatAmount(alloc.macros.kcal)} kcal",
                                                style = MaterialTheme.typography.bodySmall
                                            )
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
    }
}
