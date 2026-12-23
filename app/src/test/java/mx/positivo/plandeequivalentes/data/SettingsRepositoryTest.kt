package mx.positivo.plandeequivalentes.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsRepositoryTest {
    @Test
    fun includedDaysDefaultAndPersist() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)

        // default: all 7 included
        assertEquals(setOf(1, 2, 3, 4, 5, 6, 7), repo.includedDays.first())

        repo.setDayIncluded(6, false)
        repo.setDayIncluded(7, false)
        assertEquals(setOf(1, 2, 3, 4, 5), repo.includedDays.first())

        repo.setDayIncluded(6, true)
        assertEquals(setOf(1, 2, 3, 4, 5, 6), repo.includedDays.first())
    }

    @Test
    fun disabledTemplateGroupsDefaultAndPersist() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)

        // default: nothing disabled (all meal + group rows enabled)
        assertEquals(emptySet<String>(), repo.disabledTemplateGroups.first())

        repo.setTemplateGroupDisabled("Desayuno", "FRUTAS", true)
        assertEquals(
            setOf(SettingsRepository.templateGroupKey("Desayuno", "FRUTAS")),
            repo.disabledTemplateGroups.first(),
        )

        repo.setTemplateGroupDisabled("Comida", "VERDURAS", true)
        assertEquals(
            setOf(
                SettingsRepository.templateGroupKey("Desayuno", "FRUTAS"),
                SettingsRepository.templateGroupKey("Comida", "VERDURAS"),
            ),
            repo.disabledTemplateGroups.first(),
        )

        repo.setTemplateGroupDisabled("Desayuno", "FRUTAS", false)
        assertEquals(
            setOf(SettingsRepository.templateGroupKey("Comida", "VERDURAS")),
            repo.disabledTemplateGroups.first(),
        )

        // cleanup so other tests sharing the DataStore start from the default
        repo.setTemplateGroupDisabled("Comida", "VERDURAS", false)
        assertEquals(emptySet<String>(), repo.disabledTemplateGroups.first())
    }

    @Test
    fun replacePlanSettingsReplacesBothTogether() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)

        repo.replacePlanSettings(
            includedDays = setOf(1, 3, 5),
            disabledTemplateGroups = setOf(SettingsRepository.templateGroupKey("Comida", "CEREALES")),
        )
        assertEquals(setOf(1, 3, 5), repo.includedDays.first())
        assertEquals(
            setOf(SettingsRepository.templateGroupKey("Comida", "CEREALES")),
            repo.disabledTemplateGroups.first(),
        )

        // An empty included-days set is a present key: it must read back empty,
        // not fall back to the all-days default.
        repo.replacePlanSettings(includedDays = emptySet(), disabledTemplateGroups = emptySet())
        assertEquals(emptySet<Int>(), repo.includedDays.first())
        assertEquals(emptySet<String>(), repo.disabledTemplateGroups.first())

        // cleanup so other tests sharing the DataStore start from the default
        repo.replacePlanSettings(SettingsRepository.DEFAULT_INCLUDED_DAYS, emptySet())
        assertEquals(SettingsRepository.DEFAULT_INCLUDED_DAYS, repo.includedDays.first())
        assertEquals(emptySet<String>(), repo.disabledTemplateGroups.first())
    }
}
