package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.cloud.AddictionType
import com.example.local.AppLanguage
import com.example.local.BiometricSnapshotEntity
import com.example.ui.PatternSummary
import com.example.ui.RebornStrings
import com.example.ui.components.ConsequencesSimulatorCard
import com.example.ui.components.DiseasesAndDeteriorationCard
import com.example.ui.components.EnvironmentAndRealGoalsCard
import com.example.ui.components.HybridLayerBadge
import com.example.ui.components.OrganImpactComparisonCard
import com.example.ui.components.SingleRelapseImpactCard
import com.example.ui.components.VisibleAgingConsequencesCard
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.SageGlow

@Composable
fun HealthPatternsScreen(
    addictionType: AddictionType,
    dailyCostEur: Double,
    dailyUnits: Int,
    cleanDays: Int,
    goalTitle: String,
    goalTargetEur: Double,
    language: AppLanguage,
    strings: RebornStrings,
    biometrics: List<BiometricSnapshotEntity>,
    patternSummary: PatternSummary,
    onSaveGoal: (title: String, targetEur: Double) -> Unit,
    onActivateShield: () -> Unit,
    onLogResisted: () -> Unit,
    onAddBiometric: (hr: Int, hrv: Int, stress: Int, sleep: Float, source: String) -> Unit,
) {
    var showBiometricDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (language == AppLanguage.ES) "Salud y Simulador de Impacto" else "Health & Impact Simulator",
                    style = MaterialTheme.typography.headlineMedium,
                )
                HybridLayerBadge(isLocal = true, label = strings.localBadge)
            }
        }

        // Visual Anatomical Impact (Damaged vs. Recovering Organs)
        item {
            OrganImpactComparisonCard(
                addictionType = addictionType,
                cleanDays = cleanDays,
                language = language,
            )
        }

        // Clinical Associated Diseases & Progressive Deterioration Stages
        item {
            DiseasesAndDeteriorationCard(
                defaultAddictionType = addictionType,
                language = language,
            )
        }

        // Interactive Economic & Health Consequences Simulator
        item {
            ConsequencesSimulatorCard(
                addictionType = addictionType,
                dailyCostEur = dailyCostEur,
                dailyUnits = dailyUnits,
                cleanDays = cleanDays,
                language = language,
            )
        }

        // Option 1: Hour-by-hour "Just One" Relapse Simulator
        item {
            SingleRelapseImpactCard(
                addictionType = addictionType,
                cleanDays = cleanDays,
                language = language,
                onActivateShield = onActivateShield,
                onLogResisted = onLogResisted,
            )
        }

        // Option 3: Visible Aging & Daily Consequences (1, 3, 5 Years)
        item {
            VisibleAgingConsequencesCard(
                addictionType = addictionType,
                cleanDays = cleanDays,
                language = language,
            )
        }

        // Option 4: Real-Life Savings Goal & Family Environment Impact
        item {
            EnvironmentAndRealGoalsCard(
                addictionType = addictionType,
                cleanDays = cleanDays,
                dailyCostEur = dailyCostEur,
                dailyUnits = dailyUnits,
                goalTitle = goalTitle,
                goalTargetEur = goalTargetEur,
                language = language,
                onSaveGoal = onSaveGoal,
            )
        }

        // Biological recovery milestones
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Favorite, contentDescription = null, tint = SageGlow)
                        Text(
                            if (language == AppLanguage.ES) "Recuperación fisiológica" else "Physiological recovery",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    val milestones = listOf(
                        Triple(if (language == AppLanguage.ES) "Ritmo cardíaco estable" else "Heart rate stabilizes", 1, cleanDays >= 1),
                        Triple(if (language == AppLanguage.ES) "Gusto y olfato mejorados" else "Taste & smell improve", 2, cleanDays >= 2),
                        Triple(if (language == AppLanguage.ES) "Circulación y energía" else "Circulation & energy", 14, cleanDays >= 14),
                        Triple(if (language == AppLanguage.ES) "Capacidad pulmonar" else "Lung capacity boost", 30, cleanDays >= 30),
                        Triple(if (language == AppLanguage.ES) "Reinicio dopaminérgico" else "Dopamine receptor reset", 90, cleanDays >= 90),
                    )
                    milestones.forEach { (label, targetDays, reached) ->
                        val progress = (cleanDays.toFloat() / targetDays.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                                Text(if (reached) "100%" else "${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(7.dp),
                            )
                        }
                    }
                }
            }
        }

        // Wearable Biometrics (Local Only)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Watch, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.biometricsTitle, style = MaterialTheme.typography.titleMedium)
                        }
                        Button(
                            onClick = { showBiometricDialog = true },
                            modifier = Modifier.testTag("add_biometric_button"),
                        ) {
                            Text(if (language == AppLanguage.ES) "+ Lectura" else "+ Reading")
                        }
                    }

                    val latest = biometrics.firstOrNull()
                    if (latest == null) {
                        Text(
                            if (language == AppLanguage.ES)
                                "Sincroniza o registra pulso (BPM), HRV y sueño desde tu wearable. Nunca sale del teléfono."
                            else
                                "Log wearable BPM, HRV, and sleep locally. Never uploaded.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            BioStat("${latest.heartRateBpm} bpm", "Pulso")
                            BioStat("${latest.hrvMs} ms", "HRV")
                            BioStat("${latest.stressLevel}%", "Estrés")
                            BioStat("${latest.sleepHours} h", "Sueño")
                        }
                        Text(
                            "Fuente local: ${latest.sourceLabel} · ${biometrics.size} registros cifrados",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Consumption Patterns & NRT Therapies Chart (Local Only)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Timeline, contentDescription = null, tint = DawnAmber)
                        Text(strings.patternsTitle, style = MaterialTheme.typography.titleMedium)
                    }

                    if (patternSummary.totalCravings == 0) {
                        Text(
                            if (language == AppLanguage.ES)
                                "Registra tus impulsos desde Inicio para ver patrones por trigger y efectividad de terapias sustitutivas."
                            else
                                "Log cravings from Home to analyze triggers and NRT effectiveness.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            BioStat("${patternSummary.resistedPercent}%", if (language == AppLanguage.ES) "Superados" else "Overcome")
                            BioStat(patternSummary.topTrigger, "Top Trigger")
                            BioStat(patternSummary.topTherapy, "Top Terapia")
                        }
                        Spacer(Modifier.height(4.dp))
                        val bars = patternSummary.recentIntensities
                        Canvas(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                            val count = bars.size.coerceAtLeast(1)
                            val barW = (size.width / (count * 2f)).coerceAtLeast(16f)
                            val step = size.width / count
                            bars.forEachIndexed { i, v ->
                                val frac = (v / 10f).coerceIn(0.1f, 1f)
                                val h = size.height * frac
                                drawRoundRect(
                                    color = if (v >= 7) DawnAmber else SageGlow,
                                    topLeft = Offset(i * step + (step - barW) / 2f, size.height - h),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(10f, 10f),
                                )
                            }
                        }
                        Text(
                            "Intensidad media reciente: ${String.format("%.1f", patternSummary.avgIntensity)}/10",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showBiometricDialog) {
        var hr by remember { mutableStateOf("68") }
        var hrv by remember { mutableStateOf("54") }
        var stress by remember { mutableStateOf("28") }
        var sleep by remember { mutableStateOf("7.5") }
        AlertDialog(
            onDismissRequest = { showBiometricDialog = false },
            title = { Text(strings.biometricsTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = hr, onValueChange = { hr = it.filter { c -> c.isDigit() } }, label = { Text("Pulso (BPM)") })
                    OutlinedTextField(value = hrv, onValueChange = { hrv = it.filter { c -> c.isDigit() } }, label = { Text("HRV (ms)") })
                    OutlinedTextField(value = stress, onValueChange = { stress = it.filter { c -> c.isDigit() } }, label = { Text("Estrés (0-100%)") })
                    OutlinedTextField(value = sleep, onValueChange = { sleep = it }, label = { Text("Sueño (horas)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddBiometric(
                        hr.toIntOrNull() ?: 68,
                        hrv.toIntOrNull() ?: 54,
                        stress.toIntOrNull() ?: 28,
                        sleep.replace(',', '.').toFloatOrNull() ?: 7.5f,
                        "Health Connect / Wearable",
                    )
                    showBiometricDialog = false
                }) { Text(if (language == AppLanguage.ES) "Guardar local" else "Save locally") }
            },
            dismissButton = { TextButton(onClick = { showBiometricDialog = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun BioStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
