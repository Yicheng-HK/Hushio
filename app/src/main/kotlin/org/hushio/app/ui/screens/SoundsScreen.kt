package org.hushio.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import org.hushio.app.R
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.hushio.app.audio.HushioAudioEngine
import org.hushio.app.audio.HushioPlaybackService
import org.hushio.app.audio.ImportedAudio
import org.hushio.app.audio.ImportedAudioManager
import org.hushio.app.audio.RemoteAudioRepository
import org.hushio.app.audio.RemoteSound
import org.hushio.app.i18n.LocalHushioStrings
import org.hushio.app.i18n.SoundTranslations
import org.hushio.app.prefs.HushioPrefs
import org.hushio.app.state.HushioUiState
import org.hushio.app.state.SoundComboItem
import org.hushio.app.state.SoundItem
import org.hushio.app.theme.isHushioDarkTheme
import org.hushio.app.weather.WeatherCatalog
import org.hushio.app.weather.WeatherSnapshot
import org.hushio.app.ui.components.builtinCategoryId
import org.hushio.app.ui.components.resolveSoundIconKey
import org.hushio.app.ui.components.soundIconRes
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.math.roundToInt

private data class SoundFolder(
    val id: String,
    val title: String,
    val iconKey: String,
    val headerVector: ImageVector? = null,
    val isLocal: Boolean = false,
    val tiles: List<ControlTileData>,
)

private data class ControlTileData(
    val id: String,
    val label: String,
    val iconKey: String,
    val playing: Boolean,
    val ready: Boolean = true,
    val progress: Float? = null,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null,
)

private data class CategoryHeader(
    val id: String,
    val name: String,
)

private val UnifiedCategoryOrder = listOf(
    CategoryHeader("nature", "自然"),
    CategoryHeader("rain", "雨声"),
    CategoryHeader("animals", "动物"),
    CategoryHeader("places", "场所"),
    CategoryHeader("things", "物品"),
    CategoryHeader("urban", "城市"),
    CategoryHeader("transport", "交通"),
    CategoryHeader("noise", "噪音"),
)

// Exact duplicate of built-in umbrella_rain so the unified rain folder never shows two identical tiles.
private val DedupedRemoteIds = setOf("rain-on-umbrella")

