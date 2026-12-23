package mx.positivo.plandeequivalentes.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class SlotWithFood(
    val id: Int,
    val dayIndex: Int,
    val meal: String,
    val groupId: String,
    val groupName: String,
    val groupKcal: Double,
    val groupProtein: Double,
    val groupLipids: Double,
    val groupCarbs: Double,
    val foodItemId: String?,
    val foodName: String?,
    val portionAmount: Double?,
    val unit: String?,
    val portions: Double,
)

data class AllocationWithFood(
    val id: Long,
    val slotId: Int,
    val foodItemId: String,
    val foodName: String,
    val portionAmount: Double,
    val unit: String,
    val portions: Double,
    val updatedAt: Long,
)

@Dao
interface CatalogDao {
    @Upsert suspend fun upsertGroups(groups: List<FoodGroupEntity>)
    @Upsert suspend fun upsertItems(items: List<FoodItemEntity>)
    @Query("SELECT COUNT(*) FROM food_group") suspend fun groupCount(): Int
    @Query("SELECT * FROM food_group ORDER BY name") fun observeGroups(): Flow<List<FoodGroupEntity>>
    @Query("SELECT * FROM food_group") suspend fun getGroups(): List<FoodGroupEntity>
    @Query("SELECT * FROM food_item WHERE groupId = :groupId AND active = 1 ORDER BY name")
    fun observeItemsByGroup(groupId: String): Flow<List<FoodItemEntity>>
    @Query("SELECT * FROM food_item WHERE groupId = :groupId AND active = 1 ORDER BY name")
    suspend fun getItemsByGroup(groupId: String): List<FoodItemEntity>
    @Query("SELECT * FROM food_item") suspend fun getAllItems(): List<FoodItemEntity>
}

