package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.cloud.AddictionType
import com.example.local.AppLanguage
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.SageGlow
import com.example.ui.theme.TerracottaAlert

enum class OrganFocus(
    val drawableRes: Int,
    val labelEs: String,
    val labelEn: String,
    val damageHeadlineEs: String,
    val damageHeadlineEn: String,
    val damageDetailEs: String,
    val damageDetailEn: String,
    val recoveryHeadlineEs: String,
    val recoveryHeadlineEn: String,
    val recoveryDetailEs: String,
    val recoveryDetailEn: String,
    val targetDays: Int,
) {
    LUNGS(
        drawableRes = R.drawable.img_organ_lungs,
        labelEs = "Pulmones",
        labelEn = "Lungs",
        damageHeadlineEs = "Alquitrán, inflamación y cilios paralizados",
        damageHeadlineEn = "Tar buildup, inflammation & paralyzed cilia",
        damageDetailEs = "Cada calada deposita micropartículas y monóxido de carbono, oscureciendo el tejido alveolar y reduciendo el intercambio de oxígeno.",
        damageDetailEn = "Each puff deposits toxic microparticles and carbon monoxide, darkening alveolar tissue and choking oxygen transfer.",
        recoveryHeadlineEs = "Cilios activos y limpieza bronquial progresiva",
        recoveryHeadlineEn = "Active cilia & progressive bronchial clearance",
        recoveryDetailEs = "Entre los días 14 y 90 los cilios respiratorios vuelven a barrer el moco tóxico y la capacidad pulmonar mejora hasta un 30%.",
        recoveryDetailEn = "Between days 14 and 90 respiratory cilia regrow, clearing trapped toxins and boosting lung function up to 30%.",
        targetDays = 90,
    ),
    LIVER(
        drawableRes = R.drawable.img_organ_liver,
        labelEs = "Hígado",
        labelEn = "Liver",
        damageHeadlineEs = "Esteatosis grasa y cicatrización hepática",
        damageHeadlineEn = "Fatty steatosis & fibrotic liver scarring",
        damageDetailEs = "El metabolismo continuo de etanol sobrecarga los hepatocitos, acumulando grasa tóxica e inflamación que endurece el órgano.",
        damageDetailEn = "Continuous ethanol processing overloads liver cells, triggering fatty buildup, inflammation, and nodular scarring.",
        recoveryHeadlineEs = "Regeneración celular y reducción de grasa hepática",
        recoveryHeadlineEn = "Cellular regeneration & liver fat reversal",
        recoveryDetailEs = "El hígado es el órgano con mayor poder regenerativo: tras 30-90 días sin alcohol, la inflamación y la grasa hepática descienden drásticamente.",
        recoveryDetailEn = "The liver has remarkable regenerative capacity: after 30-90 alcohol-free days, fatty deposits and inflammation drop sharply.",
        targetDays = 90,
    ),
    HEART(
        drawableRes = R.drawable.img_organ_heart,
        labelEs = "Corazón y Vasos",
        labelEn = "Heart & Vessels",
        damageHeadlineEs = "Vasoconstricción y placa arterial acelerada",
        damageHeadlineEn = "Vasoconstriction & accelerated arterial plaque",
        damageDetailEs = "La nicotina y toxinas endurecen las arterias coronarias, elevan la presión arterial y obligan al miocardio a bombear con déficit de oxígeno.",
        damageDetailEn = "Nicotine and toxins stiffen coronary arteries, spike blood pressure, and force the heart muscle to pump under oxygen stress.",
        recoveryHeadlineEs = "Vasodilatación y menor riesgo coronario",
        recoveryHeadlineEn = "Restored vessel elasticity & lower cardiac risk",
        recoveryDetailEs = "A las 24h baja el monóxido de carbono y a las pocas semanas mejora la elasticidad vascular y el ritmo cardíaco en reposo.",
        recoveryDetailEn = "Within 24h carbon monoxide clears, and over weeks vascular elasticity and resting heart rate normalize.",
        targetDays = 60,
    );

    companion object {
        fun defaultFor(type: AddictionType): OrganFocus = when (type) {
            AddictionType.TABACO, AddictionType.VAPER -> LUNGS
            AddictionType.ALCOHOL -> LIVER
            AddictionType.OTRO -> HEART
        }
    }
}

private enum class OrganViewMode { SPLIT, DAMAGE_FOCUS, RECOVERY_FOCUS }

