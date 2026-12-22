package mx.positivo.plandeequivalentes.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "food_group")
data class FoodGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kcal: Double,
    val protein: Double,
    val lipids: Double,
    val carbs: Double,
    val sourceVersion: String,
    val updatedAt: Long,
)

@Entity(
    tableName = "food_item",
    indices = [Index("groupId"), Index(value = ["groupId", "name"])]
)
data class FoodItemEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val name: String,
    val portionAmount: Double,
    val unit: String,
    val active: Boolean = true,
)

@Entity(
    tableName = "meal_slot",
    indices = [Index("dayIndex"), Index("groupId"), Index("foodItemId")]
)
data class MealSlotEntity(
    @PrimaryKey val id: Int,
    val dayIndex: Int,
    val meal: String,
    val groupId: String,
    val foodItemId: String?,
    val portions: Double,
)

@Entity(
    tableName = "slot_food_allocation",
    indices = [Index(value = ["slotId", "foodItemId"], unique = true)],
)
data class SlotFoodAllocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slotId: Int,
    val foodItemId: String,
    val portions: Double,
    val updatedAt: Long,
)

@Entity(tableName = "shopping_check")
data class ShoppingCheckEntity(
    @PrimaryKey val itemKey: String,
    val checked: Boolean,
)
