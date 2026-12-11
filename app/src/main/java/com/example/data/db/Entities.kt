package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workplace_zones")
data class WorkplaceZoneEntity(
    @PrimaryKey val id: String,
    val name: String,
    val zoneType: String, // "front_desk" | "meeting_room" | "open_office"
    val thresholdDb: Int
)

@Entity(tableName = "prl_incidents")
data class PrlIncidentEntity(
    @PrimaryKey val id: String,
    val zoneName: String,
    val occurredAt: String,
    val channel: String, // "acoustic" | "speech_keyword" | "text_chat" | "silent_sos"
    val category: String,
    val severity: Int,
    val peakDb: Int?,
    val protocolAction: String
)

@Entity(tableName = "healthy_teams")
data class HealthyTeamEntity(
    @PrimaryKey val id: String,
    val teamName: String,
    val departmentName: String,
    val greenRecognitions: Int,
    val calmStreaks: Int,
    val fairPlayScore: Int,
    val badgeLevel: String
)

@Entity(tableName = "prl_satellites")
data class PrlSatelliteEntity(
    @PrimaryKey val code: String,
    val name: String,
    val location: String,
    val lastDb: Int,
    val stimulus: String,
    val updatedAt: String
)
