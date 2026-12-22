package org.hushio.app.ui

import android.Manifest
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import org.hushio.app.R
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import org.hushio.app.audio.ExternalTrack
import org.hushio.app.audio.HushioAudioEngine
import org.hushio.app.audio.HushioPlaybackService
import org.hushio.app.audio.ImportedAudio
import org.hushio.app.audio.ImportedAudioManager
import org.hushio.app.audio.RemoteAudioRepository
import org.hushio.app.audio.RemoteSound
import org.hushio.app.audio.SoundCatalog
import org.hushio.app.i18n.HushioLanguage
import org.hushio.app.i18n.HushioStrings
import org.hushio.app.i18n.LocalHushioStrings
import org.hushio.app.i18n.SoundTranslations
import org.hushio.app.prefs.HushioPrefs
import org.hushio.app.prefs.SavedCollectionsStore
import org.hushio.app.state.ComboTrack
import org.hushio.app.state.ExploreDestination
import org.hushio.app.state.HushioUiState
import org.hushio.app.state.SoundComboItem
import org.hushio.app.state.SoundItem
import org.hushio.app.theme.AccentKeyColors
import org.hushio.app.theme.HushioTheme
import org.hushio.app.theme.isHushioDarkTheme
import org.hushio.app.ui.components.AboutHushioDialog
import org.hushio.app.ui.components.ActiveSoundsSheet
import org.hushio.app.ui.components.SleepTimerBottomSheet
import org.hushio.app.ui.components.builtinCategoryId
import org.hushio.app.ui.components.resolveSoundIconKey
import org.hushio.app.ui.components.soundIconRes
import org.hushio.app.ui.screens.BinauralPage
import org.hushio.app.ui.screens.BreathingPage
import org.hushio.app.ui.screens.ExploreScreen
import org.hushio.app.ui.screens.FlipClockPage
import org.hushio.app.ui.screens.NoiseSynthPage
import org.hushio.app.ui.screens.SettingsScreen
import org.hushio.app.ui.screens.SoundsScreen
import org.hushio.app.ui.screens.TomatoPage
import org.hushio.app.weather.WeatherManager
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassFloatingToolbar
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassStyle
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import java.util.UUID

@Composable
fun HushioApp(
    initialColorMode: Int = 0,
    onColorModeChange: (Int) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember(context) { HushioPrefs(context) }
    val engine = remember(context) { HushioAudioEngine.getInstance(context) }

    val playingIds by engine.playingIds.collectAsState()
    val volumes by engine.volumes.collectAsState()
    val externalActiveSounds by engine.activeExternalSounds.collectAsState()
    val timerRemainingMs by engine.timerRemainingMs.collectAsState()
    val timerFadeOut by engine.timerFadeOut.collectAsState()
    val allowMixWithOtherApps by engine.allowMixWithOtherApps.collectAsState()
    val fadeInOnStart by engine.fadeInOnStart.collectAsState()
    val meanderEnabled by engine.meanderEnabled.collectAsState()

    val sounds = remember(playingIds, volumes) {
        SoundCatalog.All.map { spec ->
            SoundItem(
                id = spec.id,
                title = spec.title,
                subtitle = spec.subtitle,
                category = spec.category,
                iconKey = resolveSoundIconKey(spec.id, spec.title, builtinCategoryId(spec.id), "wave_sine"),
                playing = playingIds.contains(spec.id),
                volume = volumes[spec.id] ?: spec.defaultVolume,
            )
        }
    }

    var uiState by remember {
        mutableStateOf(
            HushioUiState(
                colorMode = initialColorMode,
                accentIndex = prefs.accentIndex,
                enableProgressiveBlur = prefs.enableProgressiveBlur,
                enableSquircle = prefs.enableSquircle,
                enableAtmosphereBackdrop = prefs.enableAtmosphereBackdrop,
                favoriteIds = SavedCollectionsStore.loadFavoriteIds(prefs),
                savedCombos = SavedCollectionsStore.loadCombos(prefs),
                weatherEnabled = prefs.weatherEnabled,
                pauseOnHeadsetDisconnect = prefs.pauseOnHeadsetDisconnect,
                languageCode = prefs.languageCode,
            ),
        )
    }
    val effectiveLang = remember(uiState.languageCode) {
        HushioLanguage.resolve(uiState.languageCode)
    }
    val strings = remember(effectiveLang) {
        HushioStrings.forLanguage(effectiveLang)
    }
    val localizedSounds = remember(sounds, effectiveLang) {
        sounds.map { item ->
            item.copy(title = SoundTranslations.soundName(item.id, item.title, effectiveLang))
        }
    }
    val localizedExternalSounds = remember(externalActiveSounds, effectiveLang) {
        externalActiveSounds.map { item ->
            if (item.id.startsWith("remote_")) {
                item.copy(title = SoundTranslations.soundName(item.id, item.title, effectiveLang))
            } else {
                item
            }
        }
    }
    val mergedState = remember(
        uiState,
        localizedSounds,
        localizedExternalSounds,
        timerRemainingMs,
        timerFadeOut,
        allowMixWithOtherApps,
        fadeInOnStart,
        meanderEnabled,
    ) {
        uiState.copy(
            sounds = localizedSounds,
            externalActiveSounds = localizedExternalSounds,
            timerRemainingMs = timerRemainingMs,
            timerFadeOut = timerFadeOut,
            allowMixWithOtherApps = allowMixWithOtherApps,
            fadeInOnStart = fadeInOnStart,
            meanderEnabled = meanderEnabled,
        )
    }
    val keyColor = AccentKeyColors.getOrNull(uiState.accentIndex)?.second

    LaunchedEffect(uiState.colorMode) {
        prefs.colorMode = uiState.colorMode
        onColorModeChange(uiState.colorMode)
    }

    val toggleSound: (String) -> Unit = remember(engine, onRequestNotificationPermission) {
        { id ->
            val starting = !engine.playingIds.value.contains(id)
            if (starting) onRequestNotificationPermission()
            engine.toggle(id)
        }
    }

    HushioTheme(
        colorMode = uiState.colorMode,
        keyColor = keyColor,
    ) {
        CompositionLocalProvider(
            LocalSquircleEnabled provides uiState.enableSquircle,
            LocalHushioStrings provides strings,
            LocalLayoutDirection provides effectiveLang.layoutDirection,
        ) {
            HushioRootContent(
                state = mergedState,
                onStateChange = { transform ->
                    val next = transform(uiState)
                    if (next.accentIndex != uiState.accentIndex) prefs.accentIndex = next.accentIndex
                    if (next.enableProgressiveBlur != uiState.enableProgressiveBlur) prefs.enableProgressiveBlur = next.enableProgressiveBlur
                    if (next.enableSquircle != uiState.enableSquircle) prefs.enableSquircle = next.enableSquircle
                    if (next.enableAtmosphereBackdrop != uiState.enableAtmosphereBackdrop) prefs.enableAtmosphereBackdrop = next.enableAtmosphereBackdrop
                    if (next.favoriteIds != uiState.favoriteIds) SavedCollectionsStore.saveFavoriteIds(prefs, next.favoriteIds)
                    if (next.savedCombos != uiState.savedCombos) SavedCollectionsStore.saveCombos(prefs, next.savedCombos)
                    if (next.weatherEnabled != uiState.weatherEnabled) prefs.weatherEnabled = next.weatherEnabled
                    if (next.pauseOnHeadsetDisconnect != uiState.pauseOnHeadsetDisconnect) prefs.pauseOnHeadsetDisconnect = next.pauseOnHeadsetDisconnect
                    if (next.languageCode != uiState.languageCode) prefs.languageCode = next.languageCode
                    uiState = next
                },
                onToggleSound = toggleSound,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onVolumeChange = { id, volume -> engine.setVolume(id, volume) },
                onStopSound = { id -> engine.pause(id) },
                onStopAll = { engine.pauseAll() },
                onTimerSelect = { minutes -> engine.startTimer(minutes) },
                onTimerFadeOutChange = { enabled -> engine.setTimerFadeOut(enabled) },
                onAllowMixChange = { enabled -> engine.setAllowMixWithOtherApps(enabled) },
                onFadeInChange = { enabled -> engine.setFadeInOnStart(enabled) },
                onMeanderChange = { enabled -> engine.setMeanderEnabled(enabled) },
            )
        }
    }
}

