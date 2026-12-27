package mx.positivo.plandeequivalentes.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import mx.positivo.plandeequivalentes.data.db.AllocationWithFood
import mx.positivo.plandeequivalentes.data.db.SlotWithFood
import mx.positivo.plandeequivalentes.domain.calcDay
import mx.positivo.plandeequivalentes.domain.formatAmount
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlanViewScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun selectedFoodsShowPortionsQuantityKcalAndSplitRows() {
        setPlanView(
            slots = listOf(
                slot(id = 1, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 2.0, kcal = 60.0),
                slot(id = 2, meal = "Desayuno", groupId = "CEREALES", groupName = "Cereales", portions = 1.0, kcal = 70.0),
            ),
            allocations = listOf(
                alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
                alloc(id = 2, slotId = 1, foodId = "fresa", name = "Fresas", portionAmount = 0.5, unit = "taza", portions = 1.0),
                alloc(id = 3, slotId = 2, foodId = "avena", name = "Avena", portionAmount = 0.5, unit = "taza", portions = 1.0),
            ),
        )

        // Split slot: one row per food, each with portions, quantity + unit, and kcal.
        composeRule.onNodeWithText("Manzana").assertIsDisplayed()
        composeRule.onNodeWithText("1 porciones · 1 pieza").assertIsDisplayed()
        // Both split Frutas rows carry their own 60 kcal.
        composeRule.onAllNodesWithText("60 kcal").assertCountEquals(2)
        composeRule.onNodeWithText("Fresas").assertIsDisplayed()
        // Fresas and Avena share the same detail text (1 portion of 0.5 taza).
        composeRule.onAllNodesWithText("1 porciones · 0.5 taza").assertCountEquals(2)
        composeRule.onNodeWithText("Avena").assertIsDisplayed()

        // Group headings separate the rows; row details do not repeat the group name,
        // so each group name appears exactly once (its heading).
        composeRule.onNodeWithText("Desayuno").assertIsDisplayed()
        composeRule.onNodeWithText("Frutas").assertIsDisplayed()
        composeRule.onNodeWithText("Cereales").assertIsDisplayed()
        composeRule.onAllNodesWithText("Frutas", substring = true).assertCountEquals(1)
        composeRule.onAllNodesWithText("Cereales", substring = true).assertCountEquals(1)
    }

    @Test
    fun remainderZeroAndDisabledSlotsAreHidden() {
        setPlanView(
            slots = listOf(
                slot(id = 1, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 2.0, kcal = 60.0),
                slot(id = 2, meal = "Desayuno", groupId = "CEREALES", groupName = "Cereales", portions = 0.0, kcal = 70.0),
                slot(id = 3, meal = "Desayuno", groupId = "VERDURAS", groupName = "Verduras", portions = 2.0, kcal = 30.0),
                slot(id = 4, meal = "Comida", groupId = "PROTEINAS", groupName = "Proteínas", portions = 2.0, kcal = 75.0),
            ),
            allocations = listOf(
                alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
                alloc(id = 2, slotId = 2, foodId = "avena", name = "Avena", portionAmount = 0.5, unit = "taza", portions = 1.0),
                alloc(id = 3, slotId = 3, foodId = "lechuga", name = "Lechuga", portionAmount = 1.0, unit = "taza", portions = 1.0),
            ),
            disabledTemplateGroups = setOf("Desayuno|VERDURAS"),
        )

        // The assigned food of the partially assigned slot is shown, its remainder is not.
        composeRule.onNodeWithText("Manzana").assertIsDisplayed()
        composeRule.onNodeWithText("Equivalente (sin alimento)").assertDoesNotExist()

        // Zero-portion and disabled groups contribute nothing and are omitted entirely.
        composeRule.onNodeWithText("Avena").assertDoesNotExist()
        composeRule.onNodeWithText("Cereales").assertDoesNotExist()
        composeRule.onNodeWithText("Lechuga").assertDoesNotExist()
        composeRule.onNodeWithText("Verduras").assertDoesNotExist()

        // A meal with no visible food rows has no card.
        composeRule.onNodeWithText("Comida").assertDoesNotExist()
    }

    @Test
    fun totalsMatchDayDetailIncludingHiddenRemainder() {
        val slots = listOf(
            slot(
                id = 1, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas",
                portions = 2.0, kcal = 100.0, protein = 10.0, lipids = 5.0, carbs = 20.0,
            ),
        )
        val allocations = listOf(
            alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
        )
        setPlanView(slots = slots, allocations = allocations)

        // Totals come from the same calcDay the day detail uses: 2 template portions,
        // even though only 1 assigned portion (100 kcal) is listed as a row.
        val expected = calcDay(1, slots, allocations)
        composeRule.onNodeWithText("Manzana").assertIsDisplayed()
        composeRule.onNodeWithText("100 kcal").assertIsDisplayed()
        composeRule.onNodeWithText("Total del día").assertIsDisplayed()
        composeRule.onAllNodesWithText(formatAmount(expected.totals.kcal)).assertCountEquals(2)
        composeRule.onAllNodesWithText(formatAmount(expected.totals.protein) + " g").assertCountEquals(2)
        composeRule.onAllNodesWithText(formatAmount(expected.totals.lipids) + " g").assertCountEquals(2)
        composeRule.onAllNodesWithText(formatAmount(expected.totals.carbs) + " g").assertCountEquals(2)
    }

    @Test
    fun foodRowsHaveNoClickAction() {
        setPlanView(
            slots = listOf(
                slot(id = 1, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 1.0, kcal = 60.0),
            ),
            allocations = listOf(
                alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
            ),
        )

        composeRule.onNodeWithText("Manzana").assertIsDisplayed()
        // Only the seven day-selector chips are clickable; no food row opens anything.
        composeRule.onAllNodes(hasClickAction()).assertCountEquals(7)
    }

    @Test
    fun mondayIsShownFirstAndSelectorSwitchesDays() {
        setPlanView(
            slots = listOf(
                slot(id = 1, dayIndex = 1, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 1.0, kcal = 60.0),
                slot(id = 2, dayIndex = 3, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 1.0, kcal = 60.0),
            ),
            allocations = listOf(
                alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
                alloc(id = 2, slotId = 2, foodId = "pera", name = "Pera", portionAmount = 1.0, unit = "pieza", portions = 1.0),
            ),
        )

        composeRule.onNodeWithTag("plan_view_day_1").assertIsSelected()
        composeRule.onNodeWithTag("plan_view_day_3").assertIsNotSelected()
        composeRule.onNodeWithText("Manzana").assertIsDisplayed()
        composeRule.onNodeWithText("Pera").assertDoesNotExist()

        composeRule.onNodeWithTag("plan_view_day_3").performClick()

        composeRule.onNodeWithTag("plan_view_day_3").assertIsSelected()
        composeRule.onNodeWithText("Pera").assertIsDisplayed()
        composeRule.onNodeWithText("Manzana").assertDoesNotExist()
    }

    @Test
    fun shortDayLabelsShownInsteadOfFullNames() {
        setPlanView(
            slots = listOf(
                slot(id = 1, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 1.0, kcal = 60.0),
            ),
            allocations = listOf(
                alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
            ),
        )

        // The selector uses the short labels from the shopping list, in Monday-to-Sunday order.
        listOf("L", "M", "Mi", "J", "V", "S", "D").forEachIndexed { index, short ->
            composeRule.onNodeWithTag("plan_view_day_${index + 1}").assertExists()
            composeRule.onNodeWithText(short).assertIsDisplayed()
        }
        // ... and shows none of the full day names.
        listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo").forEach { fullName ->
            composeRule.onNodeWithText(fullName).assertDoesNotExist()
        }
    }

    @Test
    fun emptyDayShowsMessageWithoutMealsOrTotals() {
        setPlanView(
            slots = listOf(
                slot(id = 1, dayIndex = 1, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 1.0, kcal = 60.0),
            ),
            allocations = listOf(
                alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
            ),
        )

        composeRule.onNodeWithTag("plan_view_day_2").performClick()

        composeRule.onNodeWithTag("plan_view_empty").assertIsDisplayed()
        composeRule.onNodeWithText("Este día no tiene alimentos seleccionados.").assertIsDisplayed()
        composeRule.onNodeWithText("Total del día").assertDoesNotExist()
        composeRule.onNodeWithText("Desayuno").assertDoesNotExist()
        composeRule.onNodeWithText("Equivalente (sin alimento)").assertDoesNotExist()

        // The selector remains usable from the empty state.
        composeRule.onNodeWithTag("plan_view_day_1").performClick()
        composeRule.onNodeWithText("Manzana").assertIsDisplayed()
    }

    @Test
    fun excludedDayChipIsDisabledAndShownDayUnchanged() {
        setPlanView(
            slots = listOf(
                slot(id = 1, dayIndex = 1, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 1.0, kcal = 60.0),
                slot(id = 2, dayIndex = 2, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 1.0, kcal = 60.0),
            ),
            allocations = listOf(
                alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
                alloc(id = 2, slotId = 2, foodId = "pera", name = "Pera", portionAmount = 1.0, unit = "pieza", portions = 1.0),
            ),
            includedDays = setOf(1, 3),
        )

        composeRule.onNodeWithTag("plan_view_day_1").assertIsEnabled()
        composeRule.onNodeWithTag("plan_view_day_1").assertIsSelected()
        composeRule.onNodeWithTag("plan_view_day_2").assertIsNotEnabled()
        composeRule.onNodeWithTag("plan_view_day_2").assertIsNotSelected()
        composeRule.onNodeWithText("Manzana").assertIsDisplayed()
        composeRule.onNodeWithText("Pera").assertDoesNotExist()
    }

    @Test
    fun excludedMondayDefaultsToTuesday() {
        setPlanView(
            slots = listOf(
                slot(id = 1, dayIndex = 1, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 1.0, kcal = 60.0),
                slot(id = 2, dayIndex = 2, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 1.0, kcal = 60.0),
            ),
            allocations = listOf(
                alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
                alloc(id = 2, slotId = 2, foodId = "pera", name = "Pera", portionAmount = 1.0, unit = "pieza", portions = 1.0),
            ),
            includedDays = setOf(2, 3),
        )

        composeRule.onNodeWithTag("plan_view_day_1").assertIsNotEnabled()
        composeRule.onNodeWithTag("plan_view_day_1").assertIsNotSelected()
        composeRule.onNodeWithTag("plan_view_day_2").assertIsSelected()
        composeRule.onNodeWithText("Pera").assertIsDisplayed()
        composeRule.onNodeWithText("Manzana").assertDoesNotExist()
    }

    @Test
    fun shownDayBecomingExcludedSwitchesToFirstIncluded() {
        val slots = listOf(
            slot(id = 1, dayIndex = 1, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 1.0, kcal = 60.0),
            slot(id = 2, dayIndex = 2, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 1.0, kcal = 60.0),
        )
        val allocations = listOf(
            alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
            alloc(id = 2, slotId = 2, foodId = "pera", name = "Pera", portionAmount = 1.0, unit = "pieza", portions = 1.0),
        )
        var includedDays by mutableStateOf(setOf(1, 2))
        composeRule.setContent {
            MaterialTheme {
                PlanViewScreen(
                    slots = slots,
                    allocations = allocations,
                    disabledTemplateGroups = emptySet(),
                    includedDays = includedDays,
                )
            }
        }

        composeRule.onNodeWithText("Manzana").assertIsDisplayed()

        includedDays = setOf(2)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("plan_view_day_2").assertIsSelected()
        composeRule.onNodeWithText("Pera").assertIsDisplayed()
        composeRule.onNodeWithText("Manzana").assertDoesNotExist()
    }

    @Test
    fun noIncludedDaysShowsMessageWithoutTotalsOrFoods() {
        setPlanView(
            slots = listOf(
                slot(id = 1, dayIndex = 1, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = 1.0, kcal = 60.0),
            ),
            allocations = listOf(
                alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana", portionAmount = 1.0, unit = "pieza", portions = 1.0),
            ),
            includedDays = emptySet(),
        )

        composeRule.onNodeWithTag("plan_view_no_included").assertIsDisplayed()
        composeRule.onNodeWithText("Ningún día está incluido en el plan.").assertIsDisplayed()
        composeRule.onNodeWithText("Total del día").assertDoesNotExist()
        composeRule.onNodeWithText("Desayuno").assertDoesNotExist()
        composeRule.onNodeWithText("Manzana").assertDoesNotExist()
        composeRule.onNodeWithText("Equivalente (sin alimento)").assertDoesNotExist()
        composeRule.onNodeWithTag("plan_view_day_1").assertIsNotEnabled()
        composeRule.onNodeWithTag("plan_view_day_7").assertIsNotEnabled()
    }

    private fun setPlanView(
        slots: List<SlotWithFood>,
        allocations: List<AllocationWithFood>,
        disabledTemplateGroups: Set<String> = emptySet(),
        includedDays: Set<Int> = (1..7).toSet(),
    ) {
        composeRule.setContent {
            MaterialTheme {
                PlanViewScreen(
                    slots = slots,
                    allocations = allocations,
                    disabledTemplateGroups = disabledTemplateGroups,
                    includedDays = includedDays,
                )
            }
        }
    }

    private fun slot(
        id: Int,
        dayIndex: Int = 1,
        meal: String = "Desayuno",
        groupId: String,
        groupName: String,
        portions: Double,
        kcal: Double = 0.0,
        protein: Double = 0.0,
        lipids: Double = 0.0,
        carbs: Double = 0.0,
    ) = SlotWithFood(
        id = id,
        dayIndex = dayIndex,
        meal = meal,
        groupId = groupId,
        groupName = groupName,
        groupKcal = kcal,
        groupProtein = protein,
        groupLipids = lipids,
        groupCarbs = carbs,
        foodItemId = null,
        foodName = null,
        portionAmount = null,
        unit = null,
        portions = portions,
    )

    private fun alloc(
        id: Long,
        slotId: Int,
        foodId: String,
        name: String,
        portionAmount: Double,
        unit: String,
        portions: Double,
    ) = AllocationWithFood(
        id = id,
        slotId = slotId,
        foodItemId = foodId,
        foodName = name,
        portionAmount = portionAmount,
        unit = unit,
        portions = portions,
        updatedAt = 0L,
    )
}
