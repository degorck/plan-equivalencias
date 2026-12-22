package mx.positivo.plandeequivalentes.domain

import mx.positivo.plandeequivalentes.data.db.AllocationWithFood
import mx.positivo.plandeequivalentes.data.db.SlotWithFood
import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.round

data class Macro(
    val kcal: Double = 0.0,
    val protein: Double = 0.0,
    val lipids: Double = 0.0,
    val carbs: Double = 0.0,
) {
    operator fun plus(o: Macro) = Macro(kcal + o.kcal, protein + o.protein, lipids + o.lipids, carbs + o.carbs)
}

data class AllocationCalc(
    val allocation: AllocationWithFood,
    val assignedPortions: Double,
    val effectivePortions: Double,
    val quantity: Double,
    val macros: Macro,
)

data class SlotCalc(
    val slot: SlotWithFood,
    val allocations: List<AllocationCalc>,
    val remainderPortions: Double,
    val remainderMacros: Macro,
    val macros: Macro,
    // Legacy single-food view (first effective allocation, else the slot's own food).
    // Day rows are being migrated to per-allocation rendering (task 3.2).
    val quantity: Double?,
    val unit: String?,
)

data class MealCalc(
    val meal: String,
    val slots: List<SlotCalc>,
    val totals: Macro,
)

data class DayCalc(
    val dayIndex: Int,
    val meals: List<MealCalc>,
    val totals: Macro,
)

data class ShoppingItem(
    val key: String,
    val name: String,
    val unit: String,
    val quantity: Double,
)

val MEAL_ORDER = listOf("Desayuno", "Almuerzo", "Comida", "Colación", "Cena")

private const val EPSILON = 1e-9

fun slotQuantity(slot: SlotWithFood): Double? {
    val amount = slot.portionAmount ?: return null
    return slot.portions * amount
}

fun slotMacros(slot: SlotWithFood): Macro = Macro(
    kcal = slot.portions * slot.groupKcal,
    protein = slot.portions * slot.groupProtein,
    lipids = slot.portions * slot.groupLipids,
    carbs = slot.portions * slot.groupCarbs,
)

private fun groupMacros(slot: SlotWithFood, portions: Double): Macro = Macro(
    kcal = portions * slot.groupKcal,
    protein = portions * slot.groupProtein,
    lipids = portions * slot.groupLipids,
    carbs = portions * slot.groupCarbs,
)

/**
 * Effective portions per allocation, in the input order: all zero while disabled;
 * otherwise stored amounts virtually trimmed newest-first (updatedAt DESC, id DESC)
 * when their sum exceeds the slot's template portions.
 */
fun effectiveAllocationPortions(
    slotPortions: Double,
    allocations: List<AllocationWithFood>,
    disabled: Boolean,
): List<Double> {
    if (disabled) return allocations.map { 0.0 }
    val effective = allocations.map { it.portions }.toMutableList()
    var excess = effective.sum() - slotPortions
    if (excess > EPSILON) {
        val newestFirst = allocations.indices.sortedWith(
            compareByDescending<Int> { allocations[it].updatedAt }.thenByDescending { allocations[it].id }
        )
        for (index in newestFirst) {
            if (excess <= EPSILON) break
            val cut = minOf(effective[index], excess)
            effective[index] -= cut
            excess -= cut
        }
    }
    return effective.map { if (abs(it) < EPSILON) 0.0 else it }
}

fun calcSlot(
    slot: SlotWithFood,
    allocations: List<AllocationWithFood> = emptyList(),
    disabled: Boolean = false,
): SlotCalc {
    val effective = effectiveAllocationPortions(slot.portions, allocations, disabled)
    val allocationCalcs = allocations.mapIndexed { index, allocation ->
        val eff = effective[index]
        AllocationCalc(
            allocation = allocation,
            assignedPortions = allocation.portions,
            effectivePortions = eff,
            quantity = eff * allocation.portionAmount,
            macros = groupMacros(slot, eff),
        )
    }
    val remainder = (slot.portions - effective.sum()).coerceAtLeast(0.0)
    val remainderPortions = if (abs(remainder) < EPSILON) 0.0 else remainder
    return SlotCalc(
        slot = slot,
        allocations = allocationCalcs,
        remainderPortions = remainderPortions,
        remainderMacros = groupMacros(slot, remainderPortions),
        macros = slotMacros(slot),
        quantity = allocationCalcs.firstOrNull()?.quantity ?: slotQuantity(slot),
        unit = allocationCalcs.firstOrNull()?.allocation?.unit ?: slot.unit,
    )
}

