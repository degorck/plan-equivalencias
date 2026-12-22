package mx.positivo.plandeequivalentes.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DayScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun summaryShowsEmptyState() {
        composeRule.setContent {
            MaterialTheme { SelectedFoodsSummary(emptyList(), onDeselectFood = {}) }
        }
        composeRule.onNodeWithText("Sin alimentos seleccionados").assertIsDisplayed()
    }

    @Test
    fun summaryShowsSingularState() {
        composeRule.setContent {
            MaterialTheme {
                SelectedFoodsSummary(listOf("manzana" to "Manzana"), onDeselectFood = {})
            }
        }
        composeRule.onNodeWithText("1 alimento seleccionado").assertIsDisplayed()
    }

    @Test
    fun summaryShowsPluralState() {
        composeRule.setContent {
            MaterialTheme {
                SelectedFoodsSummary(
                    listOf("manzana" to "Manzana", "fresas" to "Fresas"),
                    onDeselectFood = {},
                )
            }
        }
        composeRule.onNodeWithText("2 alimentos seleccionados").assertIsDisplayed()
    }

    @Test
    fun clickingPillDeselectsOnlyThatFood() {
        var deselectedId: String? = null
        composeRule.setContent {
            MaterialTheme {
                SelectedFoodsSummary(
                    listOf("manzana" to "Manzana", "fresas" to "Fresas"),
                    onDeselectFood = { deselectedId = it },
                )
            }
        }
        composeRule.onNodeWithContentDescription("Quitar Manzana")
            .assertIsDisplayed()
            .assertHasClickAction()
            .performClick()
        assertEquals("manzana", deselectedId)
    }
}
