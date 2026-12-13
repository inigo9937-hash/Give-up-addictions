package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.AddictionType
import com.example.local.AppLanguage
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.SageGlow
import com.example.ui.theme.TerracottaAlert
import kotlin.math.roundToInt
import kotlin.math.sin

private data class DeteriorationStageInfo(
    val shortLabelEs: String,
    val shortLabelEn: String,
    val yearsEs: String,
    val yearsEn: String,
    val summaryEs: String,
    val summaryEn: String,
    val irreversibleRiskPct: Int,
    val reversibilityPct: Int,
)

private data class AssociatedDisease(
    val nameEs: String,
    val nameEn: String,
    val riskEs: String,
    val riskEn: String,
    val stageMinIndex: Int,
    val mechanismEs: String,
    val mechanismEn: String,
    val consequencesEs: String,
    val consequencesEn: String,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiseasesAndDeteriorationCard(
    defaultAddictionType: AddictionType,
    language: AppLanguage,
) {
    var selectedType by remember(defaultAddictionType) { mutableStateOf(defaultAddictionType) }
    var stageIndex by remember { mutableIntStateOf(1) } // 0: Early, 1: Chronic, 2: Severe
    var expandedDiseaseIdx by remember(selectedType, stageIndex) { mutableIntStateOf(0) }

    val stages = remember(selectedType) { stagesFor(selectedType) }
    val diseases = remember(selectedType) { diseasesFor(selectedType) }
    val currentStage = stages[stageIndex]

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1211)),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TerracottaAlert.copy(alpha = 0.35f), RoundedCornerShape(24.dp)),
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
                    Icon(Icons.Filled.LocalHospital, contentDescription = null, tint = TerracottaAlert, modifier = Modifier.size(22.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.ES)
                                "Enfermedades y Deterioro Progresivo"
                            else
                                "Associated Diseases & Progressive Harm",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            text = if (language == AppLanguage.ES)
                                "Riesgos clínicos por adicción y evolución en el tiempo"
                            else
                                "Clinical disease risks by habit & progression over time",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                }
            }

            // Addiction Type Selector
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AddictionType.entries.forEach { type ->
                    val selected = selectedType == type
                    FilterChip(
                        selected = selected,
                        onClick = { selectedType = type },
                        label = { Text(if (language == AppLanguage.ES) type.labelEs else type.labelEn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TerracottaAlert.copy(alpha = 0.32f),
                            selectedLabelColor = Color.White,
                            labelColor = Color.White.copy(alpha = 0.74f),
                        ),
                        modifier = Modifier.testTag("disease_habit_${type.name.lowercase()}"),
                    )
                }
            }

            // Progressive Deterioration Stage Timeline
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                stages.forEachIndexed { idx, st ->
                    SegmentedButton(
                        selected = stageIndex == idx,
                        onClick = { stageIndex = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, stages.size),
                        modifier = Modifier.testTag("deterioration_stage_$idx"),
                    ) {
                        Text(
                            if (language == AppLanguage.ES) st.shortLabelEs else st.shortLabelEn,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Stage Summary + Risk vs Reversibility Meters
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (language == AppLanguage.ES) currentStage.yearsEs else currentStage.yearsEn,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = DawnAmber,
                    )
                    Text(
                        text = if (language == AppLanguage.ES)
                            "Reversibilidad si paras hoy: ${currentStage.reversibilityPct}%"
                        else
                            "Reversibility if quitting today: ${currentStage.reversibilityPct}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageGlow,
                    )
                }
                Text(
                    text = if (language == AppLanguage.ES) currentStage.summaryEs else currentStage.summaryEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f),
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (language == AppLanguage.ES) "Daño tisular y riesgo patológico" else "Tissue damage & pathology risk",
                            style = MaterialTheme.typography.labelSmall,
                            color = TerracottaAlert,
                        )
                        Text("${currentStage.irreversibleRiskPct}%", style = MaterialTheme.typography.labelSmall, color = TerracottaAlert)
                    }
                    LinearProgressIndicator(
                        progress = { currentStage.irreversibleRiskPct / 100f },
                        color = TerracottaAlert,
                        trackColor = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (language == AppLanguage.ES) "Capacidad de regeneración si paras ya" else "Regeneration capacity if quitting now",
                            style = MaterialTheme.typography.labelSmall,
                            color = SageGlow,
                        )
                        Text("${currentStage.reversibilityPct}%", style = MaterialTheme.typography.labelSmall, color = SageGlow)
                    }
                    LinearProgressIndicator(
                        progress = { currentStage.reversibilityPct / 100f },
                        color = SageGlow,
                        trackColor = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                    )
                }
            }

            // Optical Distortion & Blindness Risk Simulation for Tobacco
            if (selectedType == AddictionType.TABACO) {
                TobaccoBlindnessSimulationBanner(language = language)
            }

            // Disease Cards for selected addiction
            Text(
                text = if (language == AppLanguage.ES)
                    "Patologías asociadas (${selectedType.labelEs})"
                else
                    "Associated diseases (${selectedType.labelEn})",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.9f),
            )

            diseases.forEachIndexed { idx, disease ->
                val isHighlightedForStage = stageIndex >= disease.stageMinIndex
                val expanded = expandedDiseaseIdx == idx
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isHighlightedForStage) TerracottaAlert.copy(alpha = 0.14f)
                            else Color.White.copy(alpha = 0.05f)
                        )
                        .border(
                            1.dp,
                            if (isHighlightedForStage) TerracottaAlert.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(16.dp),
                        )
                        .clickable { expandedDiseaseIdx = if (expanded) -1 else idx }
                        .padding(12.dp)
                        .testTag("disease_item_${selectedType.name.lowercase()}_$idx"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = if (isHighlightedForStage) TerracottaAlert else DawnAmber,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (language == AppLanguage.ES) disease.nameEs else disease.nameEn,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (language == AppLanguage.ES) disease.riskEs else disease.riskEn,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isHighlightedForStage) TerracottaAlert else Color(0xFF4E5D57))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                            Icon(
                                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (expanded) "Contraer" else "Expandir",
                                tint = Color.White.copy(alpha = 0.78f),
                            )
                        }
                    }

                    AnimatedVisibility(visible = expanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = (if (language == AppLanguage.ES) "Mecanismo: " else "Mechanism: ") +
                                    (if (language == AppLanguage.ES) disease.mechanismEs else disease.mechanismEn),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.86f),
                            )
                            Text(
                                text = (if (language == AppLanguage.ES) "Consecuencias: " else "Consequences: ") +
                                    (if (language == AppLanguage.ES) disease.consequencesEs else disease.consequencesEn),
                                style = MaterialTheme.typography.bodySmall,
                                color = DawnAmber.copy(alpha = 0.92f),
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.MedicalInformation, contentDescription = null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(16.dp))
                Text(
                    text = if (language == AppLanguage.ES)
                        "Guía clínica informativa. Ante síntomas físicos, consulta con un profesional en Tribu → Telemedicina."
                    else
                        "Educational clinical guide. For physical symptoms, consult a specialist in Tribe → Telemedicine.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.62f),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TobaccoBlindnessSimulationBanner(language: AppLanguage) {
    var simulateDamage by remember { mutableStateOf(true) }
    val distortionFactor by animateFloatAsState(
        targetValue = if (simulateDamage) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "vision_distortion_factor",
    )

    val warningHeadline = if (language == AppLanguage.ES) {
        "FUMAR DAÑA TU RETINA Y PUEDE PROVOCAR CEGUERA"
    } else {
        "SMOKING DAMAGES YOUR RETINA AND CAN CAUSE BLINDNESS"
    }
    val words = remember(warningHeadline) { warningHeadline.split(" ") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF070908))
            .border(
                1.dp,
                if (simulateDamage) TerracottaAlert.copy(alpha = 0.55f) else SageGlow.copy(alpha = 0.45f),
                RoundedCornerShape(18.dp),
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (simulateDamage) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = null,
                    tint = if (simulateDamage) TerracottaAlert else SageGlow,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (language == AppLanguage.ES)
                        "Simulación visual: riesgo de ceguera"
                    else
                        "Visual simulation: blindness risk",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(if (simulateDamage) SageGlow.copy(alpha = 0.25f) else TerracottaAlert.copy(alpha = 0.3f))
                    .clickable { simulateDamage = !simulateDamage }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("tobacco_blindness_sim_toggle"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (simulateDamage) {
                        if (language == AppLanguage.ES) "Aclarar vista" else "Clear view"
                    } else {
                        if (language == AppLanguage.ES) "Simular daño" else "Simulate harm"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0D1110))
                .padding(horizontal = 12.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Warped Amsler grid lines + central macular scotoma fog
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val rows = 4
                val cols = 8
                val gridColor = Color.White.copy(alpha = 0.08f + 0.06f * distortionFactor)
                for (r in 1 until rows) {
                    val baseY = (h / rows) * r
                    val path = Path().apply {
                        moveTo(0f, baseY)
                        val segments = 12
                        for (s in 1..segments) {
                            val x = (w / segments) * s
                            val warp = sin((s / segments.toFloat()) * Math.PI * 2.0 + r).toFloat() * 7f * distortionFactor
                            lineTo(x, baseY + warp)
                        }
                    }
                    drawPath(path, color = gridColor, style = Stroke(width = 1.5f))
                }
                for (c in 1 until cols) {
                    val baseX = (w / cols) * c
                    val warp = sin(c.toDouble()).toFloat() * 6f * distortionFactor
                    drawLine(
                        color = gridColor,
                        start = Offset(baseX, 0f),
                        end = Offset(baseX + warp, h),
                        strokeWidth = 1.5f,
                    )
                }

                if (distortionFactor > 0.05f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.72f * distortionFactor),
                                Color(0xFF1A0E0C).copy(alpha = 0.35f * distortionFactor),
                                Color.Transparent,
                            ),
                            center = Offset(w * 0.52f, h * 0.5f),
                            radius = (w * 0.42f).coerceAtLeast(1f),
                        ),
                    )
                }
            }

            // Chromatic/astigmatic ghost layer 1
            if (distortionFactor > 0.02f) {
                DistortedWarningParagraph(
                    words = words,
                    distortionFactor = distortionFactor,
                    textColor = TerracottaAlert.copy(alpha = 0.45f * distortionFactor),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (-3.5.dp.toPx() * distortionFactor).roundToInt(),
                                y = (-1.5.dp.toPx() * distortionFactor).roundToInt(),
                            )
                        }
                        .blur((2.8f * distortionFactor).dp, edgeTreatment = BlurredEdgeTreatment.Unbounded),
                )
                // Chromatic/astigmatic ghost layer 2
                DistortedWarningParagraph(
                    words = words,
                    distortionFactor = distortionFactor,
                    textColor = DawnAmber.copy(alpha = 0.38f * distortionFactor),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (3.5.dp.toPx() * distortionFactor).roundToInt(),
                                y = (2.dp.toPx() * distortionFactor).roundToInt(),
                            )
                        }
                        .blur((3.5f * distortionFactor).dp, edgeTreatment = BlurredEdgeTreatment.Unbounded),
                )
            }

            // Primary warped / blurred foreground text
            DistortedWarningParagraph(
                words = words,
                distortionFactor = distortionFactor,
                textColor = Color.White.copy(alpha = 1f - 0.32f * distortionFactor),
                modifier = Modifier.blur(
                    radius = (2.2f * distortionFactor).dp,
                    edgeTreatment = BlurredEdgeTreatment.Unbounded,
                ),
            )
        }

        Text(
            text = if (language == AppLanguage.ES)
                "La degeneración macular y las cataratas distorsionan y oscurecen el centro de tu lectura. Dejar de fumar frena el daño vascular ocular."
            else
                "Macular degeneration & cataracts warp and darken central sight. Quitting smoking halts ocular blood-vessel damage.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.76f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DistortedWarningParagraph(
    words: List<String>,
    distortionFactor: Float,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        words.forEachIndexed { index, word ->
            val yWave = sin(index * 1.35) * 3.5 * distortionFactor
            val tilt = (if (index % 2 == 0) 1f else -1f) * ((index % 3) + 1) * 1.4f * distortionFactor
            val centerDistance = kotlin.math.abs(index - words.size / 2f)
            val centralScotomaAlpha = if (centerDistance < 1.8f) 1f - 0.42f * distortionFactor else 1f
            Text(
                text = word,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (0.4f + 1.4f * distortionFactor).sp,
                ),
                color = textColor,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .offset(y = yWave.dp)
                    .rotate(tilt)
                    .alpha(centralScotomaAlpha),
            )
        }
    }
}

