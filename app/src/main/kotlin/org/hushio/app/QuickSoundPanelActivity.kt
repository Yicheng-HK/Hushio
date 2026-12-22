package org.hushio.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.launch
import org.hushio.app.audio.HushioAudioEngine
import org.hushio.app.audio.HushioQuickMixHelper
import org.hushio.app.audio.QuickPanelSections
import org.hushio.app.audio.QuickPanelSoundItem
import org.hushio.app.audio.SoundCatalog
import org.hushio.app.i18n.HushioLanguage
import org.hushio.app.i18n.HushioStrings
import org.hushio.app.i18n.LocalHushioStrings
import org.hushio.app.i18n.SoundTranslations
import org.hushio.app.prefs.HushioPrefs
import org.hushio.app.prefs.SavedCollectionsStore
import org.hushio.app.state.SoundComboItem
import org.hushio.app.theme.AccentKeyColors
import org.hushio.app.theme.HushioTheme
import org.hushio.app.ui.components.builtinCategoryId
import org.hushio.app.ui.components.resolveSoundIconKey
import org.hushio.app.ui.components.soundIconRes
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

class QuickSoundPanelActivity : ComponentActivity() {

    private var colorModeState = 2
    private var blurSupported = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = HushioPrefs(this)
        // Control Center Bluetooth-style card is always smoked dark glass over blurred wallpaper.
        colorModeState = when (prefs.colorMode) {
            3, 4, 5 -> 5
            else -> 2
        }
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        blurSupported = try {
            windowManager.isCrossWindowBlurEnabled
        } catch (_: Exception) {
            false
        }
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        if (blurSupported) {
            window.setBackgroundDrawableResource(R.color.quick_panel_scrim)
            window.setBackgroundBlurRadius(120)
        } else {
            window.decorView.setBackgroundColor(AndroidColor.parseColor("#C8101828"))
        }
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }

        val lang = HushioLanguage.resolve(prefs.languageCode)
        val strings = HushioStrings.forLanguage(lang)
        val accentKey = AccentKeyColors.getOrNull(prefs.accentIndex)?.second
        val savedCombos = SavedCollectionsStore.loadCombos(prefs)

        setContent {
            CompositionLocalProvider(
                LocalHushioStrings provides strings,
                LocalLayoutDirection provides lang.layoutDirection,
            ) {
                HushioTheme(
                    colorMode = colorModeState,
                    keyColor = accentKey,
                ) {
                    QuickSoundPanelScreen(
                        lang = lang,
                        savedCombos = savedCombos,
                        blurSupported = blurSupported,
                        onOpenApp = {
                            startActivity(
                                Intent(this, MainActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                                },
                            )
                            finishWithoutTransition()
                        },
                        onDismiss = { finishWithoutTransition() },
                    )
                }
            }
        }
    }

    private fun finishWithoutTransition() {
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}

