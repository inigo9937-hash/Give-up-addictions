package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.local.AppLanguage
import com.example.local.DecryptedFutureLetter
import com.example.local.DecryptedJournalItem
import com.example.local.DecryptedPhotoItem
import com.example.local.GeofenceZoneEntity
import com.example.local.LocationEventEntity
import com.example.ui.RebornStrings
import com.example.ui.components.HybridLayerBadge
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class VaultTab { JOURNAL, LETTERS, PHOTOS, GEOFENCES }

@Composable
fun VaultScreen(
    language: AppLanguage,
    strings: RebornStrings,
    journal: List<DecryptedJournalItem>,
    letters: List<DecryptedFutureLetter>,
    photos: List<DecryptedPhotoItem>,
    geofences: List<GeofenceZoneEntity>,
    locationEvents: List<LocationEventEntity>,
    onAddJournal: (title: String, body: String, mood: String, trigger: String, intensity: Int) -> Unit,
    onDeleteJournal: (Long) -> Unit,
    onAddLetter: (title: String, body: String, unlockDays: Int) -> Unit,
    onOpenLetter: (Long) -> Unit,
    onImportPhoto: (Uri, String) -> Unit,
    onDeletePhoto: (DecryptedPhotoItem) -> Unit,
    onAddGeofence: (label: String, lat: Double?, lon: Double?, radius: Float) -> Unit,
    onToggleGeofence: (GeofenceZoneEntity) -> Unit,
    onTriggerGeofenceTest: (GeofenceZoneEntity) -> Unit,
    onDeleteGeofence: (GeofenceZoneEntity) -> Unit,
) {
    var activeTab by remember { mutableStateOf(VaultTab.JOURNAL) }
    var showJournalDialog by remember { mutableStateOf(false) }
    var showLetterDialog by remember { mutableStateOf(false) }
    var showGeofenceDialog by remember { mutableStateOf(false) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    val dateFormatter = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pendingPhotoUri = uri
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (language == AppLanguage.ES) "Bóveda Privada Local" else "Local Private Vault",
                    style = MaterialTheme.typography.headlineMedium,
                )
                HybridLayerBadge(isLocal = true, label = strings.localBadge)
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf(
                    VaultTab.JOURNAL to (if (language == AppLanguage.ES) "Diario" else "Journal"),
                    VaultTab.LETTERS to (if (language == AppLanguage.ES) "Cartas" else "Letters"),
                    VaultTab.PHOTOS to (if (language == AppLanguage.ES) "Fotos" else "Photos"),
                    VaultTab.GEOFENCES to (if (language == AppLanguage.ES) "Zonas" else "Zones"),
                )
                tabs.forEachIndexed { idx, (tab, title) ->
                    SegmentedButton(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                    ) {
                        Text(title, maxLines = 1)
                    }
                }
            }
        }

        when (activeTab) {
            VaultTab.JOURNAL -> {
                item {
                    Button(
                        onClick = { showJournalDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("new_journal_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text(if (language == AppLanguage.ES) "Nueva entrada cifrada" else "New encrypted entry")
                    }
                }
                if (journal.isEmpty()) {
                    item { EmptyVaultCard(Icons.Filled.Book, if (language == AppLanguage.ES) "Tu diario AES-256 está vacío." else "Your AES-256 journal is empty.") }
                } else {
                    items(journal, key = { it.id }) { entry ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(entry.title, style = MaterialTheme.typography.titleMedium)
                                    IconButton(onClick = { onDeleteJournal(entry.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar nota")
                                    }
                                }
                                Text(entry.body, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "${entry.mood} · Trigger: ${entry.triggerTag} · ${dateFormatter.format(Date(entry.createdAtMillis))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            VaultTab.LETTERS -> {
                item {
                    Button(
                        onClick = { showLetterDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("new_letter_button"),
                    ) {
                        Icon(Icons.Filled.Mail, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text(if (language == AppLanguage.ES) "Escribir carta al yo futuro" else "Write letter to future self")
                    }
                }
                if (letters.isEmpty()) {
                    item { EmptyVaultCard(Icons.Filled.Mail, if (language == AppLanguage.ES) "Sella una carta para los días difíciles." else "Seal a letter for tough days.") }
                } else {
                    items(letters, key = { it.id }) { letter ->
                        val unlocked = letter.opened || System.currentTimeMillis() >= letter.unlockAtMillis
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(letter.title, style = MaterialTheme.typography.titleMedium)
                                    Icon(
                                        imageVector = if (unlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (unlocked) {
                                    Text(letter.body, style = MaterialTheme.typography.bodyLarge)
                                } else {
                                    Text(
                                        text = if (language == AppLanguage.ES)
                                            "Sellada para el día +${letter.milestoneDays}. Solo tú puedes abrirla."
                                        else
                                            "Sealed for day +${letter.milestoneDays}.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedButton(onClick = { onOpenLetter(letter.id) }) {
                                        Text(if (language == AppLanguage.ES) "Abrir en emergencia" else "Open in emergency")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            VaultTab.PHOTOS -> {
                item {
                    Button(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("pick_private_photo_button"),
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text(if (language == AppLanguage.ES) "Añadir foto privada (Photo Picker)" else "Add private photo (Photo Picker)")
                    }
                }
                if (photos.isEmpty()) {
                    item { EmptyVaultCard(Icons.Filled.AddPhotoAlternate, if (language == AppLanguage.ES) "Guarda fotos de tus motivos sin subirlas a la nube." else "Keep motivation photos locally without cloud upload.") }
                } else {
                    items(photos, key = { it.id }) { photo ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AsyncImage(
                                    model = File(photo.localPath),
                                    contentDescription = photo.caption,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(14.dp)),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(photo.caption, style = MaterialTheme.typography.titleMedium)
                                    IconButton(onClick = { onDeletePhoto(photo) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar foto")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            VaultTab.GEOFENCES -> {
                item {
                    Button(
                        onClick = { showGeofenceDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("vault_add_geofence_button"),
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text(if (language == AppLanguage.ES) "Configurar nueva geovalla" else "Add smart geofence")
                    }
                }
                items(geofences, key = { it.id }) { zone ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(zone.label, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${String.format(Locale.US, "%.4f", zone.latitude)}, ${String.format(Locale.US, "%.4f", zone.longitude)} · ${zone.radiusMeters.toInt()}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(checked = zone.enabled, onCheckedChange = { onToggleGeofence(zone) })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onTriggerGeofenceTest(zone) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text(if (language == AppLanguage.ES) "Simular entrada" else "Test entry")
                                }
                                IconButton(onClick = { onDeleteGeofence(zone) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Eliminar zona")
                                }
                            }
                        }
                    }
                }
                if (locationEvents.isNotEmpty()) {
                    item {
                        Text(
                            if (language == AppLanguage.ES) "Historial local de alertas" else "Local alert history",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    items(locationEvents.take(5), key = { it.id }) { ev ->
                        Text(
                            "• ${ev.zoneLabel} (${dateFormatter.format(Date(ev.enteredAtMillis))})",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }

    if (showJournalDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var mood by remember { mutableStateOf("Sereno") }
        var trigger by remember { mutableStateOf("Estrés") }
        AlertDialog(
            onDismissRequest = { showJournalDialog = false },
            title = { Text(strings.journalTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Reflexión") }, minLines = 3)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Sereno", "Alerta", "Orgulloso").forEach { m ->
                            FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        onAddJournal(title, body, mood, trigger, 4)
                        showJournalDialog = false
                    }
                }) { Text(if (language == AppLanguage.ES) "Cifrar y guardar" else "Encrypt & save") }
            },
            dismissButton = { TextButton(onClick = { showJournalDialog = false }) { Text("Cancelar") } },
        )
    }

    if (showLetterDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var days by remember { mutableIntStateOf(30) }
        AlertDialog(
            onDismissRequest = { showLetterDialog = false },
            title = { Text(strings.lettersTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Asunto") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Mensaje para ti") }, minLines = 3)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7, 30, 90).forEach { d ->
                            FilterChip(selected = days == d, onClick = { days = d }, label = { Text("${d}d") })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        onAddLetter(title, body, days)
                        showLetterDialog = false
                    }
                }) { Text(if (language == AppLanguage.ES) "Sellar carta" else "Seal letter") }
            },
            dismissButton = { TextButton(onClick = { showLetterDialog = false }) { Text("Cancelar") } },
        )
    }

    if (pendingPhotoUri != null) {
        var caption by remember { mutableStateOf("Mi motivación") }
        AlertDialog(
            onDismissRequest = { pendingPhotoUri = null },
            title = { Text(if (language == AppLanguage.ES) "Guardar foto privada" else "Save private photo") },
            text = {
                OutlinedTextField(value = caption, onValueChange = { caption = it }, label = { Text("Descripción") })
            },
            confirmButton = {
                Button(onClick = {
                    pendingPhotoUri?.let { onImportPhoto(it, caption) }
                    pendingPhotoUri = null
                }) { Text(if (language == AppLanguage.ES) "Guardar en bóveda" else "Save to vault") }
            },
            dismissButton = { TextButton(onClick = { pendingPhotoUri = null }) { Text("Cancelar") } },
        )
    }

    if (showGeofenceDialog) {
        var label by remember { mutableStateOf("") }
        var radiusText by remember { mutableStateOf("150") }
        AlertDialog(
            onDismissRequest = { showGeofenceDialog = false },
            title = { Text(strings.geofencesTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Nombre (ej. Terraza centro)") })
                    OutlinedTextField(value = radiusText, onValueChange = { radiusText = it.filter { c -> c.isDigit() } }, label = { Text("Radio (metros)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (label.isNotBlank()) {
                        onAddGeofence(label, null, null, radiusText.toFloatOrNull() ?: 150f)
                        showGeofenceDialog = false
                    }
                }) { Text("Crear") }
            },
            dismissButton = { TextButton(onClick = { showGeofenceDialog = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun EmptyVaultCard(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
