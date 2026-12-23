package mx.positivo.plandeequivalentes.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.positivo.plandeequivalentes.data.PlanBackupRepository
import mx.positivo.plandeequivalentes.data.PlanRepository
import mx.positivo.plandeequivalentes.data.SeedImporter
import mx.positivo.plandeequivalentes.data.SettingsRepository
import mx.positivo.plandeequivalentes.data.backup.BackupErrorReason
import mx.positivo.plandeequivalentes.data.backup.PlanBackup
import mx.positivo.plandeequivalentes.data.backup.PlanBackupException
import mx.positivo.plandeequivalentes.data.db.AllocationWithFood
import mx.positivo.plandeequivalentes.data.db.FoodItemEntity
import mx.positivo.plandeequivalentes.data.db.SlotWithFood

/** One-shot backup outcome shown by the UI (mapped to string resources there). */
sealed interface BackupMessage {
    data class Exported(val fileName: String) : BackupMessage
    data object Restored : BackupMessage
    data class Failed(val reason: BackupErrorReason) : BackupMessage
}

/** Confirmation preview for a picked backup that has been validated but not yet applied. */
data class PendingRestorePreview(val exportedAt: Long)

class MainViewModel(
    private val repository: PlanRepository,
    private val settings: SettingsRepository,
    private val seedImporter: SeedImporter,
    private val backupRepository: PlanBackupRepository,
) : ViewModel() {

    val slots: StateFlow<List<SlotWithFood>> = repository.observeSlots()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personas: StateFlow<Int> = settings.personas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 2)

    val checks: StateFlow<Map<String, Boolean>> = repository.observeChecks()
        .map { list -> list.associate { it.itemKey to it.checked } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val includedDays: StateFlow<Set<Int>> = settings.includedDays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.DEFAULT_INCLUDED_DAYS)

    val disabledTemplateGroups: StateFlow<Set<String>> = settings.disabledTemplateGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val allocations: StateFlow<List<AllocationWithFood>> = repository.observeAllocations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _backupBusy = MutableStateFlow(false)
    val backupBusy: StateFlow<Boolean> = _backupBusy

    private val _backupMessage = MutableStateFlow<BackupMessage?>(null)
    val backupMessage: StateFlow<BackupMessage?> = _backupMessage

    private val _pendingRestore = MutableStateFlow<PendingRestorePreview?>(null)
    val pendingRestore: StateFlow<PendingRestorePreview?> = _pendingRestore

    private var pendingBackup: PlanBackup? = null

    fun ensureSeeded() {
        viewModelScope.launch { seedImporter.seedIfNeeded() }
    }

    fun exportBackup() {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            try {
                val fileName = backupRepository.exportBackup()
                _backupMessage.value = BackupMessage.Exported(fileName)
            } catch (e: PlanBackupException) {
                _backupMessage.value = BackupMessage.Failed(e.reason)
            } catch (e: Exception) {
                _backupMessage.value = BackupMessage.Failed(BackupErrorReason.EXPORT_FAILED)
            } finally {
                _backupBusy.value = false
            }
        }
    }

    fun prepareRestore(uri: Uri) {
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            try {
                val backup = backupRepository.readBackupFromUri(uri)
                pendingBackup = backup
                _pendingRestore.value = PendingRestorePreview(backup.exportedAt)
                _backupMessage.value = null
            } catch (e: PlanBackupException) {
                pendingBackup = null
                _pendingRestore.value = null
                _backupMessage.value = BackupMessage.Failed(e.reason)
            } catch (e: Exception) {
                pendingBackup = null
                _pendingRestore.value = null
                _backupMessage.value = BackupMessage.Failed(BackupErrorReason.MALFORMED)
            } finally {
                _backupBusy.value = false
            }
        }
    }

    fun confirmRestore() {
        val backup = pendingBackup ?: return
        if (_backupBusy.value) return
        viewModelScope.launch {
            _backupBusy.value = true
            try {
                backupRepository.restore(backup)
                pendingBackup = null
                _pendingRestore.value = null
                _backupMessage.value = BackupMessage.Restored
            } catch (e: PlanBackupException) {
                pendingBackup = null
                _pendingRestore.value = null
                _backupMessage.value = BackupMessage.Failed(e.reason)
            } catch (e: Exception) {
                pendingBackup = null
                _pendingRestore.value = null
                _backupMessage.value = BackupMessage.Failed(BackupErrorReason.RESTORE_FAILED)
            } finally {
                _backupBusy.value = false
            }
        }
    }

    fun cancelRestore() {
        pendingBackup = null
        _pendingRestore.value = null
    }

    fun clearBackupMessage() {
        _backupMessage.value = null
    }

    fun setPersonas(value: Int) {
        viewModelScope.launch { settings.setPersonas(value) }
    }

    fun setChecked(key: String, checked: Boolean) {
        viewModelScope.launch { repository.setChecked(key, checked) }
    }

    fun setDayIncluded(dayIndex: Int, included: Boolean) {
        viewModelScope.launch { settings.setDayIncluded(dayIndex, included) }
    }

    fun setSlotAllocations(dayIndex: Int, meal: String, groupId: String, assignments: List<Pair<String, Double>>) {
        if (SettingsRepository.templateGroupKey(meal, groupId) in disabledTemplateGroups.value) return
        viewModelScope.launch { repository.setSlotAllocations(dayIndex, meal, groupId, assignments) }
    }

    fun setTemplatePortions(meal: String, groupId: String, portions: Double) {
        if (SettingsRepository.templateGroupKey(meal, groupId) in disabledTemplateGroups.value) return
        viewModelScope.launch { repository.setTemplatePortions(meal, groupId, portions) }
    }

    fun setTemplateGroupDisabled(meal: String, groupId: String, disabled: Boolean) {
        viewModelScope.launch {
            if (disabled) {
                // Portions first (allocations preserved, not trimmed): if interrupted,
                // the safe intermediate state is enabled-at-0, never locked-non-zero.
                repository.setTemplatePortions(meal, groupId, 0.0, trimAllocations = false)
                settings.setTemplateGroupDisabled(meal, groupId, true)
            } else {
                // Re-enable only: portions stay at 0 and editable; prior value is not restored.
                settings.setTemplateGroupDisabled(meal, groupId, false)
            }
        }
    }

    suspend fun getItemsByGroup(groupId: String): List<FoodItemEntity> = repository.getItemsByGroup(groupId)
}

class MainViewModelFactory(
    private val repository: PlanRepository,
    private val settings: SettingsRepository,
    private val seedImporter: SeedImporter,
    private val backupRepository: PlanBackupRepository,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository, settings, seedImporter, backupRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
