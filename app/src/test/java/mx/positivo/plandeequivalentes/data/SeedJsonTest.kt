package mx.positivo.plandeequivalentes.data

import kotlinx.serialization.json.Json
import mx.positivo.plandeequivalentes.data.seed.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SeedJsonTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `bundled seed has expected shape`() {
        val file = File("src/main/assets/seed.json")
        val seed = json.decodeFromString(SeedData.serializer(), file.readText())

        assertEquals("smae-imss-mx-v1", seed.catalogVersion)
        assertEquals(9, seed.groups.size)
        assertTrue(seed.items.isNotEmpty())

        val groupIds = seed.groups.map { it.id }.toSet()
        assertEquals(setOf("FRUTAS","VERDURAS","CEREALES","PROTEINAS","LACTEOS","LEGUMINOSAS","ACEITES","ACEITES_Y_GRASA","AZUCARES"), groupIds)

        // AZUCARES base
        val az = seed.groups.first { it.id == "AZUCARES" }
        assertEquals(40.0, az.kcal, 0.001)
        assertEquals(0.0, az.protein, 0.001)
        assertEquals(0.0, az.lipids, 0.001)
        assertEquals(10.0, az.carbs, 0.001)

        // plan shape (Mon-Sun; Sat/Sun empty)
        assertEquals(315, seed.plan.size)
        assertEquals(7, seed.plan.map { it.dayIndex }.toSet().size)
        assertEquals(35, seed.plan.map { it.dayIndex to it.meal }.toSet().size)
        for (d in listOf(6, 7)) {
            val daySlots = seed.plan.filter { it.dayIndex == d }
            assertEquals(45, daySlots.size)
            assertTrue(daySlots.all { it.foodItemId == null && it.portions == 0.0 })
        }

        // known equivalent-only slot: Lunes Comida LEGUMINOSAS portions 2.0 no food
        val eqOnly = seed.plan.any { it.dayIndex == 1 && it.meal == "Comida" && it.groupId == "LEGUMINOSAS" && it.foodItemId == null && it.portions == 2.0 }
        assertTrue("expected equivalent-only slot", eqOnly)

        // every non-null foodItemId references an item
        val itemIds = seed.items.map { it.id }.toSet()
        seed.plan.filter { it.foodItemId != null }.forEach {
            assertTrue("missing item ${it.foodItemId}", it.foodItemId in itemIds)
        }
    }
}
