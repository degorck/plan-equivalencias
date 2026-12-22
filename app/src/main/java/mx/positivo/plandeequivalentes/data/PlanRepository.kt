package mx.positivo.plandeequivalentes.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import mx.positivo.plandeequivalentes.data.db.AllocationWithFood
import mx.positivo.plandeequivalentes.data.db.AppDatabase
import mx.positivo.plandeequivalentes.data.db.FoodItemEntity
import mx.positivo.plandeequivalentes.data.db.ShoppingCheckEntity
import mx.positivo.plandeequivalentes.data.db.SlotFoodAllocationEntity
import mx.positivo.plandeequivalentes.data.db.SlotWithFood

class PlanRepository(private val db: AppDatabase) {
    fun observeSlots(): Flow<List<SlotWithFood>> = db.planDao().observeSlotsWithFood()
    fun observeSlotsForDay(dayIndex: Int): Flow<List<SlotWithFood>> = db.planDao().observeSlotsForDay(dayIndex)
    fun observeAllocations(): Flow<List<AllocationWithFood>> = db.planDao().observeAllocationsWithFood()
    fun observeChecks(): Flow<List<ShoppingCheckEntity>> = db.shoppingDao().observeChecks()
    fun observeItemsByGroup(groupId: String): Flow<List<FoodItemEntity>> = db.catalogDao().observeItemsByGroup(groupId)
    suspend fun getItemsByGroup(groupId: String): List<FoodItemEntity> = db.catalogDao().getItemsByGroup(groupId)
    suspend fun setChecked(key: String, checked: Boolean) {
        db.shoppingDao().upsertCheck(ShoppingCheckEntity(key, checked))
    }

    suspend fun setSlotAllocations(
        dayIndex: Int,
        meal: String,
        groupId: String,
        assignments: List<Pair<String, Double>>,
    ) {
        val slot = db.planDao().getSlot(dayIndex, meal, groupId)
            ?: throw IllegalArgumentException("slot not found: day=$dayIndex meal=$meal group=$groupId")
        require(assignments.all { it.second >= 0.0 }) { "assigned portions must be >= 0" }
        val positive = assignments.filter { it.second > 0.0 }
        require(positive.map { it.first }.distinct().size == positive.size) { "duplicate food in assignments" }
        val total = positive.sumOf { it.second }
        require(total <= slot.portions + EPSILON) { "assignments exceed template portions" }
        for ((foodItemId, _) in positive) {
            val itemGroupId = db.planDao().getFoodGroupId(foodItemId)
                ?: throw IllegalArgumentException("food not found: $foodItemId")
            require(itemGroupId == slot.groupId) { "food $foodItemId does not belong to group ${slot.groupId}" }
        }
        val now = System.currentTimeMillis()
        db.planDao().replaceAllocations(
            slot.id,
            positive.map {
                SlotFoodAllocationEntity(
                    slotId = slot.id,
                    foodItemId = it.first,
                    portions = it.second,
                    updatedAt = now,
                )
            },
        )
    }

    suspend fun setTemplatePortions(meal: String, groupId: String, portions: Double, trimAllocations: Boolean = true) {
        require(portions >= 0.0) { "portions must be >= 0" }
        if (!trimAllocations) {
            db.planDao().updatePortionsForMealGroup(meal, groupId, portions)
            return
        }
        db.withTransaction {
            db.planDao().updatePortionsForMealGroup(meal, groupId, portions)
            for (slot in db.planDao().getSlotsForMealGroup(meal, groupId)) {
                trimAllocationsForSlot(slot.id, portions)
            }
        }
    }

    private suspend fun trimAllocationsForSlot(slotId: Int, cap: Double) {
        val allocations = db.planDao().getAllocationsForSlotNewestFirst(slotId)
        var excess = allocations.sumOf { it.portions } - cap
        if (excess <= EPSILON) return
        for (allocation in allocations) {
            if (excess <= EPSILON) break
            val cut = minOf(allocation.portions, excess)
            val remaining = allocation.portions - cut
            if (remaining <= EPSILON) {
                db.planDao().deleteAllocation(allocation.id)
            } else {
                db.planDao().updateAllocationPortions(allocation.id, remaining)
            }
            excess -= cut
        }
    }

    private companion object {
        const val EPSILON = 1e-9
    }
}
