package com.example

import android.content.Context
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cloud.CloudRepository
import com.example.cloud.UiState
import com.example.cloud.attemptAutoSignIn
import com.example.cloud.configureAppCheck
import com.example.cloud.findActivity
import com.example.cloud.signOutFromGoogle
import com.example.local.LocalPreferences
import com.example.local.LocalSecurityPrefs
import com.example.local.LocalVaultRepository
import com.example.local.NotificationHelper
import com.example.ui.RebornViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunityAndTelemedScreen
import com.example.ui.screens.HealthPatternsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PinLockGateScreen
import com.example.ui.screens.PrivacyAndSettingsScreen
import com.example.ui.screens.ShieldModeOverlay
import com.example.ui.screens.TelemedVideoCallOverlay
import com.example.ui.screens.VaultScreen
import com.example.ui.stringsFor
import com.example.ui.theme.RebornTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private enum class RebornNavTab { HOME, VAULT, COMMUNITY, HEALTH, PRIVACY }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        NotificationHelper.ensureChannels(this)
        val activateShieldFromIntent = intent?.getBooleanExtra("activate_shield", false) == true
        setContent {
            val localPrefs = remember { LocalPreferences(applicationContext) }
            val prefs by localPrefs.prefsFlow.collectAsStateWithLifecycle(initialValue = com.example.local.LocalSecurityPrefs())
            RebornTheme(themeMode = prefs.themeMode) {
                AppContent(initialShieldRequested = activateShieldFromIntent)
            }
        }
    }
}

@Composable
fun AppContent(initialShieldRequested: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val localPrefs = remember { LocalPreferences(context.applicationContext) }
    val prefsOrNull by remember {
        localPrefs.prefsFlow.map<LocalSecurityPrefs, LocalSecurityPrefs?> { it }
    }.collectAsStateWithLifecycle(initialValue = null)
    val prefs = prefsOrNull ?: LocalSecurityPrefs()
    val strings = stringsFor(prefs.language)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var startupCheckDone by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(prefsOrNull) {
        val loadedPrefs = prefsOrNull ?: return@LaunchedEffect
        if (!startupCheckDone) {
            if (currentUser != null || loadedPrefs.localGuestEnabled) {
                startupCheckDone = true
            } else {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                        startupCheckDone = true
                    },
                    onUnauthenticated = {
                        startupCheckDone = true
                    },
                    scope = scope,
                )
            }
        }
    }

    val user = currentUser
    if (prefsOrNull == null || !startupCheckDone) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else if (user != null) {
        val uid = user.uid
        key(uid) {
            val vm: RebornViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance(dbId)
                        RebornViewModel(
                            currentUserId = uid,
                            userDisplayNameHint = user.displayName ?: "Fénix",
                            userEmailHint = user.email,
                            isAuthenticated = true,
                            cloudRepo = CloudRepository(db),
                            localRepo = LocalVaultRepository(app),
                        )
                    }
                },
            )
            RebornShell(
                vm = vm,
                userDisplayNameHint = user.displayName ?: "Fénix",
                initialShieldRequested = initialShieldRequested,
                onCloudAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onSignOut = {
                    signOutFromGoogle(credentialManager, scope) {
                        currentUser = null
                    }
                },
            )
        }
    } else if (prefs.localGuestEnabled) {
        val guestUid = LocalVaultRepository.LOCAL_GUEST_UID
        key(guestUid) {
            val vm: RebornViewModel = viewModel(
                key = guestUid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        RebornViewModel(
                            currentUserId = guestUid,
                            userDisplayNameHint = "Fénix",
                            userEmailHint = null,
                            isAuthenticated = false,
                            cloudRepo = null,
                            localRepo = LocalVaultRepository(app),
                        )
                    }
                },
            )
            RebornShell(
                vm = vm,
                userDisplayNameHint = "Fénix",
                initialShieldRequested = initialShieldRequested,
                onCloudAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onSignOut = {
                    scope.launch { localPrefs.setLocalGuestEnabled(false) }
                },
            )
        }
    } else {
        AuthScreen(
            strings = strings,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onContinueWithoutAccount = {
                scope.launch { localPrefs.setLocalGuestEnabled(true) }
            },
        )
    }
}