private fun stagesFor(type: AddictionType): List<DeteriorationStageInfo> = when (type) {
    AddictionType.TABACO -> listOf(
        DeteriorationStageInfo(
            shortLabelEs = "Temprano",
            shortLabelEn = "Early",
            yearsEs = "Etapa 1 · 0 a 2 años",
            yearsEn = "Stage 1 · 0 to 2 years",
            summaryEs = "Parálisis de cilios respiratorios, inflamación bronquial silenciosa, picos de presión arterial y pérdida progresiva de resistencia aeróbica.",
            summaryEn = "Respiratory cilia paralysis, silent airway inflammation, blood pressure spikes & gradual loss of aerobic stamina.",
            irreversibleRiskPct = 25,
            reversibilityPct = 95,
        ),
        DeteriorationStageInfo(
            shortLabelEs = "Crónico",
            shortLabelEn = "Chronic",
            yearsEs = "Etapa 2 · 2 a 10 años",
            yearsEn = "Stage 2 · 2 to 10 years",
            summaryEs = "Hipersecreción de moco, tos del fumador, engrosamiento de paredes arteriales (aterosclerosis) e inicio de pérdida alveolar.",
            summaryEn = "Chronic mucus hypersecretion, smoker's cough, arterial wall thickening (atherosclerosis) & early alveolar loss.",
            irreversibleRiskPct = 62,
            reversibilityPct = 74,
        ),
        DeteriorationStageInfo(
            shortLabelEs = "Grave",
            shortLabelEn = "Severe",
            yearsEs = "Etapa 3 · Más de 10 años",
            yearsEn = "Stage 3 · 10+ years",
            summaryEs = "Destrucción progresiva del parénquima pulmonar (enfisema), riesgo cardiovascular multiplicado y mutaciones celulares acumulativas.",
            summaryEn = "Progressive lung tissue destruction (emphysema), multiplied cardiac risk & cumulative cellular DNA mutations.",
            irreversibleRiskPct = 90,
            reversibilityPct = 48,
        ),
    )

    AddictionType.VAPER -> listOf(
        DeteriorationStageInfo(
            shortLabelEs = "Temprano",
            shortLabelEn = "Early",
            yearsEs = "Etapa 1 · Meses a 2 años",
            yearsEn = "Stage 1 · Months to 2 years",
            summaryEs = "Irritación traqueobronquial por propilenglicol/glicerina caliente, taquicardia por sales de nicotina y sequedad mucosa.",
            summaryEn = "Airway irritation from heated solvents, nicotine-salt tachycardia & chronic mucosal dehydration.",
            irreversibleRiskPct = 28,
            reversibilityPct = 94,
        ),
        DeteriorationStageInfo(
            shortLabelEs = "Crónico",
            shortLabelEn = "Chronic",
            yearsEs = "Etapa 2 · 2 a 6 años",
            yearsEn = "Stage 2 · 2 to 6 years",
            summaryEs = "Inflamación crónica de bronquiolos finos, rigidez arterial comparable al cigarrillo tradicional y acumulación de metales traza.",
            summaryEn = "Chronic small-airway inflammation, arterial stiffness comparable to cigarettes & trace heavy-metal exposure.",
            irreversibleRiskPct = 60,
            reversibilityPct = 76,
        ),
        DeteriorationStageInfo(
            shortLabelEs = "Grave",
            shortLabelEn = "Severe",
            yearsEs = "Etapa 3 · Uso prolongado intenso",
            yearsEn = "Stage 3 · Heavy prolonged use",
            summaryEs = "Riesgo de fibrosis bronquiolar, disfunción respiratoria severa y alteración sostenida de receptores nicotínicos.",
            summaryEn = "Risk of bronchiolar scarring, severe respiratory dysfunction & deeply entrenched nicotinic receptor remodeling.",
            irreversibleRiskPct = 84,
            reversibilityPct = 55,
        ),
    )

    AddictionType.ALCOHOL -> listOf(
        DeteriorationStageInfo(
            shortLabelEs = "Temprano",
            shortLabelEn = "Early",
            yearsEs = "Etapa 1 · 0 a 2 años",
            yearsEn = "Stage 1 · 0 to 2 years",
            summaryEs = "Acumulación inicial de triglicéridos en el hígado (esteatosis reversible), gastritis, fragmentación del sueño REM y subida de tensión.",
            summaryEn = "Early hepatic fat buildup (reversible steatosis), gastritis, REM sleep disruption & elevated blood pressure.",
            irreversibleRiskPct = 24,
            reversibilityPct = 96,
        ),
        DeteriorationStageInfo(
            shortLabelEs = "Crónico",
            shortLabelEn = "Chronic",
            yearsEs = "Etapa 2 · 2 a 10 años",
            yearsEn = "Stage 2 · 2 to 10 years",
            summaryEs = "Inflamación hepática sostenida (hepatitis alcohólica), sobrecarga pancreática, déficit de vitamina B1 y pérdida de memoria reciente.",
            summaryEn = "Persistent liver inflammation (alcoholic hepatitis), pancreatic strain, vitamin B1 depletion & short-term memory dips.",
            irreversibleRiskPct = 64,
            reversibilityPct = 72,
        ),
        DeteriorationStageInfo(
            shortLabelEs = "Grave",
            shortLabelEn = "Severe",
            yearsEs = "Etapa 3 · Más de 10 años",
            yearsEn = "Stage 3 · 10+ years",
            summaryEs = "Sustitución de tejido hepático sano por cicatrices fibrosas (cirrosis), hipertensión portal, miocardiopatía y daño neurológico.",
            summaryEn = "Replacement of healthy liver cells by scar nodules (cirrhosis), portal hypertension, cardiomyopathy & nerve damage.",
            irreversibleRiskPct = 92,
            reversibilityPct = 42,
        ),
    )

    AddictionType.OTRO -> listOf(
        DeteriorationStageInfo(
            shortLabelEs = "Temprano",
            shortLabelEn = "Early",
            yearsEs = "Etapa 1 · 0 a 2 años",
            yearsEn = "Stage 1 · 0 to 2 years",
            summaryEs = "Tolerancia creciente, altibajos dopaminérgicos, insomnio de conciliación y mayor reactividad al estrés.",
            summaryEn = "Rising tolerance, dopamine swings, sleep-onset insomnia & heightened stress reactivity.",
            irreversibleRiskPct = 26,
            reversibilityPct = 95,
        ),
        DeteriorationStageInfo(
            shortLabelEs = "Crónico",
            shortLabelEn = "Chronic",
            yearsEs = "Etapa 2 · 2 a 8 años",
            yearsEn = "Stage 2 · 2 to 8 years",
            summaryEs = "Anhedonia (dificultad para disfrutar cosas cotidianas), sobrecarga cardiovascular/adrenal y desgaste emocional.",
            summaryEn = "Anhedonia (blunted everyday joy), cardiovascular/adrenal overload & chronic emotional exhaustion.",
            irreversibleRiskPct = 58,
            reversibilityPct = 78,
        ),
        DeteriorationStageInfo(
            shortLabelEs = "Grave",
            shortLabelEn = "Severe",
            yearsEs = "Etapa 3 · Consumo prolongado",
            yearsEn = "Stage 3 · Long-term chronic",
            summaryEs = "Daño orgánico acumulativo, trastornos del ánimo persistentes, hipertensión y deterioro funcional global.",
            summaryEn = "Cumulative organ wear, persistent mood disorders, hypertension & systemic functional decline.",
            irreversibleRiskPct = 85,
            reversibilityPct = 52,
        ),
    )
}

