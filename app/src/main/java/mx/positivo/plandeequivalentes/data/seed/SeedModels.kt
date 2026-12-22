package mx.positivo.plandeequivalentes.data.seed

import kotlinx.serialization.Serializable

@Serializable
data class SeedData(
    val catalogVersion: String,
    val groups: List<SeedGroup>,
    val items: List<SeedItem>,
    val plan: List<SeedSlot>,
)

@Serializable
data class SeedGroup(
    val id: String,
    val name: String,
    val kcal: Double,
    val protein: Double,
    val lipids: Double,
    val carbs: Double,
)

@Serializable
data class SeedItem(
    val id: String,
    val groupId: String,
    val name: String,
    val portionAmount: Double,
    val unit: String,
    val active: Boolean = true,
)

@Serializable
data class SeedSlot(
    val id: Int,
    val dayIndex: Int,
    val meal: String,
    val groupId: String,
    val foodItemId: String? = null,
    val portions: Double,
)
