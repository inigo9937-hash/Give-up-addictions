package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.cloud.AddictionType
import com.example.cloud.TreeStage
import com.example.cloud.UserProfile
import com.example.local.AppLanguage
import com.example.local.CalendarRiskEvent
import com.example.local.CalendarRiskScanner
import com.example.local.ConsumptionLogEntity
import com.example.local.GeofenceManager
import com.example.local.GeofenceZoneEntity
import com.example.local.NotificationHelper
import com.example.local.VisualCompanionMode
import com.example.ui.RebornStrings
import com.example.ui.components.ConsumptionControlCard
import com.example.ui.components.CrystalJarCanvas
import com.example.ui.components.HybridLayerBadge
import com.example.ui.components.PhysiologicalAvatarCanvas
import com.example.ui.components.TreeOfLifeCanvas
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.TerracottaAlert
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    profile: UserProfile,
    language: AppLanguage,
    strings: RebornStrings,
    visualMode: VisualCompanionMode,
    goalTitle: String,
    goalTargetEur: Double,
    geofences: List<GeofenceZoneEntity>,
    calendarRisks: List<CalendarRiskEvent>,
    consumptionLogs: List<ConsumptionLogEntity>,
    checkedInToday: Boolean,
    onVisualModeChange: (VisualCompanionMode) -> Unit,
    onActivateShield: () -> Unit,
    onCheckInDay: () -> Unit,
    onResetStreak: () -> Unit,
    onLogCraving: (trigger: String, intensity: Int, therapy: String, resisted: Boolean, unitsConsumed: Int) -> Unit,
    onLogConsumption: (units: Int, triggerNote: String, resetStreak: Boolean) -> Unit,
    onDeleteConsumptionLog: (Long) -> Unit,
    onUpdateBaseline: (AddictionType, Int, Double) -> Unit,
    onCheckGeofences: () -> Unit,
    onAddGeofence: (label: String) -> Unit,
    onScanCalendar: () -> Unit,
    onTestCalendarTitle: (String) -> Unit,
    onOpenHealthSimulators: () -> Unit,
) {
    val context = LocalContext.current
    val cleanDays = profile.cleanDays.toInt()
    val savedEur = cleanDays * profile.dailyCostEur
    val totalLoggedUnits = remember(consumptionLogs) { consumptionLogs.sumOf { it.unitsConsumed } }
    val unitsAvoided = (cleanDays * profile.dailyUnits.toInt() - totalLoggedUnits).coerceAtLeast(0)
    val addiction = AddictionType.fromRaw(profile.addictionType)
    val stage = TreeStage.forCleanDays(cleanDays)

    var showCravingDialog by remember { mutableStateOf(false) }
    var showZoneDialog by remember { mutableStateOf(false) }
    var showCalendarTestDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showRelapseSimDialog by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onCheckGeofences()
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onScanCalendar()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Greeting + Shield SOS Quick Trigger
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (language == AppLanguage.ES) "Hola, ${profile.displayName}" else "Hello, ${profile.displayName}",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = if (language == AppLanguage.ES)
                            "${addiction.labelEs} · Etapa ${stage.labelEs}"
                        else
                            "${addiction.labelEn} · Stage ${stage.labelEn}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NotificationHelper.hasNotificationPermission(context)
                        ) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onActivateShield()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TerracottaAlert,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("sos_shield_button"),
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = strings.shieldModeButton, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(strings.shieldModeButton)
                }
            }
        }

        // Living Companion Hero Card: Árbol / Frasco / Avatar
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ForestDeep.copy(alpha = 0.96f),
                                    ForestPrimary.copy(alpha = 0.90f),
                                )
                            )
                        )
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HybridLayerBadge(isLocal = true, label = strings.localBadge)
                        Text(
                            text = if (language == AppLanguage.ES) "60 FPS Nativo" else "Native 60 FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        VisualCompanionMode.entries.forEachIndexed { index, mode ->
                            val label = when (mode) {
                                VisualCompanionMode.TREE -> strings.treeModeLabel
                                VisualCompanionMode.JAR -> strings.jarModeLabel
                                VisualCompanionMode.AVATAR -> strings.avatarModeLabel
                            }
                            SegmentedButton(
                                selected = visualMode == mode,
                                onClick = { onVisualModeChange(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, VisualCompanionMode.entries.size),
                                modifier = Modifier.testTag("visual_mode_${mode.name.lowercase()}"),
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (visualMode) {
                            VisualCompanionMode.TREE -> TreeOfLifeCanvas(
                                cleanDays = cleanDays,
                                modifier = Modifier.fillMaxSize(),
                            )
                            VisualCompanionMode.JAR -> CrystalJarCanvas(
                                savedEur = savedEur,
                                cleanDays = cleanDays,
                                modifier = Modifier.fillMaxSize(),
                            )
                            VisualCompanionMode.AVATAR -> PhysiologicalAvatarCanvas(
                                cleanDays = cleanDays,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        HeroMetric("$cleanDays", strings.cleanDaysLabel)
                        HeroMetric(String.format(Locale.US, "%.1f €", savedEur), strings.savedMoneyLabel)
                        HeroMetric("$unitsAvoided", strings.unitsAvoidedLabel)
                        HeroMetric("${profile.bestStreak}d", strings.streakLabel)
                    }
                }
            }
        }

        // Daily Check-in & Craving / NRT Therapy Log Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onCheckInDay,
                    enabled = !checkedInToday,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("check_in_clean_day_button"),
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        if (checkedInToday) {
                            if (language == AppLanguage.ES) "Hoy registrado ✓" else "Checked in ✓"
                        } else {
                            strings.checkInButton
                        },
                        maxLines = 1,
                    )
                }
                OutlinedButton(
                    onClick = { showCravingDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("log_craving_button"),
                ) {
                    Icon(Icons.Filled.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        if (language == AppLanguage.ES) "Impulso / NRT" else "Craving / NRT",
                        maxLines = 1,
                    )
                }
            }
        }

        // Daily Consumption Counter, Reduction Log & Baseline Editor
        item {
            ConsumptionControlCard(
                profile = profile,
                addiction = addiction,
                consumptionLogs = consumptionLogs,
                language = language,
                onLogConsumption = onLogConsumption,
                onDeleteLog = onDeleteConsumptionLog,
                onUpdateBaseline = onUpdateBaseline,
            )
        }

        // Visual Impact & Consequences Simulator Teaser Card + "Just One" Reality Check
        item {
            val yearlySavings = profile.dailyCostEur * 365.0
            val goalPct = ((savedEur / goalTargetEur.coerceAtLeast(20.0)) * 100.0).toInt().coerceIn(0, 100)
            val organ = remember(addiction) { com.example.ui.components.OrganFocus.defaultFor(addiction) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Card(
                    onClick = onOpenHealthSimulators,
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0A120F)),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_consequences_teaser_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = organ.drawableRes),
                            contentDescription = organ.labelEs,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (language == AppLanguage.ES)
                                    "Impacto en ${organ.labelEs} y Simuladores"
                                else
                                    "${organ.labelEn} Impact & Simulators",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                            )
                            Text(
                                text = if (language == AppLanguage.ES)
                                    String.format(Locale.US, "1 año: ±%.0f € · Meta '$goalTitle': $goalPct%%", yearlySavings)
                                else
                                    String.format(Locale.US, "1 yr: ±%.0f € · Goal '$goalTitle': $goalPct%%", yearlySavings),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                            )
                        }
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = DawnAmber,
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showRelapseSimDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("home_single_relapse_button"),
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = TerracottaAlert, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        if (language == AppLanguage.ES)
                            "¿Dudas hoy? Simula '¿y si caigo solo una vez?'"
                        else
                            "Having urges? Simulate 'what if I have just one?'",
                        maxLines = 1,
                    )
                }
            }
        }

        // Badges / Logros (Synced in Cloud)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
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
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = DawnAmber)
                            Text(
                                if (language == AppLanguage.ES) "Logros desbloqueados" else "Unlocked milestones",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        HybridLayerBadge(isLocal = false, label = strings.cloudBadge)
                    }
                    val allBadges = listOf("24H", "7D", "30D", "90D", "ESCUDO")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        allBadges.forEach { b ->
                            val earned = profile.unlockedBadges.contains(b)
                            FilterChip(
                                selected = earned,
                                onClick = {},
                                label = { Text(if (earned) "✓ $b" else b) },
                            )
                        }
                    }
                }
            }
        }

        // Smart Geofences & Calendar Risk Prevention (100% Local)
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
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.geofencesTitle, style = MaterialTheme.typography.titleMedium)
                        }
                        HybridLayerBadge(isLocal = true, label = "${geofences.size} zonas")
                    }
                    Text(
                        text = if (language == AppLanguage.ES)
                            "Detecta bares o zonas de riesgo localmente sin enviar tu GPS al servidor."
                        else
                            "Detects risk zones locally without ever uploading GPS coordinates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                if (GeofenceManager.hasLocationPermission(context)) {
                                    onCheckGeofences()
                                } else {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("check_geofence_button"),
                        ) {
                            Text(if (language == AppLanguage.ES) "Verificar GPS" else "Check GPS")
                        }
                        Button(
                            onClick = { showZoneDialog = true },
                            modifier = Modifier.weight(1f).testTag("add_geofence_quick_button"),
                        ) {
                            Text(if (language == AppLanguage.ES) "+ Zona riesgo" else "+ Risk zone")
                        }
                    }
                }
            }
        }

        // Calendar Risk Scanner (100% Local)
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
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = DawnAmber)
                            Text(strings.calendarTitle, style = MaterialTheme.typography.titleMedium)
                        }
                        HybridLayerBadge(isLocal = true, label = strings.localBadge)
                    }
                    Text(
                        text = if (language == AppLanguage.ES)
                            "Busca palabras clave ('fiesta', 'bar', 'cena', 'celebración') en tu calendario local."
                        else
                            "Scans local calendar titles for trigger keywords ('fiesta', 'bar', 'cena', 'celebración').",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (CalendarRiskScanner.hasCalendarPermission(context)) {
                                    onScanCalendar()
                                } else {
                                    calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("scan_calendar_button"),
                        ) {
                            Text(if (language == AppLanguage.ES) "Escanear agenda" else "Scan calendar")
                        }
                        OutlinedButton(
                            onClick = { showCalendarTestDialog = true },
                            modifier = Modifier.weight(1f).testTag("test_calendar_title_button"),
                        ) {
                            Text(if (language == AppLanguage.ES) "Probar evento" else "Test event")
                        }
                    }
                    calendarRisks.take(3).forEach { risk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            Column {
                                Text(risk.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onErrorContainer)
                                Text("Trigger: '${risk.matchedKeyword}'", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }
            }
        }

        // Gentle Reset option
        item {
            TextButton(
                onClick = { showResetConfirm = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text(if (language == AppLanguage.ES) "Reiniciar racha actual" else "Reset current streak")
            }
        }
    }

    if (showCravingDialog) {
        CravingLogDialog(
            language = language,
            unitName = if (language == AppLanguage.ES) addiction.unitNameEs else addiction.unitNameEn,
            onDismiss = { showCravingDialog = false },
            onSave = { trigger, intensity, therapy, resisted, units ->
                onLogCraving(trigger, intensity, therapy, resisted, units)
                showCravingDialog = false
            },
        )
    }

    if (showZoneDialog) {
        var zoneName by remember { mutableStateOf("Bar habitual") }
        AlertDialog(
            onDismissRequest = { showZoneDialog = false },
            title = { Text(if (language == AppLanguage.ES) "Nueva Geovalla Local" else "New Local Geofence") },
            text = {
                OutlinedTextField(
                    value = zoneName,
                    onValueChange = { zoneName = it },
                    label = { Text(if (language == AppLanguage.ES) "Nombre de zona" else "Zone label") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (zoneName.isNotBlank()) onAddGeofence(zoneName)
                    showZoneDialog = false
                }) { Text(if (language == AppLanguage.ES) "Guardar" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { showZoneDialog = false }) { Text(if (language == AppLanguage.ES) "Cancelar" else "Cancel") }
            },
        )
    }

    if (showCalendarTestDialog) {
        var titleInput by remember { mutableStateOf("Cena de celebración con amigos") }
        AlertDialog(
            onDismissRequest = { showCalendarTestDialog = false },
            title = { Text(if (language == AppLanguage.ES) "Analizar evento localmente" else "Analyze event locally") },
            text = {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text(if (language == AppLanguage.ES) "Título del evento" else "Event title") },
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (titleInput.isNotBlank()) onTestCalendarTitle(titleInput)
                    showCalendarTestDialog = false
                }) { Text(if (language == AppLanguage.ES) "Analizar" else "Analyze") }
            },
            dismissButton = {
                TextButton(onClick = { showCalendarTestDialog = false }) { Text(if (language == AppLanguage.ES) "Cancelar" else "Cancel") }
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(if (language == AppLanguage.ES) "¿Reiniciar racha?" else "Reset streak?") },
            text = {
                Text(
                    if (language == AppLanguage.ES)
                        "Tu mejor racha y logros previos se conservarán. Volver a empezar también es avanzar."
                    else
                        "Your best streak and previous milestones are preserved."
                )
            },
            confirmButton = {
                Button(onClick = {
                    onResetStreak()
                    showResetConfirm = false
                }) { Text(if (language == AppLanguage.ES) "Reiniciar" else "Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(if (language == AppLanguage.ES) "Cancelar" else "Cancel") }
            },
        )
    }

    if (showRelapseSimDialog) {
        Dialog(
            onDismissRequest = { showRelapseSimDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        androidx.compose.material3.IconButton(
                            onClick = { showRelapseSimDialog = false },
                            modifier = Modifier
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f)),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar simulador", tint = Color.White)
                        }
                    }
                    com.example.ui.components.SingleRelapseImpactCard(
                        addictionType = addiction,
                        cleanDays = cleanDays,
                        language = language,
                        onActivateShield = {
                            showRelapseSimDialog = false
                            onActivateShield()
                        },
                        onLogResisted = {
                            onLogCraving("Simulador Solo Uno", 8, "Análisis de impacto", true, 0)
                            showRelapseSimDialog = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetric(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CravingLogDialog(
    language: AppLanguage,
    unitName: String,
    onDismiss: () -> Unit,
    onSave: (String, Int, String, Boolean, Int) -> Unit,
) {
    val triggers = listOf("Estrés", "Social", "Rutina", "Ubicación", "Aburrimiento")
    val therapies = listOf("Respiración 4-7-8", "Chicle NRT", "Parche NRT", "Agua fría", "Caminata", "Ninguna")
    var selectedTrigger by remember { mutableStateOf(triggers.first()) }
    var selectedTherapy by remember { mutableStateOf(therapies.first()) }
    var intensity by remember { mutableFloatStateOf(5f) }
    var resisted by remember { mutableStateOf(true) }
    var relapseUnits by remember { mutableStateOf("1") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (language == AppLanguage.ES) "Registrar impulso y terapia" else "Log craving & therapy") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Trigger:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    triggers.forEach { t ->
                        FilterChip(selected = selectedTrigger == t, onClick = { selectedTrigger = t }, label = { Text(t) })
                    }
                }
                Text("Intensidad: ${intensity.toInt()}/10", style = MaterialTheme.typography.labelLarge)
                Slider(value = intensity, onValueChange = { intensity = it }, valueRange = 1f..10f, steps = 8)
                Text(if (language == AppLanguage.ES) "Terapia sustitutiva / apoyo:" else "NRT / Coping therapy:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    therapies.forEach { th ->
                        FilterChip(selected = selectedTherapy == th, onClick = { selectedTherapy = th }, label = { Text(th) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = resisted, onClick = { resisted = true }, label = { Text("Superado") })
                    FilterChip(selected = !resisted, onClick = { resisted = false }, label = { Text("Recaída") })
                }
                if (!resisted) {
                    OutlinedTextField(
                        value = relapseUnits,
                        onValueChange = { relapseUnits = it.filter { c -> c.isDigit() }.take(3) },
                        label = {
                            Text(
                                if (language == AppLanguage.ES)
                                    "Cantidad consumida ($unitName)"
                                else
                                    "Amount consumed ($unitName)"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val units = if (resisted) 0 else (relapseUnits.toIntOrNull() ?: 1).coerceIn(1, 100)
                    onSave(selectedTrigger, intensity.toInt(), selectedTherapy, resisted, units)
                }
            ) {
                Text(if (language == AppLanguage.ES) "Guardar local" else "Save locally")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (language == AppLanguage.ES) "Cancelar" else "Cancel") }
        },
    )
}
