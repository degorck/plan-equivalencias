package mx.positivo.plandeequivalentes.ui

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mx.positivo.plandeequivalentes.data.PlanBackupRepository
import mx.positivo.plandeequivalentes.data.PlanRepository
import mx.positivo.plandeequivalentes.data.SeedImporter
import mx.positivo.plandeequivalentes.data.SettingsRepository
import mx.positivo.plandeequivalentes.data.backup.BackupErrorReason
import mx.positivo.plandeequivalentes.data.db.AppDatabase
import mx.positivo.plandeequivalentes.data.db.FoodGroupEntity
import mx.positivo.plandeequivalentes.data.db.FoodItemEntity
import mx.positivo.plandeequivalentes.data.db.MealSlotEntity
import mx.positivo.plandeequivalentes.data.db.SlotFoodAllocationEntity
import mx.positivo.plandeequivalentes.domain.MEAL_ORDER
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainViewModelBackupTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var backupRepo: PlanBackupRepository
    private lateinit var viewModel: MainViewModel

    private val groupIds = listOf("FRUTAS", "VERDURAS")

    private fun slotId(day: Int, mealIdx: Int, groupIdx: Int): Int =
        ((day - 1) * MEAL_ORDER.size + mealIdx) * groupIds.size + groupIdx + 1

    private fun fixturePortions(day: Int, mealIdx: Int, groupIdx: Int): Double = when {
        mealIdx == 2 && groupIdx == 1 -> 0.0
        mealIdx == 0 && groupIdx == 0 && day >= 6 -> 0.0
        mealIdx == 0 && groupIdx == 0 && day == 1 -> 2.0
        groupIdx == 0 -> 1.0
        else -> 0.5
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        settings = SettingsRepository(context)
        val seedImporter = SeedImporter(context, db, settings)
        backupRepo = PlanBackupRepository(context, db, settings, seedImporter, clock = { FIXED_NOW })
        viewModel = MainViewModel(PlanRepository(db), settings, seedImporter, backupRepo)
        runBlocking {
            db.catalogDao().upsertGroups(
                listOf(
                    FoodGroupEntity("FRUTAS", "Frutas", 60.0, 0.0, 0.0, 15.0, CATALOG_VERSION, 1L),
                    FoodGroupEntity("VERDURAS", "Verduras", 25.0, 2.0, 0.0, 4.0, CATALOG_VERSION, 1L),
                ),
            )
            db.catalogDao().upsertItems(
                listOf(
                    FoodItemEntity("FRUTAS:manzana", "FRUTAS", "Manzana", 1.0, "pieza", true),
                    FoodItemEntity("FRUTAS:fresa", "FRUTAS", "Fresa", 0.5, "taza", true),
                    FoodItemEntity("VERDURAS:pepino", "VERDURAS", "Pepino", 1.0, "pieza", true),
                ),
            )
            val slots = (1..7).flatMap { day ->
                MEAL_ORDER.indices.flatMap { mealIdx ->
                    groupIds.indices.map { groupIdx ->
                        MealSlotEntity(
                            id = slotId(day, mealIdx, groupIdx),
                            dayIndex = day,
                            meal = MEAL_ORDER[mealIdx],
                            groupId = groupIds[groupIdx],
                            foodItemId = null,
                            portions = fixturePortions(day, mealIdx, groupIdx),
                        )
                    }
                }
            }
            db.planDao().insertSlots(slots)
            db.planDao().insertAllocations(
                listOf(
                    SlotFoodAllocationEntity(slotId = slotId(1, 0, 0), foodItemId = "FRUTAS:manzana", portions = 1.0, updatedAt = 100L),
                    SlotFoodAllocationEntity(slotId = slotId(1, 0, 0), foodItemId = "FRUTAS:fresa", portions = 1.0, updatedAt = 200L),
                ),
            )
            settings.replacePlanSettings(
                includedDays = setOf(1, 2, 3, 4, 5),
                disabledTemplateGroups = setOf(SettingsRepository.templateGroupKey("Comida", "VERDURAS")),
            )
            settings.setPersonas(5)
            settings.setCatalogVersion(CATALOG_VERSION)
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            settings.replacePlanSettings(SettingsRepository.DEFAULT_INCLUDED_DAYS, emptySet())
            settings.setPersonas(2)
        }
        db.close()
        Dispatchers.resetMain()
    }

    private fun awaitBackupIdle() {
        val deadline = System.currentTimeMillis() + 15_000
        while (viewModel.backupBusy.value && System.currentTimeMillis() < deadline) {
            Thread.sleep(10)
        }
        assertFalse("backup operation did not finish", viewModel.backupBusy.value)
    }

    private fun registerStream(uri: Uri, content: String) {
        Shadows.shadowOf(context.contentResolver)
            .registerInputStream(uri, ByteArrayInputStream(content.toByteArray(Charsets.UTF_8)))
    }

    @Test
    fun preparingInvalidFileSurfacesFailureWithoutPendingRestore() {
        val uri = Uri.parse("content://test/nope.json")
        registerStream(uri, "{ not a backup")

        viewModel.prepareRestore(uri)
        awaitBackupIdle()

        assertNull(viewModel.pendingRestore.value)
        assertEquals(BackupMessage.Failed(BackupErrorReason.MALFORMED), viewModel.backupMessage.value)

        viewModel.clearBackupMessage()
        assertNull(viewModel.backupMessage.value)
    }

    @Test
    fun preparingValidFileSurfacesPreviewWithoutChangingDataUntilConfirmed() = runBlocking {
        val original = backupRepo.buildBackup()
        val uri = Uri.parse("content://test/valid.json")
        registerStream(uri, backupRepo.buildBackupJson())

        viewModel.prepareRestore(uri)
        awaitBackupIdle()

        assertEquals(FIXED_NOW, viewModel.pendingRestore.value?.exportedAt)
        assertNull(viewModel.backupMessage.value)
        // Preparing alone must not change stored data.
        assertEquals(original, backupRepo.buildBackup())

        // Mutate after preparing: confirming must apply the prepared backup.
        db.planDao().updatePortionsForMealGroup("Desayuno", "FRUTAS", 9.0)
        settings.replacePlanSettings(includedDays = setOf(1), disabledTemplateGroups = emptySet())

        viewModel.confirmRestore()
        awaitBackupIdle()

        assertEquals(BackupMessage.Restored, viewModel.backupMessage.value)
        assertNull(viewModel.pendingRestore.value)
        assertEquals(original, backupRepo.buildBackup())
        assertEquals(5, settings.personas.first())
        assertTrue(true)
    }

    @Test
    fun cancellingPendingRestoreLeavesDataUnchanged() = runBlocking {
        val original = backupRepo.buildBackup()
        val uri = Uri.parse("content://test/cancel.json")
        registerStream(uri, backupRepo.buildBackupJson())

        viewModel.prepareRestore(uri)
        awaitBackupIdle()
        assertEquals(FIXED_NOW, viewModel.pendingRestore.value?.exportedAt)

        viewModel.cancelRestore()

        assertNull(viewModel.pendingRestore.value)
        assertEquals(original, backupRepo.buildBackup())
    }

    private companion object {
        const val FIXED_NOW = 1_790_000_000_000L
        const val CATALOG_VERSION = "smae-imss-mx-v1"
    }
}