@Composable
private fun RebornShell(
    vm: RebornViewModel,
    userDisplayNameHint: String,
    initialShieldRequested: Boolean,
    onCloudAuthSuccess: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val strings = stringsFor(prefs.language)
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
    val postsState by vm.postsState.collectAsStateWithLifecycle()
    val appointmentsState by vm.appointmentsState.collectAsStateWithLifecycle()
    val backupsState by vm.backupsState.collectAsStateWithLifecycle()
    val selectedPostId by vm.selectedPostId.collectAsStateWithLifecycle()
    val commentsState by vm.selectedPostCommentsState.collectAsStateWithLifecycle()
    val activeChatChannel by vm.activeChatChannel.collectAsStateWithLifecycle()
    val chatChannelMetaState by vm.chatChannelMetaState.collectAsStateWithLifecycle()
    val chatMessagesState by vm.chatMessagesState.collectAsStateWithLifecycle()
    val botDmsState by vm.botDmsState.collectAsStateWithLifecycle()
    val chatRateLimit by vm.chatRateLimitState.collectAsStateWithLifecycle()
    val chatComposerDraft by vm.chatComposerDraft.collectAsStateWithLifecycle()
    val isSendingChatMessage by vm.isSendingChatMessage.collectAsStateWithLifecycle()
    val activeCrisisDialog by vm.activeCrisisDialog.collectAsStateWithLifecycle()

    val geofences by vm.geofences.collectAsStateWithLifecycle()
    val locationEvents by vm.locationEvents.collectAsStateWithLifecycle()
    val journal by vm.journalEntries.collectAsStateWithLifecycle()
    val letters by vm.futureLetters.collectAsStateWithLifecycle()
    val photos by vm.personalPhotos.collectAsStateWithLifecycle()
    val biometrics by vm.biometrics.collectAsStateWithLifecycle()
    val consumptionLogs by vm.consumptionLogs.collectAsStateWithLifecycle()
    val patternSummary by vm.patternSummary.collectAsStateWithLifecycle()
    val calendarRisks by vm.calendarRisks.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
    val isVaultUnlocked by vm.isVaultUnlocked.collectAsStateWithLifecycle()
    val activeVideoCall by vm.activeVideoChannel.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by remember { mutableStateOf(RebornNavTab.HOME) }

    LaunchedEffect(initialShieldRequested) {
        if (initialShieldRequested) vm.setShieldMode(true)
    }

    LaunchedEffect(prefs.pinHash) {
        if (prefs.pinHash.isNotEmpty()) {
            vm.lockVaultIfPinSet()
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    if (!isVaultUnlocked && prefs.pinHash.isNotEmpty()) {
        PinLockGateScreen(
            language = prefs.language,
            biometricEnabled = prefs.biometricLockEnabled,
            onUnlockPin = { vm.unlockWithPin(it) },
            onRequestBiometric = {
                launchDeviceBiometric(context) { vm.unlockFromBiometric() }
            },
        )
        return
    }

    if (prefs.shieldActive) {
        val loadedProfile = (profileState as? UiState.Success)?.data
        val activeAddiction = com.example.cloud.AddictionType.fromRaw(
            loadedProfile?.addictionType ?: prefs.localProfile.addictionType
        )
        val activeCleanDays = loadedProfile?.cleanDays?.toInt() ?: prefs.localProfile.cleanDays
        ShieldModeOverlay(
            addictionType = activeAddiction,
            cleanDays = activeCleanDays,
            language = prefs.language,
            onDeactivate = { vm.setShieldMode(false) },
            onLogResisted = {
                vm.logCravingAndTherapy("Modo Escudo", 7, "Respiración 4-7-8", true)
            },
        )
        return
    }

    val activeCall = activeVideoCall
    if (activeCall != null) {
        TelemedVideoCallOverlay(
            appointment = activeCall,
            language = prefs.language,
            onEndCall = { vm.endTelemedCall(it) },
        )
        return
    }

    when (val pState = profileState) {
        UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(pState.message)
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null || !profile.onboardingCompleted) {
                OnboardingScreen(
                    strings = strings,
                    language = prefs.language,
                    defaultName = userDisplayNameHint,
                    onComplete = { alias, type, units, cost, days, teen, gPin, hour ->
                        vm.saveOnboarding(alias, type, units, cost, days, teen, gPin, hour)
                    },
                )
            } else {
                val navItems = listOf(
                    Triple(RebornNavTab.HOME, strings.navHome, Icons.Filled.Home),
                    Triple(RebornNavTab.VAULT, strings.navVault, Icons.Filled.Lock),
                    Triple(RebornNavTab.COMMUNITY, strings.navCommunity, Icons.Filled.Groups),
                    Triple(RebornNavTab.HEALTH, strings.navHealth, Icons.Filled.Favorite),
                    Triple(RebornNavTab.PRIVACY, strings.navPrivacy, Icons.Filled.Security),
                )

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 640.dp
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar {
                                    navItems.forEach { (tab, label, icon) ->
                                        NavigationBarItem(
                                            selected = activeTab == tab,
                                            onClick = { activeTab = tab },
                                            icon = { Icon(icon, contentDescription = label) },
                                            label = { Text(label, maxLines = 1) },
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                        )
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            if (useRail) {
                                NavigationRail {
                                    navItems.forEach { (tab, label, icon) ->
                                        NavigationRailItem(
                                            selected = activeTab == tab,
                                            onClick = { activeTab = tab },
                                            icon = { Icon(icon, contentDescription = label) },
                                            label = { Text(label, maxLines = 1) },
                                            modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                when (activeTab) {
                                    RebornNavTab.HOME -> HomeScreen(
                                        profile = profile,
                                        language = prefs.language,
                                        strings = strings,
                                        visualMode = prefs.visualMode,
                                        goalTitle = prefs.goalTitle,
                                        goalTargetEur = prefs.goalTargetEur,
                                        geofences = geofences,
                                        calendarRisks = calendarRisks,
                                        consumptionLogs = consumptionLogs,
                                        checkedInToday = prefs.lastCheckInDateKey == vm.todayDateKey(),
                                        onVisualModeChange = { vm.setVisualMode(it) },
                                        onActivateShield = { vm.setShieldMode(true) },
                                        onCheckInDay = { vm.logCleanDay(profile) },
                                        onResetStreak = { vm.resetStreak(profile) },
                                        onLogCraving = { tr, inten, ther, res, units ->
                                            vm.logCravingAndTherapy(tr, inten, ther, res, units, profile)
                                        },
                                        onLogConsumption = { units, note, reset ->
                                            vm.logConsumption(profile, units, note, reset)
                                        },
                                        onDeleteConsumptionLog = { vm.deleteConsumptionLog(it) },
                                        onUpdateBaseline = { type, units, cost ->
                                            vm.updateConsumptionBaseline(profile, type, units, cost)
                                        },
                                        onCheckGeofences = { vm.checkCurrentLocationGeofences() },
                                        onAddGeofence = { label -> vm.addGeofenceAtCurrentOrManual(label, null, null, 150f) },
                                        onScanCalendar = { vm.scanDeviceCalendar() },
                                        onTestCalendarTitle = { vm.testManualCalendarEvent(it) },
                                        onOpenHealthSimulators = { activeTab = RebornNavTab.HEALTH },
                                    )
                                    RebornNavTab.VAULT -> VaultScreen(
                                        language = prefs.language,
                                        strings = strings,
                                        journal = journal,
                                        letters = letters,
                                        photos = photos,
                                        geofences = geofences,
                                        locationEvents = locationEvents,
                                        onAddJournal = { t, b, m, tr, i -> vm.addJournal(t, b, m, tr, i) },
                                        onDeleteJournal = { vm.deleteJournal(it) },
                                        onAddLetter = { t, b, d -> vm.addFutureLetter(t, b, d) },
                                        onOpenLetter = { vm.openFutureLetter(it) },
                                        onImportPhoto = { uri, cap -> vm.importPrivatePhoto(uri, cap) },
                                        onDeletePhoto = { vm.deletePrivatePhoto(it) },
                                        onAddGeofence = { lbl, lat, lon, rad -> vm.addGeofenceAtCurrentOrManual(lbl, lat, lon, rad) },
                                        onToggleGeofence = { vm.toggleGeofence(it) },
                                        onTriggerGeofenceTest = { vm.triggerGeofenceTest(it) },
                                        onDeleteGeofence = { vm.deleteGeofence(it) },
                                    )
                                    RebornNavTab.COMMUNITY -> CommunityAndTelemedScreen(
                                        isAuthenticated = vm.isAuthenticated,
                                        alias = profile.displayName,
                                        language = prefs.language,
                                        strings = strings,
                                        teenModeEnabled = prefs.teenModeEnabled,
                                        guardianPinHash = prefs.guardianPinHash,
                                        postsState = postsState,
                                        leaderboardState = leaderboardState,
                                        appointmentsState = appointmentsState,
                                        selectedPostId = selectedPostId,
                                        commentsState = commentsState,
                                        activeChatChannel = activeChatChannel,
                                        chatChannelMetaState = chatChannelMetaState,
                                        chatMessagesState = chatMessagesState,
                                        botDmsState = botDmsState,
                                        chatRateLimit = chatRateLimit,
                                        chatComposerDraft = chatComposerDraft,
                                        isSendingChatMessage = isSendingChatMessage,
                                        showCrisisDialog = activeCrisisDialog,
                                        onAuthSuccess = onCloudAuthSuccess,
                                        onEnsureChatSeeded = { vm.ensureActiveChatSeeded() },
                                        onSelectChatChannel = { vm.selectChatChannel(it) },
                                        onChatDraftChange = { vm.updateChatDraft(it) },
                                        onSendChatMessage = { text, replyTo ->
                                            vm.sendChatMessage(profile.displayName, text, prefs.language, replyTo)
                                        },
                                        onSupportChatMessage = { vm.supportChatMessage(it) },
                                        onFlagChatMessage = { vm.flagChatMessage(it) },
                                        onVoteChannelPoll = { vm.voteChannelPoll(it) },
                                        onAcknowledgeBotDm = { dmId, rewrite -> vm.acknowledgeBotDm(dmId, rewrite) },
                                        onOpenCrisisHelp = { vm.triggerCrisisHelpManual(profile.displayName) },
                                        onDismissCrisisHelp = { vm.dismissCrisisDialog() },
                                        onActivateShield = { vm.setShieldMode(true) },
                                        onCreatePost = { cat, t, c -> vm.createPost(profile.displayName, cat, t, c) },
                                        onSupportPost = { vm.supportPost(it) },
                                        onSelectPostComments = { vm.selectPostForComments(it) },
                                        onAddComment = { postId, c -> vm.addComment(postId, profile.displayName, c) },
                                        onScheduleAppointment = { sp, spec, hrs -> vm.scheduleAppointment(sp, spec, hrs) },
                                        onStartTelemedCall = { vm.startTelemedCall(it) },
                                        onCancelAppointment = { vm.cancelAppointment(it) },
                                    )
                                    RebornNavTab.HEALTH -> HealthPatternsScreen(
                                        addictionType = com.example.cloud.AddictionType.fromRaw(profile.addictionType),
                                        dailyCostEur = profile.dailyCostEur,
                                        dailyUnits = profile.dailyUnits.toInt(),
                                        cleanDays = profile.cleanDays.toInt(),
                                        goalTitle = prefs.goalTitle,
                                        goalTargetEur = prefs.goalTargetEur,
                                        language = prefs.language,
                                        strings = strings,
                                        biometrics = biometrics,
                                        patternSummary = patternSummary,
                                        onSaveGoal = { title, target -> vm.setPersonalGoal(title, target) },
                                        onActivateShield = { vm.setShieldMode(true) },
                                        onLogResisted = {
                                            vm.logCravingAndTherapy("Simulador Solo Uno", 8, "Análisis de impacto", true)
                                        },
                                        onAddBiometric = { hr, hrv, st, sl, src -> vm.addBiometricSnapshot(hr, hrv, st, sl, src) },
                                    )
                                    RebornNavTab.PRIVACY -> PrivacyAndSettingsScreen(
                                        isAuthenticated = vm.isAuthenticated,
                                        language = prefs.language,
                                        strings = strings,
                                        prefs = prefs,
                                        localItemsCount = journal.size + letters.size + photos.size + geofences.size + biometrics.size + consumptionLogs.size,
                                        backups = (backupsState as? UiState.Success)?.data ?: emptyList(),
                                        onAuthSuccess = onCloudAuthSuccess,
                                        onCreateBackup = { pass -> vm.createCloudBackup(profile, pass) },
                                        onRestoreBackup = { backup, pass -> vm.restoreCloudBackup(backup, profile, pass) },
                                        onSetTheme = { vm.setThemeMode(it) },
                                        onSetLanguage = { vm.setLanguage(it) },
                                        onSetPin = { vm.setPin(it) },
                                        onSetBiometric = { vm.setBiometricLock(it) },
                                        onSetTeenMode = { enabled, pin -> vm.setTeenMode(enabled, pin) },
                                        onTestNotification = { vm.testLocalNotification() },
                                        onSignOut = onSignOut,
                                        onRightToBeForgotten = { vm.executeRightToBeForgotten(onSignOut) },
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

private fun launchDeviceBiometric(context: Context, onSuccess: () -> Unit) {
    val activity = context.findActivity() ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle("Reborn")
            .setSubtitle("Desbloquea tu bóveda privada")
            .setNegativeButton("Usar PIN", ContextCompat.getMainExecutor(activity)) { _, _ -> }
            .build()
        prompt.authenticate(
            CancellationSignal(),
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }
            },
        )
    }
}
