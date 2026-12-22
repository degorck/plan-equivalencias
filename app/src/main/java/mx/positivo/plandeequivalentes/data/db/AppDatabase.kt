package mx.positivo.plandeequivalentes.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `slot_food_allocation` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`slotId` INTEGER NOT NULL, " +
                "`foodItemId` TEXT NOT NULL, " +
                "`portions` REAL NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_slot_food_allocation_slotId_foodItemId` " +
                "ON `slot_food_allocation` (`slotId`, `foodItemId`)"
        )
        // Each legacy single-food selection becomes a full assignment of that slot's portions.
        db.execSQL(
            "INSERT INTO slot_food_allocation (slotId, foodItemId, portions, updatedAt) " +
                "SELECT id, foodItemId, portions, 0 FROM meal_slot WHERE foodItemId IS NOT NULL"
        )
    }
}

@Database(
    entities = [
        FoodGroupEntity::class, FoodItemEntity::class, MealSlotEntity::class,
        SlotFoodAllocationEntity::class, ShoppingCheckEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun planDao(): PlanDao
    abstract fun shoppingDao(): ShoppingDao
    abstract fun seedDao(): SeedDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "plan_equivalentes.db")
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration()
                .build()
    }
}
