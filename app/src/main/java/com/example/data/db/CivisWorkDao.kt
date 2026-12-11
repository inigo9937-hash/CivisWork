package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CivisWorkDao {
    @Query("SELECT * FROM workplace_zones ORDER BY id ASC")
    fun observeZones(): Flow<List<WorkplaceZoneEntity>>

    @Query("SELECT * FROM prl_incidents ORDER BY occurredAt DESC")
    fun observeIncidents(): Flow<List<PrlIncidentEntity>>

    @Query("SELECT * FROM healthy_teams ORDER BY fairPlayScore DESC")
    fun observeHealthyTeams(): Flow<List<HealthyTeamEntity>>

    @Query("SELECT * FROM prl_satellites ORDER BY code ASC")
    fun observeSatellites(): Flow<List<PrlSatelliteEntity>>

    @Query("SELECT COUNT(*) FROM workplace_zones")
    suspend fun getZoneCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZones(items: List<WorkplaceZoneEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncidents(items: List<PrlIncidentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncident(item: PrlIncidentEntity)

    @Query("DELETE FROM prl_incidents")
    suspend fun clearIncidents()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHealthyTeams(items: List<HealthyTeamEntity>)

    @Query("SELECT * FROM healthy_teams WHERE id = :teamId LIMIT 1")
    suspend fun getHealthyTeam(teamId: String): HealthyTeamEntity?

    @Update
    suspend fun updateHealthyTeam(team: HealthyTeamEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSatellites(items: List<PrlSatelliteEntity>)

    @Query("UPDATE prl_satellites SET lastDb = :db, stimulus = :stimulus, updatedAt = :updatedAt WHERE code = :code")
    suspend fun updateSatellite(code: String, db: Int, stimulus: String, updatedAt: String)
}
