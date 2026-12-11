package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.cloud.AddictionType
import com.example.local.AppLanguage
import com.example.ui.components.ShieldOrganMotivationPanel
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.SageGlow
import com.example.ui.theme.SageSoft
import kotlinx.coroutines.delay

@Composable
fun ShieldModeOverlay(
    addictionType: AddictionType,
    cleanDays: Int,
    language: AppLanguage,
    onDeactivate: () -> Unit,
    onLogResisted: () -> Unit,
) {
    BackHandler { onDeactivate() }

    var phaseIndex by remember { mutableIntStateOf(0) } // 0: inhale 4s, 1: hold 7s, 2: exhale 8s
    var secondsLeft by remember { mutableIntStateOf(4) }
    var cyclesCompleted by remember { mutableIntStateOf(0) }
    var loggedVictory by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val durations = intArrayOf(4, 7, 8)
        while (true) {
            for (s in durations[phaseIndex] downTo 1) {
                secondsLeft = s
                delay(1000L)
            }
            phaseIndex = (phaseIndex + 1) % 3
            if (phaseIndex == 0) cyclesCompleted++
        }
    }

    val targetScale = when (phaseIndex) {
        0 -> 1.0f
        1 -> 1.0f
        else -> 0.55f
    }
    val ringScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = if (phaseIndex == 0) 4000 else if (phaseIndex == 2) 8000 else 600),
        label = "breath_ring",
    )

    val phaseText = when (phaseIndex) {
        0 -> if (language == AppLanguage.ES) "Inhala profundo" else "Inhale slowly"
        1 -> if (language == AppLanguage.ES) "Mantén el aire" else "Hold breath"
        else -> if (language == AppLanguage.ES) "Exhala despacio" else "Exhale gently"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(ForestDeep, Color(0xFF071A12)))
            )
            .safeDrawingPadding()
            .padding(24.dp)
    ) {
        IconButton(
            onClick = onDeactivate,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .testTag("shield_close_button"),
        ) {
            Icon(Icons.Filled.Close, contentDescription = "Cerrar Modo Escudo", tint = Color.White)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = DawnAmber)
                    Text(
                        text = if (language == AppLanguage.ES) "MODO ESCUDO · 4-7-8" else "SHIELD MODE · 4-7-8",
                        style = MaterialTheme.typography.labelMedium,
                        color = DawnAmber,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (language == AppLanguage.ES)
                        "El impulso dura solo unos minutos.\nRespira con el círculo."
                    else
                        "The craving passes in minutes.\nBreathe with the circle.",
                    style = MaterialTheme.typography.titleMedium,
                    color = SageSoft,
                    textAlign = TextAlign.Center,
                )
            }

            Box(
                modifier = Modifier.size(240.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxR = size.minDimension / 2f
                    drawCircle(
                        color = SageGlow.copy(alpha = 0.18f),
                        radius = maxR * ringScale,
                    )
                    drawCircle(
                        color = SageGlow.copy(alpha = 0.55f),
                        radius = maxR * ringScale * 0.72f,
                    )
                    drawCircle(
                        color = DawnAmber.copy(alpha = 0.85f),
                        radius = maxR * ringScale * 0.42f,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$secondsLeft",
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White,
                    )
                    Text(
                        text = phaseText,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (language == AppLanguage.ES) "Anclaje rápido (5-4-3-2-1):" else "Quick grounding:",
                        style = MaterialTheme.typography.labelLarge,
                        color = DawnAmber,
                    )
                    Text(
                        text = if (language == AppLanguage.ES)
                            "• Bebe un vaso de agua fría\n• Aléjate 50 metros de la zona de riesgo\n• Ciclos completados: $cyclesCompleted"
                        else
                            "• Drink a glass of cold water\n• Step 50 meters away from the trigger zone\n• Cycles completed: $cyclesCompleted",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SageSoft,
                    )
                    ShieldOrganMotivationPanel(
                        addictionType = addictionType,
                        cleanDays = cleanDays,
                        language = language,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        if (!loggedVictory) {
                            loggedVictory = true
                            onLogResisted()
                        }
                        onDeactivate()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SageGlow, contentColor = ForestDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("shield_victory_button"),
                ) {
                    Icon(Icons.Filled.Favorite, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (language == AppLanguage.ES) "Superé el impulso · Salir" else "Craving overcome · Exit"
                    )
                }
                OutlinedButton(
                    onClick = onDeactivate,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (language == AppLanguage.ES) "Volver al inicio" else "Back to home",
                        color = SageSoft,
                    )
                }
            }
        }
    }
}
