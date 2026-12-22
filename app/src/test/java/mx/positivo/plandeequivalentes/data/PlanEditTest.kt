package mx.positivo.plandeequivalentes.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mx.positivo.plandeequivalentes.data.db.AppDatabase
import mx.positivo.plandeequivalentes.data.db.FoodGroupEntity
import mx.positivo.plandeequivalentes.data.db.FoodItemEntity
import mx.positivo.plandeequivalentes.data.db.MealSlotEntity
import mx.positivo.plandeequivalentes.data.db.SlotFoodAllocationEntity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlanEditTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: PlanRepository

    // Fixture slot ids: day * 10 + 1 = Desayuno/FRUTAS, +2 = Desayuno/VERDURAS, +3 = Comida/VERDURAS.
    private fun frutaSlotId(day: Int) = day * 10 + 1

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        repo = PlanRepository(db)
        runBlocking {
            db.catalogDao().upsertGroups(
                listOf(
                    FoodGroupEntity("VERDURAS", "Verduras", 25.0, 2.0, 0.0, 4.0, "v1", 1L),
                    FoodGroupEntity("FRUTAS", "Frutas", 60.0, 0.0, 0.0, 15.0, "v1", 1L),
                )
            )
            db.catalogDao().upsertItems(
                listOf(
                    FoodItemEntity("VERDURAS:pepino", "VERDURAS", "Pepino", 1.0, "pieza", true),
                    FoodItemEntity("VERDURAS:jicama", "VERDURAS", "Jícama", 0.5, "taza", true),
                    FoodItemEntity("FRUTAS:manzana", "FRUTAS", "Manzana", 1.0, "pieza", true),
                    FoodItemEntity("FRUTAS:fresa", "FRUTAS", "Fresa", 0.5, "taza", true),
                )
            )
            val slots = (1..7).flatMap { day ->
                listOf(
                    MealSlotEntity(day * 10 + 1, day, "Desayuno", "FRUTAS", null, if (day == 1) 1.0 else 0.0),
                    MealSlotEntity(day * 10 + 2, day, "Desayuno", "VERDURAS", null, 2.0),
                    MealSlotEntity(day * 10 + 3, day, "Comida", "VERDURAS", null, 0.5),
                )
            }
            db.planDao().insertSlots(slots)
        }
    }

    @After
    fun tearDown() { db.close() }

    @Test
    fun setSlotAllocationsSplitsReplacesAndClears() = runBlocking {
        repo.setTemplatePortions(meal = "Desayuno", groupId = "FRUTAS", portions = 2.0)
        repo.setSlotAllocations(
            dayIndex = 1, meal = "Desayuno", groupId = "FRUTAS",
            assignments = listOf("FRUTAS:manzana" to 1.0, "FRUTAS:fresa" to 1.0),
        )
        val split = db.planDao().getAllocationsWithFoodForSlot(frutaSlotId(1))
            .associate { it.foodItemId to it.portions }
        assertEquals(mapOf("FRUTAS:manzana" to 1.0, "FRUTAS:fresa" to 1.0), split)
        // slot template total unchanged; other days untouched
        assertEquals(2.0, db.planDao().getSlot(1, "Desayuno", "FRUTAS")!!.portions, 0.001)
        assertTrue(db.planDao().getAllocationsWithFoodForSlot(frutaSlotId(2)).isEmpty())

        // saving replaces previous assignments for that slot
        repo.setSlotAllocations(
            dayIndex = 1, meal = "Desayuno", groupId = "FRUTAS",
            assignments = listOf("FRUTAS:manzana" to 2.0),
        )
        assertEquals(
            mapOf("FRUTAS:manzana" to 2.0),
            db.planDao().getAllocationsWithFoodForSlot(frutaSlotId(1)).associate { it.foodItemId to it.portions },
        )

        // all-zero clears to fully equivalent
        repo.setSlotAllocations(
            dayIndex = 1, meal = "Desayuno", groupId = "FRUTAS",
            assignments = listOf("FRUTAS:manzana" to 0.0),
        )
        assertTrue(db.planDao().getAllocationsWithFoodForSlot(frutaSlotId(1)).isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun setSlotAllocationsRejectsSumOverTemplateCap() = runBlocking {
        repo.setTemplatePortions(meal = "Desayuno", groupId = "FRUTAS", portions = 2.0)
        repo.setSlotAllocations(
            dayIndex = 1, meal = "Desayuno", groupId = "FRUTAS",
            assignments = listOf("FRUTAS:manzana" to 2.0, "FRUTAS:fresa" to 1.0),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun setSlotAllocationsRejectsWrongGroupFood() = runBlocking {
        repo.setSlotAllocations(
            dayIndex = 1, meal = "Desayuno", groupId = "VERDURAS",
            assignments = listOf("FRUTAS:manzana" to 1.0),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun setSlotAllocationsRejectsNegativeAmount() = runBlocking {
        repo.setSlotAllocations(
            dayIndex = 1, meal = "Desayuno", groupId = "FRUTAS",
            assignments = listOf("FRUTAS:manzana" to -1.0),
        )
    }

    @Test
    fun templateLoweringTrimsNewestAllocationsFirst() = runBlocking {
        repo.setTemplatePortions(meal = "Desayuno", groupId = "FRUTAS", portions = 2.0)
        // older manzana (updatedAt=100), newer fresa (updatedAt=200), on days 1 and 2
        db.planDao().insertAllocations(
            listOf(
                SlotFoodAllocationEntity(slotId = frutaSlotId(1), foodItemId = "FRUTAS:manzana", portions = 1.0, updatedAt = 100),
                SlotFoodAllocationEntity(slotId = frutaSlotId(1), foodItemId = "FRUTAS:fresa", portions = 1.0, updatedAt = 200),
                SlotFoodAllocationEntity(slotId = frutaSlotId(2), foodItemId = "FRUTAS:manzana", portions = 1.0, updatedAt = 100),
                SlotFoodAllocationEntity(slotId = frutaSlotId(2), foodItemId = "FRUTAS:fresa", portions = 1.0, updatedAt = 200),
            )
        )
        // lower 2 -> 1: newest (fresa) is removed on every affected day, manzana kept
        repo.setTemplatePortions(meal = "Desayuno", groupId = "FRUTAS", portions = 1.0)
        for (day in listOf(1, 2)) {
            val allocs = db.planDao().getAllocationsWithFoodForSlot(frutaSlotId(day))
                .associate { it.foodItemId to it.portions }
            assertEquals("day $day", mapOf("FRUTAS:manzana" to 1.0), allocs)
        }
        assertEquals(1.0, db.planDao().getSlot(1, "Desayuno", "FRUTAS")!!.portions, 0.001)

        // partial trim: fresa newer again, lower 1.5 -> fresa reduced to 0.5, manzana kept whole
        db.planDao().insertAllocations(
            listOf(SlotFoodAllocationEntity(slotId = frutaSlotId(1), foodItemId = "FRUTAS:fresa", portions = 1.0, updatedAt = 300))
        )
        repo.setTemplatePortions(meal = "Desayuno", groupId = "FRUTAS", portions = 1.5)
        val partial = db.planDao().getAllocationsWithFoodForSlot(frutaSlotId(1))
            .associate { it.foodItemId to it.portions }
        assertEquals(mapOf("FRUTAS:manzana" to 1.0, "FRUTAS:fresa" to 0.5), partial)
    }

    @Test
    fun disablePathPreservesAllocationsWithoutTrimming() = runBlocking {
        repo.setTemplatePortions(meal = "Desayuno", groupId = "FRUTAS", portions = 2.0)
        repo.setSlotAllocations(
            dayIndex = 1, meal = "Desayuno", groupId = "FRUTAS",
            assignments = listOf("FRUTAS:manzana" to 1.0, "FRUTAS:fresa" to 1.0),
        )
        // the disable path (trimAllocations = false) zeroes slot portions but keeps amounts
        repo.setTemplatePortions(meal = "Desayuno", groupId = "FRUTAS", portions = 0.0, trimAllocations = false)
        assertEquals(0.0, db.planDao().getSlot(1, "Desayuno", "FRUTAS")!!.portions, 0.001)
        assertEquals(
            mapOf("FRUTAS:manzana" to 1.0, "FRUTAS:fresa" to 1.0),
            db.planDao().getAllocationsWithFoodForSlot(frutaSlotId(1)).associate { it.foodItemId to it.portions },
        )
        // setting portions again while enabled trims newest-first to fit (same batch: later id = fresa)
        repo.setTemplatePortions(meal = "Desayuno", groupId = "FRUTAS", portions = 1.0)
        assertEquals(
            mapOf("FRUTAS:manzana" to 1.0),
            db.planDao().getAllocationsWithFoodForSlot(frutaSlotId(1)).associate { it.foodItemId to it.portions },
        )
    }

    @Test
    fun listItemsByGroupFiltersByGroup() = runBlocking {
        val verduras = repo.getItemsByGroup("VERDURAS")
        assertEquals(listOf("Jícama", "Pepino"), verduras.map { it.name })
        val frutas = repo.getItemsByGroup("FRUTAS")
        assertEquals(listOf("Fresa", "Manzana"), frutas.map { it.name })
    }

    @Test(expected = IllegalArgumentException::class)
    fun templatePortionsRejectNegative() = runBlocking {
        repo.setTemplatePortions(meal = "Desayuno", groupId = "VERDURAS", portions = -1.0)
    }
}
