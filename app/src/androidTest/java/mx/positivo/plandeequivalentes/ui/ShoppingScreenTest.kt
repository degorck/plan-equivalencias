package mx.positivo.plandeequivalentes.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import mx.positivo.plandeequivalentes.data.db.AllocationWithFood
import mx.positivo.plandeequivalentes.data.db.SlotWithFood
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShoppingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun excludedDayChipIsDisabledNotSelectedAndDoesNotContribute() {
        setShopping(
            slots = listOf(
                slot(id = 1, dayIndex = 1),
                slot(id = 2, dayIndex = 2),
            ),
            allocations = listOf(
                alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana"),
                alloc(id = 2, slotId = 2, foodId = "pera", name = "Pera"),
            ),
            includedDays = setOf(1),
        )

        // The included day is selected by default and enabled; the excluded day's chip is
        // disabled (dimmed) and not selected.
        composeRule.onNodeWithTag("shopping_day_1").assertIsEnabled().assertIsSelected()
        composeRule.onNodeWithTag("shopping_day_2").assertIsNotEnabled().assertIsNotSelected()

        // Only the included day contributes to the aggregated list.
        composeRule.onNodeWithText("Manzana").assertIsDisplayed()
        composeRule.onNodeWithText("Pera").assertDoesNotExist()
    }

    @Test
    fun includedDayCanStillBeToggled() {
        setShopping(
            slots = listOf(
                slot(id = 1, dayIndex = 1),
            ),
            allocations = listOf(
                alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana"),
            ),
            includedDays = setOf(1),
        )

        composeRule.onNodeWithText("Manzana").assertIsDisplayed()

        composeRule.onNodeWithTag("shopping_day_1").performClick()
        composeRule.onNodeWithTag("shopping_day_1").assertIsNotSelected()
        composeRule.onNodeWithText("Manzana").assertDoesNotExist()

        composeRule.onNodeWithTag("shopping_day_1").performClick()
        composeRule.onNodeWithTag("shopping_day_1").assertIsSelected()
        composeRule.onNodeWithText("Manzana").assertIsDisplayed()
    }

    @Test
    fun selectedDayBecomingExcludedStopsContributing() {
        val slots = listOf(
            slot(id = 1, dayIndex = 1),
            slot(id = 2, dayIndex = 2),
        )
        val allocations = listOf(
            alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana"),
            alloc(id = 2, slotId = 2, foodId = "pera", name = "Pera"),
        )
        var includedDays by mutableStateOf((1..7).toSet())
        composeRule.setContent {
            MaterialTheme {
                ShoppingScreen(
                    slots = slots,
                    allocations = allocations,
                    disabledTemplateGroups = emptySet(),
                    personas = 1,
                    includedDays = includedDays,
                    checks = emptyMap(),
                    onPersonasChange = {},
                    onToggle = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("shopping_day_2").assertIsEnabled().assertIsSelected()
        composeRule.onNodeWithText("Pera").assertIsDisplayed()

        includedDays = setOf(1)
        composeRule.waitForIdle()

        // The stored selection still contains day 2, but it no longer contributes and its
        // chip is blocked and shown as not selected.
        composeRule.onNodeWithTag("shopping_day_2").assertIsNotEnabled().assertIsNotSelected()
        composeRule.onNodeWithText("Pera").assertDoesNotExist()
        composeRule.onNodeWithText("Manzana").assertIsDisplayed()
    }

    @Test
    fun noIncludedDaysBlocksEveryChipAndShowsNoItems() {
        setShopping(
            slots = listOf(
                slot(id = 1, dayIndex = 1),
            ),
            allocations = listOf(
                alloc(id = 1, slotId = 1, foodId = "manzana", name = "Manzana"),
            ),
            includedDays = emptySet(),
        )

        for (day in 1..7) {
            composeRule.onNodeWithTag("shopping_day_$day").assertIsNotEnabled().assertIsNotSelected()
        }
        composeRule.onNodeWithText("Manzana").assertDoesNotExist()
    }

    private fun setShopping(
        slots: List<SlotWithFood>,
        allocations: List<AllocationWithFood>,
        includedDays: Set<Int> = (1..7).toSet(),
    ) {
        composeRule.setContent {
            MaterialTheme {
                ShoppingScreen(
                    slots = slots,
                    allocations = allocations,
                    disabledTemplateGroups = emptySet(),
                    personas = 1,
                    includedDays = includedDays,
                    checks = emptyMap(),
                    onPersonasChange = {},
                    onToggle = { _, _ -> },
                )
            }
        }
    }

    private fun slot(
        id: Int,
        dayIndex: Int = 1,
        meal: String = "Desayuno",
        groupId: String = "FRUTAS",
        groupName: String = "Frutas",
        portions: Double = 1.0,
        kcal: Double = 60.0,
    ) = SlotWithFood(
        id = id,
        dayIndex = dayIndex,
        meal = meal,
        groupId = groupId,
        groupName = groupName,
        groupKcal = kcal,
        groupProtein = 0.0,
        groupLipids = 0.0,
        groupCarbs = 0.0,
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
        portionAmount: Double = 1.0,
        unit: String = "pieza",
        portions: Double = 1.0,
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
