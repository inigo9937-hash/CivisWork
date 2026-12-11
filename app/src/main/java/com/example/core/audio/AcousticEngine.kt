package com.example.core.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class AudioInputMode(val label: String) {
    SIMULATOR_CALM("Simulador Calma"),
    SIMULATOR_MEDIUM("Simulador Medio"),
    SIMULATOR_HOSTILE("Simulador Hostil"),
    REMOTE_SATELLITE("Nodo Satélite"),
    LOCAL_MIC("Micrófono Real")
}

enum class TrafficZone {
    GREEN,
    AMBER,
    RED
}

enum class HarmonicToneKind {
    BOWL_432HZ,
    CHIME,
    GREEN_FANFARE,
    DISCRETE_DESK,
    FAKE_CALL_RING
}

enum class AmbientTrackKind(val label: String) {
    HARMONY_432("Armonía 432 Hz"),
    SOFT_RAIN_BOWL("Lluvia & Cuenco"),
    PENTATONIC_528("Brisa 528 Hz")
}

data class AcousticTelemetryState(
    val inputMode: AudioInputMode = AudioInputMode.SIMULATOR_CALM,
    val currentDb: Double = 48.0,
    val peakDb: Int = 52,
    val zone: TrafficZone = TrafficZone.GREEN,
    val calmStreakSec: Int = 18,
    val calmRatioPct: Int = 92,
    val screamSurgeDetected: Boolean = false,
    val micStatusNote: String = "Cero grabación · Procesado RAM local",
    val thresholdDb: Int = 72,
    val hysteresisSec: Int = 4,
    val remoteDb: Int = 51,
    val remoteSourceNode: String = "SAT-PATIO-01",
    val remoteStimulusKind: String = "NORMAL",
    val autoRelaxMusicEnabled: Boolean = true,
    val relaxMusicPlaying: Boolean = false,
    val relaxMusicAutoTriggered: Boolean = false,
    val selectedAmbientTrack: AmbientTrackKind = AmbientTrackKind.HARMONY_432,
    val relaxActivationCount: Int = 0
)

