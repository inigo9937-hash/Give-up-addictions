package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cloud.AddictionType
import com.example.local.AppLanguage
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.SageGlow
import com.example.ui.theme.TerracottaAlert
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

private enum class SimulatorScenario { COMPARE_BOTH, IF_YOU_CONTINUE, IF_YOU_STAY_CLEAN }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConsequencesSimulatorCard(
    addictionType: AddictionType,
    dailyCostEur: Double,
    dailyUnits: Int,
    cleanDays: Int,
    language: AppLanguage,
) {
    var horizonMonthsFloat by remember { mutableFloatStateOf(12f) }
    var scenario by remember { mutableStateOf(SimulatorScenario.COMPARE_BOTH) }
    val months = horizonMonthsFloat.roundToInt().coerceIn(1, 120)
    val projectedDays = months * 30.4375

    val safeDailyCost = dailyCostEur.coerceAtLeast(1.0)
    val safeDailyUnits = dailyUnits.coerceAtLeast(1)

    // Financial calculations
    val directMoneyImpact = safeDailyCost * projectedDays
    val yearlyCost = safeDailyCost * 365.0
    val years = months / 12.0
    // Future value of monthly contributions compounded at 6% annual return
    val monthlyContribution = safeDailyCost * 30.4375
    val monthlyRate = 0.06 / 12.0
    val compoundPotential = monthlyContribution * (((1.0 + monthlyRate).pow(months.toDouble()) - 1.0) / monthlyRate)
    val totalUnitsProjected = (safeDailyUnits * projectedDays).roundToInt()

    // Clinical statistical estimates per habit
    val organ = remember(addictionType) { OrganFocus.defaultFor(addictionType) }
    val lifeDaysRecovered = when (addictionType) {
        AddictionType.TABACO -> (totalUnitsProjected * 11.0) / (60.0 * 24.0) // ~11 min/cigarette stat
        AddictionType.VAPER -> (totalUnitsProjected * 6.0) / (60.0 * 24.0)
        AddictionType.ALCOHOL -> (projectedDays * safeDailyUnits * 22.0) / (60.0 * 24.0)
        AddictionType.OTRO -> (projectedDays * 1.5) / 24.0
    }
    val organRecoveryScore = ((cleanDays + projectedDays) / 180.0).coerceIn(0.05, 1.0).toFloat()
    val organDamageRiskScore = (0.28f + (months / 120f) * 0.72f).coerceIn(0.28f, 1.0f)

    val toxicLoadLabel = when (addictionType) {
        AddictionType.TABACO -> {
            val tarGrams = totalUnitsProjected * 0.010 // ~10mg tar per cig
            if (language == AppLanguage.ES) String.format(Locale.US, "%.0f g de alquitrán", tarGrams)
            else String.format(Locale.US, "%.0f g of tar", tarGrams)
        }
        AddictionType.VAPER -> {
            val mlAerosol = totalUnitsProjected * 0.4
            if (language == AppLanguage.ES) String.format(Locale.US, "%.1f L de aerosol", mlAerosol / 1000.0)
            else String.format(Locale.US, "%.1f L aerosol", mlAerosol / 1000.0)
        }
        AddictionType.ALCOHOL -> {
            val pureAlcoholLiters = (totalUnitsProjected * 14.0) / 789.0 // 14g ethanol per drink
            if (language == AppLanguage.ES) String.format(Locale.US, "%.1f L de etanol puro", pureAlcoholLiters)
            else String.format(Locale.US, "%.1f L pure ethanol", pureAlcoholLiters)
        }
        AddictionType.OTRO -> {
            if (language == AppLanguage.ES) "$totalUnitsProjected episodios tóxicos"
            else "$totalUnitsProjected toxic episodes"
        }
    }

    val tangibleEquivalent = tangiblePurchaseLabel(directMoneyImpact, language)
    val horizonText = formatHorizonLabel(months, language)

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
                    Icon(Icons.Filled.AutoGraph, contentDescription = null, tint = DawnAmber)
                    Column {
                        Text(
                            text = if (language == AppLanguage.ES) "Simulador de Consecuencias" else "Consequences Simulator",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (language == AppLanguage.ES)
                                "Salud y economía proyectadas a $horizonText"
                            else
                                "Projected health & finances over $horizonText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = horizonText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ForestDeep,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(DawnAmber)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            // Quick Horizon Presets
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val presets = listOf(1f to "1M", 6f to "6M", 12f to "1A", 36f to "3A", 60f to "5A", 120f to "10A")
                presets.forEach { (m, tag) ->
                    FilterChip(
                        selected = months == m.toInt(),
                        onClick = { horizonMonthsFloat = m },
                        label = { Text(tag) },
                        modifier = Modifier.testTag("sim_horizon_${tag.lowercase()}"),
                    )
                }
            }

            Slider(
                value = horizonMonthsFloat,
                onValueChange = { horizonMonthsFloat = it },
                valueRange = 1f..120f,
                colors = SliderDefaults.colors(
                    thumbColor = DawnAmber,
                    activeTrackColor = SageGlow,
                    inactiveTrackColor = TerracottaAlert.copy(alpha = 0.35f),
                ),
                modifier = Modifier.testTag("consequences_horizon_slider"),
            )

            // Scenario Focus Switch
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(
                    SimulatorScenario.COMPARE_BOTH to (if (language == AppLanguage.ES) "Comparar" else "Compare"),
                    SimulatorScenario.IF_YOU_CONTINUE to (if (language == AppLanguage.ES) "Si consumes" else "If continuing"),
                    SimulatorScenario.IF_YOU_STAY_CLEAN to (if (language == AppLanguage.ES) "Si te liberas" else "If quit"),
                )
                options.forEachIndexed { idx, (sc, label) ->
                    SegmentedButton(
                        selected = scenario == sc,
                        onClick = { scenario = sc },
                        shape = SegmentedButtonDefaults.itemShape(idx, options.size),
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }

            // Divergence Curve Chart: Saved Wealth vs. Burned Money
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0A1410))
                    .padding(14.dp),
            ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (scenario == SimulatorScenario.IF_YOU_CONTINUE)
                                (if (language == AppLanguage.ES) "Pérdida acumulada" else "Cumulative loss")
                            else
                                (if (language == AppLanguage.ES) "Curva de divergencia (€)" else "Financial divergence (€)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                        Text(
                            text = String.format(Locale.US, "±%.0f €", directMoneyImpact),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (scenario == SimulatorScenario.IF_YOU_CONTINUE) TerracottaAlert else SageGlow,
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 8.dp),
                    ) {
                        val w = size.width
                        val h = size.height
                        val midY = h * 0.5f

                        // Zero baseline
                        drawLine(
                            color = Color.White.copy(alpha = 0.18f),
                            start = Offset(0f, midY),
                            end = Offset(w, midY),
                            strokeWidth = 2f,
                        )

                        val showClean = scenario != SimulatorScenario.IF_YOU_CONTINUE
                        val showContinue = scenario != SimulatorScenario.IF_YOU_STAY_CLEAN

                        if (showClean) {
                            val cleanPath = Path().apply {
                                moveTo(0f, midY)
                                quadraticTo(w * 0.5f, midY - h * 0.18f, w, h * 0.08f)
                            }
                            drawPath(cleanPath, color = SageGlow, style = Stroke(width = 6f, cap = StrokeCap.Round))

                            // Compound interest bonus curve in amber
                            val compoundPath = Path().apply {
                                moveTo(0f, midY)
                                quadraticTo(w * 0.55f, midY - h * 0.25f, w, h * 0.02f)
                            }
                            drawPath(
                                compoundPath,
                                color = DawnAmber.copy(alpha = 0.75f),
                                style = Stroke(width = 3.5f, cap = StrokeCap.Round),
                            )
                            drawCircle(SageGlow, radius = 8f, center = Offset(w, h * 0.08f))
                        }

                        if (showContinue) {
                            val lossPath = Path().apply {
                                moveTo(0f, midY)
                                quadraticTo(w * 0.5f, midY + h * 0.18f, w, h * 0.92f)
                            }
                            drawPath(lossPath, color = TerracottaAlert, style = Stroke(width = 6f, cap = StrokeCap.Round))
                            drawCircle(TerracottaAlert, radius = 8f, center = Offset(w, h * 0.92f))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Hoy", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                        if (scenario != SimulatorScenario.IF_YOU_CONTINUE) {
                            Text(
                                text = if (language == AppLanguage.ES) "● Ahorro + 6% interés" else "● Saved + 6% return",
                                style = MaterialTheme.typography.labelSmall,
                                color = DawnAmber,
                            )
                        }
                        Text(horizonText, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                    }
                }
            }

            // Economic Consequences Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = DawnAmber, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (language == AppLanguage.ES) "Consecuencias Económicas" else "Economic Consequences",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }

                if (scenario != SimulatorScenario.IF_YOU_STAY_CLEAN) {
                    ConsequenceMetricRow(
                        icon = Icons.Filled.TrendingDown,
                        tint = TerracottaAlert,
                        label = if (language == AppLanguage.ES) "Dinero quemado si sigues" else "Money burned if continuing",
                        value = String.format(Locale.US, "-%.0f €", directMoneyImpact),
                        subtext = String.format(Locale.US, "%.0f €/año · %d unidades consumidas", yearlyCost, totalUnitsProjected),
                    )
                }

                if (scenario != SimulatorScenario.IF_YOU_CONTINUE) {
                    ConsequenceMetricRow(
                        icon = Icons.Filled.TrendingUp,
                        tint = SageGlow,
                        label = if (language == AppLanguage.ES) "Patrimonio recuperado si paras" else "Wealth saved if quitting",
                        value = String.format(Locale.US, "+%.0f €", directMoneyImpact),
                        subtext = if (language == AppLanguage.ES)
                            "Invertido al 6%/año: ${String.format(Locale.US, "%.0f €", compoundPotential)} · Equivale a: $tangibleEquivalent"
                        else
                            "Invested at 6%/yr: ${String.format(Locale.US, "%.0f €", compoundPotential)} · Equals: $tangibleEquivalent",
                    )
                }
            }

            // Health Consequences Panel with Dynamic Visual Organ State
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0A120F))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = TerracottaAlert, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (language == AppLanguage.ES) "Consecuencias en tu Salud (${organ.labelEs})" else "Health Consequences (${organ.labelEn})",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                }

                // Dynamic Organ Consequence Preview Thumbnail reacting to scenario & time horizon
                val saturation = when (scenario) {
                    SimulatorScenario.IF_YOU_CONTINUE -> (1f - organDamageRiskScore * 0.65f).coerceIn(0.25f, 1f)
                    SimulatorScenario.IF_YOU_STAY_CLEAN -> (0.65f + organRecoveryScore * 0.45f).coerceIn(0.65f, 1.15f)
                    SimulatorScenario.COMPARE_BOTH -> 1.0f
                }
                val colorMatrix = remember(saturation) { ColorMatrix().apply { setToSaturation(saturation) } }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black),
                    ) {
                        Image(
                            painter = painterResource(id = organ.drawableRes),
                            contentDescription = organ.labelEs,
                            contentScale = ContentScale.Crop,
                            colorFilter = ColorFilter.colorMatrix(colorMatrix),
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            if (scenario == SimulatorScenario.IF_YOU_CONTINUE)
                                                TerracottaAlert.copy(alpha = 0.45f)
                                            else
                                                Color.Black.copy(alpha = 0.55f),
                                        )
                                    )
                                ),
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (scenario == SimulatorScenario.IF_YOU_CONTINUE) {
                                if (language == AppLanguage.ES) "Carga tóxica: $toxicLoadLabel" else "Toxic load: $toxicLoadLabel"
                            } else {
                                if (language == AppLanguage.ES) "Toxinas evitadas: $toxicLoadLabel" else "Toxins avoided: $toxicLoadLabel"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (scenario == SimulatorScenario.IF_YOU_CONTINUE) TerracottaAlert else DawnAmber,
                        )
                        Text(
                            text = if (language == AppLanguage.ES)
                                "Vida saludable estimada recuperada: +${String.format(Locale.US, "%.1f", lifeDaysRecovered)} días (${years.roundToInt().coerceAtLeast(0)}a horizonte)"
                            else
                                "Estimated healthy life reclaimed: +${String.format(Locale.US, "%.1f", lifeDaysRecovered)} days",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }

                if (scenario != SimulatorScenario.IF_YOU_STAY_CLEAN) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                if (language == AppLanguage.ES) "Deterioro orgánico acumulado si sigues" else "Organ strain if continuing",
                                style = MaterialTheme.typography.labelSmall,
                                color = TerracottaAlert,
                            )
                            Text("${(organDamageRiskScore * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TerracottaAlert)
                        }
                        LinearProgressIndicator(
                            progress = { organDamageRiskScore },
                            color = TerracottaAlert,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                        )
                    }
                }

                if (scenario != SimulatorScenario.IF_YOU_CONTINUE) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                if (language == AppLanguage.ES) "Regeneración fisiológica si paras" else "Physiological recovery if quitting",
                                style = MaterialTheme.typography.labelSmall,
                                color = SageGlow,
                            )
                            Text("${(organRecoveryScore * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = SageGlow)
                        }
                        LinearProgressIndicator(
                            progress = { organRecoveryScore },
                            color = SageGlow,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsequenceMetricRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    value: String,
    subtext: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp).padding(top = 2.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = MaterialTheme.typography.bodyMedium)
                Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tint)
            }
            Spacer(Modifier.height(2.dp))
            Text(subtext, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatHorizonLabel(months: Int, language: AppLanguage): String = when {
    months < 12 -> if (language == AppLanguage.ES) "$months mes${if (months == 1) "" else "es"}" else "$months mo"
    months % 12 == 0 -> {
        val yrs = months / 12
        if (language == AppLanguage.ES) "$yrs año${if (yrs == 1) "" else "s"}" else "$yrs yr${if (yrs == 1) "" else "s"}"
    }
    else -> {
        val yrs = months / 12
        val rem = months % 12
        if (language == AppLanguage.ES) "${yrs}a ${rem}m" else "${yrs}y ${rem}m"
    }
}

private fun tangiblePurchaseLabel(eur: Double, language: AppLanguage): String = when {
    eur < 250 -> if (language == AppLanguage.ES) "escapada de fin de semana" else "weekend getaway"
    eur < 1200 -> if (language == AppLanguage.ES) "smartphone o portátil nuevo" else "new laptop or phone"
    eur < 4000 -> if (language == AppLanguage.ES) "viaje internacional completo" else "international vacation"
    eur < 12000 -> if (language == AppLanguage.ES) "moto o coche de ocasión" else "used car or motorbike"
    else -> if (language == AppLanguage.ES) "coche nuevo o entrada de vivienda" else "new car or home down payment"
}
