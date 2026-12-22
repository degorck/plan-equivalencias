package mx.positivo.plandeequivalentes.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlanDatabaseTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertAndReadCatalogAndPlan() = runBlocking {
        val group = FoodGroupEntity(
            id = "VERDURAS",
            name = "Verduras",
            kcal = 25.0,
            protein = 2.0,
            lipids = 0.0,
            carbs = 4.0,
            sourceVersion = "smae-imss-mx-v1",
            updatedAt = 1L,
        )
        val item = FoodItemEntity(
            id = "VERDURAS:pepino con cáscara",
            groupId = "VERDURAS",
            name = "pepino con cáscara",
            portionAmount = 2.0,
            unit = "taza",
            active = true,
        )
        val slot = MealSlotEntity(
            id = 1,
            dayIndex = 1,
            meal = "Comida",
            groupId = "VERDURAS",
            foodItemId = item.id,
            portions = 1.0,
        )
        val eqOnly = MealSlotEntity(
            id = 2,
            dayIndex = 1,
            meal = "Comida",
            groupId = "VERDURAS",
            foodItemId = null,
            portions = 2.0,
        )

        db.catalogDao().upsertGroups(listOf(group))
        db.catalogDao().upsertItems(listOf(item))
        db.planDao().insertSlots(listOf(slot, eqOnly))
        db.shoppingDao().upsertCheck(ShoppingCheckEntity("pepino|taza", true))

        assertEquals(1, db.catalogDao().groupCount())
        assertEquals(2, db.planDao().slotCount())

        val groups = db.catalogDao().getGroups()
        assertEquals("Verduras", groups.single().name)
        assertEquals(25.0, groups.single().kcal, 0.001)

        val slots = db.planDao().observeSlotsForDay(1).first()
        assertEquals(2, slots.size)
        val named = slots.first { it.foodItemId != null }
        assertEquals("pepino con cáscara", named.foodName)
        assertEquals(2.0, named.portionAmount ?: 0.0, 0.001)
        assertEquals("taza", named.unit)

        val nullFood = slots.first { it.foodItemId == null }
        assertNull(nullFood.foodName)
        assertEquals(2.0, nullFood.portions, 0.001)

        val checks = db.shoppingDao().observeChecks().first()
        assertTrue(checks.single().checked)
        assertEquals("pepino|taza", checks.single().itemKey)
    }
}