private fun diseasesFor(type: AddictionType): List<AssociatedDisease> = when (type) {
    AddictionType.TABACO -> listOf(
        AssociatedDisease(
            nameEs = "EPOC y Enfisema Pulmonar",
            nameEn = "COPD & Pulmonary Emphysema",
            riskEs = "Muy alto",
            riskEn = "Very high",
            stageMinIndex = 1,
            mechanismEs = "El humo y las proteasas destruyen progresivamente las paredes de los alvéolos y estrechan los bronquios.",
            mechanismEn = "Smoke toxins and chronic inflammation break down alveolar walls and permanently narrow airways.",
            consequencesEs = "Falta de aire al caminar o vestirte, tos crónica con flema, infecciones respiratorias frecuentes y dependencia de oxígeno en fases avanzadas.",
            consequencesEn = "Shortness of breath during daily tasks, chronic cough, frequent infections & oxygen dependency in late stages.",
        ),
        AssociatedDisease(
            nameEs = "Infarto de Miocardio e Ictus",
            nameEn = "Heart Attack & Stroke",
            riskEs = "Crítico",
            riskEn = "Critical",
            stageMinIndex = 0,
            mechanismEs = "El monóxido de carbono daña el endotelio arterial y facilita placas de ateroma y coágulos desde el primer año.",
            mechanismEn = "Carbon monoxide injures artery linings, accelerating plaque buildup and blood clots from the very first year.",
            consequencesEs = "Angina de pecho, obstrucción coronaria aguda, accidente cerebrovascular y pérdida de riego en extremidades.",
            consequencesEn = "Chest angina, acute coronary blockage, ischemic stroke & peripheral artery disease.",
        ),
        AssociatedDisease(
            nameEs = "Cáncer de Pulmón, Laringe y Vejiga",
            nameEn = "Lung, Larynx & Bladder Cancer",
            riskEs = "Crítico",
            riskEn = "Critical",
            stageMinIndex = 2,
            mechanismEs = "Más de 70 sustancias carcinógenas (benzopirenos, nitrosaminas) provocan mutaciones acumulativas en el ADN celular.",
            mechanismEn = "Over 70 carcinogens cause cumulative DNA mutations in respiratory mucosa and urinary tract cells.",
            consequencesEs = "Riesgo multiplicado por 15–25x frente a no fumadores; dejarlo reduce el riesgo año tras año de forma drástica.",
            consequencesEn = "15–25x higher risk vs non-smokers; quitting drops risk dramatically year by year.",
        ),
        AssociatedDisease(
            nameEs = "Periodontitis y Enfermedad Vascular Periférica",
            nameEn = "Periodontitis & Peripheral Vascular Disease",
            riskEs = "Alto",
            riskEn = "High",
            stageMinIndex = 0,
            mechanismEs = "La vasoconstricción crónica priva de oxígeno a encías y capilares distales.",
            mechanismEn = "Chronic vasoconstriction starves gums and distal microvessels of oxygen.",
            consequencesEs = "Pérdida prematura de piezas dentales, cicatrización lenta y dolor en piernas al caminar.",
            consequencesEn = "Early tooth loss, slow wound healing & leg pain when walking.",
        ),
        AssociatedDisease(
            nameEs = "Degeneración Macular y Riesgo de Ceguera",
            nameEn = "Macular Degeneration & Blindness Risk",
            riskEs = "Muy alto",
            riskEn = "Very high",
            stageMinIndex = 1,
            mechanismEs = "El humo reduce el oxígeno en la retina y acelera el estrés oxidativo en el cristalino y la mácula.",
            mechanismEn = "Tobacco toxins starve the retina of oxygen and accelerate oxidative damage to the lens and macula.",
            consequencesEs = "Visión central borrosa, líneas rectas distorsionadas, manchas oscuras al leer, cataratas tempranas y pérdida visual irreversible.",
            consequencesEn = "Blurred central vision, warped straight lines, dark reading spots, early cataracts & irreversible sight loss.",
        ),
    )

    AddictionType.VAPER -> listOf(
        AssociatedDisease(
            nameEs = "EVALI (Lesión Pulmonar por Vapeo)",
            nameEn = "EVALI (Vaping-Associated Lung Injury)",
            riskEs = "Crítico",
            riskEn = "Critical",
            stageMinIndex = 0,
            mechanismEs = "Aerosoles aceitosos y aditivos térmicos desencadenan neumonitis lipoidea e inflamación alveolar aguda.",
            mechanismEn = "Heated oily solvents and additives trigger severe alveolar inflammation and lipid-laden macrophage buildup.",
            consequencesEs = "Dificultad respiratoria súbita, dolor torácico, fiebre e ingreso hospitalario incluso en personas jóvenes.",
            consequencesEn = "Sudden shortness of breath, chest pain, fever & acute hospitalization even in young adults.",
        ),
        AssociatedDisease(
            nameEs = "Bronquiolitis Obliterante ('Pulmón de Palomitas')",
            nameEn = "Bronchiolitis Obliterans ('Popcorn Lung')",
            riskEs = "Alto",
            riskEn = "High",
            stageMinIndex = 1,
            mechanismEs = "Saborizantes como el diacetilo y aldehídos fibrosan las vías respiratorias más pequeñas del pulmón.",
            mechanismEn = "Flavoring chemicals like diacetyl and aldehydes scar and narrow the lung's tiniest bronchioles.",
            consequencesEs = "Sibilancias persistentes, tos seca crónica y pérdida irreversible de flujo aéreo.",
            consequencesEn = "Persistent wheezing, chronic dry cough & irreversible small-airway airflow loss.",
        ),
        AssociatedDisease(
            nameEs = "Disfunción Endotelial e Hipertensión",
            nameEn = "Endothelial Dysfunction & Hypertension",
            riskEs = "Alto",
            riskEn = "High",
            stageMinIndex = 0,
            mechanismEs = "Las sales de nicotina elevan rápidamente la carga simpática y liberan radicales libres con metales traza (níquel, plomo).",
            mechanismEn = "High-dose nicotine salts spike sympathetic tone while trace metals induce arterial oxidative stress.",
            consequencesEs = "Rigidez arterial temprana, palpitaciones y mayor riesgo cardiovascular a medio plazo.",
            consequencesEn = "Early arterial stiffness, palpitations & elevated medium-term cardiovascular risk.",
        ),
    )

    AddictionType.ALCOHOL -> listOf(
        AssociatedDisease(
            nameEs = "Esteatosis → Hepatitis → Cirrosis Hepática",
            nameEn = "Fatty Liver → Hepatitis → Cirrhosis",
            riskEs = "Crítico",
            riskEn = "Critical",
            stageMinIndex = 1,
            mechanismEs = "El acetaldehído daña las mitocondrias hepáticas, generando grasa tóxica, inflamación y cicatrices fibrosas progresivas.",
            mechanismEn = "Acetaldehyde injures liver mitochondria, driving progressive fat buildup, hepatitis, and fibrotic scarring.",
            consequencesEs = "Insuficiencia hepática, ascitis (líquido abdominal), ictericia, hemorragias digestivas y riesgo de hepatocarcinoma.",
            consequencesEn = "Liver failure, abdominal ascites, jaundice, internal bleeding & liver cancer risk.",
        ),
        AssociatedDisease(
            nameEs = "Pancreatitis Aguda / Crónica y Gastritis",
            nameEn = "Acute / Chronic Pancreatitis & Gastritis",
            riskEs = "Muy alto",
            riskEn = "Very high",
            stageMinIndex = 0,
            mechanismEs = "El etanol activa enzimas digestivas dentro del páncreas y erosiona la mucosa gástrica.",
            mechanismEn = "Ethanol prematurely activates digestive enzymes inside the pancreas and erodes stomach lining.",
            consequencesEs = "Dolor abdominal intenso, malabsorción crónica y diabetes secundaria por destrucción pancreática.",
            consequencesEn = "Severe abdominal pain, chronic malabsorption & secondary insulin-dependent diabetes.",
        ),
        AssociatedDisease(
            nameEs = "Miocardiopatía Alcohólica y Arritmias",
            nameEn = "Alcoholic Cardiomyopathy & Arrhythmias",
            riskEs = "Alto",
            riskEn = "High",
            stageMinIndex = 1,
            mechanismEs = "Toxicidad directa sobre las fibras musculares del corazón y alteración electrolítica.",
            mechanismEn = "Direct myocardial fiber toxicity combined with electrolyte disruption.",
            consequencesEs = "Fibrilación auricular ('corazón de fin de semana'), dilatación cardíaca e insuficiencia.",
            consequencesEn = "Atrial fibrillation, heart chamber dilation & progressive heart failure.",
        ),
        AssociatedDisease(
            nameEs = "Neuropatía Periférica y Deterioro Cognitivo",
            nameEn = "Peripheral Neuropathy & Cognitive Decline",
            riskEs = "Alto",
            riskEn = "High",
            stageMinIndex = 2,
            mechanismEs = "Neurotoxicidad crónica y déficit grave de tiamina (vitamina B1).",
            mechanismEn = "Chronic neurotoxicity paired with severe thiamine (vitamin B1) deficiency.",
            consequencesEs = "Hormigueo en manos/pies, pérdida de equilibrio, lagunas de memoria y síndrome de Wernicke-Korsakoff.",
            consequencesEn = "Numbness/tingling in limbs, balance loss, memory gaps & Wernicke-Korsakoff syndrome.",
        ),
    )

    AddictionType.OTRO -> listOf(
        AssociatedDisease(
            nameEs = "Síndrome de Agotamiento Dopaminérgico y Ansiedad",
            nameEn = "Dopamine Depletion & Chronic Anxiety",
            riskEs = "Muy alto",
            riskEn = "Very high",
            stageMinIndex = 0,
            mechanismEs = "La sobreestimulación repetida reduce la densidad de receptores D2, disminuyendo la motivación natural.",
            mechanismEn = "Repeated overstimulation downregulates D2 receptors, blunting natural motivation and calm.",
            consequencesEs = "Fatiga mental, irritabilidad, insomnio persistente y episodios depresivos reactivos.",
            consequencesEn = "Mental fatigue, irritability, persistent insomnia & reactive depressive episodes.",
        ),
        AssociatedDisease(
            nameEs = "Sobrecarga Cardiovascular y Autonómica",
            nameEn = "Cardiovascular & Autonomic Strain",
            riskEs = "Alto",
            riskEn = "High",
            stageMinIndex = 1,
            mechanismEs = "Picos sostenidos de cortisol y catecolaminas elevan la resistencia vascular y reducen la variabilidad cardíaca (HRV).",
            mechanismEn = "Sustained cortisol and catecholamine surges elevate vascular resistance and suppress HRV.",
            consequencesEs = "Hipertensión sostenida, arritmias por estrés y agotamiento físico temprano.",
            consequencesEn = "Sustained hypertension, stress arrhythmias & early physical burnout.",
        ),
        AssociatedDisease(
            nameEs = "Deterioro Metabólico e Inmunológico",
            nameEn = "Metabolic & Immune Wear",
            riskEs = "Alto",
            riskEn = "High",
            stageMinIndex = 2,
            mechanismEs = "Alteración de ritmos circadianos, eje HPA y respuesta inflamatoria sistémica.",
            mechanismEn = "Disruption of circadian rhythms, HPA axis, and systemic inflammatory regulation.",
            consequencesEs = "Mayor vulnerabilidad a infecciones, inflamación crónica y desequilibrio metabólico.",
            consequencesEn = "Higher infection susceptibility, chronic inflammation & metabolic imbalance.",
        ),
    )
}
