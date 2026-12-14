package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.TrafficZone
import com.example.ui.theme.BrandColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PrlHeroBanner(
    badge: String,
    title: String,
    subtitle: String,
    gradientStart: Color,
    gradientEnd: Color,
    privacyPill: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(gradientStart, gradientEnd)))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = BrandColors.Slate950.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Privacidad RGPD PRL",
                            tint = Color(0xFFBFDBFE),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = privacyPill,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFBFDBFE)
                        )
                    }
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.90f)
            )
        }
    }
}

@Composable
fun KpiMetricTile(
    label: String,
    value: String,
    caption: String,
    accentColor: Color = BrandColors.Slate900,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, BrandColors.BorderLight)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = BrandColors.Slate600
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accentColor
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                color = BrandColors.Slate600
            )
        }
    }
}

@Composable
fun AcousticArcGauge(
    currentDb: Double,
    thresholdDb: Int,
    zone: TrafficZone,
    modifier: Modifier = Modifier
) {
    val minDb = 35f
    val maxDb = 95f
    val targetFraction = ((currentDb.toFloat() - minDb) / (maxDb - minDb)).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dbGauge"
    )
    val thresholdFraction = ((thresholdDb.toFloat() - minDb) / (maxDb - minDb)).coerceIn(0f, 1f)

    val zoneColor = when (zone) {
        TrafficZone.GREEN -> BrandColors.SemVerdeBd
        TrafficZone.AMBER -> BrandColors.SemNaranjaBd
        TrafficZone.RED -> BrandColors.SemRojoBd
    }
    val zoneBg = when (zone) {
        TrafficZone.GREEN -> BrandColors.SemVerdeBg
        TrafficZone.AMBER -> BrandColors.SemNaranjaBg
        TrafficZone.RED -> BrandColors.SemRojoBg
    }
    val zoneTx = when (zone) {
        TrafficZone.GREEN -> BrandColors.SemVerdeTx
        TrafficZone.AMBER -> BrandColors.SemNaranjaTx
        TrafficZone.RED -> BrandColors.SemRojoTx
    }
    val zoneLabel = when (zone) {
        TrafficZone.GREEN -> "CLIMA ESTABLE"
        TrafficZone.AMBER -> "TENSIÓN PREVENTIVA"
        TrafficZone.RED -> "UMBRAL EXCEDIDO"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
        ) {
            Canvas(modifier = Modifier.size(190.dp)) {
                val strokePx = 14.dp.toPx()
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                val topLeft = Offset(strokePx / 2f, strokePx / 2f)

                drawArc(
                    color = BrandColors.Slate100,
                    startAngle = 150f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                drawArc(
                    color = zoneColor,
                    startAngle = 150f,
                    sweepAngle = 240f * animatedFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Threshold tick mark
                val tickAngleRad = (150.0 + 240.0 * thresholdFraction) * PI / 180.0
                val radius = arcSize.width / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f
                val innerR = radius - strokePx * 0.8f
                val outerR = radius + strokePx * 0.8f
                drawLine(
                    color = BrandColors.Slate900,
                    start = Offset(
                        cx + (innerR * cos(tickAngleRad)).toFloat(),
                        cy + (innerR * sin(tickAngleRad)).toFloat()
                    ),
                    end = Offset(
                        cx + (outerR * cos(tickAngleRad)).toFloat(),
                        cy + (outerR * sin(tickAngleRad)).toFloat()
                    ),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${currentDb.toInt()} dB",
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                    color = BrandColors.Slate900
                )
                Text(
                    text = "Límite: $thresholdDb dB",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandColors.Slate600
                )
            }
        }

        Surface(color = zoneBg, shape = RoundedCornerShape(99.dp)) {
            Text(
                text = zoneLabel,
                style = MaterialTheme.typography.labelSmall,
                color = zoneTx,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun MicroPausePrlDialog(
    secondsLeft: Int,
    onDismiss: () -> Unit
) {
    if (secondsLeft <= 0) return
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.SelfImprovement,
                contentDescription = "Pausa preventiva NTP 854",
                tint = BrandColors.TealHealthy,
                modifier = Modifier.size(32.dp)
            )
        },
        title = { Text("Pausa Reglamentaria NTP 854") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${secondsLeft}s",
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 36.sp),
                    color = BrandColors.BlueEnterpriseDark
                )
                Text(
                    text = "Desescalada verbal activa. Baja el volumen, inhala en 4s y retoma la conversación centrada en hechos objetivos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BrandColors.Slate600
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = BrandColors.TealHealthy),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Finalizar Pausa")
            }
        }
    )
}

@Composable
fun RgpdComplianceDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = "Marco normativo PRL y RGPD",
                tint = BrandColors.BlueEnterprise
            )
        },
        title = { Text("Marco Normativo y RGPD Art. 25") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "• NTP 854 INSST & Criterio ITSS 104/2021: Prevención primaria y registro estadístico de riesgos psicosociales y acoso laboral.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "• Convenio 190 OIT: Protección frente a violencia y acoso en puestos de atención ciudadana y mostradores.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "• Privacidad desde el Diseño (RGPD Art. 25): Procesamiento local 100% en memoria RAM. No se graban archivos de audio ni se guardan transcripciones literales de voz.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Entendido")
            }
        }
    )
}
