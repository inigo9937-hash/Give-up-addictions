package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.cloud.AddictionType
import com.example.cloud.BotPrivateFeedback
import com.example.cloud.ChatChannel
import com.example.cloud.ChatChannelMeta
import com.example.cloud.ChatMessage
import com.example.cloud.ChatRateLimit
import com.example.cloud.CommunityPost
import com.example.cloud.LeaderboardEntry
import com.example.cloud.PostCategory
import com.example.cloud.PostComment
import com.example.cloud.TelemedAppointment
import com.example.cloud.TreeStage
import com.example.cloud.UiState
import com.example.local.AppLanguage
import com.example.local.CryptoVault
import com.example.ui.RebornStrings
import com.example.ui.components.HybridLayerBadge
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.SageGlow
import com.example.ui.theme.TerracottaAlert
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class CommunityTab { CHAT, FORUM, RANKINGS, TELEMED }

@Composable
fun CommunityAndTelemedScreen(
    isAuthenticated: Boolean,
    alias: String,
    language: AppLanguage,
    strings: RebornStrings,
    teenModeEnabled: Boolean,
    guardianPinHash: String,
    postsState: UiState<List<CommunityPost>>,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    appointmentsState: UiState<List<TelemedAppointment>>,
    selectedPostId: String?,
    commentsState: UiState<List<PostComment>>,
    activeChatChannel: ChatChannel,
    chatChannelMetaState: UiState<ChatChannelMeta?>,
    chatMessagesState: UiState<List<ChatMessage>>,
    botDmsState: UiState<List<BotPrivateFeedback>>,
    chatRateLimit: ChatRateLimit?,
    chatComposerDraft: String,
    isSendingChatMessage: Boolean,
    showCrisisDialog: Boolean,
    onAuthSuccess: () -> Unit,
    onEnsureChatSeeded: () -> Unit,
    onSelectChatChannel: (ChatChannel) -> Unit,
    onChatDraftChange: (String) -> Unit,
    onSendChatMessage: (text: String, replyToAlias: String?) -> Unit,
    onSupportChatMessage: (String) -> Unit,
    onFlagChatMessage: (ChatMessage) -> Unit,
    onVoteChannelPoll: (String) -> Unit,
    onAcknowledgeBotDm: (dmId: String, rewrite: String?) -> Unit,
    onOpenCrisisHelp: () -> Unit,
    onDismissCrisisHelp: () -> Unit,
    onActivateShield: () -> Unit,
    onCreatePost: (PostCategory, String, String) -> Unit,
    onSupportPost: (String) -> Unit,
    onSelectPostComments: (String?) -> Unit,
    onAddComment: (String, String) -> Unit,
    onScheduleAppointment: (String, String, Int) -> Unit,
    onStartTelemedCall: (TelemedAppointment) -> Unit,
    onCancelAppointment: (String) -> Unit,
) {
    var activeTab by remember { mutableStateOf(CommunityTab.CHAT) }
    var forumUnlockedForTeen by remember { mutableStateOf(false) }
    var showCreatePost by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf<PostCategory?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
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
                        text = if (language == AppLanguage.ES) "Tribu y Telemedicina" else "Tribe & Telemedicine",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    HybridLayerBadge(isLocal = false, label = strings.cloudBadge)
                }
            }

            if (!isAuthenticated) {
                item {
                    OptionalGoogleConnectCard(
                        language = language,
                        title = if (language == AppLanguage.ES) "Conecta tu cuenta para entrar a la Tribu" else "Connect your account to join the Tribe",
                        description = if (language == AppLanguage.ES)
                            "Estás usando Reborn en modo local privado. Si deseas entrar al chat global 24/7 con bot moderador, foros o telemedicina, conecta tu cuenta de Google cuando quieras. Tu progreso local se conservará."
                        else
                            "You are using Reborn in private local mode. Connect Google anytime to join 24/7 moderated community chat, forums, or telemedicine. Your local progress will be migrated automatically.",
                        onAuthSuccess = onAuthSuccess,
                    )
                }
            } else {
                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val tabs = listOf(
                            CommunityTab.CHAT to (if (language == AppLanguage.ES) "Chat 24/7" else "Chat 24/7"),
                            CommunityTab.FORUM to (if (language == AppLanguage.ES) "Foro" else "Forum"),
                            CommunityTab.RANKINGS to "Rankings",
                            CommunityTab.TELEMED to (if (language == AppLanguage.ES) "Telemed" else "Telemed"),
                        )
                        tabs.forEachIndexed { idx, (tab, title) ->
                            SegmentedButton(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                                modifier = Modifier.testTag("community_tab_${tab.name.lowercase()}"),
                            ) {
                                Text(title, maxLines = 1)
                            }
                        }
                    }
                }

                when (activeTab) {
                CommunityTab.CHAT -> {
                    item {
                        CommunityChatContent(
                            language = language,
                            alias = alias,
                            teenModeEnabled = teenModeEnabled,
                            activeChannel = activeChatChannel,
                            channelMetaState = chatChannelMetaState,
                            messagesState = chatMessagesState,
                            botDmsState = botDmsState,
                            rateLimit = chatRateLimit,
                            composerDraft = chatComposerDraft,
                            isSending = isSendingChatMessage,
                            onEnsureSeeded = onEnsureChatSeeded,
                            onSelectChannel = onSelectChatChannel,
                            onDraftChange = onChatDraftChange,
                            onSendMessage = onSendChatMessage,
                            onSupportMessage = onSupportChatMessage,
                            onFlagMessage = onFlagChatMessage,
                            onVotePoll = onVoteChannelPoll,
                            onAcknowledgeBotDm = onAcknowledgeBotDm,
                            onOpenCrisisHelp = onOpenCrisisHelp,
                        )
                    }
                }
                CommunityTab.FORUM -> {
                    if (teenModeEnabled && !forumUnlockedForTeen) {
                        item {
                            TeenForumLockCard(
                                language = language,
                                guardianPinHash = guardianPinHash,
                                onUnlocked = { forumUnlockedForTeen = true },
                            )
                        }
                    } else {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = selectedCategoryFilter == null,
                                    onClick = { selectedCategoryFilter = null },
                                    label = { Text(if (language == AppLanguage.ES) "Todos" else "All") },
                                )
                                PostCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategoryFilter == cat,
                                        onClick = { selectedCategoryFilter = cat },
                                        label = { Text(if (language == AppLanguage.ES) cat.labelEs else cat.labelEn) },
                                    )
                                }
                            }
                        }

                        when (postsState) {
                            UiState.Loading -> item { CenterLoader() }
                            is UiState.Error -> item { ErrorStateCard(postsState.message) }
                            is UiState.Success -> {
                                val filtered = postsState.data.filter {
                                    selectedCategoryFilter == null || it.category == selectedCategoryFilter?.name
                                }
                                if (filtered.isEmpty()) {
                                    item {
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = if (language == AppLanguage.ES)
                                                    "Aún no hay publicaciones. ¡Comparte un logro o mensaje de apoyo con tu seudónimo!"
                                                else
                                                    "No posts yet. Share an achievement or encouragement using your pseudonym!",
                                                modifier = Modifier.padding(20.dp),
                                            )
                                        }
                                    }
                                } else {
                                    items(filtered, key = { it.id }) { post ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text(post.authorAlias, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                                    Text(
                                                        PostCategory.fromRaw(post.category).let {
                                                            if (language == AppLanguage.ES) it.labelEs else it.labelEn
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = DawnAmber,
                                                    )
                                                }
                                                Text(post.title, style = MaterialTheme.typography.titleMedium)
                                                Text(post.content, style = MaterialTheme.typography.bodyLarge)
                                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                    TextButton(onClick = { onSupportPost(post.id) }) {
                                                        Icon(Icons.Filled.Favorite, contentDescription = "Apoyar", modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.size(4.dp))
                                                        Text("${post.supportCount}")
                                                    }
                                                    TextButton(onClick = { onSelectPostComments(post.id) }) {
                                                        Icon(Icons.Filled.ChatBubbleOutline, contentDescription = "Comentarios", modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.size(4.dp))
                                                        Text("${post.commentsCount}")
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

                CommunityTab.RANKINGS -> {
                    when (leaderboardState) {
                        UiState.Loading -> item { CenterLoader() }
                        is UiState.Error -> item { ErrorStateCard(leaderboardState.message) }
                        is UiState.Success -> {
                            itemsIndexed(leaderboardState.data, key = { _, item -> item.userId }) { idx, entry ->
                                val stage = TreeStage.fromRaw(entry.treeStage)
                                val habit = AddictionType.fromRaw(entry.addictionType)
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(if (idx == 0) DawnAmber else MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text("#${idx + 1}", style = MaterialTheme.typography.labelLarge, color = ForestDeep)
                                            }
                                            Column {
                                                Text(entry.alias, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    "${if (language == AppLanguage.ES) habit.labelEs else habit.labelEn} · ${if (language == AppLanguage.ES) stage.labelEs else stage.labelEn}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("${entry.cleanDays}d", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = DawnAmber, modifier = Modifier.size(14.dp))
                                                Text(" ${entry.badgesCount}", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                CommunityTab.TELEMED -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_telemed_doctor),
                                    contentDescription = "Especialista de telemedicina",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(72.dp).clip(CircleShape),
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Dra. Elena Martín (Agenda)", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (language == AppLanguage.ES)
                                            "Psicología Clínica · Registro de citas y prueba previa de cámara/audio"
                                        else
                                            "Clinical Psychology · Appointment log & pre-visit camera check",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(
                                        onClick = { showScheduleDialog = true },
                                        modifier = Modifier.testTag("schedule_telemed_button"),
                                    ) {
                                        Text(if (language == AppLanguage.ES) "Agendar consulta" else "Schedule session")
                                    }
                                }
                            }
                        }
                    }

                    when (appointmentsState) {
                        UiState.Loading -> item { CenterLoader() }
                        is UiState.Error -> item { ErrorStateCard(appointmentsState.message) }
                        is UiState.Success -> {
                            val fmt = SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault())
                            items(appointmentsState.data, key = { it.id }) { appt ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(appt.specialistName, style = MaterialTheme.typography.titleMedium)
                                            Text(appt.status.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Text(
                                            "${appt.specialty} · ${fmt.format(Date(appt.scheduledAtMillis))} · Canal ${appt.channelName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (appt.status == "scheduled") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onStartTelemedCall(appt) },
                                                    modifier = Modifier.weight(1f).testTag("join_telemed_call_button"),
                                                ) {
                                                    Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.size(6.dp))
                                                    Text(if (language == AppLanguage.ES) "Probar cámara/sala" else "Test camera/room")
                                                }
                                                OutlinedButton(onClick = { onCancelAppointment(appt.id) }) {
                                                    Text(if (language == AppLanguage.ES) "Cancelar" else "Cancel")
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
            }
        }

        if (isAuthenticated && activeTab == CommunityTab.FORUM && (!teenModeEnabled || forumUnlockedForTeen)) {
            FloatingActionButton(
                onClick = { showCreatePost = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("create_forum_post_fab"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Publicar en foro")
            }
        }
    }

    if (showCreatePost) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(PostCategory.APOYO) }
        AlertDialog(
            onDismissRequest = { showCreatePost = false },
            title = { Text(if (language == AppLanguage.ES) "Publicar como $alias" else "Post as $alias") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PostCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(if (language == AppLanguage.ES) cat.labelEs else cat.labelEn) },
                            )
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true)
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Mensaje") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.trim().length >= 3 && content.trim().length >= 3) {
                        onCreatePost(category, title, content)
                        showCreatePost = false
                    }
                }) { Text(if (language == AppLanguage.ES) "Publicar" else "Post") }
            },
            dismissButton = { TextButton(onClick = { showCreatePost = false }) { Text("Cancelar") } },
        )
    }

    if (selectedPostId != null) {
        var commentText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { onSelectPostComments(null) },
            title = { Text(if (language == AppLanguage.ES) "Comentarios" else "Comments") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (commentsState) {
                        UiState.Loading -> CenterLoader()
                        is UiState.Error -> Text(commentsState.message, color = MaterialTheme.colorScheme.error)
                        is UiState.Success -> {
                            if (commentsState.data.isEmpty()) {
                                Text(if (language == AppLanguage.ES) "Sé el primero en apoyar." else "Be the first to reply.")
                            } else {
                                commentsState.data.take(6).forEach { c ->
                                    Text("${c.authorAlias}: ${c.content}", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        label = { Text(if (language == AppLanguage.ES) "Tu respuesta" else "Your reply") },
                        trailingIcon = {
                            IconButton(onClick = {
                                if (commentText.isNotBlank()) {
                                    onAddComment(selectedPostId, commentText)
                                    commentText = ""
                                }
                            }) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { onSelectPostComments(null) }) { Text("Cerrar") }
            },
        )
    }

    if (showScheduleDialog) {
        var specialist by remember { mutableStateOf("Dra. Elena Martín") }
        var specialty by remember { mutableStateOf("Psicología Clínica") }
        AlertDialog(
            onDismissRequest = { showScheduleDialog = false },
            title = { Text(if (language == AppLanguage.ES) "Agendar Telemedicina" else "Schedule Telemedicine") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = specialist, onValueChange = { specialist = it }, label = { Text("Especialista") })
                    OutlinedTextField(value = specialty, onValueChange = { specialty = it }, label = { Text("Especialidad") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (specialist.trim().length >= 2 && specialty.trim().length >= 2) {
                        onScheduleAppointment(specialist, specialty, 24)
                        showScheduleDialog = false
                    }
                }) { Text(if (language == AppLanguage.ES) "Confirmar cita" else "Confirm") }
            },
            dismissButton = { TextButton(onClick = { showScheduleDialog = false }) { Text("Cancelar") } },
        )
    }
    if (showCrisisDialog) {
        CrisisProtocolDialog(
            language = language,
            onActivateShield = onActivateShield,
            onDismiss = onDismissCrisisHelp,
        )
    }
}

@Composable
private fun TeenForumLockCard(
    language: AppLanguage,
    guardianPinHash: String,
    onUnlocked: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf(false) }
    val missingPin = guardianPinHash.isEmpty()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.SupervisorAccount, contentDescription = null)
                Text(
                    if (language == AppLanguage.ES) "Supervisión Parental Activa" else "Parental Supervision Active",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                text = when {
                    missingPin && language == AppLanguage.ES ->
                        "Configura un PIN parental en Privacidad para autorizar acceso al foro público. Mientras tanto, la Sala Joven del Chat 24/7 permanece disponible."
                    missingPin ->
                        "Set a guardian PIN in Privacy settings to authorize public forum access. Teen Room in 24/7 Chat remains available."
                    language == AppLanguage.ES ->
                        "El foro público está restringido en Modo Adolescente. Ingresa el PIN parental para desbloquearlo."
                    else ->
                        "Public forum is restricted in Teen Mode. Enter guardian PIN to unlock."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!missingPin) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { err = false; pin = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("PIN parental") },
                    visualTransformation = PasswordVisualTransformation(),
                    isError = err,
                    singleLine = true,
                )
                Button(onClick = {
                    if (guardianPinHash.isNotEmpty() && CryptoVault.hashPin(pin) == guardianPinHash) {
                        onUnlocked()
                    } else {
                        err = true
                    }
                }) {
                    Text(if (language == AppLanguage.ES) "Autorizar acceso" else "Authorize access")
                }
            }
        }
    }
}

