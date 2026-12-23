package mx.positivo.plandeequivalentes.data.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val PLAN_BACKUP_FORMAT = "plan-equivalentes-backup"
const val PLAN_BACKUP_FORMAT_VERSION = 1

/** Strict by default (`ignoreUnknownKeys` stays false): unknown fields are malformed input for v1. */
val PlanBackupJson = Json { prettyPrint = true }

@Serializable
data class PlanBackup(
    val format: String,
    val formatVersion: Int,
    val exportedAt: Long,
    val catalogVersion: String,
    val includedDays: List<Int>,
    val disabledTemplateGroups: List<BackupDisabledGroup>,
    val slots: List<BackupSlot>,
)

@Serializable
data class BackupDisabledGroup(
    val meal: String,
    val groupId: String,
)

@Serializable
data class BackupSlot(
    val dayIndex: Int,
    val meal: String,
    val groupId: String,
    val portions: Double,
    val allocations: List<BackupAllocation> = emptyList(),
)

@Serializable
data class BackupAllocation(
    val foodItemId: String,
    val portions: Double,
    val updatedAt: Long,
)

enum class BackupErrorReason {
    MALFORMED,
    UNSUPPORTED_FORMAT,
    UNSUPPORTED_VERSION,
    INVALID_STRUCTURE,
    UNKNOWN_REFERENCE,
    INCONSISTENT_DISABLED,
    EXPORT_FAILED,
    PERMISSION_DENIED,
    RESTORE_FAILED,
}

class PlanBackupException(
    val reason: BackupErrorReason,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
