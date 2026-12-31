package com.neckplace.app

import android.Manifest
import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.neckplace.app.auth.AppEntryState
import com.neckplace.app.auth.AuthRoutingPolicy
import com.neckplace.app.auth.GoogleSignInHelper
import com.google.firebase.messaging.FirebaseMessaging
import com.neckplace.app.haptics.PulseHapticPlayer
import com.neckplace.app.notifications.MilestoneReminderScheduler
import com.neckplace.app.notifications.NeckplaceNotificationManager
import com.neckplace.app.security.BiometricAvailability
import com.neckplace.app.security.BiometricLockHelper
import com.neckplace.app.ui.BiometricLockOverlay
import com.neckplace.app.ui.CoupleArchiveAndExportSheet
import com.neckplace.app.ui.CreateSecretNoteSheet
import com.neckplace.app.ui.CreateTimeCapsuleSheet
import com.neckplace.app.ui.CreateTimelineMemorySheet
import com.neckplace.app.ui.CreateWishSheet
import com.neckplace.app.ui.DailyQuestionSheet
import com.neckplace.app.ui.HomeScreen
import com.neckplace.app.ui.MemoriesScreen
import com.neckplace.app.ui.MemoryDetailSheet
import com.neckplace.app.ui.MilestonesAndRemindersSheet
import com.neckplace.app.ui.MoodQuickPickerSheet
import com.neckplace.app.ui.NecklaceCertificateScreen
import com.neckplace.app.ui.NeckplaceSplashScreen
import com.neckplace.app.ui.OnboardingAuthScreen
import android.widget.Toast
import com.neckplace.app.ui.PairRitualSheet
import com.neckplace.app.ui.PairingBottomSheet
import com.neckplace.app.ui.ProfileSetupScreen
import com.neckplace.app.ui.RelationshipDatesSheet
import com.neckplace.app.ui.RevealSecretNoteSheet
import com.neckplace.app.ui.ScanScreen
import com.neckplace.app.ui.SecurityAndPrivacySheet
import com.neckplace.app.ui.SettingsScreen
import com.neckplace.app.ui.SongOfDaySheet
import com.neckplace.app.ui.ViewTimeCapsuleSheet
import com.neckplace.app.ui.displayLabelTr
import com.neckplace.app.sync.OfflineSyncScheduler
import com.neckplace.app.widget.NeckplaceWidgetUpdater
import com.neckplace.core.database.CachedTimelineState
import com.neckplace.core.database.CoupleWidgetPreferences
import com.neckplace.core.database.CoupleWidgetSnapshot
import com.neckplace.core.database.LocalMemoryComment
import com.neckplace.core.database.LocalSessionPreferences
import com.neckplace.core.database.MemoryInteractionPolicy
import com.neckplace.core.database.MemoryReaction
import com.neckplace.core.database.MilestoneReminderPreferences
import com.neckplace.core.database.OfflineSyncPolicy
import com.neckplace.core.database.OfflineSyncQueueStore
import com.neckplace.core.database.PendingSyncAction
import com.neckplace.core.database.PendingSyncKind
import com.neckplace.core.database.ReminderSettings
import com.neckplace.core.database.SecurityPrivacyPreferences
import com.neckplace.core.database.SongAndLocationPreferences
import com.neckplace.core.database.StoredLocationPin
import com.neckplace.core.database.StoredSongOfDay
import com.neckplace.core.database.StoredSpecialDay
import com.neckplace.core.database.TimelineOfflineCache
import com.neckplace.core.model.AuthRepository
import com.neckplace.core.model.ChipType
import com.neckplace.core.model.Couple
import com.neckplace.core.model.DailyAnswer
import com.neckplace.core.model.Mood
import com.neckplace.core.model.Necklace
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.NecklaceStatus
import com.neckplace.core.model.NoteMediaType
import com.neckplace.core.model.PulseEvent
import com.neckplace.core.model.PulseType
import com.neckplace.core.model.SecretNote
import com.neckplace.core.model.SharedTheme
import com.neckplace.core.model.TimeCapsule
import com.neckplace.core.model.TimelineMemory
import com.neckplace.core.model.UnlockType
import com.neckplace.core.model.UserProfile
import com.neckplace.core.model.WishCategory
import com.neckplace.core.model.WishItem
import com.neckplace.core.network.AppLocale
import com.neckplace.core.network.CloudRunPairingFactory
import com.neckplace.core.network.CloudRunVerificationFactory
import com.neckplace.core.network.CoupleArchivePolicy
import com.neckplace.core.network.CoupleDashboardMapper
import com.neckplace.core.network.CoupleDataExportBuilder
import com.neckplace.core.network.CustomSpecialDay
import com.neckplace.core.network.DailyQuestionDocumentMapper
import com.neckplace.core.network.DailyQuestionState
import com.neckplace.core.network.OptionalLocationPin
import com.neckplace.core.network.SongAndLocationPolicy
import com.neckplace.core.network.SongOfDay
import java.time.Instant
import java.util.UUID
import com.neckplace.core.network.DebugLocalPairingService
import com.neckplace.core.network.FirebaseRuntime
import com.neckplace.core.network.FirestoreCapsuleRepository
import com.neckplace.core.network.FirestoreCoupleRepository
import com.neckplace.core.network.FirestoreDailyQuestionRepository
import com.neckplace.core.network.FirestoreNecklaceRepository
import com.neckplace.core.network.FirestoreNoteRepository
import com.neckplace.core.network.FirestorePulseRepository
import com.neckplace.core.network.FirestoreTimelineRepository
import com.neckplace.core.network.FirestoreUserRepository
import com.neckplace.core.network.FirestoreWishRepository
import com.neckplace.core.network.IncomingNotificationPayload
import com.neckplace.core.network.MilestoneCountdown
import com.neckplace.core.network.MilestonesCalculator
import com.neckplace.core.network.NotificationCategory
import com.neckplace.core.network.NotificationContract
import com.neckplace.core.network.PairingCodePolicy
import com.neckplace.core.network.PairingService
import com.neckplace.core.network.PulseDocumentMapper
import com.neckplace.core.network.RelationshipDates
import com.neckplace.core.network.SecurityAndPrivacyPolicy
import com.neckplace.core.network.TagVerificationService
import com.neckplace.core.nfc.NdefMessageParser
import com.neckplace.core.nfc.NfcReadEvent
import com.neckplace.core.ui.theme.NecklaceMaterialAccent
import com.neckplace.core.ui.theme.NecklaceMaterialThemeResolver
import com.neckplace.core.ui.theme.NeckplaceTheme
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private object NeckplaceRoutes {
    const val HOME = "biz"
    const val NECKLACE = "kolyem"
    const val MEMORIES = "anilar"
    const val SETTINGS = "ayarlar"
    const val SCAN = "scan"
    const val PROFILE = "profil"
}

