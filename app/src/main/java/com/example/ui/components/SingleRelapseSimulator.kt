package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cloud.AddictionType
import com.example.local.AppLanguage
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.SageGlow
import com.example.ui.theme.TerracottaAlert

private data class RelapsePhaseSpec(
    val chipLabel: String,
    val titleEs: String,
    val titleEn: String,
    val bodyEs: String,
    val bodyEn: String,
    val heartRateDeltaBpm: Int,
    val receptorWakePercent: Int,
    val reboundCravingPercent: Int,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SingleRelapseImpactCard(
    addictionType: AddictionType,
    cleanDays: Int,
    language: AppLanguage,
    onActivateShield: () -> Unit,
    onLogResisted: () -> Unit,
) {
    val phases = remember(addictionType) { buildPhasesFor(addictionType) }
    var selectedPhaseIdx by remember { mutableIntStateOf(0) }
    val phase = phases[selectedPhaseIdx]

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF120C0C)),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TerracottaAlert.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = TerracottaAlert, modifier = Modifier.size(22.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.ES) "¿Y si caigo solo una vez?" else "What if I have just one?",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            text = if (language == AppLanguage.ES)
                                "Simulador hora a hora del efecto 'solo uno'"
                            else
                                "Hour-by-hour 'just one' biological impact",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                }
                Text(
                    text = if (language == AppLanguage.ES) "${cleanDays}d en juego" else "${cleanDays}d at stake",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ForestDeep,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(DawnAmber)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            // Phase selector chips
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                phases.forEachIndexed { idx, item ->
                    FilterChip(
                        selected = selectedPhaseIdx == idx,
                        onClick = { selectedPhaseIdx = idx },
                        label = { Text(item.chipLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TerracottaAlert.copy(alpha = 0.35f),
                            selectedLabelColor = Color.White,
                            labelColor = Color.White.copy(alpha = 0.75f),
                        ),
                        modifier = Modifier.testTag("relapse_phase_${idx}"),
                    )
                }
            }

            // Dopamine Trap Curve: Artificial Spike + Deep Crash vs. Riding Out the 10-min Craving Wave
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0A0F0D))
                    .padding(12.dp),
            ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (language == AppLanguage.ES) "Curva dopamina vs. ansiedad" else "Dopamine vs. craving trap",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f),
                        )
                        Text(
                            text = phase.chipLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = DawnAmber,
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 6.dp),
                    ) {
                        val w = size.width
                        val h = size.height
                        val base = h * 0.50f

                        drawLine(
                            color = Color.White.copy(alpha = 0.16f),
                            start = Offset(0f, base),
                            end = Offset(w, base),
                            strokeWidth = 2f,
                        )

                        // Calm recovery path: slight temporary wave then returns steady above baseline
                        val resistPath = Path().apply {
                            moveTo(0f, base)
                            cubicTo(w * 0.2f, base - h * 0.08f, w * 0.45f, base - h * 0.14f, w, base - h * 0.24f)
                        }
                        drawPath(resistPath, color = SageGlow, style = Stroke(width = 4.5f, cap = StrokeCap.Round))

                        // "Just one" trap: brief 15-min spike then prolonged crash into withdrawal deficit
                        val relapsePath = Path().apply {
                            moveTo(0f, base)
                            cubicTo(w * 0.08f, h * 0.08f, w * 0.16f, h * 0.10f, w * 0.26f, base + h * 0.12f)
                            cubicTo(w * 0.45f, h * 0.94f, w * 0.72f, h * 0.88f, w, base + h * 0.24f)
                        }
                        drawPath(relapsePath, color = TerracottaAlert, style = Stroke(width = 5f, cap = StrokeCap.Round))

                        val markerX = when (selectedPhaseIdx) {
                            0 -> w * 0.12f
                            1 -> w * 0.36f
                            2 -> w * 0.68f
                            else -> w * 0.94f
                        }
                        drawLine(
                            color = DawnAmber.copy(alpha = 0.7f),
                            start = Offset(markerX, 0f),
                            end = Offset(markerX, h),
                            strokeWidth = 3f,
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (language == AppLanguage.ES) "— Si consumes 'uno' (bajón)" else "— 'Just one' crash",
                            style = MaterialTheme.typography.labelSmall,
                            color = TerracottaAlert,
                        )
                        Text(
                            text = if (language == AppLanguage.ES) "— Si aguantas 10 min" else "— Ride 10m wave",
                            style = MaterialTheme.typography.labelSmall,
                            color = SageGlow,
                        )
                    }
                }
            }

            // Phase clinical breakdown
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = DawnAmber, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (language == AppLanguage.ES) phase.titleEs else phase.titleEn,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                }
                Text(
                    text = if (language == AppLanguage.ES) phase.bodyEs else phase.bodyEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f),
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = if (language == AppLanguage.ES)
                            "Pulso extra: +${phase.heartRateDeltaBpm} BPM"
                        else
                            "Heart rate spike: +${phase.heartRateDeltaBpm} BPM",
                        style = MaterialTheme.typography.labelSmall,
                        color = DawnAmber,
                    )
                    Text(
                        text = if (language == AppLanguage.ES)
                            "Receptores reactivados: ${phase.receptorWakePercent}%"
                        else
                            "Receptors re-triggered: ${phase.receptorWakePercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = TerracottaAlert,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (language == AppLanguage.ES) "Deseo rebote generado" else "Rebound craving loop",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                        Text("${phase.reboundCravingPercent}%", style = MaterialTheme.typography.labelSmall, color = TerracottaAlert)
                    }
                    LinearProgressIndicator(
                        progress = { phase.reboundCravingPercent / 100f },
                        color = TerracottaAlert,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                    )
                }
            }

            // Immediate Action Bifurcation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onActivateShield,
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaAlert, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("relapse_sim_activate_shield_button"),
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (language == AppLanguage.ES) "Escudo SOS" else "SOS Shield", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onLogResisted,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("relapse_sim_resisted_button"),
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SageGlow, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        if (language == AppLanguage.ES) "Lo superé" else "I resisted",
                        color = SageGlow,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun buildPhasesFor(type: AddictionType): List<RelapsePhaseSpec> = when (type) {
    AddictionType.TABACO, AddictionType.VAPER -> listOf(
        RelapsePhaseSpec(
            chipLabel = "0–15 min",
            titleEs = "Secuestro instantáneo y vasoconstricción",
            titleEn = "Instant receptor hijack & vessel constriction",
            bodyEs = "En 10 segundos la nicotina cruza al cerebro, dispara adrenalina y cierra tus vasos sanguíneos. El alivio dura apenas 5 minutos.",
            bodyEn = "Within 10 seconds nicotine hits your brain, spikes adrenaline, and constricts vessels. Relief lasts barely 5 minutes.",
            heartRateDeltaBpm = 18,
            receptorWakePercent = 92,
            reboundCravingPercent = 68,
        ),
        RelapsePhaseSpec(
            chipLabel = "2 horas",
            titleEs = "Caída de dopamina y efecto rebote",
            titleEn = "Dopamine crash & rebound craving",
            bodyEs = "Al caer la dosis a la mitad, los receptores dormidos que habías desensibilizado piden la segunda calada con más fuerza que antes.",
            bodyEn = "As nicotine halves, previously quiet receptors wake up demanding a second dose stronger than the initial urge.",
            heartRateDeltaBpm = 11,
            receptorWakePercent = 85,
            reboundCravingPercent = 94,
        ),
        RelapsePhaseSpec(
            chipLabel = "24 horas",
            titleEs = "Inflamación bronquial y deuda de sueño",
            titleEn = "Bronchial irritation & sleep disruption",
            bodyEs = "El monóxido de carbono y radicales libres irritan de nuevo tus vías aéreas, empeorando el descanso nocturno y el cortisol matinal.",
            bodyEn = "Carbon monoxide and free radicals re-irritate airways, fragmenting deep sleep and elevating morning cortisol.",
            heartRateDeltaBpm = 6,
            receptorWakePercent = 64,
            reboundCravingPercent = 78,
        ),
        RelapsePhaseSpec(
            chipLabel = "72 horas",
            titleEs = "Tres días para volver al equilibrio",
            titleEn = "72 hours to clear the setback",
            bodyEs = "Tu cuerpo necesita hasta 72 horas para eliminar de nuevo toda la nicotina y sus metabolitos. Aguantar 10 minutos hoy te ahorra 3 días de bucle.",
            bodyEn = "Your body takes up to 72 hours to purge nicotine metabolites again. Riding out 10 minutes today saves 3 days of withdrawal.",
            heartRateDeltaBpm = 2,
            receptorWakePercent = 28,
            reboundCravingPercent = 40,
        ),
    )

    AddictionType.ALCOHOL -> listOf(
        RelapsePhaseSpec(
            chipLabel = "0–15 min",
            titleEs = "Falsa calma y sobrecarga hepática inmediata",
            titleEn = "False calm & immediate liver load",
            bodyEs = "El etanol deprime brevemente el sistema nervioso mientras tu hígado detiene el metabolismo normal para oxidar acetaldehído tóxico.",
            bodyEn = "Ethanol briefly numbs stress signals while your liver halts normal metabolism to process toxic acetaldehyde.",
            heartRateDeltaBpm = 14,
            receptorWakePercent = 84,
            reboundCravingPercent = 65,
        ),
        RelapsePhaseSpec(
            chipLabel = "3 horas",
            titleEs = "Rebote de glutamato y ansiedad nocturna",
            titleEn = "Glutamate rebound & anxiety spike",
            bodyEs = "Cuando baja el alcohol, el cerebro compensa disparando glutamato excitatorio y cortisol: aparece la inquietud y el deseo de repetir.",
            bodyEn = "As blood alcohol drops, the brain rebounds with excitatory glutamate and cortisol, triggering restlessness and urge for another drink.",
            heartRateDeltaBpm = 16,
            receptorWakePercent = 88,
            reboundCravingPercent = 90,
        ),
        RelapsePhaseSpec(
            chipLabel = "24 horas",
            titleEs = "Bloqueo del sueño REM y fatiga",
            titleEn = "REM sleep fragmentation & fatigue",
            bodyEs = "Aunque parezca dar sueño, destruye las fases profundas de recuperación, deshidrata el tejido cerebral y reduce tu claridad al día siguiente.",
            bodyEn = "Even one drink fragments restorative REM sleep, dehydrates brain tissue, and lowers next-day HRV and mental clarity.",
            heartRateDeltaBpm = 9,
            receptorWakePercent = 58,
            reboundCravingPercent = 72,
        ),
        RelapsePhaseSpec(
            chipLabel = "72 horas",
            titleEs = "Recuperación de inflamación y eje hormonal",
            titleEn = "Inflammation & hormone baseline recovery",
            bodyEs = "Tras ~72 horas sin etanol se normalizan la hidratación celular, la glucosa y el tono vagal. Hoy puedes proteger ese equilibrio.",
            bodyEn = "After ~72 alcohol-free hours, cellular hydration, glucose, and vagal tone stabilize. Protect that momentum today.",
            heartRateDeltaBpm = 2,
            receptorWakePercent = 22,
            reboundCravingPercent = 32,
        ),
    )

    AddictionType.OTRO -> listOf(
        RelapsePhaseSpec(
            chipLabel = "0–15 min",
            titleEs = "Pico artificial de dopamina",
            titleEn = "Artificial dopamine spike",
            bodyEs = "La descarga rápida refuerza exactamente el circuito neuronal del hábito que estás desaprendiendo.",
            bodyEn = "The rapid surge reinforces the exact habit loop your brain is working hard to rewire.",
            heartRateDeltaBpm = 15,
            receptorWakePercent = 88,
            reboundCravingPercent = 70,
        ),
        RelapsePhaseSpec(
            chipLabel = "2 horas",
            titleEs = "Déficit por debajo de tu línea base",
            titleEn = "Sub-baseline dopamine dip",
            bodyEs = "Tras el pico viene el vacío: tu nivel de bienestar cae por debajo de cómo estabas antes de ceder.",
            bodyEn = "After the peak comes the dip: mood and drive drop below where you stood before giving in.",
            heartRateDeltaBpm = 8,
            receptorWakePercent = 80,
            reboundCravingPercent = 92,
        ),
        RelapsePhaseSpec(
            chipLabel = "24 horas",
            titleEs = "Culpa y reactivación del bucle",
            titleEn = "Loop reactivation & fatigue",
            bodyEs = "El cerebro interpreta el consumo como señal de que el hábito sigue activo y genera más recordatorios automáticos al día siguiente.",
            bodyEn = "Your brain treats the slip as confirmation that the habit is active, firing stronger automatic cues the next day.",
            heartRateDeltaBpm = 5,
            receptorWakePercent = 55,
            reboundCravingPercent = 74,
        ),
        RelapsePhaseSpec(
            chipLabel = "72 horas",
            titleEs = "Estabilización dopaminérgica",
            titleEn = "Dopamine baseline stabilization",
            bodyEs = "En 72 horas sin estímulo artificial vuelve a subir tu sensibilidad natural al bienestar real. Resistir 10 minutos lo preserva.",
            bodyEn = "Within 72 hours natural reward sensitivity rebounds. Riding out 10 minutes today preserves your progress.",
            heartRateDeltaBpm = 1,
            receptorWakePercent = 20,
            reboundCravingPercent = 30,
        ),
    )
}
