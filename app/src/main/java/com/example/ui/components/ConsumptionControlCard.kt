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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.cloud.UserProfile
import com.example.local.AppLanguage
import com.example.local.ConsumptionLogEntity
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.SageGlow
import com.example.ui.theme.TerracottaAlert
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ConsumptionControlCard(
    profile: UserProfile,
    addiction: AddictionType,
    consumptionLogs: List<ConsumptionLogEntity>,
    language: AppLanguage,
    onLogConsumption: (units: Int, triggerNote: String, resetStreak: Boolean) -> Unit,
    onDeleteLog: (Long) -> Unit,
    onUpdateBaseline: (AddictionType, Int, Double) -> Unit,
) {
    var showLogDialog by remember { mutableStateOf(false) }
    var showEditBaselineDialog by remember { mutableStateOf(false) }

    val startOfTodayMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val baselineUnits = profile.dailyUnits.toInt().coerceAtLeast(1)
    val todayConsumed = remember(consumptionLogs, startOfTodayMillis) {
        consumptionLogs.filter { it.recordedAtMillis >= startOfTodayMillis }.sumOf { it.unitsConsumed }
    }
    val todayAvoided = (baselineUnits - todayConsumed).coerceAtLeast(0)
    val todayRatio = (todayConsumed.toFloat() / baselineUnits.toFloat()).coerceIn(0f, 1f)
    val barColor = when {
        todayConsumed == 0 -> SageGlow
        todayConsumed < baselineUnits -> DawnAmber
        else -> TerracottaAlert
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            .testTag("consumption_control_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = if (language == AppLanguage.ES) "Registro y Conteo de Consumo" else "Consumption Log & Baseline",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (language == AppLanguage.ES)
                                "Base previa: $baselineUnits ${addiction.unitNameEs}/día · ${String.format(Locale.US, "%.2f", profile.dailyCostEur)} €/día"
                            else
                                "Prior baseline: $baselineUnits ${addiction.unitNameEn}/day · €${String.format(Locale.US, "%.2f", profile.dailyCostEur)}/day",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(
                    onClick = { showEditBaselineDialog = true },
                    modifier = Modifier.testTag("edit_baseline_button"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (language == AppLanguage.ES) "Editar base" else "Edit base")
                }
            }

            // Today's consumption status vs baseline
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (language == AppLanguage.ES)
                            "Consumo hoy: $todayConsumed ${addiction.unitNameEs}"
                        else
                            "Consumed today: $todayConsumed ${addiction.unitNameEn}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (todayConsumed == 0) SageGlow else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (language == AppLanguage.ES)
                            "Evitados hoy: $todayAvoided/$baselineUnits"
                        else
                            "Avoided today: $todayAvoided/$baselineUnits",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LinearProgressIndicator(
                    progress = { if (todayConsumed == 0) 1f else todayRatio },
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                )
                Text(
                    text = when {
                        todayConsumed == 0 && language == AppLanguage.ES ->
                            "Llevas 0 ${addiction.unitNameEs} hoy. Si estás reduciendo poco a poco o tuviste un consumo, regístralo aquí para ajustar el conteo real."
                        todayConsumed == 0 ->
                            "0 ${addiction.unitNameEn} logged today. Log any slip or gradual reduction count here for accurate tracking."
                        todayConsumed < baselineUnits && language == AppLanguage.ES ->
                            "Por debajo de tu base diaria ($todayConsumed vs $baselineUnits). Cada unidad menos cuenta."
                        todayConsumed < baselineUnits ->
                            "Below your daily baseline ($todayConsumed vs $baselineUnits). Every reduction helps."
                        language == AppLanguage.ES ->
                            "Alcanzaste o superaste tu base previa hoy. Usa el Modo Escudo o registra el disparador sin culpa."
                        else ->
                            "Reached prior baseline today. Use Shield Mode or note your trigger without guilt."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedButton(
                onClick = { showLogDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("log_consumption_button"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(
                    if (language == AppLanguage.ES)
                        "Registrar consumo (${addiction.unitNameEs})"
                    else
                        "Log consumption (${addiction.unitNameEn})"
                )
            }

            if (consumptionLogs.isNotEmpty()) {
                val fmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (language == AppLanguage.ES) "Últimos registros locales" else "Recent local entries",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    consumptionLogs.take(3).forEach { entry ->
                        val entryAddiction = AddictionType.fromRaw(entry.addictionType)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${entry.unitsConsumed} ${if (language == AppLanguage.ES) entryAddiction.unitNameEs else entryAddiction.unitNameEn}" +
                                        (if (entry.triggerNote.isNotBlank()) " · ${entry.triggerNote}" else ""),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = "${fmt.format(Date(entry.recordedAtMillis))} · " +
                                        if (entry.reductionMode) {
                                            if (language == AppLanguage.ES) "Modo reducción" else "Reduction mode"
                                        } else {
                                            if (language == AppLanguage.ES) "Reinicio de racha" else "Streak reset"
                                        },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteLog(entry.id) },
                                modifier = Modifier.testTag("delete_consumption_${entry.id}"),
                            ) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = if (language == AppLanguage.ES) "Eliminar registro" else "Delete entry",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        LogConsumptionDialog(
            addiction = addiction,
            language = language,
            onDismiss = { showLogDialog = false },
            onConfirm = { units, triggerNote, resetStreak ->
                onLogConsumption(units, triggerNote, resetStreak)
                showLogDialog = false
            },
        )
    }

    if (showEditBaselineDialog) {
        EditBaselineDialog(
            currentAddiction = addiction,
            currentUnits = baselineUnits,
            currentCostEur = profile.dailyCostEur,
            language = language,
            onDismiss = { showEditBaselineDialog = false },
            onSave = { newType, newUnits, newCost ->
                onUpdateBaseline(newType, newUnits, newCost)
                showEditBaselineDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LogConsumptionDialog(
    addiction: AddictionType,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (units: Int, triggerNote: String, resetStreak: Boolean) -> Unit,
) {
    var units by remember { mutableIntStateOf(1) }
    val triggers = listOf("Estrés", "Rutina / Café", "Social", "Ansiedad", "Sin motivo claro")
    var selectedTrigger by remember { mutableStateOf(triggers.first()) }
    var resetStreak by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (language == AppLanguage.ES) "Registrar consumo" else "Log consumption")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (language == AppLanguage.ES)
                        "¿Cuántos ${addiction.unitNameEs} consumiste?"
                    else
                        "How many ${addiction.unitNameEn} did you have?",
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { if (units > 1) units-- },
                        modifier = Modifier.testTag("consumption_minus_button"),
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Restar 1")
                    }
                    Text(
                        text = "$units",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    IconButton(
                        onClick = { if (units < 100) units++ },
                        modifier = Modifier.testTag("consumption_plus_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Sumar 1")
                    }
                }

                Text(
                    text = if (language == AppLanguage.ES) "Motivo / Situación:" else "Context / Trigger:",
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    triggers.forEach { trig ->
                        FilterChip(
                            selected = selectedTrigger == trig,
                            onClick = { selectedTrigger = trig },
                            label = { Text(trig) },
                        )
                    }
                }

                Text(
                    text = if (language == AppLanguage.ES) "¿Cómo afecta a tu racha?" else "How should this affect your streak?",
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !resetStreak,
                        onClick = { resetStreak = false },
                        label = {
                            Text(if (language == AppLanguage.ES) "Modo reducción" else "Reduction mode")
                        },
                    )
                    FilterChip(
                        selected = resetStreak,
                        onClick = { resetStreak = true },
                        label = {
                            Text(if (language == AppLanguage.ES) "Reiniciar racha" else "Reset streak")
                        },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(units, selectedTrigger, resetStreak) },
                colors = if (resetStreak) ButtonDefaults.buttonColors(containerColor = TerracottaAlert) else ButtonDefaults.buttonColors(),
                modifier = Modifier.testTag("confirm_log_consumption_button"),
            ) {
                Text(if (language == AppLanguage.ES) "Guardar" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (language == AppLanguage.ES) "Cancelar" else "Cancel")
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditBaselineDialog(
    currentAddiction: AddictionType,
    currentUnits: Int,
    currentCostEur: Double,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (AddictionType, Int, Double) -> Unit,
) {
    var selectedType by remember { mutableStateOf(currentAddiction) }
    var unitsText by remember { mutableStateOf(currentUnits.toString()) }
    var costText by remember { mutableStateOf(String.format(Locale.US, "%.2f", currentCostEur)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (language == AppLanguage.ES) "Editar consumo base" else "Edit consumption baseline")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (language == AppLanguage.ES)
                        "Define cuánto consumías antes de empezar para calcular tu ahorro real y unidades evitadas."
                    else
                        "Set your prior daily habit to calculate real avoided units and savings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AddictionType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(if (language == AppLanguage.ES) type.labelEs else type.labelEn) },
                        )
                    }
                }
                OutlinedTextField(
                    value = unitsText,
                    onValueChange = { unitsText = it.filter { c -> c.isDigit() }.take(3) },
                    label = {
                        Text(
                            if (language == AppLanguage.ES)
                                "${selectedType.unitNameEs.replaceFirstChar { it.uppercase() }} por día"
                            else
                                "${selectedType.unitNameEn.replaceFirstChar { it.uppercase() }} per day"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.take(6) },
                    label = { Text(if (language == AppLanguage.ES) "Gasto diario (€)" else "Daily cost (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val units = (unitsText.toIntOrNull() ?: currentUnits).coerceIn(1, 500)
                    val cost = (costText.replace(',', '.').toDoubleOrNull() ?: currentCostEur).coerceIn(0.5, 1000.0)
                    onSave(selectedType, units, cost)
                },
                modifier = Modifier.testTag("save_baseline_button"),
            ) {
                Text(if (language == AppLanguage.ES) "Actualizar" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (language == AppLanguage.ES) "Cancelar" else "Cancel")
            }
        },
    )
}
