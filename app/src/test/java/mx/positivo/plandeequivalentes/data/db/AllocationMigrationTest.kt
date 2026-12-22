package mx.positivo.plandeequivalentes.data.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AllocationMigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dbName = "migration-test-allocations.db"

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration1To2BackfillsAllocationsAndPreservesSlots() = runBlocking {
        // Build a v1 database file with a named-food slot and an unnamed slot.
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `food_group` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `kcal` REAL NOT NULL, `protein` REAL NOT NULL, `lipids` REAL NOT NULL, `carbs` REAL NOT NULL, `sourceVersion` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `food_item` (`id` TEXT NOT NULL, `groupId` TEXT NOT NULL, `name` TEXT NOT NULL, `portionAmount` REAL NOT NULL, `unit` TEXT NOT NULL, `active` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `meal_slot` (`id` INTEGER NOT NULL, `dayIndex` INTEGER NOT NULL, `meal` TEXT NOT NULL, `groupId` TEXT NOT NULL, `foodItemId` TEXT, `portions` REAL NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `shopping_check` (`itemKey` TEXT NOT NULL, `checked` INTEGER NOT NULL, PRIMARY KEY(`itemKey`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_food_item_groupId` ON `food_item` (`groupId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_food_item_groupId_name` ON `food_item` (`groupId`, `name`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_meal_slot_dayIndex` ON `meal_slot` (`dayIndex`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_meal_slot_groupId` ON `meal_slot` (`groupId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_meal_slot_foodItemId` ON `meal_slot` (`foodItemId`)")
                        db.execSQL("INSERT INTO food_group VALUES ('FRUTAS', 'Frutas', 60.0, 2.0, 0.0, 15.0, 'v1', 1)")
                        db.execSQL("INSERT INTO food_group VALUES ('VERDURAS', 'Verduras', 25.0, 2.0, 0.0, 4.0, 'v1', 1)")
                        db.execSQL("INSERT INTO food_item VALUES ('FRUTAS:manzana', 'FRUTAS', 'manzana', 1.0, 'pieza', 1)")
                        db.execSQL("INSERT INTO meal_slot VALUES (1, 1, 'Desayuno', 'FRUTAS', 'FRUTAS:manzana', 2.0)")
                        db.execSQL("INSERT INTO meal_slot VALUES (2, 1, 'Desayuno', 'VERDURAS', NULL, 1.5)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()
        helper.close()

        // Open the same file as v2: the real migration must backfill allocations.
        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        try {
            val allocations = db.planDao().getAllocationsForSlotNewestFirst(1)
            assertEquals(1, allocations.size)
            assertEquals("FRUTAS:manzana", allocations.single().foodItemId)
            assertEquals(2.0, allocations.single().portions, 0.001)
            assertEquals(0L, allocations.single().updatedAt)

            assertTrue(db.planDao().getAllocationsForSlotNewestFirst(2).isEmpty())

            val slots = db.planDao().observeSlotsWithFood().first()
            assertEquals(2.0, slots.first { it.id == 1 }.portions, 0.001)
            assertEquals(1.5, slots.first { it.id == 2 }.portions, 0.001)
        } finally {
            db.close()
        }
    }
}