private sealed interface HushioRoute : NavKey {
    data object Main : HushioRoute
    data object Breathing : HushioRoute
    data object FocusTimer : HushioRoute
    data object FlipClock : HushioRoute
    data object NoiseSynth : HushioRoute
    data object Binaural : HushioRoute
}

@Composable
private fun HushioRootContent(
    state: HushioUiState,
    onStateChange: ((HushioUiState) -> HushioUiState) -> Unit,
    onToggleSound: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onVolumeChange: (String, Float) -> Unit,
    onStopSound: (String) -> Unit,
    onStopAll: () -> Unit,
    onTimerSelect: (Int?) -> Unit,
    onTimerFadeOutChange: (Boolean) -> Unit,
    onAllowMixChange: (Boolean) -> Unit,
    onFadeInChange: (Boolean) -> Unit,
    onMeanderChange: (Boolean) -> Unit,
) {
    val backStack = remember { navBackStackOf(HushioRoute.Main) }
    val pushRoute: (HushioRoute) -> Unit = remember(backStack) {
        { route ->
            if (backStack.lastOrNull() != route && route !in backStack) {
                backStack.add(route)
            }
        }
    }
    val popRoute: () -> Unit = remember(backStack) {
        {
            if (backStack.size > 1) {
                backStack.removeAt(backStack.lastIndex)
            }
        }
    }
    val surfaceColor = MiuixTheme.colorScheme.surface
    val navCornerRadius = rememberNavSystemCornerRadius()
    val navEffects = remember(navCornerRadius, surfaceColor) {
        NavDisplayEffects(
            enableCornerClip = true,
            cornerClipRadius = navCornerRadius,
            cornerClipMode = NavCornerClipMode.Leading,
            dimAmount = 0.5f,
            blockInputDuringTransition = true,
            backdropColor = surfaceColor,
        )
    }
    val swipeBackDirection = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        NavSwipeDirection.RightToLeft
    } else {
        NavSwipeDirection.LeftToRight
    }

    NavDisplay(
        backStack = backStack,
        modifier = Modifier.fillMaxSize(),
        onBack = popRoute,
        transition = NavTransitions.MiuixDefault,
        effects = navEffects,
    ) {
        entry<HushioRoute.Main> {
            HushioMainScreen(
                state = state,
                onStateChange = onStateChange,
                onToggleSound = onToggleSound,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onVolumeChange = onVolumeChange,
                onStopSound = onStopSound,
                onStopAll = onStopAll,
                onTimerSelect = onTimerSelect,
                onTimerFadeOutChange = onTimerFadeOutChange,
                onAllowMixChange = onAllowMixChange,
                onFadeInChange = onFadeInChange,
                onMeanderChange = onMeanderChange,
                onOpenDestination = { dest ->
                    pushRoute(
                        when (dest) {
                            ExploreDestination.Breathing -> HushioRoute.Breathing
                            ExploreDestination.FocusTimer -> HushioRoute.FocusTimer
                            ExploreDestination.FlipClock -> HushioRoute.FlipClock
                            ExploreDestination.NoiseSynth -> HushioRoute.NoiseSynth
                            ExploreDestination.Binaural -> HushioRoute.Binaural
                        },
                    )
                },
            )
        }
        entry<HushioRoute.Breathing>(swipeDismiss = swipeBackDirection) {
            BreathingPage(
                enableProgressiveBlur = state.enableProgressiveBlur,
                onBack = popRoute,
            )
        }
        entry<HushioRoute.FocusTimer>(swipeDismiss = swipeBackDirection) {
            TomatoPage(
                enableProgressiveBlur = state.enableProgressiveBlur,
                onBack = popRoute,
            )
        }
        entry<HushioRoute.FlipClock>(swipeDismiss = swipeBackDirection) {
            FlipClockPage(onBack = popRoute)
        }
        entry<HushioRoute.NoiseSynth>(swipeDismiss = swipeBackDirection) {
            NoiseSynthPage(
                enableProgressiveBlur = state.enableProgressiveBlur,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onBack = popRoute,
            )
        }
        entry<HushioRoute.Binaural>(swipeDismiss = swipeBackDirection) {
            BinauralPage(
                enableProgressiveBlur = state.enableProgressiveBlur,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onBack = popRoute,
            )
        }
    }
}

