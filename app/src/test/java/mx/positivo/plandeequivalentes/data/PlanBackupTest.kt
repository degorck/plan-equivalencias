package mx.positivo.plandeequivalentes.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mx.positivo.plandeequivalentes.data.backup.BackupAllocation
import mx.positivo.plandeequivalentes.data.backup.BackupDisabledGroup
import mx.positivo.plandeequivalentes.data.backup.BackupErrorReason
import mx.positivo.plandeequivalentes.data.backup.BackupSlot
import mx.positivo.plandeequivalentes.data.backup.PLAN_BACKUP_FORMAT
import mx.positivo.plandeequivalentes.data.backup.PlanBackup
import mx.positivo.plandeequivalentes.data.backup.PlanBackupException
import mx.positivo.plandeequivalentes.data.backup.PlanBackupJson
import mx.positivo.plandeequivalentes.data.db.AppDatabase
import mx.positivo.plandeequivalentes.data.db.FoodGroupEntity
import mx.positivo.plandeequivalentes.data.db.FoodItemEntity
import mx.positivo.plandeequivalentes.data.db.MealSlotEntity
import mx.positivo.plandeequivalentes.data.db.ShoppingCheckEntity
import mx.positivo.plandeequivalentes.data.db.SlotFoodAllocationEntity
import mx.positivo.plandeequivalentes.data.seed.SeedData
import mx.positivo.plandeequivalentes.data.seed.SeedGroup
import mx.positivo.plandeequivalentes.data.seed.SeedItem
import mx.positivo.plandeequivalentes.data.seed.SeedSlot
import mx.positivo.plandeequivalentes.domain.MEAL_ORDER
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import java.io.ByteArrayInputStream
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlanBackupTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var backupRepo: PlanBackupRepository

    private val groupIds = listOf("FRUTAS", "VERDURAS")

    // Deterministic fixture ids: ((day-1)*5 + mealIdx)*2 + groupIdx + 1.
    private fun slotId(day: Int, mealIdx: Int, groupIdx: Int): Int =
        ((day - 1) * MEAL_ORDER.size + mealIdx) * groupIds.size + groupIdx + 1

    private fun fixturePortions(day: Int, mealIdx: Int, groupIdx: Int): Double = when {
        // Disabled fixture group (Comida/VERDURAS): invariant portions 0.
        mealIdx == 2 && groupIdx == 1 -> 0.0
        // Seeded-style non-uniform weekend: Desayuno/FRUTAS is 0 on Sat-Sun.
        mealIdx == 0 && groupIdx == 0 && day >= 6 -> 0.0
        mealIdx == 0 && groupIdx == 0 && day == 1 -> 2.0
        groupIdx == 0 -> 1.0
        else -> 0.5
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        settings = SettingsRepository(context)
        backupRepo = PlanBackupRepository(
            context,
            db,
            settings,
            SeedImporter(context, db, settings),
            clock = { FIXED_NOW },
        )
        runBlocking {
            db.catalogDao().upsertGroups(
                listOf(
                    FoodGroupEntity("FRUTAS", "Frutas", 60.0, 0.0, 0.0, 15.0, CATALOG_VERSION, 1L),
                    FoodGroupEntity("VERDURAS", "Verduras", 25.0, 2.0, 0.0, 4.0, CATALOG_VERSION, 1L),
                )
            )
            db.catalogDao().upsertItems(
                listOf(
                    FoodItemEntity("FRUTAS:manzana", "FRUTAS", "Manzana", 1.0, "pieza", true),
                    FoodItemEntity("FRUTAS:fresa", "FRUTAS", "Fresa", 0.5, "taza", true),
                    FoodItemEntity("VERDURAS:pepino", "VERDURAS", "Pepino", 1.0, "pieza", true),
                )
            )
            val slots = (1..7).flatMap { day ->
                MEAL_ORDER.indices.flatMap { mealIdx ->
                    groupIds.indices.map { groupIdx ->
                        MealSlotEntity(
                            id = slotId(day, mealIdx, groupIdx),
                            dayIndex = day,
                            meal = MEAL_ORDER[mealIdx],
                            groupId = groupIds[groupIdx],
                            foodItemId = if (day == 1 && mealIdx == 0 && groupIdx == 0) "FRUTAS:manzana" else null,
                            portions = fixturePortions(day, mealIdx, groupIdx),
                        )
                    }
                }
            }
            db.planDao().insertSlots(slots)
            db.planDao().insertAllocations(
                listOf(
                    SlotFoodAllocationEntity(slotId = slotId(1, 0, 0), foodItemId = "FRUTAS:manzana", portions = 1.0, updatedAt = 100L),
                    SlotFoodAllocationEntity(slotId = slotId(1, 0, 0), foodItemId = "FRUTAS:fresa", portions = 1.0, updatedAt = 200L),
                    // Preserved allocation of the disabled Comida/VERDURAS group (portions 0).
                    SlotFoodAllocationEntity(slotId = slotId(1, 2, 1), foodItemId = "VERDURAS:pepino", portions = 1.0, updatedAt = 50L),
                )
            )
            settings.replacePlanSettings(
                includedDays = setOf(1, 2, 3, 4, 5),
                disabledTemplateGroups = setOf(SettingsRepository.templateGroupKey("Comida", "VERDURAS")),
            )
            settings.setPersonas(5)
            settings.setCatalogVersion(CATALOG_VERSION)
            db.shoppingDao().upsertCheck(ShoppingCheckEntity("manzana|pieza", true))
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            settings.replacePlanSettings(SettingsRepository.DEFAULT_INCLUDED_DAYS, emptySet())
            settings.setPersonas(2)
        }
        db.close()
    }

    @Test
    fun buildBackupCapturesEditablePlanAndExcludesOtherState() = runBlocking {
        val backup = backupRepo.buildBackup()
        val json = backupRepo.buildBackupJson()

        assertEquals("plan-equivalentes-backup", backup.format)
        assertEquals(1, backup.formatVersion)
        assertEquals(FIXED_NOW, backup.exportedAt)
        assertEquals(CATALOG_VERSION, backup.catalogVersion)
        assertEquals(listOf(1, 2, 3, 4, 5), backup.includedDays)
        assertEquals(
            listOf(BackupDisabledGroup("Comida", "VERDURAS")),
            backup.disabledTemplateGroups,
        )
        assertEquals(70, backup.slots.size)

        // Ordering: day, then meal order, then groupId.
        val first = backup.slots.first()
        assertEquals(1, first.dayIndex)
        assertEquals("Desayuno", first.meal)
        assertEquals("FRUTAS", first.groupId)
        assertEquals(2.0, first.portions, 0.0001)
        assertEquals(
            listOf(
                BackupAllocation("FRUTAS:manzana", 1.0, 100L),
                BackupAllocation("FRUTAS:fresa", 1.0, 200L),
            ),
            first.allocations,
        )

        // Non-uniform seeded-style weekend portions are captured per day.
        val saturday = backup.slots.first { it.dayIndex == 6 && it.meal == "Desayuno" && it.groupId == "FRUTAS" }
        assertEquals(0.0, saturday.portions, 0.0001)

        // Disabled group: portions 0 with its preserved allocation.
        val disabledSlot = backup.slots.first { it.dayIndex == 1 && it.meal == "Comida" && it.groupId == "VERDURAS" }
        assertEquals(0.0, disabledSlot.portions, 0.0001)
        assertEquals(
            listOf(BackupAllocation("VERDURAS:pepino", 1.0, 50L)),
            disabledSlot.allocations,
        )

        // Personas and shopping checks are not part of the backup.
        assertFalse(json.contains("personas"))
        assertFalse(json.contains("manzana|pieza"))
        assertFalse(json.contains("\"checked\""))

        // The serialized form decodes back to the same backup.
        val decoded = PlanBackupJson.decodeFromString(
            mx.positivo.plandeequivalentes.data.backup.PlanBackup.serializer(),
            json,
        )
        assertEquals(backup.format, decoded.format)
        assertEquals(backup.exportedAt, decoded.exportedAt)
        assertEquals(backup.slots.map { it.dayIndex to it.portions }, decoded.slots.map { it.dayIndex to it.portions })
        assertTrue(decoded.slots.flatMap { it.allocations }.isNotEmpty())
        assertEquals(5, settings.personas.first())
    }

    @Test
    fun backupFileNameMatchesTimestampedPattern() {
        val name = planBackupFileName(FIXED_NOW)
        assertTrue(
            "unexpected backup filename: $name",
            Regex("""plan-semanal-\d{8}-\d{6}\.json""").matches(name),
        )
    }

    @Test
    fun uniqueFileNameSuffixesOnCollision() {
        val base = "plan-semanal-20261222-101500.json"
        assertEquals(base, uniquePlanBackupFileName(base, emptySet()))
        assertEquals(
            "plan-semanal-20261222-101500-2.json",
            uniquePlanBackupFileName(base, setOf(base)),
        )
        assertEquals(
            "plan-semanal-20261222-101500-3.json",
            uniquePlanBackupFileName(
                base,
                setOf(base, "plan-semanal-20261222-101500-2.json"),
            ),
        )
    }

    // --- Task 3.1: parseAndValidate enforcement ---

    private fun validBackup(): PlanBackup = runBlocking { backupRepo.buildBackup() }

    private fun encode(backup: PlanBackup): String =
        PlanBackupJson.encodeToString(PlanBackup.serializer(), backup)

    private fun rejectedReason(json: String): BackupErrorReason {
        val error = assertThrows(PlanBackupException::class.java) {
            runBlocking { backupRepo.parseAndValidate(json) }
        }
        return error.reason
    }

    private fun rejectedReason(backup: PlanBackup): BackupErrorReason = rejectedReason(encode(backup))

    private fun PlanBackup.withSlot(
        day: Int = 1,
        meal: String = "Desayuno",
        groupId: String = "FRUTAS",
        transform: BackupSlot.() -> BackupSlot,
    ): PlanBackup = copy(
        slots = slots.map { slot ->
            if (slot.dayIndex == day && slot.meal == meal && slot.groupId == groupId) slot.transform() else slot
        },
    )

    @Test
    fun validBackupIsAccepted() {
        val backup = validBackup()
        val accepted = runBlocking { backupRepo.parseAndValidate(encode(backup)) }
        assertEquals(backup, accepted)
    }

    @Test
    fun backupWithDifferentCatalogVersionIsAcceptedWhenReferencesResolve() {
        val backup = validBackup().copy(catalogVersion = "smae-imss-mx-v0")
        val accepted = runBlocking { backupRepo.parseAndValidate(encode(backup)) }
        assertEquals("smae-imss-mx-v0", accepted.catalogVersion)
        assertEquals(backup.slots, accepted.slots)
    }

    @Test
    fun malformedJsonIsRejected() {
        assertEquals(BackupErrorReason.MALFORMED, rejectedReason("{ not json"))
        assertEquals(BackupErrorReason.MALFORMED, rejectedReason(""))
    }

    @Test
    fun jsonWithUnknownKeyIsRejectedAsMalformed() {
        val json = encode(validBackup()).replace(
            "\"formatVersion\": 1,",
            "\"formatVersion\": 1,\n  \"unknownField\": true,",
        )
        assertEquals(BackupErrorReason.MALFORMED, rejectedReason(json))
    }

    @Test
    fun jsonMissingRequiredFieldIsRejectedAsMalformed() {
        val json = encode(validBackup()).replace("\"exportedAt\": $FIXED_NOW,\n", "")
        assertEquals(BackupErrorReason.MALFORMED, rejectedReason(json))
    }

    @Test
    fun unsupportedVersionIsRejected() {
        assertEquals(
            BackupErrorReason.UNSUPPORTED_VERSION,
            rejectedReason(validBackup().copy(formatVersion = 2)),
        )
    }

    @Test
    fun wrongFormatMarkerIsRejected() {
        assertEquals(
            BackupErrorReason.UNSUPPORTED_FORMAT,
            rejectedReason(validBackup().copy(format = "otra-cosa")),
        )
    }

    @Test
    fun negativeExportedAtAndBlankCatalogVersionAreRejected() {
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(validBackup().copy(exportedAt = -1L)),
        )
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(validBackup().copy(catalogVersion = " ")),
        )
    }

    @Test
    fun missingSlotIsRejected() {
        val backup = validBackup()
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(backup.copy(slots = backup.slots.drop(1))),
        )
    }

    @Test
    fun duplicateSlotIsRejected() {
        val backup = validBackup()
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(backup.copy(slots = backup.slots + backup.slots.first())),
        )
    }

    @Test
    fun unknownMealIsRejected() {
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(validBackup().withSlot { copy(meal = "Merienda") }),
        )
    }

    @Test
    fun unknownGroupIsRejected() {
        assertEquals(
            BackupErrorReason.UNKNOWN_REFERENCE,
            rejectedReason(validBackup().withSlot { copy(groupId = "NOPE") }),
        )
    }

    @Test
    fun slotDayOutOfRangeIsRejected() {
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(validBackup().withSlot { copy(dayIndex = 8) }),
        )
    }

    @Test
    fun negativeSlotPortionsAreRejected() {
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(validBackup().withSlot { copy(portions = -1.0) }),
        )
    }

    @Test
    fun unknownFoodIsRejected() {
        assertEquals(
            BackupErrorReason.UNKNOWN_REFERENCE,
            rejectedReason(
                validBackup().withSlot {
                    copy(allocations = listOf(BackupAllocation("FRUTAS:inexistente", 1.0, 999L)))
                },
            ),
        )
    }

    @Test
    fun wrongGroupFoodIsRejected() {
        assertEquals(
            BackupErrorReason.UNKNOWN_REFERENCE,
            rejectedReason(
                validBackup().withSlot {
                    copy(allocations = listOf(BackupAllocation("VERDURAS:pepino", 1.0, 999L)))
                },
            ),
        )
    }

    @Test
    fun nonPositiveAllocationPortionsAreRejected() {
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(
                validBackup().withSlot {
                    copy(allocations = listOf(BackupAllocation("FRUTAS:manzana", 0.0, 999L)))
                },
            ),
        )
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(
                validBackup().withSlot {
                    copy(allocations = listOf(BackupAllocation("FRUTAS:manzana", -0.5, 999L)))
                },
            ),
        )
    }

    @Test
    fun duplicateAllocationFoodWithinSlotIsRejected() {
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(
                validBackup().withSlot {
                    copy(allocations = allocations + allocations.first())
                },
            ),
        )
    }

    @Test
    fun negativeAllocationUpdatedAtIsRejected() {
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(
                validBackup().withSlot {
                    copy(allocations = listOf(BackupAllocation("FRUTAS:manzana", 1.0, -1L)))
                },
            ),
        )
    }

    @Test
    fun includedDaysOutOfRangeOrDuplicatedAreRejected() {
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(validBackup().copy(includedDays = listOf(1, 8))),
        )
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(validBackup().copy(includedDays = listOf(1, 1))),
        )
    }

    @Test
    fun disabledGroupWithUnknownReferenceIsRejected() {
        val backup = validBackup()
        assertEquals(
            BackupErrorReason.UNKNOWN_REFERENCE,
            rejectedReason(backup.copy(disabledTemplateGroups = backup.disabledTemplateGroups + BackupDisabledGroup("Desayuno", "NOPE"))),
        )
        assertEquals(
            BackupErrorReason.INVALID_STRUCTURE,
            rejectedReason(backup.copy(disabledTemplateGroups = backup.disabledTemplateGroups + BackupDisabledGroup("Merienda", "FRUTAS"))),
        )
    }

    @Test
    fun disabledGroupWithNonzeroPortionsIsRejectedAsInconsistent() {
        assertEquals(
            BackupErrorReason.INCONSISTENT_DISABLED,
            rejectedReason(
                validBackup().withSlot(meal = "Comida", groupId = "VERDURAS") { copy(portions = 1.0) },
            ),
        )
    }

    @Test
    fun boundedReadingRejectsOversizedInput() {
        val error = assertThrows(PlanBackupException::class.java) {
            readBoundedText(ByteArrayInputStream("abcdef".toByteArray(Charsets.UTF_8)), 3)
        }
        assertEquals(BackupErrorReason.MALFORMED, error.reason)
        assertEquals(
            "abc",
            readBoundedText(ByteArrayInputStream("abc".toByteArray(Charsets.UTF_8)), 3),
        )
    }

    // --- Tasks 3.2/3.3: restore ---

    @Test
    fun restoreRoundTripReproducesOriginalPlan() = runBlocking {
        val original = backupRepo.buildBackup()

        // Mutate portions (uniformizing the seeded weekend pattern), allocations,
        // both plan settings, and non-plan state that restore must not touch.
        db.planDao().updatePortionsForMealGroup("Desayuno", "FRUTAS", 9.0)
        db.planDao().deleteAllAllocations()
        db.planDao().insertAllocations(
            listOf(SlotFoodAllocationEntity(slotId = slotId(2, 0, 0), foodItemId = "FRUTAS:fresa", portions = 1.0, updatedAt = 999L)),
        )
        db.planDao().updateSlotFood(6, "Desayuno", "FRUTAS", "FRUTAS:fresa")
        settings.replacePlanSettings(includedDays = setOf(1, 2), disabledTemplateGroups = emptySet())
        settings.setPersonas(9)
        db.shoppingDao().upsertCheck(ShoppingCheckEntity("fresa|taza", true))

        backupRepo.restore(original)

        // Fixed clock + unchanged catalog: the rebuilt backup equals the original exactly,
        // including per-day portions (Saturday Desayuno/FRUTAS back to 0).
        assertEquals(original, backupRepo.buildBackup())

        // Legacy single-food column is cleared by restore (allocations are authoritative).
        assertNull(db.planDao().getSlot(1, "Desayuno", "FRUTAS")!!.foodItemId)
        assertNull(db.planDao().getSlot(6, "Desayuno", "FRUTAS")!!.foodItemId)

        // Personas and shopping checks keep their (mutated) device values.
        assertEquals(9, settings.personas.first())
        val checks = db.shoppingDao().observeChecks().first().associate { it.itemKey to it.checked }
        assertEquals(true, checks["manzana|pieza"])
        assertEquals(true, checks["fresa|taza"])
    }

    @Test
    fun rejectedRestoreLeavesDatabaseAndSettingsUntouched() = runBlocking {
        val before = backupRepo.buildBackup()
        val checksBefore = db.shoppingDao().observeChecks().first()

        val invalid = before.copy(slots = before.slots.drop(1))
        var thrown: PlanBackupException? = null
        try {
            backupRepo.restore(invalid)
        } catch (e: PlanBackupException) {
            thrown = e
        }
        assertNotNull(thrown)
        assertEquals(BackupErrorReason.INVALID_STRUCTURE, thrown!!.reason)

        // Also revalidated at restore time: an unknown food reference changes nothing.
        val unknownFood = before.withSlot {
            copy(allocations = listOf(BackupAllocation("FRUTAS:inexistente", 1.0, 1L)))
        }
        thrown = null
        try {
            backupRepo.restore(unknownFood)
        } catch (e: PlanBackupException) {
            thrown = e
        }
        assertNotNull(thrown)
        assertEquals(BackupErrorReason.UNKNOWN_REFERENCE, thrown!!.reason)

        assertEquals(before, backupRepo.buildBackup())
        assertEquals(setOf(1, 2, 3, 4, 5), settings.includedDays.first())
        assertEquals(
            setOf(SettingsRepository.templateGroupKey("Comida", "VERDURAS")),
            settings.disabledTemplateGroups.first(),
        )
        assertEquals(5, settings.personas.first())
        assertEquals(checksBefore, db.shoppingDao().observeChecks().first())
    }

    @Test
    fun restoredPlanSurvivesCatalogRefresh() = runBlocking {
        val original = backupRepo.buildBackup()
        db.planDao().updatePortionsForMealGroup("Desayuno", "FRUTAS", 9.0)
        backupRepo.restore(original)

        // A newer bundled catalog refreshes groups/items but must keep the restored plan.
        SeedImporter(context, db, settings).seed(
            SeedData(
                catalogVersion = "smae-imss-mx-v2",
                groups = listOf(
                    SeedGroup("FRUTAS", "Frutas", 99.0, 0.0, 0.0, 15.0),
                    SeedGroup("VERDURAS", "Verduras", 88.0, 2.0, 0.0, 4.0),
                ),
                items = listOf(
                    SeedItem("FRUTAS:manzana", "FRUTAS", "Manzana", 1.0, "pieza", true),
                    SeedItem("FRUTAS:fresa", "FRUTAS", "Fresa", 0.5, "taza", true),
                    SeedItem("VERDURAS:pepino", "VERDURAS", "Pepino", 1.0, "pieza", true),
                ),
                plan = listOf(SeedSlot(999, 1, "Desayuno", "FRUTAS", null, 9.9)),
            ),
        )

        assertEquals("smae-imss-mx-v2", settings.getCatalogVersionOnce())
        assertEquals(99.0, db.catalogDao().getGroups().first { it.id == "FRUTAS" }.kcal, 0.001)
        assertEquals(original.copy(catalogVersion = "smae-imss-mx-v2"), backupRepo.buildBackup())
        assertEquals(setOf(1, 2, 3, 4, 5), settings.includedDays.first())
        assertEquals(
            setOf(SettingsRepository.templateGroupKey("Comida", "VERDURAS")),
            settings.disabledTemplateGroups.first(),
        )
    }

    @Test
    fun disabledGroupAllocationsAboveZeroPortionsRestoreIntact() = runBlocking {
        val original = backupRepo.buildBackup()
        // Wipe the disabled slot's preserved allocation, then restore it back.
        db.planDao().deleteAllocationsForSlot(slotId(1, 2, 1))
        assertTrue(db.planDao().getAllocationsWithFoodForSlot(slotId(1, 2, 1)).isEmpty())

        backupRepo.restore(original)

        assertEquals(
            setOf(SettingsRepository.templateGroupKey("Comida", "VERDURAS")),
            settings.disabledTemplateGroups.first(),
        )
        val restored = backupRepo.buildBackup().slots.first {
            it.dayIndex == 1 && it.meal == "Comida" && it.groupId == "VERDURAS"
        }
        assertEquals(0.0, restored.portions, 0.0001)
        assertEquals(listOf(BackupAllocation("VERDURAS:pepino", 1.0, 50L)), restored.allocations)
    }

    @Test
    fun loweringTemplatePortionsAfterRestoreTrimsNewestInBackupFirst() = runBlocking {
        val original = backupRepo.buildBackup()
        // Mutate day-1 allocations away, then restore the backed-up recency (fresa newest).
        db.planDao().deleteAllocationsForSlot(slotId(1, 0, 0))
        backupRepo.restore(original)

        PlanRepository(db).setTemplatePortions(meal = "Desayuno", groupId = "FRUTAS", portions = 1.0)

        val day1 = db.planDao().getAllocationsWithFoodForSlot(slotId(1, 0, 0))
            .associate { it.foodItemId to it.portions }
        assertEquals(mapOf("FRUTAS:manzana" to 1.0), day1)
        assertEquals(1.0, db.planDao().getSlot(1, "Desayuno", "FRUTAS")!!.portions, 0.001)
    }

    private companion object {
        const val FIXED_NOW = 1_790_000_000_000L
        const val CATALOG_VERSION = "smae-imss-mx-v1"
    }
}
