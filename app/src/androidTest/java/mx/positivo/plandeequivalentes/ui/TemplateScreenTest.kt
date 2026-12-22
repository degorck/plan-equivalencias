package mx.positivo.plandeequivalentes.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasImeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.input.ImeAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import mx.positivo.plandeequivalentes.data.db.SlotWithFood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TemplateScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tappingAnotherFieldCommitsWithoutEnter() {
        val changes = mutableListOf<Triple<String, String, Double>>()
        setTemplate(onPortionChange = { meal, group, value -> changes += Triple(meal, group, value) })

        val fields = composeRule.onAllNodes(hasSetTextAction())
        fields[0].performClick()
        fields[0].performTextReplacement("2")
        fields[1].performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(Triple("Desayuno", "FRUTAS", 2.0)), changes)
    }

    @Test
    fun imeDoneCommitsImmediately() {
        val changes = mutableListOf<Triple<String, String, Double>>()
        setTemplate(onPortionChange = { meal, group, value -> changes += Triple(meal, group, value) })

        val field = composeRule.onAllNodes(hasImeAction(ImeAction.Done))[0]
        field.performClick()
        field.performTextReplacement("4")
        field.performImeAction()
        composeRule.waitForIdle()

        assertEquals(listOf(Triple("Desayuno", "FRUTAS", 4.0)), changes)
    }

    @Test
    fun clearingFieldAndMovingFocusDoesNotCommit() {
        val changes = mutableListOf<Triple<String, String, Double>>()
        setTemplate(onPortionChange = { meal, group, value -> changes += Triple(meal, group, value) })

        val fields = composeRule.onAllNodes(hasSetTextAction())
        fields[0].performClick()
        fields[0].performTextReplacement("")
        fields[1].performClick()
        composeRule.waitForIdle()

        assertTrue(changes.isEmpty())
    }

    @Test
    fun disablingGroupClearsPendingEditAndReenablingStartsAtZero() {
        val changes = mutableListOf<Triple<String, String, Double>>()
        var disabled by mutableStateOf(false)
        var portions by mutableStateOf(1.0)

        composeRule.setContent {
            MaterialTheme {
                TemplateScreen(
                    slots = slotsFor(portions),
                    disabledTemplateGroups = if (disabled) setOf("Desayuno|FRUTAS") else emptySet(),
                    onBack = {},
                    onPortionChange = { meal, group, value -> changes += Triple(meal, group, value) },
                    onDisabledChange = { _, _, _ -> },
                )
            }
        }

        val fields = composeRule.onAllNodes(hasSetTextAction())
        fields[0].performClick()
        fields[0].performTextReplacement("2")
        composeRule.waitForIdle()

        // The group is turned off before the edit is committed.
        disabled = true
        portions = 0.0
        composeRule.waitForIdle()
        assertTrue(changes.none { it.third == 2.0 })

        // Re-enabling shows the stored zero, not the discarded edit.
        disabled = false
        composeRule.waitForIdle()
        assertEquals("0", composeRule.firstFieldEditableText())
        assertTrue(changes.none { it.third == 2.0 })
    }

    @Test
    fun leavingScreenFlushesFocusedEdit() {
        val changes = mutableListOf<Triple<String, String, Double>>()
        var visible by mutableStateOf(true)

        composeRule.setContent {
            MaterialTheme {
                if (visible) {
                    TemplateScreen(
                        slots = slotsFor(1.0),
                        disabledTemplateGroups = emptySet(),
                        onBack = {},
                        onPortionChange = { meal, group, value -> changes += Triple(meal, group, value) },
                        onDisabledChange = { _, _, _ -> },
                    )
                }
            }
        }

        val field = composeRule.onAllNodes(hasSetTextAction())[0]
        field.performClick()
        field.performTextReplacement("3")
        composeRule.waitForIdle()

        visible = false
        composeRule.waitForIdle()

        assertEquals(listOf(Triple("Desayuno", "FRUTAS", 3.0)), changes)
    }

    @Test
    fun summaryUpdatesBeforeCommitAndStaysAfterBlur() {
        val changes = mutableListOf<Triple<String, String, Double>>()
        var storedPortions by mutableStateOf(1.0)

        composeRule.setContent {
            MaterialTheme {
                TemplateScreen(
                    slots = listOf(
                        slot(id = 1, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = storedPortions, kcal = 100.0),
                        slot(id = 2, meal = "Desayuno", groupId = "VERDURAS", groupName = "Verduras", portions = storedPortions),
                    ),
                    disabledTemplateGroups = emptySet(),
                    onBack = {},
                    onPortionChange = { meal, group, value -> changes += Triple(meal, group, value) },
                    onDisabledChange = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("100").assertIsDisplayed()
        val fields = composeRule.onAllNodes(hasSetTextAction())
        fields[0].performClick()
        fields[0].performTextReplacement("2")
        composeRule.onNodeWithText("200").assertIsDisplayed()
        assertTrue(changes.isEmpty())

        fields[1].performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("200").assertIsDisplayed()
        assertEquals(listOf(Triple("Desayuno", "FRUTAS", 2.0)), changes)

        // Reopening with the stored value shows no uncommitted preview.
        storedPortions = 2.0
        composeRule.waitForIdle()
        composeRule.onNodeWithText("200").assertIsDisplayed()
        assertEquals("2", composeRule.firstFieldEditableText())
    }

    private fun ComposeTestRule.firstFieldEditableText(): String =
        onAllNodes(hasSetTextAction())[0]
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    private fun setTemplate(
        onPortionChange: (String, String, Double) -> Unit = { _, _, _ -> },
    ) {
        composeRule.setContent {
            MaterialTheme {
                TemplateScreen(
                    slots = slotsFor(1.0),
                    disabledTemplateGroups = emptySet(),
                    onBack = {},
                    onPortionChange = onPortionChange,
                    onDisabledChange = { _, _, _ -> },
                )
            }
        }
    }

    private fun slotsFor(portions: Double) = listOf(
        slot(id = 1, meal = "Desayuno", groupId = "FRUTAS", groupName = "Frutas", portions = portions),
        slot(id = 2, meal = "Desayuno", groupId = "VERDURAS", groupName = "Verduras", portions = portions),
    )

    private fun slot(
        id: Int,
        meal: String,
        groupId: String,
        groupName: String,
        portions: Double,
        kcal: Double = 0.0,
    ) = SlotWithFood(
        id = id,
        dayIndex = 1,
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
}
