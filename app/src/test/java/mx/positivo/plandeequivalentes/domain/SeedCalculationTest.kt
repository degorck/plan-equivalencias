package mx.positivo.plandeequivalentes.domain

import kotlinx.serialization.json.Json
import mx.positivo.plandeequivalentes.data.db.SlotWithFood
import mx.positivo.plandeequivalentes.data.seed.SeedData
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class SeedCalculationTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `lunes totals match workbook`() {
        val seed = json.decodeFromString(SeedData.serializer(), File("src/main/assets/seed.json").readText())
        val groups = seed.groups.associateBy { it.id }
        val items = seed.items.associateBy { it.id }
        val slots = seed.plan.map { s ->
            val g = groups[s.groupId]!!
            val item = s.foodItemId?.let { items[it] }
            SlotWithFood(
                id = s.id, dayIndex = s.dayIndex, meal = s.meal, groupId = s.groupId,
                groupName = g.name, groupKcal = g.kcal, groupProtein = g.protein, groupLipids = g.lipids, groupCarbs = g.carbs,
                foodItemId = s.foodItemId, foodName = item?.name, portionAmount = item?.portionAmount, unit = item?.unit, portions = s.portions,
            )
        }
        val day = calcDay(1, slots)
        assertEquals(2210.0, day.totals.kcal, 0.1)
        assertEquals(126.0, day.totals.protein, 0.1)
        assertEquals(83.0, day.totals.lipids, 0.1)
        assertEquals(240.0, day.totals.carbs, 0.1)

        // equivalent-only slot exists (Lunes Comida LEGUMINOSAS)
        val eq = day.meals.first { it.meal == "Comida" }.slots.first { it.slot.groupId == "LEGUMINOSAS" && it.slot.foodItemId == null }
        assertEquals(2.0, eq.slot.portions, 0.001)
        assertEquals(null, eq.quantity)
        assertEquals(240.0, eq.macros.kcal, 0.1)
    }
}
