package mx.positivo.plandeequivalentes.data

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mx.positivo.plandeequivalentes.data.backup.BackupErrorReason
import mx.positivo.plandeequivalentes.data.backup.PlanBackupException
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import mx.positivo.plandeequivalentes.data.backup.BackupAllocation
import mx.positivo.plandeequivalentes.data.backup.BackupDisabledGroup
import mx.positivo.plandeequivalentes.data.backup.BackupSlot
import mx.positivo.plandeequivalentes.data.backup.PLAN_BACKUP_FORMAT
import mx.positivo.plandeequivalentes.data.backup.PLAN_BACKUP_FORMAT_VERSION
import mx.positivo.plandeequivalentes.data.backup.PlanBackup
import mx.positivo.plandeequivalentes.data.backup.PlanBackupJson
import mx.positivo.plandeequivalentes.data.db.AppDatabase
import mx.positivo.plandeequivalentes.data.db.SlotFoodAllocationEntity
import mx.positivo.plandeequivalentes.domain.MEAL_ORDER

class PlanBackupRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val settings: SettingsRepository,
    private val seedImporter: SeedImporter,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {

    suspend fun buildBackup(): PlanBackup {
        seedImporter.seedIfNeeded()
        val slots = db.planDao().getAllSlots()
        val allocationsBySlot = db.planDao().getAllAllocations().groupBy { it.slotId }
        val backupSlots = slots
            .sortedWith(
                compareBy<mx.positivo.plandeequivalentes.data.db.MealSlotEntity>(
                    { it.dayIndex },
                    { mealOrderIndex(it.meal) },
                    { it.meal },
                    { it.groupId },
                )
            )
            .map { slot ->
                BackupSlot(
                    dayIndex = slot.dayIndex,
                    meal = slot.meal,
                    groupId = slot.groupId,
                    portions = slot.portions,
                    allocations = allocationsBySlot[slot.id].orEmpty().map { allocation ->
                        BackupAllocation(
                            foodItemId = allocation.foodItemId,
                            portions = allocation.portions,
                            updatedAt = allocation.updatedAt,
                        )
                    },
                )
            }
        val disabledGroups = settings.disabledTemplateGroups.first()
            .mapNotNull { key ->
                val parts = key.split("|")
                if (parts.size == 2) BackupDisabledGroup(meal = parts[0], groupId = parts[1]) else null
            }
            .sortedWith(
                compareBy<BackupDisabledGroup>(
                    { mealOrderIndex(it.meal) },
                    { it.meal },
                    { it.groupId },
                )
            )
        return PlanBackup(
            format = PLAN_BACKUP_FORMAT,
            formatVersion = PLAN_BACKUP_FORMAT_VERSION,
            exportedAt = clock(),
            catalogVersion = settings.getCatalogVersionOnce().orEmpty(),
            includedDays = settings.includedDays.first().sorted(),
            disabledTemplateGroups = disabledGroups,
            slots = backupSlots,
        )
    }

    suspend fun buildBackupJson(): String =
        PlanBackupJson.encodeToString(PlanBackup.serializer(), buildBackup())

    /**
     * Builds the backup and writes it to the fixed Downloads folder
     * (`Download/PlanDeEquivalentes/`). Returns the saved file name.
     */
    suspend fun exportBackup(): String {
        val bytes = buildBackupJson().toByteArray(Charsets.UTF_8)
        return withContext(Dispatchers.IO) { writeBackupBytes(bytes) }
    }

    private fun writeBackupBytes(bytes: ByteArray): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            writeBackupMediaStore(bytes)
        } else {
            writeBackupLegacyFile(bytes)
        }

    private fun writeBackupMediaStore(bytes: ByteArray): String {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val fileName = uniquePlanBackupFileName(
            planBackupFileName(clock()),
            existingMediaStoreNames(),
        )
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/json")
            put(MediaStore.Downloads.RELATIVE_PATH, BACKUP_RELATIVE_PATH)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = try {
            resolver.insert(collection, values)
                ?: throw PlanBackupException(BackupErrorReason.EXPORT_FAILED, "could not create backup file")
        } catch (e: PlanBackupException) {
            throw e
        } catch (e: Exception) {
            throw PlanBackupException(BackupErrorReason.EXPORT_FAILED, "could not create backup file", e)
        }
        try {
            val stream = resolver.openOutputStream(uri)
                ?: throw PlanBackupException(BackupErrorReason.EXPORT_FAILED, "could not open backup file")
            stream.use { it.write(bytes) }
            val publish = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
            resolver.update(uri, publish, null, null)
        } catch (e: PlanBackupException) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw PlanBackupException(BackupErrorReason.EXPORT_FAILED, "could not write backup file", e)
        }
        return fileName
    }

    private fun existingMediaStoreNames(): Set<String> {
        val resolver = context.contentResolver
        val names = mutableSetOf<String>()
        try {
            resolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Downloads.DISPLAY_NAME),
                "${MediaStore.Downloads.RELATIVE_PATH} = ?",
                arrayOf(BACKUP_RELATIVE_PATH),
                null,
            )?.use { cursor ->
                val index = cursor.getColumnIndex(MediaStore.Downloads.DISPLAY_NAME)
                while (cursor.moveToNext()) cursor.getString(index)?.let { names.add(it) }
            }
        } catch (e: Exception) {
            // Best effort only: MediaStore also deduplicates display names on insert.
        }
        return names
    }

    @Suppress("DEPRECATION")
    private fun writeBackupLegacyFile(bytes: ByteArray): String {
        if (context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            throw PlanBackupException(
                BackupErrorReason.PERMISSION_DENIED,
                "storage permission not granted",
            )
        }
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            BACKUP_FOLDER_NAME,
        )
        if (!dir.exists() && !dir.mkdirs()) {
            throw PlanBackupException(BackupErrorReason.EXPORT_FAILED, "could not create backup folder")
        }
        val existing = dir.list()?.toSet().orEmpty()
        val fileName = uniquePlanBackupFileName(planBackupFileName(clock()), existing)
        val file = File(dir, fileName)
        try {
            file.writeBytes(bytes)
        } catch (e: Exception) {
            runCatching { file.delete() }
            throw PlanBackupException(BackupErrorReason.EXPORT_FAILED, "could not write backup file", e)
        }
        return fileName
    }

    suspend fun readBackupFromUri(uri: Uri): PlanBackup {
        val text = withContext(Dispatchers.IO) { readBackupTextFromUri(uri) }
        return parseAndValidate(text)
    }

    suspend fun parseAndValidate(jsonText: String): PlanBackup {
        seedImporter.seedIfNeeded()
        val groupIds = db.catalogDao().getGroups().map { it.id }.toSet()
        val itemGroupById = db.catalogDao().getAllItems().associate { it.id to it.groupId }
        return parsePlanBackup(jsonText, groupIds, itemGroupById)
    }

    /**
     * Replaces the editable weekly plan with [backup]'s contents. The backup is
     * revalidated against the current catalog before anything is written, slot
     * portions/allocations are applied in a single Room transaction (allocations
     * keep their backed-up `updatedAt`), and both plan settings are then replaced
     * in a single DataStore edit. Personas, shopping checks, and the catalog
     * version are never written here.
     */
    suspend fun restore(backup: PlanBackup) {
        seedImporter.seedIfNeeded()
        val groupIds = db.catalogDao().getGroups().map { it.id }.toSet()
        val itemGroupById = db.catalogDao().getAllItems().associate { it.id to it.groupId }
        validatePlanBackup(backup, groupIds, itemGroupById)

        db.withTransaction {
            val existingByKey = db.planDao().getAllSlots()
                .associateBy { Triple(it.dayIndex, it.meal, it.groupId) }
            val allocations = mutableListOf<SlotFoodAllocationEntity>()
            for (slot in backup.slots) {
                val existing = existingByKey[Triple(slot.dayIndex, slot.meal, slot.groupId)]
                    ?: throw PlanBackupException(
                        BackupErrorReason.INVALID_STRUCTURE,
                        "slot not found for day=${slot.dayIndex} meal=${slot.meal} group=${slot.groupId}",
                    )
                db.planDao().updateSlotPortionsForRestore(existing.id, slot.portions)
                for (allocation in slot.allocations) {
                    allocations += SlotFoodAllocationEntity(
                        slotId = existing.id,
                        foodItemId = allocation.foodItemId,
                        portions = allocation.portions,
                        updatedAt = allocation.updatedAt,
                    )
                }
            }
            db.planDao().deleteAllAllocations()
            if (allocations.isNotEmpty()) {
                db.planDao().insertAllocations(allocations)
            }
        }

        settings.replacePlanSettings(
            includedDays = backup.includedDays.toSet(),
            disabledTemplateGroups = backup.disabledTemplateGroups
                .map { SettingsRepository.templateGroupKey(it.meal, it.groupId) }
                .toSet(),
        )
    }

    private fun readBackupTextFromUri(uri: Uri): String {
        val input = try {
            context.contentResolver.openInputStream(uri)
        } catch (e: Exception) {
            throw PlanBackupException(BackupErrorReason.MALFORMED, "could not read backup file", e)
        } ?: throw PlanBackupException(BackupErrorReason.MALFORMED, "could not read backup file")
        input.use { return readBoundedText(it, MAX_PLAN_BACKUP_BYTES) }
    }

    private fun mealOrderIndex(meal: String): Int =
        MEAL_ORDER.indexOf(meal).takeIf { it >= 0 } ?: Int.MAX_VALUE
}

