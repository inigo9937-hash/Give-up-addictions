package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cloud.BotPrivateFeedback
import com.example.cloud.ChatChannel
import com.example.cloud.ChatChannelMeta
import com.example.cloud.ChatMessage
import com.example.cloud.ChatRateLimit
import com.example.cloud.UiState
import com.example.local.AppLanguage
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.TerracottaAlert
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val quickRepliesEs = listOf(
    "Yo también pasé por eso",
    "¿Has probado respiración 4-7-8?",
    "Aguanta 5 minutos, la ola pasa",
    "¡Orgulloso de tu paso hoy!",
)

private val quickRepliesEn = listOf(
    "I went through that too",
    "Have you tried 4-7-8 breathing?",
    "Hold on 5 minutes, the wave passes",
    "Proud of your step today!",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunityChatContent(
    language: AppLanguage,
    alias: String,
    teenModeEnabled: Boolean,
    activeChannel: ChatChannel,
    channelMetaState: UiState<ChatChannelMeta?>,
    messagesState: UiState<List<ChatMessage>>,
    botDmsState: UiState<List<BotPrivateFeedback>>,
    rateLimit: ChatRateLimit?,
    composerDraft: String,
    isSending: Boolean,
    onEnsureSeeded: () -> Unit,
    onSelectChannel: (ChatChannel) -> Unit,
    onDraftChange: (String) -> Unit,
    onSendMessage: (text: String, replyToAlias: String?) -> Unit,
    onSupportMessage: (String) -> Unit,
    onFlagMessage: (ChatMessage) -> Unit,
    onVotePoll: (String) -> Unit,
    onAcknowledgeBotDm: (dmId: String, rewrite: String?) -> Unit,
    onOpenCrisisHelp: () -> Unit,
) {
    LaunchedEffect(activeChannel) {
        onEnsureSeeded()
    }

    var replyTargetAlias by remember { mutableStateOf<String?>(null) }
    val revealedSensitiveIds = remember { mutableStateMapOf<String, Boolean>() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Transparency & Persistent Crisis Help Bar
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.SmartToy, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (language == AppLanguage.ES)
                                "Bot Moderador IA activo · No sustituye atención médica"
                            else
                                "AI Moderator Bot active · Not medical care",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Button(
                        onClick = onOpenCrisisHelp,
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaAlert, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("chat_crisis_sos_button"),
                    ) {
                        Icon(Icons.Filled.HealthAndSafety, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("SOS 024/112", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text(
                    text = if (language == AppLanguage.ES)
                        "Seudónimo activo: $alias · Nunca compartas teléfono, correo ni ubicación real. Mensajes caducan en 30 días."
                    else
                        "Active pseudonym: $alias · Never share phone, email, or real location. Messages expire after 30 days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 2. Channels by Addiction Type (or isolated Teen Room)
        if (teenModeEnabled) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(
                        text = if (language == AppLanguage.ES)
                            "Sala Joven aislada activa (Modo Adolescente). Separada de salas de adultos."
                        else
                            "Isolated Teen Room active (Teen Mode). Separated from adult rooms.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val adultChannels = ChatChannel.entries.filter { it != ChatChannel.TEEN }
                items(adultChannels) { ch ->
                    FilterChip(
                        selected = activeChannel == ch,
                        onClick = { onSelectChannel(ch) },
                        label = { Text(if (language == AppLanguage.ES) ch.labelEs else ch.labelEn) },
                        modifier = Modifier.testTag("chat_channel_${ch.firestoreId}"),
                    )
                }
            }
        }

        // 3. Weekly Challenge + 1-Question Bot Check-In Poll
        val meta = (channelMetaState as? UiState.Success)?.data
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = DawnAmber, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (language == AppLanguage.ES)
                            meta?.weeklyChallengeEs ?: activeChannel.weeklyChallengeEs
                        else
                            meta?.weeklyChallengeEn ?: activeChannel.weeklyChallengeEn,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Text(
                    text = if (language == AppLanguage.ES)
                        meta?.pollQuestionEs ?: "¿Hoy te sentiste acompañado en la tribu?"
                    else
                        meta?.pollQuestionEn ?: "Did you feel supported by the tribe today?",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    val happy = meta?.pollHappyCount ?: 0L
                    val neutral = meta?.pollNeutralCount ?: 0L
                    val low = meta?.pollLowCount ?: 0L
                    OutlinedButton(
                        onClick = { onVotePoll("happy") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("🙂 $happy", style = MaterialTheme.typography.labelMedium) }
                    OutlinedButton(
                        onClick = { onVotePoll("neutral") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("😐 $neutral", style = MaterialTheme.typography.labelMedium) }
                    OutlinedButton(
                        onClick = { onVotePoll("low") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("😞 $low", style = MaterialTheme.typography.labelMedium) }
                }
            }
        }

        // 4. Private Constructive Bot Feedback (DM — zero public shaming)
        val botDms = (botDmsState as? UiState.Success)?.data.orEmpty()
        botDms.take(2).forEach { dm ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("bot_private_dm_card"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (language == AppLanguage.ES)
                                "Mensaje privado del Bot Moderador (solo tú lo ves)"
                            else
                                "Private Moderator Bot feedback (only visible to you)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(dm.feedbackMessage, style = MaterialTheme.typography.bodySmall)
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (language == AppLanguage.ES) "Sugerencia: \"${dm.suggestedRewrite}\""
                            else "Suggestion: \"${dm.suggestedRewrite}\"",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onAcknowledgeBotDm(dm.id, dm.suggestedRewrite) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(if (language == AppLanguage.ES) "Usar sugerencia" else "Use suggestion", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { onAcknowledgeBotDm(dm.id, null) }) {
                            Text(if (language == AppLanguage.ES) "Entendido" else "Got it", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // 5. Real-Time Chat Messages
        when (messagesState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(messagesState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                }
            }
            is UiState.Success -> {
                val messages = messagesState.data
                if (messages.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (language == AppLanguage.ES)
                                "Sala lista. Comparte cómo va tu día o responde al reto semanal."
                            else
                                "Room ready. Share how your day is going or answer the weekly challenge.",
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        messages.takeLast(40).forEach { msg ->
                            val isBot = msg.botMessage || msg.senderRole == "bot"
                            val isCrisis = msg.crisisFlag || msg.moderationStatus == "CRISIS_ALERT"
                            val isRevealed = revealedSensitiveIds[msg.id] == true
                            val containerColor = when {
                                isCrisis -> MaterialTheme.colorScheme.errorContainer
                                isBot -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = containerColor),
                                border = if (!isBot && !isCrisis) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (isBot) {
                                                Icon(Icons.Filled.SmartToy, contentDescription = null, modifier = Modifier.size(16.dp), tint = ForestDeep)
                                            }
                                            Text(
                                                text = if (isBot) "BOT MODERADOR · AUTOMÁTICO" else msg.authorAlias,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isCrisis) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        val timeLabel = msg.createdAt?.toDate()?.let { fmt.format(it) } ?: "ahora"
                                        Text(
                                            text = timeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    if (!msg.replyToAlias.isNullOrBlank()) {
                                        Text(
                                            text = if (language == AppLanguage.ES) "En respuesta a @${msg.replyToAlias}" else "Replying to @${msg.replyToAlias}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }

                                    // Tap-to-reveal anti-contagion guard on relapse-sensitive messages
                                    if (msg.relapseSensitive && !isRevealed && !isBot) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable { revealedSensitiveIds[msg.id] = true }
                                                .padding(12.dp),
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Icon(Icons.Filled.Visibility, contentDescription = "Mostrar contenido sensible", tint = DawnAmber)
                                                Text(
                                                    text = if (language == AppLanguage.ES)
                                                        "Contenido sensible sobre recaída o impulso intenso. Toca aquí para leer si te sientes estable."
                                                    else
                                                        "Sensitive relapse/craving message. Tap to reveal only if you feel steady.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = msg.content,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isCrisis) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }

                                    if (isCrisis) {
                                        Button(
                                            onClick = onOpenCrisisHelp,
                                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaAlert, contentColor = Color.White),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        ) {
                                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(6.dp))
                                            Text(if (language == AppLanguage.ES) "Abrir ayuda 024 / 112 + Escudo" else "Open 024 / 112 Help + Shield")
                                        }
                                    }

                                    if (!isBot) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                TextButton(
                                                    onClick = { onSupportMessage(msg.id) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                ) {
                                                    Icon(Icons.Filled.Favorite, contentDescription = "Esto me ayudó", modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.size(4.dp))
                                                    Text(
                                                        text = if (language == AppLanguage.ES) "Me ayudó (${msg.supportCount})" else "Helped (${msg.supportCount})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                    )
                                                }
                                                TextButton(
                                                    onClick = { replyTargetAlias = msg.authorAlias },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = "Responder", modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.size(4.dp))
                                                    Text(if (language == AppLanguage.ES) "Responder" else "Reply", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            IconButton(onClick = { onFlagMessage(msg) }) {
                                                Icon(
                                                    Icons.Filled.Flag,
                                                    contentDescription = if (language == AppLanguage.ES) "Enviar a revisión" else "Flag for review",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Suggested Supportive Quick Replies
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val suggestions = if (language == AppLanguage.ES) quickRepliesEs else quickRepliesEn
            suggestions.forEach { reply ->
                AssistChip(
                    onClick = { onDraftChange(reply) },
                    label = { Text(reply, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }

        // 7. Composer with Daily Rate Limit Counter & Reply Banner
        if (replyTargetAlias != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (language == AppLanguage.ES) "Respondiendo a @$replyTargetAlias" else "Replying to @$replyTargetAlias",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                TextButton(onClick = { replyTargetAlias = null }) {
                    Text(if (language == AppLanguage.ES) "Quitar" else "Clear", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        val sentToday = rateLimit?.messagesTodayCount ?: 0L
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = composerDraft,
                onValueChange = onDraftChange,
                enabled = !isSending,
                label = {
                    Text(
                        if (language == AppLanguage.ES)
                            "Escribe a la tribu ($sentToday/50 hoy)"
                        else
                            "Message the tribe ($sentToday/50 today)"
                    )
                },
                maxLines = 3,
                modifier = Modifier.weight(1f).testTag("chat_composer_input"),
            )
            Button(
                onClick = {
                    val textToSend = composerDraft
                    val replyAlias = replyTargetAlias
                    replyTargetAlias = null
                    onSendMessage(textToSend, replyAlias)
                },
                enabled = !isSending && composerDraft.isNotBlank(),
                modifier = Modifier.height(52.dp).testTag("chat_send_button"),
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = if (language == AppLanguage.ES) "Enviar" else "Send")
                }
            }
        }
    }
}

@Composable
fun CrisisProtocolDialog(
    language: AppLanguage,
    onActivateShield: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = TerracottaAlert,
                modifier = Modifier.size(36.dp),
            )
        },
        title = {
            Text(
                if (language == AppLanguage.ES) "Ayuda Inmediata 24/7 · No Estás Solo" else "Immediate 24/7 Help · You Are Not Alone"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (language == AppLanguage.ES)
                        "Este chat es solo apoyo entre pares y el bot moderador no sustituye atención sanitaria ni urgencias. Habla ahora con una persona real:"
                    else
                        "This chat is peer support only and the moderator bot does not replace medical or emergency care. Reach a real person right now:",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(
                    onClick = { dialNumber(context, "024") },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaAlert, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().testTag("crisis_dial_024"),
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (language == AppLanguage.ES) "Llamar 024 · Conducta suicida (24h)" else "Call 024 · Suicide Support (24h)")
                }
                Button(
                    onClick = { dialNumber(context, "112") },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().testTag("crisis_dial_112"),
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (language == AppLanguage.ES) "Llamar 112 · Emergencias" else "Call 112 · Emergencies")
                }
                OutlinedButton(
                    onClick = { dialNumber(context, "900101010") },
                    modifier = Modifier.fillMaxWidth().testTag("crisis_dial_900101010"),
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (language == AppLanguage.ES) "900 101 010 · Ayuda en Adicciones" else "900 101 010 · Addiction Helpline")
                }
                Button(
                    onClick = {
                        onDismiss()
                        onActivateShield()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("crisis_activate_shield_button"),
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (language == AppLanguage.ES) "Activar Modo Escudo SOS (4-7-8)" else "Activate Shield Mode SOS (4-7-8)")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (language == AppLanguage.ES) "Cerrar" else "Close")
            }
        },
    )
}

private fun dialNumber(context: Context, number: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
