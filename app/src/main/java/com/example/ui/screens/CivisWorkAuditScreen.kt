package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.security.PrlAuditSeal
import com.example.core.security.SecurityEngine
import com.example.data.db.HealthyTeamEntity
import com.example.data.db.PrlIncidentEntity
import com.example.data.db.PrlSatelliteEntity
import com.example.ui.components.PrlHeroBanner
import com.example.ui.theme.BrandColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CivisWorkAuditScreen(
    satellites: List<PrlSatelliteEntity>,
    incidents: List<PrlIncidentEntity>,
    healthyTeams: List<HealthyTeamEntity>,
    currentAvgDb: Double,
    onTriggerSatellite: (String, Int, String, String) -> Unit,
    onPurgeIncidents: () -> Unit,
    onShowNotice: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var activeSeal by remember { mutableStateOf<PrlAuditSeal?>(null) }
    var selectedFilter by remember { mutableStateOf("all") }

    val filteredIncidents = remember(incidents, selectedFilter) {
        if (selectedFilter == "all") incidents else incidents.filter { it.channel == selectedFilter }
    }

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
                    badge = "ITSS 104/2021 · OIT C190",
                    title = "Auditoría PRL y Nodos Satélite",
                    subtitle = "Trazabilidad estadística anónima sin almacenamiento de audio ni texto literal para Inspección de Trabajo.",
                    gradientStart = BrandColors.Slate900,
                    gradientEnd = BrandColors.BlueEnterpriseDark,
                    privacyPill = "RGPD Art. 25"
                )

                // RGPD Art. 25 Privacy Guarantee
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = BrandColors.BlueEnterpriseSoft),
                    border = BorderStroke(1.dp, BrandColors.BlueEnterprise)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Garantía RGPD Art. 25 · Privacidad desde el Diseño",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrandColors.BlueEnterpriseDark
                        )
                        Text(
                            text = "0% de audio o texto literal persistido. Cada nodo solo transmite nivel dB y clasificación anónima agregada tras cartel informativo PRL obligatorio.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandColors.Slate900
                        )
                    }
                }

                // PRL Satellite Nodes
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = "Nodos satélite PRL",
                        tint = BrandColors.BlueEnterprise
                    )
                    Text(
                        text = "Nodos Satélite PRL en Centros de Trabajo",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandColors.Slate900
                    )
                }
            }
        }

        items(satellites, key = { it.code }) { node ->
            val isHigh = node.lastDb >= 72
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(
                    1.dp,
                    if (isHigh) BrandColors.SemRojoBd else BrandColors.BorderLight
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${node.name} (${node.code})",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandColors.Slate900
                            )
                            Text(
                                text = "${node.location} · ${node.stimulus} · ${node.updatedAt}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BrandColors.Slate600
                            )
                        }
                        Surface(
                            color = if (isHigh) BrandColors.SemRojoBg else BrandColors.SemVerdeBg,
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Text(
                                text = "${node.lastDb} dB",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isHigh) BrandColors.SemRojoTx else BrandColors.SemVerdeTx,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onTriggerSatellite(node.code, 84, "TONE_SURGE", node.location)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandColors.SemRojoBd),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sat_pulse_${node.code}")
                        ) {
                            Text("Simular Pico Hostil 84 dB")
                        }
                        OutlinedButton(
                            onClick = {
                                onTriggerSatellite(node.code, 50, "NORMAL", node.location)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sat_norm_${node.code}")
                        ) {
                            Text("Normalizar 50 dB")
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val totalScore = healthyTeams.sumOf { it.fairPlayScore }
                            activeSeal = SecurityEngine.signPrlReport(
                                orgName = "CivisWork PRL",
                                avgDb = currentAvgDb,
                                incidentCount = incidents.size,
                                healthyScoreTotal = totalScore
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandColors.BlueEnterprise),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("sign_prl_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sello Técnico PRL")
                    }

                    OutlinedButton(
                        onClick = onPurgeIncidents,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("purge_rgpd_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Purgar RGPD")
                    }
                }

                Text(
                    text = "Registro Estadístico Anónimo PRL / OIT C190 (${filteredIncidents.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = BrandColors.Slate900
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val filters = listOf(
                        "all" to "Todos",
                        "silent_sos" to "SOS",
                        "speech_keyword" to "Voz RAM",
                        "text_chat" to "CNV",
                        "acoustic" to "Acústico"
                    )
                    filters.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        if (filteredIncidents.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandColors.BorderLight)
                ) {
                    Text(
                        text = "Sin incidencias estadísticas para este filtro en el registro PRL.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BrandColors.Slate600,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredIncidents, key = { it.id }) { inc ->
                val sevColor = when (inc.severity) {
                    3 -> BrandColors.SemRojoTx
                    2 -> BrandColors.SemNaranjaTx
                    else -> BrandColors.SemVerdeTx
                }
                val sevBg = when (inc.severity) {
                    3 -> BrandColors.SemRojoBg
                    2 -> BrandColors.SemNaranjaBg
                    else -> BrandColors.SemVerdeBg
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandColors.BorderLight)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = inc.zoneName,
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandColors.Slate900,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(color = sevBg, shape = RoundedCornerShape(99.dp)) {
                                Text(
                                    text = "${inc.occurredAt} · Nv.${inc.severity}" +
                                        (inc.peakDb?.let { " · $it dB" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = sevColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = inc.category,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandColors.Slate900,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Acción: ${inc.protocolAction}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandColors.Slate600
                        )
                    }
                }
            }
        }
    }

    activeSeal?.let { seal ->
        val totalScore = healthyTeams.sumOf { it.fairPlayScore }
        val reportText = buildString {
            appendLine("ACTA TÉCNICA ESTADÍSTICA PRL · CIVISWORK")
            appendLine("Normativa: NTP 854 INSST · ITSS 104/2021 · Convenio 190 OIT · RGPD Art. 25")
            appendLine("Fecha de emisión: ${seal.issuedDate}")
            appendLine("Sello HMAC-SHA256: ${seal.sealCode}")
            appendLine("Huella SHA-256: ${seal.sha256Prefix}")
            appendLine("Promedio acústico actual: ${currentAvgDb.toInt()} dB")
            appendLine("Eventos estadísticos anónimos: ${incidents.size}")
            appendLine("Índice acumulado Equipos Saludables ENWHP: $totalScore pts")
            appendLine("Declaración RGPD: 0% audio grabado, 0% texto literal almacenado.")
        }

        AlertDialog(
            onDismissRequest = { activeSeal = null },
            title = { Text("Sello Técnico PRL / ITSS 104-2021") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Código de Sello HMAC-SHA256:")
                    Text(
                        seal.sealCode,
                        fontWeight = FontWeight.Bold,
                        color = BrandColors.BlueEnterpriseDark
                    )
                    Text("Huella SHA-256: ${seal.sha256Prefix}...")
                    Text("Fecha de emisión: ${seal.issuedDate}")
                    Text("Resumen: ${incidents.size} eventos estadísticos anónimos (0% texto literal o audio almacenado).")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(reportText))
                                onShowNotice("Acta PRL copiada al portapapeles")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("copy_prl_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copiar")
                        }
                        Button(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Acta Técnica PRL CivisWork · ${seal.sealCode}")
                                    putExtra(Intent.EXTRA_TEXT, reportText)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Exportar Acta PRL"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandColors.BlueEnterprise),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("share_prl_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Exportar")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { activeSeal = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cerrar")
                }
            }
        )
    }
}
