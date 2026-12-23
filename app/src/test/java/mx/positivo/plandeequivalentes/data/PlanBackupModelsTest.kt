package mx.positivo.plandeequivalentes.data

import kotlinx.serialization.SerializationException
import mx.positivo.plandeequivalentes.data.backup.BackupAllocation
import mx.positivo.plandeequivalentes.data.backup.BackupDisabledGroup
import mx.positivo.plandeequivalentes.data.backup.BackupSlot
import mx.positivo.plandeequivalentes.data.backup.PLAN_BACKUP_FORMAT
import mx.positivo.plandeequivalentes.data.backup.PLAN_BACKUP_FORMAT_VERSION
import mx.positivo.plandeequivalentes.data.backup.PlanBackup
import mx.positivo.plandeequivalentes.data.backup.PlanBackupJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanBackupModelsTest {

    private val fixture = PlanBackup(
        format = PLAN_BACKUP_FORMAT,
        formatVersion = PLAN_BACKUP_FORMAT_VERSION,
        exportedAt = 1_790_000_000_000L,
        catalogVersion = "smae-imss-mx-v1",
        includedDays = listOf(1, 2, 3, 4, 5),
        disabledTemplateGroups = listOf(BackupDisabledGroup("Comida", "CEREALES")),
        slots = listOf(
            BackupSlot(
                dayIndex = 1,
                meal = "Desayuno",
                groupId = "FRUTAS",
                portions = 1.5,
                allocations = listOf(
                    BackupAllocation("FRUTAS:manzana", 1.0, 123L),
                    BackupAllocation("FRUTAS:fresa", 0.5, 456L),
                ),
            ),
            BackupSlot(dayIndex = 6, meal = "Cena", groupId = "VERDURAS", portions = 0.0),
        ),
    )

    @Test
    fun encodesAndDecodesBackFieldByField() {
        val json = PlanBackupJson.encodeToString(PlanBackup.serializer(), fixture)
        assertTrue(json.contains("\"format\": \"plan-equivalentes-backup\""))
        assertTrue(json.contains("\"formatVersion\": 1"))

        val decoded = PlanBackupJson.decodeFromString(PlanBackup.serializer(), json)
        assertEquals(fixture, decoded)
    }

    @Test
    fun decodingRejectsUnknownKeys() {
        val json = PlanBackupJson.encodeToString(PlanBackup.serializer(), fixture)
        val withUnknownField = json.replace(
            "\"exportedAt\": 1790000000000,",
            "\"exportedAt\": 1790000000000,\n  \"unknownField\": true,",
        )
        assertThrows(SerializationException::class.java) {
            PlanBackupJson.decodeFromString(PlanBackup.serializer(), withUnknownField)
        }
    }
}