private const val BACKUP_FOLDER_NAME = "PlanDeEquivalentes"
private const val BACKUP_RELATIVE_PATH = "Download/$BACKUP_FOLDER_NAME/"

internal fun planBackupFileName(epochMillis: Long): String {
    val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(epochMillis))
    return "plan-semanal-$stamp.json"
}

internal fun uniquePlanBackupFileName(baseFileName: String, existingNames: Set<String>): String {
    if (baseFileName !in existingNames) return baseFileName
    val stem = baseFileName.removeSuffix(".json")
    var counter = 2
    while (true) {
        val candidate = "$stem-$counter.json"
        if (candidate !in existingNames) return candidate
        counter++
    }
}

// A real backup is tens of KB; this cap only guards against picking an unrelated huge file.
const val MAX_PLAN_BACKUP_BYTES = 2 * 1024 * 1024

internal fun readBoundedText(input: InputStream, maxBytes: Int): String {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var total = 0
    while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        total += read
        if (total > maxBytes) {
            throw PlanBackupException(BackupErrorReason.MALFORMED, "backup file is too large")
        }
        out.write(buffer, 0, read)
    }
    return out.toString("UTF-8")
}

internal fun parsePlanBackup(
    jsonText: String,
    groupIds: Set<String>,
    itemGroupById: Map<String, String>,
): PlanBackup {
    // Peek at the declared version first so a newer format gets a precise error
    // even if its schema is not decodable by this version of the app.
    val declaredVersion = try {
        PlanBackupJson.parseToJsonElement(jsonText).jsonObject["formatVersion"]?.jsonPrimitive?.intOrNull
    } catch (e: Exception) {
        throw PlanBackupException(BackupErrorReason.MALFORMED, "backup file is not valid JSON", e)
    } ?: throw PlanBackupException(BackupErrorReason.MALFORMED, "backup file has no format version")
    if (declaredVersion != PLAN_BACKUP_FORMAT_VERSION) {
        throw PlanBackupException(
            BackupErrorReason.UNSUPPORTED_VERSION,
            "unsupported backup format version: $declaredVersion",
        )
    }
    val backup = try {
        PlanBackupJson.decodeFromString(PlanBackup.serializer(), jsonText)
    } catch (e: SerializationException) {
        throw PlanBackupException(BackupErrorReason.MALFORMED, "backup file is not a valid backup", e)
    }
    validatePlanBackup(backup, groupIds, itemGroupById)
    return backup
}