private val ObsidianClinicalBg = Color(0xFF070D0B)
private val ObsidianClinicalSurface = Color(0xFF101916)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrganImpactComparisonCard(
    addictionType: AddictionType,
    cleanDays: Int,
    language: AppLanguage,
) {
    var selectedOrgan by remember(addictionType) { mutableStateOf(OrganFocus.defaultFor(addictionType)) }
    var viewMode by remember { mutableStateOf(OrganViewMode.SPLIT) }
    var hideSensitive by remember { mutableStateOf(false) }
    var showFullscreen by remember { mutableStateOf(false) }

    val scaleAnim by animateFloatAsState(
        targetValue = if (viewMode == OrganViewMode.SPLIT) 1f else 1.72f,
        animationSpec = tween(420),
        label = "organ_zoom",
    )
    val offsetFraction by animateFloatAsState(
        targetValue = when (viewMode) {
            OrganViewMode.SPLIT -> 0f
            OrganViewMode.DAMAGE_FOCUS -> 0.42f
            OrganViewMode.RECOVERY_FOCUS -> -0.42f
        },
        animationSpec = tween(420),
        label = "organ_pan",
    )

    val recoveryProgress = (cleanDays.toFloat() / selectedOrgan.targetDays.toFloat()).coerceIn(0f, 1f)

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianClinicalBg),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp)),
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
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = TerracottaAlert, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.ES) "Impacto Anatómico Real" else "Real Anatomical Impact",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            text = if (language == AppLanguage.ES) "Daño por consumo vs. regeneración" else "Consumption damage vs. recovery",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.68f),
                        )
                    }
                }
                IconButton(
                    onClick = { hideSensitive = !hideSensitive },
                    modifier = Modifier.testTag("toggle_sensitive_organ_images_button"),
                ) {
                    Icon(
                        imageVector = if (hideSensitive) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = if (language == AppLanguage.ES) "Ocultar o mostrar imágenes" else "Toggle organ images",
                        tint = Color.White.copy(alpha = 0.8f),
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OrganFocus.entries.forEach { organ ->
                    val selected = selectedOrgan == organ
                    FilterChip(
                        selected = selected,
                        onClick = { selectedOrgan = organ },
                        label = { Text(if (language == AppLanguage.ES) organ.labelEs else organ.labelEn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TerracottaAlert.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            labelColor = Color.White.copy(alpha = 0.72f),
                        ),
                        modifier = Modifier.testTag("organ_chip_${organ.name.lowercase()}"),
                    )
                }
            }

            if (hideSensitive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianClinicalSurface)
                        .clickable { hideSensitive = false }
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, tint = DawnAmber)
                        Text(
                            text = if (language == AppLanguage.ES)
                                "Imágenes clínicas ocultas · Toca para mostrarlas"
                            else
                                "Clinical visuals hidden · Tap to reveal",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.82f),
                        )
                    }
                }
            } else {
                // Interactive dramatic anatomical split image
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                        .clickable { showFullscreen = true }
                        .testTag("organ_comparison_image"),
                ) {
                    Image(
                        painter = painterResource(id = selectedOrgan.drawableRes),
                        contentDescription = if (language == AppLanguage.ES)
                            "Comparativa anatómica de ${selectedOrgan.labelEs}: tejido dañado frente a tejido sano"
                        else
                            "Anatomical comparison of ${selectedOrgan.labelEn}: damaged vs healthy tissue",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scaleAnim
                                scaleY = scaleAnim
                                translationX = size.width * offsetFraction
                            },
                    )

                    // Subtle top/bottom vignette for sharp label contrast
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.55f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.78f),
                                    )
                                )
                            ),
                    )

                    // Center split laser line when in 50/50 split view
                    if (viewMode == OrganViewMode.SPLIT) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxHeight()
                                .padding(vertical = 10.dp)
                                .size(width = 2.dp, height = 999.dp)
                                .background(Color.White.copy(alpha = 0.35f)),
                        )
                    }

                    // Top clinical side tags
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (viewMode != OrganViewMode.RECOVERY_FOCUS) {
                            Text(
                                text = if (language == AppLanguage.ES) "DAÑO ACTIVO" else "ACTIVE DAMAGE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(TerracottaAlert.copy(alpha = 0.88f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        } else {
                            Spacer(Modifier.size(1.dp))
                        }

                        if (viewMode != OrganViewMode.DAMAGE_FOCUS) {
                            Text(
                                text = if (language == AppLanguage.ES) "REGENERACIÓN" else "RECOVERY",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ObsidianClinicalBg,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(SageGlow.copy(alpha = 0.92f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    // Fullscreen zoom badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(7.dp),
                    ) {
                        Icon(
                            Icons.Filled.ZoomIn,
                            contentDescription = if (language == AppLanguage.ES) "Ampliar imagen" else "Zoom image",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    // Bottom clinical caption
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 12.dp, end = 52.dp, bottom = 10.dp),
                    ) {
                        Text(
                            text = when (viewMode) {
                                OrganViewMode.DAMAGE_FOCUS ->
                                    if (language == AppLanguage.ES) selectedOrgan.damageHeadlineEs else selectedOrgan.damageHeadlineEn
                                OrganViewMode.RECOVERY_FOCUS ->
                                    if (language == AppLanguage.ES) selectedOrgan.recoveryHeadlineEs else selectedOrgan.recoveryHeadlineEn
                                OrganViewMode.SPLIT ->
                                    if (language == AppLanguage.ES)
                                        "Izquierda: consumo crónico · Derecha: tejido sano"
                                    else
                                        "Left: chronic use · Right: healthy tissue"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf(
                        OrganViewMode.SPLIT to (if (language == AppLanguage.ES) "50 / 50" else "50 / 50"),
                        OrganViewMode.DAMAGE_FOCUS to (if (language == AppLanguage.ES) "Ver daño" else "Damage"),
                        OrganViewMode.RECOVERY_FOCUS to (if (language == AppLanguage.ES) "Sanación" else "Healing"),
                    )
                    modes.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = viewMode == mode,
                            onClick = { viewMode = mode },
                            shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }

            // Clinical explanation + user's live organ recovery bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianClinicalSurface)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (viewMode == OrganViewMode.DAMAGE_FOCUS) {
                        if (language == AppLanguage.ES) selectedOrgan.damageDetailEs else selectedOrgan.damageDetailEn
                    } else {
                        if (language == AppLanguage.ES) selectedOrgan.recoveryDetailEs else selectedOrgan.recoveryDetailEn
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (language == AppLanguage.ES)
                            "Tu recuperación (${selectedOrgan.labelEs})"
                        else
                            "Your recovery (${selectedOrgan.labelEn})",
                        style = MaterialTheme.typography.labelMedium,
                        color = SageGlow,
                    )
                    Text(
                        text = "${(recoveryProgress * 100).toInt()}% · $cleanDays/${selectedOrgan.targetDays}d",
                        style = MaterialTheme.typography.labelMedium,
                        color = DawnAmber,
                    )
                }
                LinearProgressIndicator(
                    progress = { recoveryProgress },
                    color = SageGlow,
                    trackColor = TerracottaAlert.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                )
            }
        }
    }

    if (showFullscreen) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            BackHandler { showFullscreen = false }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .safeDrawingPadding()
                    .padding(16.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (language == AppLanguage.ES)
                                "${selectedOrgan.labelEs}: Daño vs. Recuperación"
                            else
                                "${selectedOrgan.labelEn}: Damage vs. Recovery",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        IconButton(onClick = { showFullscreen = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar vista ampliada", tint = Color.White)
                        }
                    }

                    Image(
                        painter = painterResource(id = selectedOrgan.drawableRes),
                        contentDescription = selectedOrgan.labelEs,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ObsidianClinicalSurface)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (language == AppLanguage.ES) selectedOrgan.damageHeadlineEs else selectedOrgan.damageHeadlineEn,
                            style = MaterialTheme.typography.labelLarge,
                            color = TerracottaAlert,
                        )
                        Text(
                            text = if (language == AppLanguage.ES) selectedOrgan.damageDetailEs else selectedOrgan.damageDetailEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (language == AppLanguage.ES) selectedOrgan.recoveryHeadlineEs else selectedOrgan.recoveryHeadlineEn,
                            style = MaterialTheme.typography.labelLarge,
                            color = SageGlow,
                        )
                        Text(
                            text = if (language == AppLanguage.ES) selectedOrgan.recoveryDetailEs else selectedOrgan.recoveryDetailEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ShieldOrganMotivationPanel(
    addictionType: AddictionType,
    cleanDays: Int,
    language: AppLanguage,
) {
    val organ = remember(addictionType) { OrganFocus.defaultFor(addictionType) }
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(TerracottaAlert.copy(alpha = 0.22f))
                .border(1.dp, TerracottaAlert.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("shield_organ_impact_toggle"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = TerracottaAlert, modifier = Modifier.size(18.dp))
                Text(
                    text = if (language == AppLanguage.ES)
                        "Recordatorio de impacto real (${organ.labelEs})"
                    else
                        "Real organ impact reminder (${organ.labelEn})",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }
            Text(
                text = if (expanded) (if (language == AppLanguage.ES) "Ocultar" else "Hide") else (if (language == AppLanguage.ES) "Ver" else "View"),
                style = MaterialTheme.typography.labelMedium,
                color = DawnAmber,
            )
        }

        AnimatedVisibility(visible = expanded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black),
            ) {
                Image(
                    painter = painterResource(id = organ.drawableRes),
                    contentDescription = organ.labelEs,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))
                        )
                        .padding(12.dp),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Text(
                        text = if (language == AppLanguage.ES)
                            "Llevas $cleanDays días sanando tus ${organ.labelEs.lowercase()}. No vuelvas atrás."
                        else
                            "You have spent $cleanDays days healing your ${organ.labelEn.lowercase()}. Don't go back.",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }
        }
    }
}