@Dao
interface PlanDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlots(slots: List<MealSlotEntity>)

    @Query("SELECT COUNT(*) FROM meal_slot") suspend fun slotCount(): Int
    @Query("SELECT COUNT(*) FROM meal_slot WHERE dayIndex = :dayIndex") suspend fun slotCountForDay(dayIndex: Int): Int
    @Query("SELECT MAX(id) FROM meal_slot") suspend fun maxSlotId(): Int?
    @Query("DELETE FROM meal_slot") suspend fun clearSlots()

    @Query("SELECT * FROM meal_slot ORDER BY dayIndex, id")
    suspend fun getAllSlots(): List<MealSlotEntity>

    @Query("SELECT * FROM slot_food_allocation ORDER BY slotId, id")
    suspend fun getAllAllocations(): List<SlotFoodAllocationEntity>

    @Query("DELETE FROM slot_food_allocation") suspend fun deleteAllAllocations()

    // Restore writes materialized per-slot portions; allocations are authoritative, so the
    // legacy single-food column is cleared instead of risking a stale fallback quantity.
    @Query("UPDATE meal_slot SET portions = :portions, foodItemId = NULL WHERE id = :slotId")
    suspend fun updateSlotPortionsForRestore(slotId: Int, portions: Double)

    @Query(
        """
        SELECT s.id, s.dayIndex, s.meal, s.groupId,
               g.name AS groupName, g.kcal AS groupKcal, g.protein AS groupProtein,
               g.lipids AS groupLipids, g.carbs AS groupCarbs,
               s.foodItemId, i.name AS foodName, i.portionAmount, i.unit, s.portions
        FROM meal_slot s
        JOIN food_group g ON g.id = s.groupId
        LEFT JOIN food_item i ON i.id = s.foodItemId
        ORDER BY s.dayIndex, s.id
        """
    )
    fun observeSlotsWithFood(): Flow<List<SlotWithFood>>

    @Query(
        """
        SELECT s.id, s.dayIndex, s.meal, s.groupId,
               g.name AS groupName, g.kcal AS groupKcal, g.protein AS groupProtein,
               g.lipids AS groupLipids, g.carbs AS groupCarbs,
               s.foodItemId, i.name AS foodName, i.portionAmount, i.unit, s.portions
        FROM meal_slot s
        JOIN food_group g ON g.id = s.groupId
        LEFT JOIN food_item i ON i.id = s.foodItemId
        WHERE s.dayIndex = :dayIndex
        ORDER BY s.id
        """
    )
    fun observeSlotsForDay(dayIndex: Int): Flow<List<SlotWithFood>>

    @Query("UPDATE meal_slot SET foodItemId = :foodItemId WHERE dayIndex = :dayIndex AND meal = :meal AND groupId = :groupId")
    suspend fun updateSlotFood(dayIndex: Int, meal: String, groupId: String, foodItemId: String?)

    @Query("UPDATE meal_slot SET portions = :portions WHERE meal = :meal AND groupId = :groupId")
    suspend fun updatePortionsForMealGroup(meal: String, groupId: String, portions: Double)

    @Query(
        """
        SELECT a.id, a.slotId, a.foodItemId, i.name AS foodName, i.portionAmount, i.unit, a.portions, a.updatedAt
        FROM slot_food_allocation a
        JOIN food_item i ON i.id = a.foodItemId
        ORDER BY a.slotId, i.name
        """
    )
    fun observeAllocationsWithFood(): Flow<List<AllocationWithFood>>

    @Query(
        """
        SELECT a.id, a.slotId, a.foodItemId, i.name AS foodName, i.portionAmount, i.unit, a.portions, a.updatedAt
        FROM slot_food_allocation a
        JOIN food_item i ON i.id = a.foodItemId
        WHERE a.slotId = :slotId
        ORDER BY i.name
        """
    )
    suspend fun getAllocationsWithFoodForSlot(slotId: Int): List<AllocationWithFood>

    // Newest-first is the trimming order (option B): updatedAt DESC, then id DESC.
    @Query("SELECT * FROM slot_food_allocation WHERE slotId = :slotId ORDER BY updatedAt DESC, id DESC")
    suspend fun getAllocationsForSlotNewestFirst(slotId: Int): List<SlotFoodAllocationEntity>

    @Query("SELECT * FROM meal_slot WHERE dayIndex = :dayIndex AND meal = :meal AND groupId = :groupId")
    suspend fun getSlot(dayIndex: Int, meal: String, groupId: String): MealSlotEntity?

    @Query("SELECT * FROM meal_slot WHERE meal = :meal AND groupId = :groupId ORDER BY dayIndex")
    suspend fun getSlotsForMealGroup(meal: String, groupId: String): List<MealSlotEntity>

    @Query("SELECT groupId FROM food_item WHERE id = :foodItemId")
    suspend fun getFoodGroupId(foodItemId: String): String?

    @Query("DELETE FROM slot_food_allocation WHERE slotId = :slotId")
    suspend fun deleteAllocationsForSlot(slotId: Int)

    @Query("DELETE FROM slot_food_allocation WHERE id = :allocationId")
    suspend fun deleteAllocation(allocationId: Long)

    @Query("UPDATE slot_food_allocation SET portions = :portions WHERE id = :allocationId")
    suspend fun updateAllocationPortions(allocationId: Long, portions: Double)

    @Insert
    suspend fun insertAllocations(allocations: List<SlotFoodAllocationEntity>)

    @Query("SELECT COUNT(*) FROM slot_food_allocation") suspend fun allocationCount(): Int

    @Transaction
    suspend fun replaceAllocations(slotId: Int, allocations: List<SlotFoodAllocationEntity>) {
        deleteAllocationsForSlot(slotId)
        if (allocations.isNotEmpty()) insertAllocations(allocations)
    }
}

@Dao
interface ShoppingDao {
    @Query("SELECT * FROM shopping_check") fun observeChecks(): Flow<List<ShoppingCheckEntity>>
    @Query("SELECT checked FROM shopping_check WHERE itemKey = :key") suspend fun isChecked(key: String): Boolean?
    @Upsert suspend fun upsertCheck(check: ShoppingCheckEntity)
}

@Dao
interface SeedDao {
    @Transaction
    suspend fun seedCatalog(groups: List<FoodGroupEntity>, items: List<FoodItemEntity>) {
        upsertGroups(groups)
        upsertItems(items)
    }

    @Upsert suspend fun upsertGroups(groups: List<FoodGroupEntity>)
    @Upsert suspend fun upsertItems(items: List<FoodItemEntity>)
}