@Composable
private fun HushioMainScreen(
    state: HushioUiState,
    onStateChange: ((HushioUiState) -> HushioUiState) -> Unit,
    onToggleSound: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onVolumeChange: (String, Float) -> Unit,
    onStopSound: (String) -> Unit,
    onStopAll: () -> Unit,
    onTimerSelect: (Int?) -> Unit,
    onTimerFadeOutChange: (Boolean) -> Unit,
    onAllowMixChange: (Boolean) -> Unit,
    onFadeInChange: (Boolean) -> Unit,
    onMeanderChange: (Boolean) -> Unit,
    onOpenDestination: (ExploreDestination) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context) { RemoteAudioRepository.getInstance(context) }
    val importer = remember(context) { ImportedAudioManager.getInstance(context) }
    val engine = remember(context) { HushioAudioEngine.getInstance(context) }
    val weatherManager = remember(context) { WeatherManager.getInstance(context) }
    val manifest by repository.manifest.collectAsState()
    val refreshing by repository.refreshing.collectAsState()
    val cachedIds by repository.cachedIds.collectAsState()
    val cacheSizeBytes by repository.cacheSizeBytes.collectAsState()
    val downloadProgress by repository.downloadingProgress.collectAsState()
    val importedAudios by importer.audios.collectAsState()
    val playingIds by engine.playingIds.collectAsState()
    val weatherSnapshot by weatherManager.snapshot.collectAsState()
    val weatherLoading by weatherManager.loading.collectAsState()

    val isDark = isHushioDarkTheme()
    val style = GlassDefaults.style(isDark)
    val navBackdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    val pageBackdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    val pagerState = rememberPagerState(initialPage = state.navIndex) { 3 }
    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = PagerNavigationSpringSpec,
    )
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(state.navIndex) }
    var isNavigating by remember { mutableStateOf(false) }
    var navJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            if (!isNavigating && selectedTab != page) {
                selectedTab = page
                onStateChange { it.copy(navIndex = page) }
            }
        }
    }

    val animateToTab: (Int) -> Unit = remember(pagerState, scope) {
        { targetIndex ->
            if (targetIndex != selectedTab) {
                navJob?.cancel()
                selectedTab = targetIndex
                isNavigating = true
                onStateChange { it.copy(navIndex = targetIndex) }
                val job = scope.launch {
                    val current = coroutineContext.job
                    try {
                        pagerState.springAnimateToPage(targetIndex)
                    } finally {
                        if (navJob == current) {
                            isNavigating = false
                            if (pagerState.currentPage != targetIndex) {
                                selectedTab = pagerState.currentPage
                                onStateChange { it.copy(navIndex = pagerState.currentPage) }
                            }
                        }
                    }
                }
                navJob = job
            }
        }
    }
    val menuAnchor = rememberGlassPopupAnchor()
    val popupVisuals = GlassPopupDefaults.visuals(
        style = style,
        material = GlassPopupDefaults.material(),
    )
    var mixerBackdropActive by remember { mutableStateOf(false) }
    var timerBackdropActive by remember { mutableStateOf(false) }
    var aboutBackdropActive by remember { mutableStateOf(false) }
    var topMenuBackdropActive by remember { mutableStateOf(false) }
    var activeToast by remember { mutableStateOf<Toast?>(null) }
    val showToast: (String) -> Unit = { msg ->
        activeToast?.cancel()
        activeToast = Toast.makeText(context, msg, Toast.LENGTH_SHORT).also { it.show() }
    }
    val clearToast: () -> Unit = {
        activeToast?.cancel()
        activeToast = null
    }
    DisposableEffect(Unit) {
        onDispose { activeToast?.cancel() }
    }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var clearCacheBackdropActive by remember { mutableStateOf(false) }
    var pendingDeleteCache by remember { mutableStateOf<RemoteSound?>(null) }
    var deleteCacheBackdropActive by remember { mutableStateOf(false) }
    var pendingLocalAction by remember { mutableStateOf<ImportedAudio?>(null) }
    var localActionBackdropActive by remember { mutableStateOf(false) }
    var pendingRenameLocal by remember { mutableStateOf<ImportedAudio?>(null) }
    var renameBackdropActive by remember { mutableStateOf(false) }
    val renameTextState = rememberTextFieldState()
    var pendingSoundAction by remember { mutableStateOf<SoundActionTarget?>(null) }
    var soundActionBackdropActive by remember { mutableStateOf(false) }
    var showSaveComboDialog by remember { mutableStateOf(false) }
    var saveComboBackdropActive by remember { mutableStateOf(false) }
    var saveComboSnapshot by remember { mutableStateOf<List<SoundItem>>(emptyList()) }
    val saveComboTextState = rememberTextFieldState()
    var pendingComboAction by remember { mutableStateOf<SoundComboItem?>(null) }
    var comboActionBackdropActive by remember { mutableStateOf(false) }
    var pendingRenameCombo by remember { mutableStateOf<SoundComboItem?>(null) }
    var renameComboBackdropActive by remember { mutableStateOf(false) }
    val renameComboTextState = rememberTextFieldState()
    var favoritesExpandToken by remember { mutableIntStateOf(0) }
    var comboRequestToken by remember { mutableLongStateOf(0L) }

    LaunchedEffect(pendingRenameLocal) {
        val target = pendingRenameLocal ?: return@LaunchedEffect
        renameTextState.edit { replace(0, length, target.displayName) }
    }
    LaunchedEffect(pendingRenameCombo) {
        val target = pendingRenameCombo ?: return@LaunchedEffect
        renameComboTextState.edit { replace(0, length, target.name) }
    }
    LaunchedEffect(showSaveComboDialog) {
        if (showSaveComboDialog) {
            val defaultName = saveComboSnapshot.take(2).joinToString("·") { it.title }
                .take(SavedCollectionsStore.MAX_COMBO_NAME_LENGTH)
            saveComboTextState.edit { replace(0, length, defaultName) }
        }
    }

    val s = LocalHushioStrings.current
    val lang = s.language
    val categoryNameMap = remember(manifest.categories, lang) {
        manifest.categories.associate { it.id to SoundTranslations.categoryName(it.id, it.name, lang) }
    }

    val handleRemoteSoundClick: (RemoteSound, String) -> Unit = { sound, categoryName ->
        val cachedFile = repository.getCachedFile(sound.id)
        val localizedName = SoundTranslations.soundName(sound.trackId, sound.name, lang)
        if (cachedFile != null) {
            if (!playingIds.contains(sound.trackId)) onRequestNotificationPermission()
            engine.toggleExternal(
                ExternalTrack(
                    id = sound.trackId,
                    title = localizedName,
                    subtitle = categoryName,
                    iconKey = resolveSoundIconKey(sound.id, sound.name, sound.categoryId, "wave_sine"),
                    uri = Uri.fromFile(cachedFile),
                ),
            )
        } else if (!downloadProgress.containsKey(sound.id)) {
            scope.launch {
                showToast(s.toastDownloading(localizedName))
                repository.download(sound)
                    .onSuccess { file ->
                        clearToast()
                        onRequestNotificationPermission()
                        engine.toggleExternal(
                            ExternalTrack(
                                id = sound.trackId,
                                title = localizedName,
                                subtitle = categoryName,
                                iconKey = resolveSoundIconKey(sound.id, sound.name, sound.categoryId, "wave_sine"),
                                uri = Uri.fromFile(file),
                            ),
                        )
                    }
                    .onFailure {
                        showToast(s.toastDownloadFailed(localizedName))
                    }
            }
        }
    }

    val handleLocalSoundClick: (ImportedAudio) -> Unit = { audio ->
        val file = importer.getFile(audio)
        if (file.exists()) {
            if (!playingIds.contains(audio.id)) onRequestNotificationPermission()
            engine.toggleExternal(
                ExternalTrack(
                    id = audio.id,
                    title = audio.displayName,
                    subtitle = "${s.localSubtitlePrefix} · ${ImportedAudioManager.formatDuration(audio.durationMs)}",
                    iconKey = resolveSoundIconKey(audio.id, audio.displayName, fallback = "music"),
                    uri = Uri.fromFile(file),
                ),
            )
        } else {
            showToast(s.toastLocalMissing(audio.displayName))
        }
    }

    val toggleFavorite: (String, String) -> Unit = { trackId, title ->
        val wasEmpty = state.favoriteIds.isEmpty()
        val alreadyFav = trackId in state.favoriteIds
        onStateChange { current ->
            val next = if (trackId in current.favoriteIds) {
                current.favoriteIds - trackId
            } else {
                current.favoriteIds + trackId
            }
            current.copy(favoriteIds = next)
        }
        if (!alreadyFav && wasEmpty) {
            favoritesExpandToken++
        }
        showToast(if (alreadyFav) s.toastUnfavorited(title) else s.toastFavorited(title))
    }

    val pruneDeletedTrack: (String) -> Unit = { deletedId ->
        onStateChange { current ->
            val nextFavs = current.favoriteIds.filterNot { it == deletedId }
            val nextCombos = current.savedCombos.mapNotNull { combo ->
                val remaining = combo.tracks.filterNot { it.trackId == deletedId }
                if (remaining.isEmpty()) null else combo.copy(tracks = remaining)
            }
            current.copy(favoriteIds = nextFavs, savedCombos = nextCombos)
        }
    }

    val resolveTrackName: (String) -> String = { trackId ->
        SoundCatalog.find(trackId)?.let { SoundTranslations.soundName(it.id, it.title, lang) }
            ?: manifest.sounds.firstOrNull { it.trackId == trackId }?.let { SoundTranslations.soundName(it.trackId, it.name, lang) }
            ?: importedAudios.firstOrNull { it.id == trackId }?.displayName
            ?: s.unknownSound
    }

    val handleComboClick: (SoundComboItem) -> Unit = { combo ->
        val targetIds = combo.tracks.mapTo(mutableSetOf()) { it.trackId }
        if (playingIds.isNotEmpty() && playingIds == targetIds) {
            comboRequestToken++
            engine.pauseAll()
        } else {
            val token = ++comboRequestToken
            val readyTargets = mutableListOf<Pair<String, Float>>()
            val readyExternals = mutableMapOf<String, ExternalTrack>()
            val pendingDownloads = mutableListOf<Pair<RemoteSound, Float>>()
            val missingNames = mutableListOf<String>()

            combo.tracks.forEach { ct ->
                when {
                    SoundCatalog.find(ct.trackId) != null -> {
                        readyTargets.add(ct.trackId to ct.volume)
                    }
                    ct.trackId.startsWith("remote_") -> {
                        val sound = manifest.sounds.firstOrNull { it.trackId == ct.trackId }
                        if (sound != null) {
                            val cachedFile = repository.getCachedFile(sound.id)
                            if (cachedFile != null) {
                                val catName = categoryNameMap[sound.categoryId] ?: ""
                                readyExternals[sound.trackId] = ExternalTrack(
                                    id = sound.trackId,
                                    title = SoundTranslations.soundName(sound.trackId, sound.name, lang),
                                    subtitle = catName,
                                    iconKey = resolveSoundIconKey(sound.id, sound.name, sound.categoryId, "wave_sine"),
                                    uri = Uri.fromFile(cachedFile),
                                )
                                readyTargets.add(sound.trackId to ct.volume)
                            } else {
                                pendingDownloads.add(sound to ct.volume)
                            }
                        } else {
                            missingNames.add(s.unknownSound)
                        }
                    }
                    ct.trackId.startsWith("local_") -> {
                        val audio = importedAudios.firstOrNull { it.id == ct.trackId }
                        val file = audio?.let { importer.getFile(it) }
                        if (audio != null && file != null && file.exists()) {
                            readyExternals[audio.id] = ExternalTrack(
                                id = audio.id,
                                title = audio.displayName,
                                subtitle = "${s.localSubtitlePrefix} · ${ImportedAudioManager.formatDuration(audio.durationMs)}",
                                iconKey = resolveSoundIconKey(audio.id, audio.displayName, fallback = "music"),
                                uri = Uri.fromFile(file),
                            )
                            readyTargets.add(audio.id to ct.volume)
                        } else {
                            missingNames.add(audio?.displayName ?: s.unknownSound)
                        }
                    }
                }
            }

            if (readyTargets.isNotEmpty() || pendingDownloads.isNotEmpty()) {
                onRequestNotificationPermission()
            }
            engine.switchToCombo(readyTargets, readyExternals)

            if (pendingDownloads.isNotEmpty()) {
                scope.launch {
                    showToast(s.toastPreparingCombo(combo.name, pendingDownloads.size))
                    val failed = mutableListOf<String>()
                    for ((sound, vol) in pendingDownloads) {
                        if (comboRequestToken != token) return@launch
                        val result = repository.download(sound)
                        if (comboRequestToken != token) return@launch
                        result.onSuccess { file ->
                            val catName = categoryNameMap[sound.categoryId] ?: ""
                            engine.playExternalAtVolume(
                                ExternalTrack(
                                    id = sound.trackId,
                                    title = SoundTranslations.soundName(sound.trackId, sound.name, lang),
                                    subtitle = catName,
                                    iconKey = resolveSoundIconKey(sound.id, sound.name, sound.categoryId, "wave_sine"),
                                    uri = Uri.fromFile(file),
                                ),
                                vol,
                            )
                        }.onFailure {
                            failed.add(SoundTranslations.soundName(sound.trackId, sound.name, lang))
                        }
                    }
                    if (comboRequestToken == token) {
                        val allIssues = missingNames + failed
                        if (allIssues.isEmpty()) {
                            clearToast()
                        } else {
                            showToast(s.toastComboPartial(combo.name))
                        }
                    }
                }
            } else if (missingNames.isNotEmpty()) {
                showToast(s.toastComboPartial(combo.name))
            }
        }
    }

    val handleImportLocalUri: (Uri) -> Unit = { uri ->
        scope.launch {
            showToast(s.toastImporting)
            when (val result = importer.importFromUri(uri)) {
                is ImportedAudioManager.ImportResult.Success ->
                    showToast(s.toastImported(result.audio.displayName))
                is ImportedAudioManager.ImportResult.Error ->
                    showToast(result.message)
            }
        }
    }

    val refreshWeather: (Boolean) -> Unit = { force ->
        scope.launch {
            if (force) showToast(s.toastUpdatingWeather)
            weatherManager.refresh(force = force, langCode = lang.code)
                .onSuccess { if (force) showToast(s.toastWeatherUpdated) }
                .onFailure {
                    if (force || weatherSnapshot == null) {
                        showToast(s.toastWeatherFailed)
                    }
                }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onStateChange { it.copy(weatherEnabled = true) }
            refreshWeather(true)
        } else {
            onStateChange { it.copy(weatherEnabled = false) }
            showToast(s.toastLocationNeeded)
        }
    }

    val handleWeatherEnabledChange: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            onStateChange { it.copy(weatherEnabled = false) }
        } else if (weatherManager.hasLocationPermission()) {
            onStateChange { it.copy(weatherEnabled = true) }
            refreshWeather(false)
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    LaunchedEffect(state.weatherEnabled, lang.code) {
        if (state.weatherEnabled && weatherManager.hasLocationPermission()) {
            weatherManager.refresh(force = false, langCode = lang.code)
        }
    }

    LaunchedEffect(state.showTopMenu) {
        if (state.showTopMenu) {
            topMenuBackdropActive = true
        } else if (topMenuBackdropActive) {
            delay(350.milliseconds)
            topMenuBackdropActive = false
        }
    }
    val anyOverlayBackdropActive = state.showMixerSheet ||
        state.showTimerDialog ||
        state.showAboutDialog ||
        state.showTopMenu ||
        showClearCacheDialog ||
        pendingDeleteCache != null ||
        pendingLocalAction != null ||
        pendingRenameLocal != null ||
        pendingSoundAction != null ||
        showSaveComboDialog ||
        pendingComboAction != null ||
        pendingRenameCombo != null ||
        mixerBackdropActive ||
        timerBackdropActive ||
        aboutBackdropActive ||
        topMenuBackdropActive ||
        clearCacheBackdropActive ||
        deleteCacheBackdropActive ||
        localActionBackdropActive ||
        renameBackdropActive ||
        soundActionBackdropActive ||
        saveComboBackdropActive ||
        comboActionBackdropActive ||
        renameComboBackdropActive
    val searchBarAlpha = rememberGlassSearchBarAlpha(state.searchExpanded)

    val navSoundsIcon = ImageVector.vectorResource(R.drawable.ic_tabler_wave_sine)
    val navExploreIcon = ImageVector.vectorResource(R.drawable.ic_tabler_compass)
    val navSettingsIcon = ImageVector.vectorResource(R.drawable.ic_tabler_settings)
    val searchIconVec = ImageVector.vectorResource(R.drawable.ic_tabler_search)
    val closeIconVec = ImageVector.vectorResource(R.drawable.ic_tabler_x)
    val navItems = remember(s, navSoundsIcon, navExploreIcon, navSettingsIcon) {
        listOf(
            GlassNavigationItem(
                icon = navSoundsIcon,
                label = s.tabSounds,
            ),
            GlassNavigationItem(
                icon = navExploreIcon,
                label = s.tabExplore,
            ),
            GlassNavigationItem(
                icon = navSettingsIcon,
                label = s.tabSettings,
            ),
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = searchBarAlpha.value }
                    .then(if (anyOverlayBackdropActive) Modifier.layerBackdrop(pageBackdrop) else Modifier)
                    .then(if (state.searchExpanded) Modifier.clearAndSetSemantics { } else Modifier),
                contentWindowInsets = WindowInsets(0),
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AnimatedVisibility(
                            visible = state.activeSounds.isNotEmpty(),
                            enter = fadeIn(tween(180)) +
                                slideInVertically(tween(220)) { it / 2 } +
                                scaleIn(tween(220), initialScale = 0.94f),
                            exit = fadeOut(tween(140)) +
                                slideOutVertically(tween(180)) { it / 2 } +
                                scaleOut(tween(160), targetScale = 0.94f),
                        ) {
                            NowPlayingMiniBar(
                                activeSounds = state.activeSounds,
                                timerRemainingLabel = if (state.timerActive) {
                                    HushioPlaybackService.formatRemaining(state.timerRemainingMs)
                                } else {
                                    null
                                },
                                backdrop = navBackdrop,
                                style = style,
                                onOpenSheet = {
                                    mixerBackdropActive = true
                                    onStateChange { it.copy(showMixerSheet = true) }
                                },
                                onStopAll = onStopAll,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                            )
                        }
                        GlassNavigationBar(
                            items = navItems,
                            selectedIndex = selectedTab,
                            onSelect = animateToTab,
                            backdrop = navBackdrop,
                            style = style,
                            trailingAction = {
                                GlassIconButton(
                                    onClick = { onStateChange { it.copy(searchExpanded = true) } },
                                    backdrop = navBackdrop,
                                    size = GlassNavigationBarDefaults.Height,
                                    style = style,
                                    shadow = GlassShadows.Float,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_tabler_search),
                                        contentDescription = s.searchSounds,
                                        modifier = Modifier.size(24.dp),
                                        tint = MiuixTheme.colorScheme.onSurface,
                                    )
                                }
                            },
                        )
                    }
                },
            ) { outerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(navBackdrop),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        flingBehavior = flingBehavior,
                        beyondViewportPageCount = 1,
                        verticalAlignment = Alignment.Top,
                    ) { page ->
                        when (page) {
                            0 -> SoundsScreen(
                                state = state,
                                outerPadding = outerPadding,
                                menuAnchor = menuAnchor,
                                favoritesAutoExpandToken = favoritesExpandToken,
                                weatherSnapshot = weatherSnapshot,
                                weatherLoading = weatherLoading,
                                weatherTrackSummary = weatherSnapshot?.recommendedTracks
                                    ?.joinToString(" · ") { resolveTrackName(it.trackId) }
                                    .orEmpty(),
                                onToggleSound = onToggleSound,
                                onBuiltinSoundLongClick = { sound, catName ->
                                    soundActionBackdropActive = true
                                    pendingSoundAction = SoundActionTarget(
                                        trackId = sound.id,
                                        title = sound.title,
                                        subtitle = catName,
                                    )
                                },
                                onRemoteSoundClick = handleRemoteSoundClick,
                                onRemoteSoundLongClick = { sound, catName ->
                                    soundActionBackdropActive = true
                                    pendingSoundAction = SoundActionTarget(
                                        trackId = sound.trackId,
                                        title = SoundTranslations.soundName(sound.trackId, sound.name, lang),
                                        subtitle = catName,
                                        remoteSound = sound,
                                        isRemoteCached = cachedIds.contains(sound.id),
                                    )
                                },
                                onLocalSoundClick = handleLocalSoundClick,
                                onLocalSoundLongClick = { audio ->
                                    localActionBackdropActive = true
                                    pendingLocalAction = audio
                                },
                                onComboClick = handleComboClick,
                                onComboLongClick = { combo ->
                                    comboActionBackdropActive = true
                                    pendingComboAction = combo
                                },
                                onWeatherRefreshClick = { refreshWeather(true) },
                                onImportLocalUri = handleImportLocalUri,
                                onOpenTimer = {
                                    timerBackdropActive = true
                                    onStateChange { it.copy(showTimerDialog = true) }
                                },
                                onOpenTopMenu = {
                                    topMenuBackdropActive = true
                                    onStateChange { it.copy(showTopMenu = true) }
                                },
                            )
                            1 -> ExploreScreen(
                                state = state,
                                outerPadding = outerPadding,
                                onOpenDestination = onOpenDestination,
                                onWeatherEnabledChange = handleWeatherEnabledChange,
                            )
                            else -> SettingsScreen(
                                state = state,
                                outerPadding = outerPadding,
                                onColorModeChange = { mode -> onStateChange { it.copy(colorMode = mode) } },
                                onAccentIndexChange = { index -> onStateChange { it.copy(accentIndex = index) } },
                                onLanguageCodeChange = { code -> onStateChange { it.copy(languageCode = code) } },
                                onPauseOnHeadsetDisconnectChange = { enabled -> onStateChange { it.copy(pauseOnHeadsetDisconnect = enabled) } },
                                onAllowMixWithOtherAppsChange = onAllowMixChange,
                                onFadeInOnStartChange = onFadeInChange,
                                onMeanderEnabledChange = onMeanderChange,
                                onProgressiveBlurChange = { enabled -> onStateChange { it.copy(enableProgressiveBlur = enabled) } },
                                onSquircleChange = { enabled -> onStateChange { it.copy(enableSquircle = enabled) } },
                                onAtmosphereBackdropChange = { enabled -> onStateChange { it.copy(enableAtmosphereBackdrop = enabled) } },
                                onOpenAbout = {
                                    aboutBackdropActive = true
                                    onStateChange { it.copy(showAboutDialog = true) }
                                },
                            )
                        }
                    }
                }
            }

            ActiveSoundsSheet(
                show = state.showMixerSheet,
                backdrop = pageBackdrop,
                progressiveBlur = state.enableProgressiveBlur,
                activeSounds = state.activeSounds,
                meanderEnabled = state.meanderEnabled,
                onMeanderChange = onMeanderChange,
                onVolumeChange = onVolumeChange,
                onStopSound = onStopSound,
                onStopAll = onStopAll,
                onSaveCombo = {
                    val snapshot = state.activeSounds
                    if (snapshot.size >= 2) {
                        saveComboSnapshot = snapshot
                        saveComboBackdropActive = true
                        showSaveComboDialog = true
                    }
                },
                onDismissRequest = { onStateChange { it.copy(showMixerSheet = false) } },
                onDismissFinished = { mixerBackdropActive = false },
            )

            SleepTimerBottomSheet(
                show = state.showTimerDialog,
                backdrop = pageBackdrop,
                progressiveBlur = state.enableProgressiveBlur,
                currentMinutes = state.timerMinutesRounded,
                fadeOut = state.timerFadeOut,
                onFadeOutChange = onTimerFadeOutChange,
                onSelectMinutes = onTimerSelect,
                onDismissRequest = { onStateChange { it.copy(showTimerDialog = false) } },
                onDismissFinished = { timerBackdropActive = false },
            )

            GlassTransformPopup(
                show = state.showTopMenu,
                onDismissRequest = { onStateChange { it.copy(showTopMenu = false) } },
                anchor = menuAnchor,
                backdrop = pageBackdrop,
                anchorContent = {
                    Icon(
                        painter = painterResource(R.drawable.ic_tabler_dots_vertical),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                },
                horizontalAlignment = Alignment.End,
                visuals = popupVisuals,
                gap = 0.dp,
            ) {
                GlassPopupItem(
                    text = s.sleepTimer,
                    summary = if (state.timerActive) {
                        s.timerStopRemaining(HushioPlaybackService.formatRemaining(state.timerRemainingMs))
                    } else {
                        null
                    },
                    onClick = {
                        timerBackdropActive = true
                        onStateChange { it.copy(showTopMenu = false, showTimerDialog = true) }
                    },
                )
                GlassPopupItem(
                    text = s.randomMix,
                    onClick = {
                        onStateChange { it.copy(showTopMenu = false) }
                        val pool = mutableListOf<Triple<String, String, ExternalTrack?>>()
                        SoundCatalog.All.forEach { spec ->
                            pool.add(Triple(spec.id, builtinCategoryId(spec.id), null))
                        }
                        manifest.sounds.forEach { sound ->
                            val cachedFile = repository.getCachedFile(sound.id)
                            if (cachedFile != null) {
                                val catName = categoryNameMap[sound.categoryId] ?: ""
                                val ext = ExternalTrack(
                                    id = sound.trackId,
                                    title = SoundTranslations.soundName(sound.trackId, sound.name, lang),
                                    subtitle = catName,
                                    iconKey = resolveSoundIconKey(sound.id, sound.name, sound.categoryId, "wave_sine"),
                                    uri = Uri.fromFile(cachedFile),
                                )
                                pool.add(Triple(sound.trackId, sound.categoryId, ext))
                            }
                        }
                        importedAudios.forEach { audio ->
                            val file = importer.getFile(audio)
                            if (file.exists()) {
                                val ext = ExternalTrack(
                                    id = audio.id,
                                    title = audio.displayName,
                                    subtitle = "${s.localSubtitlePrefix} · ${ImportedAudioManager.formatDuration(audio.durationMs)}",
                                    iconKey = resolveSoundIconKey(audio.id, audio.displayName, fallback = "music"),
                                    uri = Uri.fromFile(file),
                                )
                                pool.add(Triple(audio.id, "local_imported", ext))
                            }
                        }
                        if (pool.isNotEmpty()) {
                            val targetCount = if (kotlin.random.Random.nextBoolean()) 3 else 2
                            val chosen = mutableListOf<Triple<String, String, ExternalTrack?>>()
                            val shuffled = pool.shuffled()
                            val usedCategories = mutableSetOf<String>()
                            shuffled.forEach { entry ->
                                if (chosen.size < targetCount && usedCategories.add(entry.second)) {
                                    chosen.add(entry)
                                }
                            }
                            if (chosen.size < targetCount) {
                                shuffled.forEach { entry ->
                                    if (chosen.size < targetCount && chosen.none { it.first == entry.first }) {
                                        chosen.add(entry)
                                    }
                                }
                            }
                            val targets = chosen.map { entry ->
                                entry.first to (0.30f + kotlin.random.Random.nextFloat() * 0.42f)
                            }
                            val extMap = chosen.mapNotNull { entry ->
                                entry.third?.let { entry.first to it }
                            }.toMap()
                            comboRequestToken++
                            onRequestNotificationPermission()
                            engine.switchToCombo(targets, extMap)
                            val names = chosen.joinToString(" · ") { resolveTrackName(it.first) }
                            showToast(s.toastRandomMix(names))
                        }
                    },
                )
                if (state.activeSounds.isNotEmpty()) {
                    GlassPopupItem(
                        text = s.pauseAll,
                        onClick = {
                            onStateChange { it.copy(showTopMenu = false) }
                            onStopAll()
                        },
                    )
                }
                if (state.weatherEnabled) {
                    GlassPopupItem(
                        text = if (weatherLoading) s.refreshingWeather else s.refreshWeather,
                        onClick = {
                            onStateChange { it.copy(showTopMenu = false) }
                            if (!weatherLoading) refreshWeather(true)
                        },
                    )
                }
                GlassPopupItem(
                    text = if (refreshing) s.refreshingCatalog else s.refreshCatalog,
                    onClick = {
                        onStateChange { it.copy(showTopMenu = false) }
                        if (!refreshing) {
                            scope.launch {
                                showToast(s.toastRefreshingCatalog)
                                repository.refreshManifest()
                                    .onSuccess { showToast(s.toastCatalogUpdated) }
                                    .onFailure { showToast(s.toastCatalogFailed) }
                            }
                        }
                    },
                )
                if (cacheSizeBytes > 0L) {
                    GlassPopupItem(
                        text = s.clearCache,
                        summary = s.cacheSizeSummary(RemoteAudioRepository.formatBytes(cacheSizeBytes)),
                        onClick = {
                            clearCacheBackdropActive = true
                            onStateChange { it.copy(showTopMenu = false) }
                            showClearCacheDialog = true
                        },
                    )
                }
            }

            AboutHushioDialog(
                show = state.showAboutDialog,
                backdrop = pageBackdrop,
                onDismissRequest = { onStateChange { it.copy(showAboutDialog = false) } },
                onDismissFinished = { aboutBackdropActive = false },
            )

            GlassDialog(
                show = showClearCacheDialog,
                backdrop = pageBackdrop,
                title = s.clearCacheTitle,
                summary = s.clearCacheTotal(RemoteAudioRepository.formatBytes(cacheSizeBytes)),
                onDismissRequest = { showClearCacheDialog = false },
                onDismissFinished = { clearCacheBackdropActive = false },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassDialogButton(
                        onClick = { showClearCacheDialog = false },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = s.cancel, style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            showClearCacheDialog = false
                            scope.launch {
                                repository.clearCache()
                                showToast(s.toastCacheCleared)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Destructive,
                    ) {
                        Text(text = s.clear, style = MiuixTheme.textStyles.button)
                    }
                }
            }

            GlassDialog(
                show = pendingDeleteCache != null,
                backdrop = pageBackdrop,
                title = s.deleteCacheTitle,
                summary = pendingDeleteCache?.let { SoundTranslations.soundName(it.trackId, it.name, lang) }.orEmpty(),
                onDismissRequest = { pendingDeleteCache = null },
                onDismissFinished = { deleteCacheBackdropActive = false },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassDialogButton(
                        onClick = { pendingDeleteCache = null },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = s.cancel, style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            val target = pendingDeleteCache
                            pendingDeleteCache = null
                            if (target != null) {
                                scope.launch {
                                    repository.deleteCache(target.id)
                                    showToast(s.toastCacheDeleted(SoundTranslations.soundName(target.trackId, target.name, lang)))
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Destructive,
                    ) {
                        Text(text = s.delete, style = MiuixTheme.textStyles.button)
                    }
                }
            }

            val localTarget = pendingLocalAction
            val isLocalFavorite = localTarget != null && localTarget.id in state.favoriteIds
            GlassDialog(
                show = localTarget != null,
                backdrop = pageBackdrop,
                title = localTarget?.displayName.orEmpty(),
                summary = localTarget?.let {
                    "${ImportedAudioManager.formatDuration(it.durationMs)} · ${RemoteAudioRepository.formatBytes(it.sizeBytes)}"
                }.orEmpty(),
                onDismissRequest = { pendingLocalAction = null },
                onDismissFinished = { localActionBackdropActive = false },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassDialogButton(
                        onClick = {
                            val target = pendingLocalAction
                            pendingLocalAction = null
                            if (target != null) toggleFavorite(target.id, target.displayName)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        role = GlassDialogButtonRole.Primary,
                    ) {
                        Text(
                            text = if (isLocalFavorite) s.removeFromFavorites else s.addToFavorites,
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassDialogButton(
                            onClick = {
                                val target = pendingLocalAction
                                pendingLocalAction = null
                                if (target != null) {
                                    renameBackdropActive = true
                                    pendingRenameLocal = target
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = s.rename, style = MiuixTheme.textStyles.button)
                        }
                        GlassDialogButton(
                            onClick = {
                                val target = pendingLocalAction
                                pendingLocalAction = null
                                if (target != null) {
                                    scope.launch {
                                        importer.delete(target.id)
                                        pruneDeletedTrack(target.id)
                                        showToast(s.toastLocalRemoved(target.displayName))
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            role = GlassDialogButtonRole.Destructive,
                        ) {
                            Text(text = s.delete, style = MiuixTheme.textStyles.button)
                        }
                    }
                }
            }

            val soundTarget = pendingSoundAction
            val isSoundFavorite = soundTarget != null && soundTarget.trackId in state.favoriteIds
            GlassDialog(
                show = soundTarget != null,
                backdrop = pageBackdrop,
                title = soundTarget?.title.orEmpty(),
                summary = soundTarget?.subtitle.orEmpty(),
                onDismissRequest = { pendingSoundAction = null },
                onDismissFinished = { soundActionBackdropActive = false },
            ) {
                if (soundTarget?.remoteSound != null && soundTarget.isRemoteCached) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassDialogButton(
                            onClick = {
                                val target = pendingSoundAction
                                pendingSoundAction = null
                                if (target != null) toggleFavorite(target.trackId, target.title)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            role = GlassDialogButtonRole.Primary,
                        ) {
                            Text(
                                text = if (isSoundFavorite) s.removeFromFavorites else s.addToFavorites,
                                style = MiuixTheme.textStyles.button,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GlassDialogButton(
                                onClick = { pendingSoundAction = null },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = s.cancel, style = MiuixTheme.textStyles.button)
                            }
                            GlassDialogButton(
                                onClick = {
                                    val remote = pendingSoundAction?.remoteSound
                                    pendingSoundAction = null
                                    if (remote != null) {
                                        deleteCacheBackdropActive = true
                                        pendingDeleteCache = remote
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                role = GlassDialogButtonRole.Destructive,
                            ) {
                                Text(text = s.deleteCacheTitle, style = MiuixTheme.textStyles.button)
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassDialogButton(
                            onClick = { pendingSoundAction = null },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = s.cancel, style = MiuixTheme.textStyles.button)
                        }
                        GlassDialogButton(
                            onClick = {
                                val target = pendingSoundAction
                                pendingSoundAction = null
                                if (target != null) toggleFavorite(target.trackId, target.title)
                            },
                            modifier = Modifier.weight(1f),
                            role = GlassDialogButtonRole.Primary,
                        ) {
                            Text(
                                text = if (isSoundFavorite) s.removeFromFavorites else s.addToFavorites,
                                style = MiuixTheme.textStyles.button,
                            )
                        }
                    }
                }
            }

            GlassDialog(
                show = showSaveComboDialog,
                backdrop = pageBackdrop,
                title = s.saveComboTitle,
                summary = saveComboSnapshot.joinToString(" · ") { it.title },
                onDismissRequest = { showSaveComboDialog = false },
                onDismissFinished = { saveComboBackdropActive = false },
            ) {
                GlassTextField(
                    state = saveComboTextState,
                    label = s.inputComboPlaceholder,
                    useLabelAsPlaceholder = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassDialogButton(
                        onClick = { showSaveComboDialog = false },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = s.cancel, style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            val snapshot = saveComboSnapshot
                            val rawName = saveComboTextState.text.toString()
                            val cleanName = SavedCollectionsStore.sanitizeComboName(rawName)
                                .ifBlank { "${s.defaultComboPrefix} ${state.savedCombos.size + 1}" }
                            showSaveComboDialog = false
                            if (snapshot.size >= 2) {
                                val combo = SoundComboItem(
                                    id = "combo_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                                    name = cleanName,
                                    tracks = snapshot.map { ComboTrack(trackId = it.id, volume = it.volume) },
                                    iconKey = snapshot.first().iconKey,
                                    createdAt = System.currentTimeMillis(),
                                )
                                onStateChange { current ->
                                    current.copy(
                                        savedCombos = (listOf(combo) + current.savedCombos)
                                            .take(SavedCollectionsStore.MAX_COMBOS),
                                    )
                                }
                                showToast(s.toastComboSaved(cleanName))
                            }
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) {
                        Text(text = s.save, style = MiuixTheme.textStyles.button)
                    }
                }
            }

            val comboTarget = pendingComboAction
            GlassDialog(
                show = comboTarget != null,
                backdrop = pageBackdrop,
                title = comboTarget?.name.orEmpty(),
                summary = comboTarget?.tracks?.joinToString(" · ") { resolveTrackName(it.trackId) }.orEmpty(),
                onDismissRequest = { pendingComboAction = null },
                onDismissFinished = { comboActionBackdropActive = false },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassDialogButton(
                        onClick = {
                            val target = pendingComboAction
                            pendingComboAction = null
                            if (target != null) {
                                renameComboBackdropActive = true
                                pendingRenameCombo = target
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = s.rename, style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            val target = pendingComboAction
                            pendingComboAction = null
                            if (target != null) {
                                onStateChange { current ->
                                    current.copy(savedCombos = current.savedCombos.filterNot { it.id == target.id })
                                }
                                showToast(s.toastComboDeleted(target.name))
                            }
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Destructive,
                    ) {
                        Text(text = s.delete, style = MiuixTheme.textStyles.button)
                    }
                }
            }

            GlassDialog(
                show = pendingRenameCombo != null,
                backdrop = pageBackdrop,
                title = s.renameComboTitle,
                onDismissRequest = { pendingRenameCombo = null },
                onDismissFinished = { renameComboBackdropActive = false },
            ) {
                GlassTextField(
                    state = renameComboTextState,
                    label = s.inputComboPlaceholder,
                    useLabelAsPlaceholder = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassDialogButton(
                        onClick = { pendingRenameCombo = null },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = s.cancel, style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            val target = pendingRenameCombo
                            val nextName = SavedCollectionsStore.sanitizeComboName(renameComboTextState.text.toString())
                            pendingRenameCombo = null
                            if (target != null && nextName.isNotBlank()) {
                                onStateChange { current ->
                                    current.copy(
                                        savedCombos = current.savedCombos.map {
                                            if (it.id == target.id) it.copy(name = nextName) else it
                                        },
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) {
                        Text(text = s.save, style = MiuixTheme.textStyles.button)
                    }
                }
            }

            GlassDialog(
                show = pendingRenameLocal != null,
                backdrop = pageBackdrop,
                title = s.rename,
                onDismissRequest = { pendingRenameLocal = null },
                onDismissFinished = { renameBackdropActive = false },
            ) {
                GlassTextField(
                    state = renameTextState,
                    label = s.inputNamePlaceholder,
                    useLabelAsPlaceholder = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassDialogButton(
                        onClick = { pendingRenameLocal = null },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = s.cancel, style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            val target = pendingRenameLocal
                            val nextName = renameTextState.text.toString().trim()
                            pendingRenameLocal = null
                            if (target != null && nextName.isNotBlank()) {
                                scope.launch {
                                    importer.rename(target.id, nextName)
                                    engine.updateExternalMeta(
                                        target.id,
                                        nextName,
                                        "${s.localSubtitlePrefix} · ${ImportedAudioManager.formatDuration(target.durationMs)}",
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) {
                        Text(text = s.save, style = MiuixTheme.textStyles.button)
                    }
                }
            }

            val searchListState = rememberLazyListState()
            val searchTopInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
            val searchHeaderClearance = searchTopInsets.asPaddingValues().calculateTopPadding() +
                GlassSearchOverlayDefaults.BarHeight +
                GlassSearchOverlayDefaults.VerticalPadding * 2
            val searchBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

            GlassSearchOverlay(
                expanded = state.searchExpanded,
                onDismissRequest = { onStateChange { it.copy(searchExpanded = false) } },
                label = s.searchPlaceholder,
                scrollMaterialThreshold = 12.dp,
                scrollOffset = {
                    if (searchListState.firstVisibleItemIndex > 0) {
                        Float.MAX_VALUE
                    } else {
                        searchListState.firstVisibleItemScrollOffset.toFloat()
                    }
                },
                topInsets = searchTopInsets,
                blurEnabled = state.enableProgressiveBlur,
                searchIcon = searchIconVec,
                closeIcon = closeIconVec,
            ) { query ->
                val searchEntries = remember(query, state.sounds, manifest, importedAudios, playingIds, categoryNameMap, lang, s) {
                    val trimmed = query.trim()
                    val builtIn = state.sounds.map { sound ->
                        val catId = builtinCategoryId(sound.id)
                        val catName = categoryNameMap[catId] ?: sound.category.label
                        SearchableSound(
                            id = sound.id,
                            title = sound.title,
                            subtitle = if (sound.playing) "${s.playingPrefix} · $catName" else catName,
                            iconKey = resolveSoundIconKey(sound.id, sound.title, catId, "wave_sine"),
                            playing = sound.playing,
                            onClick = { onToggleSound(sound.id) },
                        )
                    }
                    val local = importedAudios.map { audio ->
                        val isPlaying = playingIds.contains(audio.id)
                        SearchableSound(
                            id = audio.id,
                            title = audio.displayName,
                            subtitle = "${if (isPlaying) "${s.playingPrefix} · " else ""}${s.localSubtitlePrefix} · ${ImportedAudioManager.formatDuration(audio.durationMs)}",
                            iconKey = "music",
                            playing = isPlaying,
                            onClick = { handleLocalSoundClick(audio) },
                        )
                    }
                    val remote = manifest.sounds
                        .filterNot { it.id == "rain-on-umbrella" }
                        .map { sound ->
                            val catName = categoryNameMap[sound.categoryId] ?: ""
                            val isPlaying = playingIds.contains(sound.trackId)
                            val localizedTitle = SoundTranslations.soundName(sound.trackId, sound.name, lang)
                            SearchableSound(
                                id = sound.trackId,
                                title = localizedTitle,
                                subtitle = if (isPlaying) "${s.playingPrefix} · $catName" else catName,
                                iconKey = resolveSoundIconKey(sound.id, sound.name, sound.categoryId, "wave_sine"),
                                playing = isPlaying,
                                onClick = { handleRemoteSoundClick(sound, catName) },
                            )
                        }
                    val all = builtIn + remote + local
                    if (trimmed.isEmpty()) {
                        (builtIn + local).take(30)
                    } else {
                        all.filter {
                            it.title.contains(trimmed, ignoreCase = true) ||
                                it.subtitle.contains(trimmed, ignoreCase = true)
                        }.take(40)
                    }
                }
                LazyColumn(
                    state = searchListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = searchHeaderClearance + 12.dp,
                        bottom = searchBottomInset + 24.dp,
                    ),
                ) {
                    item(key = "search-results") {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            if (searchEntries.isEmpty()) {
                                BasicComponent(title = s.noMatchingSounds)
                            } else {
                                searchEntries.forEachIndexed { index, item ->
                                    if (index > 0) {
                                        HorizontalDivider(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                                    }
                                    BasicComponent(
                                        title = item.title,
                                        summary = item.subtitle,
                                        startAction = {
                                            Icon(
                                                painter = painterResource(soundIconRes(item.iconKey)),
                                                contentDescription = null,
                                                modifier = Modifier.padding(end = 12.dp).size(22.dp),
                                                tint = if (item.playing) {
                                                    MiuixTheme.colorScheme.primary
                                                } else {
                                                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                                                },
                                            )
                                        },
                                        onClick = {
                                            item.onClick()
                                            onStateChange { it.copy(searchExpanded = false) }
                                        },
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

@Composable
private fun NowPlayingMiniBar(
    activeSounds: List<SoundItem>,
    timerRemainingLabel: String?,
    backdrop: Backdrop,
    style: GlassStyle,
    onOpenSheet: () -> Unit,
    onStopAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalHushioStrings.current
    val colors = MiuixTheme.colorScheme
    val barHeight = GlassNavigationBarDefaults.Height
    val title = if (activeSounds.size == 1) {
        activeSounds.first().title
    } else {
        activeSounds.joinToString(" · ") { it.title }
    }
    val subtitle = when {
        timerRemainingLabel != null -> s.timerShortStop(activeSounds.size, timerRemainingLabel)
        activeSounds.size == 1 -> null
        else -> s.playCount(activeSounds.size)
    }
    val badgeIconKey = if (activeSounds.size == 1) {
        activeSounds.first().iconKey
    } else {
        "wave_sine"
    }

    GlassFloatingToolbar(
        modifier = modifier,
        backdrop = backdrop,
        cornerRadius = barHeight / 2,
        outSidePadding = PaddingValues(0.dp),
        style = style,
        shadow = GlassShadows.Float,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(CircleShape)
                .clickable(onClick = onOpenSheet)
                .padding(start = 10.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(soundIconRes(badgeIconKey)),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.onPrimary,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.body2.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 16.sp,
                    ),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MiuixTheme.textStyles.footnote2.copy(
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                            lineHeight = 14.sp,
                        ),
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.onSurface.copy(alpha = 0.08f))
                    .clickable(onClick = onStopAll),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_tabler_player_pause),
                    contentDescription = "全部暂停",
                    modifier = Modifier.size(16.dp),
                    tint = colors.onSurface,
                )
            }
        }
    }
}

private data class SearchableSound(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconKey: String,
    val playing: Boolean,
    val onClick: () -> Unit,
)

private data class SoundActionTarget(
    val trackId: String,
    val title: String,
    val subtitle: String,
    val remoteSound: RemoteSound? = null,
    val isRemoteCached: Boolean = false,
)
