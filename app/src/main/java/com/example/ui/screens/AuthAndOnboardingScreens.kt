package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.cloud.AddictionType
import com.example.cloud.onGoogleSignInClicked
import com.example.local.AppLanguage
import com.example.ui.RebornStrings
import com.example.ui.components.HybridLayerBadge
import com.example.ui.theme.ForestDeep

@Composable
fun AuthScreen(
    strings: RebornStrings,
    onAuthSuccess: () -> Unit,
    onContinueWithoutAccount: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(28.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_sanctuary),
                    contentDescription = "Santuario botánico Reborn",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ForestDeep.copy(alpha = 0.88f))
                            )
                        )
                        .padding(20.dp),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Column {
                        Text(
                            text = "Reborn",
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                        )
                        Text(
                            text = strings.signInTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.92f),
                        )
                    }
                }
            }

            Text(
                text = strings.signInSubtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Hybrid Architecture transparency cards
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HybridLayerBadge(isLocal = true, label = strings.localBadge)
                    Text(
                        text = "• Geovallas GPS y Modo Escudo\n• Análisis de patrones y biometría\n• Diario, cartas y fotos cifradas en tu móvil",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HybridLayerBadge(isLocal = false, label = strings.cloudBadge)
                    Text(
                        text = "• Días limpios, rachas y logros\n• Comunidad por seudónimo y rankings\n• Citas de telemedicina y backup cifrado",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            if (errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorMessage ?: "",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = { isLoading = false },
                    )
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("google_sign_in_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(Icons.Filled.Security, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(strings.signInButton, style = MaterialTheme.typography.labelLarge)
                }
            }

            OutlinedButton(
                onClick = onContinueWithoutAccount,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("continue_without_account_button"),
            ) {
                Text(strings.continueWithoutAccount, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun OptionalGoogleConnectCard(
    language: AppLanguage,
    title: String,
    description: String,
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.CloudQueue, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (errorMessage != null) {
                Text(
                    text = errorMessage ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = { isLoading = false },
                    )
                },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("optional_google_sign_in_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(if (language == AppLanguage.ES) "Conectar con Google (Opcional)" else "Connect with Google (Optional)")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    strings: RebornStrings,
    language: AppLanguage,
    defaultName: String,
    onComplete: (
        alias: String,
        addictionType: AddictionType,
        dailyUnits: Int,
        dailyCostEur: Double,
        initialCleanDays: Int,
        teenMode: Boolean,
        guardianPin: String,
        reminderHour: Int,
    ) -> Unit,
) {
    var alias by remember { mutableStateOf(defaultName.ifBlank { "FénixVerde" }) }
    var selectedType by remember { mutableStateOf(AddictionType.TABACO) }
    var unitsText by remember { mutableStateOf("10") }
    var costText by remember { mutableStateOf("5.5") }
    var initialDaysText by remember { mutableStateOf("0") }
    var reminderHour by remember { mutableIntStateOf(9) }
    var teenMode by remember { mutableStateOf(false) }
    var guardianPin by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(strings.onboardingTitle, style = MaterialTheme.typography.headlineLarge)
        Text(
            strings.onboardingSubtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = alias,
            onValueChange = { alias = it.take(30) },
            label = { Text(if (language == AppLanguage.ES) "Seudónimo (para comunidad y rankings)" else "Pseudonym (for community & rankings)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_alias_input"),
        )

        Text(
            if (language == AppLanguage.ES) "Hábito a superar" else "Habit to overcome",
            style = MaterialTheme.typography.titleMedium,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AddictionType.entries.forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    label = { Text(if (language == AppLanguage.ES) type.labelEs else type.labelEn) },
                )
            }
        }

        val unitLabel = if (language == AppLanguage.ES) {
            "${selectedType.unitNameEs.replaceFirstChar { it.uppercase() }}/día (antes)"
        } else {
            "${selectedType.unitNameEn.replaceFirstChar { it.uppercase() }}/day (before)"
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = unitsText,
                onValueChange = { unitsText = it.filter { c -> c.isDigit() }.take(3) },
                label = { Text(unitLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = costText,
                onValueChange = { costText = it.take(6) },
                label = { Text(if (language == AppLanguage.ES) "Gasto diario (€)" else "Daily cost (€)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = if (language == AppLanguage.ES)
                "Tu línea base calcula cuánto evitas y ahorras cada día. Luego podrás registrar consumos diarios o ajustarla en Inicio."
            else
                "Your baseline calculates avoided units & savings. You can log daily consumption or edit it anytime on Home.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = initialDaysText,
                onValueChange = { initialDaysText = it.filter { c -> c.isDigit() }.take(4) },
                label = { Text(if (language == AppLanguage.ES) "Días previos" else "Prior clean days") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = reminderHour.toString(),
                onValueChange = { reminderHour = (it.toIntOrNull() ?: 9).coerceIn(0, 23) },
                label = { Text(if (language == AppLanguage.ES) "Hora recordatorio" else "Reminder hour") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.SupervisorAccount, contentDescription = null)
                        Column {
                            Text(
                                if (language == AppLanguage.ES) "Modo Adolescente" else "Teen Supervision Mode",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                if (language == AppLanguage.ES) "Requiere PIN parental para foros públicos" else "Requires guardian PIN for public forums",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(checked = teenMode, onCheckedChange = { teenMode = it })
                }
                if (teenMode) {
                    OutlinedTextField(
                        value = guardianPin,
                        onValueChange = { guardianPin = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text(if (language == AppLanguage.ES) "PIN parental (4-6 dígitos)" else "Guardian PIN (4-6 digits)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        var pinError by remember { mutableStateOf(false) }

        if (teenMode && pinError) {
            Text(
                text = if (language == AppLanguage.ES)
                    "Introduce un PIN parental de 4 a 6 dígitos para activar el Modo Adolescente."
                else
                    "Enter a 4-6 digit guardian PIN to enable Teen Mode.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Text(
            text = if (language == AppLanguage.ES)
                "Aviso: Reborn ofrece apoyo educativo y comunitario. No realiza diagnósticos ni sustituye atención médica o psicológica profesional."
            else
                "Notice: Reborn provides educational & peer support. It is not medical diagnosis or clinical care.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = {
                if (teenMode && guardianPin.length < 4) {
                    pinError = true
                } else {
                    pinError = false
                    onComplete(
                        alias,
                        selectedType,
                        unitsText.toIntOrNull() ?: 10,
                        costText.replace(',', '.').toDoubleOrNull() ?: 5.0,
                        initialDaysText.toIntOrNull() ?: 0,
                        teenMode,
                        guardianPin,
                        reminderHour,
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_submit_button"),
        ) {
            Text(strings.saveContinue, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun PinLockGateScreen(
    language: AppLanguage,
    biometricEnabled: Boolean,
    onUnlockPin: (String) -> Boolean,
    onRequestBiometric: () -> Unit,
) {
    var pinInput by remember { mutableStateOf("") }
    var wrongPin by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                Icons.Filled.Lock,
                contentDescription = "Bóveda protegida",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
            )
            Text(
                text = if (language == AppLanguage.ES) "Bóveda Reborn Bloqueada" else "Reborn Vault Locked",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            OutlinedTextField(
                value = pinInput,
                onValueChange = {
                    wrongPin = false
                    pinInput = it.filter { c -> c.isDigit() }.take(6)
                },
                label = { Text(if (language == AppLanguage.ES) "Ingresa tu PIN" else "Enter PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                isError = wrongPin,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    if (!onUnlockPin(pinInput)) {
                        wrongPin = true
                        pinInput = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text(if (language == AppLanguage.ES) "Desbloquear" else "Unlock")
            }
            if (biometricEnabled) {
                OutlinedButton(
                    onClick = onRequestBiometric,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (language == AppLanguage.ES) "Usar biometría del dispositivo" else "Use device biometrics")
                }
            }
        }
    }
}