internal fun validatePlanBackup(
    backup: PlanBackup,
    groupIds: Set<String>,
    itemGroupById: Map<String, String>,
) {
    fun invalid(message: String): Nothing =
        throw PlanBackupException(BackupErrorReason.INVALID_STRUCTURE, message)
    fun unknownRef(message: String): Nothing =
        throw PlanBackupException(BackupErrorReason.UNKNOWN_REFERENCE, message)

    if (backup.format != PLAN_BACKUP_FORMAT) {
        throw PlanBackupException(
            BackupErrorReason.UNSUPPORTED_FORMAT,
            "unsupported backup format: ${backup.format}",
        )
    }
    if (backup.formatVersion != PLAN_BACKUP_FORMAT_VERSION) {
        throw PlanBackupException(
            BackupErrorReason.UNSUPPORTED_VERSION,
            "unsupported backup format version: ${backup.formatVersion}",
        )
    }
    if (backup.exportedAt < 0) invalid("invalid exportedAt")
    if (backup.catalogVersion.isBlank()) invalid("missing catalog version")
    if (backup.includedDays.any { it !in 1..7 }) invalid("included day out of range")
    if (backup.includedDays.size != backup.includedDays.toSet().size) invalid("duplicate included day")

    val disabledKeys = mutableSetOf<Pair<String, String>>()
    for (disabled in backup.disabledTemplateGroups) {
        if (disabled.meal !in MEAL_ORDER) invalid("disabled group with unknown meal: ${disabled.meal}")
        if (disabled.groupId !in groupIds) unknownRef("disabled group not in catalog: ${disabled.groupId}")
        if (!disabledKeys.add(disabled.meal to disabled.groupId)) invalid("duplicate disabled group")
    }

    val slotKeys = mutableSetOf<Triple<Int, String, String>>()
    for (slot in backup.slots) {
        if (slot.dayIndex !in 1..7) invalid("slot day out of range: ${slot.dayIndex}")
        if (slot.meal !in MEAL_ORDER) invalid("slot with unknown meal: ${slot.meal}")
        if (slot.groupId !in groupIds) unknownRef("slot group not in catalog: ${slot.groupId}")
        if (!slot.portions.isFinite() || slot.portions < 0.0) invalid("invalid slot portions")
        if (!slotKeys.add(Triple(slot.dayIndex, slot.meal, slot.groupId))) invalid("duplicate slot")

        val seenFoods = mutableSetOf<String>()
        for (allocation in slot.allocations) {
            val foodGroupId = itemGroupById[allocation.foodItemId]
                ?: unknownRef("unknown food: ${allocation.foodItemId}")
            if (foodGroupId != slot.groupId) {
                unknownRef("food ${allocation.foodItemId} does not belong to group ${slot.groupId}")
            }
            if (!allocation.portions.isFinite() || allocation.portions <= 0.0) {
                invalid("invalid allocation portions")
            }
            if (allocation.updatedAt < 0) invalid("invalid allocation updatedAt")
            if (!seenFoods.add(allocation.foodItemId)) invalid("duplicate allocation food")
        }
        if ((slot.meal to slot.groupId) in disabledKeys && slot.portions != 0.0) {
            throw PlanBackupException(
                BackupErrorReason.INCONSISTENT_DISABLED,
                "disabled group ${slot.meal}/${slot.groupId} has nonzero portions",
            )
        }
    }

    val expectedKeys = buildSet {
        for (day in 1..7) for (meal in MEAL_ORDER) for (groupId in groupIds) {
            add(Triple(day, meal, groupId))
        }
    }
    if (slotKeys != expectedKeys) invalid("backup does not contain the complete slot grid")
}
