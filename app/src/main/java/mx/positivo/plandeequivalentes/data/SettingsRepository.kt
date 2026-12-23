package mx.positivo.plandeequivalentes.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private val personasKey = intPreferencesKey("personas")
    private val catalogVersionKey = stringPreferencesKey("catalog_version")
    private val includedDaysKey = stringSetPreferencesKey("included_days")
    private val disabledTemplateGroupsKey = stringSetPreferencesKey("disabled_template_groups")

    val personas: Flow<Int> = context.dataStore.data.map { it[personasKey] ?: 2 }
    val catalogVersion: Flow<String?> = context.dataStore.data.map { it[catalogVersionKey] }
    val includedDays: Flow<Set<Int>> = context.dataStore.data.map { prefs ->
        prefs[includedDaysKey]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: DEFAULT_INCLUDED_DAYS
    }
    val disabledTemplateGroups: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[disabledTemplateGroupsKey] ?: emptySet()
    }

    suspend fun setPersonas(value: Int) {
        context.dataStore.edit { it[personasKey] = value.coerceIn(1, 20) }
    }

    suspend fun getCatalogVersionOnce(): String? = context.dataStore.data.map { it[catalogVersionKey] }.first()

    suspend fun setCatalogVersion(version: String) {
        context.dataStore.edit { it[catalogVersionKey] = version }
    }

    suspend fun setDayIncluded(dayIndex: Int, included: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[includedDaysKey]?.mapNotNull { it.toIntOrNull() }?.toMutableSet() ?: DEFAULT_INCLUDED_DAYS.toMutableSet()
            if (included) current.add(dayIndex) else current.remove(dayIndex)
            prefs[includedDaysKey] = current.map { it.toString() }.toSet()
        }
    }

    /**
     * Replaces both plan settings in a single edit (used by backup restore).
     * [disabledTemplateGroups] holds encoded keys from [templateGroupKey].
     * An empty [includedDays] is stored as a present empty set, which reads back
     * as "no days included" rather than falling back to [DEFAULT_INCLUDED_DAYS].
     */
    suspend fun replacePlanSettings(includedDays: Set<Int>, disabledTemplateGroups: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[includedDaysKey] = includedDays.map { it.toString() }.toSet()
            prefs[disabledTemplateGroupsKey] = disabledTemplateGroups
        }
    }

    suspend fun setTemplateGroupDisabled(meal: String, groupId: String, disabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[disabledTemplateGroupsKey]?.toMutableSet() ?: mutableSetOf()
            val encoded = templateGroupKey(meal, groupId)
            if (disabled) current.add(encoded) else current.remove(encoded)
            prefs[disabledTemplateGroupsKey] = current
        }
    }

    companion object {
        val DEFAULT_INCLUDED_DAYS: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7)

        fun templateGroupKey(meal: String, groupId: String): String = "$meal|$groupId"
    }
}
