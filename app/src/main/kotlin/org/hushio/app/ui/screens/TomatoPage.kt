package org.hushio.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.hushio.app.R
import org.hushio.app.audio.ChimeCatalog
import org.hushio.app.audio.ChimePlayer
import org.hushio.app.i18n.LocalHushioStrings
import org.hushio.app.prefs.HushioPrefs
import org.hushio.app.theme.isHushioDarkTheme
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val TomatoModeLabels = listOf("专注", "短休息", "长休息")

@Composable
fun TomatoPage(
    enableProgressiveBlur: Boolean,
    onBack: () -> Unit,
) {
    val s = LocalHushioStrings.current
    val context = LocalContext.current
    val prefs = remember(context) { HushioPrefs(context) }
    val isDark = isHushioDarkTheme()
    val colors = MiuixTheme.colorScheme
    val surfaceColor = colors.surface
    val pageBackdrop = rememberLayerBackdrop(backgroundColor = surfaceColor)
    val contentBackdrop = rememberLayerBackdrop(backgroundColor = surfaceColor)
    val bandBrush = remember(surfaceColor) { GlassTopAppBarDefaults.bandBrush(surfaceColor) }
    val style = GlassDefaults.style(isDark)
    val popupVisuals = GlassPopupDefaults.visuals(
        style = style,
        material = GlassPopupDefaults.material(),
    )

    var focusMinutes by remember { mutableIntStateOf(prefs.focusMinutes) }
    var shortBreakMinutes by remember { mutableIntStateOf(prefs.shortBreakMinutes) }
    var longBreakMinutes by remember { mutableIntStateOf(prefs.longBreakMinutes) }
    var chimeIndex by remember { mutableIntStateOf(prefs.chimeIndex) }

    var modeIndex by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var completedSessions by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var settingsBackdropActive by remember { mutableStateOf(false) }

    val totalDurationMs = remember(modeIndex, focusMinutes, shortBreakMinutes, longBreakMinutes) {
        when (modeIndex) {
            0 -> focusMinutes
            1 -> shortBreakMinutes
            else -> longBreakMinutes
        } * 60_000L
    }
    var remainingMs by remember { mutableLongStateOf(totalDurationMs) }
    var targetEndMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(modeIndex, totalDurationMs) {
        if (!running) {
            remainingMs = totalDurationMs
        }
    }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        targetEndMs = System.currentTimeMillis() + remainingMs
        while (running) {
            val left = targetEndMs - System.currentTimeMillis()
            if (left <= 0L) {
                remainingMs = 0L
                running = false
                if (modeIndex == 0) completedSessions += 1
                ChimePlayer.play(context, chimeIndex)
                break
            }
            remainingMs = left
            delay(250L)
        }
    }

    val rawProgress = if (totalDurationMs > 0L) {
        (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 220),
        label = "tomatoArc",
    )
    val chimeLabels = s.chimeLabels

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .then(if (showSettings || settingsBackdropActive) Modifier.layerBackdrop(pageBackdrop) else Modifier),
            topBar = {
                GlassTopAppBar(
                    title = s.toolTomato,
                    expandable = false,
                    isContentScrolled = false,
                    backdrop = contentBackdrop,
                    progressiveBlur = enableProgressiveBlur,
                    bandBrush = bandBrush,
                    style = style,
                    navigationIcon = {
                        GlassIconButton(onClick = onBack) {
                            Icon(
                                painter = painterResource(R.drawable.ic_tabler_chevron_left),
                                contentDescription = s.back,
                                modifier = Modifier.size(24.dp),
                                tint = colors.onSurface,
                            )
                        }
                    },
                    actions = {
                        GlassIconButton(
                            onClick = {
                                settingsBackdropActive = true
                                showSettings = true
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_tabler_settings),
                                contentDescription = s.tomatoSettings,
                                modifier = Modifier.size(24.dp),
                                tint = colors.onSurface,
                            )
                        }
                    },
                    bottomContent = {
                        GlassSegmentedTabRow(
                            tabs = s.tomatoModes,
                            selectedIndex = modeIndex,
                            onSelect = { next ->
                                running = false
                                modeIndex = next
                            },
                            backdrop = contentBackdrop,
                            surfaceAlpha = 0f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = GlassTopAppBarDefaults.HorizontalPadding)
                                .padding(top = 6.dp, bottom = 10.dp),
                        )
                    },
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(contentBackdrop)
                    .background(surfaceColor)
                    .padding(top = innerPadding.calculateTopPadding())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = when {
                        remainingMs == 0L -> s.tomatoDone
                        running -> s.tomatoActive(s.tomatoModes.getOrElse(modeIndex) { "" })
                        else -> s.tomatoModes.getOrElse(modeIndex) { "" }
                    },
                    style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.Medium),
                    color = colors.onSurfaceVariantSummary,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    val trackColor = colors.onSurface.copy(alpha = if (isDark) 0.12f else 0.08f)
                    val arcColor = colors.primary
                    Canvas(modifier = Modifier.size(260.dp)) {
                        val strokePx = 10.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val topLeft = Offset(inset, inset)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = arcColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        text = formatMmSs(remainingMs),
                        style = MiuixTheme.textStyles.title1.copy(
                            fontSize = 52.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .squircleBorder(
                                    width = 0.75.dp,
                                    color = colors.onSurface.copy(alpha = if (isDark) 0.08f else 0.05f),
                                    cornerRadius = CardDefaults.CornerRadius,
                                )
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = s.tomatoCompleted,
                                style = MiuixTheme.textStyles.body2,
                                color = colors.onSurfaceVariantSummary,
                            )
                            Text(
                                text = s.roundsCount(completedSessions),
                                style = MiuixTheme.textStyles.headline2.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = colors.onSurface,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TextButton(
                            text = s.reset,
                            onClick = {
                                running = false
                                remainingMs = totalDurationMs
                            },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = when {
                                running -> s.pause
                                remainingMs == 0L -> s.restartRound
                                else -> s.start
                            },
                            onClick = {
                                if (remainingMs == 0L) remainingMs = totalDurationMs
                                running = !running
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1.6f),
                        )
                    }
                }
            }
        }

        val sheetScroll = rememberScrollState()
        var draftFocus by remember { mutableIntStateOf(focusMinutes) }
        var draftShort by remember { mutableIntStateOf(shortBreakMinutes) }
        var draftLong by remember { mutableIntStateOf(longBreakMinutes) }
        var draftChime by remember { mutableIntStateOf(chimeIndex) }
        LaunchedEffect(showSettings) {
            if (showSettings) {
                draftFocus = focusMinutes
                draftShort = shortBreakMinutes
                draftLong = longBreakMinutes
                draftChime = chimeIndex
            }
        }
        GlassBottomSheet(
            show = showSettings,
            backdrop = pageBackdrop,
            progressiveBlur = enableProgressiveBlur,
            title = s.tomatoSettings,
            insideMargin = DpSize(0.dp, 0.dp),
            scrollOffset = { sheetScroll.value.toFloat() },
            onDismissRequest = { showSettings = false },
            onDismissFinished = { settingsBackdropActive = false },
            startAction = {
                GlassIconButton(
                    onClick = { showSettings = false },
                    modifier = Modifier.padding(start = 12.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_tabler_x),
                        contentDescription = s.cancel,
                        tint = colors.onSurface,
                    )
                }
            },
            endAction = {
                GlassIconButton(
                    onClick = {
                        focusMinutes = draftFocus
                        shortBreakMinutes = draftShort
                        longBreakMinutes = draftLong
                        chimeIndex = draftChime
                        prefs.focusMinutes = draftFocus
                        prefs.shortBreakMinutes = draftShort
                        prefs.longBreakMinutes = draftLong
                        prefs.chimeIndex = draftChime
                        if (!running) {
                            remainingMs = when (modeIndex) {
                                0 -> draftFocus
                                1 -> draftShort
                                else -> draftLong
                            } * 60_000L
                        }
                        showSettings = false
                    },
                    modifier = Modifier.padding(end = 12.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_tabler_check),
                        contentDescription = s.save,
                        tint = colors.onSurface,
                    )
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(sheetScroll)
                    .padding(innerPadding)
                    .padding(horizontal = 12.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    DurationPickerColumn(s.tomatoFocusShort, s.tomatoMinutesSuffix, draftFocus, 5..90, Modifier.weight(1f)) { draftFocus = it }
                    DurationPickerColumn(s.tomatoShortShort, s.tomatoMinutesSuffix, draftShort, 1..30, Modifier.weight(1f)) { draftShort = it }
                    DurationPickerColumn(s.tomatoLongShort, s.tomatoMinutesSuffix, draftLong, 5..45, Modifier.weight(1f)) { draftLong = it }
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    GlassDropdownPreference(
                        title = s.tomatoEndChime,
                        items = chimeLabels,
                        selectedIndex = draftChime,
                        onSelectedIndexChange = { next ->
                            draftChime = next
                            ChimePlayer.play(context, next)
                        },
                        backdrop = pageBackdrop,
                        visuals = popupVisuals,
                    )
                }
            }
        }
    }
}

@Composable
private fun DurationPickerColumn(
    label: String,
    suffix: String,
    value: Int,
    range: IntRange,
    modifier: Modifier = Modifier,
    onValueChange: (Int) -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "$label$suffix",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        NumberPicker(
            value = value,
            onValueChange = onValueChange,
            range = range,
            wrapAround = false,
            visibleItemCount = 3,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun formatMmSs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}
