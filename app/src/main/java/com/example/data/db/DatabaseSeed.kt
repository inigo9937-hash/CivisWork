package com.example.data.db

object DatabaseSeed {
    suspend fun ensureSeeded(dao: CivisWorkDao) {
        if (dao.getZoneCount() > 0) return

        dao.insertZones(
            listOf(
                WorkplaceZoneEntity("ws-biz-1", "Mostrador Atención Ciudadana", "front_desk", 68),
                WorkplaceZoneEntity("ws-biz-2", "Sala Reuniones Dirección", "meeting_room", 65),
                WorkplaceZoneEntity("ws-biz-3", "Oficina Abierta RRHH", "open_office", 62)
            )
        )

        dao.insertIncidents(
            listOf(
                PrlIncidentEntity(
                    id = "inc-biz-1",
                    zoneName = "Mostrador Atención Ciudadana",
                    occurredAt = "2026-12-03 10:18",
                    channel = "speech_keyword",
                    category = "Descalificación verbal en ventanilla (RAM purgada · 0 texto)",
                    severity = 3,
                    peakDb = 83,
                    protocolAction = "Activación automática de aviso disuasorio OIT C190 + Presencia de apoyo"
                ),
                PrlIncidentEntity(
                    id = "inc-biz-2",
                    zoneName = "Sala Reuniones Dirección",
                    occurredAt = "2026-12-02 17:05",
                    channel = "acoustic",
                    category = "Tono intimidatorio / gritos sostenidos en reunión (NTP 854)",
                    severity = 2,
                    peakDb = 79,
                    protocolAction = "Pausa reglamentaria de 60s + Recordatorio comunicación respetuosa"
                ),
                PrlIncidentEntity(
                    id = "inc-biz-3",
                    zoneName = "Oficina Abierta RRHH",
                    occurredAt = "2026-12-02 12:40",
                    channel = "text_chat",
                    category = "Coacción horaria / agresividad pasiva neutralizada antes de envío",
                    severity = 2,
                    peakDb = null,
                    protocolAction = "Reescrito con Copiloto Asertivo CNV (Prevención primaria Mobbing)"
                )
            )
        )

        dao.insertHealthyTeams(
            listOf(
                HealthyTeamEntity(
                    id = "team-biz-1",
                    teamName = "Atención Ciudadana Planta Baja",
                    departmentName = "Ayuntamiento · Servicios Sociales",
                    greenRecognitions = 15,
                    calmStreaks = 18,
                    fairPlayScore = 237,
                    badgeLevel = "🟢 Equipo Saludable ENWHP"
                ),
                HealthyTeamEntity(
                    id = "team-biz-2",
                    teamName = "Comité Técnico & RRHH",
                    departmentName = "Sede Central",
                    greenRecognitions = 12,
                    calmStreaks = 14,
                    fairPlayScore = 190,
                    badgeLevel = "🥇 Liderazgo Asertivo"
                ),
                HealthyTeamEntity(
                    id = "team-biz-3",
                    teamName = "Unidad Prevención y Mediación",
                    departmentName = "Área Organización Interna",
                    greenRecognitions = 10,
                    calmStreaks = 11,
                    fairPlayScore = 155,
                    badgeLevel = "🥇 Liderazgo Asertivo"
                )
            )
        )

        dao.insertSatellites(
            listOf(
                PrlSatelliteEntity("SAT-MOSTRADOR-01", "Nodo Cabina 2 (Con Mampara)", "Atención Social Planta Baja", 52, "NORMAL", "10:30"),
                PrlSatelliteEntity("SAT-DESPACHO-02", "Nodo Sala Reuniones B", "Planta 2 Dirección", 49, "NORMAL", "10:29")
            )
        )
    }
}
