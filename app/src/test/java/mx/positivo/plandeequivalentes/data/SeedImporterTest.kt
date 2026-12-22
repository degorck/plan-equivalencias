package mx.positivo.plandeequivalentes.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mx.positivo.plandeequivalentes.data.db.AppDatabase
import mx.positivo.plandeequivalentes.data.db.ShoppingCheckEntity
import mx.positivo.plandeequivalentes.data.seed.SeedData
import mx.positivo.plandeequivalentes.data.seed.SeedGroup
import mx.positivo.plandeequivalentes.data.seed.SeedItem
import mx.positivo.plandeequivalentes.data.seed.SeedSlot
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
class SeedImporterTest {
    private lateinit var db: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var importer: SeedImporter

    private fun seed(version: String, kcal: Double = 25.0, itemName: String = "pepino") = SeedData(
        catalogVersion = version,
        groups = listOf(SeedGroup("VERDURAS", "Verduras", kcal, 2.0, 0.0, 4.0)),
        items = listOf(SeedItem("VERDURAS:pepino", "VERDURAS", itemName, 2.0, "taza", true)),
        plan = listOf(SeedSlot(1, 1, "Comida", "VERDURAS", "VERDURAS:pepino", 1.0)),
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        settings = SettingsRepository(context)
        importer = SeedImporter(context, db, settings)
    }

    @After
    fun tearDown() { db.close() }

    @Test
    fun firstSeedPopulatesCatalogAndPlan() = runBlocking {
        importer.seed(seed("v1"))
        assertEquals(1, db.catalogDao().groupCount())
        assertEquals(1, db.planDao().slotCount())
        assertEquals("v1", settings.getCatalogVersionOnce())
        val group = db.catalogDao().getGroups().single()
        assertEquals(25.0, group.kcal, 0.001)
    }

    @Test
    fun sameVersionIsNoOp() = runBlocking {
        importer.seed(seed("v1", kcal = 25.0))
        // mutate plan to ensure it's not rewritten
        db.planDao().insertSlots(listOf(mx.positivo.plandeequivalentes.data.db.MealSlotEntity(2, 2, "Cena", "VERDURAS", null, 3.0)))
        importer.seed(seed("v1", kcal = 99.0, itemName = "changed"))
        // plan rows preserved (no reseed) but missing weekend days 6/7 are backfilled idempotently
        val day2 = db.planDao().observeSlotsForDay(2).first()
        assertTrue(day2.any { it.id == 2 && it.portions == 3.0 })
        assertEquals(5, db.planDao().slotCountForDay(6)) // 5 meals * 1 group from this seed
        assertEquals(5, db.planDao().slotCountForDay(7))
        val sat = db.planDao().observeSlotsForDay(6).first()
        assertTrue(sat.all { it.foodItemId == null && it.portions == 0.0 })
        val group = db.catalogDao().getGroups().single()
        assertEquals(25.0, group.kcal, 0.001) // catalog not overwritten on same version
    }

    @Test
    fun newerVersionRefreshesCatalogButPreservesPlanSettingsChecks() = runBlocking {
        importer.seed(seed("v1", kcal = 25.0, itemName = "pepino"))
        // user state
        db.planDao().insertSlots(listOf(mx.positivo.plandeequivalentes.data.db.MealSlotEntity(2, 2, "Cena", "VERDURAS", null, 3.0)))
        settings.setPersonas(4)
        db.shoppingDao().upsertCheck(ShoppingCheckEntity("pepino|taza", true))

        importer.seed(seed("v2", kcal = 30.0, itemName = "pepino nuevo"))

        // catalog refreshed
        val group = db.catalogDao().getGroups().single()
        assertEquals(30.0, group.kcal, 0.001)
        assertEquals("v2", settings.getCatalogVersionOnce())
        val slots = db.planDao().observeSlotsForDay(2).first()
        assertTrue(slots.any { it.id == 2 && it.portions == 3.0 }) // plan preserved
        // settings/checks preserved
        assertEquals(4, settings.personas.first())
        val checks = db.shoppingDao().observeChecks().first()
        assertTrue(checks.single().checked)
    }

    @Test
    fun olderVersionIsNotApplied() = runBlocking {
        importer.seed(seed("v2", kcal = 25.0))
        importer.seed(seed("v1", kcal = 99.0))
        val group = db.catalogDao().getGroups().single()
        assertEquals(25.0, group.kcal, 0.001)
        assertEquals("v2", settings.getCatalogVersionOnce())
    }

    @Test
    fun existingFiveDayPlanGetsWeekendSlotsWithoutOverwriting() = runBlocking {
        // simulate an existing 5-day install (no day 6/7 rows)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db2 = androidx.room.Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val settings2 = SettingsRepository(context)
        val importer2 = SeedImporter(context, db2, settings2)
        val base = seed("v1")
        // seed only first 5 days worth (our base helper has day 1 only, so insert day 1-5 manually)
        val groups = base.groups.map { mx.positivo.plandeequivalentes.data.db.FoodGroupEntity(it.id, it.name, it.kcal, it.protein, it.lipids, it.carbs, "v1", 1L) }
        val items = base.items.map { mx.positivo.plandeequivalentes.data.db.FoodItemEntity(it.id, it.groupId, it.name, it.portionAmount, it.unit, it.active) }
        db2.seedDao().upsertGroups(groups)
        db2.seedDao().upsertItems(items)
        var id = 1
        val day1to5 = (1..5).flatMap { day ->
            listOf("Desayuno", "Almuerzo", "Comida", "Colación", "Cena").flatMap { meal ->
                groups.map { g ->
                    mx.positivo.plandeequivalentes.data.db.MealSlotEntity(
                        id = id++,
                        dayIndex = day, meal = meal, groupId = g.id,
                        foodItemId = if (day == 1 && meal == "Comida" && g.id == "VERDURAS") "VERDURAS:pepino" else null,
                        portions = if (day == 1 && meal == "Comida" && g.id == "VERDURAS") 2.0 else 0.0,
                    )
                }
            }
        }
        db2.planDao().insertSlots(day1to5)
        settings2.setPersonas(3)
        db2.shoppingDao().upsertCheck(ShoppingCheckEntity("pepino|taza", true))
        settings2.setCatalogVersion("v1")

        // new seed contains 7 days
        val meals = listOf("Desayuno", "Almuerzo", "Comida", "Colación", "Cena")
        val seed7 = base.copy(plan = base.plan + (6..7).flatMap { day ->
            meals.flatMapIndexed { mi, meal ->
                base.groups.mapIndexed { gi, g ->
                    mx.positivo.plandeequivalentes.data.seed.SeedSlot(
                        id = 1000 + day * 100 + mi * 10 + gi,
                        dayIndex = day, meal = meal, groupId = g.id, foodItemId = null, portions = 0.0
                    )
                }
            }
        })
        importer2.seed(seed7)

        // Sat/Sun added (5 meals * 1 group from this seed)
        val allSat = db2.planDao().observeSlotsForDay(6).first()
        assertEquals(5, allSat.size)
        assertTrue(allSat.all { it.foodItemId == null && it.portions == 0.0 })
        assertEquals(5, db2.planDao().observeSlotsForDay(7).first().size)
        // existing plan preserved
        val day1 = db2.planDao().observeSlotsForDay(1).first()
        val pep = day1.first { it.groupId == "VERDURAS" && it.meal == "Comida" }
        assertEquals(2.0, pep.portions, 0.001)
        // user state preserved
        assertEquals(3, settings2.personas.first())
        assertTrue(db2.shoppingDao().observeChecks().first().single().checked)
        db2.close()
    }
}
