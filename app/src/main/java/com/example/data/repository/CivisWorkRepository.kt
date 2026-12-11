package com.example.data.repository

import com.example.data.db.CivisWorkDao
import com.example.data.db.DatabaseSeed
import com.example.data.db.PrlIncidentEntity
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

class CivisWorkRepository(private val dao: CivisWorkDao) {
    val zones = dao.observeZones()
    val incidents = dao.observeIncidents()
    val healthyTeams = dao.observeHealthyTeams()
    val satellites = dao.observeSatellites()

    suspend fun initSeed() {
        DatabaseSeed.ensureSeeded(dao)
    }

    private fun nowStamp(): String =
        LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

    suspend fun recordIncident(
        zoneName: String,
        channel: String,
        category: String,
        severity: Int,
        peakDb: Int?,
        protocolAction: String
    ) {
        val safeChannel = if (channel in listOf("acoustic", "speech_keyword", "text_chat", "silent_sos")) channel else "acoustic"
        dao.insertIncident(
            PrlIncidentEntity(
                id = "inc-${UUID.randomUUID().toString().take(8)}",
                zoneName = zoneName.take(90),
                occurredAt = nowStamp(),
                channel = safeChannel,
                category = category.take(140),
                severity = severity.coerceIn(1, 3),
                peakDb = peakDb,
                protocolAction = protocolAction.take(160)
            )
        )
    }

    suspend fun clearIncidents() {
        dao.clearIncidents()
    }

    suspend fun awardHealthyTeam(teamId: String, points: Int) {
        val team = dao.getHealthyTeam(teamId) ?: return
        val newScore = team.fairPlayScore + points.coerceIn(1, 30)
        val newBadge = if (newScore >= 200) "🟢 Equipo Saludable ENWHP" else "🥇 Liderazgo Asertivo"
        dao.updateHealthyTeam(
            team.copy(
                greenRecognitions = team.greenRecognitions + 1,
                fairPlayScore = newScore,
                badgeLevel = newBadge
            )
        )
    }

    suspend fun triggerSatelliteStimulus(
        nodeCode: String,
        db: Int,
        stimulus: String,
        zoneLocation: String,
        autoLog: Boolean
    ) {
        val hhmmss = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
        dao.updateSatellite(nodeCode, db, stimulus, hhmmss)
        if (autoLog && db >= 80) {
            recordIncident(
                zoneName = zoneLocation,
                channel = "acoustic",
                category = "Pico hostil / gritos ($db dB) detectado por Nodo Satélite $nodeCode",
                severity = if (db >= 84) 3 else 2,
                peakDb = db,
                protocolAction = "Aviso disuasorio OIT C190 + Despacho de acompañamiento preventivo"
            )
        }
    }
}
