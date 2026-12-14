package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.audio.AcousticTelemetryState
import com.example.core.audio.AudioInputMode
import com.example.core.audio.TrafficZone
import com.example.data.db.PrlIncidentEntity
import com.example.data.db.WorkplaceZoneEntity
import com.example.ui.components.AcousticArcGauge
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.PrlHeroBanner
import com.example.ui.theme.BrandColors
import com.example.ui.viewmodel.CivisWorkShieldState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CivisWorkShieldScreen(
    acoustic: AcousticTelemetryState,
    shieldState: CivisWorkShieldState,
    zones: List<WorkplaceZoneEntity>,
    incidents: List<PrlIncidentEntity>,
    onSelectZone: (WorkplaceZoneEntity) -> Unit,
    onSwitchAcousticMode: (AudioInputMode, Boolean) -> Unit,
    onThresholdChange: (Int) -> Unit,
    onStartMicroPause: () -> Unit,
    onTogglePrlSignConfirmed: (Boolean) -> Unit,
    onToggleEphemeralShield: () -> Unit,
    onProcessUtterance: (String) -> Unit,
    onToggleSilentSos: () -> Unit,
    onShowNotice: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var utteranceInput by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSwitchAcousticMode(AudioInputMode.LOCAL_MIC, granted)
    }

    val zoneColor = when (acoustic.zone) {
        TrafficZone.GREEN -> BrandColors.SemVerdeBd
        TrafficZone.AMBER -> BrandColors.SemNaranjaBd
        TrafficZone.RED -> BrandColors.SemRojoBd
    }

    val standardDisuasionText =
        "Protocolo OIT C190 activo: Estoy aquí para ayudarle con su gestión, pero necesitamos mantener un trato respetuoso para continuar la atención en mostrador."

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PrlHeroBanner(
                    badge = "CIVISWORK® · ANTI-MOBBING & PRL",
                    title = "Escudo Psicosocial y Atención Pública",
                    subtitle = "Detección efímera en RAM (NTP 854 / ITSS 104-2021) y protocolo ante violencia externa en mostrador (OIT C190).",
                    gradientStart = BrandColors.BlueEnterpriseDark,
                    gradientEnd = BrandColors.BlueEnterprise,
                    privacyPill = "RAM Purgada · 0 Texto"
                )

                // Workplace Zone Selector
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandColors.BorderLight)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Puesto / Zona PRL Activa",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrandColors.Slate900
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            zones.forEach { zone ->
                                val selected = zone.id == shieldState.selectedZoneId
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectZone(zone) },
                                    label = { Text("${zone.name} (${zone.thresholdDb} dB)") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("zone_chip_${zone.id}")
                                )
                            }
                        }
                    }
                }

                // KPI Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricTile(
                        label = "Mostrador dB",
                        value = "${acoustic.currentDb.toInt()} dB",
                        caption = "Umbral ${acoustic.thresholdDb} dB · Pico ${acoustic.peakDb} dB",
                        accentColor = zoneColor,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricTile(
                        label = "Alertas ITSS",
                        value = "${incidents.size}",
                        caption = "Registros estadísticos anónimos",
                        accentColor = BrandColors.BlueEnterprise,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Silent SOS Card (OIT C190)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (shieldState.silentSosActive) BrandColors.SemRojoBg else Color.White
                    ),
                    border = BorderStroke(
                        1.5.dp,
                        if (shieldState.silentSosActive) BrandColors.SemRojoBd else BrandColors.BorderLight
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "SOS Silencioso de mostrador",
                                tint = if (shieldState.silentSosActive) BrandColors.SemRojoTx else BrandColors.BlueEnterprise
                            )
                            Text(
                                text = "Mostrador SOS Silencioso (OIT C190)",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (shieldState.silentSosActive) BrandColors.SemRojoTx else BrandColors.Slate900
                            )
                        }
                        Text(
                            text = if (shieldState.silentSosActive) {
                                "ALERTA DISCRETA ACTIVA en ${shieldState.activeZoneName}. Protocolo de acompañamiento PRL y seguridad en curso."
                            } else {
                                "Ante agresión verbal o intimidación en atención presencial (${shieldState.activeZoneName}), solicita apoyo discreto con confirmación háptica sin escalar la tensión."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (shieldState.silentSosActive) BrandColors.SemRojoTx else BrandColors.Slate600
                        )

                        AnimatedVisibility(visible = shieldState.silentSosActive) {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Guión Disuasorio Inmediato:",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BrandColors.SemRojoTx
                                    )
                                    Text(
                                        text = standardDisuasionText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BrandColors.Slate900
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(standardDisuasionText))
                                            onShowNotice("Guión disuasorio OIT C190 copiado")
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Copiar Guión OIT C190")
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = onToggleSilentSos,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (shieldState.silentSosActive) BrandColors.SemRojoTx else BrandColors.SemRojoBd
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("civiswork_silent_sos_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (shieldState.silentSosActive) {
                                    "Cerrar SOS Silencioso en Mostrador"
                                } else {
                                    "Activar SOS Silencioso Discreto"
                                }
                            )
                        }
                    }
                }

                // Ephemeral Verbal Shield in RAM (Opt-In PRL)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandColors.BorderLight)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Escudo verbal efímero",
                                tint = BrandColors.BlueEnterprise
                            )
                            Text(
                                text = "Escudo Verbal Efímero en RAM (Opt-In PRL)",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandColors.Slate900
                            )
                        }

                        Surface(
                            color = BrandColors.Slate100,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Checkbox(
                                    checked = shieldState.prlSignConfirmed,
                                    onCheckedChange = onTogglePrlSignConfirmed,
                                    modifier = Modifier.testTag("prl_sign_checkbox")
                                )
                                Text(
                                    text = "Confirmo Cartel Informativo PRL/RGPD visible en zona de trabajo (0% grabación).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BrandColors.Slate900
                                )
                            }
                        }

                        Button(
                            onClick = onToggleEphemeralShield,
                            enabled = shieldState.prlSignConfirmed,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (shieldState.shieldActive) BrandColors.TealHealthy else BrandColors.BlueEnterprise
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("toggle_ephemeral_shield_button")
                        ) {
                            Icon(
                                imageVector = if (shieldState.shieldActive) Icons.Default.CheckCircle else Icons.Default.Security,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (shieldState.shieldActive) "Escudo RAM Activo" else "Activar Escudo RAM"
                            )
                        }

                        Surface(
                            color = if (shieldState.shieldActive) BrandColors.SemVerdeBg else BrandColors.BlueEnterpriseSoft,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = shieldState.lastStatusNote,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (shieldState.shieldActive) BrandColors.SemVerdeTx else BrandColors.BlueEnterpriseDark,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        OutlinedTextField(
                            value = utteranceInput,
                            onValueChange = { utteranceInput = it },
                            label = { Text("Evaluar expresión verbal transitoria en RAM") },
                            placeholder = { Text("Ej. expresión evaluada y purgada en <50 ms...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ephemeral_utterance_input"),
                            minLines = 2
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val presets = listOf(
                                "Test Humillación" to "Eres un inútil e incapaz, siempre igual.",
                                "Test Coacción" to "Hazlo hoy sí o sí o atente a las consecuencias.",
                                "Test Violencia Externa" to "Sois unos vagos e impresentables, quiero tu nombre ya.",
                                "Test Neutro" to "Revisemos juntos el expediente para completarlo hoy."
                            )
                            presets.forEach { (label, phrase) ->
                                OutlinedButton(
                                    onClick = { utteranceInput = phrase },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(label)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (utteranceInput.isNotBlank()) {
                                    onProcessUtterance(utteranceInput)
                                    utteranceInput = ""
                                }
                            },
                            enabled = shieldState.prlSignConfirmed && utteranceInput.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("analyze_purge_ram_button")
                        ) {
                            Text("Clasificar y Purgar de RAM (<50ms)")
                        }
                    }
                }

                // Acoustic Room Monitor Card with Arc Gauge & Micro-Pause
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandColors.BorderLight)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = "Monitor acústico de sala",
                                tint = zoneColor
                            )
                            Text(
                                text = "Monitor Acústico de Sala PRL",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandColors.Slate900
                            )
                        }

                        AcousticArcGauge(
                            currentDb = acoustic.currentDb,
                            thresholdDb = acoustic.thresholdDb,
                            zone = acoustic.zone
                        )

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Ajustar umbral preventivo",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BrandColors.Slate900
                                )
                                Text(
                                    text = "${acoustic.thresholdDb} dB",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BrandColors.BlueEnterprise
                                )
                            }
                            Slider(
                                value = acoustic.thresholdDb.toFloat(),
                                onValueChange = { onThresholdChange(it.roundToInt()) },
                                valueRange = 55f..85f,
                                modifier = Modifier.testTag("threshold_slider")
                            )
                        }

                        Text(
                            text = acoustic.micStatusNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandColors.Slate600
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = acoustic.inputMode == AudioInputMode.SIMULATOR_CALM,
                                onClick = { onSwitchAcousticMode(AudioInputMode.SIMULATOR_CALM, false) },
                                label = { Text("Calma") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("mode_calm_chip")
                            )
                            FilterChip(
                                selected = acoustic.inputMode == AudioInputMode.SIMULATOR_HOSTILE,
                                onClick = { onSwitchAcousticMode(AudioInputMode.SIMULATOR_HOSTILE, false) },
                                label = { Text("Tensión / Gritos") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("mode_hostile_chip")
                            )
                            FilterChip(
                                selected = acoustic.inputMode == AudioInputMode.LOCAL_MIC,
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        onSwitchAcousticMode(AudioInputMode.LOCAL_MIC, true)
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "Activar micrófono RAM"
                                    )
                                },
                                label = { Text("Micrófono RAM") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("mode_mic_chip")
                            )
                        }

                        OutlinedButton(
                            onClick = onStartMicroPause,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("start_micropause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SelfImprovement,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Iniciar Pausa Desescalada 60s (NTP 854)")
                        }
                    }
                }
            }
        }

        if (shieldState.hits.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                ) {
                    Text(
                        text = "Clasificaciones Efímeras Purgadas de RAM",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandColors.Slate900,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
            items(shieldState.hits) { hit ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandColors.SemNaranjaBd)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = hit.categoryCode.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = BrandColors.SemNaranjaTx
                            )
                            Text(
                                text = "${hit.timestamp} · ${hit.purgedChars} chars purgados",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandColors.Slate600
                            )
                        }
                        Text(
                            text = hit.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandColors.Slate900
                        )
                    }
                }
            }
        }
    }
}
