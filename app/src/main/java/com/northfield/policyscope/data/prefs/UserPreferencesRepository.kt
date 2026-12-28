package com.northfield.policyscope.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.northfield.policyscope.domain.model.ClaimScenarioType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.policyScopeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "policyscope_prefs",
)

data class UserPreferences(
    val dynamicColorEnabled: Boolean = false,
    val selectedScenario: ClaimScenarioType = ClaimScenarioType.ROOF_HAIL,
    val simulatedLossUsd: Double = 18_000.0,
    val selectedPolicyAId: String = "beacon_ho3",
    val selectedPolicyBId: String = "harborshield_ho3",
    val selectedPolicyCId: String = "apex_auto",
    val debugProPreviewEnabled: Boolean = false,
    val checkedGapIds: Set<String> = emptySet(),
    val lastSyncedEmail: String = "",
    val lastSyncedEpochMs: Long = 0L,
)

class UserPreferencesRepository(
    context: Context,
) {
    private val dataStore = context.applicationContext.policyScopeDataStore

    val preferencesFlow: Flow<UserPreferences> =
        dataStore.data.map { prefs ->
            UserPreferences(
                dynamicColorEnabled = prefs[KEY_DYNAMIC_COLOR] ?: false,
                selectedScenario = prefs[KEY_SCENARIO]?.let {
                    runCatching { ClaimScenarioType.valueOf(it) }.getOrNull()
                } ?: ClaimScenarioType.ROOF_HAIL,
                simulatedLossUsd = prefs[KEY_SIMULATED_LOSS] ?: 18_000.0,
                selectedPolicyAId = prefs[KEY_POLICY_A_ID] ?: "beacon_ho3",
                selectedPolicyBId = prefs[KEY_POLICY_B_ID] ?: "harborshield_ho3",
                selectedPolicyCId = prefs[KEY_POLICY_C_ID] ?: "apex_auto",
                debugProPreviewEnabled = prefs[KEY_DEBUG_PRO_PREVIEW] ?: false,
                checkedGapIds = prefs[KEY_CHECKED_GAP_IDS] ?: emptySet(),
                lastSyncedEmail = prefs[KEY_LAST_SYNCED_EMAIL] ?: "",
                lastSyncedEpochMs = prefs[KEY_LAST_SYNCED_EPOCH_MS] ?: 0L,
            )
        }

    suspend fun getSnapshot(): UserPreferences =
        withContext(Dispatchers.IO) {
            preferencesFlow.first()
        }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[KEY_DYNAMIC_COLOR] = enabled }
        }
    }

    suspend fun setScenarioAndLoss(
        scenario: ClaimScenarioType,
        lossUsd: Double,
    ) {
        withContext(Dispatchers.IO) {
            dataStore.edit {
                it[KEY_SCENARIO] = scenario.name
                it[KEY_SIMULATED_LOSS] = lossUsd
            }
        }
    }

    suspend fun setSelectedPolicies(
        policyAId: String,
        policyBId: String,
        policyCId: String,
    ) {
        withContext(Dispatchers.IO) {
            dataStore.edit {
                it[KEY_POLICY_A_ID] = policyAId
                it[KEY_POLICY_B_ID] = policyBId
                it[KEY_POLICY_C_ID] = policyCId
            }
        }
    }

    suspend fun setDebugProPreviewEnabled(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[KEY_DEBUG_PRO_PREVIEW] = enabled }
        }
    }

    suspend fun toggleCheckedGapId(gapId: String) {
        withContext(Dispatchers.IO) {
            dataStore.edit { prefs ->
                val current = prefs[KEY_CHECKED_GAP_IDS] ?: emptySet()
                prefs[KEY_CHECKED_GAP_IDS] = if (gapId in current) current - gapId else current + gapId
            }
        }
    }

    suspend fun updateSyncMetadata(
        email: String,
        epochMs: Long,
    ) {
        withContext(Dispatchers.IO) {
            dataStore.edit {
                it[KEY_LAST_SYNCED_EMAIL] = email
                it[KEY_LAST_SYNCED_EPOCH_MS] = epochMs
            }
        }
    }

    private companion object {
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val KEY_SCENARIO = stringPreferencesKey("selected_scenario")
        val KEY_SIMULATED_LOSS = doublePreferencesKey("simulated_loss_usd")
        val KEY_POLICY_A_ID = stringPreferencesKey("policy_a_id")
        val KEY_POLICY_B_ID = stringPreferencesKey("policy_b_id")
        val KEY_POLICY_C_ID = stringPreferencesKey("policy_c_id")
        val KEY_DEBUG_PRO_PREVIEW = booleanPreferencesKey("debug_pro_preview")
        val KEY_CHECKED_GAP_IDS = stringSetPreferencesKey("checked_gap_ids")
        val KEY_LAST_SYNCED_EMAIL = stringPreferencesKey("last_synced_email")
        val KEY_LAST_SYNCED_EPOCH_MS = longPreferencesKey("last_synced_epoch_ms")
    }
}
