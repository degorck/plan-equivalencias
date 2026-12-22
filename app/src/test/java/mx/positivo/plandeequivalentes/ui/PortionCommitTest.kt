package mx.positivo.plandeequivalentes.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PortionCommitTest {

    @Test
    fun changedValidValueCommits() {
        assertEquals(PortionCommit(2.0, "2"), resolvePortionCommit("2", 1.0, disabled = false))
    }

    @Test
    fun unchangedValueDoesNotCommit() {
        assertNull(resolvePortionCommit("2", 2.0, disabled = false))
    }

    @Test
    fun commaIsNormalizedToDot() {
        assertEquals(PortionCommit(1.5, "1.5"), resolvePortionCommit("1,5", 0.0, disabled = false))
    }

    @Test
    fun emptyTextDoesNotCommit() {
        assertNull(resolvePortionCommit("", 0.0, disabled = false))
    }

    @Test
    fun malformedTextDoesNotCommit() {
        assertNull(resolvePortionCommit("abc", 0.0, disabled = false))
        assertNull(resolvePortionCommit("1..2", 0.0, disabled = false))
    }

    @Test
    fun negativeValueDoesNotCommit() {
        assertNull(resolvePortionCommit("-1", 0.0, disabled = false))
    }

    @Test
    fun nonFiniteValueDoesNotCommit() {
        assertNull(resolvePortionCommit("NaN", 0.0, disabled = false))
        assertNull(resolvePortionCommit("Infinity", 0.0, disabled = false))
    }

    @Test
    fun disabledRowDoesNotCommit() {
        assertNull(resolvePortionCommit("2", 1.0, disabled = true))
    }
}
