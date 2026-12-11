package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.AcousticEngine
import com.example.core.audio.AcousticTelemetryState
import com.example.core.audio.AudioInputMode
import com.example.core.audio.HarmonicToneKind
import com.example.core.nlp.AntiMobbingAnalyzer
import com.example.core.nlp.CnvRewriteResult
import com.example.data.db.AppDatabase
import com.example.data.db.HealthyTeamEntity
import com.example.data.db.PrlIncidentEntity
import com.example.data.db.PrlSatelliteEntity
import com.example.data.db.WorkplaceZoneEntity
import com.example.data.repository.CivisWorkRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class EphemeralSpeechHit(
    val timestamp: String,
    val categoryCode: String,
    val label: String,
    val severity: Int,
    val purgedChars: Int
)

data class CivisWorkShieldState(
    val shieldActive: Boolean = false,
    val prlSignConfirmed: Boolean = false,
    val silentSosActive: Boolean = false,
    val selectedZoneId: String = "ws-biz-1",
    val activeZoneName: String = "Mostrador Atención Ciudadana",
    val lastStatusNote: String = "Inactivo · Requiere cartel informativo PRL/RGPD",
    val hits: List<EphemeralSpeechHit> = emptyList(),
    val lastCnvRewrite: CnvRewriteResult? = null
)

class CivisWorkViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getInstance(application).civisWorkDao()
    private val repository = CivisWorkRepository(dao)
    private val acousticEngine = AcousticEngine(viewModelScope)

    val acousticState: StateFlow<AcousticTelemetryState> = acousticEngine.state

    val zones: StateFlow<List<WorkplaceZoneEntity>> = repository.zones
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val incidents: StateFlow<List<PrlIncidentEntity>> = repository.incidents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val healthyTeams: StateFlow<List<HealthyTeamEntity>> = repository.healthyTeams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val satellites: StateFlow<List<PrlSatelliteEntity>> = repository.satellites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _shieldState = MutableStateFlow(CivisWorkShieldState())
    val shieldState: StateFlow<CivisWorkShieldState> = _shieldState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        acousticEngine.updateConfig(thresholdDb = 68, hysteresisSec = 4)
        acousticEngine.setAutoRelaxMusicEnabled(false)
        viewModelScope.launch {
            repository.initSeed()
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun postNotice(msg: String) {
        _snackbarMessage.value = msg
    }

    fun selectZone(zone: WorkplaceZoneEntity) {
        _shieldState.update {
            it.copy(selectedZoneId = zone.id, activeZoneName = zone.name)
        }
        acousticEngine.updateConfig(thresholdDb = zone.thresholdDb, hysteresisSec = 4)
        postNotice("Zona PRL activa: ${zone.name} (Umbral ${zone.thresholdDb} dB)")
    }

    fun switchAcousticMode(mode: AudioInputMode, hasRecordPermission: Boolean) {
        acousticEngine.switchMode(mode, hasRecordPermission)
    }

    fun togglePrlSignConfirmed(confirmed: Boolean) {
        _shieldState.update {
            it.copy(
                prlSignConfirmed = confirmed,
                shieldActive = if (!confirmed) false else it.shieldActive,
                lastStatusNote = if (confirmed) "Cartel PRL confirmado · Escudo listo" else "Confirme Cartel Informativo PRL/RGPD"
            )
        }
    }

    fun toggleEphemeralShield() {
        val cur = _shieldState.value
        if (!cur.prlSignConfirmed) {
            postNotice("Confirme primero que el Cartel Informativo PRL/RGPD está visible")
            return
        }
        val next = !cur.shieldActive
        _shieldState.update {
            it.copy(
                shieldActive = next,
                lastStatusNote = if (next) "Escudo Verbal Efímero ACTIVO en RAM · 0% audio grabado" else "Escudo detenido · Memoria RAM limpia"
            )
        }
    }

    fun processEphemeralUtterance(transientPhrase: String) {
        val cur = _shieldState.value
        if (!cur.prlSignConfirmed) {
            postNotice("Confirme primero el Cartel Informativo PRL/RGPD")
            return
        }
        val result = AntiMobbingAnalyzer.analyzeWorkplaceText(transientPhrase)
        // Transient phrase is immediately discarded from RAM; only anonymous category statistics are kept
        if (result.flags.isNotEmpty()) {
            val top = result.flags.first()
            val stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
            val hit = EphemeralSpeechHit(stamp, top.category.code, top.label, top.severity, result.purgedCharCount)
            _shieldState.update {
                it.copy(
                    hits = (listOf(hit) + it.hits).take(8),
                    lastStatusNote = "Patrón '${top.category.code}' clasificado · ${result.purgedCharCount} chars purgados de RAM"
                )
            }
            acousticEngine.playHarmonicTone(HarmonicToneKind.DISCRETE_DESK)
            viewModelScope.launch {
                repository.recordIncident(
                    zoneName = cur.activeZoneName,
                    channel = "speech_keyword",
                    category = "${top.label} (RAM purgada · 0 texto)",
                    severity = top.severity,
                    peakDb = acousticState.value.currentDb.toInt(),
                    protocolAction = "Aviso disuasorio OIT C190 + Registro estadístico anónimo"
                )
            }
        } else {
            _shieldState.update {
                it.copy(lastStatusNote = "Frase neutra descartada en RAM (${result.purgedCharCount} chars purgados · 0 registros)")
            }
        }
    }

    fun analyzeAndRewriteCnv(draftText: String) {
        val rewrite = AntiMobbingAnalyzer.rewriteToCnv(draftText)
        _shieldState.update { it.copy(lastCnvRewrite = rewrite) }
        if (rewrite.analysis.severity >= 2) {
            viewModelScope.launch {
                repository.recordIncident(
                    zoneName = "Oficina Abierta RRHH",
                    channel = "text_chat",
                    category = "${rewrite.analysis.dominantCategory.code} neutralizada antes de envío",
                    severity = rewrite.analysis.severity,
                    peakDb = null,
                    protocolAction = "Reescrito con Copiloto Asertivo CNV (Prevención primaria Mobbing)"
                )
            }
        }
    }

    fun toggleSilentSosPrl() {
        val zone = _shieldState.value.activeZoneName
        val next = !_shieldState.value.silentSosActive
        _shieldState.update { it.copy(silentSosActive = next) }
        if (next) {
            viewModelScope.launch {
                repository.recordIncident(
                    zoneName = zone,
                    channel = "silent_sos",
                    category = "Botón SOS Silencioso activado en $zone",
                    severity = 3,
                    peakDb = acousticState.value.currentDb.toInt(),
                    protocolAction = "Despacho inmediato de seguridad/acompañamiento en mostrador"
                )
            }
            postNotice("SOS Silencioso activado en $zone")
        } else {
            postNotice("SOS Silencioso cerrado")
        }
    }

    fun awardHealthyTeam(teamId: String) {
        viewModelScope.launch {
            repository.awardHealthyTeam(teamId, 10)
            acousticEngine.playHarmonicTone(HarmonicToneKind.GREEN_FANFARE)
            postNotice("Reconocimiento Equipo Saludable ENWHP (+10 pts)")
        }
    }

    fun triggerSatelliteStimulus(code: String, db: Int, stimulus: String, location: String) {
        acousticEngine.updateConfig(
            thresholdDb = acousticState.value.thresholdDb,
            hysteresisSec = 4,
            remoteDb = db,
            remoteSourceNode = code,
            remoteStimulusKind = stimulus
        )
        viewModelScope.launch {
            repository.triggerSatelliteStimulus(code, db, stimulus, location, autoLog = true)
            postNotice("Nodo $code: $db dB registrado")
        }
    }

    fun purgeIncidents() {
        viewModelScope.launch {
            repository.clearIncidents()
            postNotice("Registro estadístico purgado (RGPD)")
        }
    }

    override fun onCleared() {
        super.onCleared()
        acousticEngine.release()
    }
}