@Composable
fun SoundsScreen(
    state: HushioUiState,
    outerPadding: PaddingValues,
    menuAnchor: GlassPopupAnchor,
    favoritesAutoExpandToken: Int = 0,
    weatherSnapshot: WeatherSnapshot? = null,
    weatherLoading: Boolean = false,
    weatherTrackSummary: String = "",
    onToggleSound: (String) -> Unit,
    onBuiltinSoundLongClick: (SoundItem, String) -> Unit,
    onRemoteSoundClick: (RemoteSound, String) -> Unit,
    onRemoteSoundLongClick: (RemoteSound, String) -> Unit,
    onLocalSoundClick: (ImportedAudio) -> Unit,
    onLocalSoundLongClick: (ImportedAudio) -> Unit,
    onComboClick: (SoundComboItem) -> Unit,
    onComboLongClick: (SoundComboItem) -> Unit,
    onWeatherRefreshClick: () -> Unit = {},
    onImportLocalUri: (android.net.Uri) -> Unit,
    onOpenTimer: () -> Unit,
    onOpenTopMenu: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember(context) { HushioPrefs(context) }
    val repository = remember(context) { RemoteAudioRepository.getInstance(context) }
    val importer = remember(context) { ImportedAudioManager.getInstance(context) }
    val engine = remember(context) { HushioAudioEngine.getInstance(context) }

    val manifest by repository.manifest.collectAsState()
    val cachedIds by repository.cachedIds.collectAsState()
    val downloadProgress by repository.downloadingProgress.collectAsState()
    val downloadErrors by repository.downloadErrors.collectAsState()
    val importedAudios by importer.audios.collectAsState()
    val playingIds by engine.playingIds.collectAsState()

    var expandedFolders by remember { mutableStateOf(prefs.expandedRemoteFolders) }

    LaunchedEffect(Unit) {
        repository.ensureLoaded()
        importer.ensureInitialized()
    }

    LaunchedEffect(favoritesAutoExpandToken) {
        if (favoritesAutoExpandToken > 0 && "favorites" !in expandedFolders) {
            val next = expandedFolders + "favorites"
            expandedFolders = next
            prefs.expandedRemoteFolders = next
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportLocalUri(uri)
    }

    val s = LocalHushioStrings.current
    val lang = s.language
    val toggleFolder: (String) -> Unit = { folderId ->
        val next = if (folderId in expandedFolders) {
            expandedFolders - folderId
        } else {
            expandedFolders + folderId
        }
        expandedFolders = next
        prefs.expandedRemoteFolders = next
    }

    val isDark = isHushioDarkTheme()
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    var prevFavEmpty by remember { mutableStateOf(state.favoriteIds.isEmpty()) }
    var prevComboEmpty by remember { mutableStateOf(state.savedCombos.isEmpty()) }
    var prevWeatherEnabled by remember { mutableStateOf(state.weatherEnabled) }
    LaunchedEffect(state.favoriteIds.isEmpty(), state.savedCombos.isEmpty(), state.weatherEnabled) {
        val favAppeared = prevFavEmpty && state.favoriteIds.isNotEmpty()
        val comboAppeared = prevComboEmpty && state.savedCombos.isNotEmpty()
        val weatherAppeared = !prevWeatherEnabled && state.weatherEnabled
        prevFavEmpty = state.favoriteIds.isEmpty()
        prevComboEmpty = state.savedCombos.isEmpty()
        prevWeatherEnabled = state.weatherEnabled
        if (favAppeared || comboAppeared || weatherAppeared) {
            listState.animateScrollToItem(0)
        }
    }
    val contentUnderTopBar by remember(listState, scrollBehavior) {
        computedStateOf { listState.canScrollBackward || scrollBehavior.state.overscrollOffset < -1f }
    }
    val onOverscrollChanged: (Float) -> Unit = remember(scrollBehavior) {
        { scrollBehavior.state.overscrollOffset = it }
    }
    val horizontalPadding = GlassTopAppBarDefaults.HorizontalPadding
    val surfaceColor = MiuixTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop(backgroundColor = surfaceColor)
    val bandBrush = remember(surfaceColor) { GlassTopAppBarDefaults.bandBrush(surfaceColor) }
    val activeCount = state.activeSounds.size
    val formattedRemaining = if (state.timerActive) {
        HushioPlaybackService.formatRemaining(state.timerRemainingMs)
    } else {
        null
    }
    val subtitleText = when {
        activeCount == 0 -> ""
        formattedRemaining != null -> s.playingCountWithTimer(activeCount, formattedRemaining)
        else -> s.playCount(activeCount)
    }

    // Merge built-in + remote sounds seamlessly into one unified folder set (no online/offline labels).
    val favoritesVector = ImageVector.vectorResource(R.drawable.ic_tabler_heart)
    val folders = remember(
        state.sounds,
        state.favoriteIds,
        manifest,
        cachedIds,
        downloadProgress,
        downloadErrors,
        importedAudios,
        playingIds,
        favoritesVector,
        lang,
        s,
    ) {
        val builtInByCat = state.sounds.groupBy { builtinCategoryId(it.id) }
        val remoteByCat = manifest.sounds
            .filterNot { it.id in DedupedRemoteIds }
            .groupBy { it.categoryId }
        val tileLookup = HashMap<String, ControlTileData>()

        val regularFolders = buildList {
            UnifiedCategoryOrder.forEach { cat ->
                val catTitle = SoundTranslations.categoryName(cat.id, cat.name, lang)
                val builtInTiles = builtInByCat[cat.id].orEmpty().map { sound ->
                    val localizedTitle = SoundTranslations.soundName(sound.id, sound.title, lang)
                    ControlTileData(
                        id = sound.id,
                        label = localizedTitle,
                        iconKey = resolveSoundIconKey(sound.id, sound.title, cat.id, "wave_sine"),
                        playing = sound.playing,
                        ready = true,
                        onClick = { onToggleSound(sound.id) },
                        onLongClick = { onBuiltinSoundLongClick(sound.copy(title = localizedTitle), catTitle) },
                    ).also { tileLookup[it.id] = it }
                }
                val remoteTiles = remoteByCat[cat.id].orEmpty().map { sound ->
                    val isCached = cachedIds.contains(sound.id)
                    val hasError = downloadErrors.containsKey(sound.id)
                    val prog = downloadProgress[sound.id]
                    val localizedName = SoundTranslations.soundName(sound.trackId, sound.name, lang)
                    ControlTileData(
                        id = sound.trackId,
                        label = if (hasError && prog == null && !isCached) "↻ $localizedName" else localizedName,
                        iconKey = resolveSoundIconKey(sound.id, sound.name, cat.id, "wave_sine"),
                        playing = playingIds.contains(sound.trackId),
                        ready = isCached,
                        progress = prog,
                        onClick = { onRemoteSoundClick(sound, catTitle) },
                        onLongClick = { onRemoteSoundLongClick(sound, catTitle) },
                    ).also { tileLookup[it.id] = it }
                }
                val merged = builtInTiles + remoteTiles
                if (merged.isNotEmpty()) {
                    add(
                        SoundFolder(
                            id = cat.id,
                            title = catTitle,
                            iconKey = resolveSoundIconKey("", "", categoryId = cat.id, fallback = "folder"),
                            tiles = merged,
                        ),
                    )
                }
            }

            add(
                SoundFolder(
                    id = "local_imported",
                    title = SoundTranslations.categoryName("local_imported", "本地导入", lang),
                    iconKey = "folder",
                    isLocal = true,
                    tiles = importedAudios.map { audio ->
                        ControlTileData(
                            id = audio.id,
                            label = audio.displayName,
                            iconKey = "music",
                            playing = playingIds.contains(audio.id),
                            ready = true,
                            onClick = { onLocalSoundClick(audio) },
                            onLongClick = { onLocalSoundLongClick(audio) },
                        ).also { tileLookup[it.id] = it }
                    },
                ),
            )
        }

        val favoriteTiles = state.favoriteIds.mapNotNull { tileLookup[it] }
        if (favoriteTiles.isNotEmpty()) {
            listOf(
                SoundFolder(
                    id = "favorites",
                    title = SoundTranslations.categoryName("favorites", "收藏", lang),
                    iconKey = "sparkles",
                    headerVector = favoritesVector,
                    tiles = favoriteTiles,
                ),
            ) + regularFolders
        } else {
            regularFolders
        }
    }

    Scaffold(
        topBar = {
            GlassTopAppBar(
                title = "Hushio",
                largeTitle = s.tabSounds,
                subtitle = subtitleText,
                isContentScrolled = contentUnderTopBar,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                progressiveBlur = state.enableProgressiveBlur,
                bandBrush = bandBrush,
                bandOverhang = 36.dp,
                style = GlassDefaults.style(isDark),
                actions = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassIconButton(onClick = onOpenTimer) {
                            Icon(
                                painter = painterResource(R.drawable.ic_tabler_hourglass),
                                contentDescription = s.sleepTimer,
                                modifier = Modifier.size(24.dp),
                                tint = if (state.timerActive) {
                                    MiuixTheme.colorScheme.primary
                                } else {
                                    MiuixTheme.colorScheme.onSurface
                                },
                            )
                        }
                        GlassIconButton(
                            onClick = onOpenTopMenu,
                            modifier = Modifier.glassPopupAnchor(
                                anchor = menuAnchor,
                                cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                                floating = contentUnderTopBar,
                            ),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_tabler_dots_vertical),
                                contentDescription = s.more,
                                modifier = Modifier
                                    .size(24.dp)
                                    .glassPopupAnchorContent(menuAnchor),
                                tint = MiuixTheme.colorScheme.onSurface,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        val contentPadding = PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            top = innerPadding.calculateTopPadding() + 6.dp,
            bottom = maxOf(innerPadding.calculateBottomPadding(), outerPadding.calculateBottomPadding()) + 24.dp,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(surfaceColor),
        ) {
            if (state.enableAtmosphereBackdrop) {
                AtmosphereWash(isDark = isDark)
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollVertical(onOffsetChanged = onOverscrollChanged)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                overscrollEffect = null,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.weatherEnabled) {
                    item(key = "weather-capsule") {
                        val snapshot = weatherSnapshot
                        val combo = snapshot?.let {
                            val condLabel = SoundTranslations.weatherCondition(it.weatherCode, it.isDay, lang)
                            SoundComboItem(
                                id = WeatherCatalog.WEATHER_COMBO_ID,
                                name = if (it.cityName.isNotBlank()) {
                                    "${it.cityName} · ${it.tempInt}° $condLabel"
                                } else {
                                    "${it.tempInt}° $condLabel"
                                },
                                tracks = it.recommendedTracks,
                                iconKey = it.iconKey,
                                createdAt = it.updatedAt,
                            )
                        }
                        WeatherCapsuleCard(
                            combo = combo,
                            summary = weatherTrackSummary,
                            active = combo != null && isComboActive(combo, playingIds),
                            loading = weatherLoading,
                            onClick = { if (combo != null) onComboClick(combo) else onWeatherRefreshClick() },
                            onRefresh = onWeatherRefreshClick,
                        )
                    }
                }
                if (state.savedCombos.isNotEmpty()) {
                    item(key = "saved-combos") {
                        ComboQuickSection(
                            combos = state.savedCombos,
                            playingIds = playingIds,
                            onComboClick = onComboClick,
                            onComboLongClick = onComboLongClick,
                        )
                    }
                }
                items(
                    items = folders,
                    key = { it.id },
                ) { folder ->
                    CollapsibleSoundFolderCard(
                        folder = folder,
                        expanded = folder.id in expandedFolders,
                        onToggleExpand = { toggleFolder(folder.id) },
                        onImportClick = if (folder.isLocal) {
                            { openDocLauncher.launch(arrayOf("audio/*")) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsibleSoundFolderCard(
    folder: SoundFolder,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onImportClick: (() -> Unit)? = null,
) {
    val s = LocalHushioStrings.current
    val isDark = isHushioDarkTheme()
    val colors = MiuixTheme.colorScheme
    val playingInFolder = folder.tiles.count { it.playing }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "folderChevron",
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .squircleBorder(
                    width = 0.75.dp,
                    color = colors.onSurface.copy(alpha = if (isDark) 0.08f else 0.05f),
                    cornerRadius = CardDefaults.CornerRadius,
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_tabler_chevron_right),
                    contentDescription = if (expanded) s.collapse else s.expand,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                    tint = colors.onSurfaceVariantSummary,
                )
                if (folder.headerVector != null) {
                    Icon(
                        imageVector = folder.headerVector,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (playingInFolder > 0) colors.primary else colors.onSurfaceVariantSummary,
                    )
                } else {
                    Icon(
                        painter = painterResource(soundIconRes(folder.iconKey)),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (playingInFolder > 0) colors.primary else colors.onSurfaceVariantSummary,
                    )
                }
                Text(
                    text = folder.title,
                    style = MiuixTheme.textStyles.headline2.copy(fontWeight = FontWeight.Medium),
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (playingInFolder > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = if (isDark) 0.18f else 0.12f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = s.playingBadge(playingInFolder),
                            style = MiuixTheme.textStyles.footnote2.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.primary,
                        )
                    }
                }
                Text(
                    text = "${folder.tiles.size}",
                    style = MiuixTheme.textStyles.footnote1.copy(fontFeatureSettings = "tnum"),
                    color = colors.onSurfaceVariantSummary,
                )
                if (onImportClick != null) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.onSurface.copy(alpha = if (isDark) 0.10f else 0.06f))
                            .clickable(onClick = onImportClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_tabler_plus),
                            contentDescription = s.importAudio,
                            modifier = Modifier.size(16.dp),
                            tint = colors.onSurface,
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
            ) {
                if (folder.tiles.isEmpty()) {
                    Text(
                        text = s.noLocalAudio,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        folder.tiles.chunked(4).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                rowItems.forEach { tile ->
                                    ControlCenterTileButton(
                                        tile = tile,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(4 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ControlCenterTileButton(
    tile: ControlTileData,
    modifier: Modifier = Modifier,
) {
    val isDark = isHushioDarkTheme()
    val colors = MiuixTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "ccTileScale",
    )

    // HyperOS Control Center look: luminous white circle with colored Tabler icon when active.
    val circleColor by animateColorAsState(
        targetValue = when {
            tile.playing && isDark -> Color(0xFFF2F4F7)
            tile.playing -> colors.primary
            tile.ready && isDark -> Color.White.copy(alpha = 0.12f)
            tile.ready -> Color.Black.copy(alpha = 0.07f)
            isDark -> Color.White.copy(alpha = 0.065f)
            else -> Color.Black.copy(alpha = 0.04f)
        },
        label = "ccTileBg",
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            tile.playing && isDark -> colors.primary
            tile.playing -> colors.onPrimary
            tile.ready && isDark -> Color.White.copy(alpha = 0.92f)
            tile.ready -> colors.onSurface.copy(alpha = 0.88f)
            isDark -> Color.White.copy(alpha = 0.56f)
            else -> colors.onSurface.copy(alpha = 0.52f)
        },
        label = "ccTileFg",
    )
    val labelColor = when {
        tile.playing && !isDark -> colors.primary
        tile.playing || tile.ready -> colors.onSurface
        else -> colors.onSurfaceVariantSummary
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = tile.onClick,
                onLongClick = tile.onLongClick?.let { action ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        action()
                    }
                },
            )
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(circleColor),
            contentAlignment = Alignment.Center,
        ) {
            if (tile.progress != null) {
                Text(
                    text = "${(tile.progress * 100).roundToInt()}%",
                    style = MiuixTheme.textStyles.footnote1.copy(
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colors.primary,
                )
            } else {
                Icon(
                    painter = painterResource(soundIconRes(tile.iconKey)),
                    contentDescription = tile.label,
                    modifier = Modifier.size(24.dp),
                    tint = iconTint,
                )
            }
        }
        Text(
            text = tile.label,
            style = MiuixTheme.textStyles.footnote1.copy(
                fontSize = 11.5.sp,
                fontWeight = if (tile.playing) FontWeight.Medium else FontWeight.Normal,
                lineHeight = 14.sp,
            ),
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

private const val DEFAULT_VISIBLE_COMBOS = 6

private fun isComboActive(combo: SoundComboItem, playingIds: Set<String>): Boolean =
    playingIds.isNotEmpty() && playingIds == combo.tracks.mapTo(mutableSetOf()) { it.trackId }

@Composable
private fun ComboQuickSection(
    combos: List<SoundComboItem>,
    playingIds: Set<String>,
    onComboClick: (SoundComboItem) -> Unit,
    onComboLongClick: (SoundComboItem) -> Unit,
) {
    val s = LocalHushioStrings.current
    val isDark = isHushioDarkTheme()
    val colors = MiuixTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(combos.size) {
        if (combos.size <= DEFAULT_VISIBLE_COMBOS) {
            expanded = false
        }
    }

    val visibleCombos = remember(combos) { combos.take(DEFAULT_VISIBLE_COMBOS) }
    val hiddenCombos = remember(combos) { combos.drop(DEFAULT_VISIBLE_COMBOS) }
    val hasHiddenActive = !expanded && hiddenCombos.any { isComboActive(it, playingIds) }
    val toggleChevronRotation by animateFloatAsState(
        targetValue = if (expanded) 270f else 90f,
        animationSpec = tween(durationMillis = 200),
        label = "comboExpandChevron",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ComboRows(
            combos = visibleCombos,
            playingIds = playingIds,
            onComboClick = onComboClick,
            onComboLongClick = onComboLongClick,
        )

        if (hiddenCombos.isNotEmpty()) {
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
            ) {
                ComboRows(
                    combos = hiddenCombos,
                    playingIds = playingIds,
                    onComboClick = onComboClick,
                    onComboLongClick = onComboLongClick,
                    allowSingleFullWidth = false,
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (hasHiddenActive) {
                                colors.primary.copy(alpha = if (isDark) 0.18f else 0.12f)
                            } else {
                                colors.onSurface.copy(alpha = if (isDark) 0.08f else 0.05f)
                            },
                        )
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (expanded) s.collapse else s.expandMore(hiddenCombos.size),
                        style = MiuixTheme.textStyles.footnote1.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (hasHiddenActive) colors.primary else colors.onSurfaceVariantSummary,
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_tabler_chevron_right),
                        contentDescription = if (expanded) s.collapse else s.expand,
                        modifier = Modifier
                            .size(13.dp)
                            .graphicsLayer { rotationZ = toggleChevronRotation },
                        tint = if (hasHiddenActive) colors.primary else colors.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ComboRows(
    combos: List<SoundComboItem>,
    playingIds: Set<String>,
    onComboClick: (SoundComboItem) -> Unit,
    onComboLongClick: (SoundComboItem) -> Unit,
    allowSingleFullWidth: Boolean = true,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (allowSingleFullWidth && combos.size == 1) {
            val combo = combos.first()
            ComboCapsuleCard(
                combo = combo,
                active = isComboActive(combo, playingIds),
                onClick = { onComboClick(combo) },
                onLongClick = { onComboLongClick(combo) },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            combos.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { combo ->
                        ComboCapsuleCard(
                            combo = combo,
                            active = isComboActive(combo, playingIds),
                            onClick = { onComboClick(combo) },
                            onLongClick = { onComboLongClick(combo) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ComboCapsuleCard(
    combo: SoundComboItem,
    active: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalHushioStrings.current
    val isDark = isHushioDarkTheme()
    val colors = MiuixTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "comboCapsuleScale",
    )
    val inactiveFill = CardDefaults.defaultColors().color
    val containerColor by animateColorAsState(
        targetValue = when {
            active && isDark -> Color(0xFFF2F4F7)
            active -> colors.primary
            else -> inactiveFill
        },
        label = "comboCapsuleBg",
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            active && isDark -> colors.primary
            active -> colors.onPrimary
            isDark -> Color.White.copy(alpha = 0.88f)
            else -> colors.onSurface.copy(alpha = 0.82f)
        },
        label = "comboCapsuleIcon",
    )
    val titleColor by animateColorAsState(
        targetValue = when {
            active && isDark -> Color(0xFF141416)
            active -> colors.onPrimary
            else -> colors.onSurface
        },
        label = "comboCapsuleTitle",
    )
    val subtitleColor by animateColorAsState(
        targetValue = when {
            active && isDark -> Color(0xFF5F6368)
            active -> colors.onPrimary.copy(alpha = 0.80f)
            else -> colors.onSurfaceVariantSummary
        },
        label = "comboCapsuleSub",
    )
    val borderColor = when {
        active -> Color.Transparent
        isDark -> Color.White.copy(alpha = 0.08f)
        else -> Color.Black.copy(alpha = 0.05f)
    }

    Row(
        modifier = modifier
            .height(66.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .background(containerColor)
            .then(
                if (!active) {
                    Modifier.squircleBorder(
                        width = 0.75.dp,
                        color = borderColor,
                        cornerRadius = 33.dp,
                    )
                } else {
                    Modifier
                },
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .padding(start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            painter = painterResource(soundIconRes(combo.iconKey)),
            contentDescription = null,
            modifier = Modifier.size(23.dp),
            tint = iconTint,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = combo.name,
                style = MiuixTheme.textStyles.headline2.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 17.sp,
                ),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (active) s.playingSoundCount(combo.tracks.size) else s.soundCount(combo.tracks.size),
                style = MiuixTheme.textStyles.footnote2.copy(
                    fontSize = 11.5.sp,
                    fontFeatureSettings = "tnum",
                    lineHeight = 15.sp,
                ),
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WeatherCapsuleCard(
    combo: SoundComboItem?,
    summary: String,
    active: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
    onRefresh: () -> Unit,
) {
    val s = LocalHushioStrings.current
    val isDark = isHushioDarkTheme()
    val colors = MiuixTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "weatherCapsuleScale",
    )
    val inactiveFill = CardDefaults.defaultColors().color
    val containerColor by animateColorAsState(
        targetValue = when {
            active && isDark -> Color(0xFFF2F4F7)
            active -> colors.primary
            else -> inactiveFill
        },
        label = "weatherCapsuleBg",
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            active && isDark -> colors.primary
            active -> colors.onPrimary
            isDark -> Color.White.copy(alpha = 0.88f)
            else -> colors.onSurface.copy(alpha = 0.82f)
        },
        label = "weatherCapsuleIcon",
    )
    val titleColor by animateColorAsState(
        targetValue = when {
            active && isDark -> Color(0xFF141416)
            active -> colors.onPrimary
            else -> colors.onSurface
        },
        label = "weatherCapsuleTitle",
    )
    val subtitleColor by animateColorAsState(
        targetValue = when {
            active && isDark -> Color(0xFF5F6368)
            active -> colors.onPrimary.copy(alpha = 0.80f)
            else -> colors.onSurfaceVariantSummary
        },
        label = "weatherCapsuleSub",
    )
    val borderColor = when {
        active -> Color.Transparent
        isDark -> Color.White.copy(alpha = 0.08f)
        else -> Color.Black.copy(alpha = 0.05f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .background(containerColor)
            .then(
                if (!active) {
                    Modifier.squircleBorder(
                        width = 0.75.dp,
                        color = borderColor,
                        cornerRadius = 33.dp,
                    )
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(start = 18.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(soundIconRes(combo?.iconKey ?: "cloud")),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = iconTint,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = combo?.name ?: if (loading) s.weatherFetching else s.weatherAmbience,
                style = MiuixTheme.textStyles.headline2.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                    lineHeight = 18.sp,
                ),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (combo != null && summary.isNotBlank()) {
                Text(
                    text = summary,
                    style = MiuixTheme.textStyles.footnote2.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                    ),
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    when {
                        active && isDark -> Color.Black.copy(alpha = 0.08f)
                        active -> Color.White.copy(alpha = 0.18f)
                        isDark -> Color.White.copy(alpha = 0.08f)
                        else -> Color.Black.copy(alpha = 0.05f)
                    },
                )
                .clickable(enabled = !loading, onClick = onRefresh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_tabler_refresh),
                contentDescription = s.refreshWeather,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { alpha = if (loading) 0.45f else 1f },
                tint = titleColor,
            )
        }
    }
}

@Composable
private fun AtmosphereWash(isDark: Boolean) {
    val primary = MiuixTheme.colorScheme.primary
    val secondaryGlow = if (isDark) Color(0xFF3E4FA8) else Color(0xFF7BB4FF)
    val warmGlow = if (isDark) Color(0xFF0E6B78) else Color(0xFF9BE3DA)
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = if (isDark) 0.24f else 0.14f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.18f, size.height * 0.12f),
                radius = size.width * 0.95f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryGlow.copy(alpha = if (isDark) 0.22f else 0.13f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.86f, size.height * 0.36f),
                radius = size.width * 0.90f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    warmGlow.copy(alpha = if (isDark) 0.18f else 0.12f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.35f, size.height * 0.88f),
                radius = size.width * 0.85f,
            ),
        )
    }
}
