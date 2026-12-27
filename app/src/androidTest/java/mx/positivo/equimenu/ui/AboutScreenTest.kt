package mx.positivo.equimenu.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class AboutScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersBothActionsAndFixedFolderExplanation() {
        composeRule.setContent {
            MaterialTheme { AboutScreen() }
        }

        composeRule.onNodeWithText("Exportar copia").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText("Restaurar copia").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText("EquiMenu").assertIsDisplayed()
        composeRule.onNodeWithText("Descargas/EquiMenu", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Plan de Equivalentes").assertDoesNotExist()
        composeRule.onNodeWithText("PlanDeEquivalentes", substring = true).assertDoesNotExist()
    }

    @Test
    fun busyDisablesBothActions() {
        composeRule.setContent {
            MaterialTheme { AboutScreen(backupBusy = true) }
        }

        composeRule.onNodeWithText("Exportar copia").assertIsNotEnabled()
        composeRule.onNodeWithText("Restaurar copia").assertIsNotEnabled()
    }

    @Test
    fun pendingRestoreShowsConfirmationWithBackupDateAndConfirmInvokesCallback() {
        var confirmed = false
        var cancelled = false
        composeRule.setContent {
            MaterialTheme {
                AboutScreen(
                    pendingRestore = PendingRestorePreview(PENDING_EXPORTED_AT),
                    onConfirmRestore = { confirmed = true },
                    onCancelRestore = { cancelled = true },
                )
            }
        }

        val expectedDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            .format(Date(PENDING_EXPORTED_AT))
        composeRule.onNodeWithText("¿Restaurar copia?").assertIsDisplayed()
        composeRule.onNodeWithText(expectedDate, substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Restaurar").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertTrue(confirmed)
        assertFalse(cancelled)
    }

    @Test
    fun cancellingConfirmationDoesNotConfirm() {
        // AboutScreen is stateless: nothing is applied unless confirm is
        // invoked, so cancelling must leave the stored plan untouched
        // (MainViewModelBackupTest verifies the data side of cancel).
        var confirmed = false
        var cancelled = false
        composeRule.setContent {
            MaterialTheme {
                AboutScreen(
                    pendingRestore = PendingRestorePreview(PENDING_EXPORTED_AT),
                    onConfirmRestore = { confirmed = true },
                    onCancelRestore = { cancelled = true },
                )
            }
        }

        composeRule.onNodeWithText("Cancelar").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertTrue(cancelled)
        assertFalse(confirmed)
    }

    private companion object {
        const val PENDING_EXPORTED_AT = 1_790_000_000_000L
    }
}