fun calcDay(
    dayIndex: Int,
    slots: List<SlotWithFood>,
    allocations: List<AllocationWithFood> = emptyList(),
    disabledGroups: Set<Pair<String, String>> = emptySet(),
): DayCalc {
    val daySlots = slots.filter { it.dayIndex == dayIndex }
    val bySlotId = allocations.groupBy { it.slotId }
    val meals = MEAL_ORDER.map { meal ->
        val mealSlots = daySlots.filter { it.meal == meal }.map { slot ->
            val disabled = (slot.meal to slot.groupId) in disabledGroups
            calcSlot(slot, bySlotId[slot.id].orEmpty(), disabled)
        }
        MealCalc(meal, mealSlots, mealSlots.fold(Macro()) { acc, s -> acc + s.macros })
    }
    val totals = meals.fold(Macro()) { acc, m -> acc + m.totals }
    return DayCalc(dayIndex, meals, totals)
}

const val MIN_DAY = 1
const val MAX_DAY = 7

fun calcWeek(slots: List<SlotWithFood>): List<DayCalc> = (MIN_DAY..MAX_DAY).map { calcDay(it, slots) }

/**
 * Macros for one day of the meal template: the first slot per meal and food group is
 * representative, since template portions are shared by all days. Overrides model values
 * currently being edited in the UI; disabled groups always contribute zero. No people or
 * day-selection factors are applied.
 */
fun calcTemplateDailyMacros(
    slots: List<SlotWithFood>,
    overrides: Map<Pair<String, String>, Double> = emptyMap(),
    disabledGroups: Set<Pair<String, String>> = emptySet(),
): Macro {
    val representatives = linkedMapOf<Pair<String, String>, SlotWithFood>()
    for (slot in slots) {
        representatives.putIfAbsent(slot.meal to slot.groupId, slot)
    }
    var total = Macro()
    for ((key, slot) in representatives) {
        val portions = if (key in disabledGroups) 0.0 else overrides[key] ?: slot.portions
        total += Macro(
            kcal = portions * slot.groupKcal,
            protein = portions * slot.groupProtein,
            lipids = portions * slot.groupLipids,
            carbs = portions * slot.groupCarbs,
        )
    }
    return total
}

fun aggregateShopping(
    slots: List<SlotWithFood>,
    allocations: List<AllocationWithFood>,
    disabledGroups: Set<Pair<String, String>>,
    selectedDays: Set<Int>,
    personas: Int,
): List<ShoppingItem> {
    val factor = personas.coerceAtLeast(1).toDouble()
    val bySlotId = allocations.groupBy { it.slotId }
    val map = linkedMapOf<String, ShoppingItem>()
    for (slot in slots) {
        if (slot.dayIndex !in selectedDays) continue
        val disabled = (slot.meal to slot.groupId) in disabledGroups
        val slotCalc = calcSlot(slot, bySlotId[slot.id].orEmpty(), disabled)
        for (alloc in slotCalc.allocations) {
            val name = alloc.allocation.foodName
            val unit = alloc.allocation.unit
            val qty = alloc.quantity
            val key = "${name.lowercase().trim()}|${unit.lowercase().trim()}"
            val existing = map[key]
            if (existing == null) {
                map[key] = ShoppingItem(key, name, unit, qty * factor)
            } else {
                map[key] = existing.copy(quantity = existing.quantity + qty * factor)
            }
        }
    }
    return map.values
        .filter { it.quantity > EPSILON }
        .sortedBy { it.name.lowercase() }
}

fun foodMatchesSearch(foodName: String, query: String): Boolean {
    val normalizedQuery = normalizeSearchText(query.trim())
    if (normalizedQuery.isEmpty()) return true
    return normalizeSearchText(foodName).contains(normalizedQuery)
}

private fun normalizeSearchText(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()

fun formatAmount(value: Double): String {
    val rounded = round(value * 100.0) / 100.0
    return if (abs(rounded - rounded.toLong()) < 0.0001) {
        rounded.toLong().toString()
    } else {
        // trim trailing zeros
        val s = String.format(java.util.Locale.US, "%.2f", rounded)
        s.trimEnd('0').trimEnd('.')
    }
}