@Composable
private fun QuickSoundPanelScreen(
    lang: HushioLanguage,
    savedCombos: List<SoundComboItem>,
    blurSupported: Boolean,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val s = LocalHushioStrings.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { HushioPrefs(context) }
    val engine = remember(context) { HushioAudioEngine.getInstance(context) }
    val audioManager = remember(context) { context.getSystemService(AudioManager::class.java) }

    val playingIds by engine.playingIds.collectAsState()
    val isPlaying = playingIds.isNotEmpty()
    val activeComboId = remember(playingIds, savedCombos) {
        HushioQuickMixHelper.matchingCombo(playingIds, savedCombos)?.id
    }

    val maxMusicVolume = remember(audioManager) {
        audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
    }
    var volumeFraction by remember(audioManager) {
        val current = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 5
        mutableFloatStateOf((current.toFloat() / maxMusicVolume.toFloat()).coerceIn(0f, 1f))
    }

    DisposableEffect(context, audioManager, maxMusicVolume) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val stream = intent?.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1) ?: -1
                if (stream == AudioManager.STREAM_MUSIC && audioManager != null) {
                    val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    volumeFraction = (current.toFloat() / maxMusicVolume.toFloat()).coerceIn(0f, 1f)
                }
            }
        }
        try {
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter("android.media.VOLUME_CHANGED_ACTION"),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        } catch (_: Exception) {
        }
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    // Let the system transition handle open/close directly; an extra Compose fadeOut
    // leaves an empty blurred full-screen window during ColorOS's exit animation.
    BackHandler { onDismiss() }

    // HyperOS 4.0 Control Center Bluetooth card palette.
    val panelBg = if (blurSupported) Color(0x701B2232) else Color(0xE81C2333)
    val groupBg = Color.White.copy(alpha = 0.09f)
    val pillBg = Color.White.copy(alpha = 0.12f)
    val activePillBg = Color(0xEFF5F7FA)
    val activeText = Color(0xFF14171F)
    val textPrimary = Color.White.copy(alpha = 0.94f)
    val textMuted = Color.White.copy(alpha = 0.62f)
    val primary = MiuixTheme.colorScheme.primary

    val curatedSounds = remember(lang) {
        HushioQuickMixHelper.CuratedSoundIds.mapNotNull { id ->
            SoundCatalog.find(id)?.let { spec ->
                QuickPanelSoundItem(
                    id = spec.id,
                    title = SoundTranslations.soundName(spec.id, spec.title, lang),
                    iconKey = resolveSoundIconKey(spec.id, spec.title, builtinCategoryId(spec.id), spec.iconKey),
                    defaultVolume = spec.defaultVolume,
                )
            }
        }
    }
    var sections by remember(lang) {
        mutableStateOf(
            QuickPanelSections(
                favorites = emptyList(),
                frequentAndCurated = curatedSounds,
            ),
        )
    }
    LaunchedEffect(context, lang) {
        sections = HushioQuickMixHelper.loadQuickPanelSections(context, lang)
    }
    val favoriteItems = sections.favorites
    val otherItems = sections.frequentAndCurated
    val favoritesLabel = remember(lang) { SoundTranslations.categoryName("favorites", "收藏", lang) }
    val playSoundItem: (QuickPanelSoundItem) -> Unit = { item ->
        val isSoleActive = playingIds.size == 1 && playingIds.contains(item.id)
        if (isSoleActive) {
            engine.pauseAll()
        } else {
            val vol = prefs.getVolume(item.id, item.defaultVolume)
            val extMap = item.externalTrack?.let { mapOf(item.id to it) } ?: emptyMap()
            engine.switchToCombo(listOf(item.id to vol), extMap)
        }
    }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val cardMaxWidth = if (isLandscape) 380.dp else 336.dp
    val cardVerticalPadding = if (isLandscape) 14.dp else 18.dp
    val sectionGap = if (isLandscape) 8.dp else 14.dp
    val listGap = if (isLandscape) 10.dp else 16.dp
    val openAppHeight = if (isLandscape) 42.dp else 48.dp

    val containerInsetsModifier = if (isLandscape) {
        // Center symmetrically in landscape like HyperOS Control Center (ignore top statusBar offset).
        Modifier
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 28.dp, vertical = 20.dp)
    } else {
        Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 32.dp)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .then(containerInsetsModifier),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = cardMaxWidth)
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { },
                ),
            shape = RoundedCornerShape(30.dp),
            color = panelBg,
            shadowElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = cardVerticalPadding),
            ) {
                    // Header matching HyperOS 4.0 Bluetooth expanded tile: title + right switch.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = s.tileLabel,
                            modifier = Modifier.weight(1f),
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Switch(
                            checked = isPlaying,
                            onCheckedChange = { wantPlay ->
                                if (!wantPlay) {
                                    engine.pauseAll()
                                } else {
                                    val startedSync = HushioQuickMixHelper.tryPlayLastOrFallbackSync(context, engine)
                                    if (!startedSync) {
                                        scope.launch {
                                            HushioQuickMixHelper.playLastOrFallback(context, engine)
                                        }
                                    }
                                }
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(sectionGap))

                    // Volume control directly on the smoked card (no extra pill box).
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val volumeIconRes = if (volumeFraction <= 0.01f) {
                            R.drawable.ic_tabler_volume_off
                        } else {
                            R.drawable.ic_tabler_volume
                        }
                        Icon(
                            painter = painterResource(volumeIconRes),
                            contentDescription = s.volumeLabel,
                            modifier = Modifier.size(20.dp),
                            tint = textPrimary,
                        )
                        Slider(
                            value = volumeFraction,
                            onValueChange = { next ->
                                volumeFraction = next
                                val step = (next * maxMusicVolume).roundToInt().coerceIn(0, maxMusicVolume)
                                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, step, 0)
                            },
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.sliderColors(),
                        )
                        Text(
                            text = "${(volumeFraction * 100f).roundToInt()}",
                            modifier = Modifier.width(28.dp),
                            textAlign = TextAlign.End,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = textMuted,
                            maxLines = 1,
                        )
                    }

                    Spacer(modifier = Modifier.height(listGap))

                    // Scrollable sections: saved combos, favorites, then most-used & curated sounds.
                    val scrollState = rememberScrollState()
                    if (savedCombos.isEmpty() && favoriteItems.isEmpty()) {
                        Text(
                            text = s.soundsSectionLabel,
                            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = textMuted,
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(18.dp))
                                .background(groupBg)
                                .verticalScroll(scrollState)
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            otherItems.forEach { item ->
                                val selected = activeComboId == null && playingIds.contains(item.id)
                                BluetoothGlassRow(
                                    title = item.title,
                                    iconKey = item.iconKey,
                                    selected = selected,
                                    primary = primary,
                                    activePillBg = activePillBg,
                                    activeText = activeText,
                                    textPrimary = textPrimary,
                                    onClick = { playSoundItem(item) },
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                                .verticalScroll(scrollState),
                        ) {
                            if (savedCombos.isNotEmpty()) {
                                Text(
                                    text = s.combosSectionLabel,
                                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textMuted,
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(groupBg)
                                        .padding(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    savedCombos.forEach { combo ->
                                        val selected = combo.id == activeComboId
                                        BluetoothGlassRow(
                                            title = combo.name,
                                            iconKey = combo.iconKey,
                                            selected = selected,
                                            primary = primary,
                                            activePillBg = activePillBg,
                                            activeText = activeText,
                                            textPrimary = textPrimary,
                                            onClick = {
                                                if (selected) {
                                                    engine.pauseAll()
                                                } else {
                                                    scope.launch {
                                                        val (targets, externals) = HushioQuickMixHelper.resolveLocalTargets(
                                                            context = context,
                                                            tracks = combo.tracks,
                                                            lang = lang,
                                                        )
                                                        if (targets.isNotEmpty()) {
                                                            engine.switchToCombo(targets, externals)
                                                        }
                                                    }
                                                }
                                            },
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                            if (favoriteItems.isNotEmpty()) {
                                Text(
                                    text = favoritesLabel,
                                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textMuted,
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(groupBg)
                                        .padding(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    favoriteItems.forEach { item ->
                                        val selected = activeComboId == null && playingIds.contains(item.id)
                                        BluetoothGlassRow(
                                            title = item.title,
                                            iconKey = item.iconKey,
                                            selected = selected,
                                            primary = primary,
                                            activePillBg = activePillBg,
                                            activeText = activeText,
                                            textPrimary = textPrimary,
                                            onClick = { playSoundItem(item) },
                                        )
                                    }
                                }
                                if (otherItems.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                            }
                            if (otherItems.isNotEmpty()) {
                                Text(
                                    text = s.soundsSectionLabel,
                                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textMuted,
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(groupBg)
                                        .padding(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    otherItems.forEach { item ->
                                        val selected = activeComboId == null && playingIds.contains(item.id)
                                        BluetoothGlassRow(
                                            title = item.title,
                                            iconKey = item.iconKey,
                                            selected = selected,
                                            primary = primary,
                                            activePillBg = activePillBg,
                                            activeText = activeText,
                                            textPrimary = textPrimary,
                                            onClick = { playSoundItem(item) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(sectionGap))

                    // Bottom pill matching HyperOS 4.0 "更多设置".
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(openAppHeight)
                            .clip(RoundedCornerShape(18.dp))
                            .background(pillBg)
                            .clickable(onClick = onOpenApp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = s.openAppLabel,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

@Composable
private fun BluetoothGlassRow(
    title: String,
    iconKey: String,
    selected: Boolean,
    primary: Color,
    activePillBg: Color,
    activeText: Color,
    textPrimary: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) activePillBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(soundIconRes(iconKey)),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (selected) primary else textPrimary,
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            fontSize = 15.5.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) activeText else textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
