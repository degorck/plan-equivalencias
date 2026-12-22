package mx.positivo.plandeequivalentes.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.serialization.json.Json
import mx.positivo.plandeequivalentes.data.db.AppDatabase
import mx.positivo.plandeequivalentes.data.db.FoodGroupEntity
import mx.positivo.plandeequivalentes.data.db.FoodItemEntity
import mx.positivo.plandeequivalentes.data.db.MealSlotEntity
import mx.positivo.plandeequivalentes.data.db.SlotFoodAllocationEntity
import mx.positivo.plandeequivalentes.data.seed.SeedData

class SeedImporter(
    private val context: Context,
    private val db: AppDatabase,
    private val settings: SettingsRepository,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    suspend fun seedIfNeeded(assetName: String = "seed.json") {
        seed(readSeed(assetName))
    }

    suspend fun seed(seed: SeedData) {
        val storedVersion = settings.getCatalogVersionOnce()
        val hasPlan = db.planDao().slotCount() > 0
        val hasCatalog = db.catalogDao().groupCount() > 0

        val shouldSeedCatalog = !hasCatalog || storedVersion == null || isNewer(seed.catalogVersion, storedVersion)
        val shouldSeedPlan = !hasPlan
        val missingWeekendDays = if (hasPlan) WEEKEND_DAYS.filter { db.planDao().slotCountForDay(it) == 0 } else emptyList()

        if (!shouldSeedCatalog && !shouldSeedPlan && missingWeekendDays.isEmpty()) return

        db.withTransaction {
            if (shouldSeedCatalog) {
                val now = System.currentTimeMillis()
                db.seedDao().upsertGroups(seed.groups.map {
                    FoodGroupEntity(it.id, it.name, it.kcal, it.protein, it.lipids, it.carbs, seed.catalogVersion, now)
                })
                db.seedDao().upsertItems(seed.items.map {
                    FoodItemEntity(it.id, it.groupId, it.name, it.portionAmount, it.unit, it.active)
                })
            }
            if (shouldSeedPlan) {
                db.planDao().insertSlots(seed.plan.map {
                    MealSlotEntity(it.id, it.dayIndex, it.meal, it.groupId, it.foodItemId, it.portions)
                })
                val allocations = seed.plan.filter { it.foodItemId != null }.map {
                    SlotFoodAllocationEntity(
                        slotId = it.id,
                        foodItemId = it.foodItemId!!,
                        portions = it.portions,
                        updatedAt = 0,
                    )
                }
                if (allocations.isNotEmpty()) db.planDao().insertAllocations(allocations)
            } else if (missingWeekendDays.isNotEmpty()) {
                val weekendSlots = buildWeekendSlots(seed, missingWeekendDays)
                if (weekendSlots.isNotEmpty()) {
                    db.planDao().insertSlots(weekendSlots)
                    val allocations = weekendSlots.filter { it.foodItemId != null }.map {
                        SlotFoodAllocationEntity(
                            slotId = it.id,
                            foodItemId = it.foodItemId!!,
                            portions = it.portions,
                            updatedAt = 0,
                        )
                    }
                    if (allocations.isNotEmpty()) db.planDao().insertAllocations(allocations)
                }
            }
        }
        if (shouldSeedCatalog) {
            settings.setCatalogVersion(seed.catalogVersion)
        }
    }

    private suspend fun buildWeekendSlots(seed: SeedData, missingDays: List<Int>): List<MealSlotEntity> {
        val fromSeed = seed.plan.filter { it.dayIndex in missingDays }
        if (fromSeed.isNotEmpty()) {
            return fromSeed.map { MealSlotEntity(it.id, it.dayIndex, it.meal, it.groupId, it.foodItemId, it.portions) }
        }
        // fallback: generate empty grid (keeps ids above any existing slot)
        val maxId = (db.planDao().maxSlotId() ?: 0).coerceAtLeast(seed.plan.maxOfOrNull { it.id } ?: 0)
        var nextId = maxId + 1
        val groupIds = seed.groups.map { it.id }.ifEmpty { listOf("FRUTAS","VERDURAS","CEREALES","PROTEINAS","LACTEOS","LEGUMINOSAS","ACEITES","ACEITES_Y_GRASA","AZUCARES") }
        val meals = listOf("Desayuno", "Almuerzo", "Comida", "Colación", "Cena")
        val result = mutableListOf<MealSlotEntity>()
        for (day in missingDays) {
            for (meal in meals) {
                for (groupId in groupIds) {
                    result += MealSlotEntity(nextId++, day, meal, groupId, null, 0.0)
                }
            }
        }
        return result
    }

    private fun readSeed(assetName: String): SeedData {
        context.assets.open(assetName).use { input ->
            val text = input.bufferedReader().readText()
            return json.decodeFromString(SeedData.serializer(), text)
        }
    }

    companion object {
        val WEEKEND_DAYS = listOf(6, 7)
        fun isNewer(candidate: String, current: String?): Boolean {
            if (current == null) return true
            return candidate != current && candidate > current
        }
    }
}
