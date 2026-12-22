package mx.positivo.plandeequivalentes.domain

import mx.positivo.plandeequivalentes.data.db.AllocationWithFood
import mx.positivo.plandeequivalentes.data.db.SlotWithFood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculationsTest {
    private fun slot(
        id: Int = 1, day: Int = 1, meal: String = "Desayuno", groupId: String = "FRUTAS",
        groupName: String = "Frutas", gKcal: Double = 60.0, gP: Double = 2.0, gL: Double = 0.0, gC: Double = 15.0,
        foodItemId: String? = "FRUTAS:fresa congelada", foodName: String? = "fresa congelada",
        portionAmount: Double? = 0.5, unit: String? = "taza", portions: Double = 1.0,
    ) = SlotWithFood(id, day, meal, groupId, groupName, gKcal, gP, gL, gC, foodItemId, foodName, portionAmount, unit, portions)

    private fun alloc(
        slotId: Int = 1, id: Long = 1, foodItemId: String, foodName: String,
        portionAmount: Double, unit: String, portions: Double, updatedAt: Long = 0,
    ) = AllocationWithFood(id, slotId, foodItemId, foodName, portionAmount, unit, portions, updatedAt)

    @Test
    fun `quantity is portions times item portion`() {
        val s = slot(portions = 1.0, portionAmount = 0.5)
        assertEquals(0.5, slotQuantity(s)!!, 0.0001)
    }

    @Test
    fun `macros use group base not item`() {
        val s = slot(portions = 2.0, gKcal = 60.0, gP = 2.0, gL = 0.0, gC = 15.0)
        val m = slotMacros(s)
        assertEquals(120.0, m.kcal, 0.0001)
        assertEquals(4.0, m.protein, 0.0001)
        assertEquals(0.0, m.lipids, 0.0001)
        assertEquals(30.0, m.carbs, 0.0001)
    }

    @Test
    fun `equivalent-only slot has no quantity but has macros`() {
        val s = slot(foodItemId = null, foodName = null, portionAmount = null, unit = null, portions = 2.0,
            groupId = "LEGUMINOSAS", groupName = "Leguminosas", gKcal = 120.0, gP = 8.0, gL = 1.0, gC = 20.0)
        assertNull(slotQuantity(s))
        val m = slotMacros(s)
        assertEquals(240.0, m.kcal, 0.0001)
        assertEquals(16.0, m.protein, 0.0001)
    }

    @Test
    fun `day totals sum meal macros`() {
        val slots = listOf(
            slot(id = 1, meal = "Desayuno", portions = 1.0, gKcal = 60.0, gP = 2.0, gL = 0.0, gC = 15.0),
            slot(id = 2, meal = "Desayuno", portions = 0.5, groupId = "CEREALES", groupName = "Cereales",
                gKcal = 70.0, gP = 2.0, gL = 0.0, gC = 15.0, foodItemId = "CEREALES:avena", foodName = "avena", portionAmount = 0.5, unit = "taza"),
            slot(id = 3, meal = "Comida", portions = 4.0, groupId = "PROTEINAS", groupName = "Producto de origen animal",
                gKcal = 75.0, gP = 7.0, gL = 5.0, gC = 0.0, foodItemId = "PROTEINAS:milanesa de pollo", foodName = "milanesa de pollo", portionAmount = 30.0, unit = "grs"),
        )
        val day = calcDay(1, slots)
        val desayuno = day.meals.first { it.meal == "Desayuno" }.totals
        assertEquals(95.0, desayuno.kcal, 0.0001) // 60 + 35
        assertEquals(395.0, day.totals.kcal, 0.0001) // 60+35+300
    }

    @Test
    fun `split allocations expand quantities and sum to slot macros`() {
        val s = slot(id = 1, portions = 2.0, foodItemId = null, foodName = null, portionAmount = null, unit = null)
        val allocs = listOf(
            alloc(id = 1, foodItemId = "FRUTAS:manzana", foodName = "manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0, updatedAt = 100),
            alloc(id = 2, foodItemId = "FRUTAS:fresa", foodName = "fresa", portionAmount = 0.5, unit = "taza", portions = 1.0, updatedAt = 200),
        )
        val sc = calcDay(1, listOf(s), allocs).meals.first { it.meal == "Desayuno" }.slots.single()
        assertEquals(listOf(1.0, 1.0), sc.allocations.map { it.effectivePortions })
        assertEquals(listOf(1.0, 0.5), sc.allocations.map { it.quantity })
        assertEquals(0.0, sc.remainderPortions, 0.0001)
        assertEquals(120.0, sc.macros.kcal, 0.0001) // slot total: 2 portions x 60
        assertEquals(120.0, sc.allocations.sumOf { it.macros.kcal } + sc.remainderMacros.kcal, 0.0001)
    }

    @Test
    fun `partial assignment leaves equivalent remainder`() {
        val s = slot(id = 1, portions = 2.0, foodItemId = null, foodName = null, portionAmount = null, unit = null)
        val allocs = listOf(
            alloc(id = 1, foodItemId = "FRUTAS:manzana", foodName = "manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
        )
        val sc = calcDay(1, listOf(s), allocs).meals.first { it.meal == "Desayuno" }.slots.single()
        assertEquals(1.0, sc.remainderPortions, 0.0001)
        assertEquals(60.0, sc.remainderMacros.kcal, 0.0001)
        assertEquals(120.0, sc.allocations.sumOf { it.macros.kcal } + sc.remainderMacros.kcal, 0.0001)
    }

    @Test
    fun `disabled allocations are effective zero`() {
        // Disabled template groups lock slot portions at 0; stored assignments remain.
        val s = slot(id = 1, portions = 0.0, foodItemId = null, foodName = null, portionAmount = null, unit = null)
        val allocs = listOf(
            alloc(id = 1, foodItemId = "FRUTAS:manzana", foodName = "manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0, updatedAt = 100),
            alloc(id = 2, foodItemId = "FRUTAS:fresa", foodName = "fresa", portionAmount = 0.5, unit = "taza", portions = 1.0, updatedAt = 200),
        )
        val sc = calcDay(1, listOf(s), allocs, disabledGroups = setOf("Desayuno" to "FRUTAS"))
            .meals.first { it.meal == "Desayuno" }.slots.single()
        assertEquals(listOf(0.0, 0.0), sc.allocations.map { it.effectivePortions })
        assertEquals(listOf(0.0, 0.0), sc.allocations.map { it.quantity })
        assertEquals(0.0, sc.remainderPortions, 0.0001)
        assertEquals(0.0, sc.macros.kcal, 0.0001)
    }

    @Test
    fun `transient excess is virtually trimmed newest first`() {
        val s = slot(id = 1, portions = 1.0, foodItemId = null, foodName = null, portionAmount = null, unit = null)
        val allocs = listOf(
            alloc(id = 1, foodItemId = "FRUTAS:manzana", foodName = "manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0, updatedAt = 100),
            alloc(id = 2, foodItemId = "FRUTAS:fresa", foodName = "fresa", portionAmount = 0.5, unit = "taza", portions = 1.0, updatedAt = 200),
        )
        val sc = calcDay(1, listOf(s), allocs).meals.first { it.meal == "Desayuno" }.slots.single()
        val byFood = sc.allocations.associate { it.allocation.foodItemId to it.effectivePortions }
        assertEquals(mapOf("FRUTAS:manzana" to 1.0, "FRUTAS:fresa" to 0.0), byFood)
        assertEquals(listOf(1.0, 1.0), sc.allocations.map { it.assignedPortions }) // stored untouched
        assertEquals(0.0, sc.remainderPortions, 0.0001)
    }

    @Test
    fun `zero portion slot has no allocations and zero remainder`() {
        val s = slot(id = 1, portions = 0.0, foodItemId = null, foodName = null, portionAmount = null, unit = null)
        val sc = calcDay(1, listOf(s)).meals.first { it.meal == "Desayuno" }.slots.single()
        assertTrue(sc.allocations.isEmpty())
        assertEquals(0.0, sc.remainderPortions, 0.0001)
        assertEquals(0.0, sc.macros.kcal, 0.0001)
    }

    @Test
    fun `shopping aggregates split allocations separately and scales by personas`() {
        val slots = listOf(
            slot(id = 1, day = 1, portions = 2.0, foodItemId = null, foodName = null, portionAmount = null, unit = null),
            slot(id = 11, day = 2, portions = 2.0, foodItemId = null, foodName = null, portionAmount = null, unit = null),
        )
        val allocs = listOf(
            alloc(slotId = 1, id = 1, foodItemId = "FRUTAS:manzana", foodName = "manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
            alloc(slotId = 1, id = 2, foodItemId = "FRUTAS:fresa", foodName = "fresa", portionAmount = 0.5, unit = "taza", portions = 1.0),
            alloc(slotId = 11, id = 3, foodItemId = "FRUTAS:manzana", foodName = "manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
        )
        val list = aggregateShopping(slots, allocs, disabledGroups = emptySet(), selectedDays = setOf(1, 2), personas = 2)
        assertEquals(2, list.size)
        assertEquals("fresa", list[0].name)
        assertEquals(1.0, list[0].quantity, 0.0001) // 1 x 0.5 taza x 2 personas
        assertEquals("manzana", list[1].name)
        assertEquals(4.0, list[1].quantity, 0.0001) // (1 + 1) x 1 pieza x 2 personas
    }

    @Test
    fun `shopping excludes unnamed equivalent-only slots`() {
        val slots = listOf(
            slot(id = 1, portions = 2.0, foodItemId = null, foodName = null, portionAmount = null, unit = null),
            slot(id = 2, foodItemId = null, foodName = null, portionAmount = null, unit = null, portions = 1.0,
                groupId = "VERDURAS", groupName = "Verduras", gKcal = 25.0, gP = 2.0, gL = 0.0, gC = 4.0),
        )
        val allocs = listOf(
            alloc(slotId = 2, id = 1, foodItemId = "VERDURAS:pepino", foodName = "pepino con cáscara", portionAmount = 2.0, unit = "taza", portions = 1.0),
        )
        val list = aggregateShopping(slots, allocs, disabledGroups = emptySet(), selectedDays = setOf(1), personas = 1)
        assertEquals(1, list.size)
        assertEquals("pepino con cáscara", list[0].name)
    }

    @Test
    fun `shopping respects selected days`() {
        val slots = listOf(
            slot(id = 1, day = 1, portions = 1.0, foodItemId = null, foodName = null, portionAmount = null, unit = null),
            slot(id = 11, day = 2, portions = 1.0, foodItemId = null, foodName = null, portionAmount = null, unit = null),
        )
        val allocs = listOf(
            alloc(slotId = 1, id = 1, foodItemId = "FRUTAS:manzana", foodName = "manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
            alloc(slotId = 11, id = 2, foodItemId = "FRUTAS:manzana", foodName = "manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
        )
        val list = aggregateShopping(slots, allocs, disabledGroups = emptySet(), selectedDays = setOf(1), personas = 1)
        assertEquals(1.0, list[0].quantity, 0.0001)
    }

    @Test
    fun `shopping disabled allocations contribute zero`() {
        val slots = listOf(
            slot(id = 1, portions = 0.0, foodItemId = null, foodName = null, portionAmount = null, unit = null),
        )
        val allocs = listOf(
            alloc(id = 1, foodItemId = "FRUTAS:manzana", foodName = "manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
        )
        val list = aggregateShopping(
            slots, allocs, disabledGroups = setOf("Desayuno" to "FRUTAS"),
            selectedDays = setOf(1), personas = 2,
        )
        assertTrue(list.isEmpty())
    }

    @Test
    fun `food search is case and accent insensitive substring`() {
        assertTrue(foodMatchesSearch("dátil seco", "datil"))
        assertTrue(foodMatchesSearch("dátil seco", "DÁTIL"))
        assertTrue(foodMatchesSearch("manzana", "MANZ"))
        assertTrue(foodMatchesSearch("manzana", "  "))
        assertTrue(foodMatchesSearch("manzana", ""))
        assertFalse(foodMatchesSearch("manzana", "pera"))
    }

    @Test
    fun `calcWeek returns 7 days in order and empty day totals zero`() {
        val slots = listOf(
            slot(id = 1, day = 1, meal = "Desayuno", portions = 1.0, gKcal = 60.0, gP = 2.0, gL = 0.0, gC = 15.0),
            // Saturday empty structure (null food, 0 portions)
            slot(id = 2, day = 6, meal = "Desayuno", foodItemId = null, foodName = null, portionAmount = null, unit = null, portions = 0.0,
                groupId = "VERDURAS", groupName = "Verduras", gKcal = 25.0, gP = 2.0, gL = 0.0, gC = 4.0),
        )
        val week = calcWeek(slots)
        assertEquals(7, week.size)
        assertEquals(listOf(1,2,3,4,5,6,7), week.map { it.dayIndex })
        val sat = week.first { it.dayIndex == 6 }
        assertEquals(0.0, sat.totals.kcal, 0.0001)
        assertEquals(0.0, sat.totals.protein, 0.0001)
        assertEquals(0.0, sat.totals.carbs, 0.0001)
        val sun = week.first { it.dayIndex == 7 }
        assertEquals(0.0, sun.totals.kcal, 0.0001)
    }

    @Test
    fun `template daily macros count each meal group only once across all days`() {
        val slots = (1..7).map { day -> slot(id = day, day = day, portions = 1.0) }
        val macros = calcTemplateDailyMacros(slots)
        assertEquals(60.0, macros.kcal, 0.0001)
        assertEquals(2.0, macros.protein, 0.0001)
        assertEquals(15.0, macros.carbs, 0.0001)
    }

    @Test
    fun `template daily macros sum different meals and groups`() {
        val slots = listOf(
            slot(id = 1, portions = 1.0),
            slot(id = 2, groupId = "CEREALES", groupName = "Cereales",
                gKcal = 70.0, gP = 2.0, gL = 0.0, gC = 15.0, portions = 0.5),
            slot(id = 3, meal = "Comida", groupId = "PROTEINAS", groupName = "Producto de origen animal",
                gKcal = 75.0, gP = 7.0, gL = 5.0, gC = 0.0, portions = 4.0),
        )
        val macros = calcTemplateDailyMacros(slots)
        assertEquals(395.0, macros.kcal, 0.0001)
        assertEquals(31.0, macros.protein, 0.0001)
        assertEquals(20.0, macros.lipids, 0.0001)
        assertEquals(22.5, macros.carbs, 0.0001)
    }

    @Test
    fun `template daily macros use override portions for edited group`() {
        val slots = listOf(
            slot(id = 1, portions = 1.0),
            slot(id = 2, meal = "Comida", groupId = "CEREALES", groupName = "Cereales",
                gKcal = 70.0, gP = 2.0, gL = 0.0, gC = 15.0, portions = 1.0),
        )
        val macros = calcTemplateDailyMacros(slots, overrides = mapOf(("Desayuno" to "FRUTAS") to 2.0))
        assertEquals(190.0, macros.kcal, 0.0001)
        assertEquals(6.0, macros.protein, 0.0001)
        assertEquals(45.0, macros.carbs, 0.0001)
    }

    @Test
    fun `template daily macros ignore disabled group even with saved or draft portions`() {
        val macros = calcTemplateDailyMacros(
            listOf(slot(id = 1, portions = 3.0)),
            overrides = mapOf(("Desayuno" to "FRUTAS") to 5.0),
            disabledGroups = setOf("Desayuno" to "FRUTAS"),
        )
        assertEquals(0.0, macros.kcal, 0.0001)
        assertEquals(0.0, macros.protein, 0.0001)
        assertEquals(0.0, macros.lipids, 0.0001)
        assertEquals(0.0, macros.carbs, 0.0001)
    }

    @Test
    fun `template daily macros zero portions contribute zero`() {
        val macros = calcTemplateDailyMacros(listOf(slot(id = 1, portions = 0.0)))
        assertEquals(0.0, macros.kcal, 0.0001)
        assertEquals(0.0, macros.protein, 0.0001)
        assertEquals(0.0, macros.lipids, 0.0001)
        assertEquals(0.0, macros.carbs, 0.0001)
    }

    @Test
    fun `template daily macros are not scaled by people or selected days`() {
        val oneDay = listOf(slot(id = 1, day = 1, portions = 2.0))
        val sevenDays = (1..7).map { day -> slot(id = day, day = day, portions = 2.0) }
        val one = calcTemplateDailyMacros(oneDay)
        val many = calcTemplateDailyMacros(sevenDays)
        assertEquals(one, many)
        assertEquals(120.0, many.kcal, 0.0001) // not 840 and no personas factor exists
    }
}