class AcousticEngine(private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(AcousticTelemetryState())
    val state: StateFlow<AcousticTelemetryState> = _state.asStateFlow()

    private var emaDb = 48.0
    private var overThresholdSec = 0.0
    private var calmStreakAccumulator = 18.0
    private var greenRecoverySec = 0.0
    private var totalSamples = 20
    private var calmSamples = 19

    private var loopJob: Job? = null
    private var micJob: Job? = null
    private var relaxJob: Job? = null
    private var audioRecord: AudioRecord? = null

    @Volatile
    private var latestMicDb: Double = 48.0

    @Volatile
    private var latestMicSurge: Boolean = false

    @Volatile
    private var activeTrackKind: AmbientTrackKind = AmbientTrackKind.HARMONY_432

    init {
        startTicker()
    }

    fun updateConfig(
        thresholdDb: Int,
        hysteresisSec: Int,
        remoteDb: Int? = null,
        remoteSourceNode: String? = null,
        remoteStimulusKind: String? = null
    ) {
        _state.update { cur ->
            cur.copy(
                thresholdDb = thresholdDb,
                hysteresisSec = hysteresisSec,
                remoteDb = remoteDb ?: cur.remoteDb,
                remoteSourceNode = remoteSourceNode ?: cur.remoteSourceNode,
                remoteStimulusKind = remoteStimulusKind ?: cur.remoteStimulusKind
            )
        }
    }

    fun setAutoRelaxMusicEnabled(enabled: Boolean) {
        _state.update { it.copy(autoRelaxMusicEnabled = enabled) }
        if (!enabled && _state.value.relaxMusicPlaying && _state.value.relaxMusicAutoTriggered) {
            stopRelaxingMusic()
        }
    }

    fun selectAmbientTrack(kind: AmbientTrackKind) {
        activeTrackKind = kind
        _state.update { it.copy(selectedAmbientTrack = kind) }
    }

    fun toggleManualRelaxingMusic() {
        if (_state.value.relaxMusicPlaying) {
            stopRelaxingMusic()
        } else {
            startRelaxingMusic(autoTriggered = false)
        }
    }

    fun startRelaxingMusic(autoTriggered: Boolean) {
        if (_state.value.relaxMusicPlaying && relaxJob?.isActive == true) {
            return
        }
        relaxJob?.cancel()
        activeTrackKind = _state.value.selectedAmbientTrack
        _state.update {
            it.copy(
                relaxMusicPlaying = true,
                relaxMusicAutoTriggered = autoTriggered,
                relaxActivationCount = if (autoTriggered) it.relaxActivationCount + 1 else it.relaxActivationCount
            )
        }

        relaxJob = scope.launch(Dispatchers.IO) {
            var track: AudioTrack? = null
            try {
                val sampleRate = 22050
                val chunkSamples = 2048
                val minBufBytes = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(chunkSamples * 2)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufBytes * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()

                val pcm = ShortArray(chunkSamples)
                var sampleIndex = 0L
                var rainState1 = 0.0
                var rainState2 = 0.0

                // Gentle pentatonic frequencies tuned softly for calm room regulation
                val harmonyNotes = doubleArrayOf(216.0, 270.0, 324.0, 432.0)
                val pentatonic528 = doubleArrayOf(264.0, 330.0, 396.0, 528.0)

                while (isActive && _state.value.relaxMusicPlaying) {
                    val mode = activeTrackKind
                    for (i in 0 until chunkSamples) {
                        val t = (sampleIndex + i).toDouble() / sampleRate
                        // Soft 2-second fade-in + slow 8-second breathing amplitude envelope
                        val fadeIn = min(1.0, t / 2.0)
                        val breathEnv = 0.72 + 0.28 * sin(2.0 * PI * 0.125 * t)

                        val sample = when (mode) {
                            AmbientTrackKind.HARMONY_432 -> {
                                val chordShift = if (((t / 6.0).toInt() % 2) == 0) 1.0 else 1.12246
                                val pad = harmonyNotes.indices.sumOf { idx ->
                                    val freq = harmonyNotes[idx] * if (idx > 1) chordShift else 1.0
                                    val weight = 0.28 / (idx + 1)
                                    sin(2.0 * PI * freq * t) * weight
                                }
                                pad * 0.20
                            }
                            AmbientTrackKind.SOFT_RAIN_BOWL -> {
                                val white = (Random.nextDouble() * 2.0 - 1.0)
                                rainState1 = rainState1 * 0.94 + white * 0.06
                                rainState2 = rainState2 * 0.86 + rainState1 * 0.14
                                val cycle = t % 5.0
                                val bowlEnv = exp(-cycle * 0.9)
                                val bowl = (sin(2.0 * PI * 432.0 * t) * 0.65 + sin(2.0 * PI * 648.0 * t) * 0.25) * bowlEnv
                                (rainState2 * 0.35) + (bowl * 0.12)
                            }
                            AmbientTrackKind.PENTATONIC_528 -> {
                                val step = ((t / 2.5).toInt()) % pentatonic528.size
                                val localT = t % 2.5
                                val noteEnv = exp(-localT * 1.1)
                                val drone = sin(2.0 * PI * 132.0 * t) * 0.35 + sin(2.0 * PI * 198.0 * t) * 0.22
                                val chime = sin(2.0 * PI * pentatonic528[step] * t) * 0.35 * noteEnv
                                (drone + chime) * 0.19
                            }
                        }

                        val finalWave = (sample * fadeIn * breathEnv).coerceIn(-0.9, 0.9)
                        pcm[i] = (finalWave * Short.MAX_VALUE).toInt().toShort()
                    }
                    sampleIndex += chunkSamples
                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Throwable) {
                // Ignore playback hardware errors on headless/emulated environments while keeping UI state responsive
                while (isActive && _state.value.relaxMusicPlaying) {
                    delay(400)
                }
            } finally {
                try {
                    track?.pause()
                    track?.flush()
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun stopRelaxingMusic() {
        relaxJob?.cancel()
        relaxJob = null
        _state.update {
            it.copy(
                relaxMusicPlaying = false,
                relaxMusicAutoTriggered = false
            )
        }
    }

    fun switchMode(mode: AudioInputMode, hasRecordPermission: Boolean) {
        if (mode == AudioInputMode.LOCAL_MIC) {
            if (hasRecordPermission) {
                startLocalMic()
            } else {
                stopLocalMic()
                _state.update {
                    it.copy(
                        inputMode = AudioInputMode.REMOTE_SATELLITE,
                        micStatusNote = "Sin permiso de micro · Modo Nodo Satélite activo"
                    )
                }
            }
            return
        }

        stopLocalMic()
        _state.update {
            val note = when (mode) {
                AudioInputMode.REMOTE_SATELLITE ->
                    "Recibiendo telemetría dB desde ${it.remoteSourceNode} (Monitor sin micrófono)"
                else -> "Simulador acústico activo · 100% RAM local (0 bytes grabados)"
            }
            it.copy(inputMode = mode, micStatusNote = note)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocalMic() {
        stopLocalMic()
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            _state.update {
                it.copy(
                    inputMode = AudioInputMode.SIMULATOR_CALM,
                    micStatusNote = "Hardware de audio no disponible · Simulador local activo"
                )
            }
            return
        }

        try {
            val record = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                max(minBuf, 2048)
            )
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                _state.update {
                    it.copy(
                        inputMode = AudioInputMode.SIMULATOR_CALM,
                        micStatusNote = "Micrófono ocupado · Simulador local activo"
                    )
                }
                return
            }

            audioRecord = record
            record.startRecording()
            _state.update {
                it.copy(
                    inputMode = AudioInputMode.LOCAL_MIC,
                    micStatusNote = "Micrófono local activo · Filtro RAM vocal · 0 bytes guardados"
                )
            }

            micJob = scope.launch(Dispatchers.Default) {
                val buf = ShortArray(1024)
                var prevX = 0.0
                var prevY = 0.0
                while (isActive && audioRecord != null) {
                    val read = record.read(buf, 0, buf.size)
                    if (read > 0) {
                        var sumSq = 0.0
                        var zeroCrossings = 0
                        var prevSign = buf[0] >= 0
                        for (i in 0 until read) {
                            val x = buf[i] / 32768.0
                            val hp = 0.85 * (prevY + x - prevX)
                            prevX = x
                            prevY = hp
                            sumSq += hp * hp
                            val sign = hp >= 0.0
                            if (sign != prevSign) {
                                zeroCrossings++
                                prevSign = sign
                            }
                        }
                        val rms = sqrt(sumSq / read)
                        val db = if (rms > 1e-5) {
                            min(98.0, max(36.0, 92.0 + 20.0 * (ln(rms) / ln(10.0))))
                        } else {
                            36.0
                        }
                        latestMicDb = db
                        val zcrRatio = zeroCrossings.toDouble() / read
                        latestMicSurge = db > (_state.value.thresholdDb + 5) && zcrRatio > 0.14
                    }
                    delay(120)
                }
            }
        } catch (_: Throwable) {
            stopLocalMic()
            _state.update {
                it.copy(
                    inputMode = AudioInputMode.SIMULATOR_CALM,
                    micStatusNote = "Fallback seguro a Simulador · 0% grabación"
                )
            }
        }
    }

    fun stopLocalMic() {
        micJob?.cancel()
        micJob = null
        try {
            audioRecord?.stop()
        } catch (_: Throwable) {
        }
        try {
            audioRecord?.release()
        } catch (_: Throwable) {
        }
        audioRecord = null
    }

    private fun startTicker() {
        loopJob?.cancel()
        loopJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                val snap = _state.value
                val tSec = System.currentTimeMillis() / 1000.0
                var rawDb = 48.0
                var surge = false

                when (snap.inputMode) {
                    AudioInputMode.LOCAL_MIC -> {
                        rawDb = latestMicDb
                        surge = latestMicSurge
                    }
                    AudioInputMode.REMOTE_SATELLITE -> {
                        rawDb = snap.remoteDb + (Random.nextDouble() * 2.2 - 1.1)
                        surge = snap.remoteStimulusKind == "SCREAM_ALERT" ||
                            snap.remoteStimulusKind == "TONE_SURGE"
                    }
                    AudioInputMode.SIMULATOR_CALM -> {
                        rawDb = max(
                            39.0,
                            snap.thresholdDb - 18 + sin(tSec / 1.6) * 3.5 + (Random.nextDouble() * 3.0 - 1.5)
                        )
                    }
                    AudioInputMode.SIMULATOR_MEDIUM -> {
                        rawDb = snap.thresholdDb - 3 + sin(tSec / 1.1) * 4.5 + (Random.nextDouble() * 4.0 - 2.0)
                    }
                    AudioInputMode.SIMULATOR_HOSTILE -> {
                        rawDb = snap.thresholdDb + 12 + sin(tSec / 0.65) * 5.0 + Random.nextDouble() * 4.0
                        surge = rawDb > snap.thresholdDb + 13
                    }
                }

                emaDb = emaDb * 0.68 + rawDb * 0.32
                val rounded = (emaDb * 10.0).roundToInt() / 10.0

                totalSamples += 1
                if (rounded <= snap.thresholdDb) {
                    calmSamples += 1
                    overThresholdSec = max(0.0, overThresholdSec - 0.5)
                    calmStreakAccumulator += 0.5
                } else {
                    overThresholdSec += 0.5
                }

                val nextZone = when {
                    rounded > snap.thresholdDb + 4 &&
                        (overThresholdSec >= snap.hysteresisSec || surge) -> {
                        calmStreakAccumulator = 0.0
                        TrafficZone.RED
                    }
                    rounded > snap.thresholdDb - 5 -> TrafficZone.AMBER
                    else -> TrafficZone.GREEN
                }

                val ratio = ((calmSamples.toDouble() / totalSamples) * 100.0).roundToInt().coerceIn(0, 100)

                // Auto-activate relaxing music when acoustic limit is exceeded (RED zone)
                if (nextZone == TrafficZone.RED) {
                    greenRecoverySec = 0.0
                    if (snap.autoRelaxMusicEnabled && !snap.relaxMusicPlaying) {
                        startRelaxingMusic(autoTriggered = true)
                    }
                } else if (nextZone == TrafficZone.GREEN) {
                    greenRecoverySec += 0.5
                    if (snap.relaxMusicPlaying && snap.relaxMusicAutoTriggered && greenRecoverySec >= 3.5) {
                        stopRelaxingMusic()
                    }
                } else {
                    greenRecoverySec = 0.0
                }

                _state.update { cur ->
                    cur.copy(
                        currentDb = rounded,
                        peakDb = max(cur.peakDb, rounded.roundToInt()),
                        zone = nextZone,
                        calmStreakSec = calmStreakAccumulator.toInt(),
                        calmRatioPct = ratio,
                        screamSurgeDetected = surge
                    )
                }

                delay(500)
            }
        }
    }

    fun playHarmonicTone(kind: HarmonicToneKind) {
        scope.launch(Dispatchers.IO) {
            try {
                val sampleRate = 22050
                val notes: List<Triple<Double, Double, Double>> = when (kind) {
                    HarmonicToneKind.BOWL_432HZ -> listOf(
                        Triple(432.0, 0.0, 1.8),
                        Triple(864.0, 0.0, 1.4),
                        Triple(1296.0, 0.0, 1.0)
                    )
                    HarmonicToneKind.GREEN_FANFARE -> listOf(
                        Triple(523.25, 0.0, 0.55),
                        Triple(659.25, 0.08, 0.55),
                        Triple(783.99, 0.16, 0.60),
                        Triple(987.77, 0.24, 0.65),
                        Triple(1046.5, 0.32, 0.85)
                    )
                    HarmonicToneKind.CHIME -> listOf(
                        Triple(523.25, 0.0, 0.5),
                        Triple(659.25, 0.09, 0.5),
                        Triple(783.99, 0.18, 0.55),
                        Triple(1046.5, 0.27, 0.7)
                    )
                    HarmonicToneKind.DISCRETE_DESK -> listOf(
                        Triple(440.0, 0.0, 0.4),
                        Triple(554.37, 0.16, 0.5)
                    )
                    HarmonicToneKind.FAKE_CALL_RING -> listOf(
                        Triple(440.0, 0.0, 0.35),
                        Triple(480.0, 0.0, 0.35),
                        Triple(440.0, 0.45, 0.35),
                        Triple(480.0, 0.45, 0.35)
                    )
                }

                val totalSec = notes.maxOf { it.second + it.third }
                val totalSamples = (totalSec * sampleRate).toInt()
                val pcm = ShortArray(totalSamples)

                for ((freq, startSec, durSec) in notes) {
                    val startIdx = (startSec * sampleRate).toInt()
                    val endIdx = min(totalSamples, ((startSec + durSec) * sampleRate).toInt())
                    for (i in startIdx until endIdx) {
                        val t = (i - startIdx).toDouble() / sampleRate
                        val env = exp(-t * 3.2)
                        val wave = sin(2.0 * PI * freq * t) * 0.22 * env
                        val mixed = pcm[i] + (wave * Short.MAX_VALUE).toInt()
                        pcm[i] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                delay((totalSec * 1000).toLong() + 150)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore audio playback errors on headless environments
            }
        }
    }

    fun release() {
        loopJob?.cancel()
        stopRelaxingMusic()
        stopLocalMic()
    }
}
