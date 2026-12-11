package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.cloud.AddictionType
import com.example.local.AppLanguage
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.SageGlow
import com.example.ui.theme.TerracottaAlert
import java.util.Locale
import kotlin.math.ceil

private data class VisibleDomainRow(
    val domainEs: String,
    val domainEn: String,
    val harmEs: String,
    val harmEn: String,
    val healEs: String,
    val healEn: String,
)

@Composable
fun VisibleAgingConsequencesCard(
    addictionType: AddictionType,
    cleanDays: Int,
    language: AppLanguage,
) {
    val horizons = listOf(1, 3, 5)
    var selectedYearIdx by remember { mutableIntStateOf(0) }
    val selectedYears = horizons[selectedYearIdx]
    val rows = remember(addictionType, selectedYears) {
        buildVisibleAgingRows(addictionType, selectedYears)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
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
                    Icon(Icons.Filled.Face, contentDescription = null, tint = DawnAmber)
                    Column {
                        Text(
                            text = if (language == AppLanguage.ES)
                                "Envejecimiento y Consecuencias Visibles"
                            else
                                "Aging & Visible Consequences",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (language == AppLanguage.ES)
                                "Piel, dentadura, voz y descanso a $selectedYears ${if (selectedYears == 1) "año" else "años"}"
                            else
                                "Skin, teeth, voice & sleep in $selectedYears ${if (selectedYears == 1) "year" else "years"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                horizons.forEachIndexed { idx, yrs ->
                    SegmentedButton(
                        selected = selectedYearIdx == idx,
                        onClick = { selectedYearIdx = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, horizons.size),
                        modifier = Modifier.testTag("aging_year_${yrs}"),
                    ) {
                        Text(if (language == AppLanguage.ES) "$yrs ${if (yrs == 1) "año" else "años"}" else "${yrs}y")
                    }
                }
            }

            // Skin & Cellular Oxygenation Indicator tied to user's clean days
            val cellularGlow = (0.30f + (cleanDays / 90f) * 0.70f).coerceIn(0.30f, 1f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = if (language == AppLanguage.ES) "Oxigenación facial y colágeno actual" else "Current facial oxygen & collagen",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text("${(cellularGlow * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                LinearProgressIndicator(
                    progress = { cellularGlow },
                    color = SageGlow,
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                )
            }

            rows.forEach { row ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (language == AppLanguage.ES) row.domainEs else row.domainEn,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TerracottaAlert.copy(alpha = 0.14f))
                                .padding(8.dp),
                        ) {
                            Text(
                                text = if (language == AppLanguage.ES) "Si consumes" else "If continuing",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TerracottaAlert,
                            )
                            Text(
                                text = if (language == AppLanguage.ES) row.harmEs else row.harmEn,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SageGlow.copy(alpha = 0.16f))
                                .padding(8.dp),
                        ) {
                            Text(
                                text = if (language == AppLanguage.ES) "Libre" else "Clean",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF1B5E20),
                            )
                            Text(
                                text = if (language == AppLanguage.ES) row.healEs else row.healEn,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnvironmentAndRealGoalsCard(
    addictionType: AddictionType,
    cleanDays: Int,
    dailyCostEur: Double,
    dailyUnits: Int,
    goalTitle: String,
    goalTargetEur: Double,
    language: AppLanguage,
    onSaveGoal: (title: String, targetEur: Double) -> Unit,
) {
    var showEditGoalDialog by remember { mutableStateOf(false) }

    val savedSoFar = cleanDays * dailyCostEur
    val safeTarget = goalTargetEur.coerceAtLeast(20.0)
    val goalProgress = (savedSoFar / safeTarget).toFloat().coerceIn(0f, 1f)
    val remainingEur = (safeTarget - savedSoFar).coerceAtLeast(0.0)
    val daysToGoal = if (dailyCostEur > 0.0 && remainingEur > 0.0) ceil(remainingEur / dailyCostEur).toInt() else 0

    // Passive & Family Environment impact calculations
    val totalUnitsAvoided = cleanDays * dailyUnits.coerceAtLeast(1)
    val calmHoursWithLovedOnes = (cleanDays * 1.25).coerceAtLeast(0.0)
    val passiveImpactHeadline = when (addictionType) {
        AddictionType.TABACO -> if (language == AppLanguage.ES)
            "$totalUnitsAvoided cigarrillos sin humo pasivo en casa"
        else
            "$totalUnitsAvoided cigarettes of second-hand smoke avoided"
        AddictionType.VAPER -> if (language == AppLanguage.ES)
            "$totalUnitsAvoided caladas de aerosol y níquel evitadas cerca de los tuyos"
        else
            "$totalUnitsAvoided toxic aerosol puffs kept away from family"
        AddictionType.ALCOHOL -> if (language == AppLanguage.ES)
            "$totalUnitsAvoided copas evitadas · Hogar más sereno y predecible"
        else
            "$totalUnitsAvoided drinks avoided · Calmer, safer home presence"
        AddictionType.OTRO -> if (language == AppLanguage.ES)
            "$totalUnitsAvoided episodios evitados · Entorno libre de tensión"
        else
            "$totalUnitsAvoided episodes avoided · Stress-free home environment"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = if (language == AppLanguage.ES) "Metas Reales y Tu Entorno" else "Real Goals & Your Surroundings",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (language == AppLanguage.ES)
                                "Convierte tu ahorro y calma en vivencias tangibles"
                            else
                                "Turn savings & clarity into tangible milestones",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = { showEditGoalDialog = true },
                    modifier = Modifier.testTag("edit_real_goal_button"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = if (language == AppLanguage.ES) "Editar meta" else "Edit goal")
                }
            }

            // Personal Real-Life Goal Progress Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(goalTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = String.format(Locale.US, "%.0f / %.0f €", savedSoFar, safeTarget),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                LinearProgressIndicator(
                    progress = { goalProgress },
                    color = SageGlow,
                    modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50)),
                )
                Text(
                    text = if (remainingEur <= 0.0) {
                        if (language == AppLanguage.ES) "¡Meta desbloqueada con tu recuperación!" else "Goal unlocked by your recovery!"
                    } else if (language == AppLanguage.ES) {
                        "Faltan ${String.format(Locale.US, "%.0f €", remainingEur)} (≈ $daysToGoal días más limpio)"
                    } else {
                        "${String.format(Locale.US, "%.0f €", remainingEur)} left (≈ $daysToGoal clean days)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Quick Preset Goals
            val presets = listOf(
                (if (language == AppLanguage.ES) "Escapada finde" else "Weekend trip") to 250.0,
                (if (language == AppLanguage.ES) "Smartphone / PC" else "Phone / Laptop") to 950.0,
                (if (language == AppLanguage.ES) "Viaje soñado" else "Dream trip") to 2500.0,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                presets.forEach { (presetTitle, presetEur) ->
                    FilterChip(
                        selected = goalTitle == presetTitle && goalTargetEur.toInt() == presetEur.toInt(),
                        onClick = { onSaveGoal(presetTitle, presetEur) },
                        label = { Text("$presetTitle (${presetEur.toInt()}€)") },
                    )
                }
            }

            // Family / Passive Environment Protection Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.FamilyRestroom, contentDescription = null, tint = DawnAmber, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (language == AppLanguage.ES) "Impacto en tu familia y entorno" else "Impact on family & loved ones",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                Text(passiveImpactHeadline, style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.NightsStay, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (language == AppLanguage.ES)
                            String.format(Locale.US, "+%.0f horas de presencia tranquila sin ansiedad ni resaca.", calmHoursWithLovedOnes)
                        else
                            String.format(Locale.US, "+%.0f hours of calm, anxiety-free presence with loved ones.", calmHoursWithLovedOnes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showEditGoalDialog) {
        var titleInput by remember { mutableStateOf(goalTitle) }
        var targetInput by remember { mutableStateOf(goalTargetEur.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { showEditGoalDialog = false },
            title = { Text(if (language == AppLanguage.ES) "Tu meta personal" else "Your personal goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it.take(40) },
                        label = { Text(if (language == AppLanguage.ES) "¿Qué quieres lograr?" else "What are you saving for?") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text(if (language == AppLanguage.ES) "Importe objetivo (€)" else "Target amount (€)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = targetInput.toDoubleOrNull() ?: 1200.0
                    onSaveGoal(titleInput, amt)
                    showEditGoalDialog = false
                }) { Text(if (language == AppLanguage.ES) "Guardar" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditGoalDialog = false }) { Text(if (language == AppLanguage.ES) "Cancelar" else "Cancel") }
            },
        )
    }
}

private fun buildVisibleAgingRows(type: AddictionType, years: Int): List<VisibleDomainRow> = when (type) {
    AddictionType.TABACO, AddictionType.VAPER -> listOf(
        VisibleDomainRow(
            domainEs = "Piel y Rostro (${years}A)",
            domainEn = "Skin & Face (${years}Y)",
            harmEs = if (years == 1) "Tono apagado, ojeras y menor microcirculación." else "Arrugas marcadas alrededor de labios y ojos; pérdida de colágeno.",
            harmEn = if (years == 1) "Dull tone, dark circles & reduced microcirculation." else "Deep lip/eye lines & accelerated collagen breakdown.",
            healEs = "Rostro más luminoso, hidratado y elasticidad recuperada.",
            healEn = "Brighter complexion, hydrated skin & restored elasticity.",
        ),
        VisibleDomainRow(
            domainEs = "Sonrisa y Encías",
            domainEn = "Teeth & Gums",
            harmEs = if (years == 1) "Manchas amarillas y retracción gingival incipiente." else "Tinciones profundas, halitosis crónica y riesgo periodontal alto.",
            harmEn = if (years == 1) "Yellow staining & early gum recession." else "Deep staining, chronic bad breath & high periodontal risk.",
            healEs = "Encías rosadas con riego normal y aliento fresco real.",
            healEn = "Healthy pink gums & naturally fresh breath.",
        ),
        VisibleDomainRow(
            domainEs = "Voz, Aliento y Energía",
            domainEn = "Voice & Physical Stamina",
            harmEs = "Tos matinal persistente, voz áspera y fatiga al subir escaleras.",
            harmEn = "Morning cough, raspy voice & shortness of breath on stairs.",
            healEs = "Respiración amplia, voz clara y resistencia física estable.",
            healEn = "Clear voice, deep lung capacity & steady stamina.",
        ),
    )

    AddictionType.ALCOHOL -> listOf(
        VisibleDomainRow(
            domainEs = "Piel, Ojos y Rostro (${years}A)",
            domainEn = "Skin & Eyes (${years}Y)",
            harmEs = if (years == 1) "Hinchazón matinal, capilares rotos y deshidratación." else "Enrojecimiento crónico, flacidez facial y aspecto fatigado.",
            harmEn = if (years == 1) "Morning puffiness, broken capillaries & dehydration." else "Chronic redness, facial sagging & fatigued look.",
            healEs = "Contorno facial desinflamado, mirada limpia y piel hidratada.",
            healEn = "Depuffed face, bright eyes & balanced skin hydration.",
        ),
        VisibleDomainRow(
            domainEs = "Composición Corporal",
            domainEn = "Body Composition",
            harmEs = "Acumulación de grasa visceral abdominal y picos glucémicos.",
            harmEn = "Visceral abdominal fat gain & metabolic spikes.",
            healEs = "Metabolismo ligero y pérdida progresiva de inflamación.",
            healEn = "Lighter metabolism & steady reduction of bloating.",
        ),
        VisibleDomainRow(
            domainEs = "Descanso y Claridad Mental",
            domainEn = "Sleep & Mental Clarity",
            harmEs = "Sueño superficial sin REM real y niebla mental frecuente.",
            harmEn = "Fragmented non-REM sleep & recurring brain fog.",
            healEs = "Sueño profundo reparador y mañanas despejadas.",
            healEn = "Deep restorative sleep & sharp mornings.",
        ),
    )

    AddictionType.OTRO -> listOf(
        VisibleDomainRow(
            domainEs = "Expresión y Vitalidad (${years}A)",
            domainEn = "Vitality & Posture (${years}Y)",
            harmEs = "Signos visibles de fatiga, tensión mandibular y ojeras.",
            harmEn = "Visible fatigue signs, jaw tension & dark circles.",
            healEs = "Expresión serena, energía sostenida y mejor postura.",
            healEn = "Calm expression, sustained energy & better posture.",
        ),
        VisibleDomainRow(
            domainEs = "Sueño y Descanso",
            domainEn = "Sleep Quality",
            harmEs = "Ciclos irregulares y despertares por ansiedad.",
            harmEn = "Irregular sleep cycles & anxiety wake-ups.",
            healEs = "Descanso continuo y regulación natural del ánimo.",
            healEn = "Continuous rest & natural mood balance.",
        ),
    )
}
