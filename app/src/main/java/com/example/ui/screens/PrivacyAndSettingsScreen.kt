package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.cloud.EncryptedBackup
import com.example.local.AppLanguage
import com.example.local.LocalSecurityPrefs
import com.example.local.NotificationHelper
import com.example.ui.RebornStrings
import com.example.ui.components.HybridLayerBadge
import com.example.ui.theme.ThemeMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PrivacyAndSettingsScreen(
    isAuthenticated: Boolean,
    language: AppLanguage,
    strings: RebornStrings,
    prefs: LocalSecurityPrefs,
    localItemsCount: Int,
    backups: List<EncryptedBackup>,
    onAuthSuccess: () -> Unit,
    onCreateBackup: (passphrase: String) -> Unit,
    onRestoreBackup: (backup: EncryptedBackup, passphrase: String) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetPin: (String) -> Unit,
    onSetBiometric: (Boolean) -> Unit,
    onSetTeenMode: (Boolean, String) -> Unit,
    onTestNotification: () -> Unit,
    onSignOut: () -> Unit,
    onRightToBeForgotten: () -> Unit,
) {
    val context = LocalContext.current
    var showPinDialog by remember { mutableStateOf(false) }
    var showBackupUploadDialog by remember { mutableStateOf(false) }
    var backupToRestore by remember { mutableStateOf<EncryptedBackup?>(null) }
    var showTeenPinDialog by remember { mutableStateOf(false) }
    var pendingTeenEnable by remember { mutableStateOf(true) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showWipeDialog by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onTestNotification()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = if (language == AppLanguage.ES) "Privacidad y Arquitectura Híbrida" else "Privacy & Hybrid Architecture",
                style = MaterialTheme.typography.headlineMedium,
            )
        }

        // Hybrid Architecture Live Split
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            if (language == AppLanguage.ES) "Auditoría en tiempo real" else "Real-time architecture audit",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    HybridLayerBadge(isLocal = true, label = "$localItemsCount registros cifrados AES-256 solo en dispositivo")
                    Text(
                        if (language == AppLanguage.ES)
                            "• Ubicaciones GPS, geovallas, biometría wearable, diario, cartas y fotos nunca salen de tu teléfono."
                        else
                            "• GPS geofences, wearable biometrics, journal, letters, and photos never leave your device.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    HybridLayerBadge(
                        isLocal = false,
                        label = if (isAuthenticated) {
                            "${backups.size} backups cifrados en servidor"
                        } else if (language == AppLanguage.ES) {
                            "Modo local · Sin cuenta en la nube"
                        } else {
                            "Local mode · No cloud account"
                        },
                    )
                }
            }
        }

        // Encrypted Cloud Backup (or Optional Google Connect)
        item {
            if (!isAuthenticated) {
                OptionalGoogleConnectCard(
                    language = language,
                    title = strings.backupTitle,
                    description = if (language == AppLanguage.ES)
                        "Conecta tu cuenta de Google opcionalmente si quieres subir backups cifrados AES-256 o sincronizar tu progreso entre dispositivos."
                    else
                        "Optionally connect your Google account to upload AES-256 encrypted backups or sync progress across devices.",
                    onAuthSuccess = onAuthSuccess,
                )
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.backupTitle, style = MaterialTheme.typography.titleMedium)
                        Button(
                            onClick = { showBackupUploadDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("create_encrypted_backup_button"),
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text(if (language == AppLanguage.ES) "Subir backup cifrado AES-256" else "Upload AES-256 encrypted backup")
                        }
                        if (backups.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { backupToRestore = backups.first() },
                                modifier = Modifier.fillMaxWidth().testTag("restore_encrypted_backup_button"),
                            ) {
                                Icon(Icons.Filled.CloudDownload, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(if (language == AppLanguage.ES) "Restaurar último backup" else "Restore latest backup")
                            }
                        }
                        val fmt = SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault())
                        backups.take(3).forEach { b ->
                            val ts = b.createdAt?.toDate() ?: Date()
                            Text(
                                "• ${b.deviceLabel} · ${b.entryCount} items · ${fmt.format(ts)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Theme, Language & Local Security
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.securityTitle, style = MaterialTheme.typography.titleMedium)

                    Text(if (language == AppLanguage.ES) "Tema" else "Theme", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val modes = listOf(
                            ThemeMode.SYSTEM to (if (language == AppLanguage.ES) "Sistema" else "System"),
                            ThemeMode.LIGHT to (if (language == AppLanguage.ES) "Claro" else "Light"),
                            ThemeMode.DARK to (if (language == AppLanguage.ES) "Oscuro" else "Dark"),
                        )
                        modes.forEachIndexed { idx, (mode, label) ->
                            SegmentedButton(
                                selected = prefs.themeMode == mode,
                                onClick = { onSetTheme(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                            ) { Text(label) }
                        }
                    }

                    Text(if (language == AppLanguage.ES) "Idioma / Language" else "Language", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AppLanguage.entries.forEachIndexed { idx, lang ->
                            SegmentedButton(
                                selected = prefs.language == lang,
                                onClick = { onSetLanguage(lang) },
                                shape = SegmentedButtonDefaults.itemShape(idx, AppLanguage.entries.size),
                            ) { Text(if (lang == AppLanguage.ES) "Español" else "English") }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(if (language == AppLanguage.ES) "Bloqueo por biometría" else "Biometric lock", style = MaterialTheme.typography.bodyLarge)
                            Text("Android Keystore + BiometricPrompt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = prefs.biometricLockEnabled, onCheckedChange = onSetBiometric)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(if (language == AppLanguage.ES) "Modo Adolescente" else "Teen Supervision Mode", style = MaterialTheme.typography.bodyLarge)
                            Text(if (language == AppLanguage.ES) "Supervisión en comunidad" else "Community supervision", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.teenModeEnabled,
                            onCheckedChange = { enabled ->
                                pendingTeenEnable = enabled
                                showTeenPinDialog = true
                            },
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showPinDialog = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(if (prefs.pinHash.isEmpty()) "Configurar PIN" else "Cambiar PIN")
                        }
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onTestNotification()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Probar aviso")
                        }
                    }
                }
            }
        }

        // Legal compliance, Sign-Out & Right to be Forgotten
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showPrivacyPolicyDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Policy, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(if (language == AppLanguage.ES) "Política de Privacidad (GDPR / LOPD-GDD / HIPAA)" else "Privacy Policy (GDPR / HIPAA)")
                    }
                    if (isAuthenticated) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.fillMaxWidth().testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text(if (language == AppLanguage.ES) "Cerrar sesión de Google" else "Sign out of Google")
                        }
                    }
                    Button(
                        onClick = { showWipeDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("right_to_be_forgotten_button"),
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(strings.deleteAllTitle)
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("PIN de bóveda local") },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("4-6 dígitos (vacío para desactivar)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSetPin(pin)
                    showPinDialog = false
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancelar") } },
        )
    }

    if (showBackupUploadDialog) {
        var pass by remember { mutableStateOf("") }
        var err by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showBackupUploadDialog = false },
            title = { Text(if (language == AppLanguage.ES) "Clave de backup cifrado" else "Encrypted backup passphrase") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (language == AppLanguage.ES)
                            "Crea una clave personal (mínimo 6 caracteres) para cifrar tu copia antes de subirla. Guárdala: no se envía al servidor."
                        else
                            "Create a personal passphrase (min 6 chars) to encrypt your backup locally before upload. Keep it safe.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { err = false; pass = it },
                        label = { Text(if (language == AppLanguage.ES) "Clave de cifrado" else "Passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        isError = err,
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pass.trim().length < 6) {
                        err = true
                    } else {
                        onCreateBackup(pass.trim())
                        showBackupUploadDialog = false
                    }
                }) { Text(if (language == AppLanguage.ES) "Cifrar y subir" else "Encrypt & upload") }
            },
            dismissButton = {
                TextButton(onClick = { showBackupUploadDialog = false }) { Text("Cancelar") }
            },
        )
    }

    val restoreTarget = backupToRestore
    if (restoreTarget != null) {
        var pass by remember { mutableStateOf("") }
        val needsPassphrase = restoreTarget.encryptedPayload.startsWith("v2:")
        AlertDialog(
            onDismissRequest = { backupToRestore = null },
            title = { Text(if (language == AppLanguage.ES) "Restaurar copia cifrada" else "Restore encrypted backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (needsPassphrase) {
                            if (language == AppLanguage.ES)
                                "Introduce la clave personal con la que cifraste esta copia."
                            else
                                "Enter the personal passphrase used to encrypt this backup."
                        } else {
                            if (language == AppLanguage.ES)
                                "Se restaurarán tus días limpios, hábito y meta personal desde tu copia en la nube."
                            else
                                "Your clean days, habit, and personal goal will be restored from cloud backup."
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (needsPassphrase) {
                        OutlinedTextField(
                            value = pass,
                            onValueChange = { pass = it },
                            label = { Text(if (language == AppLanguage.ES) "Clave de respaldo" else "Backup passphrase") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRestoreBackup(restoreTarget, pass.trim())
                    backupToRestore = null
                }) { Text(if (language == AppLanguage.ES) "Restaurar" else "Restore") }
            },
            dismissButton = {
                TextButton(onClick = { backupToRestore = null }) { Text("Cancelar") }
            },
        )
    }

    if (showPrivacyPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicyDialog = false },
            title = { Text("Privacidad, Salud y Cumplimiento") },
            text = {
                Text(
                    "• Procesamiento local AES-256 (Android Keystore): Geovallas, ubicación, biometría wearable, fotos, diario, cartas, consumo y patrones nunca se envían al servidor.\n\n" +
                        "• Servidor central (TLS): Solo perfil esencial, rachas por seudónimo, foro/chat moderado, metadata de citas y backups cifrados con tu clave.\n\n" +
                        "• Aviso de Bienestar (No Médico): Reborn es una herramienta educativa y de apoyo entre pares. No realiza diagnósticos ni sustituye atención médica o psicológica profesional. Ante emergencias llama al 112 o 024.\n\n" +
                        "• Derecho al olvido: Puedes eliminar inmediatamente todos tus registros locales y en la nube desde esta pantalla."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyPolicyDialog = false }) { Text("Entendido") }
            },
        )
    }

    if (showTeenPinDialog) {
        var teenPin by remember { mutableStateOf("") }
        var teenPinError by remember { mutableStateOf<String?>(null) }
        val needsNewPin = pendingTeenEnable && prefs.guardianPinHash.isEmpty()
        val needsVerifyDisable = !pendingTeenEnable && prefs.guardianPinHash.isNotEmpty()
        AlertDialog(
            onDismissRequest = { showTeenPinDialog = false },
            title = {
                Text(
                    if (pendingTeenEnable) {
                        if (language == AppLanguage.ES) "Activar Modo Adolescente" else "Enable Teen Mode"
                    } else {
                        if (language == AppLanguage.ES) "Desactivar Modo Adolescente" else "Disable Teen Mode"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when {
                            needsNewPin && language == AppLanguage.ES ->
                                "Crea un PIN parental obligatorio (4-6 dígitos). El chat quedará separado en la Sala Joven."
                            needsVerifyDisable && language == AppLanguage.ES ->
                                "Introduce el PIN parental para desactivar la supervisión."
                            pendingTeenEnable && language == AppLanguage.ES ->
                                "El chat global cambiará a la Sala Joven protegida usando tu PIN parental existente (o introduce uno nuevo)."
                            else -> "Confirm guardian PIN for Teen Supervision Mode."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (needsNewPin || needsVerifyDisable || pendingTeenEnable) {
                        OutlinedTextField(
                            value = teenPin,
                            onValueChange = {
                                teenPinError = null
                                teenPin = it.filter { c -> c.isDigit() }.take(6)
                            },
                            label = { Text(if (language == AppLanguage.ES) "PIN parental (4-6 dígitos)" else "Guardian PIN (4-6 digits)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            isError = teenPinError != null,
                            singleLine = true,
                        )
                    }
                    if (teenPinError != null) {
                        Text(teenPinError ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pendingTeenEnable) {
                        if (prefs.guardianPinHash.isEmpty() && teenPin.length < 4) {
                            teenPinError = "Mínimo 4 dígitos obligatorios."
                        } else if (teenPin.isNotEmpty() && teenPin.length < 4) {
                            teenPinError = "Mínimo 4 dígitos."
                        } else {
                            onSetTeenMode(true, teenPin)
                            showTeenPinDialog = false
                        }
                    } else {
                        if (prefs.guardianPinHash.isNotEmpty() &&
                            com.example.local.CryptoVault.hashPin(teenPin) != prefs.guardianPinHash
                        ) {
                            teenPinError = "PIN parental incorrecto."
                        } else {
                            onSetTeenMode(false, "")
                            showTeenPinDialog = false
                        }
                    }
                }) { Text(if (language == AppLanguage.ES) "Confirmar" else "Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showTeenPinDialog = false }) { Text("Cancelar") }
            },
        )
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text(if (language == AppLanguage.ES) "¿Borrar todos tus datos?" else "Delete all your data?") },
            text = {
                Text(
                    if (language == AppLanguage.ES)
                        "Se eliminará toda tu bóveda local cifrada (diario, cartas, fotos, geovallas, biometría) y tus datos en la nube de forma irreversible."
                    else
                        "Your entire encrypted local vault and cloud data will be permanently erased."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showWipeDialog = false
                        onRightToBeForgotten()
                    },
                ) { Text(if (language == AppLanguage.ES) "Sí, borrar todo" else "Yes, erase all") }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text("Cancelar") }
            },
        )
    }
}