@Composable
fun TelemedVideoCallOverlay(
    appointment: TelemedAppointment,
    language: AppLanguage,
    onEndCall: (markCompleted: Boolean) -> Unit,
) {
    BackHandler { onEndCall(false) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var micMuted by remember { mutableStateOf(false) }
    var cameraOn by remember { mutableStateOf(true) }
    var hasPermissions by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        hasPermissions = perms[Manifest.permission.CAMERA] == true && perms[Manifest.permission.RECORD_AUDIO] == true
    }

    LaunchedEffect(Unit) {
        if (!hasPermissions) {
            launcher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestDeep)
            .safeDrawingPadding()
            .padding(20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = SageGlow, modifier = Modifier.size(16.dp))
                    Text(
                        if (language == AppLanguage.ES)
                            "Pre-consulta local (Preview) · ${appointment.channelName}"
                        else
                            "Local pre-visit check (Preview) · ${appointment.channelName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SageGlow,
                    )
                }
                Text(appointment.specialistName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    if (language == AppLanguage.ES)
                        "${appointment.specialty} · Prueba de cámara y micro (sin transmisión externa)"
                    else
                        "${appointment.specialty} · Local camera & mic check",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                if (hasPermissions && cameraOn) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val future = ProcessCameraProvider.getInstance(ctx)
                            future.addListener({
                                val provider = future.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                try {
                                    provider.unbindAll()
                                    provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_FRONT_CAMERA,
                                        preview,
                                    )
                                } catch (_: Exception) { }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_telemed_doctor),
                            contentDescription = null,
                            modifier = Modifier.size(110.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop,
                        )
                        Text(
                            if (!hasPermissions) "Concede cámara y micrófono para la consulta" else "Cámara pausada",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { micMuted = !micMuted },
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                ) {
                    Icon(if (micMuted) Icons.Filled.MicOff else Icons.Filled.Mic, contentDescription = "Micrófono", tint = Color.White)
                }
                IconButton(
                    onClick = { cameraOn = !cameraOn },
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                ) {
                    Icon(if (cameraOn) Icons.Filled.Videocam else Icons.Filled.VideocamOff, contentDescription = "Cámara", tint = Color.White)
                }
                Button(
                    onClick = { onEndCall(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaAlert, contentColor = Color.White),
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp).testTag("end_telemed_call_button"),
                ) {
                    Icon(Icons.Filled.CallEnd, contentDescription = "Finalizar llamada")
                }
            }
        }
    }
}

@Composable
private fun CenterLoader() {
    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorStateCard(msg: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(msg, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp))
    }
}
