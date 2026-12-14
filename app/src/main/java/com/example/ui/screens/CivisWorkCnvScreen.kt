package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.nlp.CnvRewriteResult
import com.example.data.db.HealthyTeamEntity
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.PrlHeroBanner
import com.example.ui.theme.BrandColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CivisWorkCnvScreen(
    lastCnvRewrite: CnvRewriteResult?,
    cnvAuditedCount: Int,
    cnvNeutralizedCount: Int,
    healthyTeams: List<HealthyTeamEntity>,
    onAnalyzeAndRewriteCnv: (String) -> Unit,
    onAwardHealthyTeam: (String) -> Unit,
    onShowNotice: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var draftText by remember { mutableStateOf("") }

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
                    badge = "COPILOTO ASERTIVO CNV · NTP 854",
                    title = "Prevención Primaria y Equipos ENWHP",
                    subtitle = "Audita borradores antes de enviarlos para neutralizar coacción o descalificación y refuerza la cultura saludable.",
                    gradientStart = BrandColors.TealHealthyDark,
                    gradientEnd = BrandColors.TealHealthy,
                    privacyPill = "100% On-Device"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricTile(
                        label = "Auditados",
                        value = "$cnvAuditedCount",
                        caption = "Borradores evaluados en sesión",
                        accentColor = BrandColors.BlueEnterprise,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricTile(
                        label = "Neutralizados",
                        value = "$cnvNeutralizedCount",
                        caption = "Mensajes tensos reformulados",
                        accentColor = BrandColors.TealHealthy,
                        modifier = Modifier.weight(1f)
                    )
                }

                // CNV Rewriter Card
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
                                imageVector = Icons.Default.AutoFixHigh,
                                contentDescription = "Copiloto reescritor CNV",
                                tint = BrandColors.TealHealthy
                            )
                            Text(
                                text = "Copiloto Reescritor Asertivo (CNV)",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandColors.Slate900
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val presets = listOf(
                                "Coacción" to "Si esto no sale hoy sí o sí, atente a las consecuencias del expediente.",
                                "Humillación" to "Es increíble lo incapaz que eres, siempre igual con este informe.",
                                "Aislamiento" to "No te metas en esto, nadie cuenta contigo y quedas fuera de la reunión.",
                                "Mostrador C190" to "Son unos sinvergüenzas, quiero tu nombre ya mismo."
                            )
                            presets.forEach { (label, text) ->
                                OutlinedButton(
                                    onClick = { draftText = text },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(label)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            label = { Text("Borrador de correo o mensaje interno") },
                            placeholder = { Text("Escribe o pega un borrador para auditar riesgo NTP 854...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cnv_draft_input"),
                            minLines = 3
                        )

                        Button(
                            onClick = {
                                if (draftText.isNotBlank()) {
                                    onAnalyzeAndRewriteCnv(draftText)
                                }
                            },
                            enabled = draftText.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandColors.BlueEnterprise),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("cnv_rewrite_button")
                        ) {
                            Text("Auditar Riesgo Mobbing y Reescribir CNV")
                        }

                        AnimatedVisibility(visible = lastCnvRewrite != null) {
                            if (lastCnvRewrite != null) {
                                val sev = lastCnvRewrite.analysis.severity
                                val bg = when (sev) {
                                    3 -> BrandColors.SemRojoBg
                                    2 -> BrandColors.SemNaranjaBg
                                    else -> BrandColors.SemVerdeBg
                                }
                                val fg = when (sev) {
                                    3 -> BrandColors.SemRojoTx
                                    2 -> BrandColors.SemNaranjaTx
                                    else -> BrandColors.SemVerdeTx
                                }
                                Surface(
                                    color = bg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = lastCnvRewrite.analysis.summaryLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = fg,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "Riesgo ${lastCnvRewrite.analysis.riskScore}/100",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = fg,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        lastCnvRewrite.analysis.flags.forEach { flag ->
                                            Text(
                                                text = "• ${flag.label} (${flag.ntpReference})",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = fg
                                            )
                                        }

                                        Surface(
                                            color = Color.White,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "Propuesta Asertiva CNV:",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = BrandColors.TealHealthyDark
                                                )
                                                Text(
                                                    text = lastCnvRewrite.assertiveDraft,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = BrandColors.Slate900
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            clipboard.setText(AnnotatedString(lastCnvRewrite.assertiveDraft))
                                                            onShowNotice("Propuesta CNV copiada al portapapeles")
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("copy_cnv_button")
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
                                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                                type = "text/plain"
                                                                putExtra(Intent.EXTRA_TEXT, lastCnvRewrite.assertiveDraft)
                                                            }
                                                            context.startActivity(
                                                                Intent.createChooser(sendIntent, "Enviar mensaje CNV")
                                                            )
                                                        },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = BrandColors.TealHealthy
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("share_cnv_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Share,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Compartir")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Equipos Saludables ENWHP",
                        tint = BrandColors.TealHealthy
                    )
                    Text(
                        text = "Equipos Saludables (Estándar ENWHP)",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandColors.Slate900
                    )
                }
            }
        }

        items(healthyTeams, key = { it.id }) { team ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandColors.BorderLight)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = team.teamName,
                            style = MaterialTheme.typography.titleMedium,
                            color = BrandColors.Slate900
                        )
                        Text(
                            text = "${team.departmentName} · ${team.badgeLevel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandColors.Slate600
                        )
                        Surface(
                            color = BrandColors.SemVerdeBg,
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Text(
                                text = "${team.fairPlayScore} pts · ${team.greenRecognitions} reconocimientos · ${team.calmStreaks} rachas",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandColors.SemVerdeTx,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { onAwardHealthyTeam(team.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandColors.TealHealthy),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("award_team_${team.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Reconocer equipo saludable",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+Reconocer")
                    }
                }
            }
        }
    }
}