private data class NeckplaceTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
)

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject
    lateinit var sessionPreferences: LocalSessionPreferences

    @Inject
    lateinit var firebaseRuntime: FirebaseRuntime

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var userRepository: FirestoreUserRepository

    @Inject
    lateinit var necklaceRepository: FirestoreNecklaceRepository

    @Inject
    lateinit var coupleRepository: FirestoreCoupleRepository

    @Inject
    lateinit var pulseRepository: FirestorePulseRepository

    @Inject
    lateinit var noteRepository: FirestoreNoteRepository

    @Inject
    lateinit var capsuleRepository: FirestoreCapsuleRepository

    @Inject
    lateinit var timelineRepository: FirestoreTimelineRepository

    @Inject
    lateinit var timelineOfflineCache: TimelineOfflineCache

    @Inject
    lateinit var milestoneReminderPreferences: MilestoneReminderPreferences

    @Inject
    lateinit var dailyQuestionRepository: FirestoreDailyQuestionRepository

    @Inject
    lateinit var wishRepository: FirestoreWishRepository

    @Inject
    lateinit var songAndLocationPreferences: SongAndLocationPreferences

    @Inject
    lateinit var coupleWidgetPreferences: CoupleWidgetPreferences

    @Inject
    lateinit var securityPrivacyPreferences: SecurityPrivacyPreferences

    @Inject
    lateinit var offlineSyncQueueStore: OfflineSyncQueueStore

    @Inject
    lateinit var cloudRunVerificationFactory: CloudRunVerificationFactory

    @Inject
    lateinit var cloudRunPairingFactory: CloudRunPairingFactory

    private val incomingNfcEvent = MutableStateFlow<NfcReadEvent?>(null)
    private val incomingPairCode = MutableStateFlow<String?>(null)
    private val incomingNotificationRoute = MutableStateFlow<String?>(null)
    private val incomingNotificationPulseType = MutableStateFlow<String?>(null)
    private val appUnlockedState = MutableStateFlow(true)
    private val biometricStatusMessage = MutableStateFlow<String?>(null)
    private var isAuthenticatingBiometric = false

    override fun onStop() {
        super.onStop()
        if (securityPrivacyPreferences.isBiometricLockEnabled() && !isAuthenticatingBiometric) {
            appUnlockedState.value = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appUnlockedState.value = !securityPrivacyPreferences.isBiometricLockEnabled()
        enableEdgeToEdge()
        handleIncomingIntent(intent)
        val backendStatusText = firebaseRuntime.environment.statusSummary()
        val isBackendConnected = firebaseRuntime.isConnected
        val cloudRunVerifier: TagVerificationService = cloudRunVerificationFactory.create()
        val cloudRunPairingService: PairingService = cloudRunPairingFactory.create()

        setContent {
            val pulseHapticPlayer = remember { PulseHapticPlayer(this@MainActivity) }
            val notificationManager = remember { NeckplaceNotificationManager(this@MainActivity) }
            val milestoneScheduler = remember { MilestoneReminderScheduler(this@MainActivity) }
            var reminderSettings by remember { mutableStateOf(milestoneReminderPreferences.loadSettings()) }
            var customSpecialDays by remember {
                mutableStateOf(
                    milestoneReminderPreferences.loadSpecialDays().map { stored ->
                        CustomSpecialDay(
                            id = stored.id,
                            title = stored.title,
                            month = stored.month,
                            dayOfMonth = stored.dayOfMonth,
                        )
                    },
                )
            }
            var pinnedSongOfDay by remember {
                mutableStateOf(
                    songAndLocationPreferences.loadSongOfDay()?.let { stored ->
                        SongOfDay(
                            url = stored.url,
                            title = stored.title,
                            artist = stored.artist,
                            provider = SongAndLocationPolicy.detectMusicProvider(stored.url),
                            addedByName = stored.addedByName,
                            updatedAtEpochMillis = stored.updatedAtEpochMillis,
                        )
                    },
                )
            }
            var locationPinsMap by remember {
                mutableStateOf(
                    songAndLocationPreferences.loadLocationPins().mapValues { (_, pin) ->
                        OptionalLocationPin(
                            label = pin.label,
                            latitude = pin.latitude,
                            longitude = pin.longitude,
                        )
                    },
                )
            }
            var notificationsEnabled by rememberSaveable {
                mutableStateOf(notificationManager.hasNotificationPermission())
            }
            var fcmStatusText by rememberSaveable {
                mutableStateOf(
                    if (isBackendConnected) "FCM bildirim kanalları hazır" else "Yerel önizleme (FCM kapalı)",
                )
            }
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                notificationsEnabled = granted
                fcmStatusText = if (granted) {
                    "Bildirimler açık · 4 kanal aktif"
                } else {
                    "Bildirim izni verilmedi"
                }
            }
            var activeTheme by rememberSaveable { mutableStateOf(SharedTheme.OBSIDIAN_GOLD) }
            var selectedMaterialAccentName by rememberSaveable { mutableStateOf<String?>(null) }
            var hapticEnabled by rememberSaveable { mutableStateOf(true) }
            var biometricLockEnabled by remember {
                mutableStateOf(securityPrivacyPreferences.isBiometricLockEnabled())
            }
            var lastExportAtMillis by remember {
                mutableStateOf(securityPrivacyPreferences.getLastExportAtMillis())
            }
            val isAppUnlocked by appUnlockedState.collectAsState()
            val lockStatusMsg by biometricStatusMessage.collectAsState()
            val pendingSyncCount by offlineSyncQueueStore.pendingCount.collectAsState()
            LaunchedEffect(pendingSyncCount) {
                if (pendingSyncCount > 0) {
                    OfflineSyncScheduler.enqueueConnectedSync(this@MainActivity)
                }
            }
            var selectedPulseTypeName by rememberSaveable { mutableStateOf(PulseType.HEARTBEAT.name) }
            var lastAutoPlayedPulseId by rememberSaveable { mutableStateOf<String?>(null) }
            var hasObservedInitialPulseSnapshot by rememberSaveable { mutableStateOf(false) }
            var isBootstrapping by rememberSaveable { mutableStateOf(true) }
            var hasCompletedOnboarding by rememberSaveable { mutableStateOf(false) }
            var isDebugPreviewActive by rememberSaveable { mutableStateOf(false) }
            var isSigningIn by rememberSaveable { mutableStateOf(false) }
            var authErrorMessage by rememberSaveable { mutableStateOf<String?>(null) }

            var needsInitialProfileSetup by rememberSaveable { mutableStateOf(false) }
            var hasRemoteProfileDoc by rememberSaveable { mutableStateOf(false) }
            var profileDisplayName by rememberSaveable { mutableStateOf("") }
            var profilePhotoUrl by rememberSaveable { mutableStateOf<String?>(null) }
            var profileMoodName by rememberSaveable { mutableStateOf(Mood.HAPPY.name) }
            var profileLocaleCode by rememberSaveable { mutableStateOf(AppLocale.TR.code) }
            var profileCoupleId by rememberSaveable { mutableStateOf("") }
            var isSavingProfile by rememberSaveable { mutableStateOf(false) }
            var profileErrorMessage by rememberSaveable { mutableStateOf<String?>(null) }
            var necklaceErrorMessage by rememberSaveable { mutableStateOf<String?>(null) }

            val pendingEvent by incomingNfcEvent.collectAsState()
            val pendingPairCode by incomingPairCode.collectAsState()
            val pendingNotificationRoute by incomingNotificationRoute.collectAsState()
            val pendingNotificationPulseType by incomingNotificationPulseType.collectAsState()
            val signedInUser by authRepository.currentUser.collectAsState(initial = null)
            val activeOwnerUid = signedInUser?.uid ?: "debug-preview-user"
            val selectedPulseType = PulseType.entries.firstOrNull { it.name == selectedPulseTypeName }
                ?: PulseType.HEARTBEAT
            val activePairingService: PairingService = remember(activeOwnerUid) {
                if (BuildConfig.DEBUG) DebugLocalPairingService(activeOwnerUid) else cloudRunPairingService
            }
            val localCouple by coupleRepository.localCouple.collectAsState(initial = null)
            val activeCoupleId = localCouple?.coupleId?.takeIf { it.isNotBlank() } ?: profileCoupleId
            val activeCoupleFlow = remember(activeCoupleId) {
                coupleRepository.observeActiveCouple(activeCoupleId)
            }
            val observedCouple by activeCoupleFlow.collectAsState(initial = localCouple)
            val relationshipDates by coupleRepository.localDates.collectAsState(initial = RelationshipDates())
            val upcomingMilestones = remember(relationshipDates, customSpecialDays) {
                MilestonesCalculator.computeUpcomingMilestones(
                    dates = relationshipDates,
                    customDays = customSpecialDays,
                )
            }
            LaunchedEffect(upcomingMilestones, reminderSettings, notificationsEnabled) {
                milestoneScheduler.scheduleNext(
                    milestones = upcomingMilestones,
                    enabled = reminderSettings.enabled && notificationsEnabled,
                    daysBefore = reminderSettings.daysBefore,
                )
            }
            val pulsesFlow = remember(activeCoupleId) {
                pulseRepository.observePulses(activeCoupleId)
            }
            val recentPulses by pulsesFlow.collectAsState(initial = emptyList())
            val notesFlow = remember(activeCoupleId) {
                noteRepository.observeNotes(activeCoupleId)
            }
            val secretNotes by notesFlow.collectAsState(initial = emptyList())
            val capsulesFlow = remember(activeCoupleId) {
                capsuleRepository.observeCapsules(activeCoupleId)
            }
            val timeCapsules by capsulesFlow.collectAsState(initial = emptyList())
            val timelineFlow = remember(activeCoupleId) {
                timelineRepository.observeTimeline(activeCoupleId)
            }
            val timelineMemories by timelineFlow.collectAsState(initial = emptyList())
            val timelineCacheKey = activeCoupleId.ifBlank { "local_preview" }
            var cachedTimelineState by remember(timelineCacheKey) { mutableStateOf(CachedTimelineState()) }
            LaunchedEffect(timelineCacheKey) {
                cachedTimelineState = timelineOfflineCache.loadMemories(timelineCacheKey)
            }
            LaunchedEffect(timelineCacheKey, timelineMemories) {
                if (timelineMemories.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    timelineOfflineCache.saveMemories(timelineCacheKey, timelineMemories, now)
                    cachedTimelineState = CachedTimelineState(
                        memories = timelineMemories,
                        cachedAtEpochMillis = now,
                    )
                }
            }
            val effectiveTimelineMemories = timelineMemories.ifEmpty { cachedTimelineState.memories }
            val isTimelineOfflineCached = cachedTimelineState.cachedAtEpochMillis != null &&
                effectiveTimelineMemories.isNotEmpty()
            val offlineCacheStatusLabel = cachedTimelineState.cachedAtEpochMillis?.let {
                "Çevrimdışı hazır"
            }
            LaunchedEffect(activeCoupleId, activeOwnerUid) {
                if (BuildConfig.DEBUG && (activeCoupleId.isBlank() || activeCoupleId.startsWith("cpl_debug_") || activeCoupleId.startsWith("cpl_pair_"))) {
                    noteRepository.seedDebugPreviewNoteIfEmpty()
                    capsuleRepository.seedDebugPreviewCapsuleIfEmpty()
                    timelineRepository.seedDebugPreviewMemoriesIfEmpty()
                    dailyQuestionRepository.seedDebugPreviewAnswersIfEmpty(myUid = activeOwnerUid)
                    wishRepository.seedDebugPreviewWishesIfEmpty()
                }
            }
            val wishesFlow = remember(activeCoupleId) {
                wishRepository.observeWishes(activeCoupleId)
            }
            val wishItems by wishesFlow.collectAsState(initial = emptyList())
            val partnerUid = CoupleDashboardMapper.resolvePartnerUid(observedCouple, activeOwnerUid)
            val isDebugPartnerPreview = BuildConfig.DEBUG && partnerUid == "partner_debug_demo"
            val todayPrompt = remember { DailyQuestionDocumentMapper.promptForDate() }
            val myDailyAnswersFlow = remember(activeCoupleId, activeOwnerUid) {
                dailyQuestionRepository.observeMyAnswers(activeCoupleId, activeOwnerUid)
            }
            val myDailyAnswers by myDailyAnswersFlow.collectAsState(initial = emptyList())
            val myTodayAnswer = myDailyAnswers.firstOrNull { it.questionId == todayPrompt.questionId }
            val effectiveDailyPartnerUid = partnerUid ?: if (BuildConfig.DEBUG) "partner_debug_demo" else null
            var partnerTodayAnswer by remember(activeCoupleId, todayPrompt.questionId, effectiveDailyPartnerUid) {
                mutableStateOf<DailyAnswer?>(null)
            }
            var partnerRefreshTick by remember(todayPrompt.questionId) { mutableStateOf(0) }
            LaunchedEffect(activeCoupleId, effectiveDailyPartnerUid, todayPrompt.questionId, myTodayAnswer?.id, partnerRefreshTick) {
                if (myTodayAnswer != null && effectiveDailyPartnerUid != null) {
                    val res = dailyQuestionRepository.fetchPartnerAnswerForQuestion(
                        coupleId = activeCoupleId,
                        partnerUid = effectiveDailyPartnerUid,
                        questionId = todayPrompt.questionId,
                        hasMyAnswer = true,
                    )
                    if (res is NecklaceResult.Success) {
                        partnerTodayAnswer = res.value
                    }
                } else {
                    partnerTodayAnswer = null
                }
            }
            val dailyQuestionState = remember(todayPrompt, myTodayAnswer, partnerTodayAnswer, myDailyAnswers) {
                DailyQuestionState(
                    prompt = todayPrompt,
                    myAnswer = myTodayAnswer,
                    partnerAnswer = partnerTodayAnswer,
                    streakDays = DailyQuestionDocumentMapper.computePersonalStreakDays(myDailyAnswers),
                    history = myDailyAnswers,
                )
            }
            val partnerObsFlow = remember(partnerUid) {
                userRepository.observeUserWithMoodMeta(partnerUid)
            }
            val remotePartnerObs by partnerObsFlow.collectAsState(initial = null)
            val partnerProfile = if (isDebugPartnerPreview) {
                UserProfile(
                    uid = "partner_debug_demo",
                    displayName = "Ece (Örnek)",
                    mood = Mood.MISSING_YOU,
                    coupleId = activeCoupleId,
                )
            } else {
                remotePartnerObs?.profile
            }
            val partnerMoodUpdatedAtMillis = if (isDebugPartnerPreview) {
                remember(isDebugPartnerPreview) { System.currentTimeMillis() - 5 * 60_000L }
            } else {
                remotePartnerObs?.moodUpdatedAtMillis
            }
            val myNecklacesFlow = remember(activeOwnerUid) {
                necklaceRepository.observeMyNecklaces(activeOwnerUid)
            }
            val observedNecklaces by myNecklacesFlow.collectAsState(initial = emptyList())
            val isShowingSampleNecklace = BuildConfig.DEBUG && observedNecklaces.isEmpty()
            val displayNecklaces = if (isShowingSampleNecklace) {
                listOf(
                    Necklace(
                        serialNo = "NP-2026-000123",
                        chipType = ChipType.NTAG213,
                        modelCode = "SILVER_HEART_V1",
                        pairGroupId = "PG-2026-DEMO",
                        ownerUid = activeOwnerUid,
                        status = NecklaceStatus.ACTIVE,
                        nickname = "İlk Hediyem",
                        lostModeEnabled = false,
                        scanCount = 12,
                    ),
                )
            } else {
                observedNecklaces
            }
            val profileMood = Mood.entries.firstOrNull { it.name == profileMoodName } ?: Mood.HAPPY
            val profileLocale = AppLocale.fromCode(profileLocaleCode)

            LaunchedEffect(pendingNotificationPulseType) {
                val rawPulse = pendingNotificationPulseType ?: return@LaunchedEffect
                PulseType.entries.firstOrNull { it.name == rawPulse }?.let { type ->
                    pulseHapticPlayer.play(type, enabled = hapticEnabled)
                }
                incomingNotificationPulseType.value = null
            }

            LaunchedEffect(signedInUser?.uid, hasRemoteProfileDoc, isBackendConnected) {
                val uid = signedInUser?.uid ?: return@LaunchedEffect
                if (!hasRemoteProfileDoc || !isBackendConnected) return@LaunchedEffect
                runCatching {
                    FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                        lifecycleScope.launch {
                            when (val res = userRepository.updateFcmToken(uid, token)) {
                                is NecklaceResult.Success -> {
                                    fcmStatusText = if (notificationsEnabled) {
                                        "FCM aktif · token senkronize"
                                    } else {
                                        "Token senkronize · bildirim izni kapalı"
                                    }
                                }
                                is NecklaceResult.Failure -> Unit
                            }
                        }
                    }
                }
            }

            LaunchedEffect(recentPulses.firstOrNull()?.id) {
                val newest = recentPulses.firstOrNull()
                if (!hasObservedInitialPulseSnapshot) {
                    hasObservedInitialPulseSnapshot = true
                    lastAutoPlayedPulseId = newest?.id
                } else if (
                    newest != null &&
                    newest.id != lastAutoPlayedPulseId &&
                    PulseDocumentMapper.isIncomingUnread(newest, activeOwnerUid)
                ) {
                    lastAutoPlayedPulseId = newest.id
                    pulseHapticPlayer.play(newest.type, enabled = hapticEnabled)
                }
            }

            LaunchedEffect(observedCouple?.coupleId, observedCouple?.sharedTheme) {
                observedCouple?.sharedTheme?.let { coupleTheme ->
                    activeTheme = coupleTheme
                    val currentAccent = selectedMaterialAccentName?.let {
                        NecklaceMaterialThemeResolver.fromStoredName(it, coupleTheme)
                    }
                    if (currentAccent != null && currentAccent.sharedTheme != coupleTheme) {
                        selectedMaterialAccentName = null
                    }
                }
            }

            LaunchedEffect(Unit) {
                hasCompletedOnboarding = sessionPreferences.hasCompletedOnboarding()
                restorePendingNfcPayloadIfNeeded()
                delay(SPLASH_MIN_DURATION_MS)
                isBootstrapping = false
            }

            LaunchedEffect(signedInUser?.uid) {
                val user = signedInUser
                if (user == null) {
                    needsInitialProfileSetup = false
                    hasRemoteProfileDoc = false
                    profileCoupleId = ""
                    profileErrorMessage = null
                    return@LaunchedEffect
                }
                if (profileDisplayName.isBlank()) {
                    profileDisplayName = user.displayName
                }
                if (profilePhotoUrl == null) {
                    profilePhotoUrl = user.photoUrl
                }
                when (val result = userRepository.loadUserProfile(user.uid)) {
                    is NecklaceResult.Success -> {
                        val remoteProfile = result.value
                        if (remoteProfile != null) {
                            hasRemoteProfileDoc = true
                            needsInitialProfileSetup = false
                            profileDisplayName = remoteProfile.displayName
                            profilePhotoUrl = remoteProfile.photoUrl
                            profileMoodName = remoteProfile.mood.name
                            profileCoupleId = remoteProfile.coupleId
                        } else {
                            hasRemoteProfileDoc = false
                            profileCoupleId = ""
                            needsInitialProfileSetup = userRepository.isRemoteAvailable
                        }
                    }
                    is NecklaceResult.Failure -> {
                        profileErrorMessage = result.error.message
                    }
                }
                when (val privateRes = userRepository.loadPrivateSettings(user.uid)) {
                    is NecklaceResult.Success -> {
                        privateRes.value?.let { settings ->
                            profileLocaleCode = settings.locale.code
                        }
                    }
                    is NecklaceResult.Failure -> Unit
                }
            }

            val entryState = AuthRoutingPolicy.resolveEntryState(
                isBootstrapping = isBootstrapping,
                signedInUser = signedInUser,
                isDebugPreviewActive = BuildConfig.DEBUG && isDebugPreviewActive,
            )

            val activeDisplayName = profileDisplayName.takeIf { it.isNotBlank() }
                ?: signedInUser?.displayName
                ?: "Önizleme Kullanıcısı"

            val saveUserProfile: (String, String?, Mood, AppLocale, () -> Unit) -> Unit =
                { name, photo, mood, locale, onSuccess ->
                    if (!isSavingProfile) {
                        isSavingProfile = true
                        profileErrorMessage = null
                        val targetUid = signedInUser?.uid ?: "debug-preview-user"
                        lifecycleScope.launch {
                            val result = userRepository.saveProfile(
                                uid = targetUid,
                                email = null,
                                displayName = name,
                                photoUrl = photo,
                                mood = mood,
                                locale = locale,
                                biometricLockEnabled = biometricLockEnabled,
                                isInitialCreate = signedInUser != null && !hasRemoteProfileDoc,
                            )
                            when (result) {
                                is NecklaceResult.Success -> {
                                    profileDisplayName = result.value.displayName
                                    profilePhotoUrl = result.value.photoUrl
                                    profileMoodName = result.value.mood.name
                                    profileLocaleCode = locale.code
                                    if (signedInUser != null) {
                                        hasRemoteProfileDoc = true
                                    }
                                    needsInitialProfileSetup = false
                                    onSuccess()
                                }
                                is NecklaceResult.Failure -> {
                                    profileErrorMessage = result.error.message
                                }
                            }
                            isSavingProfile = false
                        }
                    }
                }

            val requestBiometricUnlock: () -> Unit = {
                if (!isAuthenticatingBiometric) {
                    isAuthenticatingBiometric = true
                    biometricStatusMessage.value = null
                    BiometricLockHelper.authenticate(
                        activity = this@MainActivity,
                        onSuccess = {
                            isAuthenticatingBiometric = false
                            biometricStatusMessage.value = null
                            appUnlockedState.value = true
                        },
                        onError = { err ->
                            isAuthenticatingBiometric = false
                            biometricStatusMessage.value = err
                        },
                    )
                }
            }

            val handleToggleBiometricLock: (Boolean) -> Unit = { enable ->
                if (enable) {
                    val availability = BiometricLockHelper.checkAvailability(this@MainActivity)
                    if (availability != BiometricAvailability.READY) {
                        Toast.makeText(
                            this@MainActivity,
                            BiometricLockHelper.unavailableMessageTr(availability),
                            Toast.LENGTH_LONG,
                        ).show()
                    } else if (!isAuthenticatingBiometric) {
                        isAuthenticatingBiometric = true
                        BiometricLockHelper.authenticate(
                            activity = this@MainActivity,
                            title = "Biyometrik Kilidi Etkinleştir",
                            subtitle = "Kilidi açmak için kimliğini doğrula",
                            onSuccess = {
                                isAuthenticatingBiometric = false
                                biometricLockEnabled = true
                                appUnlockedState.value = true
                                biometricStatusMessage.value = null
                                securityPrivacyPreferences.setBiometricLockEnabled(true)
                                lifecycleScope.launch {
                                    userRepository.updateBiometricLock(activeOwnerUid, true)
                                }
                                Toast.makeText(
                                    this@MainActivity,
                                    "Biyometrik uygulama kilidi açıldı.",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            onError = { err ->
                                isAuthenticatingBiometric = false
                                Toast.makeText(this@MainActivity, err, Toast.LENGTH_LONG).show()
                            },
                        )
                    }
                } else {
                    biometricLockEnabled = false
                    appUnlockedState.value = true
                    biometricStatusMessage.value = null
                    securityPrivacyPreferences.setBiometricLockEnabled(false)
                    lifecycleScope.launch {
                        userRepository.updateBiometricLock(activeOwnerUid, false)
                    }
                    Toast.makeText(
                        this@MainActivity,
                        "Biyometrik uygulama kilidi kapatıldı.",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }

            val activeMaterialAccent = NecklaceMaterialThemeResolver.fromStoredName(
                rawName = selectedMaterialAccentName,
                fallbackTheme = activeTheme,
            )
            val detectedNecklaceMaterial = remember(displayNecklaces) {
                displayNecklaces.firstNotNullOfOrNull { necklace ->
                    NecklaceMaterialThemeResolver.detectMaterialFromModelCode(necklace.modelCode)
                }
            }

            NeckplaceTheme(
                sharedTheme = activeTheme,
                materialAccent = activeMaterialAccent,
            ) {
                Crossfade(
                    targetState = entryState,
                    animationSpec = tween(durationMillis = 320),
                    label = "appEntryCrossfade",
                ) { state ->
                    when (state) {
                        AppEntryState.SPLASH -> NeckplaceSplashScreen()
                        AppEntryState.ONBOARDING_AUTH -> OnboardingAuthScreen(
                            initialPage = AuthRoutingPolicy.initialOnboardingPage(hasCompletedOnboarding),
                            hasPendingNfc = pendingEvent != null,
                            isBackendConnected = isBackendConnected,
                            isSigningIn = isSigningIn,
                            authErrorMessage = authErrorMessage,
                            showDebugPreviewOption = BuildConfig.DEBUG,
                            onGoogleSignIn = {
                                if (!isSigningIn) {
                                    isSigningIn = true
                                    authErrorMessage = null
                                    lifecycleScope.launch {
                                        when (val tokenResult = GoogleSignInHelper.requestGoogleIdToken(this@MainActivity)) {
                                            is NecklaceResult.Success -> {
                                                when (val authResult = authRepository.signInWithGoogle(tokenResult.value)) {
                                                    is NecklaceResult.Success -> {
                                                        authErrorMessage = null
                                                    }
                                                    is NecklaceResult.Failure -> {
                                                        authErrorMessage = authResult.error.message
                                                    }
                                                }
                                            }
                                            is NecklaceResult.Failure -> {
                                                authErrorMessage = tokenResult.error.message
                                            }
                                        }
                                        isSigningIn = false
                                    }
                                }
                            },
                            onDebugPreviewSignIn = {
                                if (BuildConfig.DEBUG) {
                                    authErrorMessage = null
                                    if (profileDisplayName.isBlank()) {
                                        profileDisplayName = "Önizleme Kullanıcısı"
                                    }
                                    isDebugPreviewActive = true
                                }
                            },
                            onOnboardingCompleted = {
                                if (!hasCompletedOnboarding) {
                                    hasCompletedOnboarding = true
                                    lifecycleScope.launch {
                                        sessionPreferences.setOnboardingCompleted(true)
                                    }
                                }
                            },
                        )
                        AppEntryState.AUTHENTICATED -> {
                            if (signedInUser != null && needsInitialProfileSetup) {
                                ProfileSetupScreen(
                                    initialDisplayName = activeDisplayName,
                                    initialPhotoUrl = profilePhotoUrl,
                                    initialMood = profileMood,
                                    initialLocale = profileLocale,
                                    isEditingExisting = false,
                                    isSaving = isSavingProfile,
                                    errorMessage = profileErrorMessage,
                                    onSave = { name, photo, mood, locale ->
                                        saveUserProfile(name, photo, mood, locale) { }
                                    },
                                )
                            } else if (biometricLockEnabled && !isAppUnlocked) {
                                LaunchedEffect(biometricLockEnabled, isAppUnlocked) {
                                    requestBiometricUnlock()
                                }
                                BiometricLockOverlay(
                                    statusMessage = lockStatusMsg,
                                    onUnlockClick = requestBiometricUnlock,
                                    onSignOutClick = {
                                        isDebugPreviewActive = false
                                        biometricLockEnabled = false
                                        appUnlockedState.value = true
                                        biometricStatusMessage.value = null
                                        securityPrivacyPreferences.clearAll()
                                        coupleWidgetPreferences.clearAll()
                                        milestoneScheduler.cancel()
                                        milestoneReminderPreferences.clearAll()
                                        songAndLocationPreferences.clearAll()
                                        coupleRepository.recordLocalCouple(null)
                                        pulseRepository.clearLocalPulses()
                                        noteRepository.clearLocalNotes()
                                        capsuleRepository.clearLocalCapsules()
                                        timelineRepository.clearLocalItems()
                                        dailyQuestionRepository.clearLocalAnswers()
                                        wishRepository.clearLocalWishes()
                                        partnerTodayAnswer = null
                                        customSpecialDays = emptyList()
                                        pinnedSongOfDay = null
                                        locationPinsMap = emptyMap()
                                        lastExportAtMillis = 0L
                                        reminderSettings = ReminderSettings()
                                        lifecycleScope.launch {
                                            OfflineSyncScheduler.cancel(this@MainActivity)
                                            offlineSyncQueueStore.clearAll()
                                            NeckplaceWidgetUpdater.refreshAll(this@MainActivity)
                                            timelineOfflineCache.clearMemories()
                                            authRepository.signOut()
                                            GoogleSignInHelper.clearCredentialState(this@MainActivity)
                                        }
                                    },
                                )
                            } else {
                                NeckplaceAppShell(
                                    entryState = state,
                                    activeTheme = activeTheme,
                                    onSelectTheme = { theme ->
                                        activeTheme = theme
                                        selectedMaterialAccentName = null
                                        pulseHapticPlayer.playThemeShift(enabled = hapticEnabled)
                                    },
                                    selectedMaterialAccent = activeMaterialAccent,
                                    onSelectMaterialAccent = { accent ->
                                        activeTheme = accent.sharedTheme
                                        selectedMaterialAccentName = accent.name
                                        pulseHapticPlayer.playThemeShift(enabled = hapticEnabled)
                                    },
                                    detectedNecklaceMaterial = detectedNecklaceMaterial,
                                    pendingNfcEvent = pendingEvent,
                                    onConsumePendingNfc = {
                                        incomingNfcEvent.value = null
                                        lifecycleScope.launch {
                                            sessionPreferences.setPendingNfcPayload(null)
                                        }
                                    },
                                    backendStatusText = backendStatusText,
                                    isBackendConnected = isBackendConnected,
                                    accountDisplayName = activeDisplayName,
                                    accountStatusLabel = buildString {
                                        append(if (signedInUser != null) "Google hesabı" else "Debug önizleme")
                                        append(" · ")
                                        append(profileLocale.code.uppercase())
                                        append(" · ")
                                        append(profileMood.displayLabelTr())
                                    },
                                    profilePhotoUrl = profilePhotoUrl,
                                    profileMood = profileMood,
                                    profileLocale = profileLocale,
                                    isSavingProfile = isSavingProfile,
                                    profileErrorMessage = profileErrorMessage,
                                    onSaveProfile = saveUserProfile,
                                    onSignOut = {
                                        isDebugPreviewActive = false
                                        authErrorMessage = null
                                        profileErrorMessage = null
                                        profileCoupleId = ""
                                        hasObservedInitialPulseSnapshot = false
                                        lastAutoPlayedPulseId = null
                                        biometricLockEnabled = false
                                        appUnlockedState.value = true
                                        biometricStatusMessage.value = null
                                        coupleRepository.recordLocalCouple(null)
                                        pulseRepository.clearLocalPulses()
                                        noteRepository.clearLocalNotes()
                                        capsuleRepository.clearLocalCapsules()
                                        timelineRepository.clearLocalItems()
                                        dailyQuestionRepository.clearLocalAnswers()
                                        wishRepository.clearLocalWishes()
                                        partnerTodayAnswer = null
                                        milestoneScheduler.cancel()
                                        milestoneReminderPreferences.clearAll()
                                        songAndLocationPreferences.clearAll()
                                        coupleWidgetPreferences.clearAll()
                                        securityPrivacyPreferences.clearAll()
                                        customSpecialDays = emptyList()
                                        pinnedSongOfDay = null
                                        locationPinsMap = emptyMap()
                                        lastExportAtMillis = 0L
                                        reminderSettings = ReminderSettings()
                                        lifecycleScope.launch {
                                            OfflineSyncScheduler.cancel(this@MainActivity)
                                            offlineSyncQueueStore.clearAll()
                                            NeckplaceWidgetUpdater.refreshAll(this@MainActivity)
                                            timelineOfflineCache.clearMemories()
                                            authRepository.signOut()
                                            GoogleSignInHelper.clearCredentialState(this@MainActivity)
                                        }
                                    },
                                    cloudRunVerifier = cloudRunVerifier,
                                    myNecklaces = displayNecklaces,
                                    isSampleNecklacePreview = isShowingSampleNecklace,
                                    necklaceErrorMessage = necklaceErrorMessage,
                                    onUpdateNecklacePreferences = { serial, nickname, lostEnabled, lostMsg ->
                                        necklaceErrorMessage = null
                                        lifecycleScope.launch {
                                            if (isShowingSampleNecklace) {
                                                val sample = displayNecklaces.firstOrNull { it.serialNo == serial }
                                                if (sample != null) {
                                                    necklaceRepository.recordClaimedLocalNecklace(
                                                        sample.copy(
                                                            nickname = nickname,
                                                            lostModeEnabled = lostEnabled,
                                                            lostMessage = lostMsg,
                                                        ),
                                                    )
                                                }
                                            } else {
                                                val res = necklaceRepository.updateNecklacePreferences(
                                                    serialNo = serial,
                                                    nickname = nickname,
                                                    lostModeEnabled = lostEnabled,
                                                    lostMessage = lostMsg,
                                                )
                                                if (res is NecklaceResult.Failure) {
                                                    necklaceErrorMessage = res.error.message
                                                }
                                            }
                                        }
                                    },
                                    onNecklaceClaimed = { claimed ->
                                        necklaceRepository.recordClaimedLocalNecklace(
                                            claimed.copy(ownerUid = activeOwnerUid),
                                        )
                                    },
                                    pairingService = activePairingService,
                                    pendingPairCode = pendingPairCode,
                                    onConsumePairCode = { incomingPairCode.value = null },
                                    activeCouple = observedCouple,
                                    partnerProfile = partnerProfile,
                                    partnerMoodUpdatedAtMillis = partnerMoodUpdatedAtMillis,
                                    isDebugPartnerPreview = isDebugPartnerPreview,
                                    relationshipDates = relationshipDates,
                                    onQuickMoodSelect = { selectedMood ->
                                        profileMoodName = selectedMood.name
                                        pulseHapticPlayer.play(PulseType.THINKING, enabled = hapticEnabled)
                                        lifecycleScope.launch {
                                            val res = userRepository.updateMood(activeOwnerUid, selectedMood)
                                            if (res is NecklaceResult.Failure) {
                                                if (OfflineSyncPolicy.isRetryableErrorMessage(res.error.message)) {
                                                    offlineSyncQueueStore.enqueue(
                                                        PendingSyncAction(
                                                            id = "mood_${UUID.randomUUID().toString().take(8)}",
                                                            kind = PendingSyncKind.MOOD,
                                                            coupleId = observedCouple?.coupleId.orEmpty(),
                                                            ownerUid = activeOwnerUid,
                                                            payloadPrimary = selectedMood.name,
                                                        ),
                                                    )
                                                    OfflineSyncScheduler.enqueueConnectedSync(this@MainActivity)
                                                    Toast.makeText(
                                                        this@MainActivity,
                                                        "Çevrimdışı kuyruğa alındı · bağlantı gelince gönderilecek.",
                                                        Toast.LENGTH_LONG,
                                                    ).show()
                                                } else {
                                                    Toast.makeText(this@MainActivity, res.error.message, Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        }
                                    },
                                    currentUid = activeOwnerUid,
                                    hapticEnabled = hapticEnabled,
                                    onHapticEnabledChange = { hapticEnabled = it },
                                    selectedPulseType = selectedPulseType,
                                    onSelectPulseType = { selectedPulseTypeName = it.name },
                                    recentPulses = recentPulses,
                                    onSendPulse = {
                                        pulseHapticPlayer.play(selectedPulseType, enabled = hapticEnabled)
                                        lifecycleScope.launch {
                                            val res = pulseRepository.sendPulse(
                                                coupleId = observedCouple?.coupleId,
                                                senderUid = activeOwnerUid,
                                                type = selectedPulseType,
                                            )
                                            if (res is NecklaceResult.Failure) {
                                                if (OfflineSyncPolicy.isRetryableErrorMessage(res.error.message)) {
                                                    offlineSyncQueueStore.enqueue(
                                                        PendingSyncAction(
                                                            id = "pulse_${UUID.randomUUID().toString().take(8)}",
                                                            kind = PendingSyncKind.PULSE,
                                                            coupleId = observedCouple?.coupleId.orEmpty(),
                                                            ownerUid = activeOwnerUid,
                                                            payloadPrimary = selectedPulseType.name,
                                                        ),
                                                    )
                                                    OfflineSyncScheduler.enqueueConnectedSync(this@MainActivity)
                                                    Toast.makeText(
                                                        this@MainActivity,
                                                        "Dokunuş çevrimdışı kuyruğa alındı · internet gelince gönderilecek.",
                                                        Toast.LENGTH_LONG,
                                                    ).show()
                                                } else {
                                                    Toast.makeText(this@MainActivity, res.error.message, Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        }
                                    },
                                    onPulseEventClick = { event ->
                                        pulseHapticPlayer.play(event.type, enabled = hapticEnabled)
                                        if (PulseDocumentMapper.isIncomingUnread(event, activeOwnerUid)) {
                                            lifecycleScope.launch {
                                                pulseRepository.markPulseRead(observedCouple?.coupleId, event.id)
                                            }
                                        }
                                    },
                                    secretNotes = secretNotes,
                                    onCreateSecretNote = { title, body, mediaType, mediaUrl, requireNfc ->
                                        val res = noteRepository.createMediaNote(
                                            coupleId = observedCouple?.coupleId,
                                            authorUid = activeOwnerUid,
                                            title = title,
                                            body = body,
                                            mediaType = mediaType,
                                            mediaUrl = mediaUrl,
                                            requireNfcReveal = requireNfc,
                                        )
                                        if (res is NecklaceResult.Failure &&
                                            OfflineSyncPolicy.isRetryableErrorMessage(res.error.message)
                                        ) {
                                            val encodedNote = MemoryInteractionPolicy.encodeStringList(
                                                listOf(
                                                    title.orEmpty(),
                                                    body,
                                                    mediaType.name,
                                                    mediaUrl.orEmpty(),
                                                ),
                                            )
                                            offlineSyncQueueStore.enqueue(
                                                PendingSyncAction(
                                                    id = "note_${UUID.randomUUID().toString().take(8)}",
                                                    kind = PendingSyncKind.SECRET_NOTE,
                                                    coupleId = observedCouple?.coupleId.orEmpty(),
                                                    ownerUid = activeOwnerUid,
                                                    payloadPrimary = encodedNote,
                                                    flag = requireNfc,
                                                ),
                                            )
                                            OfflineSyncScheduler.enqueueConnectedSync(this@MainActivity)
                                            NecklaceResult.Failure(
                                                NecklaceError.NetworkUnavailable(
                                                    "Bağlantı yok; not taslağın kuyruğa alındı ve internet gelince otomatik gönderilecek.",
                                                ),
                                            )
                                        } else {
                                            res
                                        }
                                    },
                                    onLoadNotePayload = { note ->
                                        noteRepository.loadNotePayload(observedCouple?.coupleId, note)
                                    },
                                    onMarkNoteOpened = { note ->
                                        pulseHapticPlayer.play(PulseType.HUG, enabled = hapticEnabled)
                                        noteRepository.markNoteOpened(observedCouple?.coupleId, note.id)
                                    },
                                    onNecklaceScannedForReveal = {
                                        if (BuildConfig.DEBUG) {
                                            noteRepository.unlockLocalPreviewNotes()
                                            Toast.makeText(
                                                this@MainActivity,
                                                "NFC doğrulandı! Kilitli gizli not mührü açıldı.",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    },
                                    timeCapsules = timeCapsules,
                                    onCreateTimeCapsule = { title, body, mediaUrl, unlockType, unlockAtMillis, unlockScanTarget, currentScans ->
                                        capsuleRepository.createCapsule(
                                            coupleId = observedCouple?.coupleId,
                                            creatorUid = activeOwnerUid,
                                            title = title,
                                            body = body,
                                            mediaUrl = mediaUrl,
                                            unlockType = unlockType,
                                            unlockAtEpochMillis = unlockAtMillis,
                                            unlockScanTarget = unlockScanTarget,
                                            currentTotalScans = currentScans,
                                        )
                                    },
                                    onLoadCapsulePayload = { capsule ->
                                        capsuleRepository.loadCapsulePayload(observedCouple?.coupleId, capsule)
                                    },
                                    timelineMemories = effectiveTimelineMemories,
                                    isTimelineOfflineCached = isTimelineOfflineCached,
                                    offlineCacheStatusLabel = offlineCacheStatusLabel,
                                    onLoadMemoryReactions = { memoryId ->
                                        timelineOfflineCache.getReactions(memoryId)
                                    },
                                    onToggleMemoryReaction = { memoryId, reaction ->
                                        timelineOfflineCache.toggleReaction(memoryId, reaction)
                                    },
                                    onLoadMemoryComments = { memoryId ->
                                        timelineOfflineCache.getComments(memoryId)
                                    },
                                    onAddMemoryComment = { memoryId, text ->
                                        timelineOfflineCache.addComment(
                                            memoryId = memoryId,
                                            authorUid = activeOwnerUid,
                                            authorName = activeDisplayName,
                                            text = text,
                                        )
                                    },
                                    onDeleteMemoryComment = { memoryId, commentId ->
                                        timelineOfflineCache.deleteComment(memoryId, commentId)
                                    },
                                    onCreateTimelineMemory = { title, description, mediaUrls, songUrl, tags, memoryDateMillis ->
                                        timelineRepository.createMemory(
                                            coupleId = observedCouple?.coupleId,
                                            authorUid = activeOwnerUid,
                                            title = title,
                                            description = description,
                                            mediaUrls = mediaUrls,
                                            songUrl = songUrl,
                                            tags = tags,
                                            memoryDateEpochMillis = memoryDateMillis,
                                        )
                                    },
                                    onDeleteTimelineMemory = { memory ->
                                        lifecycleScope.launch {
                                            val res = timelineRepository.deleteMemory(observedCouple?.coupleId, memory.id)
                                            if (res is NecklaceResult.Failure) {
                                                Toast.makeText(this@MainActivity, res.error.message, Toast.LENGTH_LONG).show()
                                            } else {
                                                val remaining = effectiveTimelineMemories.filterNot { it.id == memory.id }
                                                cachedTimelineState = if (remaining.isEmpty()) {
                                                    timelineOfflineCache.clearMemories(timelineCacheKey)
                                                    CachedTimelineState()
                                                } else {
                                                    val now = System.currentTimeMillis()
                                                    timelineOfflineCache.saveMemories(timelineCacheKey, remaining, now)
                                                    CachedTimelineState(remaining, now)
                                                }
                                            }
                                        }
                                    },
                                    upcomingMilestones = upcomingMilestones,
                                    customSpecialDays = customSpecialDays,
                                    reminderSettings = reminderSettings,
                                    onToggleReminders = { enabled ->
                                        val updated = reminderSettings.copy(enabled = enabled)
                                        reminderSettings = updated
                                        milestoneReminderPreferences.saveSettings(updated)
                                    },
                                    onSelectReminderDaysBefore = { days ->
                                        val updated = reminderSettings.copy(daysBefore = days)
                                        reminderSettings = updated
                                        milestoneReminderPreferences.saveSettings(updated)
                                    },
                                    onAddCustomSpecialDay = { title, day, month ->
                                        val created = CustomSpecialDay(
                                            id = "day_${UUID.randomUUID().toString().take(8)}",
                                            title = title,
                                            month = month,
                                            dayOfMonth = day,
                                        )
                                        val updated = customSpecialDays + created
                                        customSpecialDays = updated
                                        milestoneReminderPreferences.saveSpecialDays(
                                            updated.map {
                                                StoredSpecialDay(it.id, it.title, it.month, it.dayOfMonth)
                                            },
                                        )
                                    },
                                    onDeleteCustomSpecialDay = { id ->
                                        val updated = customSpecialDays.filterNot { it.id == id }
                                        customSpecialDays = updated
                                        milestoneReminderPreferences.saveSpecialDays(
                                            updated.map {
                                                StoredSpecialDay(it.id, it.title, it.month, it.dayOfMonth)
                                            },
                                        )
                                    },
                                    onPreviewMilestoneReminder = {
                                        val next = upcomingMilestones.firstOrNull()
                                        val title = next?.let { "Yaklaşan Özel Gün: ${it.title}" }
                                            ?: "Neckplace Özel Gün Hatırlatması"
                                        val body = next?.let {
                                            "${it.dateLabelTr} · ${MilestonesCalculator.formatRemainingLabelTr(it.daysRemaining)}"
                                        } ?: "Özel günlerini eklediğinde sabah 09:00'da hatırlatacağım."
                                        if (notificationManager.hasNotificationPermission()) {
                                            notificationManager.showNotification(
                                                IncomingNotificationPayload(
                                                    category = NotificationCategory.REMINDERS,
                                                    title = title,
                                                    body = body,
                                                    targetRoute = NotificationCategory.REMINDERS.defaultRoute,
                                                ),
                                            )
                                            Toast.makeText(
                                                this@MainActivity,
                                                "Örnek hatırlatma bildirimi gönderildi.",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        } else {
                                            Toast.makeText(
                                                this@MainActivity,
                                                "Bildirim önizlemek için Ayarlar'dan bildirim izni ver.",
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        }
                                    },
                                    onCouplePaired = { couple ->
                                        coupleRepository.recordLocalCouple(couple)
                                        activeTheme = couple.sharedTheme
                                    },
                                    dailyQuestionState = dailyQuestionState,
                                    onSubmitDailyAnswer = { questionId, answer ->
                                        val res = dailyQuestionRepository.submitAnswer(
                                            coupleId = observedCouple?.coupleId,
                                            authorUid = activeOwnerUid,
                                            questionId = questionId,
                                            answer = answer,
                                        )
                                        if (res is NecklaceResult.Success) {
                                            partnerRefreshTick++
                                        }
                                        res
                                    },
                                    onRefreshDailyPartnerAnswer = {
                                        partnerRefreshTick++
                                    },
                                    wishItems = wishItems,
                                    onCreateWish = { title, notes, category ->
                                        val res = wishRepository.createWish(
                                            coupleId = observedCouple?.coupleId,
                                            addedByUid = activeOwnerUid,
                                            title = title,
                                            notes = notes,
                                            category = category,
                                        )
                                        if (res is NecklaceResult.Failure &&
                                            OfflineSyncPolicy.isRetryableErrorMessage(res.error.message)
                                        ) {
                                            offlineSyncQueueStore.enqueue(
                                                PendingSyncAction(
                                                    id = "wish_${UUID.randomUUID().toString().take(8)}",
                                                    kind = PendingSyncKind.WISH,
                                                    coupleId = observedCouple?.coupleId.orEmpty(),
                                                    ownerUid = activeOwnerUid,
                                                    payloadPrimary = title,
                                                    payloadSecondary = notes.orEmpty(),
                                                    payloadTertiary = category.name,
                                                ),
                                            )
                                            OfflineSyncScheduler.enqueueConnectedSync(this@MainActivity)
                                            NecklaceResult.Failure(
                                                NecklaceError.NetworkUnavailable(
                                                    "Bağlantı yok; hayal taslağın kuyruğa alındı ve internet gelince otomatik gönderilecek.",
                                                ),
                                            )
                                        } else {
                                            res
                                        }
                                    },
                                    onToggleWishCompleted = { wish, completed ->
                                        lifecycleScope.launch {
                                            val res = wishRepository.toggleWishCompleted(
                                                coupleId = observedCouple?.coupleId,
                                                wishId = wish.id,
                                                completed = completed,
                                            )
                                            if (res is NecklaceResult.Failure) {
                                                Toast.makeText(this@MainActivity, res.error.message, Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    onDeleteWish = { wish ->
                                        lifecycleScope.launch {
                                            val res = wishRepository.deleteWish(observedCouple?.coupleId, wish.id)
                                            if (res is NecklaceResult.Failure) {
                                                Toast.makeText(this@MainActivity, res.error.message, Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    activeSongOfDay = SongAndLocationPolicy.resolveActiveSongOfDay(
                                        pinnedSong = pinnedSongOfDay,
                                        memories = effectiveTimelineMemories,
                                        currentUid = activeOwnerUid,
                                        partnerDisplayName = partnerProfile?.displayName,
                                    ),
                                    onSaveSongOfDay = { url, title, artist ->
                                        val now = System.currentTimeMillis()
                                        val saved = SongOfDay(
                                            url = url,
                                            title = title,
                                            artist = artist,
                                            provider = SongAndLocationPolicy.detectMusicProvider(url),
                                            addedByName = activeDisplayName,
                                            updatedAtEpochMillis = now,
                                        )
                                        pinnedSongOfDay = saved
                                        songAndLocationPreferences.saveSongOfDay(
                                            StoredSongOfDay(
                                                url = saved.url,
                                                title = saved.title,
                                                artist = saved.artist,
                                                addedByName = saved.addedByName,
                                                updatedAtEpochMillis = saved.updatedAtEpochMillis,
                                            ),
                                        )
                                    },
                                    onClearSongOfDay = {
                                        pinnedSongOfDay = null
                                        songAndLocationPreferences.saveSongOfDay(null)
                                    },
                                    locationPinsMap = locationPinsMap,
                                    onSaveLocationPin = { memoryId, pin ->
                                        val updated = locationPinsMap + (memoryId to pin)
                                        locationPinsMap = updated
                                        songAndLocationPreferences.saveLocationPins(
                                            updated.mapValues { (_, p) ->
                                                StoredLocationPin(p.label, p.latitude, p.longitude)
                                            },
                                        )
                                    },
                                    onRemoveLocationPin = { memoryId ->
                                        val updated = locationPinsMap - memoryId
                                        locationPinsMap = updated
                                        songAndLocationPreferences.saveLocationPins(
                                            updated.mapValues { (_, p) ->
                                                StoredLocationPin(p.label, p.latitude, p.longitude)
                                            },
                                        )
                                    },
                                    onCoupleArchived = {
                                        profileCoupleId = ""
                                        hasObservedInitialPulseSnapshot = false
                                        lastAutoPlayedPulseId = null
                                        coupleRepository.recordLocalCouple(null)
                                        pulseRepository.clearLocalPulses()
                                        noteRepository.clearLocalNotes()
                                        capsuleRepository.clearLocalCapsules()
                                        timelineRepository.clearLocalItems()
                                        dailyQuestionRepository.clearLocalAnswers()
                                        wishRepository.clearLocalWishes()
                                        songAndLocationPreferences.clearAll()
                                        coupleWidgetPreferences.clearAll()
                                        pinnedSongOfDay = null
                                        locationPinsMap = emptyMap()
                                        partnerTodayAnswer = null
                                        cachedTimelineState = CachedTimelineState()
                                        milestoneScheduler.cancel()
                                        lifecycleScope.launch {
                                            OfflineSyncScheduler.cancel(this@MainActivity)
                                            offlineSyncQueueStore.clearAll()
                                            NeckplaceWidgetUpdater.refreshAll(this@MainActivity)
                                            timelineOfflineCache.clearMemories()
                                        }
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Çift bağı arşivlendi. Kolyen yeni eşleşmeye hazır.",
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    },
                                    onPairRitualCompleted = { couple, theme, dates ->
                                        coupleRepository.recordLocalCouple(couple.copy(sharedTheme = theme))
                                        activeTheme = theme
                                        lifecycleScope.launch {
                                            val res = coupleRepository.updateCouplePreferences(
                                                coupleId = couple.coupleId,
                                                sharedTheme = theme,
                                                anniversaryDateEpochMillis = dates.anniversaryDateEpochMillis,
                                                firstMetDateEpochMillis = dates.firstMetDateEpochMillis,
                                            )
                                            if (res is NecklaceResult.Failure) {
                                                Toast.makeText(this@MainActivity, res.error.message, Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    onSaveRelationshipDates = { theme, dates ->
                                        activeTheme = theme
                                        lifecycleScope.launch {
                                            val res = coupleRepository.updateCouplePreferences(
                                                coupleId = observedCouple?.coupleId,
                                                sharedTheme = theme,
                                                anniversaryDateEpochMillis = dates.anniversaryDateEpochMillis,
                                                firstMetDateEpochMillis = dates.firstMetDateEpochMillis,
                                            )
                                            if (res is NecklaceResult.Failure) {
                                                Toast.makeText(this@MainActivity, res.error.message, Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    notificationsEnabled = notificationsEnabled,
                                    notificationStatusText = fcmStatusText,
                                    onRequestNotificationPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            notificationsEnabled = notificationManager.hasNotificationPermission()
                                        }
                                    },
                                    pendingNotificationRoute = pendingNotificationRoute,
                                    onConsumeNotificationRoute = { incomingNotificationRoute.value = null },
                                    onSyncWidgetSnapshot = { snapshot ->
                                        coupleWidgetPreferences.saveSnapshot(snapshot)
                                        lifecycleScope.launch {
                                            NeckplaceWidgetUpdater.refreshAll(this@MainActivity)
                                        }
                                    },
                                    onPinHomeWidget = {
                                        val pinned = NeckplaceWidgetUpdater.requestPinWidget(this@MainActivity)
                                        val message = if (pinned) {
                                            "Widget ekleme penceresi açıldı."
                                        } else {
                                            "Ana ekrana basılı tutup Widget'lar menüsünden 'Neckplace Biz' seçebilirsin."
                                        }
                                        Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                                    },
                                    biometricLockEnabled = biometricLockEnabled,
                                    onToggleBiometricLock = handleToggleBiometricLock,
                                    lastExportAtMillis = lastExportAtMillis,
                                    onExportCompleted = {
                                        val now = System.currentTimeMillis()
                                        lastExportAtMillis = now
                                        securityPrivacyPreferences.setLastExportAtMillis(now)
                                    },
                                    onClearLocalCache = {
                                        songAndLocationPreferences.clearAll()
                                        coupleWidgetPreferences.clearAll()
                                        pinnedSongOfDay = null
                                        locationPinsMap = emptyMap()
                                        cachedTimelineState = CachedTimelineState()
                                        lifecycleScope.launch {
                                            timelineOfflineCache.clearMemories()
                                            NeckplaceWidgetUpdater.refreshAll(this@MainActivity)
                                        }
                                    },
                                    onDeleteAccount = {
                                        val isPairedNow = observedCouple != null
                                        val targetUid = signedInUser?.uid ?: "debug-preview-user"
                                        if (signedInUser == null) {
                                            if (isPairedNow) {
                                                NecklaceResult.Failure(
                                                    com.neckplace.core.model.NecklaceError.InvalidRequest(
                                                        "Hesabını silmeden önce çift bağını arşivlemelisin.",
                                                    ),
                                                )
                                            } else {
                                                NecklaceResult.Success(Unit)
                                            }
                                        } else {
                                            when (val docRes = userRepository.deleteUserDocuments(targetUid, isPairedNow)) {
                                                is NecklaceResult.Failure -> docRes
                                                is NecklaceResult.Success -> authRepository.deleteAccount(releaseNecklaces = true)
                                            }
                                        }
                                    },
                                    onAccountDeleted = {
                                        isDebugPreviewActive = false
                                        authErrorMessage = null
                                        profileErrorMessage = null
                                        profileCoupleId = ""
                                        hasRemoteProfileDoc = false
                                        needsInitialProfileSetup = false
                                        hasObservedInitialPulseSnapshot = false
                                        lastAutoPlayedPulseId = null
                                        biometricLockEnabled = false
                                        appUnlockedState.value = true
                                        biometricStatusMessage.value = null
                                        coupleRepository.recordLocalCouple(null)
                                        pulseRepository.clearLocalPulses()
                                        noteRepository.clearLocalNotes()
                                        capsuleRepository.clearLocalCapsules()
                                        timelineRepository.clearLocalItems()
                                        dailyQuestionRepository.clearLocalAnswers()
                                        wishRepository.clearLocalWishes()
                                        partnerTodayAnswer = null
                                        milestoneScheduler.cancel()
                                        milestoneReminderPreferences.clearAll()
                                        songAndLocationPreferences.clearAll()
                                        coupleWidgetPreferences.clearAll()
                                        securityPrivacyPreferences.clearAll()
                                        customSpecialDays = emptyList()
                                        pinnedSongOfDay = null
                                        locationPinsMap = emptyMap()
                                        lastExportAtMillis = 0L
                                        cachedTimelineState = CachedTimelineState()
                                        reminderSettings = ReminderSettings()
                                        lifecycleScope.launch {
                                            OfflineSyncScheduler.cancel(this@MainActivity)
                                            offlineSyncQueueStore.clearAll()
                                            sessionPreferences.setPendingNfcPayload(null)
                                            timelineOfflineCache.clearMemories()
                                            NeckplaceWidgetUpdater.refreshAll(this@MainActivity)
                                            authRepository.signOut()
                                            GoogleSignInHelper.clearCredentialState(this@MainActivity)
                                        }
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Hesabın ve yerel verilerin temizlendi.",
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    },
                                    pendingSyncCount = pendingSyncCount,
                                    onSyncNow = {
                                        OfflineSyncScheduler.enqueueConnectedSync(this@MainActivity)
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Bekleyen taslaklar için senkronizasyon başlatıldı.",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        PairingCodePolicy.extractCodeFromUri(intent.dataString)?.let { code ->
            incomingPairCode.value = code
            return
        }
        intent.getStringExtra(NotificationContract.EXTRA_ROUTE)?.let { rawRoute ->
            val safeRoute = NotificationContract.resolveAllowedRoute(rawRoute, NeckplaceRoutes.HOME)
            incomingNotificationRoute.value = safeRoute
            intent.getStringExtra(NotificationContract.EXTRA_PULSE_TYPE)?.let { rawPulse ->
                incomingNotificationPulseType.value = rawPulse
            }
            return
        }
        val event = NdefMessageParser.parseLaunchUri(intent.dataString)
            ?: parseNdefExtra(intent)
            ?: return

        incomingNfcEvent.value = event
        if (event is NfcReadEvent.Success) {
            lifecycleScope.launch {
                sessionPreferences.setPendingNfcPayload(event.payload.rawUrl)
            }
        }
    }

    private suspend fun restorePendingNfcPayloadIfNeeded() {
        if (incomingNfcEvent.value != null) return
        val saved = sessionPreferences.getPendingNfcPayload() ?: return
        val restored = NdefMessageParser.parseLaunchUri(saved)
        if (restored != null) {
            incomingNfcEvent.value = restored
        } else {
            sessionPreferences.setPendingNfcPayload(null)
        }
    }

    @Suppress("DEPRECATION")
    private fun parseNdefExtra(intent: Intent): NfcReadEvent? {
        if (intent.action != NfcAdapter.ACTION_NDEF_DISCOVERED) return null
        val messages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayExtra(
                NfcAdapter.EXTRA_NDEF_MESSAGES,
                NdefMessage::class.java,
            )
        } else {
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
                ?.filterIsInstance<NdefMessage>()
                ?.toTypedArray()
        }
        val firstMessage = messages?.firstOrNull() ?: return null
        return NdefMessageParser.parseMessage(firstMessage).event
    }

    companion object {
        private const val SPLASH_MIN_DURATION_MS = 850L
    }
}

@Composable
private fun NeckplaceAppShell(
    entryState: AppEntryState,
    activeTheme: SharedTheme,
    onSelectTheme: (SharedTheme) -> Unit,
    selectedMaterialAccent: NecklaceMaterialAccent,
    onSelectMaterialAccent: (NecklaceMaterialAccent) -> Unit,
    detectedNecklaceMaterial: NecklaceMaterialAccent?,
    pendingNfcEvent: NfcReadEvent?,
    onConsumePendingNfc: () -> Unit,
    backendStatusText: String,
    isBackendConnected: Boolean,
    accountDisplayName: String,
    accountStatusLabel: String,
    profilePhotoUrl: String?,
    profileMood: Mood,
    profileLocale: AppLocale,
    isSavingProfile: Boolean,
    profileErrorMessage: String?,
    onSaveProfile: (String, String?, Mood, AppLocale, () -> Unit) -> Unit,
    onSignOut: () -> Unit,
    cloudRunVerifier: TagVerificationService,
    myNecklaces: List<Necklace>,
    isSampleNecklacePreview: Boolean,
    necklaceErrorMessage: String?,
    onUpdateNecklacePreferences: (String, String?, Boolean, String?) -> Unit,
    onNecklaceClaimed: (Necklace) -> Unit,
    pairingService: PairingService,
    pendingPairCode: String?,
    onConsumePairCode: () -> Unit,
    activeCouple: Couple?,
    partnerProfile: UserProfile?,
    partnerMoodUpdatedAtMillis: Long?,
    isDebugPartnerPreview: Boolean,
    relationshipDates: RelationshipDates,
    onQuickMoodSelect: (Mood) -> Unit,
    currentUid: String,
    hapticEnabled: Boolean,
    onHapticEnabledChange: (Boolean) -> Unit,
    selectedPulseType: PulseType,
    onSelectPulseType: (PulseType) -> Unit,
    recentPulses: List<PulseEvent>,
    onSendPulse: () -> Unit,
    onPulseEventClick: (PulseEvent) -> Unit,
    secretNotes: List<SecretNote>,
    onCreateSecretNote: suspend (
        title: String?,
        body: String,
        mediaType: NoteMediaType,
        mediaUrl: String?,
        requireNfc: Boolean,
    ) -> NecklaceResult<SecretNote>,
    onLoadNotePayload: suspend (SecretNote) -> NecklaceResult<Pair<String?, String?>>,
    onMarkNoteOpened: suspend (SecretNote) -> Unit,
    onNecklaceScannedForReveal: () -> Unit,
    timeCapsules: List<TimeCapsule>,
    onCreateTimeCapsule: suspend (
        title: String,
        body: String,
        mediaUrl: String?,
        unlockType: UnlockType,
        unlockAtEpochMillis: Long?,
        unlockScanTarget: Int?,
        currentTotalScans: Int,
    ) -> NecklaceResult<TimeCapsule>,
    onLoadCapsulePayload: suspend (TimeCapsule) -> NecklaceResult<Pair<String?, String?>>,
    timelineMemories: List<TimelineMemory>,
    isTimelineOfflineCached: Boolean,
    offlineCacheStatusLabel: String?,
    onLoadMemoryReactions: suspend (String) -> Set<MemoryReaction>,
    onToggleMemoryReaction: suspend (String, MemoryReaction) -> Set<MemoryReaction>,
    onLoadMemoryComments: suspend (String) -> List<LocalMemoryComment>,
    onAddMemoryComment: suspend (String, String) -> Result<LocalMemoryComment>,
    onDeleteMemoryComment: suspend (String, String) -> Unit,
    onCreateTimelineMemory: suspend (
        title: String,
        description: String,
        mediaUrls: List<String>,
        songUrl: String?,
        tags: List<String>,
        memoryDateEpochMillis: Long,
    ) -> NecklaceResult<TimelineMemory>,
    onDeleteTimelineMemory: (TimelineMemory) -> Unit,
    upcomingMilestones: List<MilestoneCountdown>,
    customSpecialDays: List<CustomSpecialDay>,
    reminderSettings: ReminderSettings,
    onToggleReminders: (Boolean) -> Unit,
    onSelectReminderDaysBefore: (Int) -> Unit,
    onAddCustomSpecialDay: (String, Int, Int) -> Unit,
    onDeleteCustomSpecialDay: (String) -> Unit,
    onPreviewMilestoneReminder: () -> Unit,
    dailyQuestionState: DailyQuestionState,
    onSubmitDailyAnswer: suspend (String, String) -> NecklaceResult<DailyAnswer>,
    onRefreshDailyPartnerAnswer: suspend () -> Unit,
    wishItems: List<WishItem>,
    onCreateWish: suspend (String, String?, WishCategory) -> NecklaceResult<WishItem>,
    onToggleWishCompleted: (WishItem, Boolean) -> Unit,
    onDeleteWish: (WishItem) -> Unit,
    activeSongOfDay: SongOfDay?,
    onSaveSongOfDay: (String, String, String?) -> Unit,
    onClearSongOfDay: () -> Unit,
    locationPinsMap: Map<String, OptionalLocationPin>,
    onSaveLocationPin: (String, OptionalLocationPin) -> Unit,
    onRemoveLocationPin: (String) -> Unit,
    onCouplePaired: (Couple) -> Unit,
    onCoupleArchived: () -> Unit,
    onPairRitualCompleted: (Couple, SharedTheme, RelationshipDates) -> Unit,
    onSaveRelationshipDates: (SharedTheme, RelationshipDates) -> Unit,
    notificationsEnabled: Boolean,
    notificationStatusText: String,
    onRequestNotificationPermission: () -> Unit,
    pendingNotificationRoute: String?,
    onConsumeNotificationRoute: () -> Unit,
    onSyncWidgetSnapshot: (CoupleWidgetSnapshot) -> Unit,
    onPinHomeWidget: () -> Unit,
    biometricLockEnabled: Boolean,
    onToggleBiometricLock: (Boolean) -> Unit,
    lastExportAtMillis: Long,
    onExportCompleted: () -> Unit,
    onClearLocalCache: () -> Unit,
    onDeleteAccount: suspend () -> NecklaceResult<Unit>,
    onAccountDeleted: () -> Unit,
    pendingSyncCount: Int,
    onSyncNow: () -> Unit,
) {
    val navController = rememberNavController()
    val tabs = listOf(
        NeckplaceTab(NeckplaceRoutes.HOME, R.string.nav_home, Icons.Outlined.Home),
        NeckplaceTab(NeckplaceRoutes.NECKLACE, R.string.nav_necklace, Icons.Outlined.AutoAwesome),
        NeckplaceTab(NeckplaceRoutes.MEMORIES, R.string.nav_memories, Icons.Outlined.FavoriteBorder),
        NeckplaceTab(NeckplaceRoutes.SETTINGS, R.string.nav_settings, Icons.Outlined.Settings),
    )
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute != NeckplaceRoutes.SCAN && currentRoute != NeckplaceRoutes.PROFILE
    val extended = NeckplaceThemeTokens.extendedColors
    var showPairingSheet by rememberSaveable { mutableStateOf(false) }
    var showDatesSheet by rememberSaveable { mutableStateOf(false) }
    var showMilestonesSheet by rememberSaveable { mutableStateOf(false) }
    var showDailyQuestionSheet by rememberSaveable { mutableStateOf(false) }
    var showCreateWishSheet by rememberSaveable { mutableStateOf(false) }
    var showSongOfDaySheet by rememberSaveable { mutableStateOf(false) }
    var showMoodPickerSheet by rememberSaveable { mutableStateOf(false) }
    var showArchiveSheet by rememberSaveable { mutableStateOf(false) }
    var showSecurityPrivacySheet by rememberSaveable { mutableStateOf(false) }
    var showCreateNoteSheet by rememberSaveable { mutableStateOf(false) }
    var selectedNoteForRevealId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateCapsuleSheet by rememberSaveable { mutableStateOf(false) }
    var selectedCapsuleId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateMemorySheet by rememberSaveable { mutableStateOf(false) }
    var selectedMemoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var pairRitualSerial by rememberSaveable { mutableStateOf<String?>(null) }
    var pairRitualRawUrl by rememberSaveable { mutableStateOf<String?>(null) }

    val lastPulseEpochMillis = recentPulses.maxOfOrNull { it.createdAtEpochMillis }
    val totalNecklaceScans = myNecklaces.sumOf { it.scanCount }
    val isRemoteCouple = activeCouple != null &&
        !activeCouple.coupleId.startsWith("cpl_debug_") &&
        !activeCouple.coupleId.startsWith("cpl_pair_")
    val effectiveTotalScans = if (isRemoteCouple) {
        activeCouple!!.totalScanCount
    } else {
        totalNecklaceScans
    }
    val dashboard = CoupleDashboardMapper.buildDashboardState(
        couple = activeCouple,
        partnerProfile = partnerProfile,
        dates = relationshipDates,
        totalNecklaceScans = totalNecklaceScans,
        lastPulseEpochMillis = lastPulseEpochMillis,
        isDebugPartnerPreview = isDebugPartnerPreview,
        partnerMoodUpdatedAtMillis = partnerMoodUpdatedAtMillis,
    )

    val widgetSnapshot = remember(
        entryState,
        activeCouple?.coupleId,
        currentUid,
        dashboard.daysTogetherLabel,
        dashboard.daysTogetherSubtitle,
        dashboard.partnerDisplayName,
        dashboard.partnerMoodLabel,
        activeTheme,
        hapticEnabled,
    ) {
        CoupleWidgetSnapshot(
            isSignedIn = entryState == AppEntryState.AUTHENTICATED,
            isPaired = activeCouple != null,
            coupleId = activeCouple?.coupleId.orEmpty(),
            currentUid = currentUid,
            daysLabel = dashboard.daysTogetherLabel,
            daysSubtitle = if (activeCouple != null) {
                dashboard.daysTogetherSubtitle
            } else {
                "Birlikte geçen zaman"
            },
            partnerName = dashboard.partnerDisplayName ?: "Eşleşme bekleniyor",
            partnerMoodLabel = dashboard.partnerMoodLabel ?: "Ruh hali yok",
            sharedThemeName = activeTheme.name,
            hapticEnabled = hapticEnabled,
            updatedAtMillis = System.currentTimeMillis(),
        )
    }

    LaunchedEffect(widgetSnapshot) {
        onSyncWidgetSnapshot(widgetSnapshot)
    }

    val openScan = {
        navController.navigate(NeckplaceRoutes.SCAN) {
            launchSingleTop = true
        }
    }

    val openCertificate = {
        navController.navigate(NeckplaceRoutes.NECKLACE) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingNotificationRoute) {
        val target = pendingNotificationRoute ?: return@LaunchedEffect
        val safeTarget = NotificationContract.resolveAllowedRoute(target, NeckplaceRoutes.HOME)
        navController.navigate(safeTarget) {
            launchSingleTop = true
        }
        onConsumeNotificationRoute()
    }

    LaunchedEffect(entryState, pendingNfcEvent, currentRoute) {
        if (AuthRoutingPolicy.shouldAutoOpenScan(
                entryState = entryState,
                hasPendingNfcEvent = pendingNfcEvent != null,
                isCurrentlyOnScanRoute = currentRoute == NeckplaceRoutes.SCAN,
            )
        ) {
            openScan()
        }
    }

    LaunchedEffect(pendingPairCode) {
        if (!pendingPairCode.isNullOrBlank()) {
            showPairingSheet = true
        }
    }

    if (showPairingSheet) {
        PairingBottomSheet(
            pairingService = pairingService,
            initialInviteCode = pendingPairCode,
            isDebugPreview = BuildConfig.DEBUG,
            onPaired = { couple ->
                onCouplePaired(couple)
                onConsumePairCode()
            },
            onDismiss = {
                showPairingSheet = false
                onConsumePairCode()
            },
        )
    }

    if (showDatesSheet) {
        RelationshipDatesSheet(
            initialTheme = activeTheme,
            initialDates = relationshipDates,
            onSave = onSaveRelationshipDates,
            onDismiss = { showDatesSheet = false },
        )
    }

    if (showMilestonesSheet) {
        MilestonesAndRemindersSheet(
            milestones = upcomingMilestones,
            customDays = customSpecialDays,
            reminderSettings = reminderSettings,
            hasNotificationPermission = notificationsEnabled,
            onToggleReminders = onToggleReminders,
            onSelectDaysBefore = onSelectReminderDaysBefore,
            onAddCustomDay = onAddCustomSpecialDay,
            onDeleteCustomDay = onDeleteCustomSpecialDay,
            onEditDates = { showDatesSheet = true },
            onPreviewReminder = onPreviewMilestoneReminder,
            onDismiss = { showMilestonesSheet = false },
        )
    }

    if (showDailyQuestionSheet) {
        DailyQuestionSheet(
            state = dailyQuestionState,
            partnerDisplayName = partnerProfile?.displayName,
            onSubmitAnswer = onSubmitDailyAnswer,
            onRefreshPartnerAnswer = onRefreshDailyPartnerAnswer,
            onDismiss = { showDailyQuestionSheet = false },
        )
    }

    if (showMoodPickerSheet) {
        MoodQuickPickerSheet(
            currentMood = profileMood,
            partnerDisplayName = partnerProfile?.displayName,
            partnerMood = partnerProfile?.mood,
            partnerMoodUpdatedAtMillis = partnerMoodUpdatedAtMillis,
            onSelectMood = onQuickMoodSelect,
            onOpenProfileSettings = {
                navController.navigate(NeckplaceRoutes.PROFILE) {
                    launchSingleTop = true
                }
            },
            onDismiss = { showMoodPickerSheet = false },
        )
    }

    if (showSecurityPrivacySheet) {
        val nowMillis = System.currentTimeMillis()
        val lastExportLabel = if (lastExportAtMillis > 0L) {
            CoupleDashboardMapper.formatRelativeTimeTr(lastExportAtMillis, nowMillis)
        } else {
            null
        }
        SecurityAndPrivacySheet(
            biometricLockEnabled = biometricLockEnabled,
            isPaired = activeCouple != null,
            isDebugPreview = BuildConfig.DEBUG,
            lastExportLabel = lastExportLabel,
            kvkkSummaryItems = SecurityAndPrivacyPolicy.buildKvkkSummaryItems(
                necklaceCount = myNecklaces.size,
                memoryCount = timelineMemories.size,
                noteCount = secretNotes.size,
                capsuleCount = timeCapsules.size,
                wishCount = wishItems.size,
                dailyAnswerCount = dailyQuestionState.history.size,
                biometricLockEnabled = biometricLockEnabled,
            ),
            exportFilename = SecurityAndPrivacyPolicy.buildPrivacyExportFilename(nowMillis),
            buildFullExportJson = {
                SecurityAndPrivacyPolicy.buildFullKvkkExportJson(
                    exportedAtIso = Instant.ofEpochMilli(System.currentTimeMillis()).toString(),
                    ownerUid = currentUid,
                    ownerDisplayName = accountDisplayName,
                    couple = activeCouple,
                    dates = relationshipDates,
                    partnerDisplayName = partnerProfile?.displayName,
                    necklaces = myNecklaces,
                    pulses = recentPulses,
                    memoryCount = timelineMemories.size,
                    noteCount = secretNotes.size,
                    capsuleCount = timeCapsules.size,
                    wishCount = wishItems.size,
                    dailyAnswerCount = dailyQuestionState.history.size,
                    customSpecialDayTitles = customSpecialDays.map { it.title },
                    pinnedSongTitle = activeSongOfDay?.title,
                    biometricLockEnabled = biometricLockEnabled,
                )
            },
            onExportCompleted = onExportCompleted,
            onToggleBiometricLock = onToggleBiometricLock,
            onClearLocalCache = onClearLocalCache,
            onOpenArchiveSheet = { showArchiveSheet = true },
            onDeleteAccount = onDeleteAccount,
            onAccountDeleted = onAccountDeleted,
            onDismiss = { showSecurityPrivacySheet = false },
        )
    }

    if (showArchiveSheet) {
        val nowMillis = System.currentTimeMillis()
        CoupleArchiveAndExportSheet(
            isPaired = activeCouple != null,
            isDebugPreview = BuildConfig.DEBUG,
            exportFilename = CoupleArchivePolicy.buildExportFilename(activeCouple?.coupleId, nowMillis),
            buildExportJson = {
                CoupleDataExportBuilder.buildJsonExport(
                    exportedAtIso = Instant.ofEpochMilli(System.currentTimeMillis()).toString(),
                    ownerUid = currentUid,
                    ownerDisplayName = accountDisplayName,
                    couple = activeCouple,
                    dates = relationshipDates,
                    partnerDisplayName = partnerProfile?.displayName,
                    necklaces = myNecklaces,
                    pulses = recentPulses,
                )
            },
            onArchiveCouple = { confirmPhrase ->
                val targetCoupleId = activeCouple?.coupleId.orEmpty()
                pairingService.archiveCouple(targetCoupleId, confirmPhrase)
            },
            onArchivedSuccess = onCoupleArchived,
            onDismiss = { showArchiveSheet = false },
        )
    }

    if (showCreateNoteSheet) {
        CreateSecretNoteSheet(
            onSubmit = onCreateSecretNote,
            onDismiss = { showCreateNoteSheet = false },
        )
    }

    val selectedNoteForReveal = secretNotes.firstOrNull { it.id == selectedNoteForRevealId }
    if (selectedNoteForReveal != null) {
        RevealSecretNoteSheet(
            note = selectedNoteForReveal,
            currentUid = currentUid,
            partnerDisplayName = partnerProfile?.displayName,
            onLoadPayload = onLoadNotePayload,
            onMarkOpened = onMarkNoteOpened,
            onOpenScan = openScan,
            onDismiss = { selectedNoteForRevealId = null },
        )
    }

    if (showCreateCapsuleSheet) {
        CreateTimeCapsuleSheet(
            currentTotalScans = effectiveTotalScans,
            onSubmit = { title, body, mediaUrl, unlockType, unlockAtMillis, unlockScanTarget ->
                onCreateTimeCapsule(
                    title,
                    body,
                    mediaUrl,
                    unlockType,
                    unlockAtMillis,
                    unlockScanTarget,
                    effectiveTotalScans,
                )
            },
            onDismiss = { showCreateCapsuleSheet = false },
        )
    }

    val selectedCapsule = timeCapsules.firstOrNull { it.id == selectedCapsuleId }
    if (selectedCapsule != null) {
        ViewTimeCapsuleSheet(
            capsule = selectedCapsule,
            currentUid = currentUid,
            partnerDisplayName = partnerProfile?.displayName,
            currentTotalScans = effectiveTotalScans,
            onLoadPayload = onLoadCapsulePayload,
            onDismiss = { selectedCapsuleId = null },
        )
    }

    if (showCreateMemorySheet) {
        CreateTimelineMemorySheet(
            onSubmit = onCreateTimelineMemory,
            onDismiss = { showCreateMemorySheet = false },
        )
    }

    val selectedMemory = timelineMemories.firstOrNull { it.id == selectedMemoryId }
    if (selectedMemory != null) {
        MemoryDetailSheet(
            memory = selectedMemory,
            currentUid = currentUid,
            partnerDisplayName = partnerProfile?.displayName,
            isOfflineCached = isTimelineOfflineCached,
            locationPin = locationPinsMap[selectedMemory.id],
            onSaveLocationPin = onSaveLocationPin,
            onRemoveLocationPin = onRemoveLocationPin,
            onLoadReactions = onLoadMemoryReactions,
            onToggleReaction = onToggleMemoryReaction,
            onLoadComments = onLoadMemoryComments,
            onAddComment = onAddMemoryComment,
            onDeleteComment = onDeleteMemoryComment,
            onDeleteMemory = onDeleteTimelineMemory,
            onDismiss = { selectedMemoryId = null },
        )
    }

    if (showCreateWishSheet) {
        CreateWishSheet(
            onSubmit = onCreateWish,
            onDismiss = { showCreateWishSheet = false },
        )
    }

    if (showSongOfDaySheet) {
        SongOfDaySheet(
            currentSong = activeSongOfDay,
            onSaveSong = onSaveSongOfDay,
            onClearSong = onClearSongOfDay,
            onDismiss = { showSongOfDaySheet = false },
        )
    }

    val activeRitualSerial = pairRitualSerial
    val activeRitualRawUrl = pairRitualRawUrl
    if (activeRitualSerial != null && activeRitualRawUrl != null) {
        PairRitualSheet(
            serialNo = activeRitualSerial,
            rawUrl = activeRitualRawUrl,
            pairingService = pairingService,
            initialTheme = activeTheme,
            initialDates = relationshipDates,
            onCompleted = { couple, theme, dates ->
                onPairRitualCompleted(couple, theme, dates)
            },
            onDismiss = {
                pairRitualSerial = null
                pairRitualRawUrl = null
            },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = extended.hairline)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp,
                    ) {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NeckplaceRoutes.HOME,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { fadeIn(animationSpec = tween(220)) },
            exitTransition = { fadeOut(animationSpec = tween(180)) },
        ) {
            composable(NeckplaceRoutes.HOME) {
                HomeScreen(
                    onOpenScan = openScan,
                    currentMoodLabel = profileMood.displayLabelTr(),
                    onEditMood = { showMoodPickerSheet = true },
                    dashboard = dashboard,
                    onOpenPairing = { showPairingSheet = true },
                    onEditDates = { showDatesSheet = true },
                    onOpenCertificate = openCertificate,
                    selectedPulseType = selectedPulseType,
                    onSelectPulseType = onSelectPulseType,
                    recentPulses = recentPulses,
                    currentUid = currentUid,
                    onPulseEventClick = onPulseEventClick,
                    onPulseSent = onSendPulse,
                    upcomingMilestone = upcomingMilestones.firstOrNull(),
                    onOpenMilestones = { showMilestonesSheet = true },
                    dailyQuestionState = dailyQuestionState,
                    onOpenDailyQuestion = { showDailyQuestionSheet = true },
                    songOfDay = activeSongOfDay,
                    onEditSongOfDay = { showSongOfDaySheet = true },
                )
            }
            composable(NeckplaceRoutes.NECKLACE) {
                NecklaceCertificateScreen(
                    necklaces = myNecklaces,
                    isSamplePreview = isSampleNecklacePreview,
                    errorMessage = necklaceErrorMessage,
                    onOpenScan = openScan,
                    onUpdatePreferences = onUpdateNecklacePreferences,
                )
            }
            composable(NeckplaceRoutes.MEMORIES) {
                MemoriesScreen(
                    onOpenScan = openScan,
                    timelineMemories = timelineMemories,
                    offlineCacheStatusLabel = offlineCacheStatusLabel,
                    secretNotes = secretNotes,
                    timeCapsules = timeCapsules,
                    currentTotalScans = effectiveTotalScans,
                    currentUid = currentUid,
                    partnerDisplayName = partnerProfile?.displayName,
                    onCreateMemory = { showCreateMemorySheet = true },
                    onDeleteMemory = onDeleteTimelineMemory,
                    onMemoryClick = { memory -> selectedMemoryId = memory.id },
                    onCreateSecretNote = { showCreateNoteSheet = true },
                    onSecretNoteClick = { note -> selectedNoteForRevealId = note.id },
                    onCreateTimeCapsule = { showCreateCapsuleSheet = true },
                    onTimeCapsuleClick = { capsule -> selectedCapsuleId = capsule.id },
                    wishes = wishItems,
                    onCreateWish = { showCreateWishSheet = true },
                    onToggleWishCompleted = onToggleWishCompleted,
                    onDeleteWish = onDeleteWish,
                )
            }
            composable(NeckplaceRoutes.SETTINGS) {
                SettingsScreen(
                    selectedTheme = activeTheme,
                    onSelectTheme = onSelectTheme,
                    selectedMaterialAccent = selectedMaterialAccent,
                    onSelectMaterialAccent = onSelectMaterialAccent,
                    detectedNecklaceMaterial = detectedNecklaceMaterial,
                    backendStatusText = backendStatusText,
                    isBackendConnected = isBackendConnected,
                    accountDisplayName = accountDisplayName,
                    accountStatusLabel = accountStatusLabel,
                    profileLocaleLabel = profileLocale.label,
                    onEditProfile = {
                        navController.navigate(NeckplaceRoutes.PROFILE) {
                            launchSingleTop = true
                        }
                    },
                    datesSummaryLabel = dashboard.datesSummaryLabel,
                    onEditDates = { showDatesSheet = true },
                    hapticEnabled = hapticEnabled,
                    onHapticEnabledChange = onHapticEnabledChange,
                    notificationsEnabled = notificationsEnabled,
                    notificationStatusText = notificationStatusText,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onOpenArchiveAndExport = { showArchiveSheet = true },
                    onPinHomeWidget = onPinHomeWidget,
                    biometricLockEnabled = biometricLockEnabled,
                    onToggleBiometricLock = onToggleBiometricLock,
                    onOpenSecurityPrivacy = { showSecurityPrivacySheet = true },
                    pendingSyncCount = pendingSyncCount,
                    onSyncNow = onSyncNow,
                    onSignOut = onSignOut,
                )
            }
            composable(
                route = NeckplaceRoutes.PROFILE,
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(260),
                    ) + fadeIn(tween(220))
                },
                exitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = tween(220),
                    ) + fadeOut(tween(180))
                },
            ) {
                ProfileSetupScreen(
                    initialDisplayName = accountDisplayName,
                    initialPhotoUrl = profilePhotoUrl,
                    initialMood = profileMood,
                    initialLocale = profileLocale,
                    isEditingExisting = true,
                    isSaving = isSavingProfile,
                    errorMessage = profileErrorMessage,
                    onSave = { name, photo, mood, locale ->
                        onSaveProfile(name, photo, mood, locale) {
                            navController.popBackStack()
                        }
                    },
                    onClose = { navController.popBackStack() },
                )
            }
            composable(
                route = NeckplaceRoutes.SCAN,
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Up,
                        animationSpec = tween(300),
                    ) + fadeIn(tween(260))
                },
                exitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Down,
                        animationSpec = tween(260),
                    ) + fadeOut(tween(200))
                },
            ) {
                ScanScreen(
                    onClose = { navController.popBackStack() },
                    initialEvent = pendingNfcEvent,
                    onConsumeInitialEvent = onConsumePendingNfc,
                    cloudRunVerifier = cloudRunVerifier,
                    onNecklaceClaimed = onNecklaceClaimed,
                    onStartPairRitual = { serial, rawUrl ->
                        pairRitualSerial = serial
                        pairRitualRawUrl = rawUrl
                    },
                    onNecklaceScannedForReveal = onNecklaceScannedForReveal,
                )
            }
        }
    }
}
