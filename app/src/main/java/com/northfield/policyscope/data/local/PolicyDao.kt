package com.northfield.policyscope.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PolicyDao {
    @Query("SELECT * FROM policies ORDER BY updatedAtEpochMs DESC")
    fun observePolicies(): Flow<List<PolicyEntity>>

    @Query("SELECT * FROM policies ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllPolicies(): List<PolicyEntity>

    @Query("SELECT COUNT(*) FROM policies")
    suspend fun countPolicies(): Int

    @Upsert
    suspend fun upsertPolicy(entity: PolicyEntity)

    @Upsert
    suspend fun upsertPolicies(entities: List<PolicyEntity>)

    @Query("DELETE FROM policies WHERE id = :policyId")
    suspend fun deletePolicyById(policyId: String)

    @Query("SELECT * FROM saved_scenarios ORDER BY updatedAtEpochMs DESC")
    fun observeScenarios(): Flow<List<ClaimScenarioEntity>>

    @Upsert
    suspend fun upsertScenario(scenario: ClaimScenarioEntity)
}
